package com.vicenav.gta6.data

import android.content.Context
import com.google.android.gms.maps.model.LatLng
import org.json.JSONArray
import org.json.JSONObject

/**
 * Stores user-reported road hazards (Police, Traffic Jam, Roadworks, Accident)
 * with automatic 90-minute expiry so stale reports clean up automatically.
 */
class RoadHazardsRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("gta6_road_hazards", Context.MODE_PRIVATE)
    private val expiryMs = 90 * 60 * 1000L

    fun loadActive(): List<RoadHazard> {
        val raw = prefs.getString("hazards_json", null) ?: return emptyList()
        val now = System.currentTimeMillis()
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<RoadHazard>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val ts = o.optLong("createdAtMs", now)
                if (now - ts <= expiryMs) {
                    val type = runCatching { HazardType.valueOf(o.getString("type")) }.getOrNull() ?: continue
                    list.add(
                        RoadHazard(
                            id = o.getString("id"),
                            type = type,
                            position = LatLng(o.getDouble("lat"), o.getDouble("lng")),
                            label = o.optString("label", type.labelZh),
                            createdAtMs = ts,
                            isAutoFromTraffic = false
                        )
                    )
                }
            }
            list
        }.getOrDefault(emptyList())
    }

    fun saveUserReported(hazards: List<RoadHazard>) {
        val userOnly = hazards.filter { !it.isAutoFromTraffic }
        val arr = JSONArray()
        userOnly.forEach { h ->
            arr.put(JSONObject().apply {
                put("id", h.id)
                put("type", h.type.name)
                put("lat", h.position.latitude)
                put("lng", h.position.longitude)
                put("label", h.label)
                put("createdAtMs", h.createdAtMs)
            })
        }
        prefs.edit().putString("hazards_json", arr.toString()).apply()
    }
}
