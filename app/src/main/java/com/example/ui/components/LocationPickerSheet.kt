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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.example.core.OsmRoutingService
import com.example.core.QuickiNotificationHelper
import com.example.core.inferRegionFromPin
import com.example.core.inferStateFromCityOrPin
import com.example.data.model.Address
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
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import java.util.Locale
import kotlin.coroutines.resume

data class PickedLocationResult(
    val label: String,
    val streetLine: String,
    val landmark: String,
    val city: String,
    val state: String,
    val pincode: String,
    val latitude: Double,
    val longitude: Double,
    val recipientName: String = "",
    val recipientPhone: String = ""
)

private data class ResolvedAddress(
    val title: String,
    val subtitle: String,
    val streetLine: String,
    val city: String,
    val state: String,
    val pincode: String,
    val latitude: Double,
    val longitude: Double
)

/**
 * Full-screen interactive OpenStreetMap (OSMDroid) location picker dialog:
 * - Auto-detects GPS on open when requested
 * - Explicit +/- zoom buttons + GPS center + Free OSM layer switcher
 * - Forward search (Android Geocoder + Nominatim fallback) & debounced reverse geocoding
 * - Optional or required Receiver Name, Delivery Address & Exact Map Pin validation for checkout
 * - Stays open with loading spinner until backend save completes
 */
@Composable
fun LocationPickerSheet(
    initialAddressText: String? = null,
    onDismiss: () -> Unit,
    onConfirmLocation: (PickedLocationResult) -> Unit,
    onOpenSavedAddresses: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") initialShowRoute: Boolean = false,
    title: String = "Select Delivery Location",
    initialAddress: Address? = null,
    initialRecipientName: String = "",
    initialRecipientPhone: String = "",
    requireReceiverDetails: Boolean = false,
    autoDetectGpsOnOpen: Boolean = false,
    isSaving: Boolean = false,
    externalError: String? = null,
    confirmButtonLabel: String = "Confirm Location"
) {
    val accent = LocalQuickiAccent.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    val initialCenter = remember(initialAddressText, initialAddress?.id, initialAddress?.lat, initialAddress?.lng) {
        val fromAddr = initialAddress?.takeIf { it.hasValidCoordinates }?.let {
            GeoPoint(it.lat!!, it.lng!!)
        }
        val gps = if (fromAddr == null && QuickiNotificationHelper.hasLocationPermission(context)) {
            readLastKnownGeoPoint(context)
        } else null
        fromAddr ?: gps ?: inferInitialGeoPoint(initialAddressText ?: initialAddress?.formattedLine)
    }

    var mapViewRef by remember { mutableStateOf<QuikiMapView?>(null) }
    var centerPoint by remember { mutableStateOf(initialCenter) }
    var settledSeq by remember { mutableIntStateOf(0) }
    var skipGeocodeUntilMs by remember { mutableLongStateOf(0L) }
    var mapLayer by remember { mutableStateOf(QuickiMapLayer.STREET) }
    var statusNotice by remember { mutableStateOf<String?>(null) }
    var hasUserAdjustedPin by remember { mutableStateOf(initialAddress?.hasValidCoordinates == true) }
    var isFetchingGps by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf<List<ResolvedAddress>>(emptyList()) }
    var showSearchResults by remember { mutableStateOf(false) }

    var isResolving by remember { mutableStateOf(false) }
    var resolved by remember {
        mutableStateOf(
            initialAddress?.takeIf { it.fullAddress.isNotBlank() }?.let {
                ResolvedAddress(
                    title = it.city.ifBlank { it.label },
                    subtitle = it.formattedLine,
                    streetLine = it.fullAddress,
                    city = it.city,
                    state = it.state,
                    pincode = it.pincode,
                    latitude = initialCenter.latitude,
                    longitude = initialCenter.longitude
                )
            }
        )
    }
    var selectedLabel by remember {
        mutableStateOf(
            initialAddress?.label?.takeIf { it in listOf("Home", "Work", "Other") } ?: "Home"
        )
    }
    var recipientName by remember {
        mutableStateOf(initialAddress?.recipientName?.ifBlank { initialRecipientName } ?: initialRecipientName)
    }
    var recipientPhone by remember {
        mutableStateOf(
            (initialAddress?.recipientPhone?.ifBlank { initialRecipientPhone } ?: initialRecipientPhone)
                .filter(Char::isDigit).takeLast(10)
        )
    }
    var flatNote by remember { mutableStateOf(initialAddress?.fullAddress.orEmpty()) }
    var landmarkNote by remember { mutableStateOf(initialAddress?.landmark.orEmpty()) }
    var manualCity by remember { mutableStateOf(initialAddress?.city.orEmpty()) }
    var manualState by remember { mutableStateOf(initialAddress?.state.orEmpty()) }
    var manualPin by remember { mutableStateOf(initialAddress?.pincode?.filter(Char::isDigit)?.take(6).orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(externalError) {
        if (!externalError.isNullOrBlank()) {
            validationError = externalError
        }
    }

    var hasLocationPermission by remember {
        mutableStateOf(QuickiNotificationHelper.hasLocationPermission(context))
    }

    val moveToCurrentGps: () -> Unit = {
        isFetchingGps = true
        statusNotice = "Detecting your current location..."
        requestCurrentOrLastKnownGeoPoint(context) { loc ->
            isFetchingGps = false
            if (loc != null) {
                statusNotice = "Current location detected"
                hasUserAdjustedPin = true
                centerPoint = loc
                mapViewRef?.controller?.animateTo(loc, 16.5, 500L)
                settledSeq++
            } else {
                statusNotice = "GPS fix unavailable — pan map to adjust pin"
            }
        }
    }

    val gpsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) {
            moveToCurrentGps()
        } else {
            statusNotice = "Location permission denied — drag map or search area"
        }
    }

    // Automatically detect current GPS location on open when requested
    var autoGpsTriggered by remember { mutableStateOf(false) }
    LaunchedEffect(autoDetectGpsOnOpen) {
        if (autoDetectGpsOnOpen && !autoGpsTriggered) {
            autoGpsTriggered = true
            delay(250)
            if (QuickiNotificationHelper.hasLocationPermission(context)) {
                hasLocationPermission = true
                moveToCurrentGps()
            } else {
                gpsLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }
    }

    // Auto-clear transient map notice
    LaunchedEffect(statusNotice) {
        if (statusNotice != null && !isFetchingGps) {
            delay(3200)
            statusNotice = null
        }
    }

    // Debounced reverse geocoding only after user stops panning/zooming
    LaunchedEffect(settledSeq) {
        delay(350)
        if (System.currentTimeMillis() < skipGeocodeUntilMs) {
            return@LaunchedEffect
        }
        val target = mapViewRef?.mapCenter?.let { GeoPoint(it.latitude, it.longitude) } ?: centerPoint
        centerPoint = target
        isResolving = true
        val result = reverseGeocodePoint(context, target.latitude, target.longitude)
        if (System.currentTimeMillis() < skipGeocodeUntilMs) {
            isResolving = false
            return@LaunchedEffect
        }
        if (result != null) {
            resolved = result
            if (result.city.isNotBlank()) manualCity = result.city
            if (result.state.isNotBlank()) manualState = result.state
            if (result.pincode.length == 6) {
                manualPin = result.pincode
                if (manualState.isBlank()) {
                    inferRegionFromPin(result.pincode)?.let { manualState = it.state }
                }
            }
            validationError = null
        } else {
            val pinFromHint = extractPin(initialAddressText)
            val inferred = pinFromHint?.let { inferRegionFromPin(it) }
            val fallbackCity = manualCity.ifBlank { inferred?.suggestedCity.orEmpty() }
            val fallbackPin = manualPin.ifBlank { pinFromHint.orEmpty() }
            val fallbackState = manualState.ifBlank { inferred?.state.orEmpty() }
            if (fallbackCity.isNotBlank()) manualCity = fallbackCity
            if (fallbackState.isNotBlank()) manualState = fallbackState
            if (fallbackPin.length == 6) manualPin = fallbackPin
            resolved = ResolvedAddress(
                title = inferred?.suggestedCity ?: "Pinned Map Spot",
                subtitle = String.format(Locale.US, "%.4f, %.4f", target.latitude, target.longitude),
                streetLine = "",
                city = fallbackCity,
                state = fallbackState,
                pincode = fallbackPin,
                latitude = target.latitude,
                longitude = target.longitude
            )
        }
        isResolving = false
    }

    // Debounced forward search using Android Geocoder + Nominatim fallback
    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.length < 3) {
            searchResults = emptyList()
            isSearching = false
            if (q.isEmpty()) showSearchResults = false
            return@LaunchedEffect
        }
        delay(380)
        isSearching = true
        searchResults = forwardGeocodeQuery(context, q)
        isSearching = false
        showSearchResults = true
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            color = Color.White,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 10.dp, top = 6.dp, bottom = 4.dp),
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
                        text = title,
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

                // Interactive Map viewport + Center Pin + Search Overlay
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 200.dp)
                        .fillMaxWidth()
                ) {
                    val settleRunnable = remember { mutableStateOf<Runnable?>(null) }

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
                                controller.setZoom(15.0)
                                controller.setCenter(initialCenter)

                                addMapListener(object : MapListener {
                                    private fun scheduleReverseGeocode() {
                                        settleRunnable.value?.let { removeCallbacks(it) }
                                        val task = Runnable {
                                            val c = mapCenter
                                            centerPoint = GeoPoint(c.latitude, c.longitude)
                                            settledSeq++
                                        }
                                        settleRunnable.value = task
                                        postDelayed(task, 260L)
                                    }

                                    override fun onScroll(event: ScrollEvent?): Boolean {
                                        if (event != null) hasUserAdjustedPin = true
                                        scheduleReverseGeocode()
                                        return false
                                    }

                                    override fun onZoom(event: ZoomEvent?): Boolean {
                                        scheduleReverseGeocode()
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
                                map.invalidate()
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    DisposableEffect(Unit) {
                        onDispose {
                            settleRunnable.value?.let { mapViewRef?.removeCallbacks(it) }
                            mapViewRef?.onPause()
                            mapViewRef?.onDetach()
                        }
                    }

                    // Top-start OpenStreetMap attribution
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color.White.copy(alpha = 0.85f),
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

                    // Fixed center pin (pan map underneath to pick exact delivery spot)
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset(y = (-22).dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            color = Color(0xFF161616),
                            shape = RoundedCornerShape(QuickiRadius.pill),
                            shadowElevation = 4.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isResolving) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(10.dp),
                                        strokeWidth = 1.6.dp,
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = if (isResolving) "Detecting area..." else "Move map to adjust pin",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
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

                    // Transient status notice pill (e.g. GPS fix feedback)
                    if (!statusNotice.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(QuickiRadius.pill),
                            color = Color(0xFF161616).copy(alpha = 0.90f),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 12.dp, bottom = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isFetchingGps) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(12.dp),
                                        strokeWidth = 1.6.dp,
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = statusNotice.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Bottom-end Zoom +/- and Current GPS buttons
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.96f),
                            shadowElevation = 6.dp,
                            border = BorderStroke(1.dp, accent.divider)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(42.dp)
                                        .clickable { mapViewRef?.controller?.zoomIn() }
                                        .testTag("loc_picker_zoom_in"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Zoom in", tint = accent.textPrimary, modifier = Modifier.size(20.dp))
                                }
                                HorizontalDivider(modifier = Modifier.width(28.dp), color = accent.divider)
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(42.dp)
                                        .clickable { mapViewRef?.controller?.zoomOut() }
                                        .testTag("loc_picker_zoom_out"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Zoom out", tint = accent.textPrimary, modifier = Modifier.size(20.dp))
                                }
                            }
                        }

                        Surface(
                            onClick = {
                                if (hasLocationPermission) {
                                    moveToCurrentGps()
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
                            border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.4f)),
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
                                    text = if (hasLocationPermission) "Use GPS" else "Enable GPS",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = accent.primary
                                )
                            }
                        }
                    }

                    // Forward search results dropdown
                    if (showSearchResults && (searchResults.isNotEmpty() || (!isSearching && searchQuery.trim().length >= 3))) {
                        Surface(
                            shape = RoundedCornerShape(QuickiRadius.card),
                            color = Color.White,
                            shadowElevation = 8.dp,
                            border = BorderStroke(1.dp, accent.divider),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .zIndex(10f)
                                .padding(horizontal = QuickiSpacing.screenHorizontal)
                                .fillMaxWidth()
                        ) {
                            if (searchResults.isEmpty()) {
                                Text(
                                    text = "No places found for \"${searchQuery.trim()}\". Try another landmark or drag map.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = accent.textMuted,
                                    modifier = Modifier.padding(14.dp)
                                )
                            } else {
                                LazyColumn(modifier = Modifier.height((searchResults.size * 62).coerceAtMost(240).dp)) {
                                    items(searchResults) { item ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    val pt = GeoPoint(item.latitude, item.longitude)
                                                    skipGeocodeUntilMs = System.currentTimeMillis() + 1400L
                                                    hasUserAdjustedPin = true
                                                    centerPoint = pt
                                                    resolved = item
                                                    isResolving = false
                                                    if (item.city.isNotBlank()) manualCity = item.city
                                                    if (item.state.isNotBlank()) manualState = item.state
                                                    if (item.pincode.length == 6) {
                                                        manualPin = item.pincode
                                                        if (manualState.isBlank()) {
                                                            inferRegionFromPin(item.pincode)?.let { manualState = it.state }
                                                        }
                                                    }
                                                    validationError = null
                                                    mapViewRef?.controller?.animateTo(pt, 16.0, 500L)
                                                    showSearchResults = false
                                                    searchQuery = ""
                                                    focusManager.clearFocus()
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
                }

                // Bottom Address & Receiver Confirmation Card (scrollable so keyboard never hides button)
                Surface(
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(12.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                ) {
                    val bottomScroll = rememberScrollState()
                    val resolvedPinPreview = manualPin.ifBlank { resolved?.pincode.orEmpty() }.filter(Char::isDigit).take(6)
                    val resolvedCityPreview = manualCity.ifBlank { resolved?.city.orEmpty() }
                    val resolvedStatePreview = manualState.ifBlank { resolved?.state.orEmpty() }
                    val hasValidPinPreview = Regex("^[1-9][0-9]{5}$").matches(resolvedPinPreview)
                    val hasValidCoords = centerPoint.latitude in -90.0..90.0 &&
                        centerPoint.longitude in -180.0..180.0 &&
                        !(centerPoint.latitude == 0.0 && centerPoint.longitude == 0.0)
                    val missingForCheckout = if (requireReceiverDetails) {
                        buildList {
                            if (recipientName.trim().length < 2) add("Receiver name")
                            val streetCandidate = flatNote.trim().ifBlank { resolved?.streetLine.orEmpty().ifBlank { resolved?.title.orEmpty() } }
                            if (streetCandidate.length < 3) add("Delivery address")
                            if (resolvedCityPreview.trim().length < 2) add("City")
                            if (!hasValidPinPreview) add("6-digit PIN")
                            if (!hasValidCoords) add("Map pin")
                        }
                    } else emptyList()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = if (requireReceiverDetails) 400.dp else 320.dp)
                            .verticalScroll(bottomScroll)
                            .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = resolved?.title ?: if (isResolving || isFetchingGps) "Detecting locality..." else "Selected Map Location",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = accent.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = resolved?.subtitle ?: "Drag map or tap Use GPS to pin exact spot",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = accent.textMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "Pin: %.5f, %.5f%s",
                                        centerPoint.latitude,
                                        centerPoint.longitude,
                                        if (hasUserAdjustedPin) " · Locked" else " · Adjust map"
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = accent.primary
                                )
                            }
                        }

                        if (missingForCheckout.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFFFF4E5),
                                border = BorderStroke(1.dp, Color(0xFFFFB74D)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.WarningAmber,
                                        contentDescription = null,
                                        tint = Color(0xFFB45309),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Required for checkout: ${missingForCheckout.joinToString(", ")}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color(0xFF92400E)
                                    )
                                }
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

                        // Receiver Name (required at checkout, helpful on initial save)
                        if (requireReceiverDetails) {
                            OutlinedTextField(
                                value = recipientName,
                                onValueChange = {
                                    recipientName = it
                                    validationError = null
                                },
                                label = { Text("Receiver Name *") },
                                placeholder = { Text("Who will receive this order?") },
                                leadingIcon = {
                                    Icon(Icons.Filled.Person, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                                },
                                singleLine = true,
                                isError = requireReceiverDetails && recipientName.trim().length < 2 && validationError != null,
                                shape = RoundedCornerShape(QuickiRadius.input),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = accent.surfaceSoft,
                                    unfocusedContainerColor = accent.surfaceSoft,
                                    focusedBorderColor = accent.primary,
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("loc_picker_receiver_input")
                            )
                            OutlinedTextField(
                                value = recipientPhone,
                                onValueChange = {
                                    recipientPhone = it.filter(Char::isDigit).take(10)
                                    validationError = null
                                },
                                label = { Text("Receiver Phone (optional)") },
                                placeholder = { Text("10-digit mobile number") },
                                leadingIcon = {
                                    Icon(Icons.Filled.Phone, contentDescription = null, tint = accent.textMuted, modifier = Modifier.size(18.dp))
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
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
                                    .testTag("loc_picker_phone_input")
                            )
                        }

                        // Flat / House / Delivery Address line
                        OutlinedTextField(
                            value = flatNote,
                            onValueChange = {
                                flatNote = it
                                validationError = null
                            },
                            label = if (requireReceiverDetails) ({ Text("Delivery Address / House / Flat *") }) else null,
                            placeholder = { Text("Flat / House no. / Street / Building") },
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

                        if (requireReceiverDetails) {
                            OutlinedTextField(
                                value = landmarkNote,
                                onValueChange = { landmarkNote = it },
                                label = { Text("Landmark (optional)") },
                                placeholder = { Text("Nearby shop, temple, gate...") },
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
                                    .testTag("loc_picker_landmark_input")
                            )
                        }

                        val needsManualFields = requireReceiverDetails ||
                            resolvedCityPreview.trim().length < 2 ||
                            resolvedStatePreview.trim().length < 2 ||
                            !hasValidPinPreview ||
                            validationError != null
                        if (needsManualFields) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = manualCity,
                                    onValueChange = {
                                        manualCity = it
                                        validationError = null
                                    },
                                    placeholder = { Text("City / Town") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(QuickiRadius.input),
                                    modifier = Modifier.weight(1f).testTag("loc_picker_city_input")
                                )
                                OutlinedTextField(
                                    value = manualState,
                                    onValueChange = {
                                        manualState = it
                                        validationError = null
                                    },
                                    placeholder = { Text("State") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(QuickiRadius.input),
                                    modifier = Modifier.weight(1f).testTag("loc_picker_state_input")
                                )
                                OutlinedTextField(
                                    value = manualPin,
                                    onValueChange = {
                                        val clean = it.filter(Char::isDigit).take(6)
                                        manualPin = clean
                                        if (clean.length == 6) {
                                            inferRegionFromPin(clean)?.let { info ->
                                                if (manualCity.isBlank()) manualCity = info.suggestedCity
                                                if (manualState.isBlank()) manualState = info.state
                                            }
                                        }
                                        validationError = null
                                    },
                                    placeholder = { Text("6-digit PIN") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(QuickiRadius.input),
                                    modifier = Modifier.width(108.dp).testTag("loc_picker_pin_input")
                                )
                            }
                        }

                        if (!validationError.isNullOrBlank()) {
                            Text(
                                text = validationError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = accent.error
                            )
                        }

                        PrimaryButton(
                            text = confirmButtonLabel,
                            enabled = !isSaving,
                            loading = isSaving,
                            onClick = {
                                scope.launch {
                                    val r = resolved
                                    val cityFinal = manualCity.ifBlank { r?.city.orEmpty() }.trim()
                                    val pinFinal = manualPin.ifBlank { r?.pincode.orEmpty() }.filter(Char::isDigit).take(6)
                                    val stateFinal = manualState.ifBlank { r?.state.orEmpty() }
                                        .trim()
                                        .ifBlank { inferStateFromCityOrPin(cityFinal, pinFinal) }
                                    val cleanStreet = flatNote.trim()
                                    val resolvedStreet = r?.streetLine.orEmpty().ifBlank { r?.title.orEmpty() }.trim()
                                    val baseLine = when {
                                        cleanStreet.isNotBlank() && resolvedStreet.isNotBlank() &&
                                            !cleanStreet.contains(resolvedStreet, ignoreCase = true) &&
                                            !resolvedStreet.contains(cleanStreet, ignoreCase = true) ->
                                            "$cleanStreet, $resolvedStreet"
                                        cleanStreet.isNotBlank() -> cleanStreet
                                        resolvedStreet.isNotBlank() -> resolvedStreet
                                        else -> cityFinal
                                    }
                                    val cleanRecipient = recipientName.trim()
                                    val cleanPhone = recipientPhone.filter(Char::isDigit).takeLast(10)
                                    when {
                                        requireReceiverDetails && cleanRecipient.length < 2 -> {
                                            validationError = "Enter receiver name (at least 2 characters)."
                                        }
                                        requireReceiverDetails && cleanPhone.isNotEmpty() && cleanPhone.length != 10 -> {
                                            validationError = "Enter a valid 10-digit receiver phone number or leave blank."
                                        }
                                        baseLine.trim().length < 3 -> {
                                            validationError = "Enter your flat, house no., or street name."
                                        }
                                        cityFinal.length < 2 -> {
                                            validationError = "Enter your city or town to save this address."
                                        }
                                        !Regex("^[1-9][0-9]{5}$").matches(pinFinal) -> {
                                            validationError = "Enter a valid 6-digit Indian PIN code."
                                        }
                                        !hasValidCoords -> {
                                            validationError = "Pan the map or tap Use GPS to pick valid coordinates."
                                        }
                                        else -> {
                                            validationError = null
                                            onConfirmLocation(
                                                PickedLocationResult(
                                                    label = selectedLabel,
                                                    streetLine = baseLine,
                                                    landmark = landmarkNote.trim(),
                                                    city = cityFinal,
                                                    state = stateFinal,
                                                    pincode = pinFinal,
                                                    latitude = centerPoint.latitude,
                                                    longitude = centerPoint.longitude,
                                                    recipientName = cleanRecipient,
                                                    recipientPhone = cleanPhone
                                                )
                                            )
                                        }
                                    }
                                }
                            },
                            testTag = "loc_picker_confirm_button"
                        )
                    }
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
        pin == "761108" || "surada" in lower || "sorada" in lower || pin?.startsWith("761") == true || "ganjam" in lower ->
            GeoPoint(19.75797, 84.428962)
        "berhampur" in lower || "brahmapur" in lower ->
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
        else -> GeoPoint(19.75797, 84.428962) // Surada, Ganjam default pilot center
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
            state = place.state,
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
            state = place.state,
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
    val stateName = adminArea?.trim().orEmpty()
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
        state = stateName,
        pincode = pin,
        latitude = lat,
        longitude = lng
    )
}
