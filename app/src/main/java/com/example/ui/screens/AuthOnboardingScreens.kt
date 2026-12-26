package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.RoomService
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.inferRegionFromPin
import com.example.core.validateCityForPin
import com.example.ui.components.PrimaryButton
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DividerColor
import com.example.ui.theme.FoodGradientEnd
import com.example.ui.theme.FoodGradientStart
import com.example.ui.theme.FoodPrimary
import com.example.ui.theme.FoodTint
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.QuickiRadius
import com.example.ui.theme.QuickiSpacing
import com.example.ui.theme.ServicesPrimary
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
private fun HeroDrawableImage(
    drawableRes: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null
    AsyncImage(
        model = drawableRes,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
private fun QuickiBrandWordmark(
    modifier: Modifier = Modifier,
    iconSize: Int = 52,
    fontSizeSp: Int = 40,
    lightMode: Boolean = false
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Filled.RoomService,
            contentDescription = "Quiki logo",
            tint = if (lightMode) Color.White else FoodPrimary,
            modifier = Modifier.size(iconSize.dp)
        )
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = if (lightMode) Color.White else TextPrimary, fontWeight = FontWeight.ExtraBold)) {
                    append("Qui")
                }
                withStyle(SpanStyle(color = if (lightMode) Color.White else FoodPrimary, fontWeight = FontWeight.ExtraBold)) {
                    append("ki")
                }
            },
            style = MaterialTheme.typography.displaySmall.copy(
                fontSize = fontSizeSp.sp,
                letterSpacing = (-1.0).sp
            )
        )
    }
}

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val heroScale = remember { Animatable(0.90f) }
    val heroAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            heroAlpha.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
        }
        launch {
            heroScale.animateTo(1f, tween(550, easing = FastOutSlowInEasing))
        }
        progress.animateTo(1f, tween(1250, easing = FastOutSlowInEasing))
        delay(120L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(1.1f))
            Box(
                modifier = Modifier
                    .alpha(heroAlpha.value)
                    .scale(heroScale.value),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    QuickiBrandWordmark(iconSize = 54, fontSizeSp = 44)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Order  ·  Enjoy  ·  Repeat",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.6.sp
                        ),
                        color = TextMuted
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            HeroDrawableImage(
                drawableRes = R.drawable.img_splash_burger,
                contentDescription = "Fresh gourmet burger",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .aspectRatio(1f)
                    .alpha(heroAlpha.value)
                    .scale(heroScale.value)
            )
            Spacer(Modifier.weight(1.2f))
        }

        // Smooth orange gradient wave at bottom matching IMAGE 2
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .align(Alignment.BottomCenter)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val path = Path().apply {
                    moveTo(0f, h * 0.42f)
                    cubicTo(w * 0.28f, h * 0.08f, w * 0.72f, h * 0.72f, w, h * 0.28f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(listOf(FoodGradientStart, FoodGradientEnd))
                )
            }
            // Thin crisp progress line resting over the wave
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 28.dp)
                    .width(120.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.35f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.value.coerceIn(0.05f, 1f))
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                )
            }
        }
    }
}

private data class OnboardingPage(
    val stickerText: String,
    val statText: String,
    val statIcon: ImageVector,
    val headlineLine1: String,
    val headlineAccent: String,
    val subtitle: String,
    val accent: Color,
    val bgTop: Color,
    val bgBottom: Color,
    val ringColor: Color,
    val imageRes: Int
)

@Composable
fun OnboardingScreen(onFinishOnboarding: () -> Unit) {
    val pages = remember {
        listOf(
            OnboardingPage(
                stickerText = "HOT & FAST",
                statText = "15 min avg",
                statIcon = Icons.Filled.Bolt,
                headlineLine1 = "Crave it. Tap it.",
                headlineAccent = "Devour it.",
                subtitle = "Piping-hot bites from top local kitchens,\nzero waiting, all flavor.",
                accent = FoodPrimary,
                bgTop = Color(0xFFFFF1E8),
                bgBottom = Color(0xFFFFE2CE),
                ringColor = Color(0xFFFFB28A),
                imageRes = R.drawable.quicki_onboarding_food
            ),
            OnboardingPage(
                stickerText = "FRESH IN 12M",
                statText = "Farm fresh",
                statIcon = Icons.Filled.CheckCircle,
                headlineLine1 = "Fridge empty?",
                headlineAccent = "Fixed fast.",
                subtitle = "Crisp greens, cold dairy & pantry staples\npacked with care in minutes.",
                accent = GroceryPrimary,
                bgTop = Color(0xFFEAFBF2),
                bgBottom = Color(0xFFD0F4E2),
                ringColor = Color(0xFF75D6A5),
                imageRes = R.drawable.quicki_onboarding_grocery
            ),
            OnboardingPage(
                stickerText = "PROS ON TAP",
                statText = "4.9 rated",
                statIcon = Icons.Filled.Star,
                headlineLine1 = "Sparks, leaks",
                headlineAccent = "& glow-ups.",
                subtitle = "Verified electricians, plumbers & cleaners\nready on your exact schedule.",
                accent = ServicesPrimary,
                bgTop = Color(0xFFEDF4FF),
                bgBottom = Color(0xFFD8E7FF),
                ringColor = Color(0xFF8CB6FF),
                imageRes = R.drawable.quicki_onboarding_services
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    var hasFinished by remember { mutableStateOf(false) }
    val finishOnce: () -> Unit = {
        if (!hasFinished) {
            hasFinished = true
            onFinishOnboarding()
        }
    }

    BackHandler(enabled = pagerState.currentPage > 0) {
        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
    }

    val currentPage = pages[pagerState.currentPage]
    val currentAccent by animateColorAsState(currentPage.accent, tween(320), label = "onb_accent")
    val currentBgTop by animateColorAsState(currentPage.bgTop, tween(360), label = "onb_bg_top")
    val currentBgBottom by animateColorAsState(currentPage.bgBottom, tween(360), label = "onb_bg_bottom")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(currentBgTop, currentBgBottom)))
    ) {
        // Subtle playful geometric blobs in background
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = currentAccent.copy(alpha = 0.08f),
                radius = size.minDimension * 0.42f,
                center = androidx.compose.ui.geometry.Offset(size.width * 0.92f, size.height * 0.14f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.45f),
                radius = size.minDimension * 0.34f,
                center = androidx.compose.ui.geometry.Offset(size.width * 0.08f, size.height * 0.72f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: playful brand pill + Skip pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, currentAccent.copy(alpha = 0.16f)),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RoomService,
                            contentDescription = "Quiki logo",
                            tint = currentAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = Color(0xFF141414), fontWeight = FontWeight.Black)) {
                                    append("Qui")
                                }
                                withStyle(SpanStyle(color = currentAccent, fontWeight = FontWeight.Black)) {
                                    append("ki")
                                }
                            },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 18.sp,
                                letterSpacing = (-0.5).sp
                            )
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(enabled = !hasFinished, onClick = finishOnce)
                        .testTag("onboarding_skip_button")
                ) {
                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF1F2937),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { index ->
                val page = pages[index]
                val pageOffset = ((pagerState.currentPage - index) + pagerState.currentPageOffsetFraction)
                    .let { kotlin.math.abs(it).coerceIn(0f, 1f) }
                val imgScale = 1f - (pageOffset * 0.08f)
                val imgAlpha = 1f - (pageOffset * 0.35f)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Tilted sticker badge
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = page.accent,
                        border = BorderStroke(2.dp, Color.White),
                        shadowElevation = 4.dp,
                        modifier = Modifier.rotate(-4f)
                    ) {
                        Text(
                            text = page.stickerText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.4.sp
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    // Circular framed showcase with decorative dashed ring & floating stat pill
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.84f)
                            .aspectRatio(1f)
                            .graphicsLayer {
                                scaleX = imgScale
                                scaleY = imgScale
                                alpha = imgAlpha
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val radius = size.minDimension * 0.47f
                            drawCircle(
                                color = page.ringColor.copy(alpha = 0.65f),
                                radius = radius,
                                style = Stroke(
                                    width = 2.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f)
                                )
                            )
                            drawCircle(
                                color = page.accent,
                                radius = 7.dp.toPx(),
                                center = androidx.compose.ui.geometry.Offset(size.width * 0.14f, size.height * 0.18f)
                            )
                            drawCircle(
                                color = page.ringColor,
                                radius = 5.dp.toPx(),
                                center = androidx.compose.ui.geometry.Offset(size.width * 0.89f, size.height * 0.28f)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 8.dp.toPx(),
                                center = androidx.compose.ui.geometry.Offset(size.width * 0.18f, size.height * 0.82f)
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.94f),
                            shadowElevation = 10.dp,
                            border = BorderStroke(3.dp, Color.White),
                            modifier = Modifier
                                .fillMaxSize(0.84f)
                        ) {
                            HeroDrawableImage(
                                drawableRes = page.imageRes,
                                contentDescription = "${page.headlineLine1} ${page.headlineAccent}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp)
                                    .clip(CircleShape)
                            )
                        }

                        // Floating funky stat pill
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFF141414),
                            border = BorderStroke(2.dp, Color.White),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .offset(x = (-6).dp, y = (-12).dp)
                                .rotate(3f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = page.statIcon,
                                    contentDescription = null,
                                    tint = if (index == 0) Color(0xFFFFD166) else page.ringColor,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = page.statText,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.2.sp
                                    ),
                                    color = Color.White
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    // Oversized bold two-tone display headline
                    Text(
                        text = page.headlineLine1,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 35.sp,
                            lineHeight = 39.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-1.2).sp
                        ),
                        color = Color(0xFF141414),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = page.headlineAccent,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 36.sp,
                            lineHeight = 40.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-1.3).sp
                        ),
                        color = page.accent,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = page.subtitle,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = Color(0xFF4B5563),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }

            // Animated expanding pill pager indicators
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(pages.size) { i ->
                    val selected = pagerState.currentPage == i
                    val pillWidth by animateDpAsState(
                        targetValue = if (selected) 30.dp else 9.dp,
                        animationSpec = tween(260, easing = FastOutSlowInEasing),
                        label = "onb_dot_w"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(9.dp)
                            .width(pillWidth)
                            .clip(CircleShape)
                            .background(if (selected) currentAccent else Color.White.copy(alpha = 0.85f))
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            // Bold full-width pill CTA button
            val isLastPage = pagerState.currentPage == pages.lastIndex
            Button(
                onClick = {
                    if (!isLastPage) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    } else {
                        finishOnce()
                    }
                },
                enabled = !hasFinished,
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = currentAccent,
                    contentColor = Color.White
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp, pressedElevation = 1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("onboarding_next_button")
            ) {
                Text(
                    text = if (isLastPage) "Let's Go!" else "Next",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.2.sp
                    )
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(Modifier.height(4.dp))

            TextButton(
                onClick = finishOnce,
                enabled = !hasFinished,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("onboarding_signin_link")
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color(0xFF4B5563), fontWeight = FontWeight.Medium)) {
                            append("Already have an account? ")
                        }
                        withStyle(SpanStyle(color = Color(0xFF141414), fontWeight = FontWeight.ExtraBold)) {
                            append("Sign In")
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
private fun softFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Color.White,
    unfocusedContainerColor = SurfaceSoft,
    focusedBorderColor = FoodPrimary,
    unfocusedBorderColor = Color.Transparent,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = FoodPrimary
)

@Composable
private fun PillTag(label: String, color: Color, bgColor: Color) {
    Surface(
        shape = RoundedCornerShape(QuickiRadius.pill),
        color = bgColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ProfileSetupScreen(
    initialName: String,
    initialPhone: String,
    email: String,
    onSave: (name: String, phone: String, label: String, fullAddress: String, landmark: String, city: String, pincode: String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var phone by remember(initialPhone) { mutableStateOf(initialPhone.filter { it.isDigit() }.take(10)) }
    var label by remember { mutableStateOf("Home") }
    var fullAddress by remember { mutableStateOf("") }
    var landmark by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var pincode by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(QuickiSpacing.screenHorizontal)
    ) {
        Spacer(Modifier.height(12.dp))
        PillTag("QUICK SETUP", FoodPrimary, FoodTint)
        Spacer(Modifier.height(10.dp))
        Text("Complete your profile", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Signed in as $email. Add your contact & delivery address to get started.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted
        )

        Spacer(Modifier.height(20.dp))
        Surface(
            shape = RoundedCornerShape(QuickiRadius.card),
            color = Color.White,
            border = BorderStroke(1.dp, DividerColor)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, tint = TextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(QuickiRadius.input),
                    colors = softFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("setup_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { ch -> ch.isDigit() }.take(10) },
                    label = { Text("Mobile Number (10 digits)") },
                    prefix = { Text("+91 ") },
                    leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null, tint = TextMuted) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(QuickiRadius.input),
                    colors = softFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("setup_phone_input")
                )

                Text("Address Tag", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Home" to Icons.Filled.Home, "Work" to Icons.Filled.Work, "Other" to Icons.Filled.LocationOn).forEach { (tag, icon) ->
                        FilterChip(
                            selected = label == tag,
                            onClick = { label = tag },
                            label = { Text(tag) },
                            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FoodTint,
                                selectedLabelColor = FoodPrimary,
                                selectedLeadingIconColor = FoodPrimary
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = fullAddress,
                    onValueChange = { fullAddress = it },
                    label = { Text("Flat / House No., Building, Street") },
                    shape = RoundedCornerShape(QuickiRadius.input),
                    colors = softFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("setup_address_input")
                )
                OutlinedTextField(
                    value = landmark,
                    onValueChange = { landmark = it },
                    label = { Text("Landmark (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(QuickiRadius.input),
                    colors = softFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pincode,
                        onValueChange = {
                            val clean = it.filter { ch -> ch.isDigit() }.take(6)
                            pincode = clean
                            if (clean.length == 6 && city.isBlank()) {
                                inferRegionFromPin(clean)?.let { info ->
                                    city = info.suggestedCity
                                }
                            }
                            errorText = null
                        },
                        label = { Text("Pincode") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(QuickiRadius.input),
                        colors = softFieldColors(),
                        modifier = Modifier.weight(0.8f).testTag("setup_pincode_input")
                    )
                    OutlinedTextField(
                        value = city,
                        onValueChange = {
                            city = it
                            errorText = null
                        },
                        label = { Text("City / Town") },
                        singleLine = true,
                        shape = RoundedCornerShape(QuickiRadius.input),
                        colors = softFieldColors(),
                        modifier = Modifier.weight(1f).testTag("setup_city_input")
                    )
                }
            }
        }

        if (!errorText.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(errorText.orEmpty(), color = DangerRed, style = MaterialTheme.typography.bodySmall)
        }

        Spacer(Modifier.height(22.dp))
        PrimaryButton(
            text = "Save & Start Exploring",
            onClick = {
                val pinErr = validateCityForPin(city, pincode)
                when {
                    name.trim().length < 2 -> errorText = "Please enter your name."
                    phone.length < 10 -> errorText = "Enter a valid 10-digit mobile number."
                    fullAddress.trim().length < 4 -> errorText = "Enter your full street address."
                    pinErr != null -> errorText = pinErr
                    else -> {
                        errorText = null
                        onSave(name, phone, label, fullAddress, landmark, city, pincode)
                    }
                }
            },
            leadingIcon = Icons.Filled.CheckCircle,
            testTag = "setup_save_button"
        )
        Spacer(Modifier.height(16.dp))
    }
}
