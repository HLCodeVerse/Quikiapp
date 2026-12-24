package com.example.ui.components

import android.Manifest
import android.content.Context
import android.location.Address as AndroidAddress
import android.location.Geocoder
import android.os.Build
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AltRoute
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.OsmRouteResult
import com.example.core.OsmRoutingService
import com.example.core.QuickiNotificationHelper
import com.example.core.inferRegionFromPin
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.QuickiRadius
import com.example.ui.theme.QuickiSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.util.Locale
import kotlin.coroutines.resume

data class PickedLocationResult(
    val label: String,
    val streetLine: String,
    val landmark: String,
    val city: String,
    val pincode: String,
    val latitude: Double,
    val longitude: Double
)

private data class ResolvedAddress(
    val title: String,
    val subtitle: String,
    val streetLine: String,
    val city: String,
    val pincode: String,
    val latitude: Double,
    val longitude: Double
)

/**
 * Interactive OpenStreetMap (OSMDroid) location picker sheet with
 * forward search, GPS "Use Current Location", fixed center pin, and debounced reverse geocoding.
 * 100% free and API-key-free.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationPickerSheet(
    initialAddressText: String? = null,
    onDismiss: () -> Unit,
    onConfirmLocation: (PickedLocationResult) -> Unit,
    onOpenSavedAddresses: (() -> Unit)? = null,
    initialShowRoute: Boolean = false
) {
    val accent = LocalQuickiAccent.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val initialCenter = remember(initialAddressText) {
        val gps = if (QuickiNotificationHelper.hasLocationPermission(context)) {
            readLastKnownGeoPoint(context)
        } else null
        gps ?: inferInitialGeoPoint(initialAddressText)
    }

    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var centerPoint by remember { mutableStateOf(initialCenter) }
    var moveCounter by remember { mutableIntStateOf(0) }
    var mapLayer by remember { mutableStateOf(QuickiMapLayer.STREET) }

    var showRoute by remember { mutableStateOf(initialShowRoute) }
    var isFetchingRoute by remember { mutableStateOf(false) }
    var activeRoute by remember { mutableStateOf<OsmRouteResult?>(null) }
    var routeOrigin by remember { mutableStateOf<GeoPoint?>(null) }
    val routeLineRef = remember { mutableStateOf<Polyline?>(null) }
    val originMarkerRef = remember { mutableStateOf<Marker?>(null) }

    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf<List<ResolvedAddress>>(emptyList()) }
    var showSearchResults by remember { mutableStateOf(false) }

    var isResolving by remember { mutableStateOf(false) }
    var resolved by remember { mutableStateOf<ResolvedAddress?>(null) }
    var selectedLabel by remember { mutableStateOf("Home") }
    var flatNote by remember { mutableStateOf("") }
    var manualCity by remember { mutableStateOf("") }
    var manualPin by remember { mutableStateOf("") }

    var hasLocationPermission by remember {
        mutableStateOf(QuickiNotificationHelper.hasLocationPermission(context))
    }

    val gpsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) {
            val loc = readLastKnownGeoPoint(context)
            if (loc != null) {
                centerPoint = loc
                mapViewRef?.controller?.animateTo(loc, 16.0, 550L)
                moveCounter++
            }
        }
    }

    // Debounced reverse geocoding when user pans/zooms map
    LaunchedEffect(moveCounter) {
        delay(420)
        isResolving = true
        val target = centerPoint
        val result = reverseGeocodePoint(context, target.latitude, target.longitude)
        if (result != null) {
            resolved = result
            if (result.city.isNotBlank()) manualCity = result.city
            if (result.pincode.length == 6) manualPin = result.pincode
        } else {
            val pinFromHint = extractPin(initialAddressText)
            val inferred = pinFromHint?.let { inferRegionFromPin(it) }
            resolved = ResolvedAddress(
                title = inferred?.suggestedCity ?: "Selected Map Location",
                subtitle = String.format(Locale.US, "%.4f, %.4f", target.latitude, target.longitude),
                streetLine = "",
                city = manualCity.ifBlank { inferred?.suggestedCity.orEmpty() },
                pincode = manualPin.ifBlank { pinFromHint.orEmpty() },
                latitude = target.latitude,
                longitude = target.longitude
            )
        }
        isResolving = false
    }

    // Debounced forward search using Android Geocoder
    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.length < 3) {
            searchResults = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        delay(400)
        isSearching = true
        searchResults = forwardGeocodeQuery(context, q)
        isSearching = false
        showSearchResults = true
    }

    // Live OSRM driving route from user GPS (or nearby Quicki hub fallback) to pinned address
    LaunchedEffect(showRoute, moveCounter, hasLocationPermission) {
        if (!showRoute) {
            activeRoute = null
            routeOrigin = null
            return@LaunchedEffect
        }
        delay(350)
        isFetchingRoute = true
        val dest = centerPoint
        val gps = if (hasLocationPermission) readLastKnownGeoPoint(context) else null
        val origin = if (gps != null && OsmRoutingService.haversineKm(gps, dest) > 0.15) {
            gps
        } else {
            // Anchor ~1.8 km southwest of destination for instant route preview when GPS matches pin or is unavailable
            GeoPoint(dest.latitude - 0.012, dest.longitude - 0.014)
        }
        routeOrigin = origin
        val fetched = OsmRoutingService.fetchDrivingRoute(origin, dest)
        activeRoute = fetched
        isFetchingRoute = false
        mapViewRef?.let { map ->
            if (fetched.points.size >= 2) {
                runCatching {
                    val box = BoundingBox.fromGeoPoints(fetched.points)
                    map.zoomToBoundingBox(box, true, 96)
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = QuickiRadius.sheetTop, topEnd = QuickiRadius.sheetTop)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .background(Color.White)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 12.dp, top = 10.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("loc_picker_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Close location picker",
                        tint = accent.textPrimary
                    )
                }
                Text(
                    text = "Select Delivery Location",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = accent.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (onOpenSavedAddresses != null) {
                    TextButton(
                        onClick = {
                            onDismiss()
                            onOpenSavedAddresses()
                        },
                        modifier = Modifier.testTag("loc_picker_saved_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bookmarks,
                            contentDescription = null,
                            tint = accent.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Saved",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = accent.primary
                        )
                    }
                }
            }

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    if (it.isBlank()) showSearchResults = false
                },
                placeholder = {
                    Text(
                        text = "Search area, street, city or PIN...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = accent.textMuted
                    )
                },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = accent.primary)
                },
                trailingIcon = {
                    when {
                        isSearching -> CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = accent.primary
                        )
                        searchQuery.isNotEmpty() -> IconButton(
                            onClick = {
                                searchQuery = ""
                                searchResults = emptyList()
                                showSearchResults = false
                            }
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = accent.textMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(QuickiRadius.input),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = accent.surfaceSoft,
                    unfocusedContainerColor = accent.surfaceSoft,
                    focusedBorderColor = accent.primary,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 6.dp)
                    .testTag("loc_picker_search_input")
            )

            // Search suggestions overlay or Map
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                // Real OpenStreetMap MapView with multi-layer free tiles & live OSRM routing overlay
                AndroidView(
                    factory = { ctx ->
                        ensureOsmConfig(ctx)
                        MapView(ctx).apply {
                            setTileSource(mapLayer.tileSource())
                            setUseDataConnection(true)
                            setMultiTouchControls(true)
                            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                            isTilesScaledToDpi = true
                            minZoomLevel = 4.0
                            maxZoomLevel = 19.0
                            controller.setZoom(15.5)
                            controller.setCenter(initialCenter)

                            val routePoly = Polyline(this).apply {
                                outlinePaint.color = accent.primary.toArgb()
                                outlinePaint.strokeWidth = 12f
                                outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND
                                outlinePaint.strokeJoin = android.graphics.Paint.Join.ROUND
                            }
                            overlays.add(routePoly)
                            routeLineRef.value = routePoly

                            addMapListener(object : MapListener {
                                override fun onScroll(event: ScrollEvent?): Boolean {
                                    val c = mapCenter
                                    centerPoint = GeoPoint(c.latitude, c.longitude)
                                    moveCounter++
                                    return false
                                }

                                override fun onZoom(event: ZoomEvent?): Boolean {
                                    val c = mapCenter
                                    centerPoint = GeoPoint(c.latitude, c.longitude)
                                    moveCounter++
                                    return false
                                }
                            })
                            onResume()
                            mapViewRef = this
                        }
                    },
                    update = { map ->
                        if (map.tileProvider.tileSource.name() != mapLayer.tileSource().name()) {
                            map.setTileSource(mapLayer.tileSource())
                        }
                        val poly = routeLineRef.value
                        val pts = activeRoute?.points.orEmpty()
                        poly?.apply {
                            outlinePaint.color = accent.primary.toArgb()
                            setPoints(if (showRoute) pts else emptyList())
                        }
                        val orig = routeOrigin
                        if (showRoute && orig != null) {
                            val existing = originMarkerRef.value
                            if (existing == null) {
                                val marker = Marker(map).apply {
                                    position = orig
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                    title = if (hasLocationPermission) "Your Location" else "Nearby Hub"
                                }
                                map.overlays.add(marker)
                                originMarkerRef.value = marker
                            } else {
                                existing.position = orig
                                existing.setVisible(true)
                            }
                        } else {
                            originMarkerRef.value?.setVisible(false)
                        }
                        map.invalidate()
                    },
                    modifier = Modifier.fillMaxSize()
                )

                DisposableEffect(Unit) {
                    onDispose {
                        mapViewRef?.onPause()
                        mapViewRef?.onDetach()
                    }
                }

                // Top-end free map layer switcher (Street / Clean / Detail)
                Surface(
                    onClick = { mapLayer = mapLayer.next() },
                    shape = RoundedCornerShape(QuickiRadius.pill),
                    color = Color.White.copy(alpha = 0.96f),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("loc_picker_layer_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Layers,
                            contentDescription = "Switch map layer",
                            tint = accent.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = mapLayer.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent.textPrimary
                        )
                    }
                }

                // Subtle OpenStreetMap attribution when route badge isn't occupying top-start
                if (!showRoute) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color.White.copy(alpha = 0.84f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "© OpenStreetMap",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF334155),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // Floating live Route summary pill when routing is active
                if (showRoute) {
                    Surface(
                        shape = RoundedCornerShape(QuickiRadius.pill),
                        color = Color(0xFF161616).copy(alpha = 0.92f),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .testTag("loc_picker_route_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AltRoute,
                                contentDescription = null,
                                tint = Color(0xFFFFB066),
                                modifier = Modifier.size(15.dp)
                            )
                            val badgeText = when {
                                isFetchingRoute -> "Calculating route..."
                                activeRoute != null -> {
                                    val r = activeRoute!!
                                    "${String.format(Locale.US, "%.1f km", r.distanceKm)} • ~${r.durationMinutes} min"
                                }
                                else -> "Route active"
                            }
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }

                // Fixed center pin (move the map underneath it like Swiggy/Zomato)
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(y = (-20).dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        color = Color(0xFF161616),
                        shape = RoundedCornerShape(QuickiRadius.pill),
                        shadowElevation = 4.dp
                    ) {
                        Text(
                            text = if (isResolving) "Locating..." else "Move map to adjust pin",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = "Selected delivery pin",
                        tint = accent.primary,
                        modifier = Modifier.size(44.dp)
                    )
                    Box(
                        modifier = Modifier
                            .size(width = 14.dp, height = 5.dp)
                            .background(Color.Black.copy(alpha = 0.22f), CircleShape)
                    )
                }

                // Floating controls row: Use Current GPS + Route toggle + External Directions
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            if (hasLocationPermission) {
                                val loc = readLastKnownGeoPoint(context)
                                if (loc != null) {
                                    centerPoint = loc
                                    mapViewRef?.controller?.animateTo(loc, 16.0, 550L)
                                    moveCounter++
                                }
                            } else {
                                gpsLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        shape = RoundedCornerShape(QuickiRadius.pill),
                        color = Color.White,
                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.35f)),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("loc_picker_gps_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MyLocation,
                                contentDescription = "Use current GPS location",
                                tint = accent.primary,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = if (hasLocationPermission) "GPS" else "Enable GPS",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = accent.primary
                            )
                        }
                    }

                    Surface(
                        onClick = { showRoute = !showRoute },
                        shape = RoundedCornerShape(QuickiRadius.pill),
                        color = if (showRoute) accent.primary else Color.White,
                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.35f)),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("loc_picker_route_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AltRoute,
                                contentDescription = "Show driving route",
                                tint = if (showRoute) Color.White else accent.primary,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = if (showRoute) "Hide Route" else "Route",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (showRoute) Color.White else accent.primary
                            )
                        }
                    }

                    if (showRoute) {
                        Surface(
                            onClick = {
                                OsmRoutingService.openExternalNavigation(
                                    context = context,
                                    destLat = centerPoint.latitude,
                                    destLon = centerPoint.longitude,
                                    label = resolved?.title ?: "Selected Location"
                                )
                            },
                            shape = RoundedCornerShape(QuickiRadius.pill),
                            color = Color(0xFF161616),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("loc_picker_directions_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Navigation,
                                    contentDescription = "Turn-by-turn directions",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Go",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // Forward search results dropdown
                if (showSearchResults && searchResults.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(QuickiRadius.card),
                        color = Color.White,
                        shadowElevation = 8.dp,
                        border = BorderStroke(1.dp, accent.divider),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(horizontal = QuickiSpacing.screenHorizontal)
                            .fillMaxWidth()
                    ) {
                        LazyColumn(modifier = Modifier.height((searchResults.size * 60).coerceAtMost(240).dp)) {
                            items(searchResults) { item ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val pt = GeoPoint(item.latitude, item.longitude)
                                            centerPoint = pt
                                            resolved = item
                                            if (item.city.isNotBlank()) manualCity = item.city
                                            if (item.pincode.length == 6) manualPin = item.pincode
                                            mapViewRef?.controller?.animateTo(pt, 16.0, 500L)
                                            showSearchResults = false
                                            searchQuery = ""
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = accent.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = accent.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                HorizontalDivider(color = accent.divider)
                            }
                        }
                    }
                }
            }

            // Bottom Address Confirmation Card
            Surface(
                color = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(12.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = accent.tint,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = accent.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = resolved?.title ?: "Detecting locality...",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = accent.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = resolved?.subtitle ?: "Pan the map to pin your exact spot",
                                style = MaterialTheme.typography.bodySmall,
                                color = accent.textMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Label chips
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Home", "Work", "Other").forEach { tag ->
                            val selected = selectedLabel == tag
                            FilterChip(
                                selected = selected,
                                onClick = { selectedLabel = tag },
                                label = {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.tint,
                                    selectedLabelColor = accent.primary
                                )
                            )
                        }
                    }

                    // Optional House/Flat detail
                    OutlinedTextField(
                        value = flatNote,
                        onValueChange = { flatNote = it },
                        placeholder = { Text("Flat / House no. / Building (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(QuickiRadius.input),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = accent.surfaceSoft,
                            unfocusedContainerColor = accent.surfaceSoft,
                            focusedBorderColor = accent.primary,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("loc_picker_flat_input")
                    )

                    // Show editable City/PIN only if Geocoder couldn't determine them cleanly
                    val needsManualCity = (resolved?.city.isNullOrBlank())
                    if (needsManualCity) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = manualCity,
                                onValueChange = { manualCity = it },
                                placeholder = { Text("City / Town") },
                                singleLine = true,
                                shape = RoundedCornerShape(QuickiRadius.input),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = manualPin,
                                onValueChange = { manualPin = it.filter(Char::isDigit).take(6) },
                                placeholder = { Text("PIN") },
                                singleLine = true,
                                shape = RoundedCornerShape(QuickiRadius.input),
                                modifier = Modifier.width(116.dp)
                            )
                        }
                    }

                    PrimaryButton(
                        text = "Confirm Location",
                        enabled = !isResolving,
                        onClick = {
                            scope.launch {
                                val r = resolved
                                val cityFinal = manualCity.ifBlank { r?.city.orEmpty() }.ifBlank { "Selected Area" }
                                val pinFinal = manualPin.ifBlank { r?.pincode.orEmpty() }
                                val baseLine = listOf(flatNote.trim(), r?.streetLine.orEmpty().ifBlank { r?.title.orEmpty() })
                                    .filter { it.isNotBlank() }
                                    .joinToString(", ")
                                    .ifBlank { cityFinal }
                                onConfirmLocation(
                                    PickedLocationResult(
                                        label = selectedLabel,
                                        streetLine = baseLine,
                                        landmark = "",
                                        city = cityFinal,
                                        pincode = pinFinal,
                                        latitude = centerPoint.latitude,
                                        longitude = centerPoint.longitude
                                    )
                                )
                            }
                        },
                        testTag = "loc_picker_confirm_button"
                    )
                }
            }
        }
    }
}

private fun extractPin(text: String?): String? {
    if (text.isNullOrBlank()) return null
    return Regex("\\b\\d{6}\\b").find(text)?.value
}

private fun inferInitialGeoPoint(addressText: String?): GeoPoint {
    val pin = extractPin(addressText)
    val lower = addressText.orEmpty().lowercase()
    return when {
        pin?.startsWith("761") == true || "berhampur" in lower || "ganjam" in lower || "odisha" in lower ->
            GeoPoint(19.3149, 84.7941)
        pin?.startsWith("751") == true || "bhubaneswar" in lower ->
            GeoPoint(20.2961, 85.8245)
        pin?.startsWith("380") == true || "ahmedabad" in lower ->
            GeoPoint(23.0225, 72.5714)
        pin?.startsWith("400") == true || "mumbai" in lower ->
            GeoPoint(19.0760, 72.8777)
        pin?.startsWith("110") == true || "delhi" in lower ->
            GeoPoint(28.6139, 77.2090)
        pin?.startsWith("500") == true || "hyderabad" in lower ->
            GeoPoint(17.3850, 78.4867)
        pin?.startsWith("600") == true || "chennai" in lower ->
            GeoPoint(13.0827, 80.2707)
        pin?.startsWith("700") == true || "kolkata" in lower ->
            GeoPoint(22.5726, 88.3639)
        pin?.startsWith("560") == true || "bengaluru" in lower || "bangalore" in lower ->
            GeoPoint(12.9716, 77.5946)
        else -> GeoPoint(20.5937, 78.9629) // India center
    }
}

private suspend fun reverseGeocodePoint(
    context: Context,
    lat: Double,
    lng: Double
): ResolvedAddress? = withContext(Dispatchers.IO) {
    val fromAndroid = if (Geocoder.isPresent()) {
        runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses: List<AndroidAddress> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(lat, lng, 1) { list ->
                        if (cont.isActive) cont.resume(list)
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lng, 1).orEmpty()
            }
            addresses.firstOrNull()?.toResolvedAddress(lat, lng)
        }.getOrNull()
    } else null

    if (fromAndroid != null) return@withContext fromAndroid

    OsmRoutingService.reverseGeocodeNominatim(lat, lng)?.let { place ->
        ResolvedAddress(
            title = place.title,
            subtitle = place.subtitle,
            streetLine = place.streetLine,
            city = place.city,
            pincode = place.pincode,
            latitude = place.latitude,
            longitude = place.longitude
        )
    }
}

private suspend fun forwardGeocodeQuery(
    context: Context,
    query: String
): List<ResolvedAddress> = withContext(Dispatchers.IO) {
    val fromAndroid = if (Geocoder.isPresent()) {
        runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses: List<AndroidAddress> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocationName(query, 5) { list ->
                        if (cont.isActive) cont.resume(list)
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocationName(query, 5).orEmpty()
            }
            addresses.mapNotNull { it.toResolvedAddress(it.latitude, it.longitude) }
        }.getOrDefault(emptyList())
    } else emptyList()

    if (fromAndroid.isNotEmpty()) return@withContext fromAndroid

    OsmRoutingService.searchPlacesNominatim(query, limit = 5).map { place ->
        ResolvedAddress(
            title = place.title,
            subtitle = place.subtitle,
            streetLine = place.streetLine,
            city = place.city,
            pincode = place.pincode,
            latitude = place.latitude,
            longitude = place.longitude
        )
    }
}

private fun AndroidAddress.toResolvedAddress(lat: Double, lng: Double): ResolvedAddress {
    val localityName = subLocality?.takeIf { it.isNotBlank() }
        ?: featureName?.takeIf { it.isNotBlank() && it != postalCode }
        ?: locality?.takeIf { it.isNotBlank() }
        ?: subAdminArea?.takeIf { it.isNotBlank() }
        ?: adminArea?.takeIf { it.isNotBlank() }
        ?: "Selected Location"
    val cityName = locality?.takeIf { it.isNotBlank() }
        ?: subAdminArea?.takeIf { it.isNotBlank() }
        ?: adminArea.orEmpty()
    val pin = postalCode?.filter(Char::isDigit)?.take(6).orEmpty()
    val line0 = getAddressLine(0)?.takeIf { it.isNotBlank() }
    val street = listOfNotNull(
        subThoroughfare,
        thoroughfare,
        subLocality
    ).filter { it.isNotBlank() }.joinToString(", ").ifBlank { localityName }
    val sub = line0 ?: listOf(street, cityName, pin).filter { it.isNotBlank() }.joinToString(", ")
    return ResolvedAddress(
        title = localityName,
        subtitle = sub,
        streetLine = street,
        city = cityName,
        pincode = pin,
        latitude = lat,
        longitude = lng
    )
}
