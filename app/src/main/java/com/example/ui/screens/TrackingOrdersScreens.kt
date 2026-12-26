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
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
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
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import com.example.data.model.BookingInvoiceDto
import com.example.data.model.OrderInvoiceDto
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.UiState
import com.example.data.model.Vertical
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
    onRetry: () -> Unit,
    isRefreshing: Boolean = false
) {
    val accent = LocalQuickiAccent.current
    var sectionTab by remember { mutableIntStateOf(0) } // 0 = Orders, 1 = Bookings
    var activeFilter by remember { mutableIntStateOf(0) } // 0 = Active, 1 = Past

    val allOrders = (ordersState as? UiState.Success)?.data.orEmpty()
    val allBookings = (bookingsState as? UiState.Success)?.data.orEmpty()
    val activeOrdersCount = remember(allOrders) {
        allOrders.count { safeEnum(it.status, OrderStatus.PLACED).active }
    }
    val pastOrdersCount = remember(allOrders, activeOrdersCount) {
        (allOrders.size - activeOrdersCount).coerceAtLeast(0)
    }
    val activeBookingsCount = remember(allBookings) {
        allBookings.count { safeEnum(it.status, BookingStatus.REQUESTED).active }
    }
    val pastBookingsCount = remember(allBookings, activeBookingsCount) {
        (allBookings.size - activeBookingsCount).coerceAtLeast(0)
    }
    val filteredOrders = remember(allOrders, activeFilter) {
        allOrders.filter { order ->
            val st = safeEnum(order.status, OrderStatus.PLACED)
            if (activeFilter == 0) st.active else !st.active
        }
    }
    val filteredBookings = remember(allBookings, activeFilter) {
        allBookings.filter { booking ->
            val st = safeEnum(booking.status, BookingStatus.REQUESTED)
            if (activeFilter == 0) st.active else !st.active
        }
    }
    val totalActive = activeOrdersCount + activeBookingsCount

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F6F8))
    ) {
        // Sleek compact white header + segmented pill switch
        Surface(
            color = Color.White,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Orders & Bookings",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp
                        ),
                        color = accent.textPrimary
                    )
                    if (totalActive > 0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accent.primary.copy(alpha = 0.12f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(accent.primary)
                                )
                                Text(
                                    text = "$totalActive live",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = accent.primary
                                )
                            }
                        }
                    }
                }

                // Segmented pill switcher: Food & Grocery | Services
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF1F3F6),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            "Food & Grocery" to activeOrdersCount,
                            "Services" to activeBookingsCount
                        ).forEachIndexed { idx, (label, liveCount) ->
                            val selected = sectionTab == idx
                            Surface(
                                onClick = { sectionTab = idx },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) Color.White else Color.Transparent,
                                shadowElevation = if (selected) 2.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("orders_section_tab_$idx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) accent.textPrimary else accent.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (liveCount > 0) {
                                        Spacer(Modifier.width(6.dp))
                                        Surface(
                                            shape = CircleShape,
                                            color = if (idx == 1) ServicesPrimary else accent.primary
                                        ) {
                                            Text(
                                                text = liveCount.toString(),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp
                                                ),
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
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

        // Compact Active / Past filter pills with counts
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val activeCount = if (sectionTab == 0) activeOrdersCount else activeBookingsCount
            val pastCount = if (sectionTab == 0) pastOrdersCount else pastBookingsCount
            val tabAccent = if (sectionTab == 1) ServicesPrimary else accent.primary
            listOf("Active" to activeCount, "Past" to pastCount).forEachIndexed { idx, (label, count) ->
                val sel = activeFilter == idx
                Surface(
                    onClick = { activeFilter = idx },
                    shape = RoundedCornerShape(QuickiRadius.pill),
                    color = if (sel) tabAccent else Color.White,
                    border = BorderStroke(1.dp, if (sel) tabAccent else Color(0xFFE5E7EB)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("orders_filter_${label.lowercase()}")
                ) {
                    Text(
                        text = "$label ($count)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (sel) Color.White else accent.textPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRetry,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (sectionTab == 0) {
                when (ordersState) {
                    is UiState.Loading -> ListLoadingSkeleton(3)
                    is UiState.Error -> ErrorStateView(ordersState.message, onRetry)
                    is UiState.Success -> {
                        if (filteredOrders.isEmpty()) {
                            EmptyStateView(
                                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                                title = if (activeFilter == 0) "No active orders" else "No past orders yet",
                                subtitle = "Your live and completed food & grocery orders will appear here."
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 104.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(
                                    items = filteredOrders,
                                    key = { it.id },
                                    contentType = { "order_card" }
                                ) { order ->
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
                        if (filteredBookings.isEmpty()) {
                            EmptyStateView(
                                icon = Icons.Filled.HomeRepairService,
                                title = if (activeFilter == 0) "No active bookings" else "No past bookings yet",
                                subtitle = "Book a verified home pro and track arrival right here."
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 104.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(
                                    items = filteredBookings,
                                    key = { it.id },
                                    contentType = { "booking_card" }
                                ) { booking ->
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
    val isGrocery = order.vertical.equals(Vertical.GROCERY.name, ignoreCase = true)
    val verticalColor = if (isGrocery) GroceryPrimary else accent.primary
    val statusColor = when (status) {
        OrderStatus.DELIVERED -> accent.success
        OrderStatus.CANCELLED -> accent.danger
        else -> verticalColor
    }
    val orderNumber = order.orderNo?.takeIf { it.isNotBlank() }
        ?: order.id.takeIf { it.isNotBlank() }?.take(8)?.uppercase()
    val validOtp = order.deliveryOtp.trim().takeIf { it.isNotBlank() && it != "0000" }
    val paymentMethodLabel = safeEnum(order.paymentMethod, PaymentMethod.CASH_ON_DELIVERY).label
    val totalItemCount = remember(order.items) { order.items.sumOf { it.quantity.toInt() } }

    Surface(
        onClick = onClick,
        color = Color.White,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, if (status.active) statusColor.copy(alpha = 0.25f) else Color(0xFFE7E9EE)),
        shadowElevation = if (status.active) 2.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_card_${order.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row: Vertical icon + Store name + Status pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = verticalColor.copy(alpha = 0.11f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isGrocery) Icons.Filled.LocalGroceryStore else Icons.Filled.Restaurant,
                            contentDescription = if (isGrocery) "Grocery order" else "Food order",
                            tint = verticalColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = order.storeName.ifBlank { "Order" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val metaText = buildList {
                        if (!orderNumber.isNullOrBlank()) add("#$orderNumber")
                        val ts = formatTimestampShort(order.createdAt)
                        if (ts.isNotBlank()) add(ts)
                    }.joinToString(" • ")
                    Text(
                        text = metaText.ifBlank { if (isGrocery) "Grocery" else "Food" },
                        style = MaterialTheme.typography.labelSmall,
                        color = accent.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = statusColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(50)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(statusColor)
                        )
                        Text(
                            text = status.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = statusColor,
                            maxLines = 1
                        )
                    }
                }
            }

            // Items preview strip
            if (order.items.isNotEmpty()) {
                Surface(
                    color = Color(0xFFF6F7F9),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = order.items.joinToString(", ") { "${it.quantity}× ${it.name}" },
                        style = MaterialTheme.typography.bodySmall,
                        color = accent.textPrimary.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            // Chips row: payment method + active OTP / ETA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFF1F3F6)
                ) {
                    Text(
                        text = paymentMethodLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = accent.textMuted,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        maxLines = 1
                    )
                }
                if (status.active && validOtp != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accent.primary.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = "OTP $validOtp",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = accent.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            maxLines = 1
                        )
                    }
                }
                if (status.active && order.etaMinutes > 0L) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accent.success.copy(alpha = 0.10f)
                    ) {
                        Text(
                            text = "~${order.etaMinutes} min",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent.success,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            maxLines = 1
                        )
                    }
                }
            }

            HorizontalDivider(color = Color(0xFFECEFF3))

            // Footer: Total + primary action
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = if (totalItemCount > 0) "$totalItemCount item${if (totalItemCount == 1) "" else "s"}" else "Total",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent.textMuted
                    )
                    Text(
                        text = formatRupees(order.total),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = accent.textPrimary
                    )
                }
                if (status.active) {
                    Button(
                        onClick = onClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = verticalColor),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Track Live", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = onReorder,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = verticalColor),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reorder", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (status == OrderStatus.DELIVERED && !order.reviewed) {
                OutlinedButton(
                    onClick = onRate,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize(),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = OfferGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Rate this order", fontWeight = FontWeight.Bold, color = accent.textPrimary)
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
        BookingStatus.COMPLETED -> accent.success
        BookingStatus.CANCELLED -> accent.danger
        else -> ServicesPrimary
    }
    val validOtp = booking.otp.trim().takeIf { it.isNotBlank() && it != "0000" }
    Surface(
        onClick = onClick,
        color = Color.White,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, if (status.active) ServicesPrimary.copy(alpha = 0.25f) else Color(0xFFE7E9EE)),
        shadowElevation = if (status.active) 2.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("booking_card_${booking.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ServicesPrimary.copy(alpha = 0.11f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.HomeRepairService,
                            contentDescription = "Service booking",
                            tint = ServicesPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = booking.providerName.ifBlank { "Home Service" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${booking.serviceTypeLabel} · ${booking.dateLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = statusColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        maxLines = 1
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (booking.slot.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ServicesPrimary.copy(alpha = 0.10f)
                    ) {
                        Text(
                            text = booking.slot,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ServicesPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (status.active && validOtp != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accent.tint
                    ) {
                        Text(
                            text = "OTP $validOtp",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = accent.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            HorizontalDivider(color = Color(0xFFECEFF3))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Booking total", style = MaterialTheme.typography.labelSmall, color = accent.textMuted)
                    Text(
                        text = formatRupees(booking.total),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = accent.textPrimary
                    )
                }
                if (status.active) {
                    Button(
                        onClick = onClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ServicesPrimary),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Track Pro", fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (status == BookingStatus.COMPLETED && !booking.reviewed) {
                OutlinedButton(
                    onClick = onRate,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize(),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = OfferGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Rate this service", fontWeight = FontWeight.Bold, color = accent.textPrimary)
                }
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
    onRateOrder: (Order) -> Unit,
    onRateProduct: ((Order, com.example.data.model.OrderLineItem) -> Unit)? = null,
    onShareOrder: ((Order) -> Unit)? = null,
    onOpenSupport: (() -> Unit)? = null,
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
            .background(Color(0xFFF6F7F9))
    ) {
        val headerTitle = remember(order?.orderNo, order?.id) {
            val shortRef = order?.orderNo?.takeIf { it.isNotBlank() }
                ?: order?.id?.takeIf { it.isNotBlank() }?.take(8)?.uppercase()
            if (shortRef != null) "Track #$shortRef" else "Track Order"
        }
        TopBar(
            title = headerTitle,
            onBack = onBack,
            showBottomDivider = true,
            trailing = if (order != null && onShareOrder != null) {
                {
                    IconButton(
                        onClick = { onShareOrder(order) },
                        modifier = Modifier.testTag("share_order_track_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share live tracking link",
                            tint = accent.textPrimary
                        )
                    }
                }
            } else null
        )
        if (order == null) {
            ListLoadingSkeleton(3)
            return@Column
        }
        val status = safeEnum(order.status, OrderStatus.PLACED)
        val isGrocery = order.vertical.equals(Vertical.GROCERY.name, ignoreCase = true)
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

        val mapProgress = when (status) {
            OrderStatus.PLACED -> 0.08f
            OrderStatus.ACCEPTED -> 0.28f
            OrderStatus.PREPARING -> 0.48f
            OrderStatus.PICKED_UP -> 0.72f
            OrderStatus.DELIVERED -> 1.0f
            OrderStatus.CANCELLED -> 0.0f
        }
        val hasRealEta = order.etaMinutes > 0L
        val etaBadgeText = when (status) {
            OrderStatus.DELIVERED -> "Delivered at doorstep"
            OrderStatus.CANCELLED -> "Order Cancelled"
            OrderStatus.PICKED_UP -> if (hasRealEta) "On the way • ${order.etaMinutes} min" else "On the way"
            else -> if (hasRealEta) "${status.label} • ${order.etaMinutes} min" else status.label
        }
        val stepperLabels = listOf(
            "Placed",
            if (isGrocery) "Packing" else "Preparing",
            "Out for\nDelivery",
            "Delivered"
        )
        val stepperActiveIdx = when (status) {
            OrderStatus.PLACED, OrderStatus.ACCEPTED -> 0
            OrderStatus.PREPARING -> 1
            OrderStatus.PICKED_UP -> 2
            OrderStatus.DELIVERED -> 3
            OrderStatus.CANCELLED -> -1
        }
        val realRiderName = order.riderName?.trim()?.takeIf { it.isNotBlank() }
        val riderStatusText = when (status) {
            OrderStatus.PLACED -> if (realRiderName != null) "Partner assigned" else "Waiting for store confirmation"
            OrderStatus.ACCEPTED -> if (realRiderName != null) "Headed to ${order.storeName}" else "Assigning delivery partner"
            OrderStatus.PREPARING -> if (realRiderName != null) "Waiting at store" else "Preparing your order"
            OrderStatus.PICKED_UP -> "On the way to your doorstep"
            OrderStatus.DELIVERED -> "Delivered successfully"
            OrderStatus.CANCELLED -> "Order cancelled"
        }
        val paymentMethodLabel = safeEnum(order.paymentMethod, PaymentMethod.CASH_ON_DELIVERY).label
        val paymentPaid = order.paymentStatus.equals("PAID", ignoreCase = true) ||
            order.paymentStatus.equals("CAPTURED", ignoreCase = true) ||
            order.paymentStatus.equals("SUCCESS", ignoreCase = true)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Large full-bleed Hero Live Map (410.dp tall, auto-zooms to Store ↔ Delivery Address and live Rider)
            item(key = "track_map") {
                LiveTrackingMapCard(
                    seedKey = "${order.storeId}_${order.id}",
                    originLabel = order.storeName.ifBlank { "Store" },
                    destinationLabel = order.addressText.substringBefore(",").ifBlank { "Delivery address" },
                    riderTitle = realRiderName ?: "Delivery partner",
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
                    liveRiderLng = order.riderLng,
                    mapHeight = 410.dp,
                    cornerRadius = 0.dp,
                    showFooterBar = false,
                    originTag = "STORE",
                    destinationTag = "HOME"
                )
            }

            // 2. Hero Status, ETA, Store -> Address Route & Horizontal Stepper Card
            item(key = "track_eta_and_stepper") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (status == OrderStatus.CANCELLED) Color(0xFFFEF2F2) else Color.White,
                    border = BorderStroke(
                        1.dp,
                        if (status == OrderStatus.CANCELLED) accent.danger.copy(alpha = 0.28f) else Color(0xFFE7E9EE)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = QuickiSpacing.screenHorizontal)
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
                                        OrderStatus.PICKED_UP -> if (hasRealEta) "Arriving in ${order.etaMinutes} min" else "Rider is on the way"
                                        else -> if (hasRealEta) "Estimated arrival" else "Live Order Status"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (status == OrderStatus.CANCELLED) accent.danger else accent.textMuted
                                )
                                Text(
                                    text = when (status) {
                                        OrderStatus.DELIVERED -> if (isGrocery) "Delivered safely!" else "Enjoy your meal!"
                                        OrderStatus.CANCELLED -> "Order cancelled"
                                        else -> if (hasRealEta) "${order.etaMinutes} min" else status.label
                                    },
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 24.sp
                                    ),
                                    color = if (status == OrderStatus.CANCELLED) accent.danger else accent.textPrimary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (paymentPaid) accent.success.copy(alpha = 0.12f) else Color(0xFFFFF4E5)
                            ) {
                                Text(
                                    text = if (paymentPaid) "PAID • $paymentMethodLabel" else "${order.paymentStatus.ifBlank { "PENDING" }} • $paymentMethodLabel",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (paymentPaid) accent.success else Color(0xFFB45309),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    maxLines = 1
                                )
                            }
                        }

                        // Store -> Delivery Address route strip
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, Color(0xFFE8ECF2)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = accent.primary.copy(alpha = 0.14f),
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.Storefront, contentDescription = null, tint = accent.primary, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("PICKUP STORE", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = accent.textMuted)
                                        Text(
                                            text = order.storeName.ifBlank { "Quiki Store" },
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = accent.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                HorizontalDivider(color = Color(0xFFE8ECF2), modifier = Modifier.padding(start = 34.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFF181A1F).copy(alpha = 0.10f),
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = Color(0xFF181A1F), modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("DELIVERY ADDRESS", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = accent.textMuted)
                                        Text(
                                            text = order.addressText.ifBlank { "Delivery address" },
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            color = accent.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        if (status.active && (order.distanceKm != null || order.speedKmh != null || hasRealEta)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                order.distanceKm?.takeIf { it.isFinite() && it >= 0.0 }?.let { dist ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFFF6F7F9),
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
                                        color = Color(0xFFF6F7F9),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Filled.Speed, contentDescription = null, tint = accent.success, modifier = Modifier.size(15.dp))
                                            Column {
                                                Text("Speed", style = MaterialTheme.typography.labelSmall, color = accent.textMuted)
                                                Text(
                                                    text = String.format(java.util.Locale.US, "%.0f km/h", spd),
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = accent.textPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                                if (hasRealEta) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFFF6F7F9),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Filled.Schedule, contentDescription = null, tint = accent.primary, modifier = Modifier.size(15.dp))
                                            Column {
                                                Text("ETA", style = MaterialTheme.typography.labelSmall, color = accent.textMuted)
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
                        }

                        if (status != OrderStatus.CANCELLED) {
                            StatusStepper(
                                steps = stepperLabels,
                                activeIndex = stepperActiveIdx,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }

            // 3. Delivery Partner + Delivery Handover OTP Card
            item(key = "track_rider_and_otp_card") {
                val riderPhone = order.riderPhone?.trim().orEmpty()
                val hasValidOtp = order.deliveryOtp.isNotBlank() && order.deliveryOtp != "0000"
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE7E9EE)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = QuickiSpacing.screenHorizontal)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (realRiderName != null) accent.tint else Color(0xFFF1F3F6),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (realRiderName != null) Icons.Filled.Person else Icons.Filled.DeliveryDining,
                                        contentDescription = "Delivery partner",
                                        tint = if (realRiderName != null) accent.primary else accent.textMuted,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = realRiderName ?: when (status) {
                                        OrderStatus.DELIVERED -> "Delivery completed"
                                        OrderStatus.CANCELLED -> "No partner needed"
                                        else -> "Assigning delivery partner"
                                    },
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
                                            .background(
                                                when {
                                                    status == OrderStatus.CANCELLED -> accent.danger
                                                    realRiderName != null || status == OrderStatus.DELIVERED -> accent.success
                                                    else -> Color(0xFFF59E0B)
                                                }
                                            )
                                    )
                                    Text(
                                        text = riderStatusText,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = if (status == OrderStatus.CANCELLED) accent.danger else accent.textMuted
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
                                        color = accent.tint,
                                        modifier = Modifier.size(42.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.Call,
                                                contentDescription = "Call rider",
                                                tint = accent.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (status.active) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = accent.tint.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.22f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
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
                                        color = Color.White,
                                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.28f))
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

            // Notification permission quick prompt on Android 13+
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted && status.active) {
                item(key = "track_notif_prompt") {
                    Surface(
                        shape = RoundedCornerShape(QuickiRadius.input),
                        color = accent.surfaceSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = QuickiSpacing.screenHorizontal)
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = QuickiSpacing.screenHorizontal)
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
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE7E9EE)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = QuickiSpacing.screenHorizontal)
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = QuickiSpacing.screenHorizontal),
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = QuickiSpacing.screenHorizontal),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (status == OrderStatus.PLACED || status == OrderStatus.ACCEPTED || status == OrderStatus.PREPARING || status == OrderStatus.PICKED_UP) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, accent.divider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Orders cannot be cancelled once placed.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = accent.textMuted,
                                    modifier = Modifier.weight(1f)
                                )
                                if (onOpenSupport != null) {
                                    TextButton(onClick = onOpenSupport) {
                                        Text("Get Help", color = accent.primary, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    } else if (status == OrderStatus.DELIVERED) {
                        PrimaryButton(
                            text = "Reorder",
                            onClick = { onReorder(order) },
                            testTag = "track_reorder_button"
                        )
                        if (!order.reviewed) {
                            SecondaryButton(
                                text = "Rate Store",
                                onClick = { onRateOrder(order) },
                                testTag = "track_rate_button"
                            )
                        }
                        if (onRateProduct != null && order.items.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Rate Products",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = accent.textMuted
                                )
                                order.items.distinctBy { it.itemId }.forEach { line ->
                                    OutlinedButton(
                                        onClick = { onRateProduct(order, line) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "★ Rate ${line.name}",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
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
    liveSlots: List<String>? = null,
    loadingSlots: Boolean = false,
    onRescheduleDateChanged: ((String) -> Unit)? = null,
    onReschedule: ((bookingId: String, dateKey: String, slotLabel: String, onSuccess: () -> Unit) -> Unit)? = null,
    onRespondExtra: ((bookingId: String, extraId: String, approve: Boolean) -> Unit)? = null,
    onLoadWarrantyClaims: ((bookingId: String) -> Unit)? = null,
    onSubmitWarrantyClaim: ((bookingId: String, reason: String, description: String?, onSuccess: () -> Unit) -> Unit)? = null,
    invoice: BookingInvoiceDto? = null,
    onLoadInvoice: ((bookingId: String) -> Unit)? = null,
    onClearInvoice: (() -> Unit)? = null
) {
    val accent = LocalQuickiAccent.current
    var showRescheduleDialog by remember { mutableStateOf(false) }
    var showWarrantyDialog by remember { mutableStateOf(false) }
    var showReceiptSheet by remember { mutableStateOf(false) }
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
        val nextInSec: Long? = null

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
                        if (onLoadInvoice != null) {
                            Spacer(Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = {
                                    showReceiptSheet = true
                                    onLoadInvoice(booking.id)
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, accent.border),
                                modifier = Modifier.fillMaxWidth().height(42.dp).testTag("booking_view_receipt_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = GroceryPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("View Itemized Receipt", color = accent.textPrimary, fontWeight = FontWeight.SemiBold)
                            }
                        }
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
        LaunchedEffect(pickedDateKey) {
            if (onRescheduleDateChanged != null) {
                pickedSlot = ""
                onRescheduleDateChanged(pickedDateKey)
            }
        }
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
                        items(liveSlots ?: DEFAULT_SERVICE_SLOTS) { slot ->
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
                    enabled = !loadingSlots && pickedSlot.isNotBlank() && (liveSlots == null || pickedSlot in liveSlots),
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

    if (showReceiptSheet && booking != null) {
        ModalBottomSheet(
            onDismissRequest = {
                showReceiptSheet = false
                onClearInvoice?.invoke()
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Booking Receipt", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                val activeInv = invoice?.takeIf { it.bookingId == booking.id }
                if (activeInv == null) {
                    Text("Loading itemized receipt...", style = MaterialTheme.typography.bodyMedium, color = accent.textMuted)
                    Spacer(Modifier.height(6.dp))
                    BillRow("Base Service", formatRupees(booking.estimatedPrice))
                    BillRow("Visiting Fee", formatRupees(booking.visitingFee))
                    BillRow("Platform Fee", formatRupees(booking.platformFee))
                    HorizontalDivider(color = accent.border)
                    BillRow("Total Payable", formatRupees(booking.total), bold = true)
                } else {
                    Text(
                        "${activeInv.bookingNo} • ${activeInv.providerName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = accent.textMuted
                    )
                    if (activeInv.addressText.isNotBlank()) {
                        Text(activeInv.addressText, style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                    }
                    HorizontalDivider(color = accent.border)
                    BillRow(activeInv.packageName, formatRupees(activeInv.packagePrice))
                    if (activeInv.visitingFee > 0L) BillRow("Visiting Fee", formatRupees(activeInv.visitingFee))
                    if (activeInv.platformFee > 0L) BillRow("Platform Fee", formatRupees(activeInv.platformFee))
                    if (activeInv.taxAmount > 0L) BillRow("Taxes", formatRupees(activeInv.taxAmount))
                    if (activeInv.extras.isNotEmpty()) {
                        activeInv.extras.forEach { ex ->
                            BillRow("${ex.description} (${ex.qty}×) [${ex.status}]", formatRupees(ex.amount))
                        }
                    } else if (activeInv.extrasTotal > 0L) {
                        BillRow("Approved Extras", formatRupees(activeInv.extrasTotal))
                    }
                    if (activeInv.discount > 0L) BillRow("Discount", "- ${formatRupees(activeInv.discount)}")
                    HorizontalDivider(color = accent.border)
                    BillRow("Total Payable", formatRupees(activeInv.total), bold = true)
                    Text(
                        "Payment: ${activeInv.paymentMethod} (${activeInv.paymentStatus})",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent.textMuted
                    )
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
