package com.example.util

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Persists images and GIFs picked via Android's zero-permission Photo Picker into app-private
 * storage so attachments remain readable across app restarts without broad storage permissions.
 */
object MediaStorageHelper {

    suspend fun copyPickedMediaToInternalStorage(
        context: Context,
        sourceUri: Uri,
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(sourceUri) ?: "image/jpeg"
            val ext = MimeTypeMap.getSingleton()
                .getExtensionFromMimeType(mimeType)
                ?.lowercase()
                ?.takeIf { it in setOf("jpg", "jpeg", "png", "gif", "webp") }
                ?: if (mimeType.contains("gif")) "gif" else "jpg"

            val dir = File(context.filesDir, "attachments").apply { mkdirs() }
            val prefix = if (ext == "gif") "GIF" else "IMG"
            val file = File(dir, "${prefix}_${UUID.randomUUID().toString().take(8)}.$ext")

            val input = resolver.openInputStream(sourceUri)
                ?: throw IllegalStateException("Could not open selected image")
            input.use { src ->
                file.outputStream().use { dst ->
                    src.copyTo(dst)
                }
            }
            val label = if (ext == "gif") "GIF" else "Image"
            label to file.absolutePath
        }
    }
}
