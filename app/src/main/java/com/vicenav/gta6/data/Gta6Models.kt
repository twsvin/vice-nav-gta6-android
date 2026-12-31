package com.vicenav.gta6.data

import com.google.android.gms.maps.model.LatLng

/**
 * GTA 6 Pause Map 9-Tab Index Categories
 */
enum class Gta6IndexTab(
    val code: String,
    val titleEn: String,
    val titleZh: String,
    val googlePlaceType: String?
) {
    MISSIONS("01", "MISSIONS", "主線目標", null),
    ERRANDS("02", "ERRANDS", "支線活動", "tourist_attraction"),
    SERVICES("03", "SERVICES", "交通服務", "transit_station"),
    VEHICLES("04", "VEHICLES", "車房油站", "gas_station"),
    RETAIL("05", "RETAIL", "商店剪髮", "shopping_mall"),
    TACTICAL("06", "TACTICAL", "裝備警署", "police"),
    SAFEHOUSES("07", "SAFEHOUSES", "安全屋", "lodging"),
    COLLECTIBLES("08", "COLLECTIBLES", "打卡收集", "park"),
    WAYPOINTS("09", "WAYPOINTS", "自訂路線", null),
    SINOPEC("10", "SINOPEC", "中石化油站", null)
}

enum class Gta6BlipType(val defaultTab: Gta6IndexTab) {
    MAIN_STORY(Gta6IndexTab.MISSIONS),
    OPTIONAL_STORY(Gta6IndexTab.MISSIONS),
    SIDE_ERRAND(Gta6IndexTab.ERRANDS),
    TRANSIT_CAB(Gta6IndexTab.SERVICES),
    HOSPITAL(Gta6IndexTab.SERVICES),
    MOD_SHOP(Gta6IndexTab.VEHICLES),
    GAS_STATION(Gta6IndexTab.VEHICLES),
    SINOPEC_STATION(Gta6IndexTab.SINOPEC),
    BARBERSHOP(Gta6IndexTab.RETAIL),
    CLOTHING_RETAIL(Gta6IndexTab.RETAIL),
    FOOD_DINER(Gta6IndexTab.RETAIL),
    NIGHTLIFE_CLUB(Gta6IndexTab.ERRANDS),
    AMMU_NATION(Gta6IndexTab.TACTICAL),
    POLICE_VCPD(Gta6IndexTab.TACTICAL),
    SAFEHOUSE(Gta6IndexTab.SAFEHOUSES),
    COLLECTIBLE(Gta6IndexTab.COLLECTIBLES),
    CUSTOM_WAYPOINT(Gta6IndexTab.WAYPOINTS)
}

data class PlaceReview(
    val authorName: String,
    val rating: Int,
    val relativeTime: String,
    val text: String
)

data class PlaceDetailInfo(
    val placeId: String,
    val primaryCategory: String? = null,
    val formattedAddress: String? = null,
    val phoneNumber: String? = null,
    val websiteUri: String? = null,
    val googleMapsUri: String? = null,
    val rating: Double? = null,
    val userRatingCount: Int? = null,
    val priceLevelLabel: String? = null,
    val editorialSummary: String? = null,
    val isOpenNow: Boolean? = null,
    val weekdayHours: List<String> = emptyList(),
    val photoResourceNames: List<String> = emptyList(),
    val reviews: List<PlaceReview> = emptyList()
)

data class Gta6Blip(
    val id: String,
    val title: String,
    val subtitle: String,
    val position: LatLng,
    val type: Gta6BlipType,
    val tab: Gta6IndexTab = type.defaultTab,
    val letterBadge: String? = null,
    val isNew: Boolean = false,
    val isTimeSensitive: Boolean = false,
    val zoneRadiusMeters: Double? = null,
    val rating: Double? = null,
    val isOpenNow: Boolean? = null,
    val placeId: String? = null
)

enum class ManeuverType {
    STRAIGHT,
    SLIGHT_LEFT,
    SLIGHT_RIGHT,
    LEFT,
    RIGHT,
    SHARP_LEFT,
    SHARP_RIGHT,
    UTURN_LEFT,
    UTURN_RIGHT,
    ROUNDABOUT,
    MERGE,
    ARRIVE
}

data class LaneSlot(
    val arrow: ManeuverType,
    val isRecommended: Boolean
)

data class RouteStep(
    val instructionText: String,
    val roadName: String,
    val distanceText: String,
    val distanceMeters: Int,
    val durationText: String,
    val maneuver: ManeuverType,
    val startLocation: LatLng,
    val endLocation: LatLng,
    val lanes: List<LaneSlot>
)

enum class TravelMode(val apiValue: String, val labelZh: String, val labelEn: String) {
    DRIVE("DRIVE", "揸車", "DRIVE"),
    WALK("WALK", "步行", "WALK"),
    TWO_WHEELER("TWO_WHEELER", "電單車", "MOTO")
}

/**
 * Real-time traffic speed level from Google Routes API v2 TRAFFIC_ON_POLYLINE.
 * NORMAL stays clean GTA 6 Neon Pink; SLOW & TRAFFIC_JAM light up with a pulsing glow!
 */
enum class TrafficSpeedLevel {
    NORMAL,
    SLOW,
    TRAFFIC_JAM
}

data class TrafficSegment(
    val startIndex: Int,
    val endIndex: Int,
    val level: TrafficSpeedLevel
)

/**
 * Major Hong Kong Tunnels & Alternative Road Corridors (independent groups: pick 1 per corridor)
 */
enum class TunnelCorridor(val labelZh: String, val shortLabelZh: String) {
    TKO_EXIT("將軍澳出口", "將軍澳"),
    HARBOUR("過海三隧", "過海"),
    HK_SOUTH("港島南", "港島南"),
    KOWLOON_NT("九龍 ↔ 新界", "九龍新界"),
    YUEN_LONG("元朗方向", "元朗方向")
}

enum class HkTunnelOption(
    val shortName: String,
    val fullName: String,
    val corridor: TunnelCorridor,
    val viaPoint: LatLng,
    val viaPointReverse: LatLng,
    val isEastWest: Boolean,
    val axisHeadingDeg: Int
) {
    // Exact Google road-graph dual-tube / dual-carriageway coordinates: viaPoint = SB (or EB), viaPointReverse = NB (or WB)
    TKO_TUNNEL("將軍澳", "將軍澳隧道", TunnelCorridor.TKO_EXIT, LatLng(22.32040, 114.24807), LatLng(22.32003, 114.24797), true, 105),
    TKO_LAM_TIN("將藍", "將軍澳－藍田隧道", TunnelCorridor.TKO_EXIT, LatLng(22.30170, 114.24650), LatLng(22.30163, 114.24625), true, 115),
    SAU_MAU_PING_HILL("秀茂坪山路", "秀茂坪山路 (寶琳路/秀茂坪道)", TunnelCorridor.TKO_EXIT, LatLng(22.31853, 114.23707), LatLng(22.31842, 114.23699), true, 98),
    CROSS_HARBOUR("紅隧", "紅磡海底隧道", TunnelCorridor.HARBOUR, LatLng(22.29480, 114.18190), LatLng(22.29480, 114.18110), false, 175),
    EASTERN_HARBOUR("東隧", "東區海底隧道", TunnelCorridor.HARBOUR, LatLng(22.29615, 114.22487), LatLng(22.29556, 114.22348), false, 190),
    WESTERN_HARBOUR("西隧", "西區海底隧道", TunnelCorridor.HARBOUR, LatLng(22.29567, 114.15172), LatLng(22.29686, 114.15264), false, 195),
    ABERDEEN("香港仔", "香港仔隧道", TunnelCorridor.HK_SOUTH, LatLng(22.25775, 114.18033), LatLng(22.25744, 114.17992), false, 185),
    POK_FU_LAM_ROAD("薄扶林道", "薄扶林道 (瑪麗醫院)", TunnelCorridor.HK_SOUTH, LatLng(22.26868, 114.13106), LatLng(22.26834, 114.13124), false, 142),
    LION_ROCK("獅隧", "獅子山隧道", TunnelCorridor.KOWLOON_NT, LatLng(22.35635, 114.17361), LatLng(22.35637, 114.17293), false, 195),
    TATES_CAIRN("大老山", "大老山隧道", TunnelCorridor.KOWLOON_NT, LatLng(22.36188, 114.21143), LatLng(22.36184, 114.21103), false, 170),
    EAGLES_NEST("尖山/青沙", "尖山隧道 (青沙公路)", TunnelCorridor.KOWLOON_NT, LatLng(22.35640, 114.15893), LatLng(22.35640, 114.15893), false, 200),
    SHING_MUN("城門", "城門隧道", TunnelCorridor.KOWLOON_NT, LatLng(22.37691, 114.15211), LatLng(22.37657, 114.15203), true, 90),
    TAI_LAM("大欖", "大欖隧道", TunnelCorridor.YUEN_LONG, LatLng(22.40419, 114.06008), LatLng(22.40398, 114.05965), false, 190),
    TUEN_MUN_ROAD("屯門公路", "屯門公路 (屯公 / 經深井)", TunnelCorridor.YUEN_LONG, LatLng(22.36700, 114.05503), LatLng(22.36706, 114.05667), true, 87);

    fun midPoint(): LatLng = LatLng(
        (viaPoint.latitude + viaPointReverse.latitude) * 0.5,
        (viaPoint.longitude + viaPointReverse.longitude) * 0.5
    )

    fun resolveTube(from: LatLng, to: LatLng): Pair<LatLng, Int> {
        val usePrimary = if (isEastWest) from.longitude <= to.longitude else from.latitude >= to.latitude
        val pt = if (usePrimary) viaPoint else viaPointReverse
        val hdg = if (usePrimary) axisHeadingDeg else (axisHeadingDeg + 180) % 360
        return pt to hdg
    }
}

data class TrafficSignalPoint(
    val id: String,
    val position: LatLng,
    val polylineIndex: Int
)

data class HkTrafficCamera(
    val key: String,
    val region: String,
    val description: String,
    val position: LatLng,
    val imageUrl: String
)

enum class HazardType(val labelZh: String, val alertPhraseCantonese: String, val alertPhraseEn: String) {
    POLICE("警察 / 路障", "注意，前面有警察", "Caution, police reported ahead"),
    TRAFFIC_JAM("嚴重塞車", "注意，前面有塞車", "Caution, heavy traffic jam ahead"),
    ROADWORKS("道路工程", "注意，前面有道路工程", "Caution, roadworks ahead"),
    ACCIDENT("交通意外", "注意，前面有交通意外", "Caution, accident ahead")
}

data class RoadHazard(
    val id: String,
    val type: HazardType,
    val position: LatLng,
    val label: String = type.labelZh,
    val createdAtMs: Long = System.currentTimeMillis(),
    val isAutoFromTraffic: Boolean = false
)

data class NavigationRoute(
    val destinationName: String,
    val destinationPosition: LatLng,
    val travelMode: TravelMode,
    val viaTunnels: List<HkTunnelOption> = emptyList(),
    val ignoredViaTunnels: List<HkTunnelOption> = emptyList(),
    val routeWarningMessage: String? = null,
    val totalDistanceText: String,
    val totalDistanceMeters: Int,
    val totalDurationText: String,
    val totalDurationSeconds: Int,
    val summaryRoad: String,
    val polylinePoints: List<LatLng>,
    val trafficSegments: List<TrafficSegment> = emptyList(),
    val steps: List<RouteStep>
)

data class SearchPrediction(
    val placeId: String,
    val primaryText: String,
    val secondaryText: String
)

enum class HudMode {
    PAUSE_MAP,
    DRIVE_HUD,
    ON_FOOT_MINIMAL
}

enum class MapVisualStyle(val label: String) {
    TACTICAL_2D("TACTICAL"),
    VICE_DUSK("VICE DUSK"),
    SATELLITE_HYBRID("SATELLITE")
}

enum class MapDayNightMode(val labelZh: String, val descZh: String) {
    AUTO("自動", "跟隨系統深淺色"),
    DAY("日間", "全日淺色日光底圖"),
    NIGHT("夜間", "全日深色夜間底圖");

    fun resolveIsDay(isSystemInDarkTheme: Boolean): Boolean = when (this) {
        AUTO -> !isSystemInDarkTheme
        DAY -> true
        NIGHT -> false
    }
}

enum class VoiceLanguage(val label: String) {
    CANTONESE("廣東話"),
    ENGLISH("ENGLISH"),
    OFF("靜音")
}

enum class DistanceUnit(val speedUnit: String, val label: String) {
    METRIC("KM/H", "公里 (KM)"),
    IMPERIAL("MPH", "英里 (MI)")
}

enum class VoiceSpeed(val rate: Float, val label: String) {
    SLOW(0.85f, "慢 0.85x"),
    NORMAL(1.0f, "正常 1.0x"),
    FAST(1.2f, "快 1.2x")
}

/**
 * Persisted User Preferences & Map Layer Toggles
 */
data class UserSettings(
    val voiceEnabled: Boolean = true,
    val voiceLanguage: VoiceLanguage = VoiceLanguage.CANTONESE,
    val voiceSpeed: VoiceSpeed = VoiceSpeed.NORMAL,
    val travelMode: TravelMode = TravelMode.DRIVE,
    val avoidTolls: Boolean = false,
    val avoidHighways: Boolean = false,
    val avoidFerries: Boolean = false,
    val showTrafficLayer: Boolean = false,       // Off by default so map stays super clean!
    val showCongestionGlow: Boolean = true,      // Pulsing amber/red glow ONLY on jammed route segments
    val showTrafficLights: Boolean = true,       // Real OSM traffic lights & distance indicator along route
    val showCctvCameras: Boolean = true,         // Official HK Transport Dept real-time CCTV cameras
    val showPoiBlips: Boolean = true,            // Toggle venue markers on/off
    val show3dBuildings: Boolean = true,
    val microBlipsEnabled: Boolean = true,
    val keepScreenOn: Boolean = true,
    val distanceUnit: DistanceUnit = DistanceUnit.METRIC,
    val nearbyRadiusMeters: Int = 1800,
    val mapStyle: MapVisualStyle = MapVisualStyle.TACTICAL_2D,
    val mapDayNightMode: MapDayNightMode = MapDayNightMode.AUTO,
    val headingUpNavigation: Boolean = true,
    val pursuitFxEnabled: Boolean = false
)

data class StreetViewTarget(
    val position: LatLng,
    val title: String
)

data class RecentSearchEntry(
    val primaryText: String,
    val secondaryText: String = "",
    val placeId: String? = null,
    val timestampMs: Long = System.currentTimeMillis()
)

data class Gta6MapUiState(
    val userLocation: LatLng = LatLng(22.2819, 114.1588),
    val hasGpsLock: Boolean = false,
    val locationPermissionGranted: Boolean = false,
    val userBearing: Float = 0f,
    val speedKmh: Int = 0,
    val currentDistrict: String = "LEONIDA // SCANNING GPS",
    val hudMode: HudMode = HudMode.PAUSE_MAP,
    val is3dView: Boolean = false,
    val compassFollowMap: Boolean = false,
    val settings: UserSettings = UserSettings(),
    val currentZoom: Float = 15.2f,
    val isIndexOpen: Boolean = false,
    val selectedTab: Gta6IndexTab? = null,
    val blips: List<Gta6Blip> = emptyList(),
    val selectedBlip: Gta6Blip? = null,
    val selectedPlaceDetail: PlaceDetailInfo? = null,
    val isLoadingPlaceDetail: Boolean = false,
    val streetViewTarget: StreetViewTarget? = null,
    val activeRoute: NavigationRoute? = null,
    val isRoutePreviewMode: Boolean = false,
    val isFullRouteOverview: Boolean = false,
    val selectedByCorridor: Map<TunnelCorridor, HkTunnelOption> = emptyMap(),
    val suggestedTunnels: List<HkTunnelOption> = emptyList(),
    val showTunnelPicker: Boolean = false,
    val routeTrafficLights: List<TrafficSignalPoint> = emptyList(),
    val nextTrafficLightDistanceMeters: Int? = null,
    val remainingTrafficLightsCount: Int = 0,
    val nearbyCctvCameras: List<HkTrafficCamera> = emptyList(),
    val activeCctvCamera: HkTrafficCamera? = null,
    val showCctvOverlay: Boolean = false,
    val showLayersPanel: Boolean = false,
    val roadHazards: List<RoadHazard> = emptyList(),
    val activeProximityHazard: RoadHazard? = null,
    val proximityHazardDistanceMeters: Int? = null,
    val showReportHazardModal: Boolean = false,
    val pendingSaveEditBlip: Gta6Blip? = null,
    val currentStepIndex: Int = 0,
    val distanceToNextTurnMeters: Int = 0,
    val remainingDistanceMeters: Int = 0,
    val remainingDurationSeconds: Int = 0,
    val traversedPolylineIndex: Int = 0,
    val searchQuery: String = "",
    val savedSearchMatches: List<Gta6Blip> = emptyList(),
    val searchPredictions: List<SearchPrediction> = emptyList(),
    val recentSearches: List<RecentSearchEntry> = emptyList(),
    val isSearching: Boolean = false,
    val isRouting: Boolean = false,
    val isLoadingNearby: Boolean = false,
    val isSimulatingDrive: Boolean = false,
    val showSettingsModal: Boolean = false,
    val statusBannerMessage: String? = null,
    val apiKeyConfigured: Boolean = true,
    val availableUpdate: AppUpdateInfo? = null,
    val isCheckingUpdate: Boolean = false,
    val updateDownloadProgress: Int? = null,
    val updateStatusText: String? = null
)
