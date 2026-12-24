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
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.LocationOn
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.core.formatRupees
import com.example.core.nextBookingDates
import com.example.core.safeEnum
import com.example.data.model.AppConfig
import com.example.data.model.DEFAULT_SERVICE_SLOTS
import com.example.data.model.PaymentMethod
import com.example.data.model.Review
import com.example.data.model.ServiceProvider
import com.example.data.model.ServiceType
import com.example.data.model.UiState
import com.example.data.seed.QuickiSeedData
import com.example.ui.components.CategoryThumbnailImage
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ListLoadingSkeleton
import com.example.ui.components.OfferPill
import com.example.ui.components.QuickiTopBar
import com.example.ui.components.RatingBadge
import com.example.ui.components.StoreVisualTile
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.OfferGold
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.GroceryTint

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
                val pkgs = QuickiSeedData.packagesForService(type)
                val minPrice = pkgs.minOfOrNull { it.price } ?: 199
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
                        CategoryThumbnailImage(
                            imageKey = type.name.lowercase(),
                            contentDescription = type.label,
                            cornerRadius = 16.dp,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(type.label, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(type.subtitle, style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Starts ${formatRupees(minPrice)} • ${pkgs.size} options",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = GroceryPrimary
                        )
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
    onOpenPackages: () -> Unit,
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
                val pkgs = QuickiSeedData.packagesForService(serviceType)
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
                        if (pkgs.isNotEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = GroceryTint,
                                    border = BorderStroke(1.dp, GroceryPrimary.copy(alpha = 0.28f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(onClick = onOpenPackages)
                                        .testTag("providers_rate_card_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Inspect ${serviceType.label} Rate Card",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = GroceryPrimary
                                            )
                                            Text(
                                                text = "${pkgs.size} fixed-price tasks starting ${formatRupees(pkgs.minOf { it.price })}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = accent.textMuted
                                            )
                                        }
                                        OfferPill("PACKAGES")
                                    }
                                }
                            }
                        }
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
    initialPackageId: String? = null,
    onBack: () -> Unit,
    onAddAddress: () -> Unit = {},
    onDateChanged: (String) -> Unit,
    onBookSlot: (dateKey: String, dateLabel: String, slot: String, notes: String, paymentMethod: PaymentMethod, overrideServicePrice: Long?) -> Unit
) {
    val accent = LocalQuickiAccent.current
    val serviceEnum = remember(provider.serviceType) { safeEnum(provider.serviceType, ServiceType.ELECTRICIAN) }
    val packages = remember(serviceEnum) { QuickiSeedData.packagesForService(serviceEnum) }
    var selectedPackage by remember(initialPackageId, packages) {
        mutableStateOf(packages.find { it.id == initialPackageId })
    }
    val dateOptions = remember { nextBookingDates(7) }
    var selectedDate by remember { mutableStateOf(dateOptions.first()) }
    var selectedSlot by remember { mutableStateOf<String?>(null) }
    var notes by remember(initialPackageId) {
        mutableStateOf(packages.find { it.id == initialPackageId }?.let { "Task: ${it.name} (${formatRupees(it.price)})" }.orEmpty())
    }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH_ON_DELIVERY) }

    LaunchedEffect(selectedDate.dateKey, provider.id) {
        selectedSlot = null
        onDateChanged(selectedDate.dateKey)
    }

    val serviceCharge = selectedPackage?.price ?: provider.priceStart.toInt()
    val estimatedTotal = serviceCharge + provider.visitingFee.toInt() + config.platformFee.toInt()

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
                                            Icon(Icons.Filled.Verified, contentDescription = "Verified", tint = GroceryPrimary, modifier = Modifier.size(18.dp))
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
                                    Surface(color = GroceryTint, shape = RoundedCornerShape(50)) {
                                        Text(
                                            text = skill,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = GroceryPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Sub-service / Rate Card Selection
                if (packages.isNotEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, accent.border),
                            elevation = CardDefaults.cardElevation(0.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Select Service Subcategory / Rate", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                packages.forEach { pkg ->
                                    val isSel = selectedPackage?.id == pkg.id
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSel) GroceryTint else accent.background,
                                        border = BorderStroke(1.dp, if (isSel) GroceryPrimary else accent.border),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                selectedPackage = if (isSel) null else pkg
                                                if (!isSel) {
                                                    notes = "Task: ${pkg.name} (${formatRupees(pkg.price)})"
                                                }
                                            }
                                            .testTag("booking_pkg_${pkg.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = pkg.name,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = if (isSel) GroceryPrimary else accent.textPrimary
                                                )
                                                Text(
                                                    text = "${pkg.categoryTag} • ${pkg.durationMins} mins",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = accent.textMuted
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = formatRupees(pkg.price),
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = GroceryPrimary
                                                )
                                                if (pkg.mrp > pkg.price) {
                                                    Text(
                                                        text = formatRupees(pkg.mrp),
                                                        style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                                                        color = accent.textMuted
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
                                Icon(Icons.Filled.CalendarToday, contentDescription = null, tint = GroceryPrimary, modifier = Modifier.size(18.dp))
                                Text("Select Date", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(dateOptions) { opt ->
                                    val isSel = selectedDate.dateKey == opt.dateKey
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSel) GroceryPrimary else accent.background,
                                        border = BorderStroke(1.dp, if (isSel) GroceryPrimary else accent.border),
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
                                Icon(Icons.Filled.Schedule, contentDescription = null, tint = GroceryPrimary, modifier = Modifier.size(18.dp))
                                Text("Select Time Slot", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                if (loadingSlots) {
                                    Spacer(Modifier.width(8.dp))
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = GroceryPrimary)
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
                                            isSel -> GroceryPrimary
                                            else -> Color.White
                                        },
                                        border = BorderStroke(1.dp, when {
                                            isLocked -> accent.border
                                            isSel -> GroceryPrimary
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

                // Service Address Card (Inline prompt so booking never silently blocks)
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, if (addressText.isBlank()) accent.error.copy(alpha = 0.45f) else accent.border),
                        elevation = CardDefaults.cardElevation(0.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = GroceryPrimary, modifier = Modifier.size(18.dp))
                                    Text("Service Address", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                }
                                TextButton(onClick = onAddAddress) {
                                    Text(if (addressText.isBlank()) "+ Add" else "Change", color = GroceryPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (addressText.isBlank()) {
                                OutlinedButton(
                                    onClick = onAddAddress,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("booking_add_address_button")
                                ) {
                                    Text("Add Service Address to Book")
                                }
                            } else {
                                Text(addressText, style = MaterialTheme.typography.bodyMedium, color = accent.textPrimary)
                            }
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
                            BillRow(
                                label = selectedPackage?.name ?: "Starting Service Charge",
                                value = formatRupees(serviceCharge)
                            )
                            BillRow("Visiting Fee", if (provider.visitingFee == 0L) "FREE" else formatRupees(provider.visitingFee))
                            BillRow("Platform Fee", formatRupees(config.platformFee))
                            BillRow("Estimated Total", formatRupees(estimatedTotal), bold = true)
                            Spacer(Modifier.height(6.dp))
                            PaymentMethod.entries.forEach { method ->
                                val icon = when (method) {
                                    PaymentMethod.CASH_ON_DELIVERY -> Icons.Filled.Payments
                                    PaymentMethod.UPI_ON_DELIVERY -> Icons.Filled.QrCode2
                                    PaymentMethod.RAZORPAY -> Icons.Filled.CreditCard
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { paymentMethod = method }.padding(vertical = 4.dp)
                                ) {
                                    RadioButton(
                                        selected = paymentMethod == method,
                                        onClick = { paymentMethod = method },
                                        colors = RadioButtonDefaults.colors(selectedColor = GroceryPrimary)
                                    )
                                    Icon(
                                        icon,
                                        contentDescription = null,
                                        tint = accent.textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(method.label, style = MaterialTheme.typography.bodyMedium)
                                        Text(method.subtitle, style = MaterialTheme.typography.labelSmall, color = accent.textMuted)
                                    }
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
                        onBookSlot(selectedDate.dateKey, selectedDate.fullLabel, slot, notes, paymentMethod, selectedPackage?.price?.toLong())
                    },
                    enabled = !isCreatingBooking && selectedSlot != null && addressText.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GroceryPrimary),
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
