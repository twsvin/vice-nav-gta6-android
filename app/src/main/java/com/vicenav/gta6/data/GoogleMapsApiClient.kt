package com.vicenav.gta6.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Modern Google Maps Platform REST client using current v1/v2 APIs:
 * - Routes API (v2:computeRoutes) with travel mode (DRIVE/WALK/TWO_WHEELER) & avoid modifiers
 * - Places API (New) v1 for Autocomplete, rich Place Details (photos, hours, phone, website, reviews),
 *   Place Photos Media, and single-call multi-type Nearby Search
 * - Geocoding API for reverse-geocoded addresses & district names
 */
class GoogleMapsApiClient(private val apiKey: String) {

    private val imageCache = LruCache<String, Bitmap>(24)

    fun isApiKeyValid(): Boolean {
        return apiKey.isNotBlank() &&
            !apiKey.contains("YOUR_GOOGLE_MAPS_API_KEY", ignoreCase = true)
    }

    private data class RouteValidationResult(
        val isValid: Boolean,
        val failingOptions: Set<HkTunnelOption> = emptySet(),
        val reason: String? = null
    )

    /**
     * Routes API (New): POST https://routes.googleapis.com/directions/v2:computeRoutes
     * Supports multi-corridor HK Tunnel/Road via-waypoints (ordered origin -> destination),
     * automatic anti-double-harbour Kowloon bridge anchoring, post-route self-validation,
     * conflict pruning, and safe auto-fastest fallback!
     */
    suspend fun fetchDirections(
        origin: LatLng,
        destination: LatLng,
        destinationName: String,
        settings: UserSettings,
        travelModeOverride: TravelMode? = null,
        viaTunnels: List<HkTunnelOption> = emptyList()
    ): Result<NavigationRoute> = withContext(Dispatchers.IO) {
        if (!isApiKeyValid()) {
            return@withContext Result.failure(IllegalStateException("請先喺 local.properties 填入有效嘅 Google Maps API Key"))
        }
        try {
            val mode = travelModeOverride ?: settings.travelMode
            if (mode == TravelMode.WALK || viaTunnels.isEmpty()) {
                return@withContext executeRoutesRequest(
                    origin = origin,
                    destination = destination,
                    destinationName = destinationName,
                    settings = settings,
                    mode = mode,
                    orderedVias = emptyList(),
                    ignoredVias = emptyList(),
                    warningMessage = null,
                    addWbKowloonBridge = false
                )
            }

            // 1. Deduplicate per corridor & pre-filter obviously impossible harbour selection on same-side trips
            val needHarbour = isHkIsland(origin) != isHkIsland(destination)
            val preIgnored = mutableListOf<HkTunnelOption>()
            val candidateVias = viaTunnels
                .distinctBy { it.corridor }
                .filter { opt ->
                    if (opt.corridor == TunnelCorridor.HARBOUR && !needHarbour) {
                        preIgnored.add(opt)
                        false
                    } else {
                        true
                    }
                }

            if (candidateVias.isEmpty()) {
                val warn = if (preIgnored.isNotEmpty()) {
                    "是次行程無須過海，已忽略「${preIgnored.joinToString("、") { it.shortName }}」並採用最快路線"
                } else null
                return@withContext executeRoutesRequest(
                    origin = origin,
                    destination = destination,
                    destinationName = destinationName,
                    settings = settings,
                    mode = mode,
                    orderedVias = emptyList(),
                    ignoredVias = preIgnored,
                    warningMessage = warn,
                    addWbKowloonBridge = false
                )
            }

            // 2. Order candidates geographically along origin -> destination (auto-reverses on return trips!)
            val ordered = orderViaTunnels(origin, destination, candidateVias)

            // 3. Request route & run strict post-route self-validation
            val primaryRes = executeRoutesRequest(
                origin = origin,
                destination = destination,
                destinationName = destinationName,
                settings = settings,
                mode = mode,
                orderedVias = ordered,
                ignoredVias = preIgnored,
                warningMessage = if (preIgnored.isNotEmpty()) {
                    "已忽略唔適用路段：${preIgnored.joinToString("、") { it.shortName }}"
                } else null,
                addWbKowloonBridge = false
            )
            if (primaryRes.isSuccess) {
                val route = primaryRes.getOrThrow()
                val check = validateRoute(origin, destination, ordered, route)
                if (check.isValid) {
                    return@withContext Result.success(route)
                }

                // 3b. If TKO_LAM_TIN WB -> CROSS_HARBOUR/WESTERN_HARBOUR SB caused double harbour, retry with WB Kwun Tong Bypass anchor
                val hasTkoLtAndWestOrCht = ordered.any { it == HkTunnelOption.TKO_LAM_TIN } &&
                    ordered.any { it == HkTunnelOption.CROSS_HARBOUR || it == HkTunnelOption.WESTERN_HARBOUR }
                if (hasTkoLtAndWestOrCht && !isHkIsland(origin) && isHkIsland(destination)) {
                    val wbRetry = executeRoutesRequest(
                        origin = origin,
                        destination = destination,
                        destinationName = destinationName,
                        settings = settings,
                        mode = mode,
                        orderedVias = ordered,
                        ignoredVias = preIgnored,
                        warningMessage = route.routeWarningMessage,
                        addWbKowloonBridge = true
                    )
                    if (wbRetry.isSuccess) {
                        val retryRoute = wbRetry.getOrThrow()
                        if (validateRoute(origin, destination, ordered, retryRoute).isValid) {
                            return@withContext Result.success(retryRoute)
                        }
                    }
                }

                // 4. Conflict pruning: if multiple vias selected, drop conflicting/non-suggested option(s) cleanly
                if (ordered.size > 1) {
                    val suggestedCorridors = RoadIntelligenceClient.detectSuggestedTunnels(origin, destination)
                        .map { it.corridor }.toSet()
                    val dropOrder = ordered.sortedWith(
                        compareByDescending<HkTunnelOption> { it in check.failingOptions }
                            .thenByDescending { it.corridor !in suggestedCorridors }
                    )
                    for (dropOpt in dropOrder) {
                        val subset = ordered.filterNot { it == dropOpt }
                        val allIgnored = preIgnored + dropOpt
                        val warn = "「${allIgnored.joinToString("、") { it.shortName }}」與其他路段無法順行，已略過並套用其餘指定路段"
                        val subRes = executeRoutesRequest(
                            origin = origin,
                            destination = destination,
                            destinationName = destinationName,
                            settings = settings,
                            mode = mode,
                            orderedVias = subset,
                            ignoredVias = allIgnored,
                            warningMessage = warn,
                            addWbKowloonBridge = false
                        )
                        if (subRes.isSuccess) {
                            val subRoute = subRes.getOrThrow()
                            if (validateRoute(origin, destination, subset, subRoute).isValid) {
                                return@withContext Result.success(subRoute)
                            }
                        }
                    }
                }
            }

            // 5. Ultimate safety net: NEVER output a double-harbour or looping route -> fall back to auto-fastest!
            val allDropped = (preIgnored + ordered).distinct()
            val fallbackWarn = "指定組合（${allDropped.joinToString("＋") { it.shortName }}）無法單向順行（避免兜圈／重複過海），已自動切換為最快路線"
            executeRoutesRequest(
                origin = origin,
                destination = destination,
                destinationName = destinationName,
                settings = settings,
                mode = mode,
                orderedVias = emptyList(),
                ignoredVias = allDropped,
                warningMessage = fallbackWarn,
                addWbKowloonBridge = false
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun isHkIsland(pt: LatLng): Boolean =
        pt.latitude < 22.292 && pt.longitude in 114.11..114.27

    private fun orderViaTunnels(
        origin: LatLng,
        destination: LatLng,
        vias: List<HkTunnelOption>
    ): List<HkTunnelOption> {
        if (vias.size <= 1) return vias
        val cosLat = cos(Math.toRadians((origin.latitude + destination.latitude) * 0.5))
        val dx = (destination.longitude - origin.longitude) * cosLat
        val dy = destination.latitude - origin.latitude
        val lenSq = dx * dx + dy * dy
        return vias.sortedBy { opt ->
            val p = opt.midPoint()
            if (lenSq < 1e-12) {
                distanceMeters(origin, p)
            } else {
                ((p.longitude - origin.longitude) * cosLat * dx + (p.latitude - origin.latitude) * dy) / lenSq
            }
        }
    }

    private fun buildIntermediates(
        origin: LatLng,
        destination: LatLng,
        orderedVias: List<HkTunnelOption>,
        addWbKowloonBridge: Boolean
    ): JSONArray {
        val arr = JSONArray()
        val needHarbour = isHkIsland(origin) != isHkIsland(destination)
        val originOnIsland = isHkIsland(origin)

        fun appendVia(pt: LatLng, heading: Int) {
            arr.put(JSONObject().apply {
                put("via", true)
                put("location", JSONObject().apply {
                    put("latLng", JSONObject().apply {
                        put("latitude", pt.latitude)
                        put("longitude", pt.longitude)
                    })
                    put("heading", heading)
                })
            })
        }

        orderedVias.forEachIndexed { idx, opt ->
            val prevOpt = if (idx > 0) orderedVias[idx - 1] else null
            val prevPt = prevOpt?.midPoint() ?: origin
            val nextPt = if (idx < orderedVias.lastIndex) orderedVias[idx + 1].midPoint() else destination

            // Anti-double-harbour Kowloon bridge:
            // When going HK Island -> CHT/WHC (NB) -> TKO-Lam Tin (EB), anchor Kwun Tong Bypass EB
            // so Google Routes stays on Kowloon side instead of looping back via CHT SB + IEC + EHC NB!
            if (originOnIsland &&
                opt == HkTunnelOption.TKO_LAM_TIN &&
                (prevOpt == HkTunnelOption.CROSS_HARBOUR || prevOpt == HkTunnelOption.WESTERN_HARBOUR)
            ) {
                appendVia(LatLng(22.31305, 114.21560), 125)
            }
            if (addWbKowloonBridge &&
                !originOnIsland &&
                (opt == HkTunnelOption.CROSS_HARBOUR || opt == HkTunnelOption.WESTERN_HARBOUR) &&
                prevOpt == HkTunnelOption.TKO_LAM_TIN
            ) {
                appendVia(LatLng(22.31325, 114.21540), 305)
            }

            val (tubePt, tunnelHeading) = if (opt.corridor == TunnelCorridor.HARBOUR && needHarbour) {
                // Harbour crossing direction is strictly determined by origin -> destination side
                opt.resolveTube(origin, destination)
            } else {
                opt.resolveTube(prevPt, nextPt)
            }
            appendVia(tubePt, tunnelHeading)
        }
        return arr
    }

    private fun countTunnelVisits(
        pts: List<LatLng>,
        option: HkTunnelOption,
        enterMeters: Double = 180.0,
        exitMeters: Double = 480.0
    ): List<Int> {
        val visits = mutableListOf<Int>()
        var inside = false
        // TKO_TUNNEL runs directly underground beneath Po Lam Road; use its exclusive west-portal road coordinate
        // (292m away from Po Lam Road) so Sau Mau Ping hill traffic never false-triggers TKO_TUNNEL!
        val exclusiveDetectPt = if (option == HkTunnelOption.TKO_TUNNEL) LatLng(22.31676, 114.24218) else null
        for (i in pts.indices) {
            val pt = pts[i]
            val d = if (exclusiveDetectPt != null) {
                distanceMeters(pt, exclusiveDetectPt)
            } else {
                minOf(
                    distanceMeters(pt, option.viaPoint),
                    distanceMeters(pt, option.viaPointReverse)
                )
            }
            if (!inside && d <= enterMeters) {
                inside = true
                visits.add(i)
            } else if (inside && d >= exitMeters) {
                inside = false
            }
        }
        return visits
    }

    private fun validateRoute(
        origin: LatLng,
        destination: LatLng,
        orderedVias: List<HkTunnelOption>,
        route: NavigationRoute
    ): RouteValidationResult {
        val pts = route.polylinePoints
        if (pts.size < 2) return RouteValidationResult(false, orderedVias.toSet(), "空路線")

        val visitsByOption = HkTunnelOption.values().associateWith { countTunnelVisits(pts, it) }
        val failing = mutableSetOf<HkTunnelOption>()

        // 1. Harbour crossing count check (must be exactly 1 if crossing harbour, 0 if same side!)
        val needHarbour = isHkIsland(origin) != isHkIsland(destination)
        val harbourOptions = listOf(
            HkTunnelOption.CROSS_HARBOUR,
            HkTunnelOption.EASTERN_HARBOUR,
            HkTunnelOption.WESTERN_HARBOUR
        )
        val harbourVisits = harbourOptions.flatMap { h ->
            (visitsByOption[h] ?: emptyList()).map { idx -> idx to h }
        }.sortedBy { it.first }

        if (needHarbour) {
            if (harbourVisits.size != 1) {
                orderedVias.filter { it.corridor == TunnelCorridor.HARBOUR || it.corridor == TunnelCorridor.TKO_EXIT }
                    .forEach { failing.add(it) }
                return RouteValidationResult(false, failing, "過海次數異常(${harbourVisits.size}次)")
            }
            val selectedHarbour = orderedVias.firstOrNull { it.corridor == TunnelCorridor.HARBOUR }
            if (selectedHarbour != null && harbourVisits.first().second != selectedHarbour) {
                failing.add(selectedHarbour)
                return RouteValidationResult(false, failing, "未經指定過海隧道")
            }
        } else if (harbourVisits.isNotEmpty()) {
            orderedVias.filter { it.corridor == TunnelCorridor.HARBOUR }.forEach { failing.add(it) }
            return RouteValidationResult(false, failing, "無須過海卻誤過海")
        }

        // 2. Every selected via must be visited EXACTLY once and in strictly increasing polyline order
        var prevIdx = -1
        for (via in orderedVias) {
            val vList = visitsByOption[via] ?: emptyList()
            if (vList.size != 1) {
                failing.add(via)
                return RouteValidationResult(false, failing, "${via.shortName}經過次數=${vList.size}")
            }
            val firstIdx = vList.first()
            if (firstIdx <= prevIdx) {
                failing.add(via)
                return RouteValidationResult(false, failing, "經過次序錯亂")
            }
            prevIdx = firstIdx
        }

        // 3. No double-tunnel/road loop within TKO_EXIT / HK_SOUTH / YUEN_LONG, and no option visited twice
        val tkoVisits = (visitsByOption[HkTunnelOption.TKO_TUNNEL]?.size ?: 0) +
            (visitsByOption[HkTunnelOption.TKO_LAM_TIN]?.size ?: 0) +
            (visitsByOption[HkTunnelOption.SAU_MAU_PING_HILL]?.size ?: 0)
        if (tkoVisits > 1) {
            orderedVias.filter { it.corridor == TunnelCorridor.TKO_EXIT }.forEach { failing.add(it) }
            return RouteValidationResult(false, failing, "將軍澳路段重複經過")
        }

        val southVisits = (visitsByOption[HkTunnelOption.ABERDEEN]?.size ?: 0) +
            (visitsByOption[HkTunnelOption.POK_FU_LAM_ROAD]?.size ?: 0)
        if (southVisits > 1) {
            orderedVias.filter { it.corridor == TunnelCorridor.HK_SOUTH }.forEach { failing.add(it) }
            return RouteValidationResult(false, failing, "港島南路段重複經過")
        }

        val yuenLongVisits = (visitsByOption[HkTunnelOption.TAI_LAM]?.size ?: 0) +
            (visitsByOption[HkTunnelOption.TUEN_MUN_ROAD]?.size ?: 0)
        if (yuenLongVisits > 1) {
            orderedVias.filter { it.corridor == TunnelCorridor.YUEN_LONG }.forEach { failing.add(it) }
            return RouteValidationResult(false, failing, "元朗方向路段重複經過")
        }

        for ((opt, vList) in visitsByOption) {
            if (vList.size > 1) {
                failing.add(opt)
                return RouteValidationResult(false, failing, "${opt.shortName}重複經過")
            }
        }

        return RouteValidationResult(true)
    }

    private fun executeRoutesRequest(
        origin: LatLng,
        destination: LatLng,
        destinationName: String,
        settings: UserSettings,
        mode: TravelMode,
        orderedVias: List<HkTunnelOption>,
        ignoredVias: List<HkTunnelOption>,
        warningMessage: String?,
        addWbKowloonBridge: Boolean
    ): Result<NavigationRoute> {
        return try {
            val languageCode = if (settings.voiceLanguage == VoiceLanguage.ENGLISH) "en" else "zh-HK"

            val body = JSONObject().apply {
                put("origin", JSONObject().apply {
                    put("location", JSONObject().apply {
                        put("latLng", JSONObject().apply {
                            put("latitude", origin.latitude)
                            put("longitude", origin.longitude)
                        })
                    })
                })
                put("destination", JSONObject().apply {
                    put("location", JSONObject().apply {
                        put("latLng", JSONObject().apply {
                            put("latitude", destination.latitude)
                            put("longitude", destination.longitude)
                        })
                    })
                })
                if (orderedVias.isNotEmpty() && mode != TravelMode.WALK) {
                    put("intermediates", buildIntermediates(origin, destination, orderedVias, addWbKowloonBridge))
                }
                put("travelMode", mode.apiValue)
                if (mode != TravelMode.WALK) {
                    put("routingPreference", "TRAFFIC_AWARE_OPTIMAL")
                    put("extraComputations", JSONArray().apply {
                        put("TRAFFIC_ON_POLYLINE")
                    })
                    put("routeModifiers", JSONObject().apply {
                        // When user explicitly chooses tunnel(s), do not block toll tunnels!
                        put("avoidTolls", if (orderedVias.isNotEmpty()) false else settings.avoidTolls)
                        put("avoidHighways", settings.avoidHighways)
                        put("avoidFerries", settings.avoidFerries)
                    })
                }
                put("polylineQuality", "HIGH_QUALITY")
                put("languageCode", languageCode)
                put("units", if (settings.distanceUnit == DistanceUnit.IMPERIAL) "IMPERIAL" else "METRIC")
            }

            val fieldMask = listOf(
                "routes.distanceMeters",
                "routes.duration",
                "routes.description",
                "routes.polyline.encodedPolyline",
                "routes.travelAdvisory.speedReadingIntervals",
                "routes.legs.steps.distanceMeters",
                "routes.legs.steps.staticDuration",
                "routes.legs.steps.polyline.encodedPolyline",
                "routes.legs.steps.startLocation",
                "routes.legs.steps.endLocation",
                "routes.legs.steps.navigationInstruction"
            ).joinToString(",")

            val json = httpRequestJson(
                urlString = "https://routes.googleapis.com/directions/v2:computeRoutes",
                method = "POST",
                body = body.toString(),
                headers = mapOf(
                    "X-Goog-Api-Key" to apiKey,
                    "X-Goog-FieldMask" to fieldMask
                )
            )

            if (json.has("error")) {
                val errMsg = json.getJSONObject("error").optString("message", "Routes API Error")
                return Result.failure(RuntimeException("Routes API: $errMsg"))
            }

            val routesArr = json.optJSONArray("routes")
            if (routesArr == null || routesArr.length() == 0) {
                return Result.failure(RuntimeException("Routes API 搵唔到可行路線"))
            }

            val routeObj = routesArr.getJSONObject(0)
            val totalDistMeters = routeObj.optInt("distanceMeters", 0)
            val totalDurSeconds = parseProtobufDurationSeconds(routeObj.optString("duration", "0s"))
            val summary = routeObj.optString("description", "VICE EXPRESSWAY").ifBlank { "VICE EXPRESSWAY" }

            // Parse exact overview polyline so TRAFFIC_ON_POLYLINE indices match 1:1!
            val overviewEncoded = routeObj.optJSONObject("polyline")?.optString("encodedPolyline").orEmpty()
            val overviewPoints = if (overviewEncoded.isNotEmpty()) decodePolyline(overviewEncoded) else emptyList()

            // Parse TRAFFIC_ON_POLYLINE speedReadingIntervals (only SLOW & TRAFFIC_JAM light up!)
            val trafficSegments = mutableListOf<TrafficSegment>()
            val intervals = routeObj.optJSONObject("travelAdvisory")?.optJSONArray("speedReadingIntervals")
            if (intervals != null && overviewPoints.size >= 2) {
                for (i in 0 until intervals.length()) {
                    val iv = intervals.getJSONObject(i)
                    val startIdx = iv.optInt("startPolylinePointIndex", 0).coerceIn(0, overviewPoints.lastIndex)
                    val endIdx = iv.optInt("endPolylinePointIndex", overviewPoints.lastIndex).coerceIn(startIdx, overviewPoints.lastIndex)
                    val speedStr = iv.optString("speed", "NORMAL").uppercase()
                    val level = when (speedStr) {
                        "SLOW" -> TrafficSpeedLevel.SLOW
                        "TRAFFIC_JAM" -> TrafficSpeedLevel.TRAFFIC_JAM
                        else -> TrafficSpeedLevel.NORMAL
                    }
                    if (endIdx > startIdx && level != TrafficSpeedLevel.NORMAL) {
                        trafficSegments.add(TrafficSegment(startIdx, endIdx, level))
                    }
                }
            }

            val legsArr = routeObj.optJSONArray("legs")
            val steps = mutableListOf<RouteStep>()
            val fallbackDetailedPolyline = mutableListOf<LatLng>()

            if (legsArr != null && legsArr.length() > 0) {
                for (legIdx in 0 until legsArr.length()) {
                    val stepsArr = legsArr.getJSONObject(legIdx).optJSONArray("steps") ?: continue
                    for (i in 0 until stepsArr.length()) {
                        val stepObj = stepsArr.getJSONObject(i)
                        val stepDist = stepObj.optInt("distanceMeters", 0)
                        val stepDurSec = parseProtobufDurationSeconds(stepObj.optString("staticDuration", "0s"))
                        val navInstr = stepObj.optJSONObject("navigationInstruction")
                        val instrText = navInstr?.optString("instructions")?.ifBlank { "沿路線繼續前行" } ?: "沿路線繼續前行"
                        val maneuverRaw = navInstr?.optString("maneuver", "") ?: ""
                        val maneuver = parseManeuver(maneuverRaw, instrText)

                        val startLatLng = stepObj.optJSONObject("startLocation")?.optJSONObject("latLng")
                        val endLatLng = stepObj.optJSONObject("endLocation")?.optJSONObject("latLng")
                        val startPos = if (startLatLng != null) {
                            LatLng(startLatLng.getDouble("latitude"), startLatLng.getDouble("longitude"))
                        } else origin
                        val endPos = if (endLatLng != null) {
                            LatLng(endLatLng.getDouble("latitude"), endLatLng.getDouble("longitude"))
                        } else destination

                        if (overviewPoints.size < 2) {
                            val stepPoly = stepObj.optJSONObject("polyline")?.optString("encodedPolyline").orEmpty()
                            if (stepPoly.isNotEmpty()) {
                                val decoded = decodePolyline(stepPoly)
                                if (fallbackDetailedPolyline.isNotEmpty() && decoded.isNotEmpty() && fallbackDetailedPolyline.last() == decoded.first()) {
                                    fallbackDetailedPolyline.addAll(decoded.drop(1))
                                } else {
                                    fallbackDetailedPolyline.addAll(decoded)
                                }
                            }
                        }

                        steps.add(
                            RouteStep(
                                instructionText = instrText,
                                roadName = extractRoadName(instrText, summary),
                                distanceText = formatDistanceGta6(stepDist, settings.distanceUnit),
                                distanceMeters = stepDist,
                                durationText = formatDurationGta6(stepDurSec),
                                maneuver = maneuver,
                                startLocation = startPos,
                                endLocation = endPos,
                                lanes = buildGta6Lanes(maneuver)
                            )
                        )
                    }
                }
            }

            steps.add(
                RouteStep(
                    instructionText = "到達目的地：$destinationName",
                    roadName = destinationName.uppercase(),
                    distanceText = "0 M",
                    distanceMeters = 0,
                    durationText = "0 MIN",
                    maneuver = ManeuverType.ARRIVE,
                    startLocation = destination,
                    endLocation = destination,
                    lanes = listOf(LaneSlot(ManeuverType.ARRIVE, true))
                )
            )

            val finalPoints = when {
                overviewPoints.size >= 2 -> overviewPoints
                fallbackDetailedPolyline.size >= 2 -> fallbackDetailedPolyline
                else -> listOf(origin, destination)
            }

            val viaLabel = orderedVias.takeIf { it.isNotEmpty() }?.joinToString(" → ") { it.shortName }
            Result.success(
                NavigationRoute(
                    destinationName = destinationName,
                    destinationPosition = destination,
                    travelMode = mode,
                    viaTunnels = orderedVias,
                    ignoredViaTunnels = ignoredVias,
                    routeWarningMessage = warningMessage,
                    totalDistanceText = formatDistanceGta6(totalDistMeters, settings.distanceUnit),
                    totalDistanceMeters = totalDistMeters,
                    totalDurationText = formatDurationGta6(totalDurSeconds),
                    totalDurationSeconds = totalDurSeconds,
                    summaryRoad = (viaLabel?.let { "$it · $summary" } ?: summary).uppercase(),
                    polylinePoints = finalPoints,
                    trafficSegments = trafficSegments,
                    steps = steps
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Places API (New): POST https://places.googleapis.com/v1/places:autocomplete
     */
    suspend fun searchAutocomplete(
        query: String,
        near: LatLng
    ): Result<List<SearchPrediction>> = withContext(Dispatchers.IO) {
        if (!isApiKeyValid() || query.trim().length < 2) {
            return@withContext Result.success(emptyList())
        }
        try {
            val body = JSONObject().apply {
                put("input", query.trim())
                put("languageCode", "zh-HK")
                put("locationBias", JSONObject().apply {
                    put("circle", JSONObject().apply {
                        put("center", JSONObject().apply {
                            put("latitude", near.latitude)
                            put("longitude", near.longitude)
                        })
                        put("radius", 15000.0)
                    })
                })
            }

            val json = httpRequestJson(
                urlString = "https://places.googleapis.com/v1/places:autocomplete",
                method = "POST",
                body = body.toString(),
                headers = mapOf(
                    "X-Goog-Api-Key" to apiKey,
                    "X-Goog-FieldMask" to "suggestions.placePrediction.placeId,suggestions.placePrediction.text,suggestions.placePrediction.structuredFormat"
                )
            )

            if (json.has("error")) {
                val errMsg = json.getJSONObject("error").optString("message", "Places API (New) Error")
                return@withContext Result.failure(RuntimeException("Places API (New): $errMsg"))
            }

            val suggestions = json.optJSONArray("suggestions") ?: return@withContext Result.success(emptyList())
            val results = mutableListOf<SearchPrediction>()
            for (i in 0 until suggestions.length()) {
                val pred = suggestions.getJSONObject(i).optJSONObject("placePrediction") ?: continue
                val placeId = pred.optString("placeId")
                if (placeId.isBlank()) continue
                val sf = pred.optJSONObject("structuredFormat")
                val primary = sf?.optJSONObject("mainText")?.optString("text")
                    ?: pred.optJSONObject("text")?.optString("text")
                    ?: ""
                val secondary = sf?.optJSONObject("secondaryText")?.optString("text") ?: ""
                if (primary.isNotBlank()) {
                    results.add(SearchPrediction(placeId = placeId, primaryText = primary, secondaryText = secondary))
                }
            }
            Result.success(results)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Places API (New): Rich Place Details (photos, hours, phone, website, summary, rating, reviews)
     */
    suspend fun fetchFullPlaceDetails(placeId: String): Result<Pair<Gta6Blip, PlaceDetailInfo>> = withContext(Dispatchers.IO) {
        if (!isApiKeyValid()) {
            return@withContext Result.failure(IllegalStateException("Missing API Key"))
        }
        try {
            val cleanId = placeId.removePrefix("places/")
            val fieldMask = listOf(
                "id",
                "displayName",
                "primaryTypeDisplayName",
                "formattedAddress",
                "shortFormattedAddress",
                "location",
                "types",
                "rating",
                "userRatingCount",
                "priceLevel",
                "nationalPhoneNumber",
                "internationalPhoneNumber",
                "websiteUri",
                "googleMapsUri",
                "editorialSummary",
                "regularOpeningHours.openNow",
                "regularOpeningHours.weekdayDescriptions",
                "photos.name",
                "reviews"
            ).joinToString(",")

            val json = httpRequestJson(
                urlString = "https://places.googleapis.com/v1/places/$cleanId?languageCode=zh-HK",
                method = "GET",
                body = null,
                headers = mapOf(
                    "X-Goog-Api-Key" to apiKey,
                    "X-Goog-FieldMask" to fieldMask
                )
            )

            if (json.has("error")) {
                val errMsg = json.getJSONObject("error").optString("message", "Place Details (New) Error")
                return@withContext Result.failure(RuntimeException("Places API (New): $errMsg"))
            }

            val loc = json.getJSONObject("location")
            val typesArr = json.optJSONArray("types")
            val types = mutableListOf<String>()
            if (typesArr != null) {
                for (i in 0 until typesArr.length()) types.add(typesArr.getString(i))
            }
            val mappedType = if (isSinopecName(json.optJSONObject("displayName")?.optString("text").orEmpty())) {
                Gta6BlipType.SINOPEC_STATION
            } else {
                mapGoogleTypesToGta6Blip(types)
            }
            val title = json.optJSONObject("displayName")?.optString("text") ?: "TARGET LOCATION"
            val shortAddr = json.optString("shortFormattedAddress")
            val fullAddr = json.optString("formattedAddress", shortAddr.ifBlank { "VICE SECTOR" })

            val hoursObj = json.optJSONObject("regularOpeningHours")
            val openNow = if (hoursObj != null && hoursObj.has("openNow")) hoursObj.optBoolean("openNow") else null
            val weekdayHours = mutableListOf<String>()
            val wdArr = hoursObj?.optJSONArray("weekdayDescriptions")
            if (wdArr != null) {
                for (i in 0 until wdArr.length()) weekdayHours.add(wdArr.getString(i))
            }

            val photoNames = mutableListOf<String>()
            val photosArr = json.optJSONArray("photos")
            if (photosArr != null) {
                val count = minOf(photosArr.length(), 6)
                for (i in 0 until count) {
                    val name = photosArr.getJSONObject(i).optString("name")
                    if (name.isNotBlank()) photoNames.add(name)
                }
            }

            val reviews = mutableListOf<PlaceReview>()
            val reviewsArr = json.optJSONArray("reviews")
            if (reviewsArr != null) {
                val count = minOf(reviewsArr.length(), 5)
                for (i in 0 until count) {
                    val rObj = reviewsArr.getJSONObject(i)
                    val author = rObj.optJSONObject("authorAttribution")?.optString("displayName") ?: "Local Guide"
                    val reviewText = rObj.optJSONObject("text")?.optString("text")
                        ?: rObj.optJSONObject("originalText")?.optString("text")
                        ?: ""
                    if (reviewText.isNotBlank()) {
                        reviews.add(
                            PlaceReview(
                                authorName = author,
                                rating = rObj.optInt("rating", 5),
                                relativeTime = rObj.optString("relativePublishTimeDescription", ""),
                                text = reviewText
                            )
                        )
                    }
                }
            }

            val priceLabel = when (json.optString("priceLevel")) {
                "PRICE_LEVEL_FREE" -> "免費"
                "PRICE_LEVEL_INEXPENSIVE" -> "$"
                "PRICE_LEVEL_MODERATE" -> "$$"
                "PRICE_LEVEL_EXPENSIVE" -> "$$$"
                "PRICE_LEVEL_VERY_EXPENSIVE" -> "$$$$"
                else -> null
            }

            val phone = json.optString("nationalPhoneNumber")
                .ifBlank { json.optString("internationalPhoneNumber") }
                .ifBlank { null }

            val ratingVal = if (json.has("rating")) json.optDouble("rating") else null

            val blip = Gta6Blip(
                id = "place_$cleanId",
                title = title,
                subtitle = shortAddr.ifBlank { fullAddr },
                position = LatLng(loc.getDouble("latitude"), loc.getDouble("longitude")),
                type = mappedType,
                tab = mappedType.defaultTab,
                letterBadge = if (mappedType == Gta6BlipType.MAIN_STORY) "V" else null,
                isNew = false,
                rating = ratingVal,
                isOpenNow = openNow,
                placeId = cleanId
            )

            val detail = PlaceDetailInfo(
                placeId = cleanId,
                primaryCategory = json.optJSONObject("primaryTypeDisplayName")?.optString("text"),
                formattedAddress = fullAddr,
                phoneNumber = phone,
                websiteUri = json.optString("websiteUri").ifBlank { null },
                googleMapsUri = json.optString("googleMapsUri").ifBlank { null },
                rating = ratingVal,
                userRatingCount = if (json.has("userRatingCount")) json.optInt("userRatingCount") else null,
                priceLevelLabel = priceLabel,
                editorialSummary = json.optJSONObject("editorialSummary")?.optString("text")?.ifBlank { null },
                isOpenNow = openNow,
                weekdayHours = weekdayHours,
                photoResourceNames = photoNames,
                reviews = reviews
            )

            Result.success(blip to detail)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Fetches Place Photo Bitmap from Places API (New) Media endpoint with in-memory LRU cache
     */
    suspend fun fetchPlacePhotoBitmap(photoResourceName: String, maxWidthPx: Int = 720): Bitmap? = withContext(Dispatchers.IO) {
        if (!isApiKeyValid() || photoResourceName.isBlank()) return@withContext null
        val cacheKey = "${photoResourceName}_$maxWidthPx"
        imageCache.get(cacheKey)?.let { return@withContext it }

        try {
            val urlStr = "https://places.googleapis.com/v1/$photoResourceName/media?maxWidthPx=$maxWidthPx&key=$apiKey"
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 10_000
                readTimeout = 10_000
            }
            try {
                if (conn.responseCode in 200..299) {
                    val bmp = BitmapFactory.decodeStream(conn.inputStream)
                    if (bmp != null) imageCache.put(cacheKey, bmp)
                    bmp
                } else null
            } finally {
                conn.disconnect()
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Fetches static Street View preview thumbnail (if Street View Static API is enabled)
     */
    suspend fun fetchStreetViewThumbnail(position: LatLng): Bitmap? = withContext(Dispatchers.IO) {
        if (!isApiKeyValid()) return@withContext null
        val key = "sv_${String.format("%.4f_%.4f", position.latitude, position.longitude)}"
        imageCache.get(key)?.let { return@withContext it }
        try {
            val urlStr = "https://maps.googleapis.com/maps/api/streetview" +
                "?size=480x260" +
                "&location=${position.latitude},${position.longitude}" +
                "&fov=85" +
                "&return_error_code=true" +
                "&key=$apiKey"
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
            }
            try {
                if (conn.responseCode in 200..299) {
                    val bmp = BitmapFactory.decodeStream(conn.inputStream)
                    if (bmp != null) imageCache.put(key, bmp)
                    bmp
                } else null
            } finally {
                conn.disconnect()
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Places API (New): POST https://places.googleapis.com/v1/places:searchNearby
     */
    suspend fun fetchNearbyGta6Blips(
        center: LatLng,
        radiusMeters: Double = 1800.0
    ): Result<List<Gta6Blip>> = withContext(Dispatchers.IO) {
        if (!isApiKeyValid()) {
            return@withContext Result.failure(IllegalStateException("Missing API Key"))
        }
        try {
            val includedTypes = JSONArray(
                listOf(
                    "gas_station",
                    "car_repair",
                    "hair_care",
                    "barber_shop",
                    "clothing_store",
                    "shopping_mall",
                    "restaurant",
                    "bar",
                    "night_club",
                    "police",
                    "hospital",
                    "transit_station",
                    "subway_station",
                    "lodging",
                    "park",
                    "tourist_attraction",
                    "hardware_store"
                )
            )

            val body = JSONObject().apply {
                put("includedTypes", includedTypes)
                put("maxResultCount", 20)
                put("languageCode", "zh-HK")
                put("rankPreference", "POPULARITY")
                put("locationRestriction", JSONObject().apply {
                    put("circle", JSONObject().apply {
                        put("center", JSONObject().apply {
                            put("latitude", center.latitude)
                            put("longitude", center.longitude)
                        })
                        put("radius", radiusMeters)
                    })
                })
            }

            val json = httpRequestJson(
                urlString = "https://places.googleapis.com/v1/places:searchNearby",
                method = "POST",
                body = body.toString(),
                headers = mapOf(
                    "X-Goog-Api-Key" to apiKey,
                    "X-Goog-FieldMask" to "places.id,places.displayName,places.shortFormattedAddress,places.formattedAddress,places.location,places.types,places.rating,places.regularOpeningHours.openNow"
                )
            )

            if (json.has("error")) {
                val errMsg = json.getJSONObject("error").optString("message", "Nearby Search (New) Error")
                return@withContext Result.failure(RuntimeException("Places API (New): $errMsg"))
            }

            val placesArr = json.optJSONArray("places") ?: return@withContext Result.success(emptyList())
            val blips = mutableListOf<Gta6Blip>()

            for (i in 0 until placesArr.length()) {
                val obj = placesArr.getJSONObject(i)
                val pid = obj.optString("id")
                if (pid.isBlank()) continue

                val loc = obj.optJSONObject("location") ?: continue
                val typesArr = obj.optJSONArray("types")
                val types = mutableListOf<String>()
                if (typesArr != null) {
                    for (t in 0 until typesArr.length()) types.add(typesArr.getString(t))
                }
                val title = obj.optJSONObject("displayName")?.optString("text") ?: "VENUE"
                val rawBlipType = mapGoogleTypesToGta6Blip(types)
                val blipType = if (isSinopecName(title)) Gta6BlipType.SINOPEC_STATION else rawBlipType
                val isErrand = blipType == Gta6BlipType.SIDE_ERRAND || blipType == Gta6BlipType.NIGHTLIFE_CLUB
                val subtitle = obj.optString("shortFormattedAddress")
                    .ifBlank { obj.optString("formattedAddress", "LEONIDA SECTOR") }

                blips.add(
                    Gta6Blip(
                        id = "nearby_$pid",
                        title = title,
                        subtitle = subtitle,
                        position = LatLng(loc.getDouble("latitude"), loc.getDouble("longitude")),
                        type = blipType,
                        tab = blipType.defaultTab,
                        letterBadge = when (blipType) {
                            Gta6BlipType.MAIN_STORY -> "V"
                            Gta6BlipType.SIDE_ERRAND -> "?"
                            else -> null
                        },
                        isNew = (i < 3),
                        isTimeSensitive = (isErrand && i % 2 == 1),
                        zoneRadiusMeters = if (blipType == Gta6BlipType.SIDE_ERRAND && i < 6) 140.0 else null,
                        rating = if (obj.has("rating")) obj.optDouble("rating") else null,
                        isOpenNow = obj.optJSONObject("regularOpeningHours")?.optBoolean("openNow"),
                        placeId = pid
                    )
                )
            }
            Result.success(blips)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Places API (New): Dedicated Text Search for Sinopec / 中石化 / 中國石化 gas stations nearby!
     */
    suspend fun fetchSinopecStations(
        center: LatLng,
        radiusMeters: Double = 12000.0
    ): Result<List<Gta6Blip>> = withContext(Dispatchers.IO) {
        if (!isApiKeyValid()) {
            return@withContext Result.failure(IllegalStateException("Missing API Key"))
        }
        try {
            val body = JSONObject().apply {
                put("textQuery", "中石化油站 Sinopec")
                put("includedType", "gas_station")
                put("maxResultCount", 20)
                put("languageCode", "zh-HK")
                put("locationBias", JSONObject().apply {
                    put("circle", JSONObject().apply {
                        put("center", JSONObject().apply {
                            put("latitude", center.latitude)
                            put("longitude", center.longitude)
                        })
                        put("radius", radiusMeters)
                    })
                })
            }

            val json = httpRequestJson(
                urlString = "https://places.googleapis.com/v1/places:searchText",
                method = "POST",
                body = body.toString(),
                headers = mapOf(
                    "X-Goog-Api-Key" to apiKey,
                    "X-Goog-FieldMask" to "places.id,places.displayName,places.shortFormattedAddress,places.formattedAddress,places.location,places.rating,places.regularOpeningHours.openNow"
                )
            )

            if (json.has("error")) {
                val errMsg = json.getJSONObject("error").optString("message", "Sinopec Search Error")
                return@withContext Result.failure(RuntimeException(errMsg))
            }

            val placesArr = json.optJSONArray("places") ?: return@withContext Result.success(emptyList())
            val results = mutableListOf<Gta6Blip>()
            for (i in 0 until placesArr.length()) {
                val obj = placesArr.getJSONObject(i)
                val pid = obj.optString("id")
                val loc = obj.optJSONObject("location") ?: continue
                val title = obj.optJSONObject("displayName")?.optString("text") ?: "中石化油站"
                if (!isSinopecName(title)) continue
                val subtitle = obj.optString("shortFormattedAddress")
                    .ifBlank { obj.optString("formattedAddress", "中石化油站") }
                results.add(
                    Gta6Blip(
                        id = "sinopec_$pid",
                        title = title,
                        subtitle = subtitle,
                        position = LatLng(loc.getDouble("latitude"), loc.getDouble("longitude")),
                        type = Gta6BlipType.SINOPEC_STATION,
                        tab = Gta6IndexTab.SINOPEC,
                        isNew = false,
                        rating = if (obj.has("rating")) obj.optDouble("rating") else null,
                        isOpenNow = obj.optJSONObject("regularOpeningHours")?.optBoolean("openNow"),
                        placeId = pid
                    )
                )
            }
            Result.success(results)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Reverse Geocoding: returns (districtHeader, fullFormattedAddress)
     */
    suspend fun reverseGeocode(location: LatLng): Pair<String, String> = withContext(Dispatchers.IO) {
        if (!isApiKeyValid()) return@withContext ("VICE SECTOR" to String.format("%.5f, %.5f", location.latitude, location.longitude))
        try {
            val urlStr = "https://maps.googleapis.com/maps/api/geocode/json" +
                "?latlng=${location.latitude},${location.longitude}" +
                "&language=zh-HK" +
                "&key=$apiKey"
            val json = httpRequestJson(urlStr, method = "GET", body = null, headers = emptyMap())
            if (json.optString("status") != "OK") {
                return@withContext ("ACTIVE GPS SECTOR" to String.format("%.5f, %.5f", location.latitude, location.longitude))
            }
            val results = json.optJSONArray("results")
            if (results == null || results.length() == 0) {
                return@withContext ("ACTIVE GPS SECTOR" to String.format("%.5f, %.5f", location.latitude, location.longitude))
            }

            val first = results.getJSONObject(0)
            val formatted = first.optString("formatted_address", "")
            val components = first.optJSONArray("address_components")
            var neighborhood = ""
            var locality = ""
            if (components != null) {
                for (i in 0 until components.length()) {
                    val comp = components.getJSONObject(i)
                    val types = comp.optJSONArray("types")?.toString().orEmpty()
                    if (neighborhood.isEmpty() && (types.contains("neighborhood") || types.contains("sublocality"))) {
                        neighborhood = comp.optString("short_name")
                    }
                    if (locality.isEmpty() && (types.contains("locality") || types.contains("administrative_area_level_1"))) {
                        locality = comp.optString("short_name")
                    }
                }
            }
            val district = when {
                neighborhood.isNotBlank() && locality.isNotBlank() && neighborhood != locality ->
                    "${neighborhood.uppercase()} // ${locality.uppercase()}"
                neighborhood.isNotBlank() -> neighborhood.uppercase()
                locality.isNotBlank() -> locality.uppercase()
                else -> "ACTIVE GPS SECTOR"
            }
            district to formatted.ifBlank { String.format("%.5f, %.5f", location.latitude, location.longitude) }
        } catch (_: Exception) {
            "ACTIVE GPS SECTOR" to String.format("%.5f, %.5f", location.latitude, location.longitude)
        }
    }

    suspend fun fetchDistrictName(location: LatLng): String = reverseGeocode(location).first

    private fun httpRequestJson(
        urlString: String,
        method: String,
        body: String?,
        headers: Map<String, String>
    ): JSONObject {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 12_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/json")
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
        }
        try {
            if (body != null) {
                conn.outputStream.use { os ->
                    os.write(body.toByteArray(Charsets.UTF_8))
                }
            }
            val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            return if (text.isNotBlank()) JSONObject(text) else JSONObject()
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        fun isSinopecName(name: String): Boolean {
            return name.contains("中石化") ||
                name.contains("中國石化") ||
                name.contains("中国石化") ||
                name.contains("sinopec", ignoreCase = true)
        }

        fun parseProtobufDurationSeconds(raw: String): Int {
            return raw.trim().removeSuffix("s").toDoubleOrNull()?.toInt() ?: 0
        }

        fun mapGoogleTypesToGta6Blip(types: List<String>): Gta6BlipType {
            val set = types.toSet()
            return when {
                set.contains("car_repair") || set.contains("car_wash") || set.contains("car_dealer") -> Gta6BlipType.MOD_SHOP
                set.contains("gas_station") || set.contains("electric_vehicle_charging_station") -> Gta6BlipType.GAS_STATION
                set.contains("barber_shop") || set.contains("hair_care") || set.contains("hair_salon") || set.contains("beauty_salon") -> Gta6BlipType.BARBERSHOP
                set.contains("clothing_store") || set.contains("shoe_store") || set.contains("shopping_mall") -> Gta6BlipType.CLOTHING_RETAIL
                set.contains("night_club") || set.contains("bar") || set.contains("casino") -> Gta6BlipType.NIGHTLIFE_CLUB
                set.contains("restaurant") || set.contains("cafe") || set.contains("bakery") || set.contains("fast_food_restaurant") -> Gta6BlipType.FOOD_DINER
                set.contains("police") -> Gta6BlipType.POLICE_VCPD
                set.contains("hospital") || set.contains("pharmacy") || set.contains("doctor") -> Gta6BlipType.HOSPITAL
                set.contains("lodging") || set.contains("hotel") -> Gta6BlipType.SAFEHOUSE
                set.contains("transit_station") || set.contains("subway_station") || set.contains("bus_station") || set.contains("taxi_stand") -> Gta6BlipType.TRANSIT_CAB
                set.contains("hardware_store") || set.contains("sporting_goods_store") -> Gta6BlipType.AMMU_NATION
                set.contains("park") || set.contains("museum") -> Gta6BlipType.COLLECTIBLE
                set.contains("tourist_attraction") || set.contains("amusement_park") -> Gta6BlipType.SIDE_ERRAND
                else -> Gta6BlipType.OPTIONAL_STORY
            }
        }

        fun parseManeuver(raw: String, instruction: String): ManeuverType {
            val r = raw.uppercase()
            return when {
                r == "UTURN_LEFT" -> ManeuverType.UTURN_LEFT
                r == "UTURN_RIGHT" -> ManeuverType.UTURN_RIGHT
                r.contains("ROUNDABOUT") -> ManeuverType.ROUNDABOUT
                r == "TURN_SHARP_LEFT" -> ManeuverType.SHARP_LEFT
                r == "TURN_SHARP_RIGHT" -> ManeuverType.SHARP_RIGHT
                r == "TURN_SLIGHT_LEFT" || r == "RAMP_LEFT" || r == "FORK_LEFT" -> ManeuverType.SLIGHT_LEFT
                r == "TURN_SLIGHT_RIGHT" || r == "RAMP_RIGHT" || r == "FORK_RIGHT" -> ManeuverType.SLIGHT_RIGHT
                r == "TURN_LEFT" -> ManeuverType.LEFT
                r == "TURN_RIGHT" -> ManeuverType.RIGHT
                r == "MERGE" -> ManeuverType.MERGE
                instruction.contains("左轉") || instruction.contains("Turn left", ignoreCase = true) -> ManeuverType.LEFT
                instruction.contains("右轉") || instruction.contains("Turn right", ignoreCase = true) -> ManeuverType.RIGHT
                instruction.contains("迴旋處") || instruction.contains("roundabout", ignoreCase = true) -> ManeuverType.ROUNDABOUT
                else -> ManeuverType.STRAIGHT
            }
        }

        fun buildGta6Lanes(maneuver: ManeuverType): List<LaneSlot> = when (maneuver) {
            ManeuverType.LEFT, ManeuverType.SHARP_LEFT, ManeuverType.UTURN_LEFT -> listOf(
                LaneSlot(ManeuverType.LEFT, true),
                LaneSlot(ManeuverType.STRAIGHT, false),
                LaneSlot(ManeuverType.STRAIGHT, false),
                LaneSlot(ManeuverType.RIGHT, false)
            )
            ManeuverType.SLIGHT_LEFT -> listOf(
                LaneSlot(ManeuverType.SLIGHT_LEFT, true),
                LaneSlot(ManeuverType.SLIGHT_LEFT, true),
                LaneSlot(ManeuverType.STRAIGHT, false)
            )
            ManeuverType.RIGHT, ManeuverType.SHARP_RIGHT, ManeuverType.UTURN_RIGHT -> listOf(
                LaneSlot(ManeuverType.LEFT, false),
                LaneSlot(ManeuverType.STRAIGHT, false),
                LaneSlot(ManeuverType.STRAIGHT, false),
                LaneSlot(ManeuverType.RIGHT, true)
            )
            ManeuverType.SLIGHT_RIGHT -> listOf(
                LaneSlot(ManeuverType.STRAIGHT, false),
                LaneSlot(ManeuverType.SLIGHT_RIGHT, true),
                LaneSlot(ManeuverType.SLIGHT_RIGHT, true)
            )
            ManeuverType.ROUNDABOUT -> listOf(
                LaneSlot(ManeuverType.STRAIGHT, false),
                LaneSlot(ManeuverType.ROUNDABOUT, true),
                LaneSlot(ManeuverType.RIGHT, false)
            )
            ManeuverType.ARRIVE -> listOf(
                LaneSlot(ManeuverType.ARRIVE, true)
            )
            else -> listOf(
                LaneSlot(ManeuverType.LEFT, false),
                LaneSlot(ManeuverType.STRAIGHT, true),
                LaneSlot(ManeuverType.STRAIGHT, true),
                LaneSlot(ManeuverType.RIGHT, false)
            )
        }

        private fun extractRoadName(instruction: String, fallback: String): String {
            val regex = Regex("(?:into|onto|toward|往|入|沿)\\s*([^·,，。\n]+)", RegexOption.IGNORE_CASE)
            val m = regex.find(instruction)
            val found = m?.groupValues?.getOrNull(1)?.trim()
            return if (!found.isNullOrBlank()) found.take(32).uppercase() else fallback.take(32).uppercase()
        }

        fun decodePolyline(encoded: String): List<LatLng> {
            val poly = ArrayList<LatLng>()
            var index = 0
            val len = encoded.length
            var lat = 0
            var lng = 0
            while (index < len) {
                var b: Int
                var shift = 0
                var result = 0
                do {
                    b = encoded[index++].code - 63
                    result = result or ((b and 0x1f) shl shift)
                    shift += 5
                } while (b >= 0x20 && index < len)
                val dlat = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
                lat += dlat

                shift = 0
                result = 0
                while (index < len) {
                    b = encoded[index++].code - 63
                    result = result or ((b and 0x1f) shl shift)
                    shift += 5
                    if (b < 0x20) break
                }
                val dlng = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
                lng += dlng

                poly.add(LatLng(lat / 1E5, lng / 1E5))
            }
            return poly
        }

        fun distanceMeters(a: LatLng, b: LatLng): Double {
            val r = 6371000.0
            val dLat = Math.toRadians(b.latitude - a.latitude)
            val dLng = Math.toRadians(b.longitude - a.longitude)
            val lat1 = Math.toRadians(a.latitude)
            val lat2 = Math.toRadians(b.latitude)
            val h = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLng / 2).pow(2)
            return 2 * r * atan2(sqrt(h), sqrt(1 - h))
        }

        fun bearingDegrees(from: LatLng, to: LatLng): Float {
            val lat1 = Math.toRadians(from.latitude)
            val lat2 = Math.toRadians(to.latitude)
            val dLng = Math.toRadians(to.longitude - from.longitude)
            val y = sin(dLng) * cos(lat2)
            val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLng)
            val brng = Math.toDegrees(atan2(y, x))
            return ((brng + 360.0) % 360.0).toFloat()
        }

        fun formatDistanceGta6(meters: Int, unit: DistanceUnit = DistanceUnit.METRIC): String {
            return if (unit == DistanceUnit.IMPERIAL) {
                val feet = (meters * 3.28084).roundToInt()
                if (feet >= 1000) String.format("%.2f MI", meters / 1609.344) else "$feet FT"
            } else {
                when {
                    meters >= 1000 -> String.format("%.2f KM", meters / 1000.0)
                    meters >= 100 -> "${(meters / 10) * 10} M"
                    else -> "$meters M"
                }
            }
        }

        fun convertSpeed(speedKmh: Int, unit: DistanceUnit): Int {
            return if (unit == DistanceUnit.IMPERIAL) (speedKmh * 0.621371f).roundToInt() else speedKmh
        }

        fun formatDurationGta6(seconds: Int): String {
            val mins = (seconds / 60).coerceAtLeast(1)
            return if (mins >= 60) "${mins / 60}H ${mins % 60}M" else "$mins MIN"
        }
    }
}
