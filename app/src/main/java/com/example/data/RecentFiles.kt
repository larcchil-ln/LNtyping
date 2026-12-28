package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject

data class RecentFile(val uri: String, val name: String, val mime: String, val openedAt: Long)

/** Files opened through Import, newest first. Only the link is kept, not a copy. */
object RecentFiles {
    private const val MAX = 20

    private fun prefs(context: Context) = context.getSharedPreferences("recent_files", Context.MODE_PRIVATE)

    fun load(context: Context): List<RecentFile> = runCatching {
        val array = JSONArray(prefs(context).getString("list", "[]"))
        List(array.length()) { i ->
            val o = array.getJSONObject(i)
            RecentFile(o.getString("uri"), o.getString("name"), o.getString("mime"), o.getLong("at"))
        }
    }.getOrDefault(emptyList())

    private fun save(context: Context, files: List<RecentFile>) {
        val array = JSONArray()
        files.forEach {
            array.put(JSONObject().put("uri", it.uri).put("name", it.name).put("mime", it.mime).put("at", it.openedAt))
        }
        prefs(context).edit().putString("list", array.toString()).apply()
    }

    fun add(context: Context, uri: Uri) {
        // Without this the link stops working after the app restarts.
        runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        val name = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            }
        }.getOrNull() ?: "File"
        val mime = context.contentResolver.getType(uri).orEmpty()
        val entry = RecentFile(uri.toString(), name, mime, System.currentTimeMillis())
        save(context, (listOf(entry) + load(context).filter { it.uri != entry.uri }).take(MAX))
    }

    fun remove(context: Context, uri: String) = save(context, load(context).filter { it.uri != uri })
}
