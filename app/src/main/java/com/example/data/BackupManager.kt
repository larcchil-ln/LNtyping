package com.example.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.zip.*

/** Offline backup: one .zip with notes, quotes, settings, locks, reminders and images. */
object BackupManager {
    private val PREFS = listOf("home", "card_styles", "reminders", "note_locks", "stripes")
    private val DIRS = listOf("attachments", "card_bg")
    private const val ROOT = "{FILES}"

    private fun encode(c: Context, v: Any) = JSONObject().apply {
        when (v) {
            is String -> put("t", "s").put("v", v.replace(c.filesDir.absolutePath, ROOT))
            is Boolean -> put("t", "b").put("v", v)
            is Int -> put("t", "i").put("v", v)
            is Long -> put("t", "l").put("v", v)
            is Float -> put("t", "f").put("v", v.toDouble())
            is Set<*> -> put("t", "set").put("v", JSONArray(v.toList()))
        }
    }

    private fun decode(c: Context, o: JSONObject): Any = when (o.getString("t")) {
        "s" -> o.getString("v").replace(ROOT, c.filesDir.absolutePath)
        "b" -> o.getBoolean("v")
        "i" -> o.getInt("v")
        "l" -> o.getLong("v")
        "f" -> o.getDouble("v").toFloat()
        else -> o.getJSONArray("v").let { a -> List(a.length()) { a.getString(it) }.toSet() }
    }

    private fun map(c: Context, values: Map<String, Any?>) =
        JSONObject().also { o -> values.forEach { (k, v) -> if (v != null) o.put(k, encode(c, v)) } }

    private fun read(c: Context, o: JSONObject) = o.keys().asSequence().associateWith { decode(c, o.getJSONObject(it)) }

    suspend fun backup(c: Context, uri: Uri): Int {
        val db = AppDatabase.getInstance(c)
        val root = c.filesDir.absolutePath
        val docs = db.documentDao().getAllSnapshot()
        val json = JSONObject().put("app", "LNtyping").put("version", 1)
        json.put("documents", JSONArray(docs.map { d ->
            JSONObject().put("id", d.id).put("title", d.title).put("content", d.content.replace(root, ROOT))
                .put("createdAt", d.createdAt).put("updatedAt", d.updatedAt).put("words", d.wordCount)
                .put("chars", d.charCount).put("favorite", d.isFavorite).put("titleStyle", d.titleStyle)
        }))
        json.put("quotes", JSONArray(db.quoteDao().getAllSnapshot().map { q ->
            JSONObject().put("id", q.id).put("text", q.text).put("author", q.author)
                .put("source", q.sourceDocumentId ?: -1L).put("sourceTitle", q.sourceTitle)
                .put("favorite", q.isFavorite).put("createdAt", q.createdAt)
        }))
        PREFS.forEach { json.put(it, map(c, c.getSharedPreferences(it, Context.MODE_PRIVATE).all)) }
        json.put("settings", map(c, SettingsRepository(c).exportRaw()))
        ZipOutputStream(checkNotNull(c.contentResolver.openOutputStream(uri, "wt"))).use { zip ->
            zip.putNextEntry(ZipEntry("data.json"))
            zip.write(json.toString().toByteArray())
            DIRS.forEach { dir ->
                File(c.filesDir, dir).walkTopDown().filter { it.isFile }.forEach { f ->
                    zip.putNextEntry(ZipEntry("files/" + f.relativeTo(c.filesDir).path))
                    f.inputStream().use { it.copyTo(zip) }
                }
            }
        }
        return docs.size
    }

    /** Replaces all current data. The file is fully read and checked before anything is touched. */
    suspend fun restore(c: Context, uri: Uri) {
        val tmp = File(c.cacheDir, "restore").apply { deleteRecursively(); mkdirs() }
        ZipInputStream(checkNotNull(c.contentResolver.openInputStream(uri))).use { zip ->
            generateSequence { zip.nextEntry }.forEach { e ->
                val out = File(tmp, e.name)
                require(out.canonicalPath.startsWith(tmp.canonicalPath + File.separator)) { "File tidak valid" }
                out.parentFile?.mkdirs()
                out.outputStream().use { zip.copyTo(it) }
            }
        }
        val data = File(tmp, "data.json")
        require(data.exists()) { "Ini bukan file backup LNtyping" }
        val json = JSONObject(data.readText())
        require(json.optString("app") == "LNtyping" && json.optInt("version") == 1) { "Versi backup tidak didukung" }
        fun list(key: String) = json.getJSONArray(key).let { a -> List(a.length()) { a.getJSONObject(it) } }
        val docs = list("documents").map {
            DocumentEntity(it.getLong("id"), it.getString("title"), it.getString("content").replace(ROOT, c.filesDir.absolutePath),
                it.getLong("createdAt"), it.getLong("updatedAt"), it.getInt("words"), it.getInt("chars"),
                it.getBoolean("favorite"), it.getString("titleStyle"))
        }
        val quotes = list("quotes").map {
            QuoteEntity(it.getLong("id"), it.getString("text"), it.getString("author"), it.getLong("source").takeIf { s -> s >= 0 },
                it.getString("sourceTitle"), it.getBoolean("favorite"), it.getLong("createdAt"))
        }
        val prefs = PREFS.associateWith { read(c, json.getJSONObject(it)) }
        val settings = read(c, json.getJSONObject("settings"))

        // Files first, so a full disk fails before the notes are replaced.
        File(tmp, "files").takeIf { it.exists() }?.copyRecursively(c.filesDir, overwrite = true)
        val db = AppDatabase.getInstance(c)
        db.withTransaction {
            db.documentDao().deleteAll()
            db.quoteDao().deleteAll()
            docs.forEach { db.documentDao().insert(it) }
            quotes.forEach { db.quoteDao().insert(it) }
        }
        Reminders.all(c).forEach { Reminders.remove(c, it.id) }
        prefs.forEach { (name, values) ->
            val edit = c.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear()
            values.forEach { (k, v) ->
                when (v) {
                    is String -> edit.putString(k, v)
                    is Boolean -> edit.putBoolean(k, v)
                    is Int -> edit.putInt(k, v)
                    is Long -> edit.putLong(k, v)
                    is Float -> edit.putFloat(k, v)
                    is Set<*> -> edit.putStringSet(k, v.map { it.toString() }.toSet())
                }
            }
            edit.commit()
        }
        SettingsRepository(c).importRaw(settings)
        Reminders.all(c).forEach { Reminders.schedule(c, it) }
        tmp.deleteRecursively()
    }
}
