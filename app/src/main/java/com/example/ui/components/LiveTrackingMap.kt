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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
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

internal fun ensureOsmConfig(context: Context) {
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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accent = LocalQuickiAccent.current

    var hasLocationPermission by remember {
        mutableStateOf(QuickiNotificationHelper.hasLocationPermission(context))
    }
    var userGpsPoint by remember { mutableStateOf<GeoPoint?>(null) }
    var showSteps by remember { mutableStateOf(false) }
    var mapLayer by remember { mutableStateOf(QuickiMapLayer.STREET) }

    val fallbackPoints = remember(seedKey) {
        buildDeterministicBengaluruRoute(seedKey)
    }
    val originPoint = fallbackPoints.first()
    val destinationPoint = fallbackPoints.last()

    var osrmRoute by remember(seedKey) { mutableStateOf<OsmRouteResult?>(null) }
    val routePoints = osrmRoute?.points?.takeIf { it.size >= 2 } ?: fallbackPoints

    LaunchedEffect(seedKey, originPoint, destinationPoint) {
        val fetched = OsmRoutingService.fetchDrivingRoute(originPoint, destinationPoint)
        osrmRoute = fetched
    }

    val riderPoint = remember(routePoints, progress, isCancelled) {
        if (isCancelled) originPoint else interpolateAlongRoute(routePoints, progress.coerceIn(0f, 1f))
    }

    var mapViewRef by remember { mutableStateOf<MapView?>(null) }

    LaunchedEffect(osrmRoute) {
        val pts = osrmRoute?.points ?: return@LaunchedEffect
        val map = mapViewRef ?: return@LaunchedEffect
        if (pts.size >= 2) {
            runCatching {
                val box = BoundingBox.fromGeoPoints(pts)
                map.zoomToBoundingBox(box, true, 84)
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
            val loc = readLastKnownGeoPoint(context)
            userGpsPoint = loc
            if (loc != null) {
                mapViewRef?.controller?.animateTo(loc, 15.2, 650L)
            }
        }
    }

    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission && userGpsPoint == null) {
            userGpsPoint = readLastKnownGeoPoint(context)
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
                    .height(242.dp)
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
                        MapView(ctx).apply {
                            setTileSource(mapLayer.tileSource())
                            setUseDataConnection(true)
                            setMultiTouchControls(true)
                            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                            isTilesScaledToDpi = true
                            minZoomLevel = 11.0
                            maxZoomLevel = 19.0

                            val baseRoute = Polyline(this).apply {
                                setPoints(routePoints)
                                outlinePaint.color = Color(0xFFB8C2D1).toArgb()
                                outlinePaint.strokeWidth = 11f
                                outlinePaint.strokeCap = Paint.Cap.ROUND
                                outlinePaint.strokeJoin = Paint.Join.ROUND
                            }
                            val activeRoute = Polyline(this).apply {
                                setPoints(routeSlice(routePoints, progress))
                                outlinePaint.color = accentColor.toArgb()
                                outlinePaint.strokeWidth = 13f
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
                                runCatching {
                                    val box = BoundingBox.fromGeoPoints(routePoints)
                                    zoomToBoundingBox(box, false, 84)
                                }
                            }
                            onResume()
                            mapViewRef = this
                        }
                    },
                    update = { map ->
                        if (map.tileProvider.tileSource.name() != mapLayer.tileSource().name()) {
                            map.setTileSource(mapLayer.tileSource())
                        }
                        routeOverlayRef.value?.setPoints(routePoints)
                        activePathOverlayRef.value?.apply {
                            setPoints(if (isCancelled) emptyList() else routeSlice(routePoints, progress))
                            outlinePaint.color = accentColor.toArgb()
                        }
                        riderMarkerRef.value?.apply {
                            position = riderPoint
                            title = riderTitle
                            setVisible(!isCancelled)
                        }
                        val gps = userGpsPoint
                        if (gps != null) {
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
                            } else {
                                existing.position = gps
                            }
                        }
                        map.invalidate()
                    },
                    modifier = Modifier.fillMaxSize()
                )

                DisposableEffect(Unit) {
                    mapViewRef?.onResume()
                    onDispose {
                        mapViewRef?.onPause()
                        mapViewRef?.onDetach()
                    }
                }

                // Top floating ETA & distance badge
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF181A1F).copy(alpha = 0.92f),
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
                                .background(if (isCancelled) FoodPrimary else GroceryPrimary)
                        )
                        val routeBadgeText = osrmRoute?.let { r ->
                            val km = String.format(Locale.US, "%.1f km", r.distanceKm)
                            if (isCompleted || isCancelled) etaLabel else "$etaLabel • $km"
                        } ?: etaLabel
                        Text(
                            text = routeBadgeText,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }

                // Top-end free map layer switcher (Voyager / OSM / Light)
                Surface(
                    onClick = { mapLayer = mapLayer.next() },
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.95f),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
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

                // Bottom-start OpenStreetMap attribution pill
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color.White.copy(alpha = 0.84f),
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

                // Bottom-end map controls: Navigate, Fit Route & My Location
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            OsmRoutingService.openExternalNavigation(
                                context = context,
                                destLat = destinationPoint.latitude,
                                destLon = destinationPoint.longitude,
                                label = destinationLabel
                            )
                        },
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = accentColor,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(38.dp)
                            .testTag("map_navigate_external_button")
                    ) {
                        Icon(Icons.Filled.Navigation, contentDescription = "Open external navigation", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Navigate", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }

                    FilledTonalButton(
                        onClick = {
                            mapViewRef?.let { map ->
                                runCatching {
                                    val box = BoundingBox.fromGeoPoints(routePoints)
                                    map.zoomToBoundingBox(box, true, 84)
                                }
                            }
                        },
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color.White.copy(alpha = 0.95f),
                            contentColor = Color(0xFF181A1F)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(38.dp)
                            .testTag("map_fit_route_button")
                    ) {
                        Icon(Icons.Filled.CenterFocusStrong, contentDescription = "Fit delivery route", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Route", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }

                    FilledTonalButton(
                        onClick = {
                            if (hasLocationPermission) {
                                val loc = readLastKnownGeoPoint(context) ?: riderPoint
                                userGpsPoint = readLastKnownGeoPoint(context)
                                mapViewRef?.controller?.animateTo(loc, 15.5, 650L)
                            } else {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (hasLocationPermission) GroceryPrimary else Color.White.copy(alpha = 0.95f),
                            contentColor = if (hasLocationPermission) Color.White else accentColor
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(38.dp)
                            .testTag("map_my_location_button")
                    ) {
                        Icon(Icons.Filled.MyLocation, contentDescription = stringResource(R.string.loc_perm_my_location), modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Legend & Turn-by-turn toggle strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Navigation,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Column {
                        Text(
                            text = if (isCompleted) "Arrived at $destinationLabel" else "$originLabel → $destinationLabel",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = accent.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val meta = osrmRoute?.let { r ->
                            val source = if (r.isFallback) "OSM Offline Route" else "OSRM Road Route"
                            "$source • ${String.format(Locale.US, "%.1f km", r.distanceKm)} • ~${r.durationMinutes} min drive"
                        } ?: "OpenStreetMap • Calculating route..."
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!osrmRoute?.steps.isNullOrEmpty()) {
                    Surface(
                        onClick = { showSteps = !showSteps },
                        shape = RoundedCornerShape(50),
                        color = accent.tint,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("map_toggle_steps_button")
                    ) {
                        Text(
                            text = if (showSteps) "Hide" else "Steps",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (showSteps) {
                val steps = osrmRoute?.steps.orEmpty()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(accent.surfaceSoft)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Turn-by-Turn Route (${steps.size} steps)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = accent.textPrimary
                    )
                    steps.take(6).forEachIndexed { idx, step ->
                        val distLabel = if (step.distanceMeters >= 1000.0) {
                            String.format(Locale.US, "%.1f km", step.distanceMeters / 1000.0)
                        } else {
                            "${step.distanceMeters.toInt().coerceAtLeast(10)} m"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${idx + 1}. ${step.instruction}",
                                style = MaterialTheme.typography.bodySmall,
                                color = accent.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = distLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = accent.textMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildDeterministicBengaluruRoute(seedKey: String): List<GeoPoint> {
    val hash = abs(seedKey.hashCode())
    val baseLat = 12.9716 + ((hash % 40) - 20) * 0.0007
    val baseLon = 77.5946 + (((hash / 40) % 40) - 20) * 0.0007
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
    if (points.isEmpty()) return GeoPoint(12.9716, 77.5946)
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
