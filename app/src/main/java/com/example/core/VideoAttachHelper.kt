package com.example.core

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class AttachedVideo(
    val uri: Uri,
    val displayName: String,
    val durationLabel: String,
    val sizeLabel: String,
    val previewFrame: Bitmap?
)

suspend fun inspectPickedVideo(context: Context, uri: Uri): AttachedVideo = withContext(Dispatchers.IO) {
    var name = "creator_video.mp4"
    var sizeBytes = 0L

    try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) name = cursor.getString(nameIdx)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
    } catch (_: Exception) {
    }

    var durationMs = 0L
    var frameBitmap: Bitmap? = null
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(context, uri)
        durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        val rawFrame = retriever.getFrameAtTime(
            (durationMs * 500L).coerceAtMost(2_000_000L),
            MediaMetadataRetriever.OPTION_CLOSEST_SYNC
        ) ?: retriever.frameAtTime
        if (rawFrame != null) {
            val maxDim = 768
            val scale = minOf(1f, maxDim.toFloat() / maxOf(rawFrame.width, rawFrame.height).coerceAtLeast(1))
            frameBitmap = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    rawFrame,
                    (rawFrame.width * scale).toInt().coerceAtLeast(1),
                    (rawFrame.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                rawFrame
            }
        }
    } catch (_: Exception) {
    } finally {
        try {
            retriever.release()
        } catch (_: Exception) {
        }
    }

    val totalSec = durationMs / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val durationLabel = if (durationMs > 0) String.format(Locale.US, "%d:%02d", mins, secs) else "Video"
    val sizeMb = sizeBytes / (1024.0 * 1024.0)
    val sizeLabel = if (sizeBytes > 0) String.format(Locale.US, "%.1f MB", sizeMb) else ""

    AttachedVideo(
        uri = uri,
        displayName = name,
        durationLabel = durationLabel,
        sizeLabel = sizeLabel,
        previewFrame = frameBitmap
    )
}

fun sharePostWithOptionalVideo(
    context: Context,
    title: String,
    description: String,
    tags: List<String>,
    videoUri: Uri? = null,
    targetPlatform: String = "all"
) {
    val tagsLine = if (tags.isNotEmpty()) {
        tags.joinToString(" ") { t -> if (t.startsWith("#")) t else "#${t.replace(" ", "")}" }
    } else ""
    val shareText = buildString {
        appendLine(title)
        if (description.isNotBlank()) {
            appendLine()
            appendLine(description)
        }
        if (tagsLine.isNotBlank()) {
            appendLine()
            appendLine(tagsLine)
        }
    }.trim()

    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("CreatorPilot Post", shareText))

    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        if (videoUri != null) {
            type = "video/*"
            putExtra(Intent.EXTRA_STREAM, videoUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } else {
            type = "text/plain"
        }
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, shareText)

        when (targetPlatform.lowercase()) {
            "youtube" -> setPackage("com.google.android.youtube")
            "tiktok" -> setPackage("com.zhiliaoapp.musically")
            "instagram" -> setPackage("com.instagram.android")
        }
    }

    val chooser = if (targetPlatform.lowercase() in setOf("youtube", "tiktok", "instagram")) {
        sendIntent
    } else {
        Intent.createChooser(sendIntent, "Upload / Share Post")
    }

    try {
        context.startActivity(chooser)
        Toast.makeText(context, "Title, description & tags copied — ready to paste!", Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
        // Fallback to general chooser if specific app isn't installed
        val fallback = Intent(Intent.ACTION_SEND).apply {
            if (videoUri != null) {
                type = "video/*"
                putExtra(Intent.EXTRA_STREAM, videoUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                type = "text/plain"
            }
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(fallback, "Upload / Share Post"))
        Toast.makeText(context, "Caption & tags copied — choose an app to upload!", Toast.LENGTH_SHORT).show()
    }
}

fun copyTextToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
}
