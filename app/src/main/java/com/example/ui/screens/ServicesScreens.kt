package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.formatRupees
import com.example.core.nextBookingDates
import com.example.data.model.AppConfig
import com.example.data.model.DEFAULT_SERVICE_SLOTS
import com.example.data.model.PaymentMethod
import com.example.data.model.Review
import com.example.data.model.ServiceProvider
import com.example.data.model.ServiceType
import com.example.data.model.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ListLoadingSkeleton
import com.example.ui.components.QuickiTopBar
import com.example.ui.components.RatingBadge
import com.example.ui.components.StoreVisualTile
import com.example.ui.components.serviceTypeIcon
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.OfferGold
import com.example.ui.theme.ServicesPrimary
import com.example.ui.theme.ServicesTint

@Composable
fun ServicesTypesScreen(
    onBack: () -> Unit,
    onSelectType: (ServiceType) -> Unit
) {
    val accent = LocalQuickiAccent.current
    Column(modifier = Modifier.fillMaxSize().background(accent.background)) {
        QuickiTopBar(title = "Local Services", subtitle = "Choose a verified home pro category", onBack = onBack)
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(ServiceType.entries) { type ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, accent.border),
                    elevation = CardDefaults.cardElevation(0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectType(type) }
                        .testTag("service_type_${type.name}")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Surface(shape = CircleShape, color = ServicesTint, modifier = Modifier.size(48.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(serviceTypeIcon(type), contentDescription = type.label, tint = ServicesPrimary, modifier = Modifier.size(24.dp))
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(type.label, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(type.subtitle, style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                    }
                }
            }
        }
    }
}

@Composable
fun ProvidersListScreen(
    serviceType: ServiceType,
    providersState: UiState<List<ServiceProvider>>,
    onBack: () -> Unit,
    onSelectProvider: (ServiceProvider) -> Unit,
    onRetry: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    Column(modifier = Modifier.fillMaxSize().background(accent.background)) {
        QuickiTopBar(title = serviceType.label, subtitle = serviceType.subtitle, onBack = onBack)
        when (providersState) {
            is UiState.Loading -> ListLoadingSkeleton(3)
            is UiState.Error -> ErrorStateView(providersState.message, onRetry)
            is UiState.Success -> {
                val filtered = providersState.data.filter { it.serviceType.equals(serviceType.name, ignoreCase = true) }
                if (filtered.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Filled.HomeRepairService,
                        title = "No pros available yet",
                        subtitle = "Seed demo data from Profile to load ${serviceType.label} specialists."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filtered, key = { it.id }) { p ->
                            ProviderSummaryCard(provider = p, onClick = { onSelectProvider(p) })
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProviderDetailAndBookingScreen(
    provider: ServiceProvider,
    config: AppConfig,
    addressText: String,
    lockedSlots: Set<String>,
    loadingSlots: Boolean,
    reviewsState: UiState<List<Review>>,
    isCreatingBooking: Boolean,
    onBack: () -> Unit,
    onDateChanged: (String) -> Unit,
    onBookSlot: (dateKey: String, dateLabel: String, slot: String, notes: String, paymentMethod: PaymentMethod) -> Unit
) {
    val accent = LocalQuickiAccent.current
    val dateOptions = remember { nextBookingDates(7) }
    var selectedDate by remember { mutableStateOf(dateOptions.first()) }
    var selectedSlot by remember { mutableStateOf<String?>(null) }
    var notes by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH_ON_DELIVERY) }

    LaunchedEffect(selectedDate.dateKey, provider.id) {
        selectedSlot = null
        onDateChanged(selectedDate.dateKey)
    }

    val estimatedTotal = provider.priceStart.toInt() + provider.visitingFee.toInt() + config.platformFee.toInt()

    Column(modifier = Modifier.fillMaxSize().background(accent.background)) {
        QuickiTopBar(title = provider.name, subtitle = provider.serviceTypeLabel, onBack = onBack)

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Provider Profile Card
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, accent.border),
                        elevation = CardDefaults.cardElevation(0.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StoreVisualTile(
                                    imageKey = provider.imageKey ?: provider.serviceType.lowercase(),
                                    accentHex = provider.accentHex,
                                    iconSize = 32.dp,
                                    cornerRadius = 16.dp,
                                    modifier = Modifier.size(72.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(provider.name, style = MaterialTheme.typography.titleLarge)
                                        if (provider.verified) {
                                            Icon(Icons.Filled.Verified, contentDescription = "Verified", tint = ServicesPrimary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Text("${provider.serviceTypeLabel} • ${provider.experienceYears} years experience", style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                                    Spacer(Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        RatingBadge(provider.rating, compact = true)
                                        Text("${provider.reviewCount} reviews", style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                                    }
                                }
                            }
                            if (!provider.bio.isNullOrBlank()) {
                                Text(provider.bio, style = MaterialTheme.typography.bodyMedium, color = accent.textMuted)
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                provider.skills.forEach { skill ->
                                    Surface(color = ServicesTint, shape = RoundedCornerShape(50)) {
                                        Text(
                                            text = skill,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = ServicesPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Date Picker
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, accent.border),
                        elevation = CardDefaults.cardElevation(0.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.CalendarToday, contentDescription = null, tint = ServicesPrimary, modifier = Modifier.size(18.dp))
                                Text("Select Date", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(dateOptions) { opt ->
                                    val isSel = selectedDate.dateKey == opt.dateKey
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSel) ServicesPrimary else accent.background,
                                        border = BorderStroke(1.dp, if (isSel) ServicesPrimary else accent.border),
                                        modifier = Modifier
                                            .width(68.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { selectedDate = opt }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(opt.dayShort, style = MaterialTheme.typography.labelSmall, color = if (isSel) Color.White.copy(alpha = 0.85f) else accent.textMuted)
                                            Spacer(Modifier.height(2.dp))
                                            Text(opt.dayNumber, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = if (isSel) Color.White else accent.textPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Atomic Slot Picker
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, accent.border),
                        elevation = CardDefaults.cardElevation(0.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Schedule, contentDescription = null, tint = ServicesPrimary, modifier = Modifier.size(18.dp))
                                Text("Select Time Slot", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                if (loadingSlots) {
                                    Spacer(Modifier.width(8.dp))
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = ServicesPrimary)
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DEFAULT_SERVICE_SLOTS.forEach { slot ->
                                    val isLocked = slot in lockedSlots
                                    val isSel = selectedSlot == slot && !isLocked
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = when {
                                            isLocked -> accent.background
                                            isSel -> ServicesPrimary
                                            else -> Color.White
                                        },
                                        border = BorderStroke(1.dp, when {
                                            isLocked -> accent.border
                                            isSel -> ServicesPrimary
                                            else -> accent.border
                                        }),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable(enabled = !isLocked) { selectedSlot = slot }
                                            .testTag("slot_$slot")
                                    ) {
                                        Text(
                                            text = if (isLocked) "$slot (Booked)" else slot,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = when {
                                                isLocked -> accent.textMuted
                                                isSel -> Color.White
                                                else -> accent.textPrimary
                                            },
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it.take(300) },
                                label = { Text("Describe the issue or instructions (optional)") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Payment & Fees
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, accent.border),
                        elevation = CardDefaults.cardElevation(0.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            BillRow("Starting Price", formatRupees(provider.priceStart))
                            BillRow("Visiting Fee", if (provider.visitingFee == 0L) "FREE" else formatRupees(provider.visitingFee))
                            BillRow("Platform Fee", formatRupees(config.platformFee))
                            BillRow("Estimated Total", formatRupees(estimatedTotal), bold = true)
                            Spacer(Modifier.height(6.dp))
                            PaymentMethod.entries.forEach { method ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { paymentMethod = method }.padding(vertical = 4.dp)
                                ) {
                                    RadioButton(
                                        selected = paymentMethod == method,
                                        onClick = { paymentMethod = method },
                                        colors = RadioButtonDefaults.colors(selectedColor = ServicesPrimary)
                                    )
                                    Icon(
                                        if (method == PaymentMethod.CASH_ON_DELIVERY) Icons.Filled.Payments else Icons.Filled.QrCode2,
                                        contentDescription = null,
                                        tint = accent.textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(method.label, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }

                // Customer Reviews
                if (reviewsState is UiState.Success && reviewsState.data.isNotEmpty()) {
                    item {
                        Text("Customer Reviews (${reviewsState.data.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    items(reviewsState.data, key = { it.id }) { rev ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, accent.border),
                            elevation = CardDefaults.cardElevation(0.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(rev.userName, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                    Icon(Icons.Filled.Star, contentDescription = null, tint = OfferGold, modifier = Modifier.size(14.dp))
                                    Text(rev.rating.toString(), style = MaterialTheme.typography.labelSmall)
                                }
                                if (!rev.comment.isNullOrBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(rev.comment, style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                color = Color.White,
                shadowElevation = 8.dp,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        val slot = selectedSlot ?: return@Button
                        onBookSlot(selectedDate.dateKey, selectedDate.fullLabel, slot, notes, paymentMethod)
                    },
                    enabled = !isCreatingBooking && selectedSlot != null && addressText.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ServicesPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(54.dp)
                        .testTag("confirm_booking_button")
                ) {
                    if (isCreatingBooking) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Locking slot...")
                    } else {
                        Text(
                            text = if (selectedSlot == null) "Select a time slot" else "Book ${selectedSlot} • ${formatRupees(estimatedTotal)}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}
