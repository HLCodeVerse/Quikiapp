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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.data.model.ServicePackage
import com.example.data.model.UiState
import com.example.ui.components.BillSummary
import com.example.ui.components.CategoryThumbnailImage
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ListLoadingSkeleton
import com.example.ui.components.PrimaryButton
import com.example.ui.components.RatingBadge
import com.example.ui.components.SecondaryButton
import com.example.ui.components.StoreVisualTile
import com.example.ui.components.TopBar
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.OfferGold
import com.example.ui.theme.QuickiRadius
import com.example.ui.theme.QuickiSpacing
import com.example.ui.theme.ServicesPrimary
import com.example.ui.theme.ServicesTint

@Composable
fun ServicesTypesScreen(
    servicePackages: List<ServicePackage> = emptyList(),
    onBack: () -> Unit,
    onSelectType: (ServiceType) -> Unit
) {
    val accent = LocalQuickiAccent.current
    val dbTypes = remember(servicePackages) {
        ServiceType.entries.filter { type -> servicePackages.any { it.serviceType == type } }
    }
    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        TopBar(title = "Home Services", onBack = onBack, showBottomDivider = true)
        if (dbTypes.isEmpty()) {
            EmptyStateView(
                icon = Icons.Filled.HomeRepairService,
                title = "No services available yet",
                subtitle = "Service categories will appear here once published in the database."
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(QuickiSpacing.screenHorizontal),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(dbTypes) { type ->
                    val pkgs = servicePackages.filter { it.serviceType == type }
                    val minPrice = pkgs.minOfOrNull { it.price }
                    Card(
                        shape = RoundedCornerShape(QuickiRadius.card),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, accent.divider),
                        elevation = CardDefaults.cardElevation(0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(QuickiRadius.card))
                            .clickable { onSelectType(type) }
                            .testTag("service_type_${type.name}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Surface(
                                shape = RoundedCornerShape(QuickiRadius.image),
                                color = ServicesTint,
                                modifier = Modifier.size(68.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    CategoryThumbnailImage(
                                        imageKey = type.name.lowercase(),
                                        contentDescription = type.label,
                                        cornerRadius = 12.dp,
                                        modifier = Modifier.size(58.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = type.label,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = accent.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = type.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = accent.textMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                minLines = 2
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = if (minPrice != null) "Starts ${formatRupees(minPrice)} · ${pkgs.size} options" else "${pkgs.size} options",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = ServicesPrimary,
                                maxLines = 1
                            )
                        }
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
    servicePackages: List<ServicePackage> = emptyList(),
    onBack: () -> Unit,
    onOpenPackages: () -> Unit,
    onSelectProvider: (ServiceProvider) -> Unit,
    onRetry: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        TopBar(title = serviceType.label, onBack = onBack, showBottomDivider = true)
        when (providersState) {
            is UiState.Loading -> ListLoadingSkeleton(3)
            is UiState.Error -> ErrorStateView(providersState.message, onRetry)
            is UiState.Success -> {
                val filtered = providersState.data.filter { it.serviceType.equals(serviceType.name, ignoreCase = true) }
                val pkgs = servicePackages.filter { it.serviceType == serviceType }
                if (filtered.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Filled.HomeRepairService,
                        title = "No pros available yet",
                        subtitle = "No ${serviceType.label.lowercase()} professionals are available right now. Check back soon."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (pkgs.isNotEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(QuickiRadius.card),
                                    color = ServicesTint,
                                    border = BorderStroke(1.dp, ServicesPrimary.copy(alpha = 0.25f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(QuickiRadius.card))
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
                                                text = "View ${serviceType.label} Rate Card",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = ServicesPrimary
                                            )
                                            Text(
                                                text = "${pkgs.size} fixed-price tasks starting ${formatRupees(pkgs.minOf { it.price })}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = accent.textMuted
                                            )
                                        }
                                        Surface(
                                            color = ServicesPrimary,
                                            shape = RoundedCornerShape(QuickiRadius.pill)
                                        ) {
                                            Text(
                                                text = "PACKAGES",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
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
    liveSlots: List<String>? = null,
    reviewsState: UiState<List<Review>>,
    isCreatingBooking: Boolean,
    initialPackageId: String? = null,
    servicePackages: List<ServicePackage> = emptyList(),
    onBack: () -> Unit,
    onAddAddress: () -> Unit = {},
    onDateChanged: (String, String?) -> Unit,
    onBookSlot: (dateKey: String, dateLabel: String, slot: String, notes: String, paymentMethod: PaymentMethod, overrideServicePrice: Long?, packageId: String?) -> Unit
) {
    val accent = LocalQuickiAccent.current
    val serviceEnum = remember(provider.serviceType) { safeEnum(provider.serviceType, ServiceType.ELECTRICIAN) }
    val packages = remember(serviceEnum, servicePackages, provider.packageIds) {
        if (provider.packageIds.isNotEmpty()) servicePackages.filter { it.id in provider.packageIds }
        else servicePackages.filter { it.serviceType == serviceEnum }
    }
    var selectedPackage by remember(initialPackageId, packages) {
        mutableStateOf(packages.find { it.id == initialPackageId } ?: packages.firstOrNull())
    }
    val dateOptions = remember { nextBookingDates(7) }
    var selectedDate by remember { mutableStateOf(dateOptions.first()) }
    var selectedSlot by remember { mutableStateOf<String?>(null) }
    var notes by remember(initialPackageId) {
        mutableStateOf(packages.find { it.id == initialPackageId }?.let { "Task: ${it.name} (${formatRupees(it.price)})" }.orEmpty())
    }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH_ON_DELIVERY) }

    LaunchedEffect(selectedDate.dateKey, provider.id, selectedPackage?.id) {
        selectedSlot = null
        onDateChanged(selectedDate.dateKey, selectedPackage?.id)
    }

    val serviceCharge = (selectedPackage?.price?.toLong() ?: provider.priceStart)
    val estimatedTotal = serviceCharge + provider.visitingFee + config.servicePlatformFee

    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        TopBar(title = "Service Booking", onBack = onBack, showBottomDivider = true)

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                contentPadding = PaddingValues(top = 12.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Provider header
                item {
                    Column(modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StoreVisualTile(
                                imageKey = provider.imageKey ?: provider.serviceType.lowercase(),
                                accentHex = provider.accentHex ?: "#4F46E5",
                                iconSize = 30.dp,
                                cornerRadius = QuickiRadius.image,
                                modifier = Modifier.size(72.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(
                                        text = provider.name,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = accent.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (provider.verified) {
                                        Icon(Icons.Filled.Verified, contentDescription = "Verified", tint = ServicesPrimary, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Text(
                                    text = "${provider.serviceTypeLabel} · ${provider.experienceYears} yrs experience",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = accent.textMuted
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    RatingBadge(provider.rating, compact = true)
                                    Text("${provider.reviewCount} reviews", style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                                }
                            }
                        }
                        if (!provider.bio.isNullOrBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(provider.bio, style = MaterialTheme.typography.bodyMedium, color = accent.textMuted)
                        }
                        if (provider.skills.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                provider.skills.forEach { skill ->
                                    Surface(color = ServicesTint, shape = RoundedCornerShape(QuickiRadius.pill)) {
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
                    HorizontalDivider(color = accent.divider, thickness = 6.dp)
                }

                // Service package list
                if (packages.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Select Service",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = accent.textPrimary
                            )
                            packages.forEach { pkg ->
                                val isSel = selectedPackage?.id == pkg.id
                                Surface(
                                    shape = RoundedCornerShape(QuickiRadius.image),
                                    color = if (isSel) ServicesTint else Color.White,
                                    border = BorderStroke(if (isSel) 1.5.dp else 1.dp, if (isSel) ServicesPrimary else accent.divider),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(QuickiRadius.image))
                                        .clickable {
                                            selectedPackage = if (isSel) null else pkg
                                            if (!isSel) {
                                                notes = "Task: ${pkg.name} (${formatRupees(pkg.price)})"
                                            }
                                        }
                                        .testTag("booking_pkg_${pkg.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = pkg.name,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (isSel) ServicesPrimary else accent.textPrimary
                                            )
                                            Text(
                                                text = "${pkg.categoryTag} · ${pkg.durationMins} mins",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = accent.textMuted
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = formatRupees(pkg.price),
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = ServicesPrimary
                                                )
                                                if (pkg.mrp > pkg.price) {
                                                    Text(
                                                        text = formatRupees(pkg.mrp),
                                                        style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                                                        color = accent.textMuted
                                                    )
                                                }
                                            }
                                            if (isSel) {
                                                Icon(Icons.Filled.CheckCircle, contentDescription = "Selected", tint = ServicesPrimary, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = accent.divider, thickness = 6.dp)
                    }
                }

                // Date chips & time slots
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.CalendarToday, contentDescription = null, tint = ServicesPrimary, modifier = Modifier.size(18.dp))
                            Text("Select Date", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(dateOptions) { opt ->
                                val isSel = selectedDate.dateKey == opt.dateKey
                                Surface(
                                    shape = RoundedCornerShape(QuickiRadius.image),
                                    color = if (isSel) ServicesPrimary else accent.surfaceSoft,
                                    modifier = Modifier
                                        .width(66.dp)
                                        .clip(RoundedCornerShape(QuickiRadius.image))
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

                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Schedule, contentDescription = null, tint = ServicesPrimary, modifier = Modifier.size(18.dp))
                            Text("Select Time Slot", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            if (loadingSlots) {
                                Spacer(Modifier.width(8.dp))
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = ServicesPrimary)
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            (liveSlots ?: DEFAULT_SERVICE_SLOTS).forEach { slot ->
                                val isLocked = loadingSlots || (liveSlots == null && slot in lockedSlots)
                                val isSel = selectedSlot == slot && !isLocked
                                Surface(
                                    shape = RoundedCornerShape(QuickiRadius.pill),
                                    color = when {
                                        isLocked -> accent.surfaceSoft
                                        isSel -> ServicesPrimary
                                        else -> Color.White
                                    },
                                    border = BorderStroke(1.dp, when {
                                        isLocked -> accent.divider
                                        isSel -> ServicesPrimary
                                        else -> accent.divider
                                    }),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(QuickiRadius.pill))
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
                            placeholder = { Text("Describe the issue or instructions (optional)") },
                            shape = RoundedCornerShape(QuickiRadius.input),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = accent.surfaceSoft,
                                unfocusedContainerColor = accent.surfaceSoft,
                                focusedBorderColor = ServicesPrimary,
                                unfocusedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    HorizontalDivider(color = accent.divider, thickness = 6.dp)
                }

                // Service Address
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = ServicesPrimary, modifier = Modifier.size(18.dp))
                                Text("Service Address", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            }
                            TextButton(onClick = onAddAddress) {
                                Text(if (addressText.isBlank()) "+ Add" else "Change", color = ServicesPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (addressText.isBlank()) {
                            SecondaryButton(
                                text = "Add Service Address to Book",
                                onClick = onAddAddress,
                                testTag = "booking_add_address_button"
                            )
                        } else {
                            Text(addressText, style = MaterialTheme.typography.bodyMedium, color = accent.textPrimary)
                        }
                    }
                    HorizontalDivider(color = accent.divider, thickness = 6.dp)
                }

                // Price summary & Payment
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Price Summary", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        BillSummary(
                            itemTotal = serviceCharge.toInt(),
                            deliveryFee = provider.visitingFee.toInt(),
                            platformFee = config.servicePlatformFee.toInt(),
                            grandTotal = estimatedTotal.toInt()
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("Payment Method", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        PaymentMethod.entries.forEach { method ->
                            val icon = when (method) {
                                PaymentMethod.WALLET -> Icons.Filled.AccountBalanceWallet
                                PaymentMethod.CASH_ON_DELIVERY -> Icons.Filled.Payments
                                PaymentMethod.UPI_ON_DELIVERY -> Icons.Filled.QrCode2
                                PaymentMethod.RAZORPAY -> Icons.Filled.CreditCard
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { paymentMethod = method }
                                    .padding(vertical = 4.dp)
                            ) {
                                RadioButton(
                                    selected = paymentMethod == method,
                                    onClick = { paymentMethod = method },
                                    colors = RadioButtonDefaults.colors(selectedColor = ServicesPrimary)
                                )
                                Icon(icon, contentDescription = null, tint = ServicesPrimary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(method.label, style = MaterialTheme.typography.bodyMedium, color = accent.textPrimary)
                                    Text(method.subtitle, style = MaterialTheme.typography.labelSmall, color = accent.textMuted)
                                }
                            }
                        }
                    }
                }

                // Customer Reviews
                if (reviewsState is UiState.Success && reviewsState.data.isNotEmpty()) {
                    item {
                        HorizontalDivider(color = accent.divider, thickness = 6.dp)
                        Text(
                            text = "Customer Reviews (${reviewsState.data.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 12.dp)
                        )
                    }
                    items(reviewsState.data, key = { it.id }) { rev ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(rev.userName, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                Icon(Icons.Filled.Star, contentDescription = null, tint = OfferGold, modifier = Modifier.size(14.dp))
                                Text(rev.rating.toString(), style = MaterialTheme.typography.labelSmall)
                            }
                            if (!rev.comment.isNullOrBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(rev.comment, style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                            }
                            Spacer(Modifier.height(8.dp))
                            HorizontalDivider(color = accent.divider)
                        }
                    }
                }
            }

            // Pinned bottom Confirm Booking button
            Surface(
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .shadow(12.dp, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            ) {
                PrimaryButton(
                    text = if (selectedSlot == null) "Select a time slot" else "Confirm Booking · ${formatRupees(estimatedTotal)}",
                    enabled = !isCreatingBooking && !loadingSlots && selectedSlot != null && (liveSlots == null || selectedSlot in liveSlots) && addressText.isNotBlank(),
                    loading = isCreatingBooking,
                    onClick = {
                        val slot = selectedSlot ?: return@PrimaryButton
                        onBookSlot(selectedDate.dateKey, selectedDate.fullLabel, slot, notes, paymentMethod, selectedPackage?.price?.toLong(), selectedPackage?.id)
                    },
                    testTag = "confirm_booking_button",
                    modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 12.dp)
                )
            }
        }
    }
}
