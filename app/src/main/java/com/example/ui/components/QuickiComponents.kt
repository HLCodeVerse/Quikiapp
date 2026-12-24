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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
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
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = maxStock > 0, onClick = onAdd)
                .testTag("${testTagPrefix}_add"),
            color = if (maxStock > 0) Color.White else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(10.dp),
            shadowElevation = if (maxStock > 0) 2.dp else 0.dp,
            border = BorderStroke(1.dp, if (maxStock > 0) GroceryPrimary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline)
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (maxStock > 0) "ADD" else "OUT",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (maxStock > 0) GroceryPrimary else accent.textMuted
                )
            }
        }
    } else {
        Surface(
            modifier = modifier,
            color = GroceryPrimary,
            shape = RoundedCornerShape(10.dp),
            shadowElevation = 2.dp
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onRemove)
                        .testTag("${testTagPrefix}_minus"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity", tint = Color.White, modifier = Modifier.size(16.dp))
                }
                Text(
                    text = quantity.toString(),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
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
    availableCoins: Long = 50L
) {
    AnimatedVisibility(
        visible = !cart.empty,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenCart)
                .testTag("sticky_cart_bar"),
            color = GroceryPrimary,
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${cart.itemCount} item${if (cart.itemCount > 1) "s" else ""} • ${formatRupees(cart.payableTotal(config, availableCoins))}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                    Text(
                        text = cart.storeName,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = Color.White.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "View Cart",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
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

@Composable
fun ShimmerBox(modifier: Modifier = Modifier, cornerRadius: Dp = 12.dp) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val x by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmer_x"
    )
    val brush = Brush.linearGradient(
        colors = listOf(Color(0xFFECECF2), Color(0xFFF6F6FA), Color(0xFFECECF2)),
        start = Offset(x, 0f),
        end = Offset(x + 280f, 120f)
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(brush)
    )
}

@Composable
fun ListLoadingSkeleton(count: Int = 4, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(count) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    ShimmerBox(modifier = Modifier.size(72.dp), cornerRadius = 12.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ShimmerBox(modifier = Modifier.fillMaxWidth(0.65f).height(16.dp), cornerRadius = 6.dp)
                        ShimmerBox(modifier = Modifier.fillMaxWidth(0.9f).height(12.dp), cornerRadius = 6.dp)
                        ShimmerBox(modifier = Modifier.fillMaxWidth(0.4f).height(12.dp), cornerRadius = 6.dp)
                    }
                }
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
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                modifier = Modifier.testTag("empty_state_action")
            ) {
                Text(actionLabel)
            }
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
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("error_retry_button")
        ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Retry")
        }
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
fun bannerDrawableRes(imageKey: String): Int = when (imageKey.lowercase()) {
    "banner_food", "food_showcase" -> R.drawable.img_banner_food
    "food_platter" -> R.drawable.img_food_showcase
    "banner_grocery", "grocery_showcase" -> R.drawable.img_banner_grocery
    "grocery_crate" -> R.drawable.img_grocery_showcase
    "banner_services", "services_showcase" -> R.drawable.img_banner_services
    else -> R.drawable.img_banner_food
}

fun photoDrawableForKey(imageKey: String?): Int? = when (imageKey?.lowercase()) {
    "food_biryani", "food_rice" -> R.drawable.img_cat_biryani
    "food_platter" -> R.drawable.img_food_showcase
    "food_curry", "food_dal", "food_paneer", "food_naan", "food_tandoor", "food_tikka" -> R.drawable.img_cat_north_indian
    "food_dosa", "food_idli" -> R.drawable.img_cat_south_indian
    "food_chai", "food_roll" -> R.drawable.img_cat_chai_snacks
    "food_dessert" -> R.drawable.img_cat_desserts
    "banner_food" -> R.drawable.img_banner_food
    "groc_veg", "groc_fruit", "groc_fresh" -> R.drawable.img_cat_produce
    "grocery_crate" -> R.drawable.img_grocery_showcase
    "groc_dairy", "groc_bakery" -> R.drawable.img_cat_dairy_bakery
    "groc_pantry", "groc_snack" -> R.drawable.img_cat_staples_snacks
    "groc_bev", "groc_home" -> R.drawable.img_cat_beverages_home
    "banner_grocery" -> R.drawable.img_banner_grocery
    "electrician" -> R.drawable.img_cat_electrician
    "plumber" -> R.drawable.img_cat_plumber
    "ac_repair" -> R.drawable.img_cat_ac_repair
    "salon" -> R.drawable.img_cat_salon
    "cleaning" -> R.drawable.img_cat_cleaning
    "pandit" -> R.drawable.img_cat_pandit
    "banner_services" -> R.drawable.img_banner_services
    else -> null
}

@Composable
fun CategoryThumbnailImage(
    imageKey: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp
) {
    val accent = LocalQuickiAccent.current
    val photoRes = photoDrawableForKey(imageKey)
    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = accent.tint,
        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.16f)),
        modifier = modifier
    ) {
        if (photoRes != null) {
            QuickiShowcaseImage(
                drawableRes = photoRes,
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
    contentScale: ContentScale = ContentScale.Crop
) {
    if (LocalInspectionMode.current) {
        Box(
            modifier = modifier.background(LocalQuickiAccent.current.tint),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Restaurant, contentDescription = contentDescription, tint = LocalQuickiAccent.current.primary)
        }
    } else {
        AsyncImage(
            model = drawableRes,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}

@Composable
fun StoreVisualTile(
    imageKey: String?,
    accentHex: String?,
    modifier: Modifier = Modifier,
    iconSize: Dp = 30.dp,
    cornerRadius: Dp = 12.dp,
    usePhotoBackdrop: Boolean = true
) {
    val fallback = LocalQuickiAccent.current.primary
    val base = parseHexColor(accentHex, fallback)
    val photoRes = if (usePhotoBackdrop) photoDrawableForKey(imageKey) else null
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(base.copy(alpha = 0.9f), base.copy(alpha = 0.62f))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (photoRes != null) {
            QuickiShowcaseImage(
                drawableRes = photoRes,
                contentDescription = imageKey ?: "Quicki showcase",
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(base.copy(alpha = 0.22f), Color.Black.copy(alpha = 0.45f))
                        )
                    )
            )
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.35f),
                modifier = Modifier.size((iconSize + 14.dp))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = catalogIconForKey(imageKey),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(iconSize * 0.78f)
                    )
                }
            }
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
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(166.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("banner_card_$imageKey")
    ) {
        Image(
            painter = painterResource(id = bannerDrawableRes(imageKey)),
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
