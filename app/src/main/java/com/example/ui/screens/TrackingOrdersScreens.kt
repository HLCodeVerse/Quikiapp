package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.QuickiNotificationHelper
import com.example.core.formatRupees
import com.example.core.formatTimestampShort
import com.example.core.safeEnum
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.DEFAULT_SERVICE_SLOTS
import com.example.data.model.Order
import com.example.data.model.OrderContactsDto
import com.example.data.model.OrderInvoiceDto
import com.example.data.model.OrderStatus
import com.example.data.model.UiState
import com.example.data.model.WarrantyClaimDto
import com.example.ui.components.BillSummary
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ListLoadingSkeleton
import com.example.ui.components.LiveTrackingMapCard
import com.example.ui.components.PrimaryButton
import com.example.ui.components.QuickiTopBar
import com.example.ui.components.SecondaryButton
import com.example.ui.components.StatusStepper
import com.example.ui.components.TopBar
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.OfferGold
import com.example.ui.theme.QuickiRadius
import com.example.ui.theme.QuickiSpacing
import com.example.ui.theme.ServicesPrimary
import com.example.ui.viewmodel.QuickiViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersAndBookingsScreen(
    ordersState: UiState<List<Order>>,
    bookingsState: UiState<List<Booking>>,
    onOpenOrder: (String) -> Unit,
    onOpenBooking: (String) -> Unit,
    onReorder: (Order) -> Unit,
    onRateOrder: (Order) -> Unit,
    onRateBooking: (Booking) -> Unit,
    onRetry: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    var sectionTab by remember { mutableIntStateOf(0) } // 0 = Orders, 1 = Bookings
    var activeFilter by remember { mutableIntStateOf(0) } // 0 = Active, 1 = Past

    Column(modifier = Modifier.fillMaxSize().background(accent.surfaceSoft)) {
        TopBar(
            title = "My Orders",
            showBottomDivider = false
        )
        Surface(
            color = accent.primary,
            shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accent.primaryGradient)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "Your Quicki journey",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White
                )
                Text(
                    text = "Track deliveries, revisit favourites, and manage home services in one place.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.84f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        SecondaryTabRow(
            selectedTabIndex = sectionTab,
            containerColor = accent.surfaceSoft,
            contentColor = accent.primary,
            divider = { androidx.compose.material3.HorizontalDivider(color = accent.divider) },
            indicator = {
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(sectionTab, matchContentSize = false),
                    color = accent.primary
                )
            }
        ) {
            Tab(
                selected = sectionTab == 0,
                onClick = { sectionTab = 0 },
                text = {
                    Text(
                        "Orders",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (sectionTab == 0) FontWeight.Bold else FontWeight.Medium
                        )
                    )
                }
            )
            Tab(
                selected = sectionTab == 1,
                onClick = { sectionTab = 1 },
                text = {
                    Text(
                        "Bookings",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (sectionTab == 1) FontWeight.Bold else FontWeight.Medium
                        )
                    )
                }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Active", "Past").forEachIndexed { idx, label ->
                val sel = activeFilter == idx
                Surface(
                    onClick = { activeFilter = idx },
                    shape = RoundedCornerShape(QuickiRadius.pill),
                    color = if (sel) accent.primary else accent.surfaceSoft,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("orders_filter_${label.lowercase()}")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (sel) Color.White else accent.textPrimary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp)
                    )
                }
            }
        }

        if (sectionTab == 0) {
            when (ordersState) {
                is UiState.Loading -> ListLoadingSkeleton(3)
                is UiState.Error -> ErrorStateView(ordersState.message, onRetry)
                is UiState.Success -> {
                    val list = ordersState.data.filter { order ->
                        val st = safeEnum(order.status, OrderStatus.PLACED)
                        if (activeFilter == 0) st.active else !st.active
                    }
                    if (list.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.AutoMirrored.Filled.ReceiptLong,
                            title = if (activeFilter == 0) "No active orders" else "No past orders yet",
                            subtitle = "Your food and grocery orders will appear here with live tracking."
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 100.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(list, key = { it.id }) { order ->
                                val st = safeEnum(order.status, OrderStatus.PLACED)
                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(20.dp),
                                    border = BorderStroke(1.dp, accent.divider),
                                    shadowElevation = 1.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OrderListCard(
                                        order = order,
                                        status = st,
                                        onClick = { onOpenOrder(order.id) },
                                        onReorder = { onReorder(order) },
                                        onRate = { onRateOrder(order) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            when (bookingsState) {
                is UiState.Loading -> ListLoadingSkeleton(3)
                is UiState.Error -> ErrorStateView(bookingsState.message, onRetry)
                is UiState.Success -> {
                    val list = bookingsState.data.filter { booking ->
                        val st = safeEnum(booking.status, BookingStatus.REQUESTED)
                        if (activeFilter == 0) st.active else !st.active
                    }
                    if (list.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Filled.HomeRepairService,
                            title = if (activeFilter == 0) "No active bookings" else "No past bookings yet",
                            subtitle = "Book a verified home pro and track arrival right here."
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 100.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(list, key = { it.id }) { booking ->
                                val st = safeEnum(booking.status, BookingStatus.REQUESTED)
                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(20.dp),
                                    border = BorderStroke(1.dp, accent.divider),
                                    shadowElevation = 1.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    BookingListCard(
                                        booking = booking,
                                        status = st,
                                        onClick = { onOpenBooking(booking.id) },
                                        onRate = { onRateBooking(booking) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderListCard(
    order: Order,
    status: OrderStatus,
    onClick: () -> Unit,
    onReorder: () -> Unit,
    onRate: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    val statusColor = when (status) {
        OrderStatus.DELIVERED -> accent.success
        OrderStatus.CANCELLED -> accent.danger
        else -> accent.primary
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Text(order.storeName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = accent.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(formatTimestampShort(order.createdAt), style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
            }
            Spacer(Modifier.width(8.dp))
            Surface(color = statusColor.copy(alpha = 0.12f), shape = RoundedCornerShape(50)) {
                Text(status.label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = statusColor, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), maxLines = 1)
            }
        }
        Surface(color = accent.surfaceSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
                text = order.items.joinToString(" · ") { "${it.quantity}× ${it.name}" },
                style = MaterialTheme.typography.bodySmall,
                color = accent.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Total", style = MaterialTheme.typography.labelSmall, color = accent.textMuted)
                Text(formatRupees(order.total), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = accent.textPrimary)
            }
            if (status.active) {
                Button(onClick = onClick, shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = accent.primary), contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp)) {
                    Text("Track order", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(onClick = onReorder, shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = accent.primary), contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)) {
                    Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reorder", fontWeight = FontWeight.Bold)
                }
            }
        }
        if (status == OrderStatus.DELIVERED && !order.reviewed) {
            OutlinedButton(onClick = onRate, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, accent.divider), modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 9.dp)) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = OfferGold, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Rate this order", fontWeight = FontWeight.Bold, color = accent.textPrimary)
            }
        }
    }
}

@Composable
private fun BookingListCard(
    booking: Booking,
    status: BookingStatus,
    onClick: () -> Unit,
    onRate: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    val statusColor = when (status) {
        BookingStatus.COMPLETED -> accent.success
        BookingStatus.CANCELLED -> accent.danger
        else -> ServicesPrimary
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Text(booking.providerName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = accent.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("${booking.serviceTypeLabel} · ${booking.dateLabel}", style = MaterialTheme.typography.bodySmall, color = accent.textMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(booking.slot, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = ServicesPrimary)
            }
            Spacer(Modifier.width(8.dp))
            Surface(color = statusColor.copy(alpha = 0.12f), shape = RoundedCornerShape(50)) {
                Text(status.label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = statusColor, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), maxLines = 1)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Booking total", style = MaterialTheme.typography.labelSmall, color = accent.textMuted)
                Text(formatRupees(booking.total), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = accent.textPrimary)
            }
            if (status.active) {
                Button(onClick = onClick, shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = ServicesPrimary), contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)) {
                    Text("Track pro", fontWeight = FontWeight.Bold)
                }
            }
        }
        if (status == BookingStatus.COMPLETED && !booking.reviewed) {
            OutlinedButton(onClick = onRate, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, accent.divider), modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 9.dp)) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = OfferGold, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Rate this service", fontWeight = FontWeight.Bold, color = accent.textPrimary)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderTrackingScreen(
    order: Order?,
    demoMode: Boolean,
    nowMs: Long,
    onBack: () -> Unit,
    onCancelOrder: (Order) -> Unit,
    onRateOrder: (Order) -> Unit,
    onReorder: (Order) -> Unit,
    invoice: OrderInvoiceDto? = null,
    contacts: OrderContactsDto? = null,
    onLoadInvoice: ((String) -> Unit)? = null,
    onClearInvoice: (() -> Unit)? = null,
    onLoadContacts: ((String) -> Unit)? = null,
    onClearContacts: (() -> Unit)? = null,
    onRespondSubstitution: ((orderId: String, orderItemId: String, accept: Boolean) -> Unit)? = null,
    onRequestRefund: ((orderId: String, amountRupees: Long, reason: String) -> Unit)? = null
) {
    val accent = LocalQuickiAccent.current
    var showRefundDialog by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        TopBar(
            title = "Track Order",
            onBack = onBack,
            showBottomDivider = true
        )
        if (order == null) {
            ListLoadingSkeleton(3)
            return@Column
        }
        val status = safeEnum(order.status, OrderStatus.PLACED)
        val context = LocalContext.current
        var notifGranted by remember { mutableStateOf(QuickiNotificationHelper.hasNotificationPermission(context)) }
        val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            notifGranted = granted
            if (granted) {
                QuickiNotificationHelper.showOrderOrBookingNotification(
                    context = context,
                    title = "${order.storeName}: ${status.label}",
                    body = "Live status & rider notifications enabled for your order!",
                    notificationId = order.id.hashCode(),
                    deepLinkRoute = "order_track/${order.id}"
                )
            }
        }

        val nextInSec = if (demoMode && status.active && order.statusChangedAtMs > 0L) {
            ((QuickiViewModel.DEMO_STEP_INTERVAL_MS - (nowMs - order.statusChangedAtMs)) / 1000L).coerceIn(0L, 20L)
        } else null

        val mapProgress = when (status) {
            OrderStatus.PLACED -> 0.08f
            OrderStatus.ACCEPTED -> 0.28f
            OrderStatus.PREPARING -> 0.48f
            OrderStatus.PICKED_UP -> {
                val frac = if (order.statusChangedAtMs > 0L) {
                    ((nowMs - order.statusChangedAtMs).toFloat() / QuickiViewModel.DEMO_STEP_INTERVAL_MS.toFloat()).coerceIn(0f, 1f)
                } else 0.5f
                0.55f + frac * 0.40f
            }
            OrderStatus.DELIVERED -> 1.0f
            OrderStatus.CANCELLED -> 0.0f
        }
        val etaBadgeText = when (status) {
            OrderStatus.DELIVERED -> "Delivered at doorstep"
            OrderStatus.CANCELLED -> "Order Cancelled"
            OrderStatus.PICKED_UP -> "On the way • ${order.etaMinutes} min"
            else -> "${status.label} • ${order.etaMinutes} min"
        }
        val stepperLabels = listOf("Placed", "Preparing", "Out for\nDelivery", "Delivered")
        val stepperActiveIdx = when (status) {
            OrderStatus.PLACED, OrderStatus.ACCEPTED -> 0
            OrderStatus.PREPARING -> 1
            OrderStatus.PICKED_UP -> 2
            OrderStatus.DELIVERED -> 3
            OrderStatus.CANCELLED -> -1
        }
        val riderStatusText = when (status) {
            OrderStatus.PLACED -> "Assigning delivery partner"
            OrderStatus.ACCEPTED -> "Headed to ${order.storeName}"
            OrderStatus.PREPARING -> "Waiting at kitchen"
            OrderStatus.PICKED_UP -> "On the way"
            OrderStatus.DELIVERED -> "Delivered successfully"
            OrderStatus.CANCELLED -> "Cancelled"
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = QuickiSpacing.screenHorizontal, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Live open-source map with active route, pins, and moving rider
            item(key = "track_map") {
                val resolvedRiderName = order.riderName?.takeIf { it.isNotBlank() } ?: "Quiki Delivery Partner"
                LiveTrackingMapCard(
                    seedKey = "${order.storeId}_${order.id}",
                    originLabel = order.storeName,
                    destinationLabel = order.addressText.substringBefore(",").ifBlank { "Home" },
                    riderTitle = if (status == OrderStatus.PICKED_UP) resolvedRiderName else order.storeName,
                    progress = mapProgress,
                    etaLabel = etaBadgeText,
                    isCompleted = status == OrderStatus.DELIVERED,
                    isCancelled = status == OrderStatus.CANCELLED,
                    accentColor = accent.primary,
                    isOutForDelivery = status == OrderStatus.PICKED_UP,
                    originLat = order.pickupLat,
                    originLng = order.pickupLng,
                    destLat = order.dropLat,
                    destLng = order.dropLng,
                    liveRiderLat = order.riderLat,
                    liveRiderLng = order.riderLng
                )
            }

            // 2. Rider Card with avatar, online status dot, and Call button
            item(key = "track_rider_card") {
                val resolvedRiderName = order.riderName?.takeIf { it.isNotBlank() } ?: "Quiki Delivery Partner"
                val riderPhone = order.riderPhone?.trim().orEmpty()
                Surface(
                    shape = RoundedCornerShape(QuickiRadius.card),
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 8.dp,
                            shape = RoundedCornerShape(QuickiRadius.card),
                            ambientColor = accent.shadowColor,
                            spotColor = accent.shadowColor
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = accent.tint,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = "Delivery partner",
                                    tint = accent.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = resolvedRiderName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent.textPrimary
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (status == OrderStatus.CANCELLED) accent.danger else accent.success)
                                )
                                Text(
                                    text = riderStatusText,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = if (status == OrderStatus.CANCELLED) accent.danger else accent.success
                                )
                            }
                        }
                        if (riderPhone.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable {
                                        runCatching {
                                            val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$riderPhone"))
                                            context.startActivity(dial)
                                        }
                                    }
                                    .testTag("track_call_rider"),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = accent.surfaceSoft,
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Call,
                                            contentDescription = "Call rider",
                                            tint = accent.textPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. "Arriving in X min" hero strip + Delivery OTP
            item(key = "track_eta_and_otp") {
                Surface(
                    shape = RoundedCornerShape(QuickiRadius.card),
                    color = if (status == OrderStatus.CANCELLED) accent.danger.copy(alpha = 0.08f) else accent.tint,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when (status) {
                                        OrderStatus.DELIVERED -> "Order Delivered"
                                        OrderStatus.CANCELLED -> "Order Cancelled"
                                        else -> "Arriving in"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = if (status == OrderStatus.CANCELLED) accent.danger else accent.textMuted
                                )
                                Text(
                                    text = when (status) {
                                        OrderStatus.DELIVERED -> "Enjoy your meal!"
                                        OrderStatus.CANCELLED -> "Stock restored"
                                        else -> "${order.etaMinutes} min"
                                    },
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 26.sp
                                    ),
                                    color = if (status == OrderStatus.CANCELLED) accent.danger else accent.textPrimary
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.White,
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (status == OrderStatus.CANCELLED) Icons.Filled.Cancel else Icons.Filled.DeliveryDining,
                                        contentDescription = null,
                                        tint = if (status == OrderStatus.CANCELLED) accent.danger else accent.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }

                        if (status.active && (order.distanceKm != null || order.speedKmh != null)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                order.distanceKm?.takeIf { it.isFinite() && it >= 0.0 }?.let { dist ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White.copy(alpha = 0.92f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Filled.NearMe, contentDescription = null, tint = accent.primary, modifier = Modifier.size(15.dp))
                                            Column {
                                                Text("Distance", style = MaterialTheme.typography.labelSmall, color = accent.textMuted)
                                                Text(
                                                    text = String.format(java.util.Locale.US, "%.2f km", dist),
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = accent.textPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                                order.speedKmh?.takeIf { it.isFinite() && it >= 0.0 }?.let { spd ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White.copy(alpha = 0.92f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Filled.Speed, contentDescription = null, tint = accent.success, modifier = Modifier.size(15.dp))
                                            Column {
                                                Text("Rider Speed", style = MaterialTheme.typography.labelSmall, color = accent.textMuted)
                                                Text(
                                                    text = String.format(java.util.Locale.US, "%.0f km/h", spd),
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = accent.textPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White.copy(alpha = 0.92f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Filled.Schedule, contentDescription = null, tint = accent.primary, modifier = Modifier.size(15.dp))
                                        Column {
                                            Text("Live ETA", style = MaterialTheme.typography.labelSmall, color = accent.textMuted)
                                            Text(
                                                text = "${order.etaMinutes} min",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = accent.textPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (status.active) {
                            val hasValidOtp = order.deliveryOtp.isNotBlank() && order.deliveryOtp != "0000"
                            Surface(
                                shape = RoundedCornerShape(QuickiRadius.input),
                                color = Color.White,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Filled.Key, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                                        Column {
                                            Text("Delivery OTP", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = accent.textPrimary)
                                            Text(
                                                if (hasValidOtp) "Share with rider at doorstep" else "Syncing secure handover code…",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = accent.textMuted
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = accent.tint
                                    ) {
                                        Text(
                                            text = if (hasValidOtp) order.deliveryOtp.toCharArray().joinToString(" ") else "— — — —",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 1.sp,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = accent.primary,
                                            modifier = Modifier
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                                .testTag("order_delivery_otp")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Horizontal StatusStepper matching IMAGE 2
            if (status != OrderStatus.CANCELLED) {
                item(key = "track_stepper") {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(QuickiRadius.card),
                        border = BorderStroke(1.dp, accent.divider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        StatusStepper(
                            steps = stepperLabels,
                            activeIndex = stepperActiveIdx,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp)
                        )
                    }
                }
            }

            // Notification permission quick prompt on Android 13+
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted && status.active) {
                item(key = "track_notif_prompt") {
                    Surface(
                        shape = RoundedCornerShape(QuickiRadius.input),
                        color = accent.surfaceSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = accent.primary)
                                Column {
                                    Text(stringResource(R.string.notif_perm_title), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                    Text("Get push alerts when rider arrives.", style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                shape = RoundedCornerShape(QuickiRadius.pill),
                                colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                                modifier = Modifier.testTag("order_enable_notif_button")
                            ) {
                                Text(stringResource(R.string.notif_perm_allow))
                            }
                        }
                    }
                }
            }

            // 4b. Pending grocery substitutions
            val pendingSubs = (order.items.mapNotNull { it.substitution } + order.substitutions)
                .distinctBy { it.orderItemId.ifBlank { it.id } }
                .filter { it.status.equals("PENDING", true) }
            if (pendingSubs.isNotEmpty() && onRespondSubstitution != null) {
                items(pendingSubs, key = { "sub_${it.orderItemId.ifBlank { it.id }}" }) { sub ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
                        border = BorderStroke(1.dp, OfferGold.copy(alpha = 0.5f)),
                        elevation = CardDefaults.cardElevation(0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = Color(0xFF9A6700))
                                Text("Item Substitution Suggested", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            }
                            Text(
                                text = "${sub.originalName} is out of stock. Replace with ${sub.suggestedName} (${formatRupees(sub.suggestedPrice)})?",
                                style = MaterialTheme.typography.bodySmall,
                                color = accent.textPrimary
                            )
                            sub.reason?.takeIf { it.isNotBlank() }?.let {
                                Text(it, style = MaterialTheme.typography.labelSmall, color = accent.textMuted)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onRespondSubstitution(order.id, sub.orderItemId.ifBlank { sub.id }, false) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).testTag("sub_decline_${sub.orderItemId}")
                                ) { Text("Decline", color = accent.danger) }
                                Button(
                                    onClick = { onRespondSubstitution(order.id, sub.orderItemId.ifBlank { sub.id }, true) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = GroceryPrimary),
                                    modifier = Modifier.weight(1f).testTag("sub_accept_${sub.orderItemId}")
                                ) { Text("Accept") }
                            }
                        }
                    }
                }
            }

            // 5. Items & Bill summary
            item(key = "track_bill") {
                Surface(
                    shape = RoundedCornerShape(QuickiRadius.card),
                    color = accent.surfaceSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = order.storeName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = accent.textPrimary
                        )
                        order.items.forEach { line ->
                            BillRow(
                                "${line.quantity}× ${line.name}",
                                formatRupees((line.unitPrice + line.addOnTotal) * line.quantity)
                            )
                        }
                        HorizontalDivider(color = accent.divider)
                        BillSummary(
                            itemTotal = order.subtotal.takeIf { it > 0L }?.toInt()
                                ?: (order.total - order.deliveryFee - order.platformFee + order.discount).coerceAtLeast(0L).toInt(),
                            deliveryFee = order.deliveryFee.toInt(),
                            platformFee = order.platformFee.toInt(),
                            grandTotal = order.total.toInt(),
                            couponDiscount = order.discount.toInt(),
                            coinDiscount = order.coinDiscount.toInt(),
                            packingFee = order.packingFee.toInt(),
                            taxAmount = order.taxAmount.toInt(),
                            tipAmount = order.tipAmount.toInt()
                        )
                        Text(
                            text = "Deliver to: ${order.addressText}",
                            style = MaterialTheme.typography.bodySmall,
                            color = accent.textMuted
                        )
                    }
                }
            }

            // 5b. Invoice, Masked Contacts & Refund shortcuts
            if (onLoadInvoice != null || onLoadContacts != null || onRequestRefund != null) {
                item(key = "track_utilities") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onLoadInvoice != null) {
                            OutlinedButton(
                                onClick = { onLoadInvoice(order.id) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("order_invoice_btn")
                            ) {
                                Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Invoice", maxLines = 1)
                            }
                        }
                        if (onLoadContacts != null) {
                            OutlinedButton(
                                onClick = { onLoadContacts(order.id) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("order_contacts_btn")
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Contacts", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // 6. Contextual Action Buttons
            item(key = "track_actions") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (status == OrderStatus.PLACED) {
                        SecondaryButton(
                            text = "Cancel Order",
                            strokeColor = accent.danger,
                            textColor = accent.danger,
                            onClick = { onCancelOrder(order) },
                            testTag = "cancel_order_button"
                        )
                    } else if (status == OrderStatus.DELIVERED) {
                        PrimaryButton(
                            text = "Reorder",
                            onClick = { onReorder(order) },
                            testTag = "track_reorder_button"
                        )
                        if (!order.reviewed) {
                            SecondaryButton(
                                text = "Rate Order",
                                onClick = { onRateOrder(order) },
                                testTag = "track_rate_button"
                            )
                        }
                        if (onRequestRefund != null) {
                            OutlinedButton(
                                onClick = { showRefundDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, accent.border),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("order_request_refund_btn")
                            ) {
                                Text("Request Refund", color = accent.textPrimary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    if (invoice != null) {
        ModalBottomSheet(
            onDismissRequest = { onClearInvoice?.invoke() },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Order Invoice", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                Text("${invoice.invoiceNo.ifBlank { invoice.orderId.take(10) }} • ${invoice.storeName}", style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                if (invoice.addressText.isNotBlank()) {
                    Text("Delivered to: ${invoice.addressText}", style = MaterialTheme.typography.labelSmall, color = accent.textMuted)
                }
                if (invoice.paymentMethod.isNotBlank()) {
                    Text("Payment: ${invoice.paymentMethod} (${invoice.paymentStatus})", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = accent.textPrimary)
                }
                HorizontalDivider(color = accent.divider)
                invoice.lineItems.forEach { item ->
                    BillRow("${item.quantity}× ${item.name}", formatRupees((item.unitPrice + item.addOnTotal) * item.quantity))
                }
                HorizontalDivider(color = accent.divider)
                BillRow("Subtotal", formatRupees(invoice.subtotal))
                if (invoice.packingFee > 0L) BillRow("Packing Fee", formatRupees(invoice.packingFee))
                BillRow("Delivery Fee", formatRupees(invoice.deliveryFee))
                BillRow("Platform Fee", formatRupees(invoice.platformFee))
                if (invoice.taxAmount > 0L) BillRow("Taxes & GST", formatRupees(invoice.taxAmount))
                if (invoice.tipAmount > 0L) BillRow("Rider Tip", formatRupees(invoice.tipAmount))
                if (invoice.discount > 0L) BillRow("Discount", "−${formatRupees(invoice.discount)}")
                if (invoice.coinDiscount > 0L) BillRow("Coins Redeemed", "−${formatRupees(invoice.coinDiscount)}")
                HorizontalDivider(color = accent.divider)
                BillRow("Total (${invoice.paymentStatus})", formatRupees(invoice.total), bold = true)
                Spacer(Modifier.height(8.dp))
                PrimaryButton(text = "Close", onClick = { onClearInvoice?.invoke() })
            }
        }
    }

    if (contacts != null) {
        AlertDialog(
            onDismissRequest = { onClearContacts?.invoke() },
            title = { Text("Masked Order Contacts") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    contacts.riderPhoneMasked?.takeIf { it.isNotBlank() }?.let {
                        Text("Rider (${contacts.riderName ?: "Partner"}): $it", style = MaterialTheme.typography.bodyMedium)
                    }
                    contacts.storePhoneMasked?.takeIf { it.isNotBlank() }?.let {
                        Text("Store (${contacts.storeName ?: "Outlet"}): $it", style = MaterialTheme.typography.bodyMedium)
                    }
                    contacts.supportPhone?.takeIf { it.isNotBlank() }?.let {
                        Text("Support: $it", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    }
                    if (contacts.riderPhoneMasked.isNullOrBlank() && contacts.storePhoneMasked.isNullOrBlank() && contacts.supportPhone.isNullOrBlank()) {
                        Text("No masked contacts available right now.", style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { onClearContacts?.invoke() }) { Text("Done") }
            }
        )
    }

    if (showRefundDialog && onRequestRefund != null && order != null) {
        var reason by remember { mutableStateOf("") }
        var amountText by remember { mutableStateOf(order.total.toString()) }
        AlertDialog(
            onDismissRequest = { showRefundDialog = false },
            title = { Text("Request Refund") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Amount (₹, max ${order.total})") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it.take(300) },
                        label = { Text("Reason for refund") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("refund_reason_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.toLongOrNull()?.coerceIn(1L, order.total.coerceAtLeast(1L)) ?: order.total
                        onRequestRefund(order.id, amt, reason.trim())
                        showRefundDialog = false
                    },
                    enabled = reason.trim().length >= 5,
                    modifier = Modifier.testTag("refund_submit_btn")
                ) { Text("Submit") }
            },
            dismissButton = {
                TextButton(onClick = { showRefundDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingTrackingScreen(
    booking: Booking?,
    demoMode: Boolean,
    nowMs: Long,
    onBack: () -> Unit,
    onCancelBooking: (Booking) -> Unit,
    onRateBooking: (Booking) -> Unit,
    warrantyClaims: List<WarrantyClaimDto> = emptyList(),
    onReschedule: ((bookingId: String, dateKey: String, slotLabel: String, onSuccess: () -> Unit) -> Unit)? = null,
    onRespondExtra: ((bookingId: String, extraId: String, approve: Boolean) -> Unit)? = null,
    onLoadWarrantyClaims: ((bookingId: String) -> Unit)? = null,
    onSubmitWarrantyClaim: ((bookingId: String, reason: String, description: String?, onSuccess: () -> Unit) -> Unit)? = null
) {
    val accent = LocalQuickiAccent.current
    var showRescheduleDialog by remember { mutableStateOf(false) }
    var showWarrantyDialog by remember { mutableStateOf(false) }
    LaunchedEffect(booking?.id) {
        val bid = booking?.id
        if (!bid.isNullOrBlank()) {
            onLoadWarrantyClaims?.invoke(bid)
        }
    }
    Column(modifier = Modifier.fillMaxSize().background(accent.background)) {
        TopBar(title = "Booking Details", onBack = onBack, showBottomDivider = true)
        if (booking == null) {
            ListLoadingSkeleton(3)
            return@Column
        }
        val status = safeEnum(booking.status, BookingStatus.REQUESTED)
        val steps = listOf(
            BookingStatus.REQUESTED to "Booking request sent to pro",
            BookingStatus.CONFIRMED to "Slot confirmed & locked",
            BookingStatus.IN_PROGRESS to "Service in progress",
            BookingStatus.COMPLETED to "Service completed"
        )
        val nextInSec = if (demoMode && status.active && booking.statusChangedAtMs > 0L) {
            ((QuickiViewModel.DEMO_STEP_INTERVAL_MS - (nowMs - booking.statusChangedAtMs)) / 1000L).coerceIn(0L, 20L)
        } else null

        val bookingMapProgress = when (status) {
            BookingStatus.REQUESTED -> 0.08f
            BookingStatus.CONFIRMED -> 0.40f
            BookingStatus.IN_PROGRESS -> 0.85f
            BookingStatus.COMPLETED -> 1.0f
            BookingStatus.CANCELLED -> 0.0f
        }
        val bookingEtaBadge = when (status) {
            BookingStatus.COMPLETED -> "Service Completed"
            BookingStatus.CANCELLED -> "Booking Cancelled"
            BookingStatus.IN_PROGRESS -> "${booking.providerName} at your location"
            else -> "${status.label} • ${booking.slot}"
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LiveTrackingMapCard(
                    seedKey = "${booking.providerId}_${booking.id}",
                    originLabel = booking.providerName,
                    destinationLabel = booking.addressText.substringBefore(",").ifBlank { "Service Address" },
                    riderTitle = "${booking.providerName} (${booking.serviceTypeLabel})",
                    progress = bookingMapProgress,
                    etaLabel = bookingEtaBadge,
                    isCompleted = status == BookingStatus.COMPLETED,
                    isCancelled = status == BookingStatus.CANCELLED,
                    accentColor = GroceryPrimary,
                    isOutForDelivery = status == BookingStatus.IN_PROGRESS,
                    originLat = booking.providerLat,
                    originLng = booking.providerLng,
                    destLat = booking.dropLat,
                    destLng = booking.dropLng,
                    liveRiderLat = booking.providerLat,
                    liveRiderLng = booking.providerLng
                )
            }
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, accent.border),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(status.label, style = MaterialTheme.typography.headlineSmall, color = if (status == BookingStatus.CANCELLED) accent.error else GroceryPrimary)
                        Text("${booking.serviceTypeLabel} • ${booking.dateLabel} at ${booking.slot}", style = MaterialTheme.typography.bodyMedium)
                        Text("Address: ${booking.addressText}", style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                        if (status.active) {
                            Surface(color = accent.offerTint, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Start Service OTP", style = MaterialTheme.typography.labelLarge, color = accent.offerText)
                                    Text(booking.otp, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = accent.offerText)
                                }
                            }
                        }
                    }
                }
            }

            if (status != BookingStatus.CANCELLED) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, accent.border),
                        elevation = CardDefaults.cardElevation(0.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Booking Timeline", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Spacer(Modifier.height(10.dp))
                            steps.forEachIndexed { idx, (st, desc) ->
                                val reached = status.stepIndex >= st.stepIndex
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(
                                            modifier = Modifier.size(20.dp).clip(CircleShape)
                                                .background(if (reached) GroceryPrimary else accent.border)
                                        )
                                        if (idx < steps.lastIndex) {
                                            Box(
                                                modifier = Modifier.width(2.dp).height(26.dp)
                                                    .background(if (status.stepIndex > st.stepIndex) GroceryPrimary else accent.border)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.padding(bottom = 12.dp)) {
                                        Text(st.label, style = MaterialTheme.typography.labelLarge, color = if (reached) accent.textPrimary else accent.textMuted)
                                        Text(desc, style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, accent.border),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BillRow("Base Service", formatRupees(booking.estimatedPrice))
                        BillRow("Visiting Fee", formatRupees(booking.visitingFee))
                        BillRow("Platform Fee", formatRupees(booking.platformFee))
                        HorizontalDivider(color = accent.border)
                        BillRow("Total Payable", formatRupees(booking.total), bold = true)
                    }
                }
            }

            val pendingExtras = booking.extras.filter { it.status.equals("PENDING", true) }
            if (pendingExtras.isNotEmpty() && onRespondExtra != null) {
                items(pendingExtras, key = { "extra_${it.id}" }) { extra ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
                        border = BorderStroke(1.dp, OfferGold.copy(alpha = 0.5f)),
                        elevation = CardDefaults.cardElevation(0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Build, contentDescription = null, tint = Color(0xFF9A6700))
                                Text("Additional Work Quote • ${formatRupees(extra.amount)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            }
                            Text(extra.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            extra.description?.takeIf { it.isNotBlank() }?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onRespondExtra(booking.id, extra.id, false) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).testTag("extra_reject_${extra.id}")
                                ) { Text("Decline", color = accent.error) }
                                Button(
                                    onClick = { onRespondExtra(booking.id, extra.id, true) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = GroceryPrimary),
                                    modifier = Modifier.weight(1f).testTag("extra_approve_${extra.id}")
                                ) { Text("Approve") }
                            }
                        }
                    }
                }
            }

            if (warrantyClaims.isNotEmpty()) {
                item(key = "warranty_claims_card") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, accent.border),
                        elevation = CardDefaults.cardElevation(0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = GroceryPrimary, modifier = Modifier.size(18.dp))
                                Text("Warranty Claims", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            }
                            warrantyClaims.forEach { claim ->
                                Surface(color = Color(0xFFF6F7F9), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(claim.reason, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                            claim.description?.takeIf { it.isNotBlank() }?.let {
                                                Text(it, style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                                            }
                                        }
                                        Text(claim.status.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = GroceryPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (status == BookingStatus.REQUESTED || status == BookingStatus.CONFIRMED) {
                        if (onReschedule != null) {
                            OutlinedButton(
                                onClick = { showRescheduleDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, GroceryPrimary),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("reschedule_booking_button")
                            ) {
                                Icon(Icons.Filled.Schedule, contentDescription = null, tint = GroceryPrimary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Reschedule Slot", color = GroceryPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = { onCancelBooking(booking) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, accent.error),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("cancel_booking_button")
                        ) {
                            Text("Cancel Booking & Release Slot", color = accent.error, fontWeight = FontWeight.Bold)
                        }
                    } else if (status == BookingStatus.COMPLETED) {
                        if (!booking.reviewed) {
                            Button(
                                onClick = { onRateBooking(booking) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = GroceryPrimary),
                                modifier = Modifier.fillMaxWidth().height(50.dp)
                            ) {
                                Text("Rate & Review ${booking.providerName}")
                            }
                        }
                        if (onSubmitWarrantyClaim != null) {
                            OutlinedButton(
                                onClick = { showWarrantyDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, accent.border),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("warranty_claim_button")
                            ) {
                                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = GroceryPrimary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("File Warranty Claim", color = accent.textPrimary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRescheduleDialog && onReschedule != null && booking != null) {
        val dateOptions = remember {
            val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val labelFmt = SimpleDateFormat("EEE, d MMM", Locale.US)
            (0..6).map { offset ->
                val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }
                keyFmt.format(cal.time) to if (offset == 0) "Today" else labelFmt.format(cal.time)
            }
        }
        var pickedDateKey by remember { mutableStateOf(dateOptions.first().first) }
        var pickedSlot by remember { mutableStateOf(booking.slot.ifBlank { DEFAULT_SERVICE_SLOTS.first() }) }
        AlertDialog(
            onDismissRequest = { showRescheduleDialog = false },
            title = { Text("Reschedule Booking") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Select Date", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(dateOptions) { (key, label) ->
                            FilterChip(
                                selected = pickedDateKey == key,
                                onClick = { pickedDateKey = key },
                                label = { Text(label) }
                            )
                        }
                    }
                    Text("Select Time Slot", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(DEFAULT_SERVICE_SLOTS) { slot ->
                            FilterChip(
                                selected = pickedSlot == slot,
                                onClick = { pickedSlot = slot },
                                label = { Text(slot) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReschedule(booking.id, pickedDateKey, pickedSlot) {
                            showRescheduleDialog = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_reschedule_btn")
                ) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { showRescheduleDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showWarrantyDialog && onSubmitWarrantyClaim != null && booking != null) {
        var reason by remember { mutableStateOf("") }
        var details by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showWarrantyDialog = false },
            title = { Text("File Warranty Claim") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it.take(120) },
                        label = { Text("Issue summary") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("warranty_reason_input")
                    )
                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it.take(400) },
                        label = { Text("Details (optional)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitWarrantyClaim(booking.id, reason.trim(), details.trim().ifBlank { null }) {
                            showWarrantyDialog = false
                        }
                    },
                    enabled = reason.trim().length >= 3,
                    modifier = Modifier.testTag("submit_warranty_btn")
                ) { Text("Submit") }
            },
            dismissButton = {
                TextButton(onClick = { showWarrantyDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun ReviewScreen(
    targetName: String,
    targetTypeLabel: String,
    onBack: () -> Unit,
    onSubmit: (rating: Int, comment: String) -> Unit
) {
    val accent = LocalQuickiAccent.current
    var rating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(accent.background)) {
        TopBar(title = "Rate & Review", onBack = onBack, showBottomDivider = true)
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, accent.border),
                elevation = CardDefaults.cardElevation(0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("How was $targetName?", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { star ->
                            IconButton(
                                onClick = { rating = star },
                                modifier = Modifier.testTag("star_$star")
                            ) {
                                Icon(
                                    imageVector = if (star <= rating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                    contentDescription = "$star stars",
                                    tint = if (star <= rating) OfferGold else accent.textMuted,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = when (rating) {
                            5 -> "Loved it!"
                            4 -> "Really good"
                            3 -> "Decent"
                            2 -> "Could be better"
                            else -> "Needs improvement"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = accent.textMuted
                    )
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it.take(500) },
                        label = { Text("Share your feedback (optional)") },
                        minLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("review_comment_input")
                    )
                }
            }

            Button(
                onClick = { onSubmit(rating, comment) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("submit_review_button")
            ) {
                Text("Submit Review", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}
