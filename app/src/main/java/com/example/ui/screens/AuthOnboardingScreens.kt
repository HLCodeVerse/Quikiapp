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
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.RoomService
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.autofill.contentType
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import com.example.data.remote.OtpSendResult
import com.example.data.remote.OtpVerifyResult
import com.example.data.remote.QuickiApiClient
import com.example.data.remote.QuickiApiException
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import android.widget.Toast
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import com.example.ui.theme.DealAmber
import com.example.ui.theme.DealAmberText
import com.example.ui.theme.DealAmberTint
import com.example.ui.theme.DividerColor
import com.example.ui.theme.ErrorTint
import com.example.ui.theme.FoodGradientEnd
import com.example.ui.theme.FoodGradientStart
import com.example.ui.theme.FoodPrimary
import com.example.ui.theme.FoodTint
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.GroceryTint
import com.example.ui.theme.QuickiRadius
import com.example.ui.theme.QuickiSpacing
import com.example.ui.theme.ServicesPrimary
import com.example.ui.theme.ServicesTint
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

private enum class MobileAuthStep { ENTER_PHONE, VERIFY_OTP }

@Composable
fun MobileOtpSignInScreen(
    apiClient: QuickiApiClient? = null,
    onAuthSuccess: suspend (result: OtpVerifyResult, phone: String) -> Unit = { _, _ -> },
    onMobileVerified: (suspend (phone: String, name: String) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val phoneFocusRequester = remember { FocusRequester() }
    val otpFocusRequester = remember { FocusRequester() }
    val isServerWaking by (apiClient?.serverWaking?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(false) })

    var isLoading by remember { mutableStateOf(false) }
    var loadingMessage by remember { mutableStateOf("Connecting to server...") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var step by remember { mutableStateOf(MobileAuthStep.ENTER_PHONE) }
    var mobileNumber by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var referralCode by remember { mutableStateOf("") }
    var otpSendResult by remember { mutableStateOf<OtpSendResult?>(null) }
    var isSignupFlow by remember { mutableStateOf(false) }
    var resendSeconds by remember { mutableIntStateOf(0) }
    var resentBanner by remember { mutableStateOf(false) }

    val isPhoneValid = mobileNumber.length == 10

    // Silently wake up backend container while user enters phone number
    LaunchedEffect(apiClient) {
        apiClient?.warmUpServer()
    }

    fun showError(msg: String) {
        errorMessage = msg
        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
    }

    BackHandler(enabled = step == MobileAuthStep.VERIFY_OTP && !isLoading) {
        step = MobileAuthStep.ENTER_PHONE
        otpCode = ""
        errorMessage = null
        resentBanner = false
    }

    LaunchedEffect(step, resendSeconds) {
        if (step == MobileAuthStep.VERIFY_OTP && resendSeconds > 0) {
            delay(1000L)
            resendSeconds -= 1
        }
    }

    LaunchedEffect(resentBanner) {
        if (resentBanner) {
            delay(2500L)
            resentBanner = false
        }
    }

    suspend fun requestOtpFromServer(): OtpSendResult? {
        val client = apiClient ?: return null
        return try {
            client.sendOtp(mobileNumber, "login")
        } catch (err: QuickiApiException) {
            val msgLower = err.message.lowercase()
            val shouldFallbackSignup = err.httpStatus == 404 ||
                err.code in setOf("NOT_FOUND", "USER_NOT_FOUND", "ACCOUNT_NOT_FOUND") ||
                msgLower.contains("not found") ||
                msgLower.contains("register") ||
                msgLower.contains("sign up") ||
                msgLower.contains("signup")
            if (shouldFallbackSignup) {
                client.sendOtp(mobileNumber, "signup")
            } else {
                throw err
            }
        }
    }

    fun startSendOtp(isResend: Boolean = false) {
        if (isLoading) return
        if (mobileNumber.length != 10) {
            showError("Please enter a valid 10-digit mobile number.")
            return
        }
        val client = apiClient
        if (client == null && onMobileVerified != null) {
            errorMessage = null
            otpCode = ""
            resendSeconds = 30
            resentBanner = isResend
            step = MobileAuthStep.VERIFY_OTP
            return
        }
        errorMessage = null
        loadingMessage = if (isResend) "Resending OTP..." else "Sending OTP... Please wait"
        isLoading = true
        scope.launch {
            runCatching { requestOtpFromServer() }
                .onSuccess { res ->
                    if (res != null) {
                        otpSendResult = res
                        isSignupFlow = res.purpose.equals("signup", ignoreCase = true)
                        otpCode = if (res.autofillEnabled && !res.otpAutofill.isNullOrBlank()) {
                            res.otpAutofill.filter(Char::isDigit).take(6)
                        } else {
                            ""
                        }
                        resendSeconds = 30
                        resentBanner = isResend
                        step = MobileAuthStep.VERIFY_OTP
                    }
                    isLoading = false
                }
                .onFailure { err ->
                    isLoading = false
                    val msg = if (err is QuickiApiException) err.toUserFriendlyMessage()
                    else err.message ?: "Unable to send OTP right now. Please try again."
                    showError(msg)
                }
        }
    }

    fun submitOtp(code: String) {
        if (isLoading) return
        val client = apiClient
        if (client == null && onMobileVerified != null) {
            errorMessage = null
            loadingMessage = "Signing in..."
            isLoading = true
            scope.launch {
                onMobileVerified(mobileNumber, fullName.trim())
                isLoading = false
            }
            return
        }
        val otpId = otpSendResult?.otpId.orEmpty()
        if (client == null || otpId.isBlank()) {
            showError("Session expired. Please request a new OTP.")
            return
        }
        if (isSignupFlow && fullName.trim().length < 2) {
            showError("Please enter your full name to create your account.")
            return
        }
        errorMessage = null
        loadingMessage = "Verifying code & signing you in..."
        isLoading = true
        scope.launch {
            runCatching {
                client.verifyOtp(
                    otpId = otpId,
                    otp = code,
                    fullName = fullName.trim().takeIf { it.isNotBlank() },
                    referralCode = referralCode.trim().uppercase().takeIf { it.isNotBlank() },
                    fallbackPhone = mobileNumber
                )
            }.onSuccess { verifyResult ->
                if (verifyResult.accessToken.isBlank()) {
                    isLoading = false
                    showError("Verification incomplete. Please try again.")
                } else {
                    onAuthSuccess(verifyResult, mobileNumber)
                    onMobileVerified?.invoke(mobileNumber, verifyResult.user.name)
                    isLoading = false
                }
            }.onFailure { err ->
                isLoading = false
                val msg = if (err is QuickiApiException) err.toUserFriendlyMessage()
                else err.message ?: "Invalid or expired OTP. Please try again."
                showError(msg)
            }
        }
    }

    val heroScrim = remember {
        Brush.verticalGradient(
            0.0f to Color.Black.copy(alpha = 0.25f),
            0.55f to Color.Black.copy(alpha = 0.52f),
            1.0f to Color(0xFF1A0E07).copy(alpha = 0.88f)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .imePadding()
            .verticalScroll(rememberScrollState())
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Editorial atmospheric photo hero
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(276.dp)
            ) {
                HeroDrawableImage(
                    drawableRes = R.drawable.quicki_auth_hero,
                    contentDescription = "Quiki food, groceries and services",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(modifier = Modifier.fillMaxSize().background(heroScrim))

                // Top-left back button when on OTP step
                androidx.compose.animation.AnimatedVisibility(
                    visible = step == MobileAuthStep.VERIFY_OTP,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(120)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(start = 10.dp, top = 8.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (!isLoading) {
                                step = MobileAuthStep.ENTER_PHONE
                                otpCode = ""
                                errorMessage = null
                                resentBanner = false
                            }
                        },
                        modifier = Modifier.testTag("otp_back_button")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.42f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back to mobile number",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Centered brand identity + delivery promise pill
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .statusBarsPadding()
                        .padding(bottom = 26.dp, top = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    QuickiBrandWordmark(iconSize = 38, fontSizeSp = 32, lightMode = true)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Food  ·  Groceries  ·  Services",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.4.sp
                        ),
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(QuickiRadius.pill),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = DealAmber,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Fast doorstep delivery in minutes",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Rounded sheet overlapping hero cleanly (no negative offset clipping)
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 248.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 22.dp, vertical = 22.dp)
                ) {
                    // Sleek 2-step indicator
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val step1W by animateDpAsState(
                                targetValue = if (step == MobileAuthStep.ENTER_PHONE) 28.dp else 10.dp,
                                animationSpec = tween(220),
                                label = "step1_w"
                            )
                            val step2W by animateDpAsState(
                                targetValue = if (step == MobileAuthStep.VERIFY_OTP) 28.dp else 10.dp,
                                animationSpec = tween(220),
                                label = "step2_w"
                            )
                            Box(
                                modifier = Modifier
                                    .width(step1W)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(FoodPrimary)
                            )
                            Box(
                                modifier = Modifier
                                    .width(step2W)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (step == MobileAuthStep.VERIFY_OTP) FoodPrimary else DividerColor
                                    )
                            )
                        }
                        Surface(
                            color = FoodTint,
                            shape = RoundedCornerShape(QuickiRadius.pill)
                        ) {
                            Text(
                                text = if (step == MobileAuthStep.ENTER_PHONE) "Step 1 of 2" else "Step 2 of 2",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = FoodPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            if (targetState == MobileAuthStep.VERIFY_OTP) {
                                (slideInHorizontally(tween(240)) { it / 3 } + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(tween(200)) { -it / 4 } + fadeOut(tween(150)))
                            } else {
                                (slideInHorizontally(tween(240)) { -it / 3 } + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(tween(200)) { it / 4 } + fadeOut(tween(150)))
                            }
                        },
                        label = "auth_step_transition"
                    ) { currentStep ->
                        when (currentStep) {
                            MobileAuthStep.ENTER_PHONE -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(
                                            text = stringResource(R.string.auth_title_phone),
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontSize = 24.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = stringResource(R.string.auth_subtitle_phone),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextMuted
                                        )
                                    }

                                    Spacer(Modifier.height(2.dp))

                                    // Clean unified +91 mobile input card
                                    val fieldBorder by animateColorAsState(
                                        targetValue = if (isPhoneValid) GroceryPrimary else FoodPrimary.copy(alpha = 0.55f),
                                        animationSpec = tween(200),
                                        label = "phone_card_border"
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = SurfaceSoft,
                                        border = BorderStroke(1.5.dp, fieldBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier
                                                    .clickable { phoneFocusRequester.requestFocus() }
                                                    .padding(vertical = 10.dp)
                                            ) {
                                                Text(text = "🇮🇳", fontSize = 18.sp)
                                                Text(
                                                    text = "+91",
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = TextPrimary
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .padding(horizontal = 12.dp)
                                                    .width(1.dp)
                                                    .height(26.dp)
                                                    .background(DividerColor)
                                            )
                                            BasicTextField(
                                                value = mobileNumber,
                                                onValueChange = { raw ->
                                                    mobileNumber = raw.filter(Char::isDigit).take(10)
                                                    errorMessage = null
                                                },
                                                singleLine = true,
                                                textStyle = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 1.2.sp,
                                                    color = TextPrimary
                                                ),
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                                cursorBrush = SolidColor(FoodPrimary),
                                                decorationBox = { inner ->
                                                    Box(
                                                        contentAlignment = Alignment.CenterStart,
                                                        modifier = Modifier.padding(vertical = 12.dp)
                                                    ) {
                                                        if (mobileNumber.isEmpty()) {
                                                            Text(
                                                                text = "98765 43210",
                                                                style = MaterialTheme.typography.titleMedium.copy(
                                                                    fontWeight = FontWeight.Medium,
                                                                    letterSpacing = 1.2.sp
                                                                ),
                                                                color = TextMuted.copy(alpha = 0.65f)
                                                            )
                                                        }
                                                        inner()
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .focusRequester(phoneFocusRequester)
                                                    .contentType(ContentType.PhoneNumber)
                                                    .testTag("auth_phone_input")
                                            )
                                            if (isPhoneValid) {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = "Valid mobile number",
                                                    tint = GroceryPrimary,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            } else if (mobileNumber.isNotEmpty()) {
                                                IconButton(
                                                    onClick = {
                                                        mobileNumber = ""
                                                        errorMessage = null
                                                    },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Close,
                                                        contentDescription = "Clear mobile number",
                                                        tint = TextMuted,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Compact digit counter & quick categories line
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${mobileNumber.length}/10 digits",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isPhoneValid) GroceryPrimary else TextMuted
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            PillTag("Food", FoodPrimary, FoodTint)
                                            PillTag("Grocery", GroceryPrimary, GroceryTint)
                                            PillTag("Services", ServicesPrimary, ServicesTint)
                                        }
                                    }

                                    AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                                        Surface(
                                            color = ErrorTint,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = errorMessage.orEmpty(),
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                color = DangerRed,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }

                                    AnimatedVisibility(visible = isLoading) {
                                        Surface(
                                            color = FoodTint,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                CircularProgressIndicator(
                                                    color = FoodPrimary,
                                                    strokeWidth = 2.2.dp,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = if (isServerWaking) "Waking up server & retrying..." else loadingMessage,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = FoodPrimary
                                                )
                                            }
                                        }
                                    }

                                    PrimaryButton(
                                        text = if (isLoading) "Sending OTP..." else stringResource(R.string.auth_send_otp),
                                        onClick = { startSendOtp(isResend = false) },
                                        enabled = isPhoneValid && !isLoading,
                                        loading = isLoading,
                                        trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                                        testTag = "send_otp_button"
                                    )

                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.VerifiedUser,
                                            contentDescription = null,
                                            tint = GroceryPrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.auth_mobile_privacy_note),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }
                                }
                            }

                            MobileAuthStep.VERIFY_OTP -> {
                                val autofillCode = otpSendResult?.otpAutofill?.takeIf {
                                    otpSendResult?.autofillEnabled == true && it.isNotBlank()
                                }
                                LaunchedEffect(Unit) {
                                    delay(220L)
                                    runCatching { otpFocusRequester.requestFocus() }
                                }
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = stringResource(R.string.auth_title_otp),
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontSize = 24.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            color = TextPrimary
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "Code sent to ${otpSendResult?.phoneMasked ?: "+91 ${formatPhoneSpaced(mobileNumber)}"}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextMuted
                                            )
                                            Surface(
                                                onClick = {
                                                    if (!isLoading) {
                                                        step = MobileAuthStep.ENTER_PHONE
                                                        otpCode = ""
                                                        errorMessage = null
                                                        resentBanner = false
                                                    }
                                                },
                                                shape = RoundedCornerShape(QuickiRadius.pill),
                                                color = FoodTint,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("change_phone_button")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Edit,
                                                        contentDescription = "Edit mobile number",
                                                        tint = FoodPrimary,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = stringResource(R.string.auth_change_number),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = FoodPrimary
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (isSignupFlow) {
                                        OutlinedTextField(
                                            value = fullName,
                                            onValueChange = {
                                                fullName = it.take(60)
                                                errorMessage = null
                                            },
                                            label = { Text("Your Full Name (New Account)") },
                                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            colors = softFieldColors(),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("auth_signup_name_input")
                                        )
                                        OutlinedTextField(
                                            value = referralCode,
                                            onValueChange = {
                                                referralCode = it.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '-' }.take(20)
                                                errorMessage = null
                                            },
                                            label = { Text("Referral Code (Optional)") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            colors = softFieldColors(),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("auth_signup_referral_input")
                                        )
                                    }

                                    Spacer(Modifier.height(2.dp))

                                    OtpSixBoxInput(
                                        otp = otpCode,
                                        focusRequester = otpFocusRequester,
                                        hasError = !errorMessage.isNullOrBlank(),
                                        onOtpChange = { raw ->
                                            val clean = raw.filter(Char::isDigit).take(6)
                                            otpCode = clean
                                            errorMessage = null
                                            if (clean.length == 6 && (!isSignupFlow || fullName.trim().length >= 2)) {
                                                submitOtp(clean)
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    AnimatedVisibility(visible = resentBanner) {
                                        Surface(
                                            color = GroceryTint,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "A fresh verification code has been sent.",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = GroceryPrimary,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            )
                                        }
                                    }

                                    AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                                        Surface(
                                            color = ErrorTint,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = errorMessage.orEmpty(),
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                color = DangerRed,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }

                                    if (autofillCode != null) {
                                        Surface(
                                            color = DealAmberTint,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 12.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Lock,
                                                        contentDescription = null,
                                                        tint = DealAmberText,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = "Dev OTP: $autofillCode",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = DealAmberText
                                                    )
                                                }
                                                TextButton(
                                                    onClick = {
                                                        otpCode = autofillCode
                                                        errorMessage = null
                                                        if (!isSignupFlow || fullName.trim().length >= 2) {
                                                            submitOtp(autofillCode)
                                                        }
                                                    },
                                                    modifier = Modifier.testTag("autofill_otp_chip")
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.auth_autofill_otp),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = FoodPrimary
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    AnimatedVisibility(visible = isLoading) {
                                        Surface(
                                            color = FoodTint,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                CircularProgressIndicator(
                                                    color = FoodPrimary,
                                                    strokeWidth = 2.2.dp,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = if (isServerWaking) "Waking up server & retrying..." else loadingMessage,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = FoodPrimary
                                                )
                                            }
                                        }
                                    }

                                    PrimaryButton(
                                        text = if (isLoading) "Verifying..." else stringResource(R.string.auth_verify_otp),
                                        onClick = { submitOtp(otpCode) },
                                        enabled = otpCode.length == 6 && !isLoading,
                                        loading = isLoading,
                                        leadingIcon = Icons.Filled.CheckCircle,
                                        testTag = "verify_otp_button"
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Didn't receive the code?",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextMuted
                                        )
                                        TextButton(
                                            onClick = { startSendOtp(isResend = true) },
                                            enabled = resendSeconds == 0 && !isLoading,
                                            modifier = Modifier.testTag("resend_otp_button")
                                        ) {
                                            Text(
                                                text = if (resendSeconds > 0) {
                                                    "Resend in 0:${resendSeconds.toString().padStart(2, '0')}"
                                                } else {
                                                    stringResource(R.string.auth_resend_otp)
                                                },
                                                color = if (resendSeconds > 0) TextMuted else FoodPrimary,
                                                fontWeight = FontWeight.Bold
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
    }
}

private fun formatPhoneSpaced(phone: String): String =
    if (phone.length == 10) "${phone.take(5)} ${phone.drop(5)}" else phone

@Composable
private fun OtpSixBoxInput(
    otp: String,
    focusRequester: FocusRequester,
    hasError: Boolean = false,
    onOtpChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BasicTextField(
        value = otp,
        onValueChange = { raw -> onOtpChange(raw.filter(Char::isDigit).take(6)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        singleLine = true,
        cursorBrush = SolidColor(Color.Transparent),
        modifier = modifier
            .focusRequester(focusRequester)
            .testTag("otp_input"),
        decorationBox = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { focusRequester.requestFocus() },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(6) { index ->
                    val char = otp.getOrNull(index)?.toString().orEmpty()
                    val isCurrent = index == otp.length.coerceAtMost(5)
                    val borderColor by animateColorAsState(
                        targetValue = when {
                            hasError -> DangerRed
                            isCurrent -> FoodPrimary
                            char.isNotEmpty() -> FoodPrimary.copy(alpha = 0.55f)
                            else -> DividerColor
                        },
                        animationSpec = tween(180),
                        label = "otp_border_$index"
                    )
                    val boxScale by animateFloatAsState(
                        targetValue = if (char.isNotEmpty()) 1.03f else 1f,
                        animationSpec = tween(140),
                        label = "otp_scale_$index"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .graphicsLayer {
                                scaleX = boxScale
                                scaleY = boxScale
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isCurrent || char.isNotEmpty()) Color.White else SurfaceSoft)
                            .border(
                                width = if (isCurrent || hasError || char.isNotEmpty()) 1.6.dp else 1.dp,
                                color = borderColor,
                                shape = RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = char,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = if (hasError) DangerRed else TextPrimary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    )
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
