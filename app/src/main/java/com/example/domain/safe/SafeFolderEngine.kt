package com.example.domain.safe

import android.content.Context
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.documentfile.provider.DocumentFile
import com.example.util.FileNameValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class SafeEntryMetadata(
    val id: String,
    val originalName: String,
    val originalPath: String,
    val originalSize: Long,
    val mimeType: String,
    val chunkCount: Int,
    val addedAt: Long,
    val isDamaged: Boolean = false
)

/**
 * Encrypts files in 64 KB chunks using AES-256-GCM with unique per-chunk 12-byte IVs
 * and Android Keystore hardware-backed keys where supported.
 */
class SafeFolderEngine(private val context: Context) {

    companion object {
        private const val KEY_ALIAS = "FileManagerSafeFolderKey_v1"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val CHUNK_SIZE = 64 * 1024
        private const val MAX_HEADER_LEN = 1024 * 1024
        private const val MAX_CHUNK_READ = CHUNK_SIZE + 1024
        private const val IV_LENGTH = 12
        private const val TAG_BIT_LENGTH = 128
        private const val MAGIC = 0x53414645 // "SAFE"
        private const val FORMAT_VERSION = 2
    }

    private val safeRootDir: File
        get() = File(context.filesDir, "safe_folder").apply { if (!exists()) mkdirs() }

    private val previewCacheDir: File
        get() = File(context.cacheDir, "safe_preview").apply { if (!exists()) mkdirs() }

    private fun getOrCreateMasterKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }

    suspend fun listSafeEntries(): List<SafeEntryMetadata> = withContext(Dispatchers.IO) {
        val key = runCatching { getOrCreateMasterKey() }.getOrNull() ?: return@withContext emptyList()
        val files = safeRootDir.listFiles { f -> f.isFile && f.name.endsWith(".sf") } ?: return@withContext emptyList()
        files.mapNotNull { file ->
            readHeader(file, key)
        }.sortedByDescending { it.addedAt }
    }

    suspend fun encryptAndImportFile(
        sourceFile: File,
        mimeType: String,
        deleteOriginalOnSuccess: Boolean = true
    ): Result<SafeEntryMetadata> = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val outFile = File(safeRootDir, "$id.sf")
        val tempFile = File(safeRootDir, "$id.sf.partial")
        runCatching {
            require(sourceFile.exists() && sourceFile.isFile && sourceFile.canRead()) {
                "Source file cannot be read"
            }
            val key = getOrCreateMasterKey()

            val originalSize = sourceFile.length()
            val originalName = sourceFile.name
            val originalPath = sourceFile.absolutePath
            val addedAt = System.currentTimeMillis()
            val random = SecureRandom()

            // Compute source SHA-256 first
            val sourceDigest = sha256File(sourceFile)

            // Encrypt length-prefixed metadata (safe even if filenames contain newlines/unicode)
            val headerPlain = ByteArrayOutputStream().apply {
                DataOutputStream(this).use { h ->
                    h.writeUTF(originalName)
                    h.writeUTF(originalPath)
                    h.writeUTF(mimeType)
                    h.writeLong(originalSize)
                    h.writeLong(addedAt)
                }
            }.toByteArray()

            val headerIv = ByteArray(IV_LENGTH).also { random.nextBytes(it) }
            val headerCipher = Cipher.getInstance(TRANSFORMATION).apply {
                init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BIT_LENGTH, headerIv))
            }
            val headerEnc = headerCipher.doFinal(headerPlain)

            val chunkCount = if (originalSize == 0L) 0 else ((originalSize + CHUNK_SIZE - 1) / CHUNK_SIZE).toInt()

            DataOutputStream(BufferedOutputStream(FileOutputStream(tempFile))).use { dos ->
                dos.writeInt(MAGIC)
                dos.writeInt(FORMAT_VERSION)
                dos.writeInt(headerIv.size)
                dos.write(headerIv)
                dos.writeInt(headerEnc.size)
                dos.write(headerEnc)
                dos.writeInt(chunkCount)

                val buffer = ByteArray(CHUNK_SIZE)
                BufferedInputStream(FileInputStream(sourceFile)).use { bis ->
                    while (true) {
                        val bytesRead = bis.read(buffer)
                        if (bytesRead <= 0) break
                        val iv = ByteArray(IV_LENGTH).also { random.nextBytes(it) }
                        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
                            init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BIT_LENGTH, iv))
                        }
                        val plainSlice = if (bytesRead == buffer.size) buffer else buffer.copyOf(bytesRead)
                        val encryptedChunk = cipher.doFinal(plainSlice)
                        dos.write(iv)
                        dos.writeInt(encryptedChunk.size)
                        dos.write(encryptedChunk)
                    }
                }
            }

            if (!tempFile.renameTo(outFile)) {
                tempFile.copyTo(outFile, overwrite = true)
                tempFile.delete()
            }

            // Verify integrity by decrypting into digest and comparing SHA-256
            val verifiedDigest = sha256EncryptedFile(outFile, key)
            if (!sourceDigest.contentEquals(verifiedDigest)) {
                outFile.delete()
                throw IllegalStateException("Encrypted copy verification failed")
            }

            if (deleteOriginalOnSuccess) {
                sourceFile.delete()
            }

            SafeEntryMetadata(
                id = id,
                originalName = originalName,
                originalPath = originalPath,
                originalSize = originalSize,
                mimeType = mimeType,
                chunkCount = chunkCount,
                addedAt = addedAt
            )
        }.onFailure {
            tempFile.delete()
            outFile.delete()
        }
    }

    suspend fun encryptAndImportSafUri(
        uriString: String,
        displayName: String,
        mimeType: String,
        deleteOriginalOnSuccess: Boolean = true
    ): Result<SafeEntryMetadata> = withContext(Dispatchers.IO) {
        val stagingDir = File(context.cacheDir, "safe_import_${UUID.randomUUID()}").apply { mkdirs() }
        val safeName = File(displayName).name.ifBlank { "safe_item" }
        val stagingFile = File(stagingDir, safeName)
        try {
            val uri = runCatching { Uri.parse(uriString) }.getOrNull()
                ?: return@withContext Result.failure(IllegalArgumentException("Invalid file URI"))
            val input = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("Unable to read selected file"))
            input.use { src ->
                FileOutputStream(stagingFile).use { dst ->
                    src.copyTo(dst)
                }
            }
            val result = encryptAndImportFile(stagingFile, mimeType, deleteOriginalOnSuccess = true)
            if (result.isSuccess && deleteOriginalOnSuccess) {
                DocumentFile.fromSingleUri(context, uri)?.delete()
            }
            result
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            stagingDir.deleteRecursively()
        }
    }

    suspend fun decryptToPreviewCache(entryId: String): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val key = getOrCreateMasterKey()
            val encFile = File(safeRootDir, "$entryId.sf")
            val meta = readHeader(encFile, key) ?: throw IllegalStateException("Damaged or missing Safe Folder entry")
            if (meta.isDamaged) throw IllegalStateException("This file is damaged")
            val safeFileName = File(meta.originalName).name.ifBlank { entryId }
            val entryPreviewDir = File(previewCacheDir, entryId).apply { mkdirs() }
            val target = File(entryPreviewDir, safeFileName)
            check(target.canonicalPath.startsWith(previewCacheDir.canonicalPath + File.separator)) {
                "Unsafe preview path"
            }
            decryptFileTo(encFile, target, key)
            target
        }
    }

    suspend fun moveOutOfSafeFolder(entryId: String, destFile: File): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val key = getOrCreateMasterKey()
            val encFile = File(safeRootDir, "$entryId.sf")
            val parent = destFile.parentFile ?: throw IllegalStateException("Invalid destination folder")
            parent.mkdirs()
            val finalDest = if (destFile.exists()) {
                val existingNames = parent.list()?.toSet() ?: emptySet()
                File(parent, FileNameValidator.computeKeepBothName(existingNames, destFile.name))
            } else {
                destFile
            }
            val tempDest = File(parent, ".${finalDest.name}.partial")
            try {
                decryptFileTo(encFile, tempDest, key)
                if (!tempDest.renameTo(finalDest)) {
                    tempDest.copyTo(finalDest, overwrite = true)
                    tempDest.delete()
                }
                encFile.delete()
                finalDest
            } catch (e: Exception) {
                tempDest.delete()
                throw e
            }
        }
    }

    suspend fun deleteSafeEntry(entryId: String): Boolean = withContext(Dispatchers.IO) {
        File(previewCacheDir, entryId).deleteRecursively()
        File(safeRootDir, "$entryId.sf").delete()
    }

    fun clearPreviewCache() {
        previewCacheDir.listFiles()?.forEach { it.deleteRecursively() }
    }

    private fun readHeader(file: File, key: SecretKey): SafeEntryMetadata? {
        val id = file.nameWithoutExtension
        return try {
            DataInputStream(BufferedInputStream(FileInputStream(file))).use { dis ->
                val magic = dis.readInt()
                if (magic != MAGIC) return SafeEntryMetadata(id, file.name, "", file.length(), "", 0, file.lastModified(), isDamaged = true)
                val version = dis.readInt()
                val ivLen = dis.readInt()
                require(ivLen in 1..64) { "Invalid IV length" }
                val iv = ByteArray(ivLen).also { dis.readFully(it) }
                val encLen = dis.readInt()
                require(encLen in 1..MAX_HEADER_LEN) { "Invalid header length" }
                val enc = ByteArray(encLen).also { dis.readFully(it) }
                val chunkCount = dis.readInt()
                require(chunkCount >= 0) { "Invalid chunk count" }

                val cipher = Cipher.getInstance(TRANSFORMATION).apply {
                    init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BIT_LENGTH, iv))
                }
                val plainBytes = cipher.doFinal(enc)
                if (version >= 2) {
                    DataInputStream(ByteArrayInputStream(plainBytes)).use { h ->
                        val origName = h.readUTF()
                        val origPath = h.readUTF()
                        val mime = h.readUTF()
                        val origSize = h.readLong()
                        val addedAt = h.readLong()
                        SafeEntryMetadata(
                            id = id,
                            originalName = origName,
                            originalPath = origPath,
                            mimeType = mime,
                            originalSize = origSize,
                            addedAt = addedAt,
                            chunkCount = chunkCount,
                            isDamaged = false
                        )
                    }
                } else {
                    val plain = String(plainBytes, Charsets.UTF_8).split("\n")
                    SafeEntryMetadata(
                        id = id,
                        originalName = plain.getOrElse(0) { id },
                        originalPath = plain.getOrElse(1) { "" },
                        mimeType = plain.getOrElse(2) { "application/octet-stream" },
                        originalSize = plain.getOrElse(3) { "0" }.toLongOrNull() ?: 0L,
                        addedAt = plain.getOrElse(4) { "0" }.toLongOrNull() ?: file.lastModified(),
                        chunkCount = chunkCount,
                        isDamaged = false
                    )
                }
            }
        } catch (_: Exception) {
            SafeEntryMetadata(
                id = id,
                originalName = "Damaged file ($id)",
                originalPath = "",
                originalSize = file.length(),
                mimeType = "application/octet-stream",
                chunkCount = 0,
                addedAt = file.lastModified(),
                isDamaged = true
            )
        }
    }

    private fun decryptFileTo(encFile: File, destFile: File, key: SecretKey) {
        destFile.parentFile?.mkdirs()
        DataInputStream(BufferedInputStream(FileInputStream(encFile))).use { dis ->
            val magic = dis.readInt()
            if (magic != MAGIC) throw IllegalStateException("Invalid Safe Folder header")
            dis.readInt() // version
            val ivLen = dis.readInt()
            require(ivLen in 1..64) { "Invalid IV length" }
            dis.readFully(ByteArray(ivLen))
            val encLen = dis.readInt()
            require(encLen in 1..MAX_HEADER_LEN) { "Invalid header length" }
            dis.readFully(ByteArray(encLen))
            val chunkCount = dis.readInt()
            require(chunkCount >= 0) { "Invalid chunk count" }

            BufferedOutputStream(FileOutputStream(destFile)).use { bos ->
                repeat(chunkCount) {
                    val iv = ByteArray(IV_LENGTH).also { dis.readFully(it) }
                    val chunkSize = dis.readInt()
                    require(chunkSize in 1..MAX_CHUNK_READ) { "Invalid encrypted chunk size" }
                    val encChunk = ByteArray(chunkSize).also { dis.readFully(it) }
                    val cipher = Cipher.getInstance(TRANSFORMATION).apply {
                        init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BIT_LENGTH, iv))
                    }
                    bos.write(cipher.doFinal(encChunk))
                }
            }
        }
    }

    private fun sha256File(file: File): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(CHUNK_SIZE)
        FileInputStream(file).use { fis ->
            while (true) {
                val read = fis.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest()
    }

    private fun sha256EncryptedFile(encFile: File, key: SecretKey): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        DataInputStream(BufferedInputStream(FileInputStream(encFile))).use { dis ->
            val magic = dis.readInt()
            if (magic != MAGIC) throw IllegalStateException("Invalid Safe Folder header")
            dis.readInt() // version
            val ivLen = dis.readInt()
            require(ivLen in 1..64) { "Invalid IV length" }
            dis.readFully(ByteArray(ivLen))
            val encLen = dis.readInt()
            require(encLen in 1..MAX_HEADER_LEN) { "Invalid header length" }
            dis.readFully(ByteArray(encLen))
            val chunkCount = dis.readInt()
            require(chunkCount >= 0) { "Invalid chunk count" }
            repeat(chunkCount) {
                val iv = ByteArray(IV_LENGTH).also { dis.readFully(it) }
                val chunkSize = dis.readInt()
                require(chunkSize in 1..MAX_CHUNK_READ) { "Invalid encrypted chunk size" }
                val encChunk = ByteArray(chunkSize).also { dis.readFully(it) }
                val cipher = Cipher.getInstance(TRANSFORMATION).apply {
                    init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BIT_LENGTH, iv))
                }
                digest.update(cipher.doFinal(encChunk))
            }
        }
        return digest.digest()
    }
}
