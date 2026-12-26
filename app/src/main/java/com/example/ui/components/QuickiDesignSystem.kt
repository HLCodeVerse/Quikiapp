package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatRupees
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.PriceTextStyle
import com.example.ui.theme.QuickiRadius
import com.example.ui.theme.QuickiSpacing

/**
 * Full-width 52dp pill primary button with 200ms press scale (.97) and active accent gradient.
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    useGradient: Boolean = true,
    containerColor: Color? = null,
    testTag: String? = null
) {
    val accent = LocalQuickiAccent.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !loading) 0.97f else 1f,
        animationSpec = tween(200),
        label = "primary_btn_scale"
    )
    val baseModifier = modifier
        .fillMaxWidth()
        .height(QuickiSpacing.buttonHeight)
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clip(RoundedCornerShape(QuickiRadius.pill))
        .let { if (testTag != null) it.testTag(testTag) else it }

    val bgBrush = when {
        !enabled -> SolidColor(accent.border)
        containerColor != null -> SolidColor(containerColor)
        useGradient -> accent.primaryGradient
        else -> SolidColor(accent.primary)
    }

    Box(
        modifier = baseModifier
            .background(bgBrush)
            .clickable(
                enabled = enabled && !loading,
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(color = Color.White.copy(alpha = 0.25f)),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                if (leadingIcon != null) {
                    Icon(leadingIcon, contentDescription = null, tint = if (enabled) Color.White else accent.textMuted, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (enabled) Color.White else accent.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (trailingIcon != null) {
                    Icon(trailingIcon, contentDescription = null, tint = if (enabled) Color.White else accent.textMuted, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

/**
 * Full-width 52dp pill outlined secondary button with 200ms press scale (.97).
 */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    strokeColor: Color? = null,
    textColor: Color? = null,
    testTag: String? = null
) {
    val accent = LocalQuickiAccent.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.97f else 1f,
        animationSpec = tween(200),
        label = "secondary_btn_scale"
    )
    val effectiveStroke = strokeColor ?: accent.primary
    val effectiveText = textColor ?: accent.primary

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(QuickiRadius.pill),
        color = Color.White,
        border = BorderStroke(1.5.dp, if (enabled) effectiveStroke else accent.border),
        interactionSource = interaction,
        modifier = modifier
            .fillMaxWidth()
            .height(QuickiSpacing.buttonHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .let { if (testTag != null) it.testTag(testTag) else it }
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 20.dp)) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) effectiveText else accent.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Compact grey pill quantity stepper (− 1 +) with animated number transition and 48dp accessible hit targets.
 */
@Composable
fun QtyStepper(
    quantity: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
    maxQuantity: Int = 99,
    testTagPrefix: String = "qty_stepper"
) {
    val accent = LocalQuickiAccent.current
    Surface(
        modifier = modifier.height(32.dp),
        color = accent.tint,
        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.28f)),
        shape = RoundedCornerShape(QuickiRadius.pill)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 2.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDecrement)
                    .testTag("${testTagPrefix}_minus"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Remove,
                    contentDescription = "Decrease quantity",
                    tint = accent.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            AnimatedContent(
                targetState = quantity,
                transitionSpec = { fadeIn(tween(120)) togetherWith fadeOut(tween(120)) },
                label = "qty_number"
            ) { q ->
                Text(
                    text = q.toString(),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = accent.primary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.width(22.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(enabled = quantity < maxQuantity, onClick = onIncrement)
                    .testTag("${testTagPrefix}_plus"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = "Increase quantity",
                    tint = if (quantity < maxQuantity) accent.primary else accent.textMuted.copy(alpha = 0.4f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * 28dp visual accent square with white +, wrapped in a 48dp minimum accessible touch target.
 */
@Composable
fun AddButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String = "Add item",
    testTag: String? = null
) {
    val accent = LocalQuickiAccent.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.92f else 1f,
        animationSpec = tween(160),
        label = "add_btn_scale"
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, onClick = onClick)
            .let { if (testTag != null) it.testTag(testTag) else it },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = if (enabled) accent.primary else accent.border,
            shape = CircleShape,
            shadowElevation = if (enabled) 2.dp else 0.dp,
            modifier = Modifier.size(28.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = contentDescription,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Clean centered TopBar with back arrow, centered title (18/700), and optional trailing action.
 */
@Composable
fun TopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
    showBottomDivider: Boolean = false
) {
    val accent = LocalQuickiAccent.current
    Surface(color = Color.White, modifier = modifier.fillMaxWidth()) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 4.dp)
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .testTag("top_bar_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = accent.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = accent.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 56.dp)
                )
                if (trailing != null) {
                    Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                        trailing()
                    }
                }
            }
            if (showBottomDivider) {
                HorizontalDivider(color = accent.divider, thickness = 1.dp)
            }
        }
    }
}

/**
 * Grey borderless SearchBar (14dp radius) with optional click-to-open mode or editable mode + Veg toggle.
 */
@Composable
fun QuickiSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search for restaurants, cuisines...",
    onClickInsteadOfEdit: (() -> Unit)? = null,
    showVegToggle: Boolean = false,
    vegOnly: Boolean = false,
    onToggleVeg: (() -> Unit)? = null,
    testTag: String = "quicki_search_bar"
) {
    val accent = LocalQuickiAccent.current
    Surface(
        color = accent.surfaceSoft,
        shape = RoundedCornerShape(QuickiRadius.input),
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .let {
                if (onClickInsteadOfEdit != null) {
                    it
                        .clip(RoundedCornerShape(QuickiRadius.input))
                        .semantics {
                            role = Role.Button
                            contentDescription = placeholder
                        }
                        .clickable(onClick = onClickInsteadOfEdit)
                } else it
            }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = if (showVegToggle) 8.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = accent.textMuted,
                modifier = Modifier.size(20.dp)
            )
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (onClickInsteadOfEdit != null) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = accent.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    if (query.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = accent.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = accent.textPrimary),
                        cursorBrush = SolidColor(accent.primary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            if (showVegToggle && onToggleVeg != null) {
                Surface(
                    onClick = onToggleVeg,
                    shape = RoundedCornerShape(QuickiRadius.pill),
                    color = if (vegOnly) accent.success.copy(alpha = 0.14f) else Color.White,
                    border = BorderStroke(1.dp, if (vegOnly) accent.success else accent.divider),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("search_veg_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        VegIndicator(veg = true, size = 12.dp)
                        Text(
                            text = "Veg",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (vegOnly) accent.success else accent.textMuted
                        )
                    }
                }
            }
        }
    }
}

/**
 * Circular category thumbnail with soft ring and concise label below.
 */
@Composable
fun CategoryCircle(
    label: String,
    imageKey: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    size: Dp = 62.dp,
    badgeCount: Int = 0,
    iconOverride: ImageVector? = null,
    imageUrl: String? = null
) {
    val accent = LocalQuickiAccent.current
    val hasRemote = iconOverride == null && !imageUrl.isNullOrBlank()
    val photoRes = remember(imageKey, iconOverride) {
        if (iconOverride == null) photoDrawableForKey(imageKey) else null
    }
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.05f else 1f,
        animationSpec = tween(180),
        label = "cat_circle_scale"
    )
    Column(
        modifier = modifier
            .width(size + 12.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        ) {
            Surface(
                shape = CircleShape,
                color = if (selected) accent.tint else accent.surfaceSoft,
                border = if (selected) BorderStroke(2.5.dp, accent.primary) else BorderStroke(1.dp, accent.divider),
                modifier = Modifier.fillMaxSize()
            ) {
                if (hasRemote || photoRes != null) {
                    QuickiShowcaseImage(
                        drawableRes = photoRes ?: 0,
                        imageUrl = imageUrl,
                        contentDescription = label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (selected) Modifier.padding(2.5.dp).clip(CircleShape) else Modifier)
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = iconOverride ?: catalogIconForKey(imageKey),
                            contentDescription = label,
                            tint = if (selected) accent.primary else accent.textPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
            if (badgeCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = if (selected) accent.primary else Color(0xFF1F242B),
                    border = BorderStroke(1.5.dp, Color.White),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (badgeCount > 99) "99" else badgeCount.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                fontSize = 11.5.sp
            ),
            color = if (selected) accent.primary else accent.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Full-width dark photo restaurant card matching IMAGE 2 (gradient scrim, brand badge, name, rating, ETA, heart).
 */
@Composable
fun RestaurantCard(
    name: String,
    imageKey: String?,
    rating: Double,
    ratingCountLabel: String,
    etaLabel: String,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    offerBadge: String? = null,
    subtitle: String? = null,
    testTag: String? = null,
    imageUrl: String? = null
) {
    val accent = LocalQuickiAccent.current
    val photoRes = remember(imageKey) { photoDrawableForKey(imageKey) }
    val scrimBrush = remember {
        Brush.verticalGradient(
            0.0f to Color.Black.copy(alpha = 0.14f),
            0.48f to Color.Black.copy(alpha = 0.26f),
            1.0f to Color.Black.copy(alpha = 0.84f)
        )
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(RoundedCornerShape(QuickiRadius.card))
            .background(Color(0xFF1F1D1B))
            .border(1.dp, Color.Black.copy(alpha = 0.06f), RoundedCornerShape(QuickiRadius.card))
            .clickable(onClick = onClick)
            .let { if (testTag != null) it.testTag(testTag) else it }
    ) {
        if (!imageUrl.isNullOrBlank() || photoRes != null) {
            QuickiShowcaseImage(
                drawableRes = photoRes ?: 0,
                imageUrl = imageUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        // Rich dark gradient scrim behind text for crisp legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimBrush)
        )
        // Top row: optional offer badge + favorite heart (48dp touch target)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!offerBadge.isNullOrBlank()) {
                OfferPill(text = offerBadge)
            } else {
                Spacer(Modifier.width(1.dp))
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onToggleFavorite)
                    .testTag("fav_${name.lowercase().replace(" ", "_")}"),
                contentAlignment = Alignment.Center
            ) {
                Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.40f), modifier = Modifier.size(34.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = if (isFavorite) "Remove from favourites" else "Save to favourites",
                            tint = if (isFavorite) accent.danger else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
        // Bottom row: restaurant name + subtitle + rating + ETA
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .padding(14.dp)
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (rating > 0.0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = accent.offer,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = String.format("%.1f", rating),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        if (ratingCountLabel.isNotBlank()) {
                            Text(
                                text = "($ratingCountLabel)",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                if (etaLabel.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.86f),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = etaLabel,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean divider-based DishRow matching IMAGE 2: 72dp 14dp-rounded image, veg dot, name, price, AddButton or QtyStepper.
 */
@Composable
fun DishRow(
    name: String,
    price: Long,
    veg: Boolean,
    imageKey: String?,
    quantity: Int,
    onAdd: () -> Unit,
    onDecrement: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    showDivider: Boolean = true,
    inStock: Boolean = true,
    imageUrl: String? = null
) {
    val accent = LocalQuickiAccent.current
    val photoRes = photoDrawableForKey(imageKey)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(Color.White)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(QuickiRadius.image),
                color = accent.tint,
                modifier = Modifier.size(72.dp)
            ) {
                if (!imageUrl.isNullOrBlank() || photoRes != null) {
                    QuickiShowcaseImage(
                        drawableRes = photoRes ?: 0,
                        imageUrl = imageUrl,
                        contentDescription = name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = catalogIconForKey(imageKey),
                            contentDescription = name,
                            tint = accent.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VegIndicator(veg = veg, size = 13.dp)
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = accent.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!description.isNullOrBlank()) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = accent.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = formatRupees(price),
                    style = PriceTextStyle,
                    color = accent.textPrimary
                )
            }
            if (!inStock) {
                Text(
                    text = "Sold out",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = accent.textMuted
                )
            } else if (quantity > 0) {
                QtyStepper(
                    quantity = quantity,
                    onDecrement = onDecrement,
                    onIncrement = onAdd
                )
            } else {
                AddButton(
                    onClick = onAdd,
                    contentDescription = "Add $name"
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(
                color = accent.divider,
                modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal)
            )
        }
    }
}

/**
 * Clean BillSummary receipt component matching IMAGE 2 Cart & Checkout.
 */
@Composable
fun BillSummary(
    itemTotal: Int,
    deliveryFee: Int,
    platformFee: Int,
    grandTotal: Int,
    modifier: Modifier = Modifier,
    couponDiscount: Int = 0,
    coinDiscount: Int = 0,
    packingFee: Int = 0,
    taxAmount: Int = 0,
    tipAmount: Int = 0,
    title: String? = null
) {
    val accent = LocalQuickiAccent.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = accent.textPrimary
            )
        }
        BillLine("Item Total", formatRupees(itemTotal))
        BillLine(
            "Delivery Fee",
            if (deliveryFee == 0) "FREE" else formatRupees(deliveryFee),
            valueColor = if (deliveryFee == 0) accent.success else accent.textPrimary
        )
        BillLine("Platform Fee", formatRupees(platformFee))
        if (taxAmount > 0) {
            BillLine("Taxes & GST", formatRupees(taxAmount))
        }
        if (tipAmount > 0) {
            BillLine("Delivery Partner Tip", formatRupees(tipAmount))
        }
        if (couponDiscount > 0) {
            BillLine("Coupon Discount", "-${formatRupees(couponDiscount)}", valueColor = accent.success)
        }
        if (coinDiscount > 0) {
            BillLine("Quiki Coins Used", "-${formatRupees(coinDiscount)}", valueColor = accent.success)
        }
        HorizontalDivider(color = accent.divider, thickness = 1.dp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Total",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = accent.textPrimary
            )
            Text(
                text = formatRupees(grandTotal),
                style = PriceTextStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.ExtraBold),
                color = accent.textPrimary
            )
        }
    }
}

@Composable
private fun BillLine(label: String, value: String, valueColor: Color? = null) {
    val accent = LocalQuickiAccent.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = accent.textMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor ?: accent.textPrimary
        )
    }
}

/**
 * Horizontal order status stepper: Placed → Preparing → Out for Delivery → Delivered.
 */
@Composable
fun StatusStepper(
    steps: List<String>,
    activeIndex: Int,
    modifier: Modifier = Modifier
) {
    val accent = LocalQuickiAccent.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        steps.forEachIndexed { index, label ->
            val completed = index <= activeIndex
            val isLast = index == steps.lastIndex
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .background(
                                when {
                                    index == 0 -> Color.Transparent
                                    index <= activeIndex -> accent.primary
                                    else -> accent.divider
                                }
                            )
                    )
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (completed) accent.primary else accent.surfaceSoft)
                            .border(
                                width = if (completed) 0.dp else 1.5.dp,
                                color = if (completed) Color.Transparent else accent.divider,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (completed) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .background(
                                when {
                                    isLast -> Color.Transparent
                                    index < activeIndex -> accent.primary
                                    else -> accent.divider
                                }
                            )
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (completed) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (completed) accent.textPrimary else accent.textMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
        }
    }
}

data class QuickiNavTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

/**
 * Crisp white 4-tab BottomNav with navigation bar insets, active filled accent icon + label.
 */
@Composable
fun QuickiBottomNav(
    items: List<QuickiNavTabItem>,
    selectedRoute: String?,
    onSelect: (QuickiNavTabItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalQuickiAccent.current
    Surface(
        color = Color.White,
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            HorizontalDivider(color = accent.divider, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val selected = item.route == selectedRoute
                    val contentColor by androidx.compose.animation.animateColorAsState(
                        targetValue = if (selected) accent.primary else accent.textMuted,
                        animationSpec = androidx.compose.animation.core.tween(220),
                        label = "nav_tint_${item.label}"
                    )
                    val pillColor by androidx.compose.animation.animateColorAsState(
                        targetValue = if (selected) accent.tint else Color.Transparent,
                        animationSpec = androidx.compose.animation.core.tween(220),
                        label = "nav_pill_${item.label}"
                    )
                    val iconScale by androidx.compose.animation.core.animateFloatAsState(
                        targetValue = if (selected) 1.08f else 1f,
                        animationSpec = androidx.compose.animation.core.spring(
                            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
                        ),
                        label = "nav_scale_${item.label}"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .semantics {
                                role = Role.Tab
                                this.selected = selected
                            }
                            .clickable { onSelect(item) }
                            .padding(vertical = 4.dp)
                            .testTag("bottom_tab_${item.label.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(pillColor)
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label,
                                tint = contentColor,
                                modifier = Modifier
                                    .size(22.dp)
                                    .scale(iconScale)
                            )
                        }
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
