package com.vicenav.gta6.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists up to 8 most recent place searches in SharedPreferences (newest first, deduplicated).
 */
class RecentSearchRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadAll(): List<RecentSearchEntry> {
        val raw = prefs.getString(KEY_RECENT_LIST, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val result = mutableListOf<RecentSearchEntry>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val primary = o.optString("primaryText", "").trim()
                if (primary.isEmpty()) continue
                result.add(
                    RecentSearchEntry(
                        primaryText = primary,
                        secondaryText = o.optString("secondaryText", "").trim(),
                        placeId = o.optString("placeId", "").trim().ifBlank { null },
                        timestampMs = o.optLong("timestampMs", 0L)
                    )
                )
            }
            result.take(MAX_RECENT_ENTRIES)
        }.getOrDefault(emptyList())
    }

    fun addOrPromote(entry: RecentSearchEntry): List<RecentSearchEntry> {
        val cleanPrimary = entry.primaryText.trim()
        if (cleanPrimary.isEmpty()) return loadAll()
        val normalized = entry.copy(
            primaryText = cleanPrimary,
            secondaryText = entry.secondaryText.trim(),
            placeId = entry.placeId?.trim()?.ifBlank { null },
            timestampMs = System.currentTimeMillis()
        )
        val existing = loadAll()
        val filtered = existing.filterNot { item -> isSameSearch(item, normalized) }
        val updated = (listOf(normalized) + filtered).take(MAX_RECENT_ENTRIES)
        saveAll(updated)
        return updated
    }

    fun clearAll(): List<RecentSearchEntry> {
        prefs.edit().remove(KEY_RECENT_LIST).apply()
        return emptyList()
    }

    private fun isSameSearch(a: RecentSearchEntry, b: RecentSearchEntry): Boolean {
        if (!a.placeId.isNullOrBlank() && !b.placeId.isNullOrBlank()) {
            return a.placeId == b.placeId
        }
        val samePrimary = a.primaryText.equals(b.primaryText, ignoreCase = true)
        if (!samePrimary) return false
        return a.secondaryText.isBlank() || b.secondaryText.isBlank() ||
            a.secondaryText.equals(b.secondaryText, ignoreCase = true)
    }

    private fun saveAll(entries: List<RecentSearchEntry>) {
        val arr = JSONArray()
        entries.take(MAX_RECENT_ENTRIES).forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("primaryText", e.primaryText)
                    put("secondaryText", e.secondaryText)
                    put("placeId", e.placeId ?: "")
                    put("timestampMs", e.timestampMs)
                }
            )
        }
        prefs.edit().putString(KEY_RECENT_LIST, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "gta6_recent_searches"
        private const val KEY_RECENT_LIST = "recent_list_json"
        private const val MAX_RECENT_ENTRIES = 8
    }
}
