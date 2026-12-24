package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.RoomService
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.core.inferRegionFromPin
import com.example.core.validateCityForPin
import com.example.data.repository.attemptAutoSignIn
import com.example.data.repository.isGoogleSignInConfigured
import com.example.data.repository.launchInteractiveGoogleSignIn
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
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
            contentDescription = "Quicki logo",
            tint = if (lightMode) Color.White else FoodPrimary,
            modifier = Modifier.size(iconSize.dp)
        )
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = if (lightMode) Color.White else TextPrimary, fontWeight = FontWeight.ExtraBold)) {
                    append("Qui")
                }
                withStyle(SpanStyle(color = if (lightMode) Color.White else FoodPrimary, fontWeight = FontWeight.ExtraBold)) {
                    append("cki")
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
    val headlineLine1: String,
    val headlineLine2: String,
    val subtitle: String,
    val accent: Color,
    val imageRes: Int
)

@Composable
fun OnboardingScreen(onFinishOnboarding: () -> Unit) {
    val pages = remember {
        listOf(
            OnboardingPage(
                headlineLine1 = "Delicious Food",
                headlineLine2 = "Delivered Fast!",
                subtitle = "Your favourite food,\nhot at your doorstep.",
                accent = FoodPrimary,
                imageRes = R.drawable.img_onboard_biryani_bowl
            ),
            OnboardingPage(
                headlineLine1 = "Fresh Groceries",
                headlineLine2 = "In Minutes!",
                subtitle = "Farm vegetables, dairy & daily\nessentials packed with care.",
                accent = GroceryPrimary,
                imageRes = R.drawable.img_onboard_grocery_bowl
            ),
            OnboardingPage(
                headlineLine1 = "Home Services",
                headlineLine2 = "Pros On Tap!",
                subtitle = "Verified electricians, plumbers &\ncleaners at your chosen slot.",
                accent = ServicesPrimary,
                imageRes = R.drawable.img_onboard_services_kit
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val currentAccent by animateColorAsState(pages[pagerState.currentPage].accent, tween(220), label = "onb_accent")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.RoomService, contentDescription = null, tint = currentAccent, modifier = Modifier.size(22.dp))
                Text(
                    text = "Quicki",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = TextPrimary
                )
            }
            TextButton(
                onClick = onFinishOnboarding,
                modifier = Modifier.testTag("onboarding_skip_button")
            ) {
                Text("Skip", style = MaterialTheme.typography.labelLarge, color = TextMuted)
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { index ->
            val page = pages[index]
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = page.headlineLine1,
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 28.sp, lineHeight = 34.sp),
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = page.headlineLine2,
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 28.sp, lineHeight = 34.sp),
                    color = page.accent,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = page.subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                HeroDrawableImage(
                    drawableRes = page.imageRes,
                    contentDescription = "${page.headlineLine1} ${page.headlineLine2}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .aspectRatio(1f)
                )
            }
        }

        // Clean dot indicators
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(pages.size) { i ->
                val selected = pagerState.currentPage == i
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(8.dp)
                        .width(if (selected) 24.dp else 8.dp)
                        .clip(CircleShape)
                        .background(if (selected) currentAccent else DividerColor)
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        PrimaryButton(
            text = if (pagerState.currentPage < pages.lastIndex) "Next" else "Get Started",
            onClick = {
                if (pagerState.currentPage < pages.lastIndex) {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                } else {
                    onFinishOnboarding()
                }
            },
            useGradient = pagerState.currentPage == 0,
            containerColor = if (pagerState.currentPage == 0) null else currentAccent,
            testTag = "onboarding_next_button"
        )
        Spacer(Modifier.height(4.dp))
        TextButton(
            onClick = onFinishOnboarding,
            modifier = Modifier.testTag("onboarding_signin_link")
        ) {
            Text(
                text = "Sign In",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )
        }
    }
}

private const val DEMO_OTP_CODE = "123456"

private enum class AuthMode { LOGIN, SIGN_UP }
private enum class MobileAuthStep { ENTER_DETAILS, VERIFY_OTP, VERIFIED }

@Composable
fun GoogleSignInScreen(
    onAuthSuccess: () -> Unit,
    onMobileVerified: suspend (phone: String, name: String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var authMode by remember { mutableStateOf(AuthMode.LOGIN) }
    var step by remember { mutableStateOf(MobileAuthStep.ENTER_DETAILS) }
    var fullName by remember { mutableStateOf("") }
    var mobileNumber by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var resendSeconds by remember { mutableStateOf(0) }

    // Silent auto sign-in check on startup
    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    LaunchedEffect(step, resendSeconds) {
        if (step == MobileAuthStep.VERIFY_OTP && resendSeconds > 0) {
            delay(1000L)
            resendSeconds -= 1
        }
    }

    fun startGoogleSignIn() {
        if (isLoading) return
        errorMessage = null
        isLoading = true
        launchInteractiveGoogleSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
            },
            onAuthCancelled = {
                isLoading = false
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .imePadding()
            .verticalScroll(rememberScrollState())
    ) {
        // Warm full-bleed food photo header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
        ) {
            HeroDrawableImage(
                drawableRes = R.drawable.img_food_showcase,
                contentDescription = "Quicki food delivery",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.28f),
                            0.65f to Color.Black.copy(alpha = 0.52f),
                            1.0f to Color.Black.copy(alpha = 0.78f)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .statusBarsPadding()
                    .padding(bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                QuickiBrandWordmark(iconSize = 36, fontSizeSp = 30, lightMode = true)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Order  ·  Enjoy  ·  Repeat",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = Color.White.copy(alpha = 0.88f)
                )
            }
        }

        // Overlapping pure white bottom sheet (28dp top radius)
        Surface(
            color = BackgroundLight,
            shape = RoundedCornerShape(topStart = QuickiRadius.sheetTop, topEnd = QuickiRadius.sheetTop),
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-28).dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (authMode == AuthMode.LOGIN) "Welcome back" else "Create your account",
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold),
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillTag("Food", FoodPrimary, FoodTint)
                    PillTag("Grocery", GroceryPrimary, GroceryTint)
                    PillTag("Services", ServicesPrimary, ServicesTint)
                }

                Spacer(Modifier.height(18.dp))

                // Login / Sign Up segmented switcher
                Surface(
                    shape = RoundedCornerShape(QuickiRadius.input),
                    color = SurfaceSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        AuthModeTab(
                            label = stringResource(R.string.auth_tab_login),
                            selected = authMode == AuthMode.LOGIN,
                            modifier = Modifier.weight(1f).testTag("auth_tab_login"),
                            onClick = {
                                authMode = AuthMode.LOGIN
                                step = MobileAuthStep.ENTER_DETAILS
                                otpCode = ""
                                errorMessage = null
                            }
                        )
                        AuthModeTab(
                            label = stringResource(R.string.auth_tab_signup),
                            selected = authMode == AuthMode.SIGN_UP,
                            modifier = Modifier.weight(1f).testTag("auth_tab_signup"),
                            onClick = {
                                authMode = AuthMode.SIGN_UP
                                step = MobileAuthStep.ENTER_DETAILS
                                otpCode = ""
                                errorMessage = null
                            }
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                when (step) {
                    MobileAuthStep.ENTER_DETAILS -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (authMode == AuthMode.SIGN_UP) {
                                OutlinedTextField(
                                    value = fullName,
                                    onValueChange = { fullName = it },
                                    label = { Text("Full Name") },
                                    leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, tint = TextMuted) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(QuickiRadius.input),
                                    colors = softFieldColors(),
                                    modifier = Modifier.fillMaxWidth().testTag("auth_name_input")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = SurfaceSoft,
                                    shape = RoundedCornerShape(QuickiRadius.input),
                                    modifier = Modifier.height(56.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    ) {
                                        Text(
                                            text = "🇮🇳 +91",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = TextPrimary
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = mobileNumber,
                                    onValueChange = {
                                        mobileNumber = it.filter { ch -> ch.isDigit() }.take(10)
                                        errorMessage = null
                                    },
                                    placeholder = { Text("10-digit mobile number", color = TextMuted) },
                                    leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null, tint = TextMuted) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    shape = RoundedCornerShape(QuickiRadius.input),
                                    colors = softFieldColors(),
                                    modifier = Modifier.weight(1f).testTag("auth_phone_input")
                                )
                            }

                            Surface(
                                color = DealAmberTint,
                                shape = RoundedCornerShape(QuickiRadius.input),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Sms,
                                        contentDescription = null,
                                        tint = DealAmberText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.auth_demo_otp_badge),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = DealAmberText
                                    )
                                }
                            }

                            Spacer(Modifier.height(4.dp))
                            PrimaryButton(
                                text = stringResource(R.string.auth_send_otp),
                                onClick = {
                                    when {
                                        authMode == AuthMode.SIGN_UP && fullName.trim().length < 2 -> {
                                            errorMessage = "Please enter your full name."
                                        }
                                        mobileNumber.length != 10 -> {
                                            errorMessage = "Enter a valid 10-digit mobile number."
                                        }
                                        else -> {
                                            errorMessage = null
                                            otpCode = ""
                                            resendSeconds = 30
                                            step = MobileAuthStep.VERIFY_OTP
                                        }
                                    }
                                },
                                enabled = !isLoading,
                                trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                                testTag = "send_otp_button"
                            )
                        }
                    }

                    MobileAuthStep.VERIFY_OTP -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Enter 6-digit OTP",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Sent to +91 $mobileNumber",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        step = MobileAuthStep.ENTER_DETAILS
                                        otpCode = ""
                                        errorMessage = null
                                    },
                                    modifier = Modifier.testTag("change_phone_button")
                                ) {
                                    Text(stringResource(R.string.auth_change_number), color = FoodPrimary, fontWeight = FontWeight.Bold)
                                }
                            }

                            // 6-box crisp OTP input matching IMAGE 2 prompt
                            OtpSixBoxInput(
                                otp = otpCode,
                                onOtpChange = {
                                    otpCode = it.filter { ch -> ch.isDigit() }.take(6)
                                    errorMessage = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            )

                            Surface(
                                color = DealAmberTint,
                                shape = RoundedCornerShape(QuickiRadius.input),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(R.string.auth_demo_otp_badge),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = DealAmberText,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            otpCode = DEMO_OTP_CODE
                                            errorMessage = null
                                        },
                                        modifier = Modifier.testTag("autofill_otp_chip")
                                    ) {
                                        Text(
                                            text = "Autofill",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = FoodPrimary
                                        )
                                    }
                                }
                            }

                            PrimaryButton(
                                text = stringResource(R.string.auth_verify_otp),
                                onClick = {
                                    if (otpCode != DEMO_OTP_CODE) {
                                        errorMessage = "Invalid OTP. Please enter demo OTP $DEMO_OTP_CODE."
                                    } else {
                                        errorMessage = null
                                        isLoading = true
                                        scope.launch {
                                            onMobileVerified(mobileNumber, if (authMode == AuthMode.SIGN_UP) fullName.trim() else "")
                                            isLoading = false
                                        }
                                    }
                                },
                                enabled = !isLoading,
                                loading = isLoading,
                                leadingIcon = Icons.Filled.CheckCircle,
                                testTag = "verify_otp_button"
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                TextButton(
                                    onClick = {
                                        otpCode = ""
                                        resendSeconds = 30
                                        errorMessage = null
                                    },
                                    enabled = resendSeconds == 0,
                                    modifier = Modifier.testTag("resend_otp_button")
                                ) {
                                    Text(
                                        text = if (resendSeconds > 0) "Resend OTP in ${resendSeconds}s" else stringResource(R.string.auth_resend_otp),
                                        color = if (resendSeconds > 0) TextMuted else FoodPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    MobileAuthStep.VERIFIED -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                color = GroceryTint,
                                shape = RoundedCornerShape(QuickiRadius.input),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = GroceryPrimary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "+91 $mobileNumber verified",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = GroceryPrimary
                                        )
                                        Text(
                                            text = stringResource(R.string.auth_mobile_verified_note),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }
                            PrimaryButton(
                                text = stringResource(R.string.auth_complete_google),
                                onClick = { startGoogleSignIn() },
                                enabled = !isLoading,
                                loading = isLoading,
                                containerColor = TextPrimary,
                                useGradient = false,
                                testTag = "finish_google_sign_in_button"
                            )
                            TextButton(
                                onClick = {
                                    step = MobileAuthStep.ENTER_DETAILS
                                    otpCode = ""
                                    errorMessage = null
                                },
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Text("Use a different mobile number", color = TextMuted)
                            }
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = ErrorTint,
                        shape = RoundedCornerShape(QuickiRadius.input),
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

                if (step != MobileAuthStep.VERIFIED) {
                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = DividerColor)
                        Text(
                            text = stringResource(R.string.auth_or_divider),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextMuted
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = DividerColor)
                    }

                    Spacer(Modifier.height(14.dp))
                    SecondaryButton(
                        text = if (isLoading) "Signing in..." else "${stringResource(R.string.sign_in_google)} (Cloud DB)",
                        onClick = { startGoogleSignIn() },
                        enabled = !isLoading,
                        strokeColor = DividerColor,
                        textColor = TextPrimary,
                        testTag = "google_sign_in_button"
                    )
                }

                val googleConfigured = remember(context) { isGoogleSignInConfigured(context) }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (googleConfigured) {
                        "Google Sign-In syncs profile, orders & coins to Cloud Firestore. Demo OTP (123456) saves locally on this device."
                    } else {
                        "Google Sign-In needs google-services.json Web Client ID (in CI add GOOGLE_SERVICES_JSON secret). Use Mobile + Demo OTP 123456 right now."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun OtpSixBoxInput(
    otp: String,
    onOtpChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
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
                            isCurrent -> FoodPrimary
                            char.isNotEmpty() -> FoodPrimary.copy(alpha = 0.45f)
                            else -> Color.Transparent
                        },
                        animationSpec = tween(180),
                        label = "otp_border_$index"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(QuickiRadius.input))
                            .background(if (isCurrent) Color.White else SurfaceSoft)
                            .border(
                                width = if (isCurrent || char.isNotEmpty()) 1.5.dp else 0.dp,
                                color = borderColor,
                                shape = RoundedCornerShape(QuickiRadius.input)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = char,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = TextPrimary,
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
private fun AuthModeTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) Color.White else Color.Transparent,
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier.height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) FoodPrimary else TextMuted
            )
        }
    }
}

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
