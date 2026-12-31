package com.vicenav.gta6.data

import android.content.Context

class SettingsRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("gta6_vice_nav_prefs", Context.MODE_PRIVATE)

    fun load(): UserSettings {
        val voiceLang = runCatching {
            VoiceLanguage.valueOf(prefs.getString("voiceLanguage", VoiceLanguage.CANTONESE.name)!!)
        }.getOrDefault(VoiceLanguage.CANTONESE)
        val voiceSpeed = runCatching {
            VoiceSpeed.valueOf(prefs.getString("voiceSpeed", VoiceSpeed.NORMAL.name)!!)
        }.getOrDefault(VoiceSpeed.NORMAL)
        val travelMode = runCatching {
            TravelMode.valueOf(prefs.getString("travelMode", TravelMode.DRIVE.name)!!)
        }.getOrDefault(TravelMode.DRIVE)
        val distanceUnit = runCatching {
            DistanceUnit.valueOf(prefs.getString("distanceUnit", DistanceUnit.METRIC.name)!!)
        }.getOrDefault(DistanceUnit.METRIC)
        val mapStyle = runCatching {
            MapVisualStyle.valueOf(prefs.getString("mapStyle", MapVisualStyle.TACTICAL_2D.name)!!)
        }.getOrDefault(MapVisualStyle.TACTICAL_2D)
        val mapDayNightMode = runCatching {
            MapDayNightMode.valueOf(prefs.getString("mapDayNightMode", MapDayNightMode.AUTO.name)!!)
        }.getOrDefault(MapDayNightMode.AUTO)

        return UserSettings(
            voiceEnabled = prefs.getBoolean("voiceEnabled", true),
            voiceLanguage = voiceLang,
            voiceSpeed = voiceSpeed,
            travelMode = travelMode,
            avoidTolls = prefs.getBoolean("avoidTolls", false),
            avoidHighways = prefs.getBoolean("avoidHighways", false),
            avoidFerries = prefs.getBoolean("avoidFerries", false),
            showTrafficLayer = prefs.getBoolean("showTrafficLayer", false),
            showCongestionGlow = prefs.getBoolean("showCongestionGlow", true),
            showTrafficLights = prefs.getBoolean("showTrafficLights", true),
            showCctvCameras = prefs.getBoolean("showCctvCameras", true),
            showPoiBlips = prefs.getBoolean("showPoiBlips", true),
            show3dBuildings = prefs.getBoolean("show3dBuildings", true),
            microBlipsEnabled = prefs.getBoolean("microBlipsEnabled", true),
            keepScreenOn = prefs.getBoolean("keepScreenOn", true),
            distanceUnit = distanceUnit,
            nearbyRadiusMeters = prefs.getInt("nearbyRadiusMeters", 1800),
            mapStyle = mapStyle,
            mapDayNightMode = mapDayNightMode,
            headingUpNavigation = prefs.getBoolean("headingUpNavigation", true),
            pursuitFxEnabled = prefs.getBoolean("pursuitFxEnabled", false)
        )
    }

    fun save(settings: UserSettings) {
        prefs.edit()
            .putBoolean("voiceEnabled", settings.voiceEnabled)
            .putString("voiceLanguage", settings.voiceLanguage.name)
            .putString("voiceSpeed", settings.voiceSpeed.name)
            .putString("travelMode", settings.travelMode.name)
            .putBoolean("avoidTolls", settings.avoidTolls)
            .putBoolean("avoidHighways", settings.avoidHighways)
            .putBoolean("avoidFerries", settings.avoidFerries)
            .putBoolean("showTrafficLayer", settings.showTrafficLayer)
            .putBoolean("showCongestionGlow", settings.showCongestionGlow)
            .putBoolean("showTrafficLights", settings.showTrafficLights)
            .putBoolean("showCctvCameras", settings.showCctvCameras)
            .putBoolean("showPoiBlips", settings.showPoiBlips)
            .putBoolean("show3dBuildings", settings.show3dBuildings)
            .putBoolean("microBlipsEnabled", settings.microBlipsEnabled)
            .putBoolean("keepScreenOn", settings.keepScreenOn)
            .putString("distanceUnit", settings.distanceUnit.name)
            .putInt("nearbyRadiusMeters", settings.nearbyRadiusMeters)
            .putString("mapStyle", settings.mapStyle.name)
            .putString("mapDayNightMode", settings.mapDayNightMode.name)
            .putBoolean("headingUpNavigation", settings.headingUpNavigation)
            .putBoolean("pursuitFxEnabled", settings.pursuitFxEnabled)
            .apply()
    }
}
