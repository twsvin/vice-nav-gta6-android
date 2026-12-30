package com.vicenav.gta6.ui.screen

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.model.LatLng
import com.vicenav.gta6.BuildConfig
import com.vicenav.gta6.data.AppUpdater
import com.vicenav.gta6.data.GoogleMapsApiClient
import com.vicenav.gta6.data.Gta6Blip
import com.vicenav.gta6.data.Gta6BlipType
import com.vicenav.gta6.data.Gta6IndexTab
import com.vicenav.gta6.data.Gta6MapUiState
import com.vicenav.gta6.data.HazardType
import com.vicenav.gta6.data.HkTrafficCamera
import com.vicenav.gta6.data.HkTunnelOption
import com.vicenav.gta6.data.HudMode
import com.vicenav.gta6.data.LocationHeadingTracker
import com.vicenav.gta6.data.NavigationVoiceEngine
import com.vicenav.gta6.data.PlaceDetailInfo
import com.vicenav.gta6.data.RecentSearchEntry
import com.vicenav.gta6.data.RecentSearchRepository
import com.vicenav.gta6.data.RoadHazard
import com.vicenav.gta6.data.RoadHazardsRepository
import com.vicenav.gta6.data.RoadIntelligenceClient
import com.vicenav.gta6.data.SavedPlaceSearchMatcher
import com.vicenav.gta6.data.SavedPlacesRepository
import com.vicenav.gta6.data.SearchPrediction
import com.vicenav.gta6.data.SettingsRepository
import com.vicenav.gta6.data.StreetViewTarget
import com.vicenav.gta6.data.TrafficSignalPoint
import com.vicenav.gta6.data.TrafficSpeedLevel
import com.vicenav.gta6.data.TravelMode
import com.vicenav.gta6.data.TunnelCorridor
import com.vicenav.gta6.data.UserSettings
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class Gta6MapViewModel(application: Application) : AndroidViewModel(application) {

    private val apiClient = GoogleMapsApiClient(BuildConfig.MAPS_API_KEY)
    private val roadIntel = RoadIntelligenceClient()
    private val settingsRepo = SettingsRepository(application)
    private val savedPlacesRepo = SavedPlacesRepository(application)
    private val recentSearchRepo = RecentSearchRepository(application)
    private val hazardsRepo = RoadHazardsRepository(application)
    private val voiceEngine = NavigationVoiceEngine(application)

    private val _uiState = MutableStateFlow(
        Gta6MapUiState(
            settings = settingsRepo.load(),
            apiKeyConfigured = apiClient.isApiKeyValid()
        )
    )
    val uiState: StateFlow<Gta6MapUiState> = _uiState.asStateFlow()

    private var lastGpsMovingBearingTimeMs = 0L

    private val locationTracker = LocationHeadingTracker(
        context = application,
        onLocationUpdate = { latLng, speedKmh, gpsBearing ->
            handleRealLocationUpdate(latLng, speedKmh, gpsBearing)
        },
        onCompassUpdate = { azimuth ->
            val current = _uiState.value
            if (current.isSimulatingDrive) return@LocationHeadingTracker

            val isDedicatedDrivingNav = current.hudMode == HudMode.DRIVE_HUD &&
                current.activeRoute != null &&
                current.activeRoute.travelMode != TravelMode.WALK
            val hasFreshGpsDriveHeading = isDedicatedDrivingNav &&
                current.speedKmh >= 10 &&
                (System.currentTimeMillis() - lastGpsMovingBearingTimeMs) < 3500L

            // In non-navigation mode (browse/pause/preview/on-foot), ALWAYS rotate chevron live with device compass!
            // In driving navigation mode, yield to GPS course while actively moving >= 10 km/h, and use compass when stopped/walking.
            if (!hasFreshGpsDriveHeading) {
                _uiState.update { it.copy(userBearing = azimuth) }
            }
        }
    )

    private var searchJob: Job? = null
    private var detailJob: Job? = null
    private var intelJob: Job? = null
    private var offRouteStrikeCount = 0
    private var lastRerouteTimeMs = 0L
    private var simJob: Job? = null
    private var hasFetchedInitialNearby = false
    private var lastDistrictFetchLocation: LatLng? = null

    init {
        locationTracker.startCompass()
        val persistedSaved = savedPlacesRepo.loadAll()
        val persistedRecent = recentSearchRepo.loadAll()
        val persistedHazards = hazardsRepo.loadActive()
        _uiState.update {
            it.copy(
                blips = if (persistedSaved.isNotEmpty()) persistedSaved else it.blips,
                recentSearches = persistedRecent,
                roadHazards = persistedHazards
            )
        }
        seedStarterTacticalMarkers(_uiState.value.userLocation)
        loadNearbyHkCameras(_uiState.value.userLocation, null)
        checkForAppUpdate(silent = true)
    }

    fun checkForAppUpdate(silent: Boolean = false) {
        if (_uiState.value.isCheckingUpdate || _uiState.value.updateDownloadProgress != null) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCheckingUpdate = true,
                    updateStatusText = if (silent) it.updateStatusText else "正在連線 GitHub 檢查最新版本..."
                )
            }
            val result = AppUpdater.checkLatestRelease(BuildConfig.VERSION_NAME)
            result.onSuccess { info ->
                _uiState.update {
                    it.copy(
                        isCheckingUpdate = false,
                        availableUpdate = info,
                        updateStatusText = if (info != null) {
                            "發現新版本 v${info.latestVersion}（目前 v${BuildConfig.VERSION_NAME}）"
                        } else if (!silent) {
                            "已經係最新版本 v${BuildConfig.VERSION_NAME}"
                        } else {
                            null
                        }
                    )
                }
                if (!silent) {
                    showBanner(
                        if (info != null) "發現新版本 v${info.latestVersion}，可即時於設定內更新！"
                        else "目前已經係最新版本 v${BuildConfig.VERSION_NAME}"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isCheckingUpdate = false,
                        updateStatusText = if (silent) it.updateStatusText else "檢查更新失敗：${err.message}"
                    )
                }
            }
        }
    }

    fun downloadAndInstallUpdate() {
        val info = _uiState.value.availableUpdate ?: return
        if (_uiState.value.updateDownloadProgress != null) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    updateDownloadProgress = 0,
                    updateStatusText = "正在下載 v${info.latestVersion} (0%)..."
                )
            }
            val res = AppUpdater.downloadAndInstallApk(
                context = getApplication(),
                info = info,
                onProgress = { pct ->
                    _uiState.update {
                        it.copy(
                            updateDownloadProgress = pct,
                            updateStatusText = "正在下載 v${info.latestVersion} ($pct%)..."
                        )
                    }
                }
            )
            res.onSuccess { launched ->
                _uiState.update {
                    it.copy(
                        updateDownloadProgress = null,
                        updateStatusText = if (launched) {
                            "下載完成！請喺系統彈窗撳「更新」安裝 v${info.latestVersion}"
                        } else {
                            "請先開啟「允許安裝未知應用程式」，再返嚟撳一次立即更新"
                        }
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        updateDownloadProgress = null,
                        updateStatusText = "下載失敗：${err.message}"
                    )
                }
                showBanner("更新下載失敗：${err.message}")
            }
        }
    }

    fun onAppForeground() {
        locationTracker.startCompass()
        if (_uiState.value.locationPermissionGranted) {
            locationTracker.startLocationUpdates()
        }
    }

    fun onAppBackground() {
        locationTracker.stopCompass()
    }

    fun onLocationPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(locationPermissionGranted = granted) }
        if (granted) {
            locationTracker.startLocationUpdates()
            locationTracker.startCompass()
        } else {
            showBanner("未開啟 GPS 定位權限，暫時以預設座標運作")
        }
    }

    private fun handleRealLocationUpdate(latLng: LatLng, speedKmh: Int, gpsBearing: Float?) {
        val prev = _uiState.value
        if (prev.isSimulatingDrive) return

        val firstFix = !prev.hasGpsLock
        val isDedicatedDrivingNav = prev.hudMode == HudMode.DRIVE_HUD &&
            prev.activeRoute != null &&
            prev.activeRoute.travelMode != TravelMode.WALK
        val useGpsCourse = isDedicatedDrivingNav && gpsBearing != null && speedKmh >= 10
        if (useGpsCourse) {
            lastGpsMovingBearingTimeMs = System.currentTimeMillis()
        }

        _uiState.update { state ->
            state.copy(
                userLocation = latLng,
                hasGpsLock = true,
                speedKmh = speedKmh,
                userBearing = if (useGpsCourse) gpsBearing!! else state.userBearing
            )
        }

        if (firstFix || !hasFetchedInitialNearby) {
            hasFetchedInitialNearby = true
            seedStarterTacticalMarkers(latLng)
            refreshNearbyPlaces(latLng)
            updateDistrictName(latLng)
            loadNearbyHkCameras(latLng, prev.activeRoute?.polylinePoints)
        } else {
            val lastDistLoc = lastDistrictFetchLocation
            if (lastDistLoc == null || GoogleMapsApiClient.distanceMeters(lastDistLoc, latLng) > 350.0) {
                updateDistrictName(latLng)
            }
        }

        updateNavigationProgress(latLng)
        updateProximityHazardCheck(latLng)
    }

    private fun seedStarterTacticalMarkers(anchor: LatLng) {
        val existingReal = _uiState.value.blips.filter { !it.id.startsWith("starter_") }
        val starters = listOf(
            Gta6Blip(
                id = "starter_story_j",
                title = "JASON // MEETUP POINT",
                subtitle = "主線目標點 · 長按地圖可設任意目的地",
                position = LatLng(anchor.latitude + 0.0042, anchor.longitude + 0.0036),
                type = Gta6BlipType.MAIN_STORY,
                tab = Gta6IndexTab.MISSIONS,
                letterBadge = "J",
                isNew = true
            ),
            Gta6Blip(
                id = "starter_story_l",
                title = "LUCIA // RECON BRIEF",
                subtitle = "支線任務 · Vice Sector",
                position = LatLng(anchor.latitude - 0.0035, anchor.longitude + 0.0052),
                type = Gta6BlipType.OPTIONAL_STORY,
                tab = Gta6IndexTab.MISSIONS,
                letterBadge = "L",
                isTimeSensitive = true
            ),
            Gta6Blip(
                id = "starter_errand",
                title = "SPONTANEOUS DROP",
                subtitle = "限時紫色探索區域",
                position = LatLng(anchor.latitude + 0.0028, anchor.longitude - 0.0045),
                type = Gta6BlipType.SIDE_ERRAND,
                tab = Gta6IndexTab.ERRANDS,
                letterBadge = "?",
                isTimeSensitive = true,
                zoneRadiusMeters = 160.0
            ),
            Gta6Blip(
                id = "starter_safehouse",
                title = "VICE SAFEHOUSE",
                subtitle = "已儲存安全屋",
                position = LatLng(anchor.latitude - 0.0022, anchor.longitude - 0.0024),
                type = Gta6BlipType.SAFEHOUSE,
                tab = Gta6IndexTab.SAFEHOUSES
            )
        )
        _uiState.update { it.copy(blips = starters + existingReal) }
    }

    fun refreshNearbyPlaces(center: LatLng = _uiState.value.userLocation) {
        if (!apiClient.isApiKeyValid()) return
        val radius = _uiState.value.settings.nearbyRadiusMeters.toDouble()
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingNearby = true) }
            val nearbyResult = apiClient.fetchNearbyGta6Blips(center, radius)
            val sinopecResult = apiClient.fetchSinopecStations(center, 12000.0)

            val nearbyList = nearbyResult.getOrDefault(emptyList())
            val sinopecList = sinopecResult.getOrDefault(emptyList())
            val seenPlaceIds = HashSet<String>()
            val combinedFetched = buildList {
                // Prioritize Sinopec red icons first so duplicates stay classified as SINOPEC
                sinopecList.forEach { s ->
                    if (s.placeId == null || seenPlaceIds.add(s.placeId)) add(s)
                }
                nearbyList.forEach { n ->
                    if (n.placeId == null || seenPlaceIds.add(n.placeId)) add(n)
                }
            }

            if (combinedFetched.isNotEmpty()) {
                _uiState.update { state ->
                    val customOrStarter = state.blips.filter {
                        it.id.startsWith("starter_") || it.id.startsWith("wp_") || it.id.startsWith("saved_")
                    }
                    val savedOnly = customOrStarter.filter { it.id.startsWith("saved_") }
                    // Never duplicate an already-saved custom-named place with its old Google name!
                    val nonDuplicateFetched = combinedFetched.filter { fetched ->
                        savedOnly.none { saved -> matchesSameLocation(saved, fetched) }
                    }
                    state.copy(
                        blips = customOrStarter + nonDuplicateFetched,
                        isLoadingNearby = false
                    )
                }
                showBanner("已掃描附近 ${nearbyList.size} 個地點及 ${sinopecList.size} 個中石化油站")
            } else {
                _uiState.update { it.copy(isLoadingNearby = false) }
                nearbyResult.exceptionOrNull()?.message?.let { showBanner(it) }
            }
        }
    }

    private fun loadNearbyHkCameras(anchor: LatLng, routePolyline: List<LatLng>?) {
        viewModelScope.launch {
            val cams = roadIntel.findNearestHkCameras(anchor, routePolyline)
            _uiState.update { it.copy(nearbyCctvCameras = cams) }
        }
    }

    private fun updateDistrictName(location: LatLng) {
        lastDistrictFetchLocation = location
        viewModelScope.launch {
            val district = apiClient.fetchDistrictName(location)
            _uiState.update { it.copy(currentDistrict = district) }
        }
    }

    fun onSearchQueryChanged(query: String) {
        val localSaved = SavedPlaceSearchMatcher.matchSavedPlaces(query, _uiState.value.blips)
        _uiState.update { it.copy(searchQuery = query, savedSearchMatches = localSaved) }
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _uiState.update { it.copy(searchPredictions = emptyList(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(260L)
            _uiState.update { it.copy(isSearching = true) }
            apiClient.searchAutocomplete(query, _uiState.value.userLocation)
                .onSuccess { preds ->
                    val currentBlips = _uiState.value.blips
                    val freshLocal = SavedPlaceSearchMatcher.matchSavedPlaces(query, currentBlips)
                    val (mergedSaved, dedupedPreds) = SavedPlaceSearchMatcher.mergeAndDeduplicate(
                        localSavedMatches = freshLocal,
                        predictions = preds,
                        allBlips = currentBlips
                    )
                    _uiState.update {
                        it.copy(
                            savedSearchMatches = mergedSaved,
                            searchPredictions = dedupedPreds,
                            isSearching = false
                        )
                    }
                }
                .onFailure { err ->
                    val freshLocal = SavedPlaceSearchMatcher.matchSavedPlaces(query, _uiState.value.blips)
                    _uiState.update {
                        it.copy(
                            savedSearchMatches = freshLocal,
                            isSearching = false,
                            searchPredictions = emptyList()
                        )
                    }
                    if (freshLocal.isEmpty()) {
                        showBanner(err.message ?: "Places 搜尋失敗")
                    }
                }
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                searchQuery = "",
                savedSearchMatches = emptyList(),
                searchPredictions = emptyList(),
                isSearching = false
            )
        }
    }

    fun onSelectSavedSearchResult(blip: Gta6Blip) {
        clearSearch()
        detailJob?.cancel()
        val suggested = RoadIntelligenceClient.detectSuggestedTunnels(_uiState.value.userLocation, blip.position)
        _uiState.update { state ->
            state.copy(
                selectedBlip = blip,
                selectedPlaceDetail = PlaceDetailInfo(
                    placeId = blip.placeId ?: blip.id,
                    formattedAddress = blip.subtitle.ifBlank {
                        String.format("%.5f, %.5f", blip.position.latitude, blip.position.longitude)
                    }
                ),
                suggestedTunnels = suggested,
                selectedByCorridor = emptyMap(),
                isIndexOpen = false,
                isLoadingPlaceDetail = false
            )
        }
    }

    private fun recordRecentSearch(primaryText: String, secondaryText: String, placeId: String?) {
        val updated = recentSearchRepo.addOrPromote(
            RecentSearchEntry(
                primaryText = primaryText,
                secondaryText = secondaryText,
                placeId = placeId
            )
        )
        _uiState.update { it.copy(recentSearches = updated) }
    }

    fun clearRecentSearches() {
        val cleared = recentSearchRepo.clearAll()
        _uiState.update { it.copy(recentSearches = cleared) }
    }

    fun onSubmitSearchQuery(rawQuery: String) {
        val q = rawQuery.trim()
        if (q.isEmpty()) return
        val topSaved = _uiState.value.savedSearchMatches.firstOrNull()
            ?: SavedPlaceSearchMatcher.matchSavedPlaces(q, _uiState.value.blips).firstOrNull()
        if (topSaved != null) {
            onSelectSavedSearchResult(topSaved)
            return
        }
        val existingTop = _uiState.value.searchPredictions.firstOrNull()
        if (existingTop != null) {
            onSelectPrediction(existingTop)
            return
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true) }
            apiClient.searchAutocomplete(q, _uiState.value.userLocation)
                .onSuccess { preds ->
                    _uiState.update { it.copy(isSearching = false) }
                    val first = preds.firstOrNull()
                    if (first != null) {
                        onSelectPrediction(first)
                    } else {
                        recordRecentSearch(primaryText = q, secondaryText = "", placeId = null)
                        showBanner("搵唔到「$q」相關地點")
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isSearching = false) }
                    showBanner(err.message ?: "Places 搜尋失敗")
                }
        }
    }

    fun onSelectRecentSearch(entry: RecentSearchEntry) {
        recordRecentSearch(entry.primaryText, entry.secondaryText, entry.placeId)
        val pid = entry.placeId
        if (!pid.isNullOrBlank()) {
            onSelectPrediction(
                SearchPrediction(
                    placeId = pid,
                    primaryText = entry.primaryText,
                    secondaryText = entry.secondaryText
                )
            )
        } else {
            _uiState.update { it.copy(searchQuery = entry.primaryText) }
            onSubmitSearchQuery(entry.primaryText)
        }
    }

    fun onSelectPrediction(prediction: SearchPrediction) {
        recordRecentSearch(
            primaryText = prediction.primaryText,
            secondaryText = prediction.secondaryText,
            placeId = prediction.placeId
        )
        clearSearch()
        detailJob?.cancel()
        _uiState.update { it.copy(isLoadingPlaceDetail = true, isIndexOpen = false) }
        detailJob = viewModelScope.launch {
            apiClient.fetchFullPlaceDetails(prediction.placeId)
                .onSuccess { (blip, detail) ->
                    val suggested = RoadIntelligenceClient.detectSuggestedTunnels(_uiState.value.userLocation, blip.position)
                    _uiState.update { state ->
                        val existingSaved = state.blips.firstOrNull {
                            it.id.startsWith("saved_") && matchesSameLocation(it, blip)
                        }
                        val displayBlip = existingSaved ?: blip
                        val deduped = if (existingSaved != null) {
                            state.blips
                        } else {
                            state.blips.filterNot { it.id == blip.id } + blip
                        }
                        state.copy(
                            blips = deduped,
                            selectedBlip = displayBlip,
                            selectedPlaceDetail = detail,
                            suggestedTunnels = suggested,
                            selectedByCorridor = emptyMap(),
                            isLoadingPlaceDetail = false
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoadingPlaceDetail = false) }
                    showBanner(err.message ?: "無法讀取地點詳情")
                }
        }
    }

    fun onMapPoiClick(placeId: String, name: String, latLng: LatLng) {
        val cleanName = name.replace("\n", " ").trim().ifBlank { "SELECTED PLACE" }
        val tempBlip = Gta6Blip(
            id = "place_$placeId",
            title = cleanName,
            subtitle = String.format("%.5f, %.5f", latLng.latitude, latLng.longitude),
            position = latLng,
            type = if (GoogleMapsApiClient.isSinopecName(cleanName)) Gta6BlipType.SINOPEC_STATION else Gta6BlipType.CUSTOM_WAYPOINT,
            tab = Gta6IndexTab.WAYPOINTS,
            placeId = placeId
        )
        selectBlip(tempBlip)
    }

    fun onMapLongPress(latLng: LatLng) {
        val wp = Gta6Blip(
            id = "wp_custom_active",
            title = "CUSTOM WAYPOINT",
            subtitle = String.format("%.5f, %.5f", latLng.latitude, latLng.longitude),
            position = latLng,
            type = Gta6BlipType.CUSTOM_WAYPOINT,
            tab = Gta6IndexTab.WAYPOINTS,
            isNew = false
        )
        val suggested = RoadIntelligenceClient.detectSuggestedTunnels(_uiState.value.userLocation, latLng)
        _uiState.update { state ->
            val filtered = state.blips.filterNot { it.id == "wp_custom_active" } + wp
            state.copy(
                blips = filtered,
                selectedBlip = wp,
                selectedPlaceDetail = null,
                suggestedTunnels = suggested,
                selectedByCorridor = emptyMap(),
                isLoadingPlaceDetail = true,
                isIndexOpen = false
            )
        }
        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            val (_, address) = apiClient.reverseGeocode(latLng)
            _uiState.update { state ->
                if (state.selectedBlip?.id == wp.id) {
                    val updatedWp = wp.copy(subtitle = address)
                    state.copy(
                        selectedBlip = updatedWp,
                        selectedPlaceDetail = PlaceDetailInfo(
                            placeId = wp.id,
                            primaryCategory = "自訂標記",
                            formattedAddress = address
                        ),
                        isLoadingPlaceDetail = false
                    )
                } else state.copy(isLoadingPlaceDetail = false)
            }
        }
    }

    fun selectBlip(blip: Gta6Blip?) {
        detailJob?.cancel()
        if (blip == null) {
            _uiState.update {
                it.copy(
                    selectedBlip = null,
                    selectedPlaceDetail = null,
                    isLoadingPlaceDetail = false
                )
            }
            return
        }
        val suggested = RoadIntelligenceClient.detectSuggestedTunnels(_uiState.value.userLocation, blip.position)
        _uiState.update {
            it.copy(
                selectedBlip = blip,
                selectedPlaceDetail = null,
                suggestedTunnels = suggested,
                selectedByCorridor = emptyMap(),
                isIndexOpen = false,
                isLoadingPlaceDetail = blip.placeId != null
            )
        }

        val pid = blip.placeId
        if (!pid.isNullOrBlank()) {
            detailJob = viewModelScope.launch {
                apiClient.fetchFullPlaceDetails(pid)
                    .onSuccess { (_, detail) ->
                        _uiState.update { state ->
                            if (state.selectedBlip?.id == blip.id) {
                                state.copy(selectedPlaceDetail = detail, isLoadingPlaceDetail = false)
                            } else state
                        }
                    }
                    .onFailure {
                        _uiState.update { it.copy(isLoadingPlaceDetail = false) }
                    }
            }
        } else {
            detailJob = viewModelScope.launch {
                val (_, address) = apiClient.reverseGeocode(blip.position)
                _uiState.update { state ->
                    if (state.selectedBlip?.id == blip.id) {
                        state.copy(
                            selectedPlaceDetail = PlaceDetailInfo(
                                placeId = blip.id,
                                formattedAddress = address
                            ),
                            isLoadingPlaceDetail = false
                        )
                    } else state
                }
            }
        }
    }

    suspend fun loadPlacePhoto(photoResourceName: String): Bitmap? = apiClient.fetchPlacePhotoBitmap(photoResourceName)
    suspend fun loadStreetViewThumb(position: LatLng): Bitmap? = apiClient.fetchStreetViewThumbnail(position)
    suspend fun loadCctvBitmap(camera: HkTrafficCamera): Bitmap? = roadIntel.fetchLiveCctvBitmap(camera)

    fun openStreetView(position: LatLng, title: String) {
        _uiState.update {
            it.copy(
                streetViewTarget = StreetViewTarget(position, title),
                isIndexOpen = false,
                showLayersPanel = false
            )
        }
    }

    fun closeStreetView() {
        _uiState.update { it.copy(streetViewTarget = null) }
    }

    fun navigateFromStreetView(position: LatLng, title: String) {
        closeStreetView()
        val blip = Gta6Blip(
            id = "wp_sv_${position.latitude.hashCode()}",
            title = title,
            subtitle = String.format("%.5f, %.5f", position.latitude, position.longitude),
            position = position,
            type = Gta6BlipType.CUSTOM_WAYPOINT,
            tab = Gta6IndexTab.WAYPOINTS
        )
        startGpsRoute(blip, _uiState.value.settings.travelMode)
    }

    fun isBlipSaved(blip: Gta6Blip): Boolean {
        if (blip.id.startsWith("saved_") || blip.id == "starter_safehouse") return true
        return _uiState.value.blips.any { existing ->
            existing.id.startsWith("saved_") && matchesSameLocation(existing, blip)
        }
    }

    private fun matchesSameLocation(a: Gta6Blip, b: Gta6Blip): Boolean {
        if (a.id == b.id) return true
        if (!a.placeId.isNullOrBlank() && a.placeId == b.placeId) return true
        return GoogleMapsApiClient.distanceMeters(a.position, b.position) < 25.0
    }

    fun toggleSaveSafehouse(blip: Gta6Blip) {
        if (isBlipSaved(blip)) {
            removeSavedBlip(blip)
        } else {
            openSaveNameDialog(blip)
        }
    }

    fun openSaveNameDialog(blip: Gta6Blip) {
        // If already saved, pre-fill with its existing saved custom title
        val existingSaved = _uiState.value.blips.firstOrNull {
            (it.id.startsWith("saved_") || it.id == "starter_safehouse") && matchesSameLocation(it, blip)
        }
        _uiState.update { it.copy(pendingSaveEditBlip = existingSaved ?: blip) }
    }

    fun dismissSaveNameDialog() {
        _uiState.update { it.copy(pendingSaveEditBlip = null) }
    }

    fun confirmSaveWithCustomName(
        blip: Gta6Blip,
        customName: String,
        chosenType: Gta6BlipType = Gta6BlipType.CUSTOM_WAYPOINT
    ) {
        val cleanName = customName.trim().ifBlank { blip.title }
        val existingSaved = _uiState.value.blips.firstOrNull {
            (it.id.startsWith("saved_") || it.id == "starter_safehouse") && matchesSameLocation(it, blip)
        }
        val targetId = existingSaved?.id
            ?.takeIf { it.startsWith("saved_") }
            ?: "saved_${blip.position.latitude.hashCode()}_${blip.position.longitude.hashCode()}"

        val preservedSubtitle = when {
            existingSaved != null && existingSaved.subtitle.isNotBlank() -> existingSaved.subtitle
            blip.subtitle.isNotBlank() -> blip.subtitle
            else -> blip.title
        }

        val saved = blip.copy(
            id = targetId,
            title = cleanName,
            subtitle = preservedSubtitle,
            type = chosenType,
            tab = chosenType.defaultTab,
            letterBadge = if (chosenType == Gta6BlipType.MAIN_STORY) cleanName.take(1).uppercase() else null,
            isNew = false
        )

        _uiState.update { state ->
            // Remove ANY matching blip (old saved OR nearby/search duplicate at the same spot)
            // so Left Index Menu & Map ONLY show the user's custom name & chosen icon cleanly!
            val filtered = state.blips.filterNot { existing ->
                existing.id == saved.id ||
                    (existingSaved != null && existing.id == existingSaved.id) ||
                    matchesSameLocation(existing, saved)
            }
            val updatedBlips = listOf(saved) + filtered
            savedPlacesRepo.saveAll(updatedBlips.filter { it.id.startsWith("saved_") })
            val updatedSelected = if (state.selectedBlip != null && matchesSameLocation(state.selectedBlip, saved)) {
                saved
            } else {
                state.selectedBlip
            }
            state.copy(
                blips = updatedBlips,
                selectedBlip = updatedSelected,
                pendingSaveEditBlip = null
            )
        }
        val tabLabel = saved.tab.titleZh
        showBanner(if (existingSaved != null) "已更新「$cleanName」（$tabLabel）" else "已收藏「$cleanName」至 $tabLabel")
    }

    fun removeSavedBlip(blip: Gta6Blip) {
        _uiState.update { state ->
            val updatedBlips = state.blips.filterNot { existing ->
                (existing.id.startsWith("saved_") && matchesSameLocation(existing, blip)) ||
                    (blip.id == "starter_safehouse" && existing.id == "starter_safehouse")
            }
            savedPlacesRepo.saveAll(updatedBlips.filter { it.id.startsWith("saved_") })
            val shouldCloseInspector = state.selectedBlip?.let { sel ->
                sel.id == blip.id && (sel.id.startsWith("saved_") || sel.id == "starter_safehouse")
            } ?: false
            state.copy(
                blips = updatedBlips,
                selectedBlip = if (shouldCloseInspector) null else state.selectedBlip,
                selectedPlaceDetail = if (shouldCloseInspector) null else state.selectedPlaceDetail
            )
        }
        showBanner("已取消收藏「${blip.title}」")
    }

    fun selectCorridorOption(corridor: TunnelCorridor, option: HkTunnelOption?) {
        val nextMap = _uiState.value.selectedByCorridor.toMutableMap()
        if (option == null) {
            nextMap.remove(corridor)
        } else {
            nextMap[corridor] = option
        }
        applyCorridorSelections(nextMap)
    }

    fun clearAllTunnelSelections() {
        applyCorridorSelections(emptyMap())
    }

    fun applyCorridorSelections(selections: Map<TunnelCorridor, HkTunnelOption>) {
        _uiState.update { it.copy(selectedByCorridor = selections) }
        val active = _uiState.value.activeRoute
        if (active != null) {
            val destBlip = Gta6Blip(
                id = "tunnel_reroute",
                title = active.destinationName,
                subtitle = "",
                position = active.destinationPosition,
                type = Gta6BlipType.CUSTOM_WAYPOINT
            )
            computeRouteInternal(destBlip, active.travelMode, selections, previewOnly = _uiState.value.isRoutePreviewMode)
            if (selections.isEmpty()) {
                showBanner("已切換至自動最快路線")
            } else {
                val summary = selections.values.joinToString("＋") { it.shortName }
                showBanner("已套用指定路段：$summary")
            }
        }
    }

    fun setTunnelPickerVisible(visible: Boolean) {
        _uiState.update { it.copy(showTunnelPicker = visible) }
    }

    fun toggleLayersPanel() {
        _uiState.update { it.copy(showLayersPanel = !it.showLayersPanel, isIndexOpen = false) }
    }

    fun closeLayersPanel() {
        _uiState.update { it.copy(showLayersPanel = false) }
    }

    fun openCctvCamera(camera: HkTrafficCamera? = null) {
        val target = camera ?: _uiState.value.nearbyCctvCameras.firstOrNull()
        _uiState.update {
            it.copy(
                activeCctvCamera = target,
                showCctvOverlay = true,
                showLayersPanel = false
            )
        }
        if (_uiState.value.nearbyCctvCameras.isEmpty()) {
            loadNearbyHkCameras(_uiState.value.userLocation, _uiState.value.activeRoute?.polylinePoints)
        }
    }

    fun selectCctvCamera(camera: HkTrafficCamera) {
        _uiState.update { it.copy(activeCctvCamera = camera) }
    }

    fun closeCctvOverlay() {
        _uiState.update { it.copy(showCctvOverlay = false) }
    }

    fun previewRoute(
        destinationBlip: Gta6Blip,
        travelMode: TravelMode = _uiState.value.settings.travelMode,
        corridorSelections: Map<TunnelCorridor, HkTunnelOption> = _uiState.value.selectedByCorridor
    ) {
        computeRouteInternal(destinationBlip, travelMode, corridorSelections, previewOnly = true)
    }

    fun startGpsRoute(
        destinationBlip: Gta6Blip,
        travelMode: TravelMode = _uiState.value.settings.travelMode,
        corridorSelections: Map<TunnelCorridor, HkTunnelOption> = _uiState.value.selectedByCorridor
    ) {
        computeRouteInternal(destinationBlip, travelMode, corridorSelections, previewOnly = false)
    }

    fun startNavigationFromPreview() {
        val route = _uiState.value.activeRoute ?: return
        val firstStep = route.steps.firstOrNull()
        _uiState.update { cur ->
            cur.copy(
                isRoutePreviewMode = false,
                isFullRouteOverview = false,
                hudMode = HudMode.DRIVE_HUD,
                is3dView = true,
                compassFollowMap = cur.settings.headingUpNavigation
            )
        }
        if (firstStep != null) {
            voiceEngine.reset()
            voiceEngine.speakTurn(firstStep, firstStep.distanceMeters, _uiState.value.settings)
        }
        updateProximityHazardCheck(_uiState.value.userLocation)
    }

    fun toggleFullRouteOverview() {
        val next = !_uiState.value.isFullRouteOverview
        _uiState.update { cur ->
            cur.copy(
                isFullRouteOverview = next,
                is3dView = !next && cur.hudMode == HudMode.DRIVE_HUD
            )
        }
        showBanner(if (next) "整條路線全覽模式" else "已返回 3D 實時導航")
    }

    private fun computeRouteInternal(
        destinationBlip: Gta6Blip,
        travelMode: TravelMode,
        corridorSelections: Map<TunnelCorridor, HkTunnelOption>,
        previewOnly: Boolean
    ) {
        stopSimulation()
        val state = _uiState.value
        val suggested = RoadIntelligenceClient.detectSuggestedTunnels(state.userLocation, destinationBlip.position)

        viewModelScope.launch {
            _uiState.update { it.copy(isRouting = true, suggestedTunnels = suggested) }
            val result = apiClient.fetchDirections(
                origin = state.userLocation,
                destination = destinationBlip.position,
                destinationName = destinationBlip.title,
                settings = state.settings,
                travelModeOverride = travelMode,
                viaTunnels = if (travelMode == TravelMode.WALK) emptyList() else corridorSelections.values.toList()
            )
            result.onSuccess { route ->
                val firstStep = route.steps.firstOrNull()
                val effectiveMap = route.viaTunnels.associateBy { it.corridor }
                // Auto-create real TRAFFIC_JAM proximity hazards from Google Routes API speedReadingIntervals
                val autoJamHazards = route.trafficSegments
                    .filter { it.level == TrafficSpeedLevel.TRAFFIC_JAM }
                    .mapIndexedNotNull { idx, seg ->
                        val pt = route.polylinePoints.getOrNull(seg.startIndex) ?: return@mapIndexedNotNull null
                        RoadHazard(
                            id = "auto_jam_$idx",
                            type = HazardType.TRAFFIC_JAM,
                            position = pt,
                            label = "前方嚴重塞車",
                            isAutoFromTraffic = true
                        )
                    }

                _uiState.update { cur ->
                    val userHazards = cur.roadHazards.filter { !it.isAutoFromTraffic }
                    cur.copy(
                        activeRoute = route,
                        selectedByCorridor = effectiveMap,
                        isRoutePreviewMode = previewOnly,
                        isFullRouteOverview = previewOnly,
                        roadHazards = userHazards + autoJamHazards,
                        currentStepIndex = 0,
                        distanceToNextTurnMeters = firstStep?.distanceMeters ?: route.totalDistanceMeters,
                        remainingDistanceMeters = route.totalDistanceMeters,
                        remainingDurationSeconds = route.totalDurationSeconds,
                        traversedPolylineIndex = 0,
                        routeTrafficLights = emptyList(),
                        nextTrafficLightDistanceMeters = null,
                        remainingTrafficLightsCount = 0,
                        hudMode = if (previewOnly) HudMode.PAUSE_MAP else HudMode.DRIVE_HUD,
                        is3dView = !previewOnly,
                        compassFollowMap = !previewOnly && cur.settings.headingUpNavigation,
                        selectedBlip = null,
                        selectedPlaceDetail = null,
                        isIndexOpen = false,
                        isRouting = false
                    )
                }
                route.routeWarningMessage?.let { showBanner(it) }
                if (!previewOnly && firstStep != null) {
                    voiceEngine.reset()
                    voiceEngine.speakTurn(firstStep, firstStep.distanceMeters, _uiState.value.settings)
                }
                updateProximityHazardCheck(_uiState.value.userLocation)

                intelJob?.cancel()
                intelJob = viewModelScope.launch {
                    val signals = roadIntel.fetchTrafficLightsAlongRoute(route.polylinePoints)
                    val cams = roadIntel.findNearestHkCameras(state.userLocation, route.polylinePoints)
                    _uiState.update { cur ->
                        cur.copy(
                            routeTrafficLights = signals,
                            nearbyCctvCameras = if (cams.isNotEmpty()) cams else cur.nearbyCctvCameras
                        )
                    }
                    updateTrafficLightCountdown(_uiState.value.userLocation, 0, signals)
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isRouting = false) }
                showBanner(err.message ?: "Routes API 路線規劃失敗")
            }
        }
    }

    fun setReportHazardModalVisible(visible: Boolean) {
        _uiState.update { it.copy(showReportHazardModal = visible, isIndexOpen = false, showLayersPanel = false) }
    }

    fun reportHazard(type: HazardType, placeAhead: Boolean) {
        val state = _uiState.value
        val targetPos = if (placeAhead) {
            val route = state.activeRoute
            if (route != null && route.polylinePoints.size >= 2) {
                // Find a point roughly ~220m ahead along the active route polyline
                var acc = 0.0
                var picked = route.polylinePoints.last()
                val startIdx = state.traversedPolylineIndex.coerceIn(0, route.polylinePoints.lastIndex)
                for (i in startIdx until route.polylinePoints.lastIndex) {
                    acc += GoogleMapsApiClient.distanceMeters(route.polylinePoints[i], route.polylinePoints[i + 1])
                    if (acc >= 220.0) {
                        picked = route.polylinePoints[i + 1]
                        break
                    }
                }
                picked
            } else {
                // Offset ~220m ahead along current compass bearing
                val rad = Math.toRadians(state.userBearing.toDouble())
                val dLat = (220.0 * cos(rad)) / 111320.0
                val dLng = (220.0 * sin(rad)) / (111320.0 * cos(Math.toRadians(state.userLocation.latitude)))
                LatLng(state.userLocation.latitude + dLat, state.userLocation.longitude + dLng)
            }
        } else {
            state.userLocation
        }

        val hazard = RoadHazard(
            id = "haz_${System.currentTimeMillis()}",
            type = type,
            position = targetPos,
            label = type.labelZh,
            isAutoFromTraffic = false
        )
        _uiState.update { cur ->
            val updated = cur.roadHazards + hazard
            hazardsRepo.saveUserReported(updated)
            cur.copy(roadHazards = updated)
        }
        showBanner("已標記「${type.labelZh}」路面警示")
        updateProximityHazardCheck(_uiState.value.userLocation)
    }

    fun removeHazard(hazard: RoadHazard) {
        _uiState.update { cur ->
            val updated = cur.roadHazards.filterNot { it.id == hazard.id }
            hazardsRepo.saveUserReported(updated)
            cur.copy(roadHazards = updated)
        }
        updateProximityHazardCheck(_uiState.value.userLocation)
        showBanner("已移除「${hazard.label}」警示")
    }

    fun clearUserReportedHazards() {
        _uiState.update { cur ->
            val remaining = cur.roadHazards.filter { it.isAutoFromTraffic }
            hazardsRepo.saveUserReported(emptyList())
            cur.copy(
                roadHazards = remaining,
                activeProximityHazard = null,
                proximityHazardDistanceMeters = null
            )
        }
        updateProximityHazardCheck(_uiState.value.userLocation)
        showBanner("已清除全部自訂路面警示")
    }

    private fun updateProximityHazardCheck(currentPos: LatLng) {
        val state = _uiState.value
        val hazards = state.roadHazards
        if (hazards.isEmpty()) {
            if (state.activeProximityHazard != null) {
                _uiState.update { it.copy(activeProximityHazard = null, proximityHazardDistanceMeters = null) }
            }
            return
        }

        // Find closest active hazard within 360m
        val nearest = hazards
            .map { it to GoogleMapsApiClient.distanceMeters(currentPos, it.position).toInt() }
            .filter { it.second <= 360 }
            .minByOrNull { it.second }

        if (nearest != null) {
            val (hazard, dist) = nearest
            val isNewTrigger = state.activeProximityHazard?.id != hazard.id
            _uiState.update {
                it.copy(
                    activeProximityHazard = hazard,
                    proximityHazardDistanceMeters = dist
                )
            }
            if (isNewTrigger) {
                voiceEngine.speakHazardAlert(hazard, dist, state.settings)
            }
        } else if (state.activeProximityHazard != null) {
            _uiState.update { it.copy(activeProximityHazard = null, proximityHazardDistanceMeters = null) }
        }
    }

    fun endActiveRoute() {
        stopSimulation()
        intelJob?.cancel()
        voiceEngine.reset()
        _uiState.update {
            it.copy(
                activeRoute = null,
                isRoutePreviewMode = false,
                isFullRouteOverview = false,
                selectedByCorridor = emptyMap(),
                roadHazards = it.roadHazards.filter { h -> !h.isAutoFromTraffic },
                routeTrafficLights = emptyList(),
                nextTrafficLightDistanceMeters = null,
                remainingTrafficLightsCount = 0,
                currentStepIndex = 0,
                traversedPolylineIndex = 0,
                hudMode = HudMode.PAUSE_MAP,
                is3dView = false,
                compassFollowMap = false
            )
        }
        updateProximityHazardCheck(_uiState.value.userLocation)
    }

    fun toggleDriveSimulation() {
        if (_uiState.value.isSimulatingDrive) {
            stopSimulation()
            return
        }
        val route = _uiState.value.activeRoute ?: return
        if (route.polylinePoints.size < 2) return

        _uiState.update { it.copy(isSimulatingDrive = true, hudMode = HudMode.DRIVE_HUD) }
        simJob = viewModelScope.launch {
            val pts = route.polylinePoints
            var idx = _uiState.value.traversedPolylineIndex.coerceIn(0, pts.lastIndex - 1)
            val isWalk = route.travelMode == TravelMode.WALK
            while (idx < pts.lastIndex) {
                val p1 = pts[idx]
                val p2 = pts[idx + 1]
                val segDist = GoogleMapsApiClient.distanceMeters(p1, p2)
                val bearing = GoogleMapsApiClient.bearingDegrees(p1, p2)
                val subSteps = (segDist / (if (isWalk) 2.2 else 4.5)).toInt().coerceIn(2, 24)

                for (s in 0 until subSteps) {
                    val t = s.toDouble() / subSteps.toDouble()
                    val interp = LatLng(
                        p1.latitude + (p2.latitude - p1.latitude) * t,
                        p1.longitude + (p2.longitude - p1.longitude) * t
                    )
                    _uiState.update { cur ->
                        cur.copy(
                            userLocation = interp,
                            userBearing = bearing,
                            speedKmh = if (isWalk) 5 else (54 + (idx % 19)),
                            traversedPolylineIndex = idx
                        )
                    }
                    updateNavigationProgress(interp)
                    updateProximityHazardCheck(interp)
                    delay(120L)
                }
                idx++
            }
            _uiState.update { cur ->
                cur.copy(
                    userLocation = pts.last(),
                    speedKmh = 0,
                    isSimulatingDrive = false,
                    remainingDistanceMeters = 0,
                    remainingDurationSeconds = 0,
                    distanceToNextTurnMeters = 0,
                    nextTrafficLightDistanceMeters = null,
                    remainingTrafficLightsCount = 0,
                    currentStepIndex = route.steps.lastIndex
                )
            }
            route.steps.lastOrNull()?.let { arriveStep ->
                voiceEngine.speakTurn(arriveStep, 0, _uiState.value.settings)
            }
            showBanner("已到達目的地：${route.destinationName}")
        }
    }

    private fun stopSimulation() {
        simJob?.cancel()
        simJob = null
        _uiState.update { it.copy(isSimulatingDrive = false, speedKmh = 0) }
    }

    private fun updateNavigationProgress(currentPos: LatLng) {
        val state = _uiState.value
        val route = state.activeRoute ?: return
        if (route.steps.isEmpty()) return

        var stepIdx = state.currentStepIndex.coerceIn(0, route.steps.lastIndex)
        var step = route.steps[stepIdx]
        var distToEnd = GoogleMapsApiClient.distanceMeters(currentPos, step.endLocation).toInt()

        if (distToEnd < 28 && stepIdx < route.steps.lastIndex) {
            stepIdx++
            step = route.steps[stepIdx]
            distToEnd = GoogleMapsApiClient.distanceMeters(currentPos, step.endLocation).toInt()
            voiceEngine.speakTurn(step, distToEnd, state.settings)
        } else if (distToEnd in 35..160 && stepIdx < route.steps.lastIndex) {
            voiceEngine.speakTurn(step, distToEnd, state.settings)
        }

        var remaining = distToEnd
        for (i in (stepIdx + 1) until route.steps.size) {
            remaining += route.steps[i].distanceMeters
        }
        val etaSeconds = if (route.totalDistanceMeters > 0) {
            ((remaining.toDouble() / route.totalDistanceMeters.toDouble()) * route.totalDurationSeconds).toInt()
                .coerceAtLeast(if (remaining > 30) 60 else 0)
        } else 0

        var closestPolyIdx = state.traversedPolylineIndex.coerceIn(0, (route.polylinePoints.size - 1).coerceAtLeast(0))
        var minPolyDist = Double.MAX_VALUE
        if (route.polylinePoints.size >= 2) {
            val winStart = (closestPolyIdx - 6).coerceAtLeast(0)
            val winEnd = minOf(route.polylinePoints.size - 2, closestPolyIdx + 32)
            for (i in winStart..winEnd) {
                val d = distanceToSegmentMeters(currentPos, route.polylinePoints[i], route.polylinePoints[i + 1])
                if (d < minPolyDist) {
                    minPolyDist = d
                    closestPolyIdx = i
                }
            }
            // If outside local window (> 40m), scan full route before declaring off-route
            if (minPolyDist > 40.0) {
                for (i in 0 until route.polylinePoints.size - 1) {
                    val d = distanceToSegmentMeters(currentPos, route.polylinePoints[i], route.polylinePoints[i + 1])
                    if (d < minPolyDist) {
                        minPolyDist = d
                        closestPolyIdx = i
                    }
                }
            }
        }

        // Auto Off-Route Rerouting: > 48m driving / > 35m walking for 2 consecutive GPS ticks (8s cooldown)
        val canAutoReroute = !state.isSimulatingDrive &&
            !state.isRouting &&
            !state.isRoutePreviewMode &&
            state.hudMode == HudMode.DRIVE_HUD &&
            route.polylinePoints.size >= 2
        if (canAutoReroute) {
            val offThreshold = if (route.travelMode == TravelMode.WALK) 35.0 else 48.0
            val nowMs = System.currentTimeMillis()
            if (minPolyDist > offThreshold) {
                offRouteStrikeCount++
                if (offRouteStrikeCount >= 2 && (nowMs - lastRerouteTimeMs) >= 8_000L) {
                    offRouteStrikeCount = 0
                    lastRerouteTimeMs = nowMs
                    voiceEngine.speakRerouting(state.settings)
                    showBanner("已偏離航道 · 自動重新規劃路線中...")
                    val remainingTunnels = route.viaTunnels
                        .filter { opt ->
                            val mid = opt.midPoint()
                            val nearIdx = route.polylinePoints.indices.minByOrNull { i ->
                                GoogleMapsApiClient.distanceMeters(route.polylinePoints[i], mid)
                            } ?: 0
                            nearIdx > closestPolyIdx && GoogleMapsApiClient.distanceMeters(currentPos, mid) > 420.0
                        }
                        .associateBy { it.corridor }
                    val destBlip = Gta6Blip(
                        id = "reroute_dest",
                        title = route.destinationName,
                        subtitle = route.summaryRoad,
                        position = route.destinationPosition,
                        type = Gta6BlipType.CUSTOM_WAYPOINT
                    )
                    computeRouteInternal(destBlip, route.travelMode, remainingTunnels, previewOnly = false)
                    return
                }
            } else {
                offRouteStrikeCount = 0
            }
        }

        _uiState.update { cur ->
            cur.copy(
                currentStepIndex = stepIdx,
                distanceToNextTurnMeters = distToEnd,
                remainingDistanceMeters = remaining,
                remainingDurationSeconds = etaSeconds,
                traversedPolylineIndex = closestPolyIdx
            )
        }

        updateTrafficLightCountdown(currentPos, closestPolyIdx, state.routeTrafficLights)
    }

    private fun distanceToSegmentMeters(p: LatLng, a: LatLng, b: LatLng): Double {
        val cosLat = kotlin.math.cos(Math.toRadians((a.latitude + b.latitude) * 0.5))
        val ax = a.longitude * cosLat
        val ay = a.latitude
        val bx = b.longitude * cosLat
        val by = b.latitude
        val px = p.longitude * cosLat
        val py = p.latitude
        val dx = bx - ax
        val dy = by - ay
        val lenSq = dx * dx + dy * dy
        val t = if (lenSq > 1e-14) (((px - ax) * dx + (py - ay) * dy) / lenSq).coerceIn(0.0, 1.0) else 0.0
        val proj = LatLng(a.latitude + t * (b.latitude - a.latitude), a.longitude + t * (b.longitude - a.longitude))
        return GoogleMapsApiClient.distanceMeters(p, proj)
    }

    private fun updateTrafficLightCountdown(
        currentPos: LatLng,
        traversedIdx: Int,
        signals: List<TrafficSignalPoint>
    ) {
        if (signals.isEmpty() || !_uiState.value.settings.showTrafficLights) {
            _uiState.update { it.copy(nextTrafficLightDistanceMeters = null, remainingTrafficLightsCount = 0) }
            return
        }
        val ahead = signals.filter { it.polylineIndex >= traversedIdx }
        val nextSig = ahead.firstOrNull()
        val dist = nextSig?.let { GoogleMapsApiClient.distanceMeters(currentPos, it.position).toInt() }
        _uiState.update {
            it.copy(
                nextTrafficLightDistanceMeters = if (dist != null && dist <= 550) dist else null,
                remainingTrafficLightsCount = ahead.size
            )
        }
    }

    fun updateSettings(newSettings: UserSettings) {
        val old = _uiState.value.settings
        settingsRepo.save(newSettings)
        _uiState.update { it.copy(settings = newSettings) }
        if (!newSettings.voiceEnabled) {
            voiceEngine.reset()
        }
        val active = _uiState.value.activeRoute
        val routePrefsChanged = old.travelMode != newSettings.travelMode ||
            old.avoidTolls != newSettings.avoidTolls ||
            old.avoidHighways != newSettings.avoidHighways ||
            old.avoidFerries != newSettings.avoidFerries
        if (active != null && routePrefsChanged) {
            val destBlip = Gta6Blip(
                id = "recalc_dest",
                title = active.destinationName,
                subtitle = "",
                position = active.destinationPosition,
                type = Gta6BlipType.CUSTOM_WAYPOINT
            )
            computeRouteInternal(destBlip, newSettings.travelMode, _uiState.value.selectedByCorridor, previewOnly = _uiState.value.isRoutePreviewMode)
        }
    }

    fun selectTravelMode(mode: TravelMode) {
        updateSettings(_uiState.value.settings.copy(travelMode = mode))
    }

    fun toggleVoiceEnabled() {
        val cur = _uiState.value.settings
        updateSettings(cur.copy(voiceEnabled = !cur.voiceEnabled))
        showBanner(if (!cur.voiceEnabled) "人聲語音提示：已開啟" else "人聲語音提示：已靜音")
    }

    fun toggleHeadingUpNavigation() {
        val cur = _uiState.value.settings
        updateSettings(cur.copy(headingUpNavigation = !cur.headingUpNavigation))
        showBanner(if (!cur.headingUpNavigation) "導航地圖：已切換跟隨指南針方向" else "導航地圖：已切換固定正北")
    }

    fun testVoiceGuidance() {
        voiceEngine.testSpeak(_uiState.value.settings)
    }

    fun toggleIndexRail() {
        _uiState.update { it.copy(isIndexOpen = !it.isIndexOpen, showLayersPanel = false) }
    }

    fun closeIndexRail() {
        _uiState.update { it.copy(isIndexOpen = false) }
    }

    fun selectIndexTab(tab: Gta6IndexTab?) {
        _uiState.update { it.copy(selectedTab = tab) }
        if (tab == Gta6IndexTab.SINOPEC && _uiState.value.blips.none { it.type == Gta6BlipType.SINOPEC_STATION }) {
            viewModelScope.launch {
                val res = apiClient.fetchSinopecStations(_uiState.value.userLocation, 15000.0)
                res.onSuccess { stations ->
                    if (stations.isNotEmpty()) {
                        _uiState.update { state ->
                            val existingIds = state.blips.mapNotNull { it.placeId }.toSet()
                            val newOnes = stations.filter { it.placeId == null || it.placeId !in existingIds }
                            state.copy(blips = state.blips + newOnes)
                        }
                    }
                }
            }
        }
    }

    fun toggle3dView() {
        val next3d = !_uiState.value.is3dView
        _uiState.update { it.copy(is3dView = next3d) }
        showBanner(if (next3d) "已切換至 3D 立體視角" else "已切換至 2D 平面視角")
    }

    fun toggleCompassFollowMap() {
        val next = !_uiState.value.compassFollowMap
        _uiState.update { it.copy(compassFollowMap = next) }
        showBanner(if (next) "指南針方向鎖定：地圖跟隨方向旋轉" else "已解除指南針鎖定（正北向上）")
    }

    fun setHudMode(mode: HudMode) {
        _uiState.update {
            it.copy(
                hudMode = mode,
                is3dView = mode == HudMode.DRIVE_HUD,
                compassFollowMap = mode == HudMode.DRIVE_HUD && it.settings.headingUpNavigation,
                isIndexOpen = false
            )
        }
    }

    fun setSettingsModalVisible(visible: Boolean) {
        _uiState.update { it.copy(showSettingsModal = visible, showLayersPanel = false) }
    }

    fun onCameraZoomChanged(zoom: Float) {
        if (kotlin.math.abs(zoom - _uiState.value.currentZoom) > 0.35f) {
            _uiState.update { it.copy(currentZoom = zoom) }
        }
    }

    private fun showBanner(message: String) {
        _uiState.update { it.copy(statusBannerMessage = message) }
        viewModelScope.launch {
            delay(3400L)
            if (_uiState.value.statusBannerMessage == message) {
                _uiState.update { it.copy(statusBannerMessage = null) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopSimulation()
        intelJob?.cancel()
        locationTracker.stopAll()
        voiceEngine.shutdown()
    }
}
