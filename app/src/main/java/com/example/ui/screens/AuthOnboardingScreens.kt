package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.repository.attemptAutoSignIn
import com.example.data.repository.isGoogleSignInConfigured
import com.example.data.repository.launchInteractiveGoogleSignIn
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.FoodPrimary
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.ServicesPrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(1100L)
        onFinished()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFD93A24), Color(0xFFB52B19))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                modifier = Modifier.size(96.dp),
                shape = RoundedCornerShape(28.dp),
                color = Color.White,
                shadowElevation = 12.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = "Quicki Logo",
                        tint = FoodPrimary,
                        modifier = Modifier.size(54.dp)
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Quicki",
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Food • Groceries • Home Services",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.88f)
            )
        }
    }
}

private data class OnboardingPage(
    val title: String,
    val subtitle: String,
    val badge: String,
    val accent: Color,
    val imageRes: Int
)

@Composable
fun OnboardingScreen(onFinishOnboarding: () -> Unit) {
    val pages = remember {
        listOf(
            OnboardingPage(
                title = "Hot food, delivered fast",
                subtitle = "Order biryani, dosa, thalis & late-night chai from top kitchens around you in minutes.",
                badge = "FOOD DELIVERY",
                accent = FoodPrimary,
                imageRes = R.drawable.img_banner_food
            ),
            OnboardingPage(
                title = "Fresh groceries in 12 mins",
                subtitle = "Farm vegetables, A2 dairy, pantry staples & snacks with transparent stock and instant checkout.",
                badge = "GROCERY EXPRESS",
                accent = GroceryPrimary,
                imageRes = R.drawable.img_banner_grocery
            ),
            OnboardingPage(
                title = "Trusted home pros on tap",
                subtitle = "Book verified electricians, plumbers, AC experts, salon stylists, cleaners & pandits with slot locking.",
                badge = "LOCAL SERVICES",
                accent = GroceryPrimary,
                imageRes = R.drawable.img_banner_services
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val currentAccent by animateColorAsState(pages[pagerState.currentPage].accent, tween(320), label = "onb_accent")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Quicki",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = currentAccent
            )
            TextButton(
                onClick = onFinishOnboarding,
                modifier = Modifier.testTag("onboarding_skip_button")
            ) {
                Text("Skip", color = TextMuted)
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) { index ->
            val page = pages[index]
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth().height(250.dp)
                ) {
                    Image(
                        painter = painterResource(page.imageRes),
                        contentDescription = page.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(Modifier.height(28.dp))
                Surface(
                    color = page.accent.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = page.badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = page.accent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = page.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = page.subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(pages.size) { i ->
                val selected = pagerState.currentPage == i
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(8.dp)
                        .width(if (selected) 26.dp else 8.dp)
                        .clip(CircleShape)
                        .background(if (selected) currentAccent else currentAccent.copy(alpha = 0.25f))
                )
            }
        }

        Spacer(Modifier.height(22.dp))
        Button(
            onClick = {
                if (pagerState.currentPage < pages.lastIndex) {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                } else {
                    onFinishOnboarding()
                }
            },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = currentAccent),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("onboarding_next_button")
        ) {
            Text(
                text = if (pagerState.currentPage < pages.lastIndex) "Next" else "Get Started",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(Modifier.width(6.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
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
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier.size(36.dp),
                shape = RoundedCornerShape(12.dp),
                color = FoodPrimary
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
            Text(
                text = "Quicki",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = TextPrimary
            )
        }

        Spacer(Modifier.height(14.dp))
        Image(
            painter = painterResource(id = R.drawable.img_hero_quicki),
            contentDescription = "Quicki food, grocery, and home services",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(20.dp))
        )

        Spacer(Modifier.height(16.dp))
        Text(
            text = if (authMode == AuthMode.LOGIN) "Welcome back" else "Create your account",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillTag("Food", FoodPrimary)
            PillTag("Grocery", GroceryPrimary)
            PillTag("Services", ServicesPrimary)
        }

        Spacer(Modifier.height(16.dp))

        // Login / Sign Up segmented switcher
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFFECECF2),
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

        Spacer(Modifier.height(14.dp))

        // Mobile + Dummy OTP card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (step) {
                    MobileAuthStep.ENTER_DETAILS -> {
                        if (authMode == AuthMode.SIGN_UP) {
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it },
                                label = { Text("Full Name") },
                                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().testTag("auth_name_input")
                            )
                        }
                        OutlinedTextField(
                            value = mobileNumber,
                            onValueChange = {
                                mobileNumber = it.filter { ch -> ch.isDigit() }.take(10)
                                errorMessage = null
                            },
                            label = { Text("Mobile Number") },
                            prefix = { Text("+91 ") },
                            leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("auth_phone_input")
                        )

                        Surface(
                            color = Color(0xFFFFF7E6),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFFFFB020).copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Sms,
                                    contentDescription = null,
                                    tint = Color(0xFF9A6200),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.auth_demo_otp_badge),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFF6B4400)
                                )
                            }
                        }

                        Button(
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
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FoodPrimary, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("send_otp_button")
                        ) {
                            Text(
                                text = stringResource(R.string.auth_send_otp),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }

                    MobileAuthStep.VERIFY_OTP -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Enter OTP",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Sent to +91 $mobileNumber (Demo)",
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
                                Text(stringResource(R.string.auth_change_number), color = FoodPrimary)
                            }
                        }

                        Surface(
                            color = Color(0xFFFFF7E6),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFFFFB020).copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.auth_demo_otp_badge),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF6B4400),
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
                                        text = stringResource(R.string.auth_autofill_otp),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = FoodPrimary
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = otpCode,
                            onValueChange = {
                                otpCode = it.filter { ch -> ch.isDigit() }.take(6)
                                errorMessage = null
                            },
                            label = { Text("6-Digit Demo OTP") },
                            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                            placeholder = { Text(DEMO_OTP_CODE) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("otp_input")
                        )

                        Button(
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
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FoodPrimary, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("verify_otp_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Verifying...")
                            } else {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.auth_verify_otp),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }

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
                                    text = if (resendSeconds > 0) "Resend Demo OTP in ${resendSeconds}s" else stringResource(R.string.auth_resend_otp),
                                    color = if (resendSeconds > 0) TextMuted else FoodPrimary
                                )
                            }
                        }
                    }

                    MobileAuthStep.VERIFIED -> {
                        Surface(
                            color = Color(0xFFEAF7F0),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GroceryPrimary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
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

                        Button(
                            onClick = { startGoogleSignIn() },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TextPrimary, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("finish_google_sign_in_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Signing in...")
                            } else {
                                Text(
                                    text = stringResource(R.string.auth_complete_google),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }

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
        }

        if (!errorMessage.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Surface(
                color = Color(0xFFFDECEB),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFFB3261E).copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFB3261E),
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (step != MobileAuthStep.VERIFIED) {
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline)
                Text(
                    text = stringResource(R.string.auth_or_divider),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextMuted
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline)
            }

            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = { startGoogleSignIn() },
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("google_sign_in_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = FoodPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Signing in...", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                } else {
                    Surface(shape = CircleShape, color = Color(0xFFFFF0ED), modifier = Modifier.size(24.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("G", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), color = FoodPrimary)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "${stringResource(R.string.sign_in_google)} (Cloud DB)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                }
            }
        }

        val googleConfigured = remember(context) { isGoogleSignInConfigured(context) }
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (googleConfigured) {
                "Google Sign-In syncs your profile, addresses & orders to Cloud Firestore. Demo OTP (123456) saves locally on this device."
            } else {
                "Google Sign-In needs google-services.json Web Client ID (in CI add GOOGLE_SERVICES_JSON secret). You can sign in right now with Mobile + Demo OTP 123456."
            },
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
            textAlign = TextAlign.Center
        )
    }
}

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
private fun PillTag(label: String, color: Color) {
    Surface(color = color.copy(alpha = 0.1f), shape = RoundedCornerShape(50)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun ProfileSetupScreen(
    initialName: String,
    initialPhone: String = "",
    email: String,
    onSave: (
        name: String,
        phone: String,
        label: String,
        fullAddress: String,
        landmark: String,
        city: String,
        pincode: String
    ) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var phone by remember(initialPhone) { mutableStateOf(initialPhone.filter { it.isDigit() }.take(10)) }
    var label by remember { mutableStateOf("Home") }
    var fullAddress by remember { mutableStateOf("") }
    var landmark by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("Bengaluru") }
    var pincode by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Surface(
            color = FoodPrimary.copy(alpha = 0.1f),
            shape = RoundedCornerShape(50)
        ) {
            Text(
                text = "QUICK SETUP",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = FoodPrimary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text("Complete your profile", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Signed in as $email. Add your contact & delivery address to get started.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted
        )

        Spacer(Modifier.height(20.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("setup_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { ch -> ch.isDigit() }.take(10) },
                    label = { Text("Mobile Number (10 digits)") },
                    prefix = { Text("+91 ") },
                    leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("setup_phone_input")
                )

                Text("Address Tag", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Home" to Icons.Filled.Home, "Work" to Icons.Filled.Work, "Other" to Icons.Filled.LocationOn).forEach { (tag, icon) ->
                        FilterChip(
                            selected = label == tag,
                            onClick = { label = tag },
                            label = { Text(tag) },
                            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FoodPrimary.copy(alpha = 0.14f),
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
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("setup_address_input")
                )
                OutlinedTextField(
                    value = landmark,
                    onValueChange = { landmark = it },
                    label = { Text("Landmark (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("setup_city_input")
                    )
                    OutlinedTextField(
                        value = pincode,
                        onValueChange = { pincode = it.filter { ch -> ch.isDigit() }.take(6) },
                        label = { Text("Pincode") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(0.8f).testTag("setup_pincode_input")
                    )
                }
            }
        }

        if (!errorText.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(errorText.orEmpty(), color = Color(0xFFB3261E), style = MaterialTheme.typography.bodySmall)
        }

        Spacer(Modifier.height(22.dp))
        Button(
            onClick = {
                when {
                    name.trim().length < 2 -> errorText = "Please enter your name."
                    phone.length < 10 -> errorText = "Enter a valid 10-digit mobile number."
                    fullAddress.trim().length < 4 -> errorText = "Enter your full street address."
                    city.trim().length < 2 -> errorText = "Enter your city."
                    pincode.length < 4 -> errorText = "Enter a valid pincode."
                    else -> {
                        errorText = null
                        onSave(name, phone, label, fullAddress, landmark, city, pincode)
                    }
                }
            },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = FoodPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("setup_save_button")
        ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Save & Start Exploring", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        }
    }
}
