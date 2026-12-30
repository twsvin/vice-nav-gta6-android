package com.vicenav.gta6.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Xml
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Real-world Road Intelligence Client:
 * 1) Real traffic signal locations along the active GPS route via OpenStreetMap Overpass API
 * 2) Official Hong Kong Transport Department Real-Time Traffic CCTV Cameras (DATA.GOV.HK)
 * 3) Smart Hong Kong Tunnel Corridor Detector (Harbour / Kowloon-NT / TKO / Aberdeen / Tai Lam)
 */
class RoadIntelligenceClient {

    @Volatile
    private var cachedHkCameras: List<HkTrafficCamera>? = null

    /**
     * Fetches real traffic signal intersections along the active route polyline via OpenStreetMap Overpass API,
     * keeping only traffic lights physically on/adjacent to the route (<= 28m) and sorted along the path.
     */
    suspend fun fetchTrafficLightsAlongRoute(polyline: List<LatLng>): List<TrafficSignalPoint> = withContext(Dispatchers.IO) {
        if (polyline.size < 2) return@withContext emptyList()
        try {
            var minLat = Double.MAX_VALUE
            var maxLat = -Double.MAX_VALUE
            var minLng = Double.MAX_VALUE
            var maxLng = -Double.MAX_VALUE
            polyline.forEach { p ->
                if (p.latitude < minLat) minLat = p.latitude
                if (p.latitude > maxLat) maxLat = p.latitude
                if (p.longitude < minLng) minLng = p.longitude
                if (p.longitude > maxLng) maxLng = p.longitude
            }
            // Clamp huge cross-country boxes for fast query
            if ((maxLat - minLat) > 0.45 || (maxLng - minLng) > 0.45) return@withContext emptyList()

            val pad = 0.0012
            val query = "[out:json][timeout:10];node[\"highway\"=\"traffic_signals\"](${minLat - pad},${minLng - pad},${maxLat + pad},${maxLng + pad});out body;"
            val url = URL("https://overpass-api.de/api/interpreter")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                setRequestProperty("User-Agent", "ViceNavGTA6-Android/1.3")
            }
            val body = "data=${URLEncoder.encode(query, "UTF-8")}"
            val responseText = try {
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode !in 200..299) return@withContext emptyList()
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }

            val json = JSONObject(responseText)
            val elements = json.optJSONArray("elements") ?: return@withContext emptyList()

            // Subsample polyline for super-fast matching
            val stride = (polyline.size / 260).coerceAtLeast(1)
            val matched = mutableListOf<TrafficSignalPoint>()

            for (i in 0 until elements.length()) {
                val el = elements.getJSONObject(i)
                val lat = el.optDouble("lat", Double.NaN)
                val lon = el.optDouble("lon", Double.NaN)
                if (lat.isNaN() || lon.isNaN()) continue
                val pos = LatLng(lat, lon)

                var bestDist = Double.MAX_VALUE
                var bestIdx = -1
                var pIdx = 0
                while (pIdx < polyline.size) {
                    val d = GoogleMapsApiClient.distanceMeters(pos, polyline[pIdx])
                    if (d < bestDist) {
                        bestDist = d
                        bestIdx = pIdx
                    }
                    pIdx += stride
                }
                if (bestDist <= 28.0 && bestIdx >= 0) {
                    matched.add(
                        TrafficSignalPoint(
                            id = "osm_sig_${el.optLong("id", i.toLong())}",
                            position = pos,
                            polylineIndex = bestIdx
                        )
                    )
                }
            }

            // Sort along route and deduplicate nearby opposing poles at the same junction (within 55m)
            val sorted = matched.sortedBy { it.polylineIndex }
            val deduped = mutableListOf<TrafficSignalPoint>()
            for (sig in sorted) {
                val tooClose = deduped.any { GoogleMapsApiClient.distanceMeters(it.position, sig.position) < 55.0 }
                if (!tooClose) deduped.add(sig)
            }
            deduped
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Fetches & caches official Hong Kong Transport Department Traffic Camera catalog (Traditional Chinese XML)
     */
    suspend fun fetchAllHkTrafficCameras(): List<HkTrafficCamera> = withContext(Dispatchers.IO) {
        cachedHkCameras?.let { return@withContext it }
        try {
            val url = URL("https://static.data.gov.hk/td/traffic-snapshot-images/code/Traffic_Camera_Locations_Tc.xml")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 12_000
                instanceFollowRedirects = true
            }
            val parsed = try {
                if (conn.responseCode !in 200..299) return@withContext emptyList()
                parseHkCameraXml(conn.inputStream)
            } finally {
                conn.disconnect()
            }
            if (parsed.isNotEmpty()) {
                cachedHkCameras = parsed
            }
            parsed
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun findNearestHkCameras(
        anchor: LatLng,
        routePolyline: List<LatLng>? = null,
        maxCount: Int = 8,
        maxDistanceMeters: Double = 4500.0
    ): List<HkTrafficCamera> = withContext(Dispatchers.IO) {
        val all = fetchAllHkTrafficCameras()
        if (all.isEmpty()) return@withContext emptyList()

        if (!routePolyline.isNullOrEmpty()) {
            // Find cameras near the route ahead!
            val stride = (routePolyline.size / 40).coerceAtLeast(1)
            val sampledRoute = routePolyline.filterIndexed { idx, _ -> idx % stride == 0 }
            all.mapNotNull { cam ->
                val minDistToRoute = sampledRoute.minOfOrNull { GoogleMapsApiClient.distanceMeters(cam.position, it) }
                    ?: Double.MAX_VALUE
                if (minDistToRoute <= 450.0) {
                    cam to GoogleMapsApiClient.distanceMeters(anchor, cam.position)
                } else null
            }
                .sortedBy { it.second }
                .take(maxCount)
                .map { it.first }
                .ifEmpty {
                    // Fallback to closest cameras around anchor
                    all.map { it to GoogleMapsApiClient.distanceMeters(anchor, it.position) }
                        .filter { it.second <= maxDistanceMeters }
                        .sortedBy { it.second }
                        .take(maxCount)
                        .map { it.first }
                }
        } else {
            all.map { it to GoogleMapsApiClient.distanceMeters(anchor, it.position) }
                .filter { it.second <= maxDistanceMeters }
                .sortedBy { it.second }
                .take(maxCount)
                .map { it.first }
        }
    }

    suspend fun fetchLiveCctvBitmap(camera: HkTrafficCamera): Bitmap? = withContext(Dispatchers.IO) {
        val cacheBuster = System.currentTimeMillis()
        val urlsToTry = listOf(
            if (camera.imageUrl.contains("?")) "${camera.imageUrl}&t=$cacheBuster" else "${camera.imageUrl}?t=$cacheBuster",
            "https://tdcctv.data.one.gov.hk/${camera.key}.JPG?t=$cacheBuster"
        ).distinct()

        for (urlStr in urlsToTry) {
            try {
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    setRequestProperty("Cache-Control", "no-cache")
                }
                try {
                    if (conn.responseCode in 200..299) {
                        val bmp = BitmapFactory.decodeStream(conn.inputStream)
                        if (bmp != null) return@withContext bmp
                    }
                } finally {
                    conn.disconnect()
                }
            } catch (_: Exception) {
                continue
            }
        }
        null
    }

    private fun parseHkCameraXml(input: java.io.InputStream): List<HkTrafficCamera> {
        val list = mutableListOf<HkTrafficCamera>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(input, "UTF-8")

        var eventType = parser.eventType
        var key = ""
        var region = ""
        var desc = ""
        var latStr = ""
        var lngStr = ""
        var urlStr = ""
        var currentTag = ""

        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name.lowercase()
                    currentTag = tag
                    if (tag == "image" || tag == "camera" || tag == "location") {
                        key = ""
                        region = ""
                        desc = ""
                        latStr = ""
                        lngStr = ""
                        urlStr = ""
                    }
                }
                XmlPullParser.TEXT -> {
                    val text = parser.text?.trim().orEmpty()
                    if (text.isNotEmpty()) {
                        when (currentTag) {
                            "key", "id", "camera_id", "cam_id" -> key = text
                            "region" -> region = text
                            "description", "name" -> desc = text
                            "latitude", "lat" -> latStr = text
                            "longitude", "long", "lng" -> lngStr = text
                            "url" -> urlStr = text
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.lowercase()
                    if (tag == "image" || tag == "camera") {
                        val lat = latStr.toDoubleOrNull()
                        val lng = lngStr.toDoubleOrNull()
                        if (key.isNotBlank() && lat != null && lng != null && lat in 22.1..22.6 && lng in 113.8..114.5) {
                            val finalUrl = urlStr.ifBlank { "https://tdcctv.data.one.gov.hk/$key.JPG" }
                                .replace("http://", "https://")
                            list.add(
                                HkTrafficCamera(
                                    key = key,
                                    region = region.ifBlank { "香港" },
                                    description = desc.ifBlank { "路面鏡頭 $key" },
                                    position = LatLng(lat, lng),
                                    imageUrl = finalUrl
                                )
                            )
                        }
                    }
                    currentTag = ""
                }
            }
            eventType = parser.next()
        }
        return list
    }

    companion object {
        /**
         * Smart Hong Kong Tunnel Corridor Detector:
         * - Detects Victoria Harbour crossing (Hong Kong Island <-> Kowloon/NT) -> highlights 紅隧 / 西隧 / 東隧
         * - Detects Kowloon <-> Sha Tin / NT crossing -> highlights 獅隧 / 大老山 / 尖山 / 城門
         * - Detects Tseung Kwan O / Aberdeen / Tai Lam crossings -> highlights corresponding tunnels
         */
        fun detectSuggestedTunnels(origin: LatLng, destination: LatLng): List<HkTunnelOption> {
            val isOriginInHk = origin.latitude in 22.14..22.57 && origin.longitude in 113.82..114.44
            val isDestInHk = destination.latitude in 22.14..22.57 && destination.longitude in 113.82..114.44
            if (!isOriginInHk && !isDestInHk) return emptyList()

            val suggestions = LinkedHashSet<HkTunnelOption>()

            // 1. Tseung Kwan O corridor (east of lng 114.245)
            val oneInTko = (origin.longitude > 114.245 && origin.latitude in 22.28..22.34) !=
                (destination.longitude > 114.245 && destination.latitude in 22.28..22.34)
            if (oneInTko) {
                suggestions.add(HkTunnelOption.TKO_TUNNEL)
                suggestions.add(HkTunnelOption.TKO_LAM_TIN)
                suggestions.add(HkTunnelOption.SAU_MAU_PING_HILL)
            }

            // 2. Cross-Harbour check (rough Victoria Harbour line ~ lat 22.292)
            val originIsHkIsland = origin.latitude < 22.292 && origin.longitude in 114.11..114.27
            val destIsHkIsland = destination.latitude < 22.292 && destination.longitude in 114.11..114.27
            if (originIsHkIsland != destIsHkIsland) {
                suggestions.add(HkTunnelOption.CROSS_HARBOUR)
                suggestions.add(HkTunnelOption.EASTERN_HARBOUR)
                suggestions.add(HkTunnelOption.WESTERN_HARBOUR)
            }

            // 3. Hong Kong Island South (Aberdeen / Wong Chuk Hang / Ap Lei Chau / Southern District)
            val oneInSouth = (origin.latitude < 22.264 && origin.longitude in 114.12..114.24) !=
                (destination.latitude < 22.264 && destination.longitude in 114.12..114.24)
            if (oneInSouth) {
                suggestions.add(HkTunnelOption.ABERDEEN)
                suggestions.add(HkTunnelOption.POK_FU_LAM_ROAD)
            }

            // 4. Kowloon <-> Sha Tin / East NT check (~ lat 22.355 ridge)
            val southOfRidge = minOf(origin.latitude, destination.latitude) < 22.348
            val northOfRidge = maxOf(origin.latitude, destination.latitude) > 22.365
            if (southOfRidge && northOfRidge) {
                suggestions.add(HkTunnelOption.LION_ROCK)
                suggestions.add(HkTunnelOption.TATES_CAIRN)
                suggestions.add(HkTunnelOption.EAGLES_NEST)
                suggestions.add(HkTunnelOption.SHING_MUN)
            }

            // 5. Yuen Long / Tuen Mun / NW NT (Tai Lam Tunnel / Tuen Mun Road)
            val oneInNwNt = (origin.latitude > 22.385 && origin.longitude < 114.07) !=
                (destination.latitude > 22.385 && destination.longitude < 114.07)
            if (oneInNwNt) {
                suggestions.add(HkTunnelOption.TAI_LAM)
                suggestions.add(HkTunnelOption.TUEN_MUN_ROAD)
            }

            return suggestions.toList()
        }
    }
}
