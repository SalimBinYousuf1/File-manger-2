package com.example.util

import com.example.domain.model.FileCategory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

object Formatters {
    private val fullDateTimeFmt = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault())
    private val dateOnlyFmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    private val monthDayFmt = SimpleDateFormat("MMM d", Locale.getDefault())
    private val timeOnlyFmt = SimpleDateFormat("h:mm a", Locale.getDefault())
    private val tokenDateFmt = SimpleDateFormat("yyyyMMdd", Locale.getDefault())

    fun formatBytesBinary(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt().coerceIn(0, units.lastIndex)
        val value = bytes / 1024.0.pow(digitGroups.toDouble())
        return if (digitGroups == 0) {
            "$bytes B"
        } else if (value >= 100) {
            String.format(Locale.getDefault(), "%.0f %s", value, units[digitGroups])
        } else {
            String.format(Locale.getDefault(), "%.1f %s", value, units[digitGroups])
        }
    }

    fun formatBytesDecimal(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (log10(bytes.toDouble()) / log10(1000.0)).toInt().coerceIn(0, units.lastIndex)
        val value = bytes / 1000.0.pow(digitGroups.toDouble())
        return if (digitGroups == 0) {
            "$bytes B"
        } else if (value >= 100) {
            String.format(Locale.getDefault(), "%.0f %s", value, units[digitGroups])
        } else {
            String.format(Locale.getDefault(), "%.1f %s", value, units[digitGroups])
        }
    }

    fun formatShortDateTime(millis: Long): String = synchronized(fullDateTimeFmt) {
        fullDateTimeFmt.format(Date(millis))
    }

    fun formatDateOnly(millis: Long): String = synchronized(dateOnlyFmt) {
        dateOnlyFmt.format(Date(millis))
    }

    fun formatRecentTimestamp(millis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val calNow = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val calThen = Calendar.getInstance().apply { timeInMillis = millis }
        val isSameDay = calNow.get(Calendar.YEAR) == calThen.get(Calendar.YEAR) &&
            calNow.get(Calendar.DAY_OF_YEAR) == calThen.get(Calendar.DAY_OF_YEAR)
        return if (isSameDay) {
            synchronized(timeOnlyFmt) { timeOnlyFmt.format(Date(millis)) }
        } else {
            synchronized(monthDayFmt) { monthDayFmt.format(Date(millis)) }
        }
    }

    fun formatTokenDate(millis: Long): String = synchronized(tokenDateFmt) {
        tokenDateFmt.format(Date(millis))
    }

    fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
        }
    }

    fun computeUsedPercent(usedBytes: Long, totalBytes: Long): Int {
        if (totalBytes <= 0L) return 0
        return floor((usedBytes.toDouble() / totalBytes.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    }
}

sealed interface NameValidationResult {
    data object Valid : NameValidationResult
    data class Invalid(val errorMessage: String) : NameValidationResult
}

object FileNameValidator {
    private val forbiddenChars = setOf('/', '\\', ':', '*', '?', '"', '<', '>', '|')

    fun validate(rawName: String): NameValidationResult {
        val trimmed = rawName.trim()
        if (trimmed.isEmpty()) {
            return NameValidationResult.Invalid("Name can't be empty.")
        }
        if (trimmed == "." || trimmed == "..") {
            return NameValidationResult.Invalid("Folder names can't be '.' or '..'.")
        }
        if (trimmed.any { it in forbiddenChars || it.code < 32 }) {
            return NameValidationResult.Invalid("Folder names can't contain / \\ : * ? \" < > |")
        }
        if (trimmed.toByteArray(Charsets.UTF_8).size > 255) {
            return NameValidationResult.Invalid("Name is longer than 255 bytes.")
        }
        return NameValidationResult.Valid
    }

    fun computeKeepBothName(existingNames: Set<String>, desiredName: String): String {
        if (desiredName !in existingNames) return desiredName
        val dotIdx = desiredName.lastIndexOf('.')
        val hasExt = dotIdx > 0
        val base = if (hasExt) desiredName.substring(0, dotIdx) else desiredName
        val ext = if (hasExt) desiredName.substring(dotIdx) else ""
        var counter = 2
        while (true) {
            val candidate = "$base ($counter)$ext"
            if (candidate !in existingNames) return candidate
            counter++
        }
    }

    fun applyBatchRenamePattern(
        pattern: String,
        originalName: String,
        modifiedAt: Long,
        indexNumber: Int,
        padding: Int
    ): String {
        val dotIdx = originalName.lastIndexOf('.')
        val hasExt = dotIdx > 0
        val nameNoExt = if (hasExt) originalName.substring(0, dotIdx) else originalName
        val ext = if (hasExt) originalName.substring(dotIdx + 1) else ""
        val paddedNum = indexNumber.toString().padStart(padding.coerceIn(1, 6), '0')
        val dateToken = Formatters.formatTokenDate(modifiedAt)

        var result = pattern
            .replace("{name}", nameNoExt)
            .replace("{n}", paddedNum)
            .replace("{date}", dateToken)
            .replace("{ext}", ext)

        if (!pattern.contains("{ext}") && ext.isNotEmpty() && !result.endsWith(".$ext", ignoreCase = true)) {
            result = "$result.$ext"
        }
        return result
    }
}

object CategoryDetector {
    private val imageExts = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "dng", "svg")
    private val videoExts = setOf("mp4", "mkv", "mov", "avi", "webm", "3gp", "m4v", "ts")
    private val audioExts = setOf("mp3", "m4a", "wav", "flac", "ogg", "aac", "opus", "wma")
    private val docExts = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "csv", "json", "xml", "html", "rtf", "odt")
    private val archiveExts = setOf("zip", "tar", "gz", "tgz", "rar", "7z", "bz2", "xz")
    private val appExts = setOf("apk", "apks", "xapk", "aab")

    fun detectCategory(fileName: String, mimeType: String, isDirectory: Boolean): FileCategory {
        if (isDirectory) return FileCategory.FOLDERS
        val ext = fileName.substringAfterLast('.', "").lowercase()
        val mime = mimeType.lowercase()
        return when {
            ext in imageExts || mime.startsWith("image/") -> FileCategory.IMAGES
            ext in videoExts || mime.startsWith("video/") -> FileCategory.VIDEOS
            ext in audioExts || mime.startsWith("audio/") -> FileCategory.AUDIO
            ext in appExts || mime == "application/vnd.android.package-archive" -> FileCategory.APPS
            ext in archiveExts || mime.contains("zip") || mime.contains("tar") || mime.contains("compressed") -> FileCategory.ARCHIVES
            ext in docExts || mime.startsWith("text/") || mime.contains("pdf") || mime.contains("document") || mime.contains("spreadsheet") -> FileCategory.DOCUMENTS
            else -> FileCategory.OTHER
        }
    }

    fun guessMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "heic", "heif" -> "image/heic"
            "mp4" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "mov" -> "video/quicktime"
            "webm" -> "video/webm"
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            "wav" -> "audio/wav"
            "flac" -> "audio/flac"
            "ogg" -> "audio/ogg"
            "pdf" -> "application/pdf"
            "txt", "md", "log" -> "text/plain"
            "csv" -> "text/csv"
            "json" -> "application/json"
            "xml" -> "application/xml"
            "html", "htm" -> "text/html"
            "doc" -> "application/msword"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "xls" -> "application/vnd.ms-excel"
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "ppt" -> "application/vnd.ms-powerpoint"
            "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            "zip" -> "application/zip"
            "tar" -> "application/x-tar"
            "gz", "tgz" -> "application/gzip"
            "rar" -> "application/vnd.rar"
            "7z" -> "application/x-7z-compressed"
            "apk" -> "application/vnd.android.package-archive"
            else -> "application/octet-stream"
        }
    }

    fun isSupportedExtractArchive(fileName: String): Boolean {
        val lower = fileName.lowercase()
        return lower.endsWith(".zip") || lower.endsWith(".tar") || lower.endsWith(".tar.gz") || lower.endsWith(".tgz")
    }

    fun isUnsupportedArchive(fileName: String): Boolean {
        val lower = fileName.lowercase()
        return lower.endsWith(".rar") || lower.endsWith(".7z")
    }
}
