package com.example.ui.screens

import android.Manifest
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.QuickiNotificationHelper
import com.example.core.formatRupees
import com.example.core.formatTimestampShort
import com.example.core.safeEnum
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ListLoadingSkeleton
import com.example.ui.components.LiveTrackingMapCard
import com.example.ui.components.QuickiTopBar
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.OfferGold
import com.example.ui.theme.GroceryPrimary
import com.example.ui.viewmodel.QuickiViewModel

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

    Column(modifier = Modifier.fillMaxSize().background(accent.background)) {
        Surface(color = Color.White) {
            Column {
                Text(
                    text = "My Orders & Bookings",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                )
                SecondaryTabRow(
                    selectedTabIndex = sectionTab,
                    containerColor = Color.White,
                    contentColor = accent.primary,
                    indicator = {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(sectionTab, matchContentSize = false),
                            color = accent.primary
                        )
                    }
                ) {
                    Tab(selected = sectionTab == 0, onClick = { sectionTab = 0 }, text = { Text("Orders") })
                    Tab(selected = sectionTab == 1, onClick = { sectionTab = 1 }, text = { Text("Service Bookings") })
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Active", "Past").forEachIndexed { idx, label ->
                val sel = activeFilter == idx
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (sel) accent.primary else Color.White,
                    border = BorderStroke(1.dp, if (sel) accent.primary else accent.border),
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable { activeFilter = idx }
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (sel) Color.White else accent.textPrimary,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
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
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(list, key = { it.id }) { order ->
                                val st = safeEnum(order.status, OrderStatus.PLACED)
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
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(list, key = { it.id }) { booking ->
                                val st = safeEnum(booking.status, BookingStatus.REQUESTED)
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
        OrderStatus.DELIVERED -> Color(0xFF0B7A43)
        OrderStatus.CANCELLED -> accent.error
        else -> accent.primary
    }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, accent.border),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(order.storeName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(formatTimestampShort(order.createdAt), style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                }
                Surface(color = statusColor.copy(alpha = 0.12f), shape = RoundedCornerShape(50)) {
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = order.items.joinToString(" • ") { "${it.quantity}× ${it.name}" },
                style = MaterialTheme.typography.bodySmall,
                color = accent.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(formatRupees(order.total), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (status == OrderStatus.DELIVERED && !order.reviewed) {
                        OutlinedButton(onClick = onRate, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = OfferGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Rate", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    if (!status.active) {
                        Button(
                            onClick = onReorder,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reorder", style = MaterialTheme.typography.labelMedium)
                        }
                    } else {
                        Button(
                            onClick = onClick,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Track Live", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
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
        BookingStatus.COMPLETED -> Color(0xFF0B7A43)
        BookingStatus.CANCELLED -> accent.error
        else -> GroceryPrimary
    }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, accent.border),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(booking.providerName, style = MaterialTheme.typography.titleMedium)
                    Text("${booking.serviceTypeLabel} • ${booking.dateLabel} at ${booking.slot}", style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                }
                Surface(color = statusColor.copy(alpha = 0.12f), shape = RoundedCornerShape(50)) {
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(formatRupees(booking.total), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                if (status == BookingStatus.COMPLETED && !booking.reviewed) {
                    OutlinedButton(onClick = onRate, shape = RoundedCornerShape(10.dp)) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = OfferGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Rate Service")
                    }
                } else if (status.active) {
                    Button(
                        onClick = onClick,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GroceryPrimary)
                    ) {
                        Text("Track Pro")
                    }
                }
            }
        }
    }
}

@Composable
fun OrderTrackingScreen(
    order: Order?,
    demoMode: Boolean,
    nowMs: Long,
    onBack: () -> Unit,
    onCancelOrder: (Order) -> Unit,
    onRateOrder: (Order) -> Unit,
    onReorder: (Order) -> Unit
) {
    val accent = LocalQuickiAccent.current
    Column(modifier = Modifier.fillMaxSize().background(accent.background)) {
        QuickiTopBar(
            title = "Live Order Tracking",
            subtitle = order?.storeName ?: "Order",
            onBack = onBack
        )
        if (order == null) {
            ListLoadingSkeleton(3)
            return@Column
        }
        val status = safeEnum(order.status, OrderStatus.PLACED)
        val steps = listOf(
            OrderStatus.PLACED to "Order placed & sent to kitchen",
            OrderStatus.ACCEPTED to "Accepted by ${order.storeName}",
            OrderStatus.PREPARING to "Being freshly packed",
            OrderStatus.PICKED_UP to "Delivery partner on the way",
            OrderStatus.DELIVERED to "Delivered to your doorstep"
        )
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
            OrderStatus.PLACED -> 0.05f
            OrderStatus.ACCEPTED -> 0.25f
            OrderStatus.PREPARING -> 0.45f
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
            OrderStatus.PICKED_UP -> "Rider en route • ${order.etaMinutes} min"
            else -> "${status.label} • ETA ${order.etaMinutes} min"
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Free Open-Source OpenStreetMap + CartoDB Voyager Live Tracking Map
            item {
                LiveTrackingMapCard(
                    seedKey = "${order.storeId}_${order.id}",
                    originLabel = order.storeName,
                    destinationLabel = order.addressText.substringBefore(",").ifBlank { "Home" },
                    riderTitle = if (status == OrderStatus.PICKED_UP) "Quicki Delivery Partner" else order.storeName,
                    progress = mapProgress,
                    etaLabel = etaBadgeText,
                    isCompleted = status == OrderStatus.DELIVERED,
                    isCancelled = status == OrderStatus.CANCELLED,
                    accentColor = accent.primary
                )
            }

            // Notification permission quick prompt on Android 13+ when not yet granted
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted && status.active) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = accent.tint,
                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.25f)),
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
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                                modifier = Modifier.testTag("order_enable_notif_button")
                            ) {
                                Text(stringResource(R.string.notif_perm_allow))
                            }
                        }
                    }
                }
            }

            // Hero Status + OTP
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, accent.border),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = if (status == OrderStatus.CANCELLED) accent.error.copy(alpha = 0.12f) else accent.tint,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (status == OrderStatus.CANCELLED) Icons.Filled.Cancel else Icons.Filled.DeliveryDining,
                                        contentDescription = null,
                                        tint = if (status == OrderStatus.CANCELLED) accent.error else accent.primary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(status.label, style = MaterialTheme.typography.headlineSmall)
                                Text(
                                    text = when (status) {
                                        OrderStatus.DELIVERED -> "Hope you enjoyed your order!"
                                        OrderStatus.CANCELLED -> "Order cancelled & stock restored"
                                        else -> "Estimated arrival: ${order.etaMinutes} min"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = accent.textMuted
                                )
                            }
                        }
                        if (nextInSec != null) {
                            Spacer(Modifier.height(10.dp))
                            Surface(color = accent.tint, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Demo mode: next status update in ${nextInSec}s",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                        if (status.active) {
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = accent.offerTint,
                                border = BorderStroke(1.dp, OfferGold.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Filled.Key, contentDescription = null, tint = accent.offerText)
                                        Column {
                                            Text("Delivery OTP", style = MaterialTheme.typography.labelMedium, color = accent.offerText)
                                            Text("Share with rider at doorstep", style = MaterialTheme.typography.bodySmall, color = accent.offerText.copy(alpha = 0.8f))
                                        }
                                    }
                                    Text(
                                        text = order.deliveryOtp,
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = accent.offerText,
                                        modifier = Modifier.testTag("order_delivery_otp")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Timeline
            if (status != OrderStatus.CANCELLED) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, accent.border),
                        elevation = CardDefaults.cardElevation(0.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Order Timeline", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Spacer(Modifier.height(12.dp))
                            steps.forEachIndexed { idx, (stepStatus, desc) ->
                                val reached = status.stepIndex >= stepStatus.stepIndex
                                val isLast = idx == steps.lastIndex
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(if (reached) accent.primary else accent.border),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (reached) {
                                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        if (!isLast) {
                                            Box(
                                                modifier = Modifier
                                                    .width(2.dp)
                                                    .height(28.dp)
                                                    .background(if (status.stepIndex > stepStatus.stepIndex) accent.primary else accent.border)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.padding(bottom = if (isLast) 0.dp else 14.dp)) {
                                        Text(
                                            text = stepStatus.label,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (reached) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (reached) accent.textPrimary else accent.textMuted
                                        )
                                        Text(desc, style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Items & Bill
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, accent.border),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Items & Bill", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        order.items.forEach { line ->
                            BillRow("${line.quantity}× ${line.name}", formatRupees((line.unitPrice + line.addOnTotal) * line.quantity))
                        }
                        HorizontalDivider(color = accent.border, modifier = Modifier.padding(vertical = 4.dp))
                        BillRow("Delivery Fee", if (order.deliveryFee == 0L) "FREE" else formatRupees(order.deliveryFee))
                        BillRow("Platform Fee", formatRupees(order.platformFee))
                        if (order.discount > 0L) BillRow("Discount", "-${formatRupees(order.discount)}", valueColor = Color(0xFF0B7A43))
                        BillRow("Total (${order.paymentMethod.replace("_", " ")})", formatRupees(order.total), bold = true)
                        Text("Deliver to: ${order.addressText}", style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                    }
                }
            }

            // Actions
            item {
                if (status == OrderStatus.PLACED) {
                    OutlinedButton(
                        onClick = { onCancelOrder(order) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accent.error),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("cancel_order_button")
                    ) {
                        Text("Cancel Order & Restore Stock", color = accent.error, fontWeight = FontWeight.Bold)
                    }
                } else if (status == OrderStatus.DELIVERED) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        if (!order.reviewed) {
                            OutlinedButton(
                                onClick = { onRateOrder(order) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(50.dp)
                            ) {
                                Text("Rate Order")
                            }
                        }
                        Button(
                            onClick = { onReorder(order) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                            modifier = Modifier.weight(1f).height(50.dp)
                        ) {
                            Text("Reorder")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BookingTrackingScreen(
    booking: Booking?,
    demoMode: Boolean,
    nowMs: Long,
    onBack: () -> Unit,
    onCancelBooking: (Booking) -> Unit,
    onRateBooking: (Booking) -> Unit
) {
    val accent = LocalQuickiAccent.current
    Column(modifier = Modifier.fillMaxSize().background(accent.background)) {
        QuickiTopBar(title = "Booking Details", subtitle = booking?.providerName ?: "Service", onBack = onBack)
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
                    accentColor = GroceryPrimary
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
                        if (nextInSec != null) {
                            Surface(color = GroceryPrimary.copy(alpha = 0.1f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Demo mode: next booking status in ${nextInSec}s",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GroceryPrimary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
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

            item {
                if (status == BookingStatus.REQUESTED || status == BookingStatus.CONFIRMED) {
                    OutlinedButton(
                        onClick = { onCancelBooking(booking) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accent.error),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("cancel_booking_button")
                    ) {
                        Text("Cancel Booking & Release Slot", color = accent.error, fontWeight = FontWeight.Bold)
                    }
                } else if (status == BookingStatus.COMPLETED && !booking.reviewed) {
                    Button(
                        onClick = { onRateBooking(booking) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GroceryPrimary),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("Rate & Review ${booking.providerName}")
                    }
                }
            }
        }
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
        QuickiTopBar(title = "Rate & Review", subtitle = targetTypeLabel, onBack = onBack)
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
