package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.BitmapDrawable
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.core.OsmRouteResult
import com.example.core.OsmRoutingService
import com.example.core.QuickiNotificationHelper
import com.example.ui.theme.FoodPrimary
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.LocalQuickiAccent
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.io.File
import java.util.Locale
import kotlin.math.abs

/**
 * Custom OSMDroid MapView that disallows parent Compose containers (LazyColumn / scrollables / dialogs)
 * from intercepting pan & multi-touch pinch-to-zoom gestures.
 */
internal class QuikiMapView(context: Context) : MapView(context) {
    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
        when (ev?.actionMasked) {
            MotionEvent.ACTION_DOWN,
            MotionEvent.ACTION_POINTER_DOWN,
            MotionEvent.ACTION_MOVE -> {
                parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
            }
        }
        return super.dispatchTouchEvent(ev)
    }
}

/**
 * Free, open-source, zero-API-key raster cartography powered purely by
 * OpenStreetMap community tile servers via OSMDroid.
 */
internal val OsmHotTiles = object : OnlineTileSourceBase(
    "OsmHot",
    0,
    19,
    256,
    ".png",
    arrayOf(
        "https://a.tile.openstreetmap.fr/hot/",
        "https://b.tile.openstreetmap.fr/hot/"
    ),
    "© OpenStreetMap contributors • HOT"
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val z = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        return "$baseUrl$z/$x/$y.png"
    }
}

internal val OsmGermanTiles = object : OnlineTileSourceBase(
    "OsmDe",
    0,
    19,
    256,
    ".png",
    arrayOf(
        "https://tile.openstreetmap.de/"
    ),
    "© OpenStreetMap contributors"
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val z = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        return "$baseUrl$z/$x/$y.png"
    }
}

internal enum class QuickiMapLayer(val label: String) {
    STREET("Street"),
    CLEAN("Clean"),
    DETAILED("Detail");

    fun tileSource() = when (this) {
        STREET -> TileSourceFactory.MAPNIK
        CLEAN -> OsmHotTiles
        DETAILED -> OsmGermanTiles
    }

    fun next(): QuickiMapLayer = entries[(ordinal + 1) % entries.size]
}

internal fun isValidGeoCoord(lat: Double?, lng: Double?): Boolean =
    lat != null && lng != null &&
        lat.isFinite() && lng.isFinite() &&
        lat in -85.0..85.0 && lng in -180.0..180.0 &&
        !(lat == 0.0 && lng == 0.0)

private fun safeFitRouteOnMap(
    map: MapView,
    rawPoints: List<GeoPoint>,
    animated: Boolean
) {
    if (!map.isAttachedToWindow) return
    val pts = rawPoints.filter { isValidGeoCoord(it.latitude, it.longitude) }
    if (pts.isEmpty()) return
    if (map.width <= 0 || map.height <= 0) {
        map.post {
            if (map.isAttachedToWindow) {
                safeFitRouteOnMap(map, pts, animated = false)
            }
        }
        return
    }
    val minLat = pts.minOf { it.latitude }
    val maxLat = pts.maxOf { it.latitude }
    val minLon = pts.minOf { it.longitude }
    val maxLon = pts.maxOf { it.longitude }
    if ((maxLat - minLat) < 0.0005 && (maxLon - minLon) < 0.0005) {
        runCatching {
            map.controller.setZoom(15.5)
            map.controller.setCenter(pts.first())
        }
        return
    }
    runCatching {
        val box = BoundingBox.fromGeoPoints(pts)
        map.zoomToBoundingBox(box, animated, 92)
    }.onFailure {
        runCatching {
            map.controller.setZoom(14.5)
            map.controller.setCenter(pts.first())
        }
    }
}

internal fun ensureOsmConfig(context: Context) {
    runCatching {
        Configuration.getInstance().apply {
            val baseDir = File(context.cacheDir, "osmdroid").apply { mkdirs() }
            val cacheDir = File(baseDir, "tiles").apply { mkdirs() }
            if (userAgentValue.isNullOrBlank() || userAgentValue == "osmdroid") {
                userAgentValue = "QuikiApp/1.0 (${context.packageName}; Android)"
            }
            osmdroidBasePath = baseDir
            osmdroidTileCache = cacheDir
            tileDownloadThreads = 2
            tileFileSystemThreads = 4
            isMapViewHardwareAccelerated = true
        }
    }
}

/**
 * Clean customer-facing tracking map:
 * - No turn-by-turn navigation controls.
 * - Live rider/pro location & route path automatically appear when out for delivery (`isOutForDelivery`)
 *   and remain visible until delivered (`isCompleted`) or cancelled (`isCancelled`).
 * - Full pinch-to-zoom + explicit +/- zoom controls & recenter.
 */
@Composable
fun LiveTrackingMapCard(
    seedKey: String,
    originLabel: String,
    destinationLabel: String,
    riderTitle: String,
    progress: Float,
    etaLabel: String,
    isCompleted: Boolean,
    isCancelled: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    isOutForDelivery: Boolean = false,
    originLat: Double? = null,
    originLng: Double? = null,
    destLat: Double? = null,
    destLng: Double? = null,
    liveRiderLat: Double? = null,
    liveRiderLng: Double? = null
) {
    val context = LocalContext.current
    val accent = LocalQuickiAccent.current

    val hasAssignedRiderCoords = isValidGeoCoord(liveRiderLat, liveRiderLng)
    val showLiveTracking = (isOutForDelivery || hasAssignedRiderCoords) && !isCompleted && !isCancelled

    var hasLocationPermission by remember {
        mutableStateOf(QuickiNotificationHelper.hasLocationPermission(context))
    }
    var userGpsPoint by remember { mutableStateOf<GeoPoint?>(null) }
    var mapLayer by remember { mutableStateOf(QuickiMapLayer.STREET) }
    var isFullScreen by remember { mutableStateOf(false) }

    val fallbackPoints = remember(seedKey) {
        buildDeterministicBengaluruRoute(seedKey)
    }
    val hasValidOrigin = isValidGeoCoord(originLat, originLng)
    val hasValidDest = isValidGeoCoord(destLat, destLng)
    val originPoint = remember(originLat, originLng, fallbackPoints) {
        if (originLat != null && originLng != null && isValidGeoCoord(originLat, originLng)) {
            GeoPoint(originLat, originLng)
        } else {
            fallbackPoints.first()
        }
    }
    val destinationPoint = remember(destLat, destLng, fallbackPoints) {
        if (destLat != null && destLng != null && isValidGeoCoord(destLat, destLng)) {
            GeoPoint(destLat, destLng)
        } else {
            fallbackPoints.last()
        }
    }
    val defaultPath = remember(originPoint, destinationPoint, fallbackPoints, hasValidOrigin, hasValidDest) {
        if (hasValidOrigin && hasValidDest) {
            listOf(originPoint, destinationPoint)
        } else {
            fallbackPoints
        }
    }

    var osrmRoute by remember(seedKey, originPoint, destinationPoint) { mutableStateOf<OsmRouteResult?>(null) }
    val routePoints = osrmRoute?.points?.takeIf { it.size >= 2 } ?: defaultPath

    LaunchedEffect(seedKey, showLiveTracking, originPoint, destinationPoint) {
        if (osrmRoute == null && originPoint != destinationPoint) {
            osrmRoute = runCatching {
                OsmRoutingService.fetchDrivingRoute(originPoint, destinationPoint)
            }.getOrNull()
        }
    }

    val riderPoint = remember(routePoints, progress, showLiveTracking, liveRiderLat, liveRiderLng, originPoint) {
        when {
            !showLiveTracking -> originPoint
            liveRiderLat != null && liveRiderLng != null && isValidGeoCoord(liveRiderLat, liveRiderLng) ->
                GeoPoint(liveRiderLat, liveRiderLng)
            else -> interpolateAlongRoute(routePoints, progress.coerceIn(0f, 1f))
        }
    }

    var mapViewRef by remember { mutableStateOf<QuikiMapView?>(null) }
    var didInitialFit by remember(seedKey) { mutableStateOf(false) }

    LaunchedEffect(showLiveTracking, osrmRoute, mapViewRef) {
        val map = mapViewRef ?: return@LaunchedEffect
        if (!map.isAttachedToWindow) return@LaunchedEffect
        val fitPoints = if (showLiveTracking) routePoints else listOf(originPoint, destinationPoint)
        if (!didInitialFit || showLiveTracking) {
            didInitialFit = true
            safeFitRouteOnMap(map, fitPoints, animated = true)
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) {
            requestCurrentOrLastKnownGeoPoint(context) { loc ->
                if (loc != null && isValidGeoCoord(loc.latitude, loc.longitude)) {
                    userGpsPoint = loc
                    mapViewRef?.takeIf { it.isAttachedToWindow }?.let { map ->
                        runCatching { map.controller.animateTo(loc, 15.5, 550L) }
                    }
                }
            }
        }
    }

    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission && userGpsPoint == null) {
            userGpsPoint = readLastKnownGeoPoint(context)
                ?.takeIf { isValidGeoCoord(it.latitude, it.longitude) }
        }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, accent.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_tracking_map_card")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isFullScreen) 560.dp else 260.dp)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                    .background(Color(0xFFEEF2F6))
            ) {
                val routeOverlayRef = remember { mutableStateOf<Polyline?>(null) }
                val activePathOverlayRef = remember { mutableStateOf<Polyline?>(null) }
                val originMarkerRef = remember { mutableStateOf<Marker?>(null) }
                val destMarkerRef = remember { mutableStateOf<Marker?>(null) }
                val riderMarkerRef = remember { mutableStateOf<Marker?>(null) }
                val userGpsMarkerRef = remember { mutableStateOf<Marker?>(null) }

                AndroidView(
                    factory = { ctx ->
                        ensureOsmConfig(ctx)
                        QuikiMapView(ctx).apply {
                            setTileSource(mapLayer.tileSource())
                            setUseDataConnection(true)
                            setMultiTouchControls(true)
                            isHorizontalMapRepetitionEnabled = false
                            isVerticalMapRepetitionEnabled = false
                            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                            isTilesScaledToDpi = true
                            minZoomLevel = 4.0
                            maxZoomLevel = 20.0

                            val baseRoute = Polyline(this).apply {
                                setPoints(if (showLiveTracking) routePoints else emptyList())
                                outlinePaint.color = Color(0xFFB8C2D1).toArgb()
                                outlinePaint.strokeWidth = 10f
                                outlinePaint.strokeCap = Paint.Cap.ROUND
                                outlinePaint.strokeJoin = Paint.Join.ROUND
                            }
                            val activeRoute = Polyline(this).apply {
                                setPoints(if (showLiveTracking) routeSlice(routePoints, progress) else emptyList())
                                outlinePaint.color = accentColor.toArgb()
                                outlinePaint.strokeWidth = 12f
                                outlinePaint.strokeCap = Paint.Cap.ROUND
                                outlinePaint.strokeJoin = Paint.Join.ROUND
                            }
                            overlays.add(baseRoute)
                            overlays.add(activeRoute)
                            routeOverlayRef.value = baseRoute
                            activePathOverlayRef.value = activeRoute

                            val startPin = Marker(this).apply {
                                position = originPoint
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                title = originLabel
                                icon = createCircleBadgeDrawable(ctx, accentColor.toArgb(), "S")
                            }
                            val endPin = Marker(this).apply {
                                position = destinationPoint
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                title = destinationLabel
                                icon = createCircleBadgeDrawable(ctx, Color(0xFF181A1F).toArgb(), "H")
                            }
                            val courierPin = Marker(this).apply {
                                position = riderPoint
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                title = riderTitle
                                icon = createRiderPinDrawable(ctx, GroceryPrimary.toArgb())
                                setVisible(showLiveTracking)
                            }
                            overlays.add(startPin)
                            overlays.add(endPin)
                            overlays.add(courierPin)
                            originMarkerRef.value = startPin
                            destMarkerRef.value = endPin
                            riderMarkerRef.value = courierPin

                            val center = GeoPoint(
                                (originPoint.latitude + destinationPoint.latitude) / 2.0,
                                (originPoint.longitude + destinationPoint.longitude) / 2.0
                            )
                            controller.setZoom(14.5)
                            controller.setCenter(center)

                            post {
                                if (isAttachedToWindow) {
                                    safeFitRouteOnMap(
                                        this,
                                        if (showLiveTracking) routePoints else listOf(originPoint, destinationPoint),
                                        animated = false
                                    )
                                }
                            }
                            onResume()
                            mapViewRef = this
                        }
                    },
                    update = { map ->
                        if (!map.isAttachedToWindow) return@AndroidView
                        var needsRedraw = false
                        runCatching {
                            if (map.tileProvider?.tileSource?.name() != mapLayer.tileSource().name()) {
                                map.setTileSource(mapLayer.tileSource())
                                needsRedraw = true
                            }
                        }
                        val desiredBase = if (routePoints.size >= 2) routePoints else emptyList()
                        routeOverlayRef.value?.let { base ->
                            if (base.actualPoints != desiredBase) {
                                runCatching {
                                    base.setPoints(desiredBase)
                                    needsRedraw = true
                                }
                            }
                        }
                        val desiredActive = if (showLiveTracking) routeSlice(routePoints, progress) else emptyList()
                        activePathOverlayRef.value?.let { active ->
                            active.outlinePaint.color = accentColor.toArgb()
                            if (active.actualPoints != desiredActive) {
                                runCatching {
                                    active.setPoints(desiredActive)
                                    needsRedraw = true
                                }
                            }
                        }
                        originMarkerRef.value?.let { origin ->
                            if (origin.position != originPoint || origin.title != originLabel) {
                                origin.position = originPoint
                                origin.title = originLabel
                                needsRedraw = true
                            }
                        }
                        destMarkerRef.value?.let { dest ->
                            if (dest.position != destinationPoint || dest.title != destinationLabel) {
                                dest.position = destinationPoint
                                dest.title = destinationLabel
                                needsRedraw = true
                            }
                        }
                        riderMarkerRef.value?.let { rider ->
                            val wasVisible = rider.isEnabled
                            if (rider.position != riderPoint || wasVisible != showLiveTracking) {
                                rider.position = riderPoint
                                rider.title = riderTitle
                                rider.setVisible(showLiveTracking)
                                needsRedraw = true
                            }
                        }
                        val gps = userGpsPoint
                        if (gps != null && isValidGeoCoord(gps.latitude, gps.longitude)) {
                            val existing = userGpsMarkerRef.value
                            if (existing == null) {
                                val marker = Marker(map).apply {
                                    position = gps
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                    title = "Your GPS Location"
                                    icon = createGpsDotDrawable(map.context)
                                }
                                map.overlays.add(marker)
                                userGpsMarkerRef.value = marker
                                needsRedraw = true
                            } else if (existing.position != gps) {
                                existing.position = gps
                                needsRedraw = true
                            }
                        }
                        if (needsRedraw) {
                            map.invalidate()
                        }
                    },
                    onRelease = { map ->
                        routeOverlayRef.value = null
                        activePathOverlayRef.value = null
                        originMarkerRef.value = null
                        destMarkerRef.value = null
                        riderMarkerRef.value = null
                        userGpsMarkerRef.value = null
                        if (mapViewRef === map) {
                            mapViewRef = null
                        }
                        runCatching {
                            map.onPause()
                            map.overlays.clear()
                            map.onDetach()
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner, mapViewRef) {
                    val observer = LifecycleEventObserver { _, event ->
                        val map = mapViewRef ?: return@LifecycleEventObserver
                        when (event) {
                            Lifecycle.Event.ON_RESUME -> runCatching { map.onResume() }
                            Lifecycle.Event.ON_PAUSE -> runCatching { map.onPause() }
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                // Top-start live status badge
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF181A1F).copy(alpha = 0.90f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isCancelled -> FoodPrimary
                                        showLiveTracking -> Color(0xFF22C55E)
                                        isCompleted -> GroceryPrimary
                                        else -> Color(0xFFF59E0B)
                                    }
                                )
                        )
                        val routeBadgeText = when {
                            isCompleted -> "Delivered"
                            isCancelled -> "Cancelled"
                            showLiveTracking -> osrmRoute?.let { r ->
                                "Live • $etaLabel · ${String.format(Locale.US, "%.1f km", r.distanceKm)}"
                            } ?: "Live • $etaLabel"
                            else -> etaLabel
                        }
                        Text(
                            text = routeBadgeText,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }

                // Top-end controls: free map layer switcher + full-screen toggle
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { mapLayer = mapLayer.next() },
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.96f),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("tracking_map_layer_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Layers, contentDescription = "Switch map layer", tint = accentColor, modifier = Modifier.size(15.dp))
                            Text(
                                text = mapLayer.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF181A1F)
                            )
                        }
                    }

                    Surface(
                        onClick = { isFullScreen = !isFullScreen },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.96f),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(38.dp)
                            .testTag("tracking_map_fullscreen_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isFullScreen) Icons.Filled.Close else Icons.Filled.OpenInFull,
                                contentDescription = if (isFullScreen) "Close full screen map" else "Open full screen live map",
                                tint = Color(0xFF181A1F),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Bottom-start OpenStreetMap attribution pill
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 8.dp, bottom = 8.dp)
                ) {
                    Text(
                        text = "© OpenStreetMap",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF334155),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                // Bottom-end map controls: Zoom (+ / -), Recenter, and My Location
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.96f),
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.dp, accent.divider)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(40.dp)
                                    .clickable {
                                        mapViewRef?.takeIf { it.isAttachedToWindow }?.let {
                                            runCatching { it.controller.zoomIn() }
                                        }
                                    }
                                    .testTag("tracking_map_zoom_in"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Zoom in", tint = accent.textPrimary, modifier = Modifier.size(20.dp))
                            }
                            HorizontalDivider(modifier = Modifier.width(28.dp), color = accent.divider)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(40.dp)
                                    .clickable {
                                        mapViewRef?.takeIf { it.isAttachedToWindow }?.let {
                                            runCatching { it.controller.zoomOut() }
                                        }
                                    }
                                    .testTag("tracking_map_zoom_out"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "Zoom out", tint = accent.textPrimary, modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = {
                                mapViewRef?.let { map ->
                                    val fitPts = if (showLiveTracking) routePoints else listOf(originPoint, destinationPoint)
                                    safeFitRouteOnMap(map, fitPts, animated = true)
                                }
                            },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.96f),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .testTag("map_fit_route_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.CenterFocusStrong, contentDescription = "Recenter map", tint = Color(0xFF181A1F), modifier = Modifier.size(18.dp))
                            }
                        }

                        Surface(
                            onClick = {
                                if (hasLocationPermission) {
                                    requestCurrentOrLastKnownGeoPoint(context) { loc ->
                                        val validLoc = loc?.takeIf { isValidGeoCoord(it.latitude, it.longitude) }
                                        val target = validLoc ?: if (showLiveTracking) riderPoint else destinationPoint
                                        if (validLoc != null) userGpsPoint = validLoc
                                        mapViewRef?.takeIf { it.isAttachedToWindow }?.let { map ->
                                            runCatching { map.controller.animateTo(target, 15.8, 550L) }
                                        }
                                    }
                                } else {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            },
                            shape = CircleShape,
                            color = if (hasLocationPermission) accentColor else Color.White.copy(alpha = 0.96f),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .testTag("map_my_location_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Filled.MyLocation,
                                    contentDescription = stringResource(R.string.loc_perm_my_location),
                                    tint = if (hasLocationPermission) Color.White else accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom live-location status bar (no external navigation chrome)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.12f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (showLiveTracking) Icons.Filled.DeliveryDining else Icons.Filled.Storefront,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            isCompleted -> "Delivered to $destinationLabel"
                            isCancelled -> "Order cancelled"
                            showLiveTracking -> "$riderTitle is on the way"
                            else -> "$originLabel → $destinationLabel"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = accent.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            isCompleted -> "Order complete · Thank you for ordering with Quiki"
                            isCancelled -> "Live tracking ended"
                            showLiveTracking -> "Live location active until delivered · Pinch or tap +/- to zoom"
                            else -> "Live location will appear once rider picks up your order"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = accent.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun buildDeterministicBengaluruRoute(seedKey: String): List<GeoPoint> {
    val hash = abs(seedKey.hashCode())
    val baseLat = 19.75797 + ((hash % 40) - 20) * 0.0005
    val baseLon = 84.428962 + (((hash / 40) % 40) - 20) * 0.0005
    val dLat = if (hash % 2 == 0) 0.0135 else -0.0125
    val dLon = if ((hash / 3) % 2 == 0) 0.0155 else -0.0135

    return listOf(
        GeoPoint(baseLat, baseLon),
        GeoPoint(baseLat + dLat * 0.18, baseLon + dLon * 0.05),
        GeoPoint(baseLat + dLat * 0.42, baseLon + dLon * 0.34),
        GeoPoint(baseLat + dLat * 0.65, baseLon + dLon * 0.56),
        GeoPoint(baseLat + dLat * 0.85, baseLon + dLon * 0.84),
        GeoPoint(baseLat + dLat, baseLon + dLon)
    )
}

private fun interpolateAlongRoute(points: List<GeoPoint>, progress: Float): GeoPoint {
    if (points.isEmpty()) return GeoPoint(19.75797, 84.428962)
    if (points.size == 1 || progress <= 0f) return points.first()
    if (progress >= 1f) return points.last()

    val scaled = progress * (points.size - 1)
    val idx = scaled.toInt().coerceIn(0, points.size - 2)
    val localT = (scaled - idx).toDouble()
    val a = points[idx]
    val b = points[idx + 1]
    return GeoPoint(
        a.latitude + (b.latitude - a.latitude) * localT,
        a.longitude + (b.longitude - a.longitude) * localT
    )
}

private fun routeSlice(points: List<GeoPoint>, progress: Float): List<GeoPoint> {
    if (points.isEmpty() || progress <= 0f) return emptyList()
    if (progress >= 1f) return points
    val scaled = progress * (points.size - 1)
    val idx = scaled.toInt().coerceIn(0, points.size - 2)
    val head = points.take(idx + 1).toMutableList()
    head.add(interpolateAlongRoute(points, progress))
    return head
}

@SuppressLint("MissingPermission")
internal fun readLastKnownGeoPoint(context: Context): GeoPoint? {
    if (!QuickiNotificationHelper.hasLocationPermission(context)) return null
    return runCatching {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return@runCatching null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var best: Location? = null
        for (p in providers) {
            if (lm.isProviderEnabled(p)) {
                val candidate = lm.getLastKnownLocation(p)
                if (candidate != null && (best == null || candidate.time > best.time)) {
                    best = candidate
                }
            }
        }
        best?.let { GeoPoint(it.latitude, it.longitude) }
    }.getOrNull()
}

@SuppressLint("MissingPermission")
internal fun requestCurrentOrLastKnownGeoPoint(
    context: Context,
    onResult: (GeoPoint?) -> Unit
) {
    if (!QuickiNotificationHelper.hasLocationPermission(context)) {
        onResult(null)
        return
    }
    val cached = readLastKnownGeoPoint(context)
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    if (lm == null) {
        onResult(cached)
        return
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val enabledProviders = buildList {
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) add(LocationManager.GPS_PROVIDER)
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) add(LocationManager.NETWORK_PROVIDER)
        }
        if (enabledProviders.isNotEmpty()) {
            var delivered = false
            var bestFallback: Location? = null
            var remaining = enabledProviders.size
            val handler = Handler(Looper.getMainLooper())
            val signals = enabledProviders.map { CancellationSignal() }
            val timeoutTask = Runnable {
                if (!delivered) {
                    delivered = true
                    signals.forEach { runCatching { it.cancel() } }
                    val chosen = bestFallback
                    onResult(chosen?.let { GeoPoint(it.latitude, it.longitude) } ?: cached)
                }
            }
            handler.postDelayed(timeoutTask, 8000L)
            enabledProviders.forEachIndexed { idx, provider ->
                runCatching {
                    lm.getCurrentLocation(provider, signals[idx], context.mainExecutor) { loc ->
                        if (delivered) return@getCurrentLocation
                        if (loc != null) {
                            // Prefer GPS fix immediately, or keep best network fix while waiting for GPS
                            if (provider == LocationManager.GPS_PROVIDER || loc.accuracy <= 50f) {
                                delivered = true
                                handler.removeCallbacks(timeoutTask)
                                signals.forEachIndexed { sIdx, s -> if (sIdx != idx) runCatching { s.cancel() } }
                                onResult(GeoPoint(loc.latitude, loc.longitude))
                                return@getCurrentLocation
                            }
                            if (bestFallback == null || loc.accuracy < bestFallback!!.accuracy) {
                                bestFallback = loc
                            }
                        }
                        remaining -= 1
                        if (remaining <= 0 && !delivered) {
                            delivered = true
                            handler.removeCallbacks(timeoutTask)
                            val chosen = bestFallback
                            onResult(chosen?.let { GeoPoint(it.latitude, it.longitude) } ?: cached)
                        }
                    }
                }.onFailure {
                    remaining -= 1
                    if (remaining <= 0 && !delivered) {
                        delivered = true
                        handler.removeCallbacks(timeoutTask)
                        onResult(bestFallback?.let { GeoPoint(it.latitude, it.longitude) } ?: cached)
                    }
                }
            }
            return
        }
    }
    onResult(cached)
}

private fun createCircleBadgeDrawable(context: Context, colorArgb: Int, letter: String): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val size = (34 * density).toInt().coerceAtLeast(34)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val center = size / 2f

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorArgb }
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 14f * density
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    canvas.drawCircle(center, center, center - 1f, borderPaint)
    canvas.drawCircle(center, center, center - 3.5f * density, fillPaint)
    val yOffset = center - (textPaint.descent() + textPaint.ascent()) / 2f
    canvas.drawText(letter, center, yOffset, textPaint)
    return BitmapDrawable(context.resources, bitmap)
}

private fun createRiderPinDrawable(context: Context, colorArgb: Int): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val size = (40 * density).toInt().coerceAtLeast(40)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val c = size / 2f

    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorArgb
        alpha = 65
    }
    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
    val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorArgb }
    val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }

    canvas.drawCircle(c, c, c - 1f, haloPaint)
    canvas.drawCircle(c, c, 13f * density, ringPaint)
    canvas.drawCircle(c, c, 10.5f * density, corePaint)

    val path = Path().apply {
        moveTo(c, c - 6f * density)
        lineTo(c + 4.5f * density, c + 4.5f * density)
        lineTo(c, c + 2f * density)
        lineTo(c - 4.5f * density, c + 4.5f * density)
        close()
    }
    canvas.drawPath(path, arrowPaint)
    return BitmapDrawable(context.resources, bitmap)
}

private fun createGpsDotDrawable(context: Context): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val size = (28 * density).toInt().coerceAtLeast(28)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val c = size / 2f
    val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#402962FF")
    }
    val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
    val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#2962FF") }
    canvas.drawCircle(c, c, c, halo)
    canvas.drawCircle(c, c, 8f * density, ring)
    canvas.drawCircle(c, c, 5.5f * density, dot)
    return BitmapDrawable(context.resources, bitmap)
}
