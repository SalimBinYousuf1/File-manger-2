package com.example.data.fs

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import com.example.domain.model.FileCategory
import com.example.domain.model.FileNode
import com.example.domain.model.SortConfig
import com.example.domain.model.SortOption
import com.example.domain.model.StorageVolumeInfo
import com.example.util.CategoryDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class InstalledAppItem(
    val packageName: String,
    val appName: String,
    val apkPath: String,
    val apkSize: Long,
    val versionCode: Long
)

class VolumeResolver(private val context: Context) {

    fun hasAllFilesAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasMediaAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun getInternalRootPath(): String = Environment.getExternalStorageDirectory().absolutePath

    fun getInternalDownloadsPath(): String =
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).absolutePath

    fun isLimitedAndroidRestrictedPath(path: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        val normalized = path.trimEnd('/')
        val internalRoot = getInternalRootPath().trimEnd('/')
        return normalized.equals("$internalRoot/Android/data", ignoreCase = true) ||
            normalized.equals("$internalRoot/Android/obb", ignoreCase = true) ||
            normalized.startsWith("$internalRoot/Android/data/", ignoreCase = true) ||
            normalized.startsWith("$internalRoot/Android/obb/", ignoreCase = true)
    }

    suspend fun getVolumes(safTreeUris: Set<String>): List<StorageVolumeInfo> = withContext(Dispatchers.IO) {
        val result = mutableListOf<StorageVolumeInfo>()
        val internalDir = Environment.getExternalStorageDirectory()
        val internalStats = runCatching { StatFs(internalDir.absolutePath) }.getOrNull()
        val total = internalStats?.totalBytes ?: 0L
        val free = internalStats?.availableBytes ?: 0L
        result.add(
            StorageVolumeInfo(
                id = "internal",
                name = "Internal Storage",
                rootPath = internalDir.absolutePath,
                totalBytes = total,
                usedBytes = (total - free).coerceAtLeast(0L),
                freeBytes = free,
                isRemovable = false,
                isCloudOrSaf = false,
                isReadOnly = !internalDir.canWrite() && !hasAllFilesAccess()
            )
        )

        // Discover removable SD card volumes if mounted
        val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && storageManager != null) {
            val externalDirs = context.getExternalFilesDirs(null)
            storageManager.storageVolumes.forEach { vol ->
                if (!vol.isPrimary && vol.isRemovable) {
                    val dir = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        vol.directory
                    } else {
                        externalDirs.firstOrNull { d ->
                            d != null && Environment.isExternalStorageRemovable(d)
                        }?.let { appDir ->
                            // Walk up from /storage/XXXX/Android/data/<pkg>/files
                            var cur: File? = appDir
                            repeat(4) { cur = cur?.parentFile }
                            cur
                        }
                    }
                    if (dir != null && dir.exists()) {
                        val stats = runCatching { StatFs(dir.absolutePath) }.getOrNull()
                        val sdTotal = stats?.totalBytes ?: 0L
                        val sdFree = stats?.availableBytes ?: 0L
                        result.add(
                            StorageVolumeInfo(
                                id = "sd_${vol.uuid ?: dir.name}",
                                name = vol.getDescription(context) ?: "SD Card",
                                rootPath = dir.absolutePath,
                                totalBytes = sdTotal,
                                usedBytes = (sdTotal - sdFree).coerceAtLeast(0L),
                                freeBytes = sdFree,
                                isRemovable = true,
                                isCloudOrSaf = false,
                                isReadOnly = !dir.canWrite()
                            )
                        )
                    }
                }
            }
        }

        // Connected SAF providers / cloud locations
        safTreeUris.forEachIndexed { idx, uriStr ->
            val uri = runCatching { Uri.parse(uriStr) }.getOrNull() ?: return@forEachIndexed
            val doc = runCatching { DocumentFile.fromTreeUri(context, uri) }.getOrNull()
            if (doc != null && doc.exists()) {
                result.add(
                    StorageVolumeInfo(
                        id = "saf_$idx",
                        name = doc.name ?: "Connected Drive",
                        rootPath = uriStr,
                        totalBytes = 0L,
                        usedBytes = 0L,
                        freeBytes = 0L,
                        isRemovable = false,
                        isCloudOrSaf = true,
                        isReadOnly = !doc.canWrite()
                    )
                )
            }
        }
        result
    }

    suspend fun listFolder(
        volumeId: String,
        folderPath: String,
        showHidden: Boolean,
        sortConfig: SortConfig,
        categoryFilter: FileCategory = FileCategory.ALL
    ): List<FileNode> = withContext(Dispatchers.IO) {
        val rawList = if (volumeId.startsWith("saf_") || folderPath.startsWith("content://")) {
            listSafFolder(volumeId, folderPath, showHidden)
        } else {
            listPathFolder(volumeId, folderPath, showHidden)
        }

        val filtered = if (categoryFilter == FileCategory.ALL) {
            rawList
        } else {
            rawList.filter { it.isDirectory || it.category == categoryFilter }
        }

        sortNodes(filtered, sortConfig)
    }

    private fun listPathFolder(volumeId: String, folderPath: String, showHidden: Boolean): List<FileNode> {
        val dir = File(folderPath)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        if (isLimitedAndroidRestrictedPath(folderPath)) {
            return emptyList()
        }
        val children = dir.listFiles() ?: return emptyList()
        return children.mapNotNull { file ->
            val name = file.name
            if (!showHidden && name.startsWith(".")) return@mapNotNull null
            if (name == ".sawlim-trash") return@mapNotNull null
            fileToNode(volumeId, file, showHidden)
        }
    }

    private fun listSafFolder(volumeId: String, uriString: String, showHidden: Boolean): List<FileNode> {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return emptyList()
        val doc = DocumentFile.fromTreeUri(context, uri) ?: DocumentFile.fromSingleUri(context, uri) ?: return emptyList()
        return doc.listFiles().mapNotNull { child ->
            val name = child.name ?: return@mapNotNull null
            if (!showHidden && name.startsWith(".")) return@mapNotNull null
            val isDir = child.isDirectory
            val mime = child.type ?: if (isDir) "" else CategoryDetector.guessMimeType(name)
            FileNode(
                volumeId = volumeId,
                path = child.uri.toString(),
                name = name,
                isDirectory = isDir,
                size = if (isDir) 0L else child.length(),
                modifiedAt = child.lastModified(),
                createdAt = child.lastModified(),
                mimeType = mime,
                category = CategoryDetector.detectCategory(name, mime, isDir),
                parentPath = uriString,
                itemCount = null,
                isReadOnly = !child.canWrite(),
                isSafUri = true
            )
        }
    }

    fun fileToNode(volumeId: String, file: File, showHidden: Boolean = false): FileNode {
        val isDir = file.isDirectory
        val name = file.name.ifEmpty { file.absolutePath }
        val mime = if (isDir) "" else {
            val ext = file.extension.lowercase()
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                ?: CategoryDetector.guessMimeType(name)
        }
        val limited = isDir && isLimitedAndroidRestrictedPath(file.absolutePath)
        val childCount = if (isDir && !limited) {
            file.list()?.count { entryName ->
                entryName != ".sawlim-trash" && (showHidden || !entryName.startsWith("."))
            }
        } else null

        return FileNode(
            volumeId = volumeId,
            path = file.absolutePath,
            name = name,
            isDirectory = isDir,
            size = if (isDir) 0L else file.length(),
            modifiedAt = file.lastModified(),
            createdAt = file.lastModified(),
            mimeType = mime,
            category = CategoryDetector.detectCategory(name, mime, isDir),
            parentPath = file.parent ?: "",
            itemCount = childCount,
            isLimited = limited,
            isReadOnly = !file.canWrite(),
            isSafUri = false
        )
    }

    fun resolveDocumentFile(uriString: String): DocumentFile? {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return null
        return DocumentFile.fromTreeUri(context, uri) ?: DocumentFile.fromSingleUri(context, uri)
    }

    fun resolveDisplayName(path: String): String {
        if (path.startsWith("content://")) {
            return resolveDocumentFile(path)?.name ?: "Folder"
        }
        return File(path).name.ifEmpty { path }
    }

    fun isLocationWritable(path: String): Boolean {
        if (path.startsWith("content://")) {
            return resolveDocumentFile(path)?.canWrite() == true
        }
        return File(path).canWrite()
    }

    fun sortNodes(nodes: List<FileNode>, config: SortConfig): List<FileNode> {
        val comparator = Comparator<FileNode> { a, b ->
            if (config.foldersFirst && a.isDirectory != b.isDirectory) {
                return@Comparator if (a.isDirectory) -1 else 1
            }
            val cmp = when (config.option) {
                SortOption.NAME -> a.name.compareTo(b.name, ignoreCase = true)
                SortOption.DATE -> a.modifiedAt.compareTo(b.modifiedAt)
                SortOption.SIZE -> a.size.compareTo(b.size)
                SortOption.TYPE -> a.extension.compareTo(b.extension, ignoreCase = true)
                    .let { if (it == 0) a.name.compareTo(b.name, ignoreCase = true) else it }
            }
            if (config.ascending) cmp else -cmp
        }
        return nodes.sortedWith(comparator)
    }

    suspend fun queryMediaStoreCategory(category: FileCategory): List<FileNode> = withContext(Dispatchers.IO) {
        val results = mutableListOf<FileNode>()
        val collectionUri = when (category) {
            FileCategory.IMAGES -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            FileCategory.VIDEOS -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            FileCategory.AUDIO -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            else -> MediaStore.Files.getContentUri("external")
        }

        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.DATA,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.MIME_TYPE
        )

        runCatching {
            context.contentResolver.query(
                collectionUri,
                projection,
                null,
                null,
                "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val dataCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                val modCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)

                var count = 0
                while (cursor.moveToNext() && count < 1000) {
                    val id = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol) ?: continue
                    val rawPath = if (dataCol >= 0) cursor.getString(dataCol) else null
                    val size = cursor.getLong(sizeCol)
                    val mod = cursor.getLong(modCol) * 1000L
                    val mime = cursor.getString(mimeCol) ?: CategoryDetector.guessMimeType(name)
                    val detected = CategoryDetector.detectCategory(name, mime, false)

                    if (category == FileCategory.DOCUMENTS && detected != FileCategory.DOCUMENTS) continue
                    if (category == FileCategory.ARCHIVES && detected != FileCategory.ARCHIVES) continue
                    if (category == FileCategory.APPS && detected != FileCategory.APPS) continue

                    val file = rawPath?.let { File(it) }
                    val usablePath = if (file != null && file.exists()) {
                        file.absolutePath
                    } else {
                        ContentUris.withAppendedId(collectionUri, id).toString()
                    }
                    val isSaf = usablePath.startsWith("content://")
                    results.add(
                        FileNode(
                            volumeId = "internal",
                            path = usablePath,
                            name = name,
                            isDirectory = false,
                            size = size,
                            modifiedAt = mod,
                            createdAt = mod,
                            mimeType = mime,
                            category = detected,
                            parentPath = file?.parent ?: "",
                            isSafUri = isSaf
                        )
                    )
                    count++
                }
            }
        }
        results
    }

    suspend fun getVisibleInstalledApps(): List<InstalledAppItem> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        resolved.mapNotNull { info ->
            val appInfo = info.activityInfo?.applicationInfo ?: return@mapNotNull null
            val pkgName = appInfo.packageName
            val label = pm.getApplicationLabel(appInfo).toString()
            val apkFile = File(appInfo.sourceDir)
            val pkgInfo = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkgName, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkgName, 0)
                }
            }.getOrNull()
            val vCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo?.longVersionCode ?: 0L
            } else {
                @Suppress("DEPRECATION")
                pkgInfo?.versionCode?.toLong() ?: 0L
            }
            InstalledAppItem(
                packageName = pkgName,
                appName = label,
                apkPath = appInfo.sourceDir,
                apkSize = if (apkFile.exists()) apkFile.length() else 0L,
                versionCode = vCode
            )
        }.distinctBy { it.packageName }.sortedBy { it.appName.lowercase() }
    }
}
