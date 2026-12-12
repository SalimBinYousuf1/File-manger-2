package com.example.domain.archive

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.exception.ZipException
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.AesKeyStrength
import net.lingala.zip4j.model.enums.CompressionLevel
import net.lingala.zip4j.model.enums.CompressionMethod
import net.lingala.zip4j.model.enums.EncryptionMethod
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

sealed interface ArchiveResult {
    data class Success(val outputPath: String, val filesProcessed: Int) : ArchiveResult
    data class PasswordRequired(val message: String) : ArchiveResult
    data class WrongPassword(val message: String) : ArchiveResult
    data class Error(val message: String, val extractedCountBeforeError: Int = 0) : ArchiveResult
}

object ArchiveEngine {

    suspend fun compressToZip(
        sources: List<File>,
        destZipFile: File,
        password: String? = null,
        onProgress: (currentFile: String, index: Int, total: Int) -> Unit = { _, _, _ -> }
    ): ArchiveResult = withContext(Dispatchers.Default) {
        val tempZip = File(destZipFile.parentFile ?: File("."), ".${destZipFile.name}.partial")
        runCatching {
            destZipFile.parentFile?.mkdirs()
            if (tempZip.exists()) tempZip.delete()
            val zip = if (!password.isNullOrEmpty()) {
                ZipFile(tempZip, password.toCharArray())
            } else {
                ZipFile(tempZip)
            }
            val params = ZipParameters().apply {
                compressionMethod = CompressionMethod.DEFLATE
                compressionLevel = CompressionLevel.NORMAL
                if (!password.isNullOrEmpty()) {
                    isEncryptFiles = true
                    encryptionMethod = EncryptionMethod.AES
                    aesKeyStrength = AesKeyStrength.KEY_STRENGTH_256
                }
            }
            val validSources = sources.filter { it.exists() }
            if (validSources.isEmpty()) {
                tempZip.delete()
                return@withContext ArchiveResult.Error("No valid files selected to compress.")
            }
            var count = 0
            val total = validSources.size
            validSources.forEachIndexed { idx, src ->
                onProgress(src.name, idx + 1, total)
                if (src.isDirectory) {
                    zip.addFolder(src, params)
                } else {
                    zip.addFile(src, params)
                }
                count++
            }
            if (destZipFile.exists()) destZipFile.delete()
            if (!tempZip.renameTo(destZipFile)) {
                tempZip.copyTo(destZipFile, overwrite = true)
                tempZip.delete()
            }
            ArchiveResult.Success(destZipFile.absolutePath, count)
        }.getOrElse { e ->
            if (tempZip.exists()) tempZip.delete()
            ArchiveResult.Error(e.message ?: "Failed to create archive")
        }
    }

    suspend fun extractArchive(
        archiveFile: File,
        destDir: File,
        password: String? = null,
        availableFreeBytes: Long = Long.MAX_VALUE,
        onProgress: (entryName: String, count: Int) -> Unit = { _, _ -> }
    ): ArchiveResult = withContext(Dispatchers.Default) {
        val lower = archiveFile.name.lowercase()
        when {
            lower.endsWith(".zip") -> extractZip(archiveFile, destDir, password, availableFreeBytes, onProgress)
            lower.endsWith(".tar") -> extractTar(archiveFile, destDir, isGzip = false, availableFreeBytes, onProgress)
            lower.endsWith(".tar.gz") || lower.endsWith(".tgz") -> extractTar(archiveFile, destDir, isGzip = true, availableFreeBytes, onProgress)
            else -> ArchiveResult.Error("Format not supported yet. Extract with another app.")
        }
    }

    private fun extractZip(
        archiveFile: File,
        destDir: File,
        password: String?,
        availableFreeBytes: Long,
        onProgress: (String, Int) -> Unit
    ): ArchiveResult {
        var extracted = 0
        return try {
            val zip = if (!password.isNullOrEmpty()) {
                ZipFile(archiveFile, password.toCharArray())
            } else {
                ZipFile(archiveFile)
            }
            if (zip.isEncrypted && password.isNullOrEmpty()) {
                return ArchiveResult.PasswordRequired("Enter password to extract ${archiveFile.name}")
            }
            val headers = zip.fileHeaders
            val maxAllowed = if (availableFreeBytes == Long.MAX_VALUE) Long.MAX_VALUE else (availableFreeBytes * 0.98).toLong()
            val totalUncompressed = headers.sumOf { it.uncompressedSize.coerceAtLeast(0L) }
            if (maxAllowed != Long.MAX_VALUE && totalUncompressed > maxAllowed) {
                return ArchiveResult.Error("Not enough free space to extract archive.")
            }

            if (!destDir.exists()) destDir.mkdirs()
            val canonicalBase = destDir.canonicalPath + File.separator
            var bytesExtracted = 0L

            for (header in headers) {
                val entryName = header.fileName
                if (!isSafeArchiveEntryPath(destDir, entryName)) {
                    return ArchiveResult.Error("Unsafe archive path rejected: $entryName", extracted)
                }
                onProgress(entryName, extracted + 1)
                zip.extractFile(header, destDir.absolutePath)
                val outTarget = File(destDir, entryName)
                if (outTarget.isFile) {
                    bytesExtracted += outTarget.length()
                    if (maxAllowed != Long.MAX_VALUE && bytesExtracted > maxAllowed) {
                        outTarget.delete()
                        return ArchiveResult.Error("Not enough free space to extract archive.", extracted)
                    }
                }
                extracted++
            }
            ArchiveResult.Success(destDir.absolutePath, extracted)
        } catch (ze: ZipException) {
            if (ze.type == ZipException.Type.WRONG_PASSWORD) {
                ArchiveResult.WrongPassword("Wrong password. Please try again.")
            } else {
                ArchiveResult.Error(
                    "This archive is damaged and can't be extracted. $extracted files were extracted before the error.",
                    extracted
                )
            }
        } catch (e: Exception) {
            ArchiveResult.Error(
                "This archive is damaged and can't be extracted. $extracted files were extracted before the error.",
                extracted
            )
        }
    }

    private fun extractTar(
        archiveFile: File,
        destDir: File,
        isGzip: Boolean,
        availableFreeBytes: Long,
        onProgress: (String, Int) -> Unit
    ): ArchiveResult {
        var extracted = 0
        return try {
            if (!destDir.exists()) destDir.mkdirs()
            var bytesWritten = 0L
            val maxAllowed = if (availableFreeBytes == Long.MAX_VALUE) Long.MAX_VALUE else (availableFreeBytes * 0.98).toLong()

            FileInputStream(archiveFile).use { fis ->
                val buffered = BufferedInputStream(fis)
                val tarStream = if (isGzip) {
                    TarArchiveInputStream(GzipCompressorInputStream(buffered))
                } else {
                    TarArchiveInputStream(buffered)
                }
                tarStream.use { tar ->
                    var entry: TarArchiveEntry? = tar.nextEntry
                    val buffer = ByteArray(64 * 1024)
                    while (entry != null) {
                        if (!isSafeArchiveEntryPath(destDir, entry.name)) {
                            return ArchiveResult.Error("Unsafe archive path rejected: ${entry.name}", extracted)
                        }
                        val outFile = File(destDir, entry.name)
                        if (entry.isSymbolicLink) {
                            entry = tar.nextEntry
                            continue
                        }
                        if (entry.isDirectory) {
                            outFile.mkdirs()
                        } else {
                            if (maxAllowed != Long.MAX_VALUE && bytesWritten + entry.size > maxAllowed) {
                                return ArchiveResult.Error("Not enough free space to extract archive.", extracted)
                            }
                            outFile.parentFile?.mkdirs()
                            FileOutputStream(outFile).use { fos ->
                                while (true) {
                                    val read = tar.read(buffer)
                                    if (read <= 0) break
                                    bytesWritten += read
                                    if (maxAllowed != Long.MAX_VALUE && bytesWritten > maxAllowed) {
                                        return ArchiveResult.Error("Not enough free space to extract archive.", extracted)
                                    }
                                    fos.write(buffer, 0, read)
                                }
                            }
                            if (entry.modTime != null) {
                                outFile.setLastModified(entry.modTime.time)
                            }
                            extracted++
                            onProgress(entry.name, extracted)
                        }
                        entry = tar.nextEntry
                    }
                }
            }
            ArchiveResult.Success(destDir.absolutePath, extracted)
        } catch (e: Exception) {
            ArchiveResult.Error(
                "This archive is damaged and can't be extracted. $extracted files were extracted before the error.",
                extracted
            )
        }
    }

    fun isSafeArchiveEntryPath(destDir: File, entryName: String): Boolean {
        val normalized = entryName.replace('\\', '/')
        if (normalized.startsWith("/") || normalized.split('/').any { it == ".." }) {
            return false
        }
        val target = File(destDir, normalized)
        val baseCanonical = destDir.canonicalPath
        val targetCanonical = target.canonicalPath
        return targetCanonical.startsWith(baseCanonical + File.separator) || targetCanonical == baseCanonical
    }
}
