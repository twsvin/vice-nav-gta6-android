package com.vicenav.gta6.ui.screen

import android.app.Activity
import android.content.Context
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.android.gms.maps.model.RoundCap
import com.google.maps.android.compose.CameraMoveStartedReason
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.vicenav.gta6.R
import com.vicenav.gta6.data.DistanceUnit
import com.vicenav.gta6.data.GoogleMapsApiClient
import com.vicenav.gta6.data.Gta6BlipType
import com.vicenav.gta6.data.HazardType
import com.vicenav.gta6.data.HudMode
import com.vicenav.gta6.data.LaneSlot
import com.vicenav.gta6.data.ManeuverType
import com.vicenav.gta6.data.MapVisualStyle
import com.vicenav.gta6.data.NavigationRoute
import com.vicenav.gta6.data.RouteStep
import com.vicenav.gta6.data.TrafficSpeedLevel
import com.vicenav.gta6.data.TravelMode
import com.vicenav.gta6.ui.components.Gta6BottomDriveHud
import com.vicenav.gta6.ui.components.Gta6CctvOverlay
import com.vicenav.gta6.ui.components.Gta6CompassBar
import com.vicenav.gta6.ui.components.Gta6IndexRail
import com.vicenav.gta6.ui.components.Gta6LayersPanel
import com.vicenav.gta6.ui.components.Gta6LocationInspector
import com.vicenav.gta6.ui.components.Gta6ReportHazardModal
import com.vicenav.gta6.ui.components.Gta6RoutePreviewCard
import com.vicenav.gta6.ui.components.Gta6SaveNameDialog
import com.vicenav.gta6.ui.components.Gta6SearchHeader
import com.vicenav.gta6.ui.components.Gta6SettingsModal
import com.vicenav.gta6.ui.components.Gta6StreetViewOverlay
import com.vicenav.gta6.ui.components.Gta6TunnelPickerModal
import com.vicenav.gta6.ui.components.Gta6TurnBannerWithLanes
import com.vicenav.gta6.ui.components.cardinalFromBearing
import com.vicenav.gta6.ui.icons.Gta6BlipBitmapFactory
import com.vicenav.gta6.ui.icons.Gta6CompassNeedleGlyph
import com.vicenav.gta6.ui.icons.Gta6LayersGlyph
import com.vicenav.gta6.ui.icons.Gta6RecenterGlyph
import com.vicenav.gta6.ui.theme.Gta6Colors
import com.vicenav.gta6.ui.theme.Gta6Theme
import kotlinx.coroutines.launch
import kotlin.math.exp

@Composable
fun Gta6MapScreen(
    viewModel: Gta6MapViewModel
) {
    val state by viewModel.uiState.collectAsState()
    val settings = state.settings
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    // Lifecycle-aware compass sensor management: register in foreground, unregister in background (zero battery drain / leak)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onAppForeground()
                Lifecycle.Event.ON_PAUSE -> viewModel.onAppBackground()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            viewModel.onAppForeground()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onAppBackground()
        }
    }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var isSearchFocused by remember { mutableStateOf(false) }
    var searchInputBounds by remember { mutableStateOf<Rect?>(null) }
    var predictionsBounds by remember { mutableStateOf<Rect?>(null) }

    val hideSearchInput: () -> Unit = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(view.windowToken, 0)
    }

    // Back button exits search input immediately
    BackHandler(enabled = isSearchFocused) {
        hideSearchInput()
    }

    // If user closes keyboard via Android system back/chevron, clear search focus so cursor doesn't stay active
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    var wasImeVisible by remember { mutableStateOf(false) }
    LaunchedEffect(isImeVisible) {
        if (wasImeVisible && !isImeVisible && isSearchFocused) {
            focusManager.clearFocus(force = true)
        }
        wasImeVisible = isImeVisible
    }

    // Auto-clear search focus & hide keyboard whenever user opens another screen/panel or selects a place
    LaunchedEffect(
        state.selectedBlip?.id,
        state.isIndexOpen,
        state.showSettingsModal,
        state.showLayersPanel,
        state.hudMode,
        state.activeRoute?.destinationName,
        state.streetViewTarget,
        state.activeCctvCamera?.key
    ) {
        hideSearchInput()
    }

    val shouldKeepScreenOn = settings.keepScreenOn && (state.hudMode == HudMode.DRIVE_HUD || state.activeRoute != null)
    DisposableEffect(shouldKeepScreenOn) {
        val window = (context as? Activity)?.window
        if (shouldKeepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // -------------------------------------------------------------------------
    // Camera State & Gesture-Safe Zoom Preservation (NEVER snaps zoom back out!)
    // -------------------------------------------------------------------------
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.Builder()
            .target(state.userLocation)
            .zoom(15.8f)
            .tilt(0f)
            .bearing(0f)
            .build()
    }

    // Auto-follow GPS smoothly right from app launch AND in Navigation Mode
    var isCameraFollowingUser by remember { mutableStateOf(true) }
    var preservedZoom by remember { mutableFloatStateOf(15.8f) }
    var wasUserGesturing by remember { mutableStateOf(false) }
    var isFingerTouchingMap by remember { mutableStateOf(false) }
    var touchCooldownUntilMs by remember { mutableLongStateOf(0L) }

    val isUserGesturing = cameraPositionState.isMoving &&
        cameraPositionState.cameraMoveStartedReason == CameraMoveStartedReason.GESTURE

    // -------------------------------------------------------------------------
    // 60 FPS Velocity Dead-Reckoning + Route-Aligned Glide Engine (ZERO Stepping!)
    // Continuously glides at real road velocity between 1-sec GPS fixes AND
    // immediately yields 0ms on ANY finger touch so map gestures NEVER lock up!
    // -------------------------------------------------------------------------
    val latestTargetLocation by rememberUpdatedState(state.userLocation)
    val latestTargetBearing by rememberUpdatedState(state.userBearing)
    val latestSpeedKmh by rememberUpdatedState(state.speedKmh)
    val latestActiveRoute by rememberUpdatedState(state.activeRoute)
    val latestTraversedIdx by rememberUpdatedState(state.traversedPolylineIndex)
    val latestFingerTouching by rememberUpdatedState(isFingerTouchingMap)
    val latestTouchCooldownUntil by rememberUpdatedState(touchCooldownUntilMs)
    val latestCanAutoFollow by rememberUpdatedState(
        !isFingerTouchingMap && !isUserGesturing && !wasUserGesturing && isCameraFollowingUser &&
            !state.isRoutePreviewMode && !state.isFullRouteOverview && state.selectedBlip == null
    )
    val latestRotateWithCompass by rememberUpdatedState(
        (state.hudMode == HudMode.DRIVE_HUD && settings.headingUpNavigation) || state.compassFollowMap
    )
    val latestIs3dView by rememberUpdatedState(state.is3dView)
    val latestPreservedZoom by rememberUpdatedState(preservedZoom)

    var displayLocation by remember { mutableStateOf(state.userLocation) }
    var displayBearing by remember { mutableFloatStateOf(state.userBearing) }
    val playerMarkerState = remember { MarkerState(position = state.userLocation) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        var lastFixPos = latestTargetLocation
        var lastFixNanos = 0L
        var velLat = 0.0
        var velLng = 0.0
        var lastCamPos: LatLng? = null
        var lastCamBearing = -999f
        var lastCamZoom = -1f
        var lastCamTilt = -1f

        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) 0.016
                else ((frameNanos - lastNanos) / 1_000_000_000.0).coerceIn(0.001, 0.1)
                lastNanos = frameNanos

                val rawFix = latestTargetLocation
                if (rawFix != lastFixPos) {
                    val jumpDist = GoogleMapsApiClient.distanceMeters(lastFixPos, rawFix)
                    val dtFix = if (lastFixNanos == 0L) 1.0
                    else ((frameNanos - lastFixNanos) / 1_000_000_000.0).coerceIn(0.2, 3.0)
                    if (jumpDist in 0.4..250.0) {
                        val newVLat = (rawFix.latitude - lastFixPos.latitude) / dtFix
                        val newVLng = (rawFix.longitude - lastFixPos.longitude) / dtFix
                        velLat = velLat * 0.35 + newVLat * 0.65
                        velLng = velLng * 0.35 + newVLng * 0.65
                    } else if (jumpDist > 250.0) {
                        velLat = 0.0
                        velLng = 0.0
                        displayLocation = rawFix
                        playerMarkerState.position = rawFix
                    } else {
                        velLat *= 0.3
                        velLng *= 0.3
                    }
                    lastFixPos = rawFix
                    lastFixNanos = frameNanos
                }

                // Dead-reckoning prediction between GPS fixes (constant velocity glide!)
                val sinceFix = if (lastFixNanos == 0L) 0.0
                else ((frameNanos - lastFixNanos) / 1_000_000_000.0).coerceIn(0.0, 2.2)

                // If GPS reports real speed (>= 4 km/h), also keep velocity aligned with speed & bearing
                val spdMs = latestSpeedKmh / 3.6
                val predLat: Double
                val predLng: Double
                if (sinceFix <= 2.0 && (spdMs >= 1.1 || kotlin.math.hypot(velLat, velLng) > 4e-6)) {
                    val decay = if (sinceFix > 1.3) (1.0 - (sinceFix - 1.3) / 0.9).coerceIn(0.0, 1.0) else 1.0
                    predLat = lastFixPos.latitude + velLat * sinceFix * decay
                    predLng = lastFixPos.longitude + velLng * sinceFix * decay
                } else {
                    predLat = lastFixPos.latitude
                    predLng = lastFixPos.longitude
                }

                // Optional gentle route-alignment so chevron glides smoothly along the pink highway
                var desiredPos = LatLng(predLat, predLng)
                val poly = latestActiveRoute?.polylinePoints
                if (poly != null && poly.size >= 2) {
                    val idx = latestTraversedIdx.coerceIn(0, poly.size - 2)
                    val winStart = (idx - 2).coerceAtLeast(0)
                    val winEnd = minOf(poly.size - 2, idx + 8)
                    var bestProj = desiredPos
                    var bestD = Double.MAX_VALUE
                    for (i in winStart..winEnd) {
                        val a = poly[i]
                        val b = poly[i + 1]
                        val cosLat = kotlin.math.cos(Math.toRadians((a.latitude + b.latitude) * 0.5))
                        val dx = (b.longitude - a.longitude) * cosLat
                        val dy = b.latitude - a.latitude
                        val lenSq = dx * dx + dy * dy
                        val t = if (lenSq > 1e-14) {
                            (((desiredPos.longitude - a.longitude) * cosLat * dx + (desiredPos.latitude - a.latitude) * dy) / lenSq)
                                .coerceIn(0.0, 1.0)
                        } else 0.0
                        val proj = LatLng(a.latitude + t * (b.latitude - a.latitude), a.longitude + t * (b.longitude - a.longitude))
                        val d = GoogleMapsApiClient.distanceMeters(desiredPos, proj)
                        if (d < bestD) { bestD = d; bestProj = proj }
                    }
                    if (bestD <= 22.0) {
                        desiredPos = bestProj
                    }
                }

                val distErr = GoogleMapsApiClient.distanceMeters(displayLocation, desiredPos)
                val nextPos = if (distErr > 350.0) {
                    desiredPos
                } else if (distErr > 0.02) {
                    // Critically damped smooth catch-up (no lunge, no stop!)
                    val alphaPos = (1.0 - exp(-3.4 * dt)).coerceIn(0.015, 1.0)
                    LatLng(
                        displayLocation.latitude + (desiredPos.latitude - displayLocation.latitude) * alphaPos,
                        displayLocation.longitude + (desiredPos.longitude - displayLocation.longitude) * alphaPos
                    )
                } else {
                    displayLocation
                }
                if (nextPos != displayLocation) {
                    displayLocation = nextPos
                    playerMarkerState.position = nextPos
                }

                val targetBear = latestTargetBearing
                val diff = (((targetBear - displayBearing) % 360f + 540f) % 360f) - 180f
                if (kotlin.math.abs(diff) > 0.05f) {
                    val alphaBear = (1f - exp(-12.0f * dt.toFloat())).coerceIn(0.05f, 1f)
                    displayBearing = ((displayBearing + diff * alphaBear) % 360f + 360f) % 360f
                }

                // Move camera ONLY when user is NOT touching/cooling down AND camera state actually changed!
                val nowMs = System.currentTimeMillis()
                if (latestCanAutoFollow && !latestFingerTouching && nowMs >= latestTouchCooldownUntil) {
                    val targetTilt = if (latestIs3dView) 60f else 0f
                    val targetBearing = if (latestRotateWithCompass) displayBearing else 0f
                    val posMoved = lastCamPos == null || GoogleMapsApiClient.distanceMeters(lastCamPos!!, displayLocation) >= 0.08
                    var bearDelta = kotlin.math.abs(targetBearing - lastCamBearing)
                    if (bearDelta > 180f) bearDelta = 360f - bearDelta
                    val needsMove = posMoved ||
                        bearDelta >= 0.15f ||
                        kotlin.math.abs(latestPreservedZoom - lastCamZoom) >= 0.02f ||
                        kotlin.math.abs(targetTilt - lastCamTilt) >= 0.5f

                    if (needsMove) {
                        val cam = CameraPosition.Builder()
                            .target(displayLocation)
                            .zoom(latestPreservedZoom)
                            .tilt(targetTilt)
                            .bearing(targetBearing)
                            .build()
                        cameraPositionState.move(CameraUpdateFactory.newCameraPosition(cam))
                        lastCamPos = displayLocation
                        lastCamBearing = targetBearing
                        lastCamZoom = latestPreservedZoom
                        lastCamTilt = targetTilt
                    }
                } else {
                    lastCamPos = null
                }
            }
        }
    }

    // After finger lifts from map, wait for momentum fling to settle, then save exact zoom & detach if panned away
    LaunchedEffect(isFingerTouchingMap, cameraPositionState.isMoving) {
        if (!isFingerTouchingMap && !cameraPositionState.isMoving && touchCooldownUntilMs > 0L) {
            preservedZoom = cameraPositionState.position.zoom
            val distFromPlayer = GoogleMapsApiClient.distanceMeters(
                cameraPositionState.position.target,
                displayLocation
            )
            if (distFromPlayer > 65.0) {
                isCameraFollowingUser = false
            }
        }
    }

    // Detect when user pinches to zoom OR pans away manually:
    // - Pinching to zoom ALWAYS updates preservedZoom and NEVER gets overridden!
    // - Panning far away (> 110m) cleanly detaches follow until user taps Recenter!
    LaunchedEffect(cameraPositionState.isMoving, cameraPositionState.cameraMoveStartedReason) {
        if (isUserGesturing) {
            wasUserGesturing = true
        } else if (wasUserGesturing && !cameraPositionState.isMoving) {
            wasUserGesturing = false
            preservedZoom = cameraPositionState.position.zoom
            val distFromPlayer = GoogleMapsApiClient.distanceMeters(
                cameraPositionState.position.target,
                displayLocation
            )
            if (distFromPlayer > 110.0) {
                isCameraFollowingUser = false
            }
        }
    }

    LaunchedEffect(cameraPositionState.position.zoom) {
        viewModel.onCameraZoomChanged(cameraPositionState.position.zoom)
        if (isUserGesturing) {
            preservedZoom = cameraPositionState.position.zoom
        }
    }

    // When entering Dedicated Navigation Mode (DRIVE_HUD), set initial driving zoom ONCE
    // and re-enable smooth follow (afterwards, user's pinch-zoom is 100% preserved!)
    LaunchedEffect(state.hudMode) {
        if (state.hudMode == HudMode.DRIVE_HUD) {
            isCameraFollowingUser = true
            preservedZoom = if (state.activeRoute?.travelMode == TravelMode.WALK) 18.2f else 17.8f
        } else if (state.hudMode == HudMode.PAUSE_MAP && !state.isRoutePreviewMode) {
            preservedZoom = preservedZoom.coerceIn(13.5f, 16.5f)
        }
    }

    // 1) Full Route Overview / Preview Camera Framing
    LaunchedEffect(state.isRoutePreviewMode, state.isFullRouteOverview, state.activeRoute?.polylinePoints) {
        val route = state.activeRoute
        if ((state.isRoutePreviewMode || state.isFullRouteOverview) && route != null && route.polylinePoints.size >= 2) {
            val builder = LatLngBounds.Builder()
            builder.include(displayLocation)
            route.polylinePoints.forEach { builder.include(it) }
            val bounds = builder.build()
            runCatching {
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngBounds(bounds, 135),
                    durationMs = 600
                )
            }
        }
    }

    // 2) Explicit 2D <-> 3D Camera Tilt Animation
    LaunchedEffect(state.is3dView) {
        if (state.isRoutePreviewMode || state.isFullRouteOverview) return@LaunchedEffect
        val currentCam = cameraPositionState.position
        val targetCam = if (state.is3dView) {
            val z = maxOf(preservedZoom, 16.8f)
            preservedZoom = z
            CameraPosition.Builder()
                .target(if (isCameraFollowingUser) displayLocation else currentCam.target)
                .zoom(z)
                .tilt(60f)
                .bearing(if (state.compassFollowMap || (state.hudMode == HudMode.DRIVE_HUD && settings.headingUpNavigation)) displayBearing else currentCam.bearing)
                .build()
        } else {
            CameraPosition.Builder()
                .target(if (isCameraFollowingUser) displayLocation else currentCam.target)
                .zoom(preservedZoom)
                .tilt(0f)
                .bearing(if (state.compassFollowMap) displayBearing else 0f)
                .build()
        }
        cameraPositionState.animate(CameraUpdateFactory.newCameraPosition(targetCam), durationMs = 400)
    }

    // (60 FPS smooth camera follow now runs directly inside the single withFrameNanos loop above!)

    // Focus smoothly on selected place (e.g. IFC) when user taps or searches it
    LaunchedEffect(state.selectedBlip?.id) {
        val target = state.selectedBlip?.position ?: return@LaunchedEffect
        isCameraFollowingUser = false
        val z = maxOf(cameraPositionState.position.zoom, 16.2f)
        preservedZoom = z
        cameraPositionState.animate(
            CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder()
                    .target(target)
                    .zoom(z)
                    .tilt(if (state.is3dView) 55f else 18f)
                    .build()
            ),
            durationMs = 520
        )
    }

    val tacticalStyle = remember { MapStyleOptions.loadRawResourceStyle(context, R.raw.gta6_map_style_tactical) }
    val duskStyle = remember { MapStyleOptions.loadRawResourceStyle(context, R.raw.gta6_map_style_dusk) }
    val daylightStyle = remember { MapStyleOptions.loadRawResourceStyle(context, R.raw.gta6_map_style_daylight) }
    val isDayMode = Gta6Colors.isLightMode

    val mapProperties = remember(settings.mapStyle, isDayMode, settings.showTrafficLayer, settings.show3dBuildings) {
        when {
            settings.mapStyle == MapVisualStyle.SATELLITE_HYBRID -> MapProperties(
                mapType = MapType.HYBRID,
                isBuildingEnabled = settings.show3dBuildings,
                isTrafficEnabled = settings.showTrafficLayer,
                isMyLocationEnabled = false
            )
            isDayMode -> MapProperties(
                mapType = MapType.NORMAL,
                mapStyleOptions = daylightStyle,
                isBuildingEnabled = settings.show3dBuildings,
                isTrafficEnabled = settings.showTrafficLayer,
                isMyLocationEnabled = false
            )
            settings.mapStyle == MapVisualStyle.VICE_DUSK -> MapProperties(
                mapType = MapType.NORMAL,
                mapStyleOptions = duskStyle,
                isBuildingEnabled = settings.show3dBuildings,
                isTrafficEnabled = settings.showTrafficLayer,
                isMyLocationEnabled = false
            )
            else -> MapProperties(
                mapType = MapType.NORMAL,
                mapStyleOptions = tacticalStyle,
                isBuildingEnabled = settings.show3dBuildings,
                isTrafficEnabled = settings.showTrafficLayer,
                isMyLocationEnabled = false
            )
        }
    }

    val mapUiSettings = remember {
        MapUiSettings(
            compassEnabled = false,
            myLocationButtonEnabled = false,
            zoomControlsEnabled = false,
            mapToolbarEnabled = false,
            tiltGesturesEnabled = true,
            rotationGesturesEnabled = true
        )
    }

    val visibleBlips = remember(state.blips, state.selectedTab, settings.showPoiBlips, state.selectedBlip?.id) {
        if (!settings.showPoiBlips) {
            state.blips.filter { it.type == Gta6BlipType.CUSTOM_WAYPOINT || it.id == state.selectedBlip?.id }
        } else if (state.selectedTab == null) {
            state.blips
        } else {
            state.blips.filter { it.tab == state.selectedTab || it.type == Gta6BlipType.CUSTOM_WAYPOINT }
        }
    }

    val isMicroMode = settings.microBlipsEnabled && state.currentZoom < 13.8f
    val isDedicatedNavMode = state.hudMode == HudMode.DRIVE_HUD && state.activeRoute != null

    // Dynamic lower-third optical anchor in Dedicated Navigation Mode:
    // Shifts the player chevron cleanly toward the bottom (~64dp above the bottom Drive HUD),
    // giving ~60%+ forward road visibility ahead and minimizing useless behind-car space.
    var mapHeightDp by remember { mutableStateOf(820.dp) }
    var driveHudHeightDp by remember { mutableStateOf(132.dp) }
    val navBarBottomDp = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
    val mapContentPadding = remember(
        isDedicatedNavMode,
        state.isFullRouteOverview,
        state.isRoutePreviewMode,
        mapHeightDp,
        driveHudHeightDp,
        navBarBottomDp
    ) {
        when {
            isDedicatedNavMode && !state.isFullRouteOverview -> {
                val chevronFromBottom = (driveHudHeightDp + navBarBottomDp + 64.dp)
                    .coerceIn(170.dp, mapHeightDp * 0.44f)
                val maxTop = (mapHeightDp * 0.58f).coerceAtLeast(120.dp)
                val topPad = (mapHeightDp - chevronFromBottom * 2f).coerceIn(120.dp, maxTop)
                PaddingValues(top = topPad)
            }
            state.isFullRouteOverview || state.isRoutePreviewMode -> {
                PaddingValues(
                    top = 124.dp,
                    bottom = (driveHudHeightDp + navBarBottomDp + 16.dp).coerceIn(130.dp, 260.dp)
                )
            }
            else -> PaddingValues(0.dp)
        }
    }

    // Breathing "著燈" pulse for congested route segments ONLY
    val hasCongestion = state.activeRoute?.trafficSegments?.isNotEmpty() == true && settings.showCongestionGlow
    val congestionGlowAlpha = if (hasCongestion) {
        val pulse = rememberInfiniteTransition(label = "congestion_glow")
        val alpha by pulse.animateFloat(
            initialValue = 0.34f,
            targetValue = 0.92f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 820, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glow_alpha"
        )
        alpha
    } else 0f

    // Separate Edge Lighting Rules:
    // - Traffic Jam -> Steady soft blurred translucent AMBER/YELLOW glow (長著黃燈，唔閃紅藍!)
    // - Police / Roadworks / Accident OR Pursuit FX -> Soft blurred translucent alternating Red/Blue strobe!
    val isTrafficJamAlert = state.activeProximityHazard?.type == HazardType.TRAFFIC_JAM
    val isRedBlueStrobeAlert = settings.pursuitFxEnabled ||
        (state.activeProximityHazard != null && state.activeProximityHazard?.type != HazardType.TRAFFIC_JAM)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                if (coords.size.height > 0) {
                    mapHeightDp = with(density) { coords.size.height.toDp() }
                }
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (isSearchFocused) {
                            val downChange = event.changes.firstOrNull { it.changedToDownIgnoreConsumed() }
                            if (downChange != null) {
                                val pos = downChange.position
                                val inSearchBar = searchInputBounds?.contains(pos) == true
                                val inPredictions = predictionsBounds?.contains(pos) == true
                                if (!inSearchBar && !inPredictions) {
                                    hideSearchInput()
                                }
                            }
                        }
                    }
                }
            }
    ) {
        // 1. Live Google Map Base Layer (with 0ms PointerEventPass.Initial touch detector so follow NEVER steals gestures!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val anyPressed = event.changes.any { it.pressed }
                            if (anyPressed) {
                                if (!isFingerTouchingMap) {
                                    hideSearchInput()
                                }
                                isFingerTouchingMap = true
                                touchCooldownUntilMs = System.currentTimeMillis() + 700L
                            } else if (isFingerTouchingMap) {
                                isFingerTouchingMap = false
                                touchCooldownUntilMs = System.currentTimeMillis() + 700L
                            }
                        }
                    }
                }
        ) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = mapProperties,
            uiSettings = mapUiSettings,
            contentPadding = mapContentPadding,
            onPOIClick = { poi ->
                hideSearchInput()
                if (!isDedicatedNavMode) {
                    viewModel.onMapPoiClick(poi.placeId, poi.name, poi.latLng)
                }
            },
            onMapLongClick = { latLng ->
                hideSearchInput()
                if (!isDedicatedNavMode) {
                    viewModel.onMapLongPress(latLng)
                }
            },
            onMapClick = {
                hideSearchInput()
                if (state.selectedBlip != null) viewModel.selectBlip(null)
                if (state.isIndexOpen) viewModel.closeIndexRail()
                if (state.showLayersPanel) viewModel.closeLayersPanel()
            }
        ) {
            // GTA 6 Purple Side-Errand Search Zones
            if (!isDedicatedNavMode) {
                visibleBlips.forEach { blip ->
                    val radius = blip.zoneRadiusMeters
                    if (radius != null && radius > 0.0) {
                        Circle(
                            center = blip.position,
                            radius = radius,
                            fillColor = Gta6Colors.VicePurpleZone,
                            strokeColor = Gta6Colors.VicePurple.copy(alpha = 0.78f),
                            strokeWidth = 3f
                        )
                    }
                }
            }

            // GTA 6 Sleek Neon-Pink Route Polyline (clean balanced thickness!) + Pulsing "著燈" Congestion Highlights
            val mapDensity = context.resources.displayMetrics.density
            val isNavScale = state.hudMode == HudMode.DRIVE_HUD && !state.isFullRouteOverview
            val routeScale = if (isNavScale) 1.0f else 0.85f
            state.activeRoute?.let { route ->
                val pts = route.polylinePoints
                if (pts.size >= 2) {
                    val splitIdx = state.traversedPolylineIndex.coerceIn(0, pts.lastIndex - 1)
                    // Hide already-traversed route tail during active navigation so behind-car area stays clean
                    if (splitIdx > 0 && !(isDedicatedNavMode && !state.isFullRouteOverview)) {
                        Polyline(
                            points = pts.subList(0, splitIdx + 1),
                            color = Gta6Colors.VicePink.copy(alpha = 0.26f),
                            width = 4.5f * mapDensity * routeScale,
                            startCap = RoundCap(),
                            endCap = RoundCap(),
                            zIndex = 2f
                        )
                    }
                    // Snap remaining route start cleanly to current position along the active segment
                    // so the route flows strictly forward from the chevron with zero leftover tail behind it
                    val activeSegment = remember(pts, splitIdx, state.userLocation, isDedicatedNavMode, state.isFullRouteOverview) {
                        if (isDedicatedNavMode && !state.isFullRouteOverview && splitIdx < pts.lastIndex) {
                            val a = pts[splitIdx]
                            val b = pts[splitIdx + 1]
                            val cosLat = kotlin.math.cos(Math.toRadians((a.latitude + b.latitude) * 0.5))
                            val dx = (b.longitude - a.longitude) * cosLat
                            val dy = b.latitude - a.latitude
                            val lenSq = dx * dx + dy * dy
                            val t = if (lenSq > 1e-14) {
                                (((state.userLocation.longitude - a.longitude) * cosLat * dx +
                                    (state.userLocation.latitude - a.latitude) * dy) / lenSq).coerceIn(0.0, 1.0)
                            } else 0.0
                            val snappedStart = LatLng(
                                a.latitude + t * (b.latitude - a.latitude),
                                a.longitude + t * (b.longitude - a.longitude)
                            )
                            if (GoogleMapsApiClient.distanceMeters(state.userLocation, snappedStart) <= 45.0) {
                                buildList(pts.size - splitIdx) {
                                    add(snappedStart)
                                    for (i in (splitIdx + 1) until pts.size) add(pts[i])
                                }
                            } else {
                                pts.subList(splitIdx, pts.size)
                            }
                        } else {
                            pts.subList(splitIdx, pts.size)
                        }
                    }
                    // Subtle Vice Pink neon glow halo
                    Polyline(
                        points = activeSegment,
                        color = Gta6Colors.VicePinkGlow.copy(alpha = 0.34f),
                        width = 11f * mapDensity * routeScale,
                        startCap = RoundCap(),
                        endCap = RoundCap(),
                        zIndex = 3f
                    )
                    // Crisp matte-black casing border (slightly stronger in Day Mode for sharp sunlight contrast!)
                    Polyline(
                        points = activeSegment,
                        color = if (isDayMode) Color(0xF20A0C10) else Color(0xD90A0C10),
                        width = (if (isDayMode) 8.2f else 7.2f) * mapDensity * routeScale,
                        startCap = RoundCap(),
                        endCap = RoundCap(),
                        zIndex = 3.5f
                    )
                    // Clean vibrant GTA 6 Vice Pink core path
                    Polyline(
                        points = activeSegment,
                        color = Gta6Colors.VicePink,
                        width = 5.4f * mapDensity * routeScale,
                        startCap = RoundCap(),
                        endCap = RoundCap(),
                        zIndex = 4f
                    )

                    if (settings.showCongestionGlow) {
                        val snappedOrigin = activeSegment.firstOrNull()
                        route.trafficSegments.forEach { seg ->
                            val segStart = maxOf(seg.startIndex, splitIdx)
                            val segEnd = seg.endIndex.coerceAtMost(pts.lastIndex)
                            if (segEnd > segStart) {
                                val segPts = if (isDedicatedNavMode && !state.isFullRouteOverview && segStart == splitIdx && snappedOrigin != null) {
                                    buildList(segEnd - segStart + 1) {
                                        add(snappedOrigin)
                                        for (i in (segStart + 1)..segEnd) add(pts[i])
                                    }
                                } else {
                                    pts.subList(segStart, segEnd + 1)
                                }
                                val baseGlowColor = if (seg.level == TrafficSpeedLevel.TRAFFIC_JAM) {
                                    Color(0xFFFF2A42)
                                } else {
                                    Color(0xFFFFB020)
                                }
                                if (isDayMode) {
                                    // Dark outline casing underneath amber/red traffic segments on light daylight roads
                                    Polyline(
                                        points = segPts,
                                        color = Color(0xE60A0C10),
                                        width = 8.4f * mapDensity * routeScale,
                                        startCap = RoundCap(),
                                        endCap = RoundCap(),
                                        zIndex = 5.5f
                                    )
                                }
                                Polyline(
                                    points = segPts,
                                    color = baseGlowColor.copy(alpha = congestionGlowAlpha * 0.62f),
                                    width = 12.5f * mapDensity * routeScale,
                                    startCap = RoundCap(),
                                    endCap = RoundCap(),
                                    zIndex = 5f
                                )
                                Polyline(
                                    points = segPts,
                                    color = baseGlowColor.copy(alpha = (0.76f + congestionGlowAlpha * 0.24f).coerceAtMost(1f)),
                                    width = 6.0f * mapDensity * routeScale,
                                    startCap = RoundCap(),
                                    endCap = RoundCap(),
                                    zIndex = 6f
                                )
                            }
                        }
                    }
                }
            }

            // Real OSM Traffic Signal Junction Blips along Active Route
            if (settings.showTrafficLights && state.routeTrafficLights.isNotEmpty()) {
                val trafficLightIcon = Gta6BlipBitmapFactory.getTrafficLightIcon(context)
                state.routeTrafficLights
                    .filter { it.polylineIndex >= state.traversedPolylineIndex }
                    .forEach { sig ->
                        Marker(
                            state = MarkerState(position = sig.position),
                            icon = trafficLightIcon,
                            anchor = Offset(0.5f, 0.5f),
                            zIndex = 7f
                        )
                    }
            }

            // Official Hong Kong Transport Dept Live CCTV Markers
            if (settings.showCctvCameras && state.nearbyCctvCameras.isNotEmpty()) {
                val cctvIcon = Gta6BlipBitmapFactory.getCctvCameraIcon(context)
                state.nearbyCctvCameras.forEach { cam ->
                    Marker(
                        state = MarkerState(position = cam.position),
                        icon = cctvIcon,
                        anchor = Offset(0.5f, 0.5f),
                        zIndex = 8f,
                        onClick = {
                            viewModel.openCctvCamera(cam)
                            true
                        }
                    )
                }
            }

            // Road Hazards Markers (Police / Traffic Jam / Roadworks / Accident)
            state.roadHazards.forEach { hazard ->
                Marker(
                    state = MarkerState(position = hazard.position),
                    icon = Gta6BlipBitmapFactory.getHazardIcon(context, hazard.type),
                    anchor = Offset(0.5f, 0.5f),
                    title = hazard.label,
                    zIndex = 16f,
                    onClick = {
                        if (!hazard.isAutoFromTraffic) {
                            viewModel.removeHazard(hazard)
                        }
                        true
                    }
                )
            }

            // Venue Blips (hidden clutter in Dedicated Navigation Mode unless saved waypoints/Sinopec)
            visibleBlips.forEach { blip ->
                val isSelected = state.selectedBlip?.id == blip.id
                val showInNav = !isDedicatedNavMode || blip.id.startsWith("saved_") || blip.type == Gta6BlipType.SINOPEC_STATION
                if (!isSelected && showInNav) {
                    val icon = Gta6BlipBitmapFactory.getBlipIcon(
                        context = context,
                        blip = blip,
                        isSelected = false,
                        isMicro = isMicroMode
                    )
                    Marker(
                        state = MarkerState(position = blip.position),
                        icon = icon,
                        anchor = Offset(0.5f, 0.5f),
                        zIndex = if (blip.type == Gta6BlipType.CUSTOM_WAYPOINT) 10f else 5f,
                        onClick = {
                            if (!isDedicatedNavMode) viewModel.selectBlip(blip)
                            true
                        }
                    )
                }
            }

            // Prominent GTA 6 Big Neon-Pink Push-Pin (大頭針)
            val pinTarget = state.selectedBlip?.position ?: state.activeRoute?.destinationPosition
            if (pinTarget != null) {
                Marker(
                    state = MarkerState(position = pinTarget),
                    icon = Gta6BlipBitmapFactory.getSelectedPinIcon(context),
                    anchor = Offset(0.5f, 1.0f),
                    zIndex = 25f
                )
            }

            // 60 FPS Smooth GTA 6 White Player Directional Chevron Arrow (Reused MarkerState -> zero flicker!)
            Marker(
                state = playerMarkerState,
                icon = Gta6BlipBitmapFactory.getPlayerChevronIcon(context),
                anchor = Offset(0.5f, 0.5f),
                flat = true,
                rotation = displayBearing,
                zIndex = 20f
            )
        }
        }

        // Top Gradient Scrim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .align(Alignment.TopCenter)
                .background(Brush.verticalGradient(listOf(Gta6Colors.TopScrimStart, Color.Transparent)))
        )

        // Side Screen-Edge Ambient Warning Lights:
        // 1) Police / Roadworks / Accident / Pursuit -> Soft Blurred Translucent Red & Blue Strobe
        // 2) Traffic Jam -> Steady Soft Blurred Translucent Amber/Yellow Glow (長著黃燈!)
        if (isRedBlueStrobeAlert) {
            Gta6SideRedBlueStrobeOverlay()
        } else if (isTrafficJamAlert) {
            Gta6SideSteadyAmberGlowOverlay()
        }

        // 2. Top HUD Layer (Dedicated Navigation Mode vs Browse Mode vs On-Foot Mode)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .align(Alignment.TopCenter)
        ) {
            when {
                isDedicatedNavMode -> {
                    Gta6TurnBannerWithLanes(
                        route = state.activeRoute!!,
                        currentStepIndex = state.currentStepIndex,
                        distanceToNextTurnMeters = state.distanceToNextTurnMeters,
                        nextTrafficLightDistanceMeters = state.nextTrafficLightDistanceMeters,
                        remainingTrafficLightsCount = state.remainingTrafficLightsCount,
                        activeProximityHazard = state.activeProximityHazard,
                        proximityHazardDistanceMeters = state.proximityHazardDistanceMeters,
                        distanceUnit = settings.distanceUnit,
                        pursuitFxEnabled = settings.pursuitFxEnabled
                    )
                }

                state.hudMode == HudMode.ON_FOOT_MINIMAL -> {
                    val dest = state.activeRoute?.destinationPosition ?: state.selectedBlip?.position
                    val wpBearing = dest?.let { GoogleMapsApiClient.bearingDegrees(displayLocation, it) }
                    val wpDist = dest?.let { GoogleMapsApiClient.distanceMeters(displayLocation, it).toInt() }
                    Gta6CompassBar(
                        headingDegrees = displayBearing,
                        waypointBearing = wpBearing,
                        waypointDistanceMeters = wpDist,
                        districtName = state.currentDistrict,
                        onExitOnFoot = {
                            viewModel.setHudMode(if (state.activeRoute != null) HudMode.DRIVE_HUD else HudMode.PAUSE_MAP)
                        }
                    )
                }

                else -> {
                    Column {
                        Gta6SearchHeader(
                            districtName = state.currentDistrict,
                            hasGpsLock = state.hasGpsLock,
                            isIndexOpen = state.isIndexOpen,
                            searchQuery = state.searchQuery,
                            savedMatches = state.savedSearchMatches,
                            predictions = state.searchPredictions,
                            recentSearches = state.recentSearches,
                            onToggleIndex = { viewModel.toggleIndexRail() },
                            onOpenSettings = { viewModel.setSettingsModalVisible(true) },
                            onSearchQueryChange = { viewModel.onSearchQueryChanged(it) },
                            onClearSearch = { viewModel.clearSearch() },
                            onSelectSavedBlip = { viewModel.onSelectSavedSearchResult(it) },
                            onSelectPrediction = { viewModel.onSelectPrediction(it) },
                            onSelectRecentSearch = { viewModel.onSelectRecentSearch(it) },
                            onClearRecentSearches = { viewModel.clearRecentSearches() },
                            onSubmitSearch = { viewModel.onSubmitSearchQuery(it) },
                            hasUpdateAvailable = state.availableUpdate != null,
                            onSearchFocusChanged = { isSearchFocused = it },
                            onSearchInputBoundsChanged = { searchInputBounds = it },
                            onPredictionsBoundsChanged = { predictionsBounds = it }
                        )
                        val haz = state.activeProximityHazard
                        val hazDist = state.proximityHazardDistanceMeters
                        if (haz != null && hazDist != null) {
                            val isJam = haz.type == HazardType.TRAFFIC_JAM
                            val alertCol = if (isJam) Color(0xFFFFB800) else Gta6Colors.PursuitRed
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isJam) Color(0xEE1F1908) else Color(0xEE1A0B14))
                                    .border(1.4.dp, alertCol, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "⚠ 前方 ${GoogleMapsApiClient.formatDistanceGta6(hazDist, settings.distanceUnit)} · ${haz.label}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                    color = if (isJam) Color(0xFFFFD866) else Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Left Slide-Out GTA 6 10-Tab Map Index Rail (Browse Mode)
        if (!isDedicatedNavMode) {
            Gta6IndexRail(
                visible = state.isIndexOpen,
                selectedTab = state.selectedTab,
                blips = state.blips,
                userLocation = displayLocation,
                onSelectTab = { viewModel.selectIndexTab(it) },
                onSelectBlip = { viewModel.selectBlip(it) },
                onRenameSavedBlip = { viewModel.openSaveNameDialog(it) },
                onRemoveSavedBlip = { viewModel.removeSavedBlip(it) },
                onClose = { viewModel.closeIndexRail() },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            )
        }

        // 4. Right Tactical Floating Controls
        if (!state.isIndexOpen) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                horizontalAlignment = Alignment.End
            ) {
                // 1st (Top): Live Rotating Compass HUD Widget (60fps smooth!)
                val compassActive = state.compassFollowMap || (isDedicatedNavMode && settings.headingUpNavigation)
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (compassActive) Gta6Colors.VicePink.copy(alpha = 0.24f) else Gta6Colors.HudBgGlass)
                        .border(
                            1.dp,
                            if (compassActive) Gta6Colors.VicePink else Gta6Colors.HudBorder,
                            RoundedCornerShape(11.dp)
                        )
                        .clickable {
                            if (isDedicatedNavMode) {
                                viewModel.toggleHeadingUpNavigation()
                            } else {
                                isCameraFollowingUser = true
                                viewModel.toggleCompassFollowMap()
                            }
                        }
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Gta6CompassNeedleGlyph(
                        bearingDegrees = displayBearing,
                        size = 26.dp
                    )
                    Text(
                        text = cardinalFromBearing(displayBearing).substringBefore(" "),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = if (compassActive) Gta6Colors.VicePinkBright else Gta6Colors.TextPrimary
                    )
                }

                // 2nd: Quick Layers Switcher Button (Vice Pink primary icon tint!)
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (state.showLayersPanel) Gta6Colors.VicePink else Gta6Colors.HudBgGlass)
                        .border(
                            1.dp,
                            if (state.showLayersPanel) Gta6Colors.VicePinkBright else Gta6Colors.HudBorder,
                            RoundedCornerShape(11.dp)
                        )
                        .clickable { viewModel.toggleLayersPanel() },
                    contentAlignment = Alignment.Center
                ) {
                    Gta6LayersGlyph(
                        tint = if (state.showLayersPanel) Color(0xFF0A0C10) else MaterialTheme.colorScheme.primary,
                        size = 18.dp
                    )
                }

                // Recenter & Re-enable Smooth GPS Follow (preserves user's chosen zoom!)
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (isCameraFollowingUser) Gta6Colors.VicePink.copy(alpha = 0.22f) else Gta6Colors.HudBgGlass)
                        .border(
                            1.dp,
                            if (isCameraFollowingUser) Gta6Colors.VicePink else Gta6Colors.HudBorder,
                            RoundedCornerShape(11.dp)
                        )
                        .clickable {
                            isCameraFollowingUser = true
                            scope.launch {
                                val cam = CameraPosition.Builder()
                                    .target(displayLocation)
                                    .zoom(preservedZoom)
                                    .tilt(if (state.is3dView) 60f else 0f)
                                    .bearing(if (state.compassFollowMap || (isDedicatedNavMode && settings.headingUpNavigation)) displayBearing else 0f)
                                    .build()
                                cameraPositionState.animate(CameraUpdateFactory.newCameraPosition(cam), 420)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Gta6RecenterGlyph(tint = Gta6Colors.VicePinkBright, size = 19.dp)
                }

                // Dedicated 360° Street View Button (Browse Mode)
                if (!isDedicatedNavMode) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Gta6Colors.HudBgGlass)
                            .border(1.dp, Gta6Colors.VicePink.copy(alpha = 0.65f), RoundedCornerShape(11.dp))
                            .clickable {
                                val targetPos = state.selectedBlip?.position ?: cameraPositionState.position.target
                                val targetName = state.selectedBlip?.title ?: state.currentDistrict
                                viewModel.openStreetView(targetPos, targetName)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.gta6_rail_streetview_pegman),
                            contentDescription = "Street View",
                            modifier = Modifier.size(28.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }

                // Quick Report Hazard Button
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Gta6Colors.PursuitRed.copy(alpha = 0.22f))
                        .border(1.dp, Gta6Colors.PursuitRed.copy(alpha = 0.85f), RoundedCornerShape(11.dp))
                        .clickable { viewModel.setReportHazardModalVisible(true) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "!",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = Gta6Colors.PursuitRed
                    )
                }

                // True 2D <-> 3D Perspective Toggle Pill
                Box(
                    modifier = Modifier
                        .size(width = 42.dp, height = 34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (state.is3dView) Gta6Colors.VicePink else Gta6Colors.HudBgGlass)
                        .border(
                            1.dp,
                            if (state.is3dView) Gta6Colors.VicePinkBright else Gta6Colors.HudBorder,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { viewModel.toggle3dView() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (state.is3dView) "3D" else "2D",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                        color = if (state.is3dView) Color(0xFF0A0C10) else Gta6Colors.VicePinkBright
                    )
                }
            }
        }

        // 5. Status Banner
        AnimatedVisibility(
            visible = state.statusBannerMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 114.dp, start = 20.dp, end = 20.dp)
        ) {
            state.statusBannerMessage?.let { msg ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Gta6Colors.HudBgDeep)
                        .border(1.dp, Gta6Colors.VicePink, RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = Gta6Colors.TextPrimary
                    )
                }
            }
        }

        // 6. Bottom HUD Layer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .align(Alignment.BottomCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // If user panned away manually during Navigation Mode, offer a clean one-tap "返回跟隨" pill!
            if (isDedicatedNavMode && !isCameraFollowingUser && !state.isFullRouteOverview) {
                Box(
                    modifier = Modifier
                        .padding(bottom = 6.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Gta6Colors.VicePink)
                        .clickable {
                            isCameraFollowingUser = true
                            scope.launch {
                                val cam = CameraPosition.Builder()
                                    .target(displayLocation)
                                    .zoom(preservedZoom)
                                    .tilt(if (state.is3dView) 60f else 0f)
                                    .bearing(if (settings.headingUpNavigation) displayBearing else 0f)
                                    .build()
                                cameraPositionState.animate(CameraUpdateFactory.newCameraPosition(cam), 400)
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Gta6RecenterGlyph(tint = Color(0xFF0A0C10), size = 14.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "返回跟隨定位",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                            color = Color(0xFF0A0C10)
                        )
                    }
                }
            }

            when {
                state.selectedBlip != null && !isDedicatedNavMode -> {
                    val activeBlip = state.selectedBlip!!
                    Gta6LocationInspector(
                        blip = activeBlip,
                        detail = state.selectedPlaceDetail,
                        isLoadingDetail = state.isLoadingPlaceDetail,
                        isSavedSafehouse = viewModel.isBlipSaved(activeBlip),
                        userLocation = displayLocation,
                        distanceUnit = settings.distanceUnit,
                        selectedTravelMode = settings.travelMode,
                        selectedByCorridor = state.selectedByCorridor,
                        suggestedTunnels = state.suggestedTunnels,
                        isRouting = state.isRouting,
                        loadPhoto = { viewModel.loadPlacePhoto(it) },
                        loadStreetViewThumb = { viewModel.loadStreetViewThumb(it) },
                        onSelectTravelMode = { viewModel.selectTravelMode(it) },
                        onSelectCorridorOption = { corridor, opt -> viewModel.selectCorridorOption(corridor, opt) },
                        onOpenTunnelPicker = { viewModel.setTunnelPickerVisible(true) },
                        onPreviewRoute = { blip, mode -> viewModel.previewRoute(blip, mode) },
                        onStartGpsRoute = { blip, mode ->
                            isCameraFollowingUser = true
                            viewModel.startGpsRoute(blip, mode)
                        },
                        onOpenStreetView = { pos, title -> viewModel.openStreetView(pos, title) },
                        onToggleSaveSafehouse = { viewModel.toggleSaveSafehouse(it) },
                        onRenameSavedSafehouse = { viewModel.openSaveNameDialog(it) },
                        onDismiss = { viewModel.selectBlip(null) }
                    )
                }

                state.isRoutePreviewMode && state.activeRoute != null -> {
                    Gta6RoutePreviewCard(
                        route = state.activeRoute!!,
                        distanceUnit = settings.distanceUnit,
                        selectedByCorridor = state.selectedByCorridor,
                        suggestedTunnels = state.suggestedTunnels,
                        trafficLightsCount = state.routeTrafficLights.size,
                        onSelectTravelMode = { viewModel.selectTravelMode(it) },
                        onSelectCorridorOption = { corridor, opt -> viewModel.selectCorridorOption(corridor, opt) },
                        onOpenTunnelPicker = { viewModel.setTunnelPickerVisible(true) },
                        onStartNavigation = {
                            isCameraFollowingUser = true
                            viewModel.startNavigationFromPreview()
                        },
                        onClosePreview = { viewModel.endActiveRoute() }
                    )
                }

                state.activeRoute != null && state.hudMode != HudMode.ON_FOOT_MINIMAL -> {
                    Box(
                        modifier = Modifier.onGloballyPositioned { coords ->
                            if (coords.size.height > 0) {
                                driveHudHeightDp = with(density) { coords.size.height.toDp() }
                            }
                        }
                    ) {
                    Gta6BottomDriveHud(
                        route = state.activeRoute!!,
                        speedKmh = state.speedKmh,
                        distanceUnit = settings.distanceUnit,
                        remainingDistanceMeters = state.remainingDistanceMeters,
                        remainingDurationSeconds = state.remainingDurationSeconds,
                        bearingDegrees = displayBearing,
                        headingUpEnabled = settings.headingUpNavigation,
                        voiceEnabled = settings.voiceEnabled,
                        isFullRouteOverview = state.isFullRouteOverview,
                        selectedByCorridor = state.selectedByCorridor,
                        hasNearbyCctv = state.nearbyCctvCameras.isNotEmpty(),
                        isSimulating = state.isSimulatingDrive,
                        pursuitFxEnabled = isRedBlueStrobeAlert,
                        onToggleFullRouteOverview = {
                            if (state.isFullRouteOverview) isCameraFollowingUser = true
                            viewModel.toggleFullRouteOverview()
                        },
                        onOpenReportHazard = { viewModel.setReportHazardModalVisible(true) },
                        onToggleHeadingUp = { viewModel.toggleHeadingUpNavigation() },
                        onToggleVoice = { viewModel.toggleVoiceEnabled() },
                        onOpenTunnelPicker = { viewModel.setTunnelPickerVisible(true) },
                        onOpenCctv = { viewModel.openCctvCamera() },
                        onToggleSimulate = { viewModel.toggleDriveSimulation() },
                        onOpenSettings = { viewModel.setSettingsModalVisible(true) },
                        onOpenPauseMap = { viewModel.setHudMode(HudMode.PAUSE_MAP) },
                        onEndRoute = {
                            isCameraFollowingUser = true
                            viewModel.endActiveRoute()
                        }
                    )
                    }
                }
            }
        }

        // 7. Quick Floating Layers Switcher Panel
        if (state.showLayersPanel) {
            Gta6LayersPanel(
                settings = settings,
                onUpdateSettings = { viewModel.updateSettings(it) },
                onDismiss = { viewModel.closeLayersPanel() }
            )
        }

        // 8. Live HK Transport Dept CCTV Viewer Overlay
        if (state.showCctvOverlay) {
            Gta6CctvOverlay(
                cameras = state.nearbyCctvCameras,
                selectedCamera = state.activeCctvCamera,
                userLocation = displayLocation,
                distanceUnit = settings.distanceUnit,
                loadSnapshot = { viewModel.loadCctvBitmap(it) },
                onSelectCamera = { viewModel.selectCctvCamera(it) },
                onDismiss = { viewModel.closeCctvOverlay() }
            )
        }

        // 9. Interactive Multi-Corridor Hong Kong Tunnel Picker Modal
        if (state.showTunnelPicker) {
            Gta6TunnelPickerModal(
                selectedByCorridor = state.selectedByCorridor,
                suggestedTunnels = state.suggestedTunnels,
                onApplySelections = { viewModel.applyCorridorSelections(it) },
                onDismiss = { viewModel.setTunnelPickerVisible(false) }
            )
        }

        // 10. Road Hazard Reporter Modal
        if (state.showReportHazardModal) {
            Gta6ReportHazardModal(
                hasActiveRoute = state.activeRoute != null,
                onReport = { type, ahead -> viewModel.reportHazard(type, ahead) },
                onClearAllUserHazards = { viewModel.clearUserReportedHazards() },
                onDismiss = { viewModel.setReportHazardModalVisible(false) }
            )
        }

        // 11. Interactive 360° Google Street View Overlay
        state.streetViewTarget?.let { svTarget ->
            Gta6StreetViewOverlay(
                target = svTarget,
                onNavigateHere = { pos, title ->
                    isCameraFollowingUser = true
                    viewModel.navigateFromStreetView(pos, title)
                },
                onClose = { viewModel.closeStreetView() }
            )
        }

        // 12. Custom Save / Rename Favorite Location Dialog
        state.pendingSaveEditBlip?.let { editBlip ->
            Gta6SaveNameDialog(
                blip = editBlip,
                isAlreadySaved = viewModel.isBlipSaved(editBlip),
                onConfirm = { newName, chosenType -> viewModel.confirmSaveWithCustomName(editBlip, newName, chosenType) },
                onDismiss = { viewModel.dismissSaveNameDialog() }
            )
        }

        // 13. Full GTA 6 Settings Modal
        if (state.showSettingsModal) {
            Gta6SettingsModal(
                settings = settings,
                hudMode = state.hudMode,
                apiKeyConfigured = state.apiKeyConfigured,
                availableUpdate = state.availableUpdate,
                isCheckingUpdate = state.isCheckingUpdate,
                updateDownloadProgress = state.updateDownloadProgress,
                updateStatusText = state.updateStatusText,
                onCheckForUpdate = { viewModel.checkForAppUpdate(silent = false) },
                onInstallUpdate = { viewModel.downloadAndInstallUpdate() },
                onUpdateSettings = { viewModel.updateSettings(it) },
                onSelectHudMode = { viewModel.setHudMode(it) },
                onTestVoice = { viewModel.testVoiceGuidance() },
                onRefreshNearby = { viewModel.refreshNearbyPlaces() },
                onDismiss = { viewModel.setSettingsModalVisible(false) }
            )
        }
    }
}

/**
 * Soft, Blurred, Translucent GTA 6 Left & Right Screen-Edge Alternating Red & Blue Ambient Strobe!
 * Wide 78dp multi-stop feathered gradient with zero harsh solid bars — used for Police / Roadworks / Accident.
 */
@Composable
private fun Gta6SideRedBlueStrobeOverlay() {
    val transition = rememberInfiniteTransition(label = "soft_side_strobe")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "strobe_phase"
    )

    val redColor = Color(0xFFFF2448)
    val blueColor = Color(0xFF1F78FF)

    // Smooth cross-fading sine-like intensities so transitions feel blurred & dreamy, never harsh
    val redWeight = (1f - phase).coerceIn(0.12f, 1f)
    val blueWeight = phase.coerceIn(0.12f, 1f)

    Box(modifier = Modifier.fillMaxSize()) {
        // Left edge: soft blurred red wash alternating with blue wash
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(78.dp)
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to redColor.copy(alpha = 0.44f * redWeight),
                            0.25f to redColor.copy(alpha = 0.24f * redWeight),
                            0.55f to redColor.copy(alpha = 0.09f * redWeight),
                            0.82f to redColor.copy(alpha = 0.025f * redWeight),
                            1.0f to Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(78.dp)
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to blueColor.copy(alpha = 0.44f * blueWeight),
                            0.25f to blueColor.copy(alpha = 0.24f * blueWeight),
                            0.55f to blueColor.copy(alpha = 0.09f * blueWeight),
                            0.82f to blueColor.copy(alpha = 0.025f * blueWeight),
                            1.0f to Color.Transparent
                        )
                    )
                )
        )

        // Right edge: opposite phase soft blurred blue/red wash
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(78.dp)
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.18f to blueColor.copy(alpha = 0.025f * redWeight),
                            0.45f to blueColor.copy(alpha = 0.09f * redWeight),
                            0.75f to blueColor.copy(alpha = 0.24f * redWeight),
                            1.0f to blueColor.copy(alpha = 0.44f * redWeight)
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(78.dp)
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.18f to redColor.copy(alpha = 0.025f * blueWeight),
                            0.45f to redColor.copy(alpha = 0.09f * blueWeight),
                            0.75f to redColor.copy(alpha = 0.24f * blueWeight),
                            1.0f to redColor.copy(alpha = 0.44f * blueWeight)
                        )
                    )
                )
        )
    }
}

/**
 * Steady Soft Blurred Translucent Amber/Yellow Edge Glow (長著黃燈) — specifically for Traffic Jams!
 */
@Composable
private fun Gta6SideSteadyAmberGlowOverlay() {
    val amber = Color(0xFFFFC107)
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(76.dp)
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to amber.copy(alpha = 0.40f),
                            0.25f to amber.copy(alpha = 0.22f),
                            0.55f to amber.copy(alpha = 0.08f),
                            0.82f to amber.copy(alpha = 0.02f),
                            1.0f to Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(76.dp)
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.18f to amber.copy(alpha = 0.02f),
                            0.45f to amber.copy(alpha = 0.08f),
                            0.75f to amber.copy(alpha = 0.22f),
                            1.0f to amber.copy(alpha = 0.40f)
                        )
                    )
                )
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF141820, widthDp = 390, heightDp = 820)
@Composable
fun Gta6DriveHudPreview() {
    Gta6Theme {
        val sampleRoute = NavigationRoute(
            destinationName = "VICE BEACH MARINA",
            destinationPosition = LatLng(22.285, 114.162),
            travelMode = TravelMode.DRIVE,
            totalDistanceText = "4.8 KM",
            totalDistanceMeters = 4800,
            totalDurationText = "11 MIN",
            totalDurationSeconds = 660,
            summaryRoad = "OCEAN DRIVE EXPRESSWAY",
            polylinePoints = emptyList(),
            steps = listOf(
                RouteStep(
                    instructionText = "左轉入 Ocean Drive 往 Vice Beach 方向",
                    roadName = "OCEAN DRIVE",
                    distanceText = "240 M",
                    distanceMeters = 240,
                    durationText = "1 MIN",
                    maneuver = ManeuverType.LEFT,
                    startLocation = LatLng(22.28, 114.15),
                    endLocation = LatLng(22.285, 114.162),
                    lanes = listOf(
                        LaneSlot(ManeuverType.LEFT, true),
                        LaneSlot(ManeuverType.STRAIGHT, false),
                        LaneSlot(ManeuverType.STRAIGHT, false),
                        LaneSlot(ManeuverType.RIGHT, false)
                    )
                )
            )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF171B24))
        ) {
            Gta6SideRedBlueStrobeOverlay()
            Gta6TurnBannerWithLanes(
                route = sampleRoute,
                currentStepIndex = 0,
                distanceToNextTurnMeters = 240,
                nextTrafficLightDistanceMeters = 140,
                remainingTrafficLightsCount = 4,
                activeProximityHazard = null,
                proximityHazardDistanceMeters = null,
                distanceUnit = DistanceUnit.METRIC,
                pursuitFxEnabled = true,
                modifier = Modifier.align(Alignment.TopCenter)
            )
            Gta6BottomDriveHud(
                route = sampleRoute,
                speedKmh = 78,
                distanceUnit = DistanceUnit.METRIC,
                remainingDistanceMeters = 3240,
                remainingDurationSeconds = 420,
                bearingDegrees = 315f,
                headingUpEnabled = true,
                voiceEnabled = true,
                isFullRouteOverview = false,
                selectedByCorridor = emptyMap(),
                hasNearbyCctv = true,
                isSimulating = true,
                pursuitFxEnabled = true,
                onToggleFullRouteOverview = {},
                onOpenReportHazard = {},
                onToggleHeadingUp = {},
                onToggleVoice = {},
                onOpenTunnelPicker = {},
                onOpenCctv = {},
                onToggleSimulate = {},
                onOpenSettings = {},
                onOpenPauseMap = {},
                onEndRoute = {},
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
