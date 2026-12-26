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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.formatRupees
import com.example.data.model.Banner
import com.example.data.model.ServiceProvider
import com.example.data.model.ServiceType
import com.example.data.model.ServicePackage
import com.example.data.model.UiState
import com.example.ui.components.CategoryThumbnailImage
import com.example.ui.components.ErrorStateView
import com.example.ui.components.HomeLoadingSkeleton
import com.example.ui.components.QuickiShowcaseImage
import com.example.ui.components.StoreVisualTile
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.PriceTextStyle
import com.example.ui.theme.QuickiRadius
import com.example.ui.theme.QuickiSpacing
import com.example.ui.theme.ServicesDark
import com.example.ui.theme.ServicesPrimary
import com.example.ui.theme.ServicesTint

@Composable
fun ServicesAppHome(
    providersState: UiState<List<ServiceProvider>>,
    servicePackages: List<ServicePackage> = emptyList(),
    demoMode: Boolean,
    isSeeding: Boolean,
    onOpenSearch: () -> Unit,
    onOpenAllServices: () -> Unit,
    onOpenServiceType: (ServiceType) -> Unit,
    onOpenProvider: (ServiceProvider) -> Unit,
    onSeedDemo: () -> Unit,
    onRetry: () -> Unit,
    bannersState: UiState<List<Banner>> = UiState.Success(emptyList()),
    onOpenBanner: ((Banner) -> Unit)? = null,
    showBanners: Boolean = true
) {
    val accent = LocalQuickiAccent.current
    val providers = (providersState as? UiState.Success)?.data.orEmpty()
    val serviceBanners = remember(bannersState) {
        (bannersState as? UiState.Success)?.data.orEmpty()
            .filter { it.vertical.equals("SERVICES", ignoreCase = true) && (it.title.isNotBlank() || !it.imageUrl.isNullOrBlank()) }
    }
    val proCountByType = remember(providers) {
        providers.groupBy { it.serviceType }.mapValues { it.value.size }
    }
    val availableServiceTypes = remember(providers, servicePackages) {
        ServiceType.entries.filter { type ->
            (proCountByType[type.name] ?: 0) > 0 || servicePackages.any { it.serviceType == type }
        }
    }
    val topPackages = remember(servicePackages) {
        servicePackages.take(12)
    }
    val heroBrush = remember { Brush.horizontalGradient(listOf(ServicesPrimary, ServicesDark)) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentPadding = PaddingValues(top = 10.dp, bottom = 110.dp)
    ) {
        // 1. DB-backed Services Banner (no hardcoded hero banner or trust strip)
        if (showBanners && serviceBanners.isNotEmpty()) {
            item(key = "services_hero", contentType = "banner") {
                val b = serviceBanners.first()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = QuickiSpacing.screenHorizontal)
                        .height(148.dp)
                        .clip(RoundedCornerShape(QuickiRadius.card))
                        .background(heroBrush)
                        .clickable { onOpenBanner?.invoke(b) ?: onOpenAllServices() }
                        .testTag("services_workbench_showcase")
                ) {
                    if (!b.imageUrl.isNullOrBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(160.dp)
                                .align(Alignment.CenterEnd)
                                .offset(x = 34.dp, y = 4.dp)
                        ) {
                            QuickiShowcaseImage(
                                drawableRes = 0,
                                imageUrl = b.imageUrl,
                                contentDescription = b.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(if (!b.imageUrl.isNullOrBlank()) 0.64f else 1f)
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = b.title,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                maxLines = 2
                            )
                            if (b.subtitle.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = b.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.90f),
                                    maxLines = 2
                                )
                            }
                        }
                        if (b.ctaLabel.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(QuickiRadius.pill),
                                color = Color.White
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = b.ctaLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = ServicesPrimary
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = ServicesPrimary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Book a Service 3×2 Category Grid on soft periwinkle band
        item(key = "services_grid", contentType = "services_grid") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .background(Color(0xFFF3F4FF))
                    .padding(vertical = 12.dp)
            ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = QuickiSpacing.screenHorizontal, end = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Book a Service",
                    style = MaterialTheme.typography.titleMedium,
                    color = accent.textPrimary
                )
                TextButton(onClick = onOpenAllServices) {
                    Text(
                        text = "See All",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = ServicesPrimary
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = ServicesPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            if (availableServiceTypes.isEmpty()) {
                Text(
                    text = "Service categories will appear here once available in your area.",
                    style = MaterialTheme.typography.bodySmall,
                    color = accent.textMuted,
                    modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 4.dp)
                )
            } else {
                val rows = availableServiceTypes.chunked(3)
                Column(
                    modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rows.forEach { rowTypes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowTypes.forEach { type ->
                                val pkgs = remember(type, servicePackages) {
                                    servicePackages.filter { it.serviceType == type }
                                }
                                val minPrice = pkgs.minOfOrNull { it.price }
                                    ?: providers.filter { it.serviceType.equals(type.name, ignoreCase = true) }
                                        .minOfOrNull { it.priceStart.toInt() }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(QuickiRadius.image))
                                        .clickable { onOpenServiceType(type) }
                                        .testTag("home_service_chip_${type.name}"),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = ServicesTint.copy(alpha = 0.65f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(76.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            CategoryThumbnailImage(
                                                imageKey = type.name.lowercase(),
                                                contentDescription = type.label,
                                                cornerRadius = 14.dp,
                                                modifier = Modifier.size(60.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = type.label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = accent.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (minPrice != null && minPrice > 0) {
                                        Text(
                                            text = "From ${formatRupees(minPrice)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ServicesPrimary,
                                            maxLines = 1
                                        )
                                    } else {
                                        Text(
                                            text = "${proCountByType[type.name] ?: 0} pros",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ServicesPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            repeat(3 - rowTypes.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            }
        }

        // 4. Standard Rate Card Packages on warm cream band
        if (topPackages.isNotEmpty()) {
            item(key = "services_packages", contentType = "packages_carousel") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFFF9EE))
                        .padding(vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = QuickiSpacing.screenHorizontal, end = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Popular Packages",
                            style = MaterialTheme.typography.titleMedium,
                            color = accent.textPrimary
                        )
                        TextButton(onClick = onOpenAllServices) {
                            Text(
                                text = "See All",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = ServicesPrimary
                            )
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = QuickiSpacing.screenHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(topPackages, key = { it.id }, contentType = { "service_pkg" }) { pkg ->
                            ServiceRateCardTile(
                                pkg = pkg,
                                onClick = { onOpenServiceType(pkg.serviceType) }
                            )
                        }
                    }
                }
            }
        }

        // 5. Verified Local Pros on crisp white
        item(key = "services_pros_hdr", contentType = "section_header") {
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = QuickiSpacing.screenHorizontal),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Verified Pros",
                    style = MaterialTheme.typography.titleMedium,
                    color = accent.textPrimary
                )
                if (providers.isNotEmpty()) {
                    Text(
                        text = "${providers.size} available",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent.textMuted
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        when (providersState) {
            is UiState.Loading -> item(key = "services_loading", contentType = "skeleton") { HomeLoadingSkeleton() }
            is UiState.Error -> item(key = "services_error", contentType = "error") { ErrorStateView(providersState.message, onRetry) }
            is UiState.Success -> {
                if (providers.isEmpty()) {
                    item(key = "services_seed", contentType = "seed") { SeedPromptCard(isSeeding = isSeeding, onSeedDemo = onSeedDemo) }
                } else {
                    items(providers, key = { it.id }, contentType = { "service_provider_row" }) { provider ->
                        ServiceProviderListRow(
                            provider = provider,
                            onClick = { onOpenProvider(provider) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceTrustBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(QuickiRadius.pill),
        color = ServicesTint,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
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
        shape = RoundedCornerShape(QuickiRadius.card),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, accent.divider),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier
            .width(208.dp)
            .clip(RoundedCornerShape(QuickiRadius.card))
            .clickable(onClick = onClick)
            .testTag("home_pkg_${pkg.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = ServicesTint, shape = RoundedCornerShape(QuickiRadius.pill)) {
                    Text(
                        text = pkg.serviceType.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ServicesPrimary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = "${pkg.durationMins} min",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent.textMuted
                )
            }
            Text(
                text = pkg.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = accent.textPrimary,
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
                        style = PriceTextStyle,
                        color = accent.textPrimary
                    )
                    if (pkg.mrp > pkg.price) {
                        Text(
                            text = formatRupees(pkg.mrp),
                            style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                            color = accent.textMuted
                        )
                    }
                }
                Surface(
                    color = ServicesPrimary,
                    shape = RoundedCornerShape(QuickiRadius.pill)
                ) {
                    Text(
                        text = "Book",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ServiceProviderListRow(
    provider: ServiceProvider,
    onClick: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("provider_card_${provider.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StoreVisualTile(
                imageKey = provider.imageKey ?: provider.serviceType.lowercase(),
                accentHex = provider.accentHex ?: "#4F46E5",
                iconSize = 26.dp,
                cornerRadius = QuickiRadius.image,
                modifier = Modifier.size(72.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = provider.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (provider.verified) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = "Verified pro",
                            tint = ServicesPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = if (provider.experienceYears > 0L) "${provider.serviceTypeLabel} · ${provider.experienceYears} yrs exp"
                    else provider.serviceTypeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = accent.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (provider.rating > 0.0 || provider.priceStart > 0L) {
                    Spacer(Modifier.height(5.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (provider.rating > 0.0) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = accent.offer, modifier = Modifier.size(14.dp))
                            Text(
                                text = String.format("%.1f", provider.rating),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = accent.textPrimary
                            )
                        }
                        if (provider.priceStart > 0L) {
                            if (provider.rating > 0.0) Text("·", color = accent.textMuted)
                            Text(
                                text = "From ${formatRupees(provider.priceStart)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = ServicesPrimary
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                onClick = onClick,
                color = ServicesPrimary,
                shape = RoundedCornerShape(QuickiRadius.pill),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(
                    text = "Book",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
        HorizontalDivider(
            color = accent.divider,
            modifier = Modifier.padding(start = QuickiSpacing.screenHorizontal + 84.dp, end = QuickiSpacing.screenHorizontal)
        )
    }
}
