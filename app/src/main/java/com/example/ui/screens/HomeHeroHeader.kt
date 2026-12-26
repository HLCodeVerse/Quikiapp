package com.example.ui.screens

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Banner
import com.example.data.remote.HomeHeaderDto
import com.example.data.model.UiState
import com.example.data.model.Vertical
import com.example.ui.components.QuickiShowcaseImage
import com.example.ui.components.ShimmerBox
import com.example.ui.theme.DealAmber
import com.example.ui.theme.FoodPrimary
import com.example.ui.theme.GroceryDark
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.OfferGoldText
import com.example.ui.theme.QuickiRadius
import com.example.ui.theme.QuickiSpacing
import com.example.ui.theme.ServicesPrimary
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

private data class HeroPalette(
    val topSky: Color,
    val midSky: Color,
    val lowerSky: Color,
    val treePrimary: Color,
    val treeSecondary: Color,
    val headlineStroke: Color,
    val tabAccent: Color
)

private fun parseHexColorOrNull(hex: String?): Color? {
    val clean = hex?.trim()?.removePrefix("#") ?: return null
    val normalized = when (clean.length) {
        3 -> clean.map { "$it$it" }.joinToString("")
        6 -> clean
        else -> return null
    }
    return normalized.toLongOrNull(16)?.let { Color((0xFF000000L or it).toInt()) }
}

private fun isWinterHeader(header: HomeHeaderDto?): Boolean {
    if (header == null) return false
    val hay = listOfNotNull(header.title, header.subtitle).joinToString(" ").lowercase()
    if (hay.contains("winter") || hay.contains("frost") || hay.contains("snow") || hay.contains("cozy")) return true
    return header.bgColors.any {
        val c = it.trim().lowercase()
        c == "#0284c7" || c == "#0369a1" || c == "#7dd3fc" || c == "#e0f2fe" || c == "#bae6fd" || c == "#67e8f9"
    }
}

private fun resolveHeroPalette(vertical: Vertical, header: HomeHeaderDto?): HeroPalette {
    val base = paletteForVertical(vertical)
    if (header == null) return base
    val parsed = header.bgColors.mapNotNull(::parseHexColorOrNull)
    val winter = isWinterHeader(header)
    val top = parsed.getOrNull(0) ?: if (winter) Color(0xFF0284C7) else base.topSky
    val mid = parsed.getOrNull(1) ?: if (winter) Color(0xFF7DD3FC) else parsed.getOrNull(0) ?: base.midSky
    val lower = parsed.getOrNull(2) ?: if (winter) Color(0xFFE0F2FE) else parsed.lastOrNull() ?: base.lowerSky
    val stroke = parseHexColorOrNull(header.textColor) ?: if (winter) Color(0xFF0C4A6E) else base.headlineStroke
    return if (winter) {
        val (t1, t2) = when (vertical) {
            Vertical.FOOD -> Color(0xFF0284C7) to Color(0xFF38BDF8)
            Vertical.GROCERY -> Color(0xFF0D9488) to Color(0xFF2DD4BF)
            Vertical.SERVICES -> Color(0xFF1D4ED8) to Color(0xFF60A5FA)
        }
        HeroPalette(
            topSky = top,
            midSky = mid,
            lowerSky = lower,
            treePrimary = t1,
            treeSecondary = t2,
            headlineStroke = stroke,
            tabAccent = when (vertical) {
                Vertical.FOOD -> FoodPrimary
                Vertical.GROCERY -> GroceryPrimary
                Vertical.SERVICES -> ServicesPrimary
            }
        )
    } else {
        base.copy(
            topSky = top,
            midSky = mid,
            lowerSky = lower,
            headlineStroke = stroke
        )
    }
}

private fun paletteForVertical(vertical: Vertical): HeroPalette = when (vertical) {
    Vertical.FOOD -> HeroPalette(
        topSky = Color(0xFF1F6BD9),
        midSky = Color(0xFF9C8CE8),
        lowerSky = Color(0xFFFAD0DD),
        treePrimary = Color(0xFFF28B9A),
        treeSecondary = Color(0xFFE7728D),
        headlineStroke = Color(0xFFB83260),
        tabAccent = FoodPrimary
    )
    Vertical.GROCERY -> HeroPalette(
        topSky = Color(0xFF0E7490),
        midSky = Color(0xFF2CB59A),
        lowerSky = Color(0xFFCBF6E3),
        treePrimary = Color(0xFF56C9A5),
        treeSecondary = Color(0xFF29A886),
        headlineStroke = Color(0xFF0F6B54),
        tabAccent = GroceryPrimary
    )
    Vertical.SERVICES -> HeroPalette(
        topSky = Color(0xFF2C4CC4),
        midSky = Color(0xFF7B88E8),
        lowerSky = Color(0xFFDFE4FF),
        treePrimary = Color(0xFF8C9AF2),
        treeSecondary = Color(0xFF697AE6),
        headlineStroke = Color(0xFF2938A3),
        tabAccent = ServicesPrimary
    )
}

@Composable
internal fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) > 0f
        } catch (_: Throwable) {
            true
        }
    }
}

@Composable
internal fun AnimatedHomeHeroHeader(
    activeVertical: Vertical,
    localityTitle: String,
    addressSubtitle: String,
    coinsBalance: Long,
    hasFavorites: Boolean,
    unreadNotifications: Int,
    pureVegOnly: Boolean,
    fastestGroceryEta: Long?,
    bannersState: UiState<List<Banner>>,
    homeHeader: HomeHeaderDto? = null,
    collapseOffsetPx: () -> Float,
    topCollapsibleHeightPx: Float,
    bannerCollapsibleHeightPx: Float,
    onTopCollapsibleMeasured: (Float) -> Unit,
    onBannerCollapsibleMeasured: (Float) -> Unit,
    onOpenLocation: () -> Unit,
    onOpenRewards: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSearch: () -> Unit,
    onToggleVeg: () -> Unit,
    onSelectVertical: (Vertical) -> Unit,
    onBannerClick: (Banner) -> Unit,
    modifier: Modifier = Modifier
) {
    val animationsEnabled = rememberAnimationsEnabled()
    val isWinter = remember(homeHeader) { isWinterHeader(homeHeader) }
    val targetPalette = remember(activeVertical, homeHeader) { resolveHeroPalette(activeVertical, homeHeader) }

    val topSky by animateColorAsState(targetPalette.topSky, tween(360), label = "hero_top_sky")
    val midSky by animateColorAsState(targetPalette.midSky, tween(360), label = "hero_mid_sky")
    val lowerSky by animateColorAsState(targetPalette.lowerSky, tween(360), label = "hero_lower_sky")
    val treePrimary by animateColorAsState(targetPalette.treePrimary, tween(360), label = "hero_tree_1")
    val treeSecondary by animateColorAsState(targetPalette.treeSecondary, tween(360), label = "hero_tree_2")
    val headlineStroke by animateColorAsState(targetPalette.headlineStroke, tween(320), label = "hero_stroke")
    val tabAccent by animateColorAsState(targetPalette.tabAccent, tween(300), label = "hero_tab_accent")

    val totalCollapsible = (topCollapsibleHeightPx + bannerCollapsibleHeightPx).coerceAtLeast(1f)
    val isCompact by remember(totalCollapsible) {
        derivedStateOf { collapseOffsetPx() > totalCollapsible * 0.65f }
    }
    val headerVisibleForAmbient by remember(totalCollapsible) {
        derivedStateOf { (collapseOffsetPx() / totalCollapsible) < 0.85f }
    }

    // Lifecycle-aware ambient animations paused when header is collapsed off-screen.
    // Values remain State<Float> and are read ONLY in Canvas/graphicsLayer to avoid per-frame recomposition!
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isResumed = event == Lifecycle.Event.ON_RESUME || event == Lifecycle.Event.ON_START
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val runAmbient = animationsEnabled && isResumed && headerVisibleForAmbient
    val driftState: State<Float>
    val twinkleState: State<Float>
    val swayState: State<Float>
    val snowState: State<Float>
    val badgePulseState: State<Float>
    if (runAmbient) {
        val infinite = rememberInfiniteTransition(label = "quiki_hero_ambient")
        driftState = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse),
            label = "drift"
        )
        twinkleState = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(if (isWinter) 1250 else 1900, easing = FastOutSlowInEasing),
                RepeatMode.Reverse
            ),
            label = "twinkle"
        )
        swayState = infinite.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(3600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "sway"
        )
        snowState = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(11000, easing = LinearEasing), RepeatMode.Restart),
            label = "snow"
        )
        badgePulseState = infinite.animateFloat(
            initialValue = 1f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "badge_pulse"
        )
    } else {
        driftState = remember { mutableFloatStateOf(0.5f) }
        twinkleState = remember { mutableFloatStateOf(0.5f) }
        swayState = remember { mutableFloatStateOf(0f) }
        snowState = remember { mutableFloatStateOf(0.25f) }
        badgePulseState = remember { mutableFloatStateOf(1f) }
    }

    // Rotating generic search hints
    val searchHints = remember(activeVertical, homeHeader) {
        val remoteHints = homeHeader?.searchHints.orEmpty().filter { it.isNotBlank() }
        if (remoteHints.isNotEmpty()) {
            remoteHints
        } else
        when (activeVertical) {
            Vertical.FOOD -> listOf(
                "Search \"biryani\"",
                "Search \"homestyle meals\"",
                "Search \"paneer & naan\"",
                "Search \"snacks & chaat\""
            )
            Vertical.GROCERY -> listOf(
                "Search \"milk & bread\"",
                "Search \"fresh veggies\"",
                "Search \"fruits & dairy\"",
                "Search \"daily essentials\""
            )
            Vertical.SERVICES -> listOf(
                "Search \"AC service\"",
                "Search \"home cleaning\"",
                "Search \"electrician\"",
                "Search \"plumber\""
            )
        }
    }
    var hintIndex by remember(activeVertical, searchHints) { mutableIntStateOf(0) }
    LaunchedEffect(activeVertical, searchHints, animationsEnabled) {
        if (!animationsEnabled) return@LaunchedEffect
        while (true) {
            delay(3200L)
            hintIndex = (hintIndex + 1) % searchHints.size
        }
    }

    Surface(
        color = Color.Transparent,
        shadowElevation = if (isCompact) 6.dp else 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clipToBounds()
                .background(
                    Brush.verticalGradient(
                        0.0f to topSky,
                        0.48f to midSky,
                        0.92f to lowerSky,
                        1.0f to Color.White
                    )
                )
        ) {
            // Illustrated & animated atmosphere canvas (state read strictly inside draw phase!)
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val driftVal = driftState.value
                val twinkleVal = twinkleState.value
                val swayVal = swayState.value
                val snowVal = snowState.value

                val collapseFraction = (collapseOffsetPx() / totalCollapsible).coerceIn(0f, 1f)
                // Lightweight moving shimmer (no per-frame shader allocation)
                val glowX = w * (0.28f + 0.44f * driftVal)
                val glowY = h * 0.46f
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = w * 0.34f,
                    center = Offset(glowX, glowY)
                )

                // Soft drifting upper clouds
                val cloudOffset = (driftVal - 0.5f) * w * 0.08f
                drawCloudCluster(Offset(w * 0.14f + cloudOffset, h * 0.14f), w * 0.09f)
                drawCloudCluster(Offset(w * 0.78f - cloudOffset * 0.7f, h * 0.16f), w * 0.11f)

                // Curved festive / winter blinking string light line along the top
                if (isWinter) {
                    drawFairyLightArc(
                        start = Offset(-w * 0.02f, h * 0.06f),
                        control = Offset(w * 0.50f, h * 0.18f),
                        end = Offset(w * 1.02f, h * 0.06f),
                        twinkle = twinkleVal,
                        offsetSeed = 1,
                        winterMode = true,
                        bulbs = 14
                    )
                } else {
                    drawFairyLightArc(
                        start = Offset(-w * 0.02f, h * 0.08f),
                        control = Offset(w * 0.18f, h * 0.16f),
                        end = Offset(w * 0.40f, -h * 0.02f),
                        twinkle = twinkleVal,
                        offsetSeed = 0
                    )
                    drawFairyLightArc(
                        start = Offset(w * 0.58f, -h * 0.02f),
                        control = Offset(w * 0.80f, h * 0.17f),
                        end = Offset(w * 1.03f, h * 0.06f),
                        twinkle = twinkleVal,
                        offsetSeed = 3
                    )
                }

                // Stylized swaying decorative pines (snow-dusted in winter!)
                val decorAlpha = (1f - collapseFraction * 1.3f).coerceIn(0f, 1f)
                if (decorAlpha > 0.04f) {
                    val sway = swayVal * (if (isWinter) 9f else 6f)
                    drawStylizedPine(
                        baseX = w * 0.07f,
                        baseY = h * 0.96f,
                        pineWidth = w * 0.16f,
                        pineHeight = h * 0.34f,
                        swayPx = sway,
                        fillColor = treePrimary.copy(alpha = 0.92f * decorAlpha),
                        highlightColor = Color.White.copy(alpha = if (isWinter) 0.72f * decorAlpha else 0.38f * decorAlpha),
                        snowCapped = isWinter
                    )
                    drawStylizedPine(
                        baseX = w * 0.19f,
                        baseY = h * 0.97f,
                        pineWidth = w * 0.11f,
                        pineHeight = h * 0.24f,
                        swayPx = sway * 0.75f,
                        fillColor = treeSecondary.copy(alpha = 0.82f * decorAlpha),
                        highlightColor = Color.White.copy(alpha = if (isWinter) 0.65f * decorAlpha else 0.30f * decorAlpha),
                        snowCapped = isWinter
                    )
                    drawStylizedPine(
                        baseX = w * 0.82f,
                        baseY = h * 0.97f,
                        pineWidth = w * 0.11f,
                        pineHeight = h * 0.24f,
                        swayPx = -sway * 0.75f,
                        fillColor = treeSecondary.copy(alpha = 0.82f * decorAlpha),
                        highlightColor = Color.White.copy(alpha = if (isWinter) 0.65f * decorAlpha else 0.30f * decorAlpha),
                        snowCapped = isWinter
                    )
                    drawStylizedPine(
                        baseX = w * 0.94f,
                        baseY = h * 0.96f,
                        pineWidth = w * 0.16f,
                        pineHeight = h * 0.36f,
                        swayPx = -sway,
                        fillColor = treePrimary.copy(alpha = 0.92f * decorAlpha),
                        highlightColor = Color.White.copy(alpha = if (isWinter) 0.72f * decorAlpha else 0.38f * decorAlpha),
                        snowCapped = isWinter
                    )
                }

                // Soft falling sparkle / snowfall dots
                drawFallingSparkles(snowPhase = snowVal, driftPhase = driftVal, winterMode = isWinter)

                // Soft curved white wave along the bottom edge transitioning cleanly into the feed
                val waveHeight = h * 0.045f * (1f - collapseFraction * 0.7f)
                val wavePath = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, h - waveHeight * 0.4f)
                    quadraticTo(w * 0.28f, h - waveHeight * 1.6f, w * 0.56f, h - waveHeight * 0.4f)
                    quadraticTo(w * 0.82f, h + waveHeight * 0.5f, w, h - waveHeight * 0.9f)
                    lineTo(w, h)
                    close()
                }
                drawPath(path = wavePath, color = Color.White)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 4.dp)
            ) {
                // ROW 1: Collapsible Location + Coins + Favourites + Notifications
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clipToBounds()
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            val fullH = placeable.height
                            if (fullH > 0 && topCollapsibleHeightPx != fullH.toFloat()) {
                                onTopCollapsibleMeasured(fullH.toFloat())
                            }
                            val collapsed = collapseOffsetPx().coerceIn(0f, topCollapsibleHeightPx.coerceAtMost(fullH.toFloat())).roundToInt()
                            val currentH = (fullH - collapsed).coerceAtLeast(0)
                            layout(placeable.width, currentH) {
                                placeable.placeRelative(0, -collapsed)
                            }
                        }
                        .graphicsLayer {
                            val curTop = collapseOffsetPx().coerceIn(0f, topCollapsibleHeightPx)
                            val p = if (topCollapsibleHeightPx > 0f) (curTop / topCollapsibleHeightPx).coerceIn(0f, 1f) else 0f
                            alpha = (1f - p * 1.4f).coerceIn(0f, 1f)
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = QuickiSpacing.screenHorizontal, end = 10.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Location switcher
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenLocation)
                                .padding(vertical = 4.dp)
                                .testTag("home_address_bar"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(30.dp)) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = "Delivery location",
                                    tint = Color.White,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .graphicsLayer {
                                            val t = twinkleState.value
                                            scaleX = if (runAmbient) 0.96f + 0.08f * t else 1f
                                            scaleY = if (runAmbient) 0.96f + 0.08f * t else 1f
                                        }
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = localityTitle,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 17.sp
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowDown,
                                        contentDescription = "Change address",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = addressSubtitle,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                    color = Color.White.copy(alpha = 0.90f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(Modifier.width(6.dp))

                        // Gold Coins Pill (matches screenshot badge vibe, Quiki Coins real data)
                        Surface(
                            shape = RoundedCornerShape(QuickiRadius.pill),
                            color = Color.Transparent,
                            border = BorderStroke(1.5.dp, Color(0xFFF6D365)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(QuickiRadius.pill))
                                .clickable(onClick = onOpenRewards)
                                .testTag("home_coins_pill")
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0xFFFFF8DC), Color(0xFFFFE596))
                                        )
                                    )
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Stars,
                                    contentDescription = "Quiki Coins",
                                    tint = Color(0xFFB7791F),
                                    modifier = Modifier
                                        .size(14.dp)
                                        .graphicsLayer {
                                            val p = badgePulseState.value
                                            scaleX = p
                                            scaleY = p
                                        }
                                )
                                Text(
                                    text = coinsBalance.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp
                                    ),
                                    color = OfferGoldText
                                )
                            }
                        }

                        Spacer(Modifier.width(4.dp))

                        // Circular Saved / Favourites button
                        Surface(
                            onClick = onOpenFavorites,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.28f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.48f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .testTag("home_favorites_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (hasFavorites) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "Saved kitchens & items",
                                    tint = if (hasFavorites) Color(0xFFFFE0E0) else Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        Spacer(Modifier.width(4.dp))

                        // Circular Notifications Bell
                        Box {
                            Surface(
                                onClick = onOpenNotifications,
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(38.dp)
                                    .testTag("home_notifications_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsNone,
                                        contentDescription = "Notifications",
                                        tint = topSky,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            if (unreadNotifications > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 6.dp, end = 6.dp)
                                        .size(9.dp)
                                        .graphicsLayer {
                                            val p = badgePulseState.value
                                            scaleX = p
                                            scaleY = p
                                        }
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .padding(1.5.dp)
                                        .clip(CircleShape)
                                        .background(FoodPrimary)
                                )
                            }
                        }
                    }
                }

                // ROW 2 (PINNED): Floating Search Pill + Stacked VEG MODE Switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = onOpenSearch,
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.85f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("home_search_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Search",
                                tint = tabAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                AnimatedContent(
                                    targetState = searchHints[hintIndex],
                                    transitionSpec = {
                                        (slideInVertically(tween(280)) { it / 2 } + fadeIn(tween(220))) togetherWith
                                            (slideOutVertically(tween(220)) { -it / 2 } + fadeOut(tween(180)))
                                    },
                                    label = "rotating_search_hint"
                                ) { hintText ->
                                    Text(
                                        text = hintText,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = Color(0xFF6B7280),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (activeVertical == Vertical.GROCERY && fastestGroceryEta != null) {
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(22.dp)
                                        .background(Color(0xFFE5E7EB))
                                )
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = null,
                                    tint = GroceryPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${fastestGroceryEta}m",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = GroceryDark
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(22.dp)
                                        .background(Color(0xFFE5E7EB))
                                )
                                Spacer(Modifier.width(10.dp))
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = "Explore",
                                    tint = tabAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (activeVertical == Vertical.FOOD) {
                        VegModeToggleBadge(
                            checked = pureVegOnly,
                            onToggle = onToggleVeg,
                            modifier = Modifier.testTag("home_veg_mode_toggle")
                        )
                    }
                }

                // ROW 3 (PINNED): Vertical Mode Tabs WITH Generated Studio Images
                ImageVerticalModeTabs(
                    selected = activeVertical,
                    fastestGroceryEta = fastestGroceryEta,
                    accentColor = tabAccent,
                    onSelect = onSelectVertical,
                    modifier = Modifier.padding(
                        start = QuickiSpacing.screenHorizontal,
                        end = QuickiSpacing.screenHorizontal,
                        top = 6.dp,
                        bottom = if (isCompact) 10.dp else 4.dp
                    )
                )

                // ROW 4 (COLLAPSIBLE): Illustrated Hero Banner Carousel backed by real DB bannersState
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clipToBounds()
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            val fullH = placeable.height
                            if (fullH > 0 && bannerCollapsibleHeightPx != fullH.toFloat()) {
                                onBannerCollapsibleMeasured(fullH.toFloat())
                            }
                            val curBanner = (collapseOffsetPx() - topCollapsibleHeightPx).coerceIn(0f, bannerCollapsibleHeightPx)
                            val collapsed = curBanner.coerceIn(0f, fullH.toFloat()).roundToInt()
                            val currentH = (fullH - collapsed).coerceAtLeast(0)
                            layout(placeable.width, currentH) {
                                placeable.placeRelative(0, -collapsed)
                            }
                        }
                        .graphicsLayer {
                            val curBanner = (collapseOffsetPx() - topCollapsibleHeightPx).coerceIn(0f, bannerCollapsibleHeightPx)
                            val p = if (bannerCollapsibleHeightPx > 0f) (curBanner / bannerCollapsibleHeightPx).coerceIn(0f, 1f) else 0f
                            alpha = (1f - p * 1.45f).coerceIn(0f, 1f)
                            translationY = -p * 24f
                        }
                ) {
                    HeroBannerStage(
                        activeVertical = activeVertical,
                        bannersState = bannersState,
                        homeHeader = homeHeader,
                        isWinter = isWinter,
                        strokeColor = headlineStroke,
                        bobPhase = { swayState.value },
                        onBannerClick = onBannerClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun VegModeToggleBadge(
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) Color(0xFF16A34A) else Color.White.copy(alpha = 0.72f),
        animationSpec = tween(220),
        label = "veg_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 18.dp else 2.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "veg_thumb"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Switch, onClick = onToggle)
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Text(
            text = "VEG\nMODE",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 9.5.sp,
                lineHeight = 10.sp,
                letterSpacing = 0.4.sp
            ),
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width(38.dp)
                .height(21.dp)
                .clip(CircleShape)
                .background(trackColor),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(17.dp)
                    .shadow(2.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

@Composable
private fun ImageVerticalModeTabs(
    selected: Vertical,
    fastestGroceryEta: Long?,
    accentColor: Color,
    onSelect: (Vertical) -> Unit,
    modifier: Modifier = Modifier
) {
    val isPreview = LocalInspectionMode.current
    val items = remember {
        listOf(
            Triple(Vertical.FOOD, R.string.tab_food, R.drawable.img_tab_food),
            Triple(Vertical.GROCERY, R.string.tab_grocery, R.drawable.img_tab_grocery),
            Triple(Vertical.SERVICES, R.string.tab_services, R.drawable.img_tab_services)
        )
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { (vertical, labelRes, drawableRes) ->
            val label = stringResource(labelRes)
            val isSelected = selected == vertical
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) Color.White else Color.White.copy(alpha = 0.24f),
                animationSpec = tween(240),
                label = "img_tab_bg_${vertical.name}"
            )
            val borderColor by animateColorAsState(
                targetValue = if (isSelected) accentColor.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.42f),
                animationSpec = tween(240),
                label = "img_tab_border_${vertical.name}"
            )
            val fgColor by animateColorAsState(
                targetValue = if (isSelected) Color(0xFF111827) else Color.White,
                animationSpec = tween(240),
                label = "img_tab_fg_${vertical.name}"
            )
            val tabScale by animateFloatAsState(
                targetValue = if (isSelected) 1.03f else 0.97f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "img_tab_scale_${vertical.name}"
            )

            Surface(
                onClick = { onSelect(vertical) },
                shape = RoundedCornerShape(16.dp),
                color = bgColor,
                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
                shadowElevation = if (isSelected) 5.dp else 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .height(48.dp)
                    .graphicsLayer {
                        scaleX = tabScale
                        scaleY = tabScale
                    }
                    .testTag("vertical_tab_${vertical.name}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    val previewPainter = if (isPreview) painterResource(drawableRes) else null
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.85f))
                    ) {
                        AsyncImage(
                            model = drawableRes,
                            contentDescription = label,
                            contentScale = ContentScale.Crop,
                            placeholder = previewPainter,
                            error = previewPainter,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                                fontSize = 12.sp,
                                lineHeight = 13.sp
                            ),
                            color = fgColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (vertical == Vertical.GROCERY && fastestGroceryEta != null) {
                            Text(
                                text = "${fastestGroceryEta} mins",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 10.sp
                                ),
                                color = if (isSelected) GroceryPrimary else Color.White.copy(alpha = 0.90f),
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
private fun HeroBannerStage(
    activeVertical: Vertical,
    bannersState: UiState<List<Banner>>,
    homeHeader: HomeHeaderDto?,
    isWinter: Boolean,
    strokeColor: Color,
    bobPhase: () -> Float,
    onBannerClick: (Banner) -> Unit,
    modifier: Modifier = Modifier
) {
    when (bannersState) {
        is UiState.Loading -> {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .height(124.dp)
                    .padding(horizontal = 36.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ShimmerBox(Modifier.fillMaxWidth(0.76f).height(26.dp), cornerRadius = 10.dp)
                Spacer(Modifier.height(10.dp))
                ShimmerBox(Modifier.width(120.dp).height(34.dp), cornerRadius = 18.dp)
            }
        }

        else -> {
            val rawBanners = (bannersState as? UiState.Success)?.data.orEmpty()
            val verticalBanners = remember(rawBanners, activeVertical) {
                rawBanners
                    .filter { it.title.isNotBlank() || !it.imageUrl.isNullOrBlank() }
                    .let { all ->
                        val exact = all.filter { it.vertical.equals(activeVertical.name, ignoreCase = true) }
                        if (exact.isNotEmpty()) exact else all
                    }
            }

            if (verticalBanners.isEmpty()) {
                val headline = homeHeader?.title?.takeIf { it.isNotBlank() }?.uppercase() ?: when (activeVertical) {
                    Vertical.FOOD -> "FRESH FOOD,\nDELIVERED FAST"
                    Vertical.GROCERY -> "DAILY ESSENTIALS\nAT YOUR DOOR"
                    Vertical.SERVICES -> "TRUSTED HOME\nEXPERTS NEARBY"
                }
                val subtitle = homeHeader?.subtitle?.takeIf { it.isNotBlank() }
                Column(
                    modifier = modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 14.dp)
                        .graphicsLayer { translationY = bobPhase() * 3f },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    OutlinedHeroDisplayTitle(
                        text = headline,
                        strokeColor = strokeColor
                    )
                    if (subtitle != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isWinter) Color(0xFF0C4A6E) else Color(0xFF1F2937),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                val pagerState = rememberPagerState(pageCount = { verticalBanners.size })
                LaunchedEffect(verticalBanners.size) {
                    if (verticalBanners.size > 1) {
                        while (true) {
                            delay(4500L)
                            val next = (pagerState.currentPage + 1) % verticalBanners.size
                            pagerState.animateScrollToPage(next, animationSpec = tween(420, easing = FastOutSlowInEasing))
                        }
                    }
                }

                Column(
                    modifier = modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        pageSpacing = 12.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) { idx ->
                        val banner = verticalBanners[idx]
                        Surface(
                            onClick = { onBannerClick(banner) },
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White,
                            shadowElevation = 4.dp,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.85f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(138.dp)
                                .testTag("hero_banner_${banner.id}")
                        ) {
                            QuickiShowcaseImage(
                                drawableRes = 0,
                                imageUrl = banner.imageUrl,
                                contentDescription = banner.title.ifBlank { "Promotional banner" },
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    if (verticalBanners.size > 1) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(verticalBanners.size) { dotIdx ->
                                val isCurrent = pagerState.currentPage == dotIdx
                                val dotWidth by animateDpAsState(
                                    targetValue = if (isCurrent) 18.dp else 6.dp,
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                    label = "hero_dot_$dotIdx"
                                )
                                Box(
                                    modifier = Modifier
                                        .height(6.dp)
                                        .width(dotWidth)
                                        .clip(CircleShape)
                                        .background(if (isCurrent) Color.White else Color.White.copy(alpha = 0.50f))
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
private fun OutlinedHeroDisplayTitle(
    text: String,
    strokeColor: Color,
    textAlign: TextAlign = TextAlign.Center
) {
    val style = MaterialTheme.typography.headlineSmall.copy(
        fontWeight = FontWeight.Black,
        fontSize = 27.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.5).sp
    )
    Box(contentAlignment = if (textAlign == TextAlign.Start) Alignment.CenterStart else Alignment.Center) {
        Text(
            text = text,
            style = style.copy(drawStyle = Stroke(width = 6f)),
            color = strokeColor,
            textAlign = textAlign,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = text,
            style = style,
            color = Color(0xFFFFFDF7),
            textAlign = textAlign,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun DrawScope.drawCloudCluster(center: Offset, radius: Float) {
    val c = Color.White.copy(alpha = 0.14f)
    drawCircle(c, radius = radius * 0.72f, center = Offset(center.x - radius * 0.55f, center.y + radius * 0.12f))
    drawCircle(c, radius = radius, center = center)
    drawCircle(c, radius = radius * 0.68f, center = Offset(center.x + radius * 0.62f, center.y + radius * 0.14f))
}

private fun DrawScope.drawFairyLightArc(
    start: Offset,
    control: Offset,
    end: Offset,
    twinkle: Float,
    offsetSeed: Int,
    winterMode: Boolean = false,
    bulbs: Int = 8
) {
    val wirePath = Path().apply {
        moveTo(start.x, start.y)
        quadraticTo(control.x, control.y, end.x, end.y)
    }
    drawPath(
        wirePath,
        color = if (winterMode) Color(0xFFE0F2FE).copy(alpha = 0.72f) else Color(0xFF4B5563).copy(alpha = 0.45f),
        style = Stroke(width = if (winterMode) 3f else 2.5f, cap = StrokeCap.Round)
    )

    for (i in 1 until bulbs) {
        val t = i.toFloat() / bulbs.toFloat()
        val inv = 1f - t
        val x = inv * inv * start.x + 2f * inv * t * control.x + t * t * end.x
        val y = inv * inv * start.y + 2f * inv * t * control.y + t * t * end.y
        val rawWave = sin((twinkle * PI * 2.0 + (i + offsetSeed) * (if (winterMode) 1.55 else 1.1)).toDouble()).toFloat()
        val pulse = if (winterMode) 0.25f + 0.75f * ((rawWave + 1f) * 0.5f) else 0.62f + 0.38f * rawWave
        val haloColor = if (winterMode) {
            when (i % 3) {
                0 -> Color(0xFFFFFFFF)
                1 -> Color(0xFFBAE6FD)
                else -> Color(0xFFFFF3B0)
            }
        } else Color(0xFFFFE58F)
        val coreColor = if (winterMode) {
            when (i % 3) {
                0 -> Color(0xFFFFFFFF)
                1 -> Color(0xFFE0F2FE)
                else -> Color(0xFFFFFBEB)
            }
        } else Color(0xFFFFF3B0)
        drawCircle(
            color = haloColor.copy(alpha = (if (winterMode) 0.55f else 0.34f) * pulse),
            radius = if (winterMode) 14f else 12f,
            center = Offset(x, y)
        )
        drawCircle(
            color = coreColor.copy(alpha = (if (winterMode) 0.98f else 0.92f) * pulse),
            radius = if (winterMode) 5f else 4.5f,
            center = Offset(x, y)
        )
    }
}

private fun DrawScope.drawStylizedPine(
    baseX: Float,
    baseY: Float,
    pineWidth: Float,
    pineHeight: Float,
    swayPx: Float,
    fillColor: Color,
    highlightColor: Color,
    snowCapped: Boolean = false
) {
    val tiers = 4
    for (tier in 0 until tiers) {
        val frac = tier.toFloat() / tiers.toFloat()
        val topY = baseY - pineHeight * (1f - frac * 0.22f) + frac * pineHeight * 0.36f
        val bottomY = baseY - pineHeight * (0.48f - frac * 0.16f) + frac * pineHeight * 0.04f
        val halfW = pineWidth * (0.34f + frac * 0.24f)
        val tierSway = swayPx * (1f - frac * 0.5f)
        val path = Path().apply {
            moveTo(baseX + tierSway, topY)
            lineTo(baseX - halfW + tierSway * 0.3f, bottomY)
            quadraticTo(baseX, bottomY + pineHeight * 0.03f, baseX + halfW + tierSway * 0.3f, bottomY)
            close()
        }
        drawPath(path, color = fillColor)
        if (snowCapped) {
            val snowY = topY + (bottomY - topY) * 0.38f
            val snowPath = Path().apply {
                moveTo(baseX + tierSway, topY)
                lineTo(baseX - halfW * 0.44f + tierSway * 0.65f, snowY)
                quadraticTo(baseX + tierSway * 0.55f, snowY + 5f, baseX + halfW * 0.44f + tierSway * 0.65f, snowY)
                close()
            }
            drawPath(snowPath, color = Color.White.copy(alpha = 0.88f))
        }
        drawLine(
            color = highlightColor,
            start = Offset(baseX + tierSway, topY + 2f),
            end = Offset(baseX - halfW * 0.72f + tierSway * 0.3f, bottomY - 2f),
            strokeWidth = 2.5f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawFallingSparkles(snowPhase: Float, driftPhase: Float, winterMode: Boolean = false) {
    val count = if (winterMode) 22 else 12
    for (i in 0 until count) {
        val seedX = ((i * 73 + 17) % 100) / 100f
        val seedY = ((i * 41 + 9) % 100) / 100f
        val y = ((seedY + snowPhase) % 1f) * size.height * 0.92f
        val sway = sin((driftPhase * PI * 2.0 + i * 0.9).toDouble()).toFloat() * (if (winterMode) 18f else 14f)
        val x = seedX * size.width + sway
        val radius = if (i % 3 == 0) (if (winterMode) 5.2f else 4.2f) else (if (winterMode) 3.2f else 2.6f)
        val alpha = (if (winterMode) 0.50f else 0.35f) + 0.35f * ((i % 4) / 3f)
        drawCircle(
            color = Color.White.copy(alpha = alpha),
            radius = radius,
            center = Offset(x, y)
        )
    }
}
