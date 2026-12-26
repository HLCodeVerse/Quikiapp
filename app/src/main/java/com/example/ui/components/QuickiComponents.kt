package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.LunchDining
import androidx.compose.material.icons.filled.Plumbing
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RiceBowl
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TempleHindu
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.CircularProgressIndicator
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.core.formatRupees
import com.example.core.parseHexColor
import com.example.data.model.AppConfig
import com.example.data.model.CartState
import com.example.data.model.ServiceType
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.NonVegRed
import com.example.ui.theme.OfferGold
import com.example.ui.theme.OfferGoldText
import com.example.ui.theme.RatingGreen
import com.example.ui.theme.VegGreen

@Composable
fun VegIndicator(veg: Boolean, modifier: Modifier = Modifier, size: Dp = 16.dp) {
    val color = if (veg) VegGreen else NonVegRed
    Box(
        modifier = modifier
            .size(size)
            .border(1.5.dp, color, RoundedCornerShape(3.dp))
            .background(Color.White, RoundedCornerShape(3.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (veg) {
            Canvas(modifier = Modifier.size(size * 0.52f)) {
                drawCircle(color = color)
            }
        } else {
            Canvas(modifier = Modifier.size(size * 0.52f)) {
                val p = Path().apply {
                    moveTo(this@Canvas.size.width / 2f, 0f)
                    lineTo(this@Canvas.size.width, this@Canvas.size.height)
                    lineTo(0f, this@Canvas.size.height)
                    close()
                }
                drawPath(p, color = color)
            }
        }
    }
}

@Composable
fun RatingBadge(rating: Double, modifier: Modifier = Modifier, compact: Boolean = false) {
    Surface(
        modifier = modifier,
        color = RatingGreen,
        shape = RoundedCornerShape(6.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 6.dp else 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = String.format("%.1f", rating),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(11.dp)
            )
        }
    }
}

@Composable
fun OfferPill(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = OfferGold,
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = OfferGoldText,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun QuantityStepper(
    quantity: Int,
    maxStock: Int,
    onAdd: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "qty"
) {
    val accent = LocalQuickiAccent.current
    if (quantity <= 0) {
        Surface(
            modifier = modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(50))
                .clickable(enabled = maxStock > 0, onClick = onAdd)
                .testTag("${testTagPrefix}_add"),
            color = if (maxStock > 0) accent.tint else accent.surfaceSoft,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, if (maxStock > 0) accent.primary.copy(alpha = 0.4f) else accent.border)
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (maxStock > 0) "ADD" else "OUT",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (maxStock > 0) accent.primary else accent.textMuted
                )
            }
        }
    } else {
        Surface(
            modifier = modifier.height(32.dp),
            color = accent.primary,
            shape = RoundedCornerShape(50),
            shadowElevation = 2.dp
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(horizontal = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onRemove)
                        .testTag("${testTagPrefix}_minus"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity", tint = Color.White, modifier = Modifier.size(16.dp))
                }
                Text(
                    text = quantity.toString(),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(enabled = quantity < maxStock, onClick = onAdd)
                        .testTag("${testTagPrefix}_plus"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = "Increase quantity",
                        tint = if (quantity < maxStock) Color.White else Color.White.copy(alpha = 0.4f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun StickyCartBar(
    cart: CartState,
    config: AppConfig,
    onOpenCart: () -> Unit,
    modifier: Modifier = Modifier,
    availableCoins: Long = 0L
) {
    val accent = LocalQuickiAccent.current
    AnimatedVisibility(
        visible = !cart.empty,
        enter = slideInVertically(tween(200)) { it } + fadeIn(tween(200)),
        exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(200)),
        modifier = modifier
    ) {
        Surface(
            onClick = onOpenCart,
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF111827),
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            modifier = modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .semantics { role = Role.Button }
                .testTag("sticky_cart_bar")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accent.primary.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.45f)),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${cart.itemCount}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = cart.storeName.ifBlank { "${cart.itemCount} item${if (cart.itemCount > 1) "s" else ""} in cart" },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${cart.itemCount} item${if (cart.itemCount > 1) "s" else ""}  •  ${formatRupees(cart.payableTotal(config, availableCoins))}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accent.primary
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "View Cart",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open cart",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Single shared shimmer Brush driver so every skeleton card on screen animates
 * off one infinite transition instead of spawning dozens of concurrent animations.
 */
@Composable
fun rememberShimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "quicki_shimmer")
    val x by transition.animateFloat(
        initialValue = -350f,
        targetValue = 1100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "quicki_shimmer_x"
    )
    return remember(x) {
        Brush.linearGradient(
            colors = listOf(Color(0xFFECEEF3), Color(0xFFF8F9FC), Color(0xFFECEEF3)),
            start = Offset(x, 0f),
            end = Offset(x + 320f, 140f)
        )
    }
}

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
    brush: Brush? = null
) {
    val effectiveBrush = brush ?: rememberShimmerBrush()
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(effectiveBrush)
    )
}

@Composable
fun QuickiLoaderPill(
    label: String = "Refreshing...",
    modifier: Modifier = Modifier
) {
    val accent = LocalQuickiAccent.current
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, accent.divider),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CircularProgressIndicator(
                color = accent.primary,
                strokeWidth = 2.dp,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = accent.textPrimary
            )
        }
    }
}

@Composable
fun ListLoadingSkeleton(count: Int = 4, modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(count) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = BorderStroke(1.dp, Color(0xFFEEEFF4))
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    ShimmerBox(modifier = Modifier.size(72.dp), cornerRadius = 12.dp, brush = brush)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ShimmerBox(modifier = Modifier.fillMaxWidth(0.65f).height(16.dp), cornerRadius = 6.dp, brush = brush)
                        ShimmerBox(modifier = Modifier.fillMaxWidth(0.9f).height(12.dp), cornerRadius = 6.dp, brush = brush)
                        ShimmerBox(modifier = Modifier.fillMaxWidth(0.42f).height(12.dp), cornerRadius = 6.dp, brush = brush)
                    }
                }
            }
        }
    }
}

@Composable
fun HomeLoadingSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Banner skeleton
        ShimmerBox(
            modifier = Modifier.fillMaxWidth().height(152.dp),
            cornerRadius = 18.dp,
            brush = brush
        )
        // Circular categories skeleton row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            repeat(5) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(brush)
                    )
                    ShimmerBox(modifier = Modifier.width(48.dp).height(10.dp), cornerRadius = 5.dp, brush = brush)
                }
            }
        }
        // Horizontal restaurant cards skeleton
        ShimmerBox(modifier = Modifier.width(140.dp).height(18.dp), cornerRadius = 6.dp, brush = brush)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(2) {
                ShimmerBox(modifier = Modifier.width(248.dp).height(156.dp), cornerRadius = 16.dp, brush = brush)
            }
        }
        // List rows skeleton
        repeat(2) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ShimmerBox(modifier = Modifier.size(80.dp), cornerRadius = 14.dp, brush = brush)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShimmerBox(modifier = Modifier.fillMaxWidth(0.7f).height(15.dp), cornerRadius = 6.dp, brush = brush)
                    ShimmerBox(modifier = Modifier.fillMaxWidth(0.5f).height(12.dp), cornerRadius = 6.dp, brush = brush)
                    ShimmerBox(modifier = Modifier.fillMaxWidth(0.35f).height(11.dp), cornerRadius = 6.dp, brush = brush)
                }
            }
        }
    }
}

@Composable
fun CategoriesLoadingSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ShimmerBox(modifier = Modifier.width(168.dp).height(18.dp), cornerRadius = 6.dp, brush = brush)
        repeat(2) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(3) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ShimmerBox(modifier = Modifier.fillMaxWidth().height(92.dp), cornerRadius = 16.dp, brush = brush)
                        ShimmerBox(modifier = Modifier.fillMaxWidth(0.72f).height(12.dp), cornerRadius = 5.dp, brush = brush)
                    }
                }
            }
        }
        ShimmerBox(modifier = Modifier.width(140.dp).height(18.dp), cornerRadius = 6.dp, brush = brush)
        repeat(3) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ShimmerBox(modifier = Modifier.size(72.dp), cornerRadius = 12.dp, brush = brush)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShimmerBox(modifier = Modifier.fillMaxWidth(0.68f).height(14.dp), cornerRadius = 6.dp, brush = brush)
                    ShimmerBox(modifier = Modifier.fillMaxWidth(0.45f).height(12.dp), cornerRadius = 6.dp, brush = brush)
                }
            }
        }
    }
}

@Composable
fun SearchLoadingSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ShimmerBox(modifier = Modifier.width(130.dp).height(16.dp), cornerRadius = 6.dp, brush = brush)
        repeat(4) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ShimmerBox(modifier = Modifier.size(68.dp), cornerRadius = 14.dp, brush = brush)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    ShimmerBox(modifier = Modifier.fillMaxWidth(0.62f).height(15.dp), cornerRadius = 6.dp, brush = brush)
                    ShimmerBox(modifier = Modifier.fillMaxWidth(0.4f).height(12.dp), cornerRadius = 6.dp, brush = brush)
                }
                ShimmerBox(modifier = Modifier.size(34.dp), cornerRadius = 17.dp, brush = brush)
            }
        }
    }
}

@Composable
fun MenuLoadingSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Circular category thumbnails skeleton
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(5) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.size(58.dp).clip(CircleShape).background(brush))
                    ShimmerBox(modifier = Modifier.width(44.dp).height(10.dp), cornerRadius = 5.dp, brush = brush)
                }
            }
        }
        ShimmerBox(modifier = Modifier.width(120.dp).height(16.dp), cornerRadius = 6.dp, brush = brush)
        repeat(4) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ShimmerBox(modifier = Modifier.size(72.dp), cornerRadius = 14.dp, brush = brush)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShimmerBox(modifier = Modifier.fillMaxWidth(0.68f).height(14.dp), cornerRadius = 6.dp, brush = brush)
                    ShimmerBox(modifier = Modifier.fillMaxWidth(0.85f).height(11.dp), cornerRadius = 5.dp, brush = brush)
                    ShimmerBox(modifier = Modifier.width(56.dp).height(14.dp), cornerRadius = 5.dp, brush = brush)
                }
                ShimmerBox(modifier = Modifier.size(32.dp), cornerRadius = 16.dp, brush = brush)
            }
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val accent = LocalQuickiAccent.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.size(76.dp),
            shape = CircleShape,
            color = accent.tint
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = accent.primary, modifier = Modifier.size(34.dp))
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = accent.textMuted,
            textAlign = TextAlign.Center
        )
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(Modifier.height(18.dp))
            PrimaryButton(
                text = actionLabel,
                onClick = onAction,
                testTag = "empty_state_action",
                modifier = Modifier.fillMaxWidth(0.72f)
            )
        }
    }
}

@Composable
fun ErrorStateView(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalQuickiAccent.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(72.dp),
            shape = CircleShape,
            color = accent.error.copy(alpha = 0.1f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.CloudOff, contentDescription = null, tint = accent.error, modifier = Modifier.size(32.dp))
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("Something went wrong", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = accent.textMuted,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        PrimaryButton(
            text = "Retry",
            onClick = onRetry,
            leadingIcon = Icons.Filled.Refresh,
            testTag = "error_retry_button",
            modifier = Modifier.fillMaxWidth(0.6f)
        )
    }
}

fun serviceTypeIcon(type: ServiceType): ImageVector = when (type) {
    ServiceType.ELECTRICIAN -> Icons.Filled.Bolt
    ServiceType.PLUMBER -> Icons.Filled.Plumbing
    ServiceType.AC_REPAIR -> Icons.Filled.AcUnit
    ServiceType.SALON -> Icons.Filled.ContentCut
    ServiceType.CLEANING -> Icons.Filled.CleaningServices
    ServiceType.PANDIT -> Icons.Filled.TempleHindu
}

fun catalogIconForKey(imageKey: String?): ImageVector = when (imageKey?.lowercase()) {
    "food_biryani", "food_rice" -> Icons.Filled.RiceBowl
    "food_dosa", "food_idli", "food_roll" -> Icons.Filled.LunchDining
    "food_chai" -> Icons.Filled.LocalCafe
    "food_dessert" -> Icons.Filled.Spa
    "food_curry", "food_dal", "food_paneer", "food_naan", "food_tandoor", "food_tikka" -> Icons.Filled.Restaurant
    "groc_fresh", "groc_veg", "groc_fruit" -> Icons.Filled.Eco
    "groc_dairy", "groc_bakery", "groc_pantry", "groc_snack", "groc_bev", "groc_home" -> Icons.Filled.ShoppingBasket
    "electrician" -> Icons.Filled.Bolt
    "plumber" -> Icons.Filled.Plumbing
    "ac_repair" -> Icons.Filled.AcUnit
    "salon" -> Icons.Filled.ContentCut
    "cleaning" -> Icons.Filled.CleaningServices
    "pandit" -> Icons.Filled.TempleHindu
    else -> Icons.Filled.Fastfood
}

@Composable
fun bannerDrawableRes(imageKey: String): Int = 0

fun photoDrawableForKey(imageKey: String?): Int? = null

@Composable
fun CategoryThumbnailImage(
    imageKey: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    imageUrl: String? = null
) {
    val accent = LocalQuickiAccent.current
    val photoRes = photoDrawableForKey(imageKey)
    val hasRemote = !imageUrl.isNullOrBlank()
    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = accent.tint,
        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.16f)),
        modifier = modifier
    ) {
        if (hasRemote || photoRes != null) {
            QuickiShowcaseImage(
                drawableRes = photoRes ?: 0,
                imageUrl = imageUrl,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = catalogIconForKey(imageKey),
                    contentDescription = contentDescription,
                    tint = accent.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun QuickiShowcaseImage(
    drawableRes: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    imageUrl: String? = null
) {
    if (LocalInspectionMode.current) {
        Box(
            modifier = modifier.background(LocalQuickiAccent.current.tint),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Restaurant, contentDescription = contentDescription, tint = LocalQuickiAccent.current.primary)
        }
    } else {
        val cleanUrl = remember(imageUrl) {
            val raw = imageUrl?.trim()?.takeIf { it.isNotBlank() } ?: return@remember null
            when {
                raw.contains("images.unsplash.com") -> {
                    val base = raw.substringBefore("?")
                    "$base?auto=format&fit=crop&w=480&q=75"
                }
                raw.contains("ik.imagekit.io") && !raw.contains("tr=") -> {
                    val sep = if (raw.contains("?")) "&" else "?"
                    "$raw${sep}tr=w-480,q-75"
                }
                else -> raw
            }
        }
        if (cleanUrl == null && drawableRes == 0) {
            Box(
                modifier = modifier.background(LocalQuickiAccent.current.surfaceSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Restaurant,
                    contentDescription = contentDescription,
                    tint = LocalQuickiAccent.current.textMuted.copy(alpha = 0.45f),
                    modifier = Modifier.size(22.dp)
                )
            }
        } else {
            val context = LocalContext.current
            val modelData: Any = cleanUrl ?: drawableRes
            val request = remember(modelData, drawableRes) {
                ImageRequest.Builder(context)
                    .data(modelData)
                    .apply {
                        if (drawableRes != 0) {
                            fallback(drawableRes)
                            error(drawableRes)
                        }
                    }
                    .crossfade(false)
                    .allowHardware(true)
                    .size(480)
                    .precision(Precision.INEXACT)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
    }
}

@Composable
fun StoreVisualTile(
    imageKey: String?,
    accentHex: String?,
    modifier: Modifier = Modifier,
    iconSize: Dp = 30.dp,
    cornerRadius: Dp = 12.dp,
    usePhotoBackdrop: Boolean = true,
    imageUrl: String? = null
) {
    val fallback = LocalQuickiAccent.current.primary
    val base = remember(accentHex, fallback) { parseHexColor(accentHex, fallback) }
    val photoRes = remember(imageKey, usePhotoBackdrop) { if (usePhotoBackdrop) photoDrawableForKey(imageKey) else null }
    val hasRemote = usePhotoBackdrop && !imageUrl.isNullOrBlank()
    val baseBrush = remember(base) {
        Brush.linearGradient(colors = listOf(base.copy(alpha = 0.9f), base.copy(alpha = 0.62f)))
    }
    val overlayBrush = remember(base) {
        Brush.verticalGradient(colors = listOf(base.copy(alpha = 0.18f), Color.Black.copy(alpha = 0.42f)))
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(baseBrush),
        contentAlignment = Alignment.Center
    ) {
        if (hasRemote || photoRes != null) {
            QuickiShowcaseImage(
                drawableRes = photoRes ?: 0,
                imageUrl = imageUrl,
                contentDescription = imageKey ?: "Quiki showcase",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = catalogIconForKey(imageKey),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
fun QuickiBannerImageCard(
    imageKey: String,
    badge: String?,
    title: String,
    subtitle: String,
    ctaLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    imageUrl: String? = null
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(166.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("banner_card_$imageKey")
    ) {
        QuickiShowcaseImage(
            drawableRes = bannerDrawableRes(imageKey),
            imageUrl = imageUrl,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color.Black.copy(alpha = 0.68f),
                        0.58f to Color.Black.copy(alpha = 0.28f),
                        1.0f to Color.Transparent
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (!badge.isNullOrBlank()) {
                OfferPill(text = badge)
            } else {
                Spacer(Modifier.height(4.dp))
            }
            Column(modifier = Modifier.fillMaxWidth(0.68f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = ctaLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF1C1C28),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun QuickiTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    Surface(color = Color.White, shadowElevation = 0.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("top_bar_back")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        modifier = Modifier.size(22.dp),
                        tint = Color(0xFF1C1C28)
                    )
                }
            } else {
                Spacer(Modifier.width(8.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalQuickiAccent.current.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailing != null) trailing()
        }
    }
}
