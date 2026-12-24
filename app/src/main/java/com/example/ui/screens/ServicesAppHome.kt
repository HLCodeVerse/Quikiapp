package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.formatRupees
import com.example.data.model.ServiceProvider
import com.example.data.model.ServiceType
import com.example.data.model.UiState
import com.example.data.seed.QuickiSeedData
import com.example.data.seed.ServicePackage
import com.example.ui.components.CategoryThumbnailImage
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ListLoadingSkeleton
import com.example.ui.components.OfferPill
import com.example.ui.components.QuickiShowcaseImage
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.ServicesDark
import com.example.ui.theme.ServicesPrimary
import com.example.ui.theme.ServicesTint

@Composable
fun ServicesAppHome(
    providersState: UiState<List<ServiceProvider>>,
    demoMode: Boolean,
    isSeeding: Boolean,
    onOpenSearch: () -> Unit,
    onOpenAllServices: () -> Unit,
    onOpenServiceType: (ServiceType) -> Unit,
    onOpenProvider: (ServiceProvider) -> Unit,
    onSeedDemo: () -> Unit,
    onRetry: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    val providers = (providersState as? UiState.Success)?.data.orEmpty()
    val proCountByType = remember(providers) {
        providers.groupBy { it.serviceType }.mapValues { it.value.size }
    }
    val topPackages = remember {
        ServiceType.entries.flatMap { QuickiSeedData.packagesForService(it).take(2) }
    }
    val avgRating = remember(providers) {
        if (providers.isEmpty()) 4.8 else providers.sumOf { it.rating } / providers.size
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(accent.background),
        contentPadding = PaddingValues(bottom = 110.dp)
    ) {
        // Services Trust Strip + Search Pill
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(colors = listOf(ServicesTint, accent.background))
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ServiceTrustChip(
                        icon = Icons.Filled.Verified,
                        text = "${providers.size.coerceAtLeast(12)} Verified Pros",
                        modifier = Modifier.weight(1f)
                    )
                    ServiceTrustChip(
                        icon = Icons.Filled.Star,
                        text = "${String.format("%.1f", avgRating)}★ Rated",
                        modifier = Modifier.weight(1f)
                    )
                    ServiceTrustChip(
                        icon = Icons.Filled.Shield,
                        text = "30-Day Warranty",
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenSearch)
                        .testTag("home_search_bar"),
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, ServicesPrimary.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = "Search home pros", tint = ServicesPrimary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Search AC repair, electrician, salon, cleaning...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = accent.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Studio Workbench Showcase Hero Card (Deep Forest-Slate, zero purple)
        item {
            Spacer(Modifier.height(4.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF0E2521),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenAllServices)
                    .testTag("services_workbench_showcase")
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(152.dp)) {
                    QuickiShowcaseImage(
                        drawableRes = R.drawable.img_banner_services,
                        contentDescription = "Quicki Pros home service tools and experts",
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to Color(0xFF071A17).copy(alpha = 0.94f),
                                    0.62f to Color(0xFF071A17).copy(alpha = 0.78f),
                                    1.0f to Color(0xFF071A17).copy(alpha = 0.22f)
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        OfferPill("QUICKI PROS • ATOMIC SLOT LOCK")
                        Column(modifier = Modifier.fillMaxWidth(0.76f)) {
                            Text(
                                text = "Home Experts in 45 Mins",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Standardized rate cards • Visits from ₹49 • Background checked",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                        Surface(color = ServicesPrimary, shape = RoundedCornerShape(50)) {
                            Text(
                                text = "Explore 6 Service Apps",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2x3 Book a Service Grid with Pro Counts & Starting Fees
        item {
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Book a Verified Service", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onOpenAllServices) {
                    Text("All 6", color = ServicesPrimary, fontWeight = FontWeight.Bold)
                }
            }
            val rows = ServiceType.entries.chunked(3)
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rows.forEach { rowTypes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowTypes.forEach { type ->
                            val pkgs = QuickiSeedData.packagesForService(type)
                            val minPrice = pkgs.minOfOrNull { it.price } ?: 199
                            val prosCount = proCountByType[type.name] ?: 2
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, accent.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenServiceType(type) }
                                    .testTag("home_service_chip_${type.name}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    CategoryThumbnailImage(
                                        imageKey = type.name.lowercase(),
                                        contentDescription = type.label,
                                        cornerRadius = 14.dp,
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = type.label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$prosCount pros • ${formatRupees(minPrice)}+",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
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

        // Transparent Rate Card Packages
        item {
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Standard Rate Card Packages", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onOpenAllServices) {
                    Text("See all", color = ServicesPrimary, fontWeight = FontWeight.Bold)
                }
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(topPackages, key = { it.id }) { pkg ->
                    ServiceRateCardTile(
                        pkg = pkg,
                        onClick = { onOpenServiceType(pkg.serviceType) }
                    )
                }
            }
        }

        // Top-Rated Verified Professionals
        item {
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Verified Local Pros (${providers.size})", style = MaterialTheme.typography.titleMedium)
                if (demoMode) {
                    Surface(color = ServicesTint, shape = RoundedCornerShape(50)) {
                        Text(
                            text = "LIVE SLOTS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ServicesPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        when (providersState) {
            is UiState.Loading -> item { ListLoadingSkeleton(3) }
            is UiState.Error -> item { ErrorStateView(providersState.message, onRetry) }
            is UiState.Success -> {
                if (providers.isEmpty()) {
                    item { SeedPromptCard(isSeeding = isSeeding, onSeedDemo = onSeedDemo) }
                } else {
                    items(providers, key = { it.id }) { provider ->
                        ProviderSummaryCard(
                            provider = provider,
                            onClick = { onOpenProvider(provider) },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceTrustChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        border = BorderStroke(1.dp, ServicesPrimary.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = ServicesPrimary, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = ServicesDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ServiceRateCardTile(
    pkg: ServicePackage,
    onClick: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, accent.border),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier
            .width(204.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("home_pkg_${pkg.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = ServicesTint, shape = RoundedCornerShape(50)) {
                    Text(
                        text = pkg.serviceType.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ServicesPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text("${pkg.durationMins}m", style = MaterialTheme.typography.labelSmall, color = accent.textMuted)
            }
            Text(
                text = pkg.name,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = formatRupees(pkg.price),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ServicesPrimary
                    )
                    if (pkg.mrp > pkg.price) {
                        Text(
                            text = formatRupees(pkg.mrp),
                            style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.LineThrough),
                            color = accent.textMuted
                        )
                    }
                }
                Surface(
                    color = ServicesPrimary,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Book",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}
