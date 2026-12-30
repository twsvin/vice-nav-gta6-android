package com.vicenav.gta6.data

import android.content.Context
import com.google.android.gms.maps.model.LatLng
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists user-saved Favorite Places / Waypoints in SharedPreferences,
 * preserving each place's custom name, chosen GTA 6 icon type, and Index tab!
 */
class SavedPlacesRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("gta6_saved_places", Context.MODE_PRIVATE)

    fun loadAll(): List<Gta6Blip> {
        val raw = prefs.getString("saved_list_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val result = mutableListOf<Gta6Blip>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val blipType = runCatching {
                    Gta6BlipType.valueOf(o.optString("type", Gta6BlipType.CUSTOM_WAYPOINT.name))
                }.getOrDefault(Gta6BlipType.CUSTOM_WAYPOINT)
                val tab = runCatching {
                    Gta6IndexTab.valueOf(o.optString("tab", blipType.defaultTab.name))
                }.getOrDefault(blipType.defaultTab)
                result.add(
                    Gta6Blip(
                        id = o.getString("id"),
                        title = o.getString("title"),
                        subtitle = o.optString("subtitle", ""),
                        position = LatLng(o.getDouble("lat"), o.getDouble("lng")),
                        type = blipType,
                        tab = tab,
                        letterBadge = o.optString("letterBadge").ifBlank { null },
                        isNew = false,
                        placeId = o.optString("placeId").ifBlank { null }
                    )
                )
            }
            result
        }.getOrDefault(emptyList())
    }

    fun saveAll(places: List<Gta6Blip>) {
        val arr = JSONArray()
        places.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("title", p.title)
                put("subtitle", p.subtitle)
                put("lat", p.position.latitude)
                put("lng", p.position.longitude)
                put("type", p.type.name)
                put("tab", p.tab.name)
                put("letterBadge", p.letterBadge ?: "")
                put("placeId", p.placeId ?: "")
            })
        }
        prefs.edit().putString("saved_list_json", arr.toString()).apply()
    }
}
