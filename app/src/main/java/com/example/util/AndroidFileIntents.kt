package com.example.util

import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.R
import com.example.domain.model.FileNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object AndroidFileIntents {

    fun toShareableUri(context: Context, node: FileNode): Uri {
        return if (node.isSafUri) {
            Uri.parse(node.path)
        } else {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                File(node.path)
            )
        }
    }

    fun openFile(context: Context, node: FileNode): Boolean {
        if (!node.isSafUri) {
            val f = File(node.path)
            if (!f.exists()) return false
        }
        return runCatching {
            val uri = toShareableUri(context, node)
            val mime = node.mimeType.ifBlank { CategoryDetector.guessMimeType(node.name) }
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun shareFiles(context: Context, nodes: List<FileNode>): Boolean {
        val shareable = nodes.filter { it.isSafUri || File(it.path).isFile }
        if (shareable.isEmpty()) return false
        return runCatching {
            val uris = ArrayList(shareable.map { toShareableUri(context, it) })
            val intent = if (uris.size == 1) {
                val node = shareable.first()
                Intent(Intent.ACTION_SEND).apply {
                    type = node.mimeType.ifBlank { "*/*" }
                    putExtra(Intent.EXTRA_STREAM, uris.first())
                }
            } else {
                Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "*/*"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                }
            }
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            val chooser = Intent.createChooser(intent, context.getString(R.string.share))
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    suspend fun setAsWallpaper(context: Context, node: FileNode): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val wm = WallpaperManager.getInstance(context)
            val maxDim = maxOf(wm.desiredMinimumWidth, wm.desiredMinimumHeight, 2560).coerceAtMost(4096)

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            if (node.isSafUri) {
                context.contentResolver.openInputStream(Uri.parse(node.path))?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
            } else {
                BitmapFactory.decodeFile(node.path, bounds)
            }

            var sampleSize = 1
            if (bounds.outWidth > maxDim || bounds.outHeight > maxDim) {
                var w = bounds.outWidth
                var h = bounds.outHeight
                while (w / sampleSize > maxDim || h / sampleSize > maxDim) {
                    sampleSize *= 2
                }
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = if (node.isSafUri) {
                context.contentResolver.openInputStream(Uri.parse(node.path))?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                }
            } else {
                BitmapFactory.decodeFile(node.path, decodeOpts)
            } ?: return@withContext false

            try {
                wm.setBitmap(bitmap)
            } finally {
                bitmap.recycle()
            }
            true
        }.getOrDefault(false)
    }

    fun openAllFilesAccessSettings(context: Context) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } else {
                openAppDetailsSettings(context)
            }
        }.onFailure {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        }
    }

    fun openAppDetailsSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }

    fun openNotificationChannelSettings(context: Context) {
        runCatching {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
            } else {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun openUrl(context: Context, url: String) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun composeEmail(context: Context, address: String, subject: String) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:$address")
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }

    fun shareAppText(context: Context) {
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "Check out File Manager: https://play.google.com/store/apps/details?id=${context.packageName}")
            }
            context.startActivity(Intent.createChooser(intent, context.getString(R.string.app_name)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
