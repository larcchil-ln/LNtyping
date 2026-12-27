package com.example.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper

/** Turns a picked file into (title, text). Call off the main thread. */
object DocumentImporter {

    private const val MAX_FILE_BYTES = 30 * 1024 * 1024
    private const val MAX_CHARS = 200_000

    fun read(context: Context, uri: Uri): Result<Pair<String, String>> = runCatching {
        val name = displayName(context, uri) ?: "Imported Draft"
        val mimeExtension = context.contentResolver.getType(uri)
            ?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
        val extension = name.substringAfterLast('.', "").ifBlank { mimeExtension.orEmpty() }.lowercase()
        val bytes = context.contentResolver.openInputStream(uri)
            ?.use { OfficeTextExtractor.readLimited(it, MAX_FILE_BYTES) }
            ?: error("File tidak bisa dibuka")
        val text = if (extension == "pdf") {
            pdf(context, bytes)
        } else {
            OfficeTextExtractor.extract(extension, bytes)
        }
        if (text.isBlank()) error("Tidak ada teks di file ini (PDF hasil scan belum didukung)")
        name.substringBeforeLast('.').ifBlank { "Imported Draft" } to text.take(MAX_CHARS)
    }

    private fun pdf(context: Context, bytes: ByteArray): String {
        PDFBoxResourceLoader.init(context.applicationContext)
        return PDDocument.load(bytes).use { PDFTextStripper().getText(it) }.trim()
    }

    private fun displayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
        }
    }.getOrNull()
}
