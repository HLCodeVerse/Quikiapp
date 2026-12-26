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
import android.graphics.DashPathEffect
import android.graphics.RectF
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.ui.unit.Dp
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
    var onUserGesture: (() -> Unit)? = null
    private var downX = 0f
    private var downY = 0f

    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
        when (ev?.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
                parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                onUserGesture?.invoke()
                parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE -> {
                if (abs(ev.x - downX) > 18f || abs(ev.y - downY) > 18f) {
                    onUserGesture?.invoke()
                }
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
    animated: Boolean,
    paddingPx: Int = 115
) {
    if (!map.isAttachedToWindow) return
    val pts = rawPoints.filter { isValidGeoCoord(it.latitude, it.longitude) }
    if (pts.isEmpty()) return
    if (map.width <= 0 || map.height <= 0) {
        map.post {
            if (map.isAttachedToWindow) {
                safeFitRouteOnMap(map, pts, animated = false, paddingPx = paddingPx)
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
            map.controller.setZoom(16.0)
            if (animated) map.controller.animateTo(pts.first()) else map.controller.setCenter(pts.first())
        }
        return
    }
    runCatching {
        val box = BoundingBox.fromGeoPoints(pts)
        map.zoomToBoundingBox(box, animated, paddingPx)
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
    liveRiderLng: Double? = null,
    mapHeight: Dp = 260.dp,
    cornerRadius: Dp = 18.dp,
    showFooterBar: Boolean = true,
    originTag: String = "STORE",
    destinationTag: String = "HOME"
) {
    val context = LocalContext.current
    val accent = LocalQuickiAccent.current

    val hasAssignedRiderCoords = isValidGeoCoord(liveRiderLat, liveRiderLng)
    val hasValidOrigin = isValidGeoCoord(originLat, originLng)
    val hasValidDest = isValidGeoCoord(destLat, destLng)
    val hasAnyRealCoords = hasValidOrigin || hasValidDest || hasAssignedRiderCoords
    val showLiveTracking = hasAssignedRiderCoords && !isCompleted && !isCancelled

    if (!hasAnyRealCoords) {
        Card(
            shape = RoundedCornerShape(cornerRadius),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, accent.border),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = modifier
                .fillMaxWidth()
                .testTag("live_tracking_map_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accent.surfaceSoft)
                    .padding(horizontal = 16.dp, vertical = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.12f),
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isOutForDelivery) Icons.Filled.DeliveryDining else Icons.Filled.Storefront,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = when {
                            isCompleted -> "Delivered to $destinationLabel"
                            isCancelled -> "Live tracking ended"
                            isOutForDelivery -> "Waiting for live GPS signal"
                            else -> "Syncing route map for your order…"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            isCompleted -> "Order complete at $destinationLabel"
                            isCancelled -> "This order was cancelled"
                            else -> "$originLabel → $destinationLabel"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = accent.textMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        return
    }

    var hasLocationPermission by remember {
        mutableStateOf(QuickiNotificationHelper.hasLocationPermission(context))
    }
    var userGpsPoint by remember { mutableStateOf<GeoPoint?>(null) }
    var mapLayer by remember { mutableStateOf(QuickiMapLayer.STREET) }
    var isFullScreen by remember { mutableStateOf(false) }

    val originPoint = remember(originLat, originLng, destLat, destLng, liveRiderLat, liveRiderLng) {
        when {
            hasValidOrigin -> GeoPoint(originLat!!, originLng!!)
            hasAssignedRiderCoords -> GeoPoint(liveRiderLat!!, liveRiderLng!!)
            else -> GeoPoint(destLat!!, destLng!!)
        }
    }
    val destinationPoint = remember(destLat, destLng, originLat, originLng, liveRiderLat, liveRiderLng) {
        when {
            hasValidDest -> GeoPoint(destLat!!, destLng!!)
            hasAssignedRiderCoords -> GeoPoint(liveRiderLat!!, liveRiderLng!!)
            else -> GeoPoint(originLat!!, originLng!!)
        }
    }
    val directStoreToAddressPath = remember(originPoint, destinationPoint, hasValidOrigin, hasValidDest) {
        if (hasValidOrigin && hasValidDest && originPoint != destinationPoint) {
            listOf(originPoint, destinationPoint)
        } else {
            emptyList()
        }
    }

    var osrmRoute by remember(seedKey, originPoint, destinationPoint) { mutableStateOf<OsmRouteResult?>(null) }
    val storeToAddressRoutePoints = osrmRoute?.points?.takeIf { it.size >= 2 } ?: directStoreToAddressPath

    LaunchedEffect(seedKey, hasValidOrigin, hasValidDest, originPoint, destinationPoint) {
        if (hasValidOrigin && hasValidDest && originPoint != destinationPoint) {
            osrmRoute = runCatching {
                OsmRoutingService.fetchDrivingRoute(originPoint, destinationPoint)
            }.getOrNull()
        }
    }

    val riderPoint = remember(liveRiderLat, liveRiderLng, originPoint) {
        if (hasAssignedRiderCoords) GeoPoint(liveRiderLat!!, liveRiderLng!!) else originPoint
    }
    var osrmRiderLeg by remember(seedKey, riderPoint, destinationPoint, showLiveTracking, isOutForDelivery) {
        mutableStateOf<OsmRouteResult?>(null)
    }
    LaunchedEffect(seedKey, showLiveTracking, isOutForDelivery, hasValidDest, riderPoint, destinationPoint) {
        if (showLiveTracking && hasValidDest && riderPoint != destinationPoint) {
            val targetPoint = if (isOutForDelivery || !hasValidOrigin) destinationPoint else originPoint
            if (riderPoint.distanceToAsDouble(targetPoint) > 30.0) {
                osrmRiderLeg = runCatching {
                    OsmRoutingService.fetchDrivingRoute(riderPoint, targetPoint)
                }.getOrNull()
            }
        } else {
            osrmRiderLeg = null
        }
    }
    val riderLegPoints = remember(showLiveTracking, isOutForDelivery, hasValidDest, hasValidOrigin, riderPoint, destinationPoint, originPoint, osrmRiderLeg) {
        if (!showLiveTracking) {
            emptyList()
        } else {
            val osrmPts = osrmRiderLeg?.points?.takeIf { it.size >= 2 }
            if (osrmPts != null) {
                osrmPts
            } else {
                val target = when {
                    isOutForDelivery && hasValidDest -> destinationPoint
                    hasValidOrigin -> originPoint
                    hasValidDest -> destinationPoint
                    else -> riderPoint
                }
                if (riderPoint != target) listOf(riderPoint, target) else emptyList()
            }
        }
    }

    var mapViewRef by remember { mutableStateOf<QuikiMapView?>(null) }
    var autoFollowActive by remember(seedKey) { mutableStateOf(true) }
    var prevRiderAssigned by remember(seedKey) { mutableStateOf(false) }
    var prevOutForDelivery by remember(seedKey) { mutableStateOf(false) }
    var lastAutoFittedSignature by remember(seedKey) { mutableStateOf("") }

    val buildActiveFitPoints: () -> List<GeoPoint> = {
        when {
            // Rider is bringing order to customer -> auto-zoom tight onto Rider + Delivery Address
            showLiveTracking && isOutForDelivery && hasValidDest -> buildList {
                add(riderPoint)
                add(destinationPoint)
                if (riderLegPoints.size >= 2) addAll(riderLegPoints)
            }
            // Rider assigned pre-pickup -> frame Rider + Store + Delivery Address so nothing is hidden
            showLiveTracking -> buildList {
                add(riderPoint)
                if (hasValidOrigin) add(originPoint)
                if (hasValidDest) add(destinationPoint)
                if (riderLegPoints.size >= 2) addAll(riderLegPoints)
            }
            // Before rider assignment -> frame Store + Delivery Address + full route line
            else -> buildList {
                if (hasValidOrigin) add(originPoint)
                if (hasValidDest) add(destinationPoint)
                if (storeToAddressRoutePoints.size >= 2) addAll(storeToAddressRoutePoints)
            }
        }
    }

    // Smart Auto-Zoom:
    // 1) Fits Store + Delivery Address immediately when coordinates arrive or OSRM route resolves
    // 2) Forces re-enabled auto-zoom when a rider is assigned OR transitions to Out for Delivery ("bringing order")
    // 3) Smoothly keeps Rider + Destination framed as rider coordinates update (until user manually pans)
    LaunchedEffect(
        seedKey,
        mapViewRef,
        hasValidOrigin,
        hasValidDest,
        originPoint,
        destinationPoint,
        osrmRoute,
        showLiveTracking,
        hasAssignedRiderCoords,
        isOutForDelivery,
        liveRiderLat,
        liveRiderLng,
        osrmRiderLeg
    ) {
        val map = mapViewRef ?: return@LaunchedEffect
        if (!map.isAttachedToWindow) return@LaunchedEffect

        val riderJustAssigned = hasAssignedRiderCoords && !prevRiderAssigned
        val justPickedUp = isOutForDelivery && !prevOutForDelivery
        prevRiderAssigned = hasAssignedRiderCoords
        prevOutForDelivery = isOutForDelivery

        if (riderJustAssigned || justPickedUp) {
            autoFollowActive = true
        }

        val sig = buildString {
            append(hasValidOrigin); append('|')
            append(hasValidDest); append('|')
            append(originPoint.latitude); append(','); append(originPoint.longitude); append('|')
            append(destinationPoint.latitude); append(','); append(destinationPoint.longitude); append('|')
            append(osrmRoute?.points?.size ?: 0); append('|')
            append(showLiveTracking); append('|'); append(isOutForDelivery); append('|')
            if (hasAssignedRiderCoords) {
                append(String.format(Locale.US, "%.4f,%.4f", riderPoint.latitude, riderPoint.longitude))
            }
        }

        if (autoFollowActive && sig != lastAutoFittedSignature) {
            val fitPts = buildActiveFitPoints()
            if (fitPts.isNotEmpty()) {
                lastAutoFittedSignature = sig
                safeFitRouteOnMap(map, fitPts, animated = true, paddingPx = 115)
            }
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
                    autoFollowActive = false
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
        shape = RoundedCornerShape(cornerRadius),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, accent.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_tracking_map_card")
    ) {
        Column {
            val effectiveMapHeight = if (isFullScreen) 580.dp else mapHeight
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(effectiveMapHeight)
                    .clip(
                        if (showFooterBar) RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius)
                        else RoundedCornerShape(cornerRadius)
                    )
                    .background(Color(0xFFEEF2F6))
            ) {
                val routeCasingRef = remember { mutableStateOf<Polyline?>(null) }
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
                            onUserGesture = { autoFollowActive = false }
                            setTileSource(mapLayer.tileSource())
                            setUseDataConnection(true)
                            setMultiTouchControls(true)
                            isHorizontalMapRepetitionEnabled = false
                            isVerticalMapRepetitionEnabled = false
                            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                            isTilesScaledToDpi = true
                            minZoomLevel = 4.0
                            maxZoomLevel = 20.0

                            // White outer casing for crisp readability over any street map layer
                            val routeCasing = Polyline(this).apply {
                                setPoints(storeToAddressRoutePoints)
                                outlinePaint.color = Color.White.copy(alpha = 0.92f).toArgb()
                                outlinePaint.strokeWidth = 17f
                                outlinePaint.strokeCap = Paint.Cap.ROUND
                                outlinePaint.strokeJoin = Paint.Join.ROUND
                            }
                            // Primary drawn line between Store and Ordered Address
                            val baseRoute = Polyline(this).apply {
                                setPoints(storeToAddressRoutePoints)
                                outlinePaint.color = Color(0xFF2563EB).toArgb()
                                outlinePaint.strokeWidth = 10f
                                outlinePaint.strokeCap = Paint.Cap.ROUND
                                outlinePaint.strokeJoin = Paint.Join.ROUND
                                outlinePaint.pathEffect = if (osrmRoute == null) {
                                    DashPathEffect(floatArrayOf(24f, 16f), 0f)
                                } else {
                                    null
                                }
                            }
                            // Live rider leg overlay when rider is assigned / bringing order
                            val activeRoute = Polyline(this).apply {
                                setPoints(riderLegPoints)
                                outlinePaint.color = accentColor.toArgb()
                                outlinePaint.strokeWidth = 12f
                                outlinePaint.strokeCap = Paint.Cap.ROUND
                                outlinePaint.strokeJoin = Paint.Join.ROUND
                            }
                            overlays.add(routeCasing)
                            overlays.add(baseRoute)
                            overlays.add(activeRoute)
                            routeCasingRef.value = routeCasing
                            routeOverlayRef.value = baseRoute
                            activePathOverlayRef.value = activeRoute

                            val startPin = Marker(this).apply {
                                position = originPoint
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                title = originLabel
                                icon = createLabeledMapPinDrawable(
                                    context = ctx,
                                    colorArgb = accentColor.toArgb(),
                                    label = originTag
                                )
                                setVisible(hasValidOrigin)
                            }
                            val endPin = Marker(this).apply {
                                position = destinationPoint
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                title = destinationLabel
                                icon = createLabeledMapPinDrawable(
                                    context = ctx,
                                    colorArgb = Color(0xFF181A1F).toArgb(),
                                    label = destinationTag
                                )
                                setVisible(hasValidDest)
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
                                    val pts = buildActiveFitPoints()
                                    if (pts.isNotEmpty()) {
                                        safeFitRouteOnMap(this, pts, animated = false, paddingPx = 115)
                                    }
                                }
                            }
                            onResume()
                            mapViewRef = this
                        }
                    },
                    update = { map ->
                        if (!map.isAttachedToWindow) return@AndroidView
                        map.onUserGesture = { autoFollowActive = false }
                        var needsRedraw = false
                        runCatching {
                            if (map.tileProvider?.tileSource?.name() != mapLayer.tileSource().name()) {
                                map.setTileSource(mapLayer.tileSource())
                                needsRedraw = true
                            }
                        }
                        val desiredBase = if (storeToAddressRoutePoints.size >= 2) storeToAddressRoutePoints else emptyList()
                        routeCasingRef.value?.let { casing ->
                            if (casing.actualPoints != desiredBase) {
                                runCatching {
                                    casing.setPoints(desiredBase)
                                    needsRedraw = true
                                }
                            }
                        }
                        routeOverlayRef.value?.let { base ->
                            val wantDashed = osrmRoute == null
                            val hadEffect = base.outlinePaint.pathEffect != null
                            if (wantDashed != hadEffect) {
                                base.outlinePaint.pathEffect = if (wantDashed) DashPathEffect(floatArrayOf(24f, 16f), 0f) else null
                                needsRedraw = true
                            }
                            base.outlinePaint.color = if (showLiveTracking) Color(0xFF64748B).toArgb() else Color(0xFF2563EB).toArgb()
                            if (base.actualPoints != desiredBase) {
                                runCatching {
                                    base.setPoints(desiredBase)
                                    needsRedraw = true
                                }
                            }
                        }
                        val desiredActive = riderLegPoints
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
                            if (origin.position != originPoint || origin.title != originLabel || origin.isEnabled != hasValidOrigin) {
                                origin.position = originPoint
                                origin.title = originLabel
                                origin.setVisible(hasValidOrigin)
                                needsRedraw = true
                            }
                        }
                        destMarkerRef.value?.let { dest ->
                            if (dest.position != destinationPoint || dest.title != destinationLabel || dest.isEnabled != hasValidDest) {
                                dest.position = destinationPoint
                                dest.title = destinationLabel
                                dest.setVisible(hasValidDest)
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
                        map.onUserGesture = null
                        routeCasingRef.value = null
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
                            osrmRoute != null -> "$etaLabel · ${String.format(Locale.US, "%.1f km route", osrmRoute!!.distanceKm)}"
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

                // Bottom-end map controls: Zoom (+ / -), Recenter/Auto-Zoom, and My Location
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
                                        autoFollowActive = false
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
                                        autoFollowActive = false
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

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            onClick = {
                                autoFollowActive = true
                                mapViewRef?.let { map ->
                                    val fitPts = buildActiveFitPoints()
                                    safeFitRouteOnMap(map, fitPts, animated = true, paddingPx = 115)
                                }
                            },
                            shape = RoundedCornerShape(50),
                            color = if (autoFollowActive) Color(0xFF181A1F).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.96f),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("map_fit_route_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Filled.CenterFocusStrong,
                                    contentDescription = "Auto-fit route on map",
                                    tint = if (autoFollowActive) Color.White else accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (autoFollowActive) "Auto-Zoom" else "Recenter",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (autoFollowActive) Color.White else Color(0xFF181A1F)
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                if (hasLocationPermission) {
                                    requestCurrentOrLastKnownGeoPoint(context) { loc ->
                                        val validLoc = loc?.takeIf { isValidGeoCoord(it.latitude, it.longitude) }
                                        val target = validLoc ?: if (showLiveTracking) riderPoint else destinationPoint
                                        if (validLoc != null) userGpsPoint = validLoc
                                        autoFollowActive = false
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

            if (showFooterBar) {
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
                                showLiveTracking && isOutForDelivery -> "$riderTitle is bringing your order"
                                showLiveTracking -> "$riderTitle assigned • Heading to $originLabel"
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
                                showLiveTracking -> "Map auto-zooms to follow your rider · Pinch or tap +/- to inspect"
                                else -> "Route line shows store to your delivery pin · Auto-zooms when rider assigns"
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

private fun createLabeledMapPinDrawable(context: Context, colorArgb: Int, label: String): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 11f * density
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    val textW = textPaint.measureText(label)
    val pillW = (textW + 18f * density).coerceAtLeast(46f * density)
    val pillH = 24f * density
    val pointerH = 7f * density
    val pad = 3f * density
    val totalW = (pillW + pad * 2).toInt().coerceAtLeast(48)
    val totalH = (pillH + pointerH + pad * 2).toInt().coerceAtLeast(36)

    val bitmap = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val centerX = totalW / 2f

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        setShadowLayer(2f * density, 0f, 1f * density, android.graphics.Color.argb(60, 0, 0, 0))
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorArgb }

    val outerRect = RectF(pad, pad, totalW - pad, pad + pillH)
    canvas.drawRoundRect(outerRect, pillH / 2f, pillH / 2f, borderPaint)

    val inset = 2f * density
    val innerRect = RectF(pad + inset, pad + inset, totalW - pad - inset, pad + pillH - inset)
    canvas.drawRoundRect(innerRect, (pillH - inset * 2) / 2f, (pillH - inset * 2) / 2f, fillPaint)

    val tipY = totalH - pad
    val baseY = pad + pillH - inset
    val pointerPath = Path().apply {
        moveTo(centerX - 5f * density, baseY - 1f)
        lineTo(centerX + 5f * density, baseY - 1f)
        lineTo(centerX, tipY)
        close()
    }
    canvas.drawPath(pointerPath, borderPaint)
    canvas.drawPath(pointerPath, fillPaint)

    val textY = pad + pillH / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
    canvas.drawText(label, centerX, textY, textPaint)
    return BitmapDrawable(context.resources, bitmap)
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
