package com.faqxd.livesub.android.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Small persistent user glossary for names and recurring terminology. */
class GlossaryRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("nabd_glossary", Context.MODE_PRIVATE)

    @Synchronized
    fun all(): List<GlossaryEntry> {
        val raw = prefs.getString(KEY, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                val item = array.optJSONObject(i) ?: return@mapNotNull null
                val source = item.optString("source").trim()
                val translation = item.optString("translation").trim()
                if (source.isBlank() || translation.isBlank()) null else GlossaryEntry(source, translation)
            }
        } catch (_: Exception) { emptyList() }
    }

    @Synchronized
    fun put(entry: GlossaryEntry) {
        val source = entry.source.trim()
        val translation = entry.translation.trim()
        if (source.isBlank() || translation.isBlank()) return
        val updated = all().filterNot { it.source.equals(source, ignoreCase = true) } + GlossaryEntry(source, translation)
        save(updated)
    }

    @Synchronized
    fun remove(source: String) = save(all().filterNot { it.source.equals(source.trim(), ignoreCase = true) })

    @Synchronized
    fun clear() = prefs.edit().remove(KEY).apply()

    private fun save(entries: List<GlossaryEntry>) {
        val array = JSONArray()
        entries.take(MAX_ENTRIES).forEach { array.put(JSONObject().put("source", it.source).put("translation", it.translation)) }
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    companion object {
        private const val KEY = "entries_json"
        const val MAX_ENTRIES = 1000
    }
}
