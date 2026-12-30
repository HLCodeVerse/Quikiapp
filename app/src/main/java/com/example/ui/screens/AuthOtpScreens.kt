package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.core.PhoneNumberHintEffect
import com.example.core.SmsRetrieverEffect
import com.example.data.remote.OtpSendResult
import com.example.data.remote.OtpVerifyResult
import com.example.data.remote.QuickiApiClient
import com.example.data.remote.QuickiApiException
import com.example.ui.theme.PlusJakartaSans
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private object AuthTokens {
    val Background = Color(0xFFFFFFFF)
    val Primary = Color(0xFFC2410C)
    val PrimaryPressed = Color(0xFF9A3412)
    val TextPrimary = Color(0xFF111827)
    val TextSecondary = Color(0xFF6B7280)
    val Border = Color(0xFFE5E7EB)
    val InputFill = Color(0xFFF9FAFB)
    val Error = Color(0xFFDC2626)
    val Success = Color(0xFF15803D)

    val SidePadding = 24.dp
    val FieldHeight = 56.dp
    val ButtonHeight = 56.dp
    val InputRadius = 14.dp
    val SheetTopRadius = 28.dp

    val WordmarkStyle = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp
    )
    val TitleStyle = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp
    )
    val BodyStyle = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    )
    val InputTextStyle = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum"
    )
    val ButtonStyle = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 20.sp
    )
    val CaptionStyle = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    )
    val OtpDigitStyle = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 26.sp,
        fontFeatureSettings = "tnum"
    )
}

private enum class MobileAuthStep { ENTER_PHONE, VERIFY_OTP }

private enum class AuthLegalDoc(val title: String) {
    TERMS("Terms of Service"),
    PRIVACY("Privacy Policy")
}

internal fun normalizeIndianMobileInput(raw: String): String {
    val digits = raw.filter(Char::isDigit)
    return if (digits.length > 10) digits.takeLast(10) else digits
}

internal fun formatPhoneSpaced(phone: String): String =
    if (phone.length > 5) "${phone.take(5)} ${phone.drop(5)}" else phone

internal class IndianPhoneVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val trimmed = text.text.take(10)
        val formatted = buildString {
            for (i in trimmed.indices) {
                if (i == 5) append(' ')
                append(trimmed[i])
            }
        }
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, trimmed.length)
                return (if (clamped <= 5) clamped else clamped + 1).coerceAtMost(formatted.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, formatted.length)
                return (if (clamped <= 5) clamped else clamped - 1).coerceIn(0, trimmed.length)
            }
        }
        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}

private fun isWrongOtpException(err: Throwable): Boolean {
    if (err !is QuickiApiException) return false
    val code = err.code.uppercase()
    if (code in setOf("OTP_LOCKED", "RATE_LIMITED", "TIMEOUT", "SERVER_WAKING", "NO_INTERNET", "NETWORK_ERROR")) {
        return false
    }
    if (err.httpStatus in listOf(408, 429, 500, 502, 503, 504)) return false
    val msg = err.message.lowercase()
    return code in setOf("INVALID_OTP", "OTP_INVALID", "OTP_MISMATCH", "OTP_EXPIRED", "VALIDATION_ERROR") ||
        msg.contains("otp") ||
        msg.contains("code") ||
        msg.contains("invalid") ||
        msg.contains("incorrect") ||
        msg.contains("wrong") ||
        msg.contains("expired")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MobileOtpSignInScreen(
    apiClient: QuickiApiClient? = null,
    onAuthSuccess: suspend (result: OtpVerifyResult, phone: String) -> Unit = { _, _ -> },
    onMobileVerified: (suspend (phone: String, name: String) -> Unit)? = null
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val phoneFocusRequester = remember { FocusRequester() }
    val otpFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    var isLoading by remember { mutableStateOf(false) }
    var isSuccessState by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isWrongOtpError by remember { mutableStateOf(false) }
    var shakeTrigger by remember { mutableIntStateOf(0) }
    var smsRetrieverRestartKey by remember { mutableIntStateOf(0) }

    var step by remember { mutableStateOf(MobileAuthStep.ENTER_PHONE) }
    var mobileNumber by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var otpSendResult by remember { mutableStateOf<OtpSendResult?>(null) }
    var isSignupFlow by remember { mutableStateOf(false) }
    var resendSeconds by remember { mutableIntStateOf(0) }
    var activeLegalDoc by remember { mutableStateOf<AuthLegalDoc?>(null) }

    val isPhoneValid = mobileNumber.length == 10

    // Ensure readable status bar icon contrast: light icons over hero on Sign In, dark icons on white OTP screen.
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findAuthActivity()?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
                    (step == MobileAuthStep.VERIFY_OTP)
            }
        }
    }

    LaunchedEffect(apiClient) {
        apiClient?.warmUpServer()
    }

    BackHandler(enabled = step == MobileAuthStep.VERIFY_OTP && !isLoading && !isSuccessState) {
        step = MobileAuthStep.ENTER_PHONE
        otpCode = ""
        errorMessage = null
        isWrongOtpError = false
    }

    LaunchedEffect(step, resendSeconds) {
        if (step == MobileAuthStep.VERIFY_OTP && resendSeconds > 0) {
            delay(1000L)
            resendSeconds -= 1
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
        if (isLoading || isSuccessState) return
        if (mobileNumber.length != 10) {
            errorMessage = "Please enter a valid 10-digit mobile number."
            return
        }
        val client = apiClient
        if (client == null && onMobileVerified != null) {
            errorMessage = null
            isWrongOtpError = false
            otpCode = ""
            resendSeconds = 30
            smsRetrieverRestartKey += 1
            step = MobileAuthStep.VERIFY_OTP
            return
        }
        errorMessage = null
        isWrongOtpError = false
        isLoading = true
        scope.launch {
            runCatching { requestOtpFromServer() }
                .onSuccess { res ->
                    if (res != null) {
                        otpSendResult = res
                        isSignupFlow = res.purpose.equals("signup", ignoreCase = true)
                        otpCode = "" // Disabled auto-fill as per user instruction
                        resendSeconds = 30
                        smsRetrieverRestartKey += 1
                        step = MobileAuthStep.VERIFY_OTP
                    } else {
                        errorMessage = "Unable to send verification code. Please try again."
                    }
                    isLoading = false
                }
                .onFailure { err ->
                    isLoading = false
                    errorMessage = if (err is QuickiApiException) {
                        err.toUserFriendlyMessage()
                    } else {
                        err.message ?: "Unable to reach server. Please try again."
                    }
                }
        }
    }

    fun submitOtp(code: String) {
        if (isLoading || isSuccessState) return
        val cleanCode = code.filter(Char::isDigit).take(6)
        if (cleanCode.length != 6) return

        val client = apiClient
        if (client == null && onMobileVerified != null) {
            errorMessage = null
            isWrongOtpError = false
            isLoading = true
            scope.launch {
                isLoading = false
                isSuccessState = true
                delay(400L)
                onMobileVerified(mobileNumber, fullName.trim())
            }
            return
        }
        val otpId = otpSendResult?.otpId.orEmpty()
        if (client == null || otpId.isBlank()) {
            errorMessage = "Session expired. Please request a new code."
            return
        }
        if (isSignupFlow && fullName.trim().length < 2) {
            errorMessage = "Please enter your full name to continue."
            return
        }
        errorMessage = null
        isWrongOtpError = false
        isLoading = true
        scope.launch {
            runCatching {
                client.verifyOtp(
                    otpId = otpId,
                    otp = cleanCode,
                    fullName = fullName.trim().takeIf { it.isNotBlank() },
                    referralCode = null,
                    fallbackPhone = mobileNumber
                )
            }.onSuccess { verifyResult ->
                if (verifyResult.accessToken.isBlank()) {
                    isLoading = false
                    isWrongOtpError = false
                    errorMessage = "Verification incomplete. Please try again."
                } else {
                    isLoading = false
                    isSuccessState = true
                    delay(400L)
                    onAuthSuccess(verifyResult, mobileNumber)
                    onMobileVerified?.invoke(mobileNumber, verifyResult.user.name)
                }
            }.onFailure { err ->
                isLoading = false
                if (isWrongOtpException(err)) {
                    isWrongOtpError = true
                    val apiMsg = (err as? QuickiApiException)?.message.orEmpty()
                    errorMessage = when {
                        apiMsg.contains("already used", ignoreCase = true) -> "Code already used. Please request a new code."
                        apiMsg.contains("expired", ignoreCase = true) -> "Code expired. Please request a new code."
                        apiMsg.contains("not found", ignoreCase = true) -> "OTP session expired. Please request a new code."
                        apiMsg.isNotBlank() -> apiMsg
                        else -> "Incorrect code. Try again."
                    }
                    shakeTrigger += 1
                } else {
                    isWrongOtpError = false
                    if (err is QuickiApiException && err.code.equals("OTP_LOCKED", ignoreCase = true)) {
                        otpCode = ""
                        otpSendResult = null
                    }
                    errorMessage = if (err is QuickiApiException) {
                        err.toUserFriendlyMessage()
                    } else {
                        err.message ?: "Unable to verify right now. Please try again."
                    }
                }
            }
        }
    }

    // Google Play Services zero-permission SMS Retriever listener active on OTP screen
    SmsRetrieverEffect(
        enabled = step == MobileAuthStep.VERIFY_OTP && !isSuccessState,
        restartKey = smsRetrieverRestartKey,
        onOtpReceived = { receivedCode ->
            if (!isLoading && !isSuccessState) {
                otpCode = receivedCode
                errorMessage = null
                isWrongOtpError = false
                if (!isSignupFlow || fullName.trim().length >= 2) {
                    submitOtp(receivedCode)
                }
            }
        }
    )

    AnimatedContent(
        targetState = step,
        transitionSpec = {
            if (targetState == MobileAuthStep.VERIFY_OTP) {
                (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 4 } +
                    fadeIn(tween(220, easing = FastOutSlowInEasing))) togetherWith
                    (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -it / 5 } +
                        fadeOut(tween(180, easing = FastOutSlowInEasing)))
            } else {
                (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 4 } +
                    fadeIn(tween(220, easing = FastOutSlowInEasing))) togetherWith
                    (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { it / 5 } +
                        fadeOut(tween(180, easing = FastOutSlowInEasing)))
            }
        },
        label = "auth_screen_transition"
    ) { currentStep ->
        when (currentStep) {
            MobileAuthStep.ENTER_PHONE -> {
                SignInPhoneScreen(
                    mobileNumber = mobileNumber,
                    isPhoneValid = isPhoneValid,
                    isLoading = isLoading,
                    errorMessage = errorMessage,
                    focusRequester = phoneFocusRequester,
                    onPhoneChange = { raw ->
                        mobileNumber = normalizeIndianMobileInput(raw)
                        errorMessage = null
                    },
                    onContinueClick = {
                        keyboardController?.hide()
                        startSendOtp(isResend = false)
                    },
                    onOpenLegalDoc = { doc -> activeLegalDoc = doc }
                )
            }

            MobileAuthStep.VERIFY_OTP -> {
                OtpVerificationScreen(
                    formattedPhone = "+91 ${formatPhoneSpaced(mobileNumber)}",
                    otpCode = otpCode,
                    isLoading = isLoading,
                    isSuccessState = isSuccessState,
                    isWrongOtpError = isWrongOtpError,
                    errorMessage = errorMessage,
                    shakeTrigger = shakeTrigger,
                    resendSeconds = resendSeconds,
                    isSignupFlow = isSignupFlow,
                    fullName = fullName,
                    focusRequester = otpFocusRequester,
                    onBackClick = {
                        if (!isLoading && !isSuccessState) {
                            step = MobileAuthStep.ENTER_PHONE
                            otpCode = ""
                            errorMessage = null
                            isWrongOtpError = false
                        }
                    },
                    onFullNameChange = { raw ->
                        fullName = raw.take(60)
                        errorMessage = null
                    },
                    onOtpChange = { raw ->
                        val clean = raw.filter(Char::isDigit).take(6)
                        otpCode = clean
                        errorMessage = null
                        isWrongOtpError = false
                        if (clean.length == 6 && (!isSignupFlow || fullName.trim().length >= 2)) {
                            submitOtp(clean)
                        }
                    },
                    onVerifyClick = { submitOtp(otpCode) },
                    onResendClick = { startSendOtp(isResend = true) }
                )
            }
        }
    }

    activeLegalDoc?.let { doc ->
        ModalBottomSheet(
            onDismissRequest = { activeLegalDoc = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = AuthTokens.Background,
            shape = RoundedCornerShape(topStart = AuthTokens.SheetTopRadius, topEnd = AuthTokens.SheetTopRadius)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = AuthTokens.SidePadding)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = doc.title,
                    style = AuthTokens.TitleStyle.copy(fontSize = 22.sp, lineHeight = 28.sp),
                    color = AuthTokens.TextPrimary
                )
                Text(
                    text = if (doc == AuthLegalDoc.TERMS) {
                        "By signing in to Quiki, you agree to provide accurate delivery contact details, pay applicable order and service charges displayed at checkout, and use the platform solely for lawful personal orders across food, grocery, and home services."
                    } else {
                        "Quiki uses your mobile number exclusively for OTP authentication, order and booking updates, and delivery coordination. We never sell your personal number or share it with third-party marketers."
                    },
                    style = AuthTokens.BodyStyle,
                    color = AuthTokens.TextSecondary
                )
                Spacer(Modifier.height(4.dp))
                AuthPrimaryButton(
                    text = "Close",
                    enabled = true,
                    loading = false,
                    onClick = { activeLegalDoc = null },
                    testTag = "legal_sheet_close_button"
                )
            }
        }
    }
}

@Composable
private fun SignInPhoneScreen(
    mobileNumber: String,
    isPhoneValid: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    focusRequester: FocusRequester,
    onPhoneChange: (String) -> Unit,
    onContinueClick: () -> Unit,
    onOpenLegalDoc: (AuthLegalDoc) -> Unit
) {
    val density = LocalDensity.current
    val isImeOpen = WindowInsets.ime.getBottom(density) > 0
    var isPhoneFocused by remember { mutableStateOf(false) }

    PhoneNumberHintEffect(
        enabled = mobileNumber.isEmpty() && !isLoading,
        onPhoneNumberPicked = { rawPhone ->
            onPhoneChange(rawPhone)
        }
    )

    val heroScrim = remember {
        Brush.verticalGradient(
            0.0f to Color.Black.copy(alpha = 0.16f),
            0.45f to Color.Black.copy(alpha = 0.36f),
            1.0f to Color.Black.copy(alpha = 0.84f)
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(AuthTokens.Background)
    ) {
        val expandedHeroHeight = (maxHeight * 0.34f).coerceAtLeast(208.dp)
        val collapsedHeroHeight = (maxHeight * 0.18f).coerceIn(116.dp, 148.dp)
        val heroHeight by animateDpAsState(
            targetValue = if (isImeOpen) collapsedHeroHeight else expandedHeroHeight,
            animationSpec = tween(durationMillis = 230, easing = FastOutSlowInEasing),
            label = "sign_in_hero_height"
        )
        val heroTaglineAlpha by animateFloatAsStateCompat(
            targetValue = if (isImeOpen) 0f else 1f,
            durationMillis = 200
        )
        val heroBottomPadding by animateDpAsState(
            targetValue = if (isImeOpen) 28.dp else 38.dp,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            label = "sign_in_hero_bottom_pad"
        )

        // Edge-to-edge food photo behind transparent status bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heroHeight)
        ) {
            val previewPainter = if (LocalInspectionMode.current) {
                painterResource(R.drawable.img_auth_hero_clean_1798265029303)
            } else {
                null
            }
            AsyncImage(
                model = R.drawable.img_auth_hero_clean_1798265029303,
                contentDescription = "Fresh food delivered by Quiki",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(heroScrim)
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(
                        start = AuthTokens.SidePadding,
                        end = AuthTokens.SidePadding,
                        bottom = heroBottomPadding
                    ),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Quiki",
                    style = AuthTokens.WordmarkStyle,
                    color = Color.White
                )
                if (heroTaglineAlpha > 0.02f) {
                    Text(
                        text = "Food, groceries and services at your door",
                        style = AuthTokens.BodyStyle,
                        color = Color.White.copy(alpha = 0.85f * heroTaglineAlpha),
                        modifier = Modifier.alpha(heroTaglineAlpha)
                    )
                }
            }
        }

        // White sheet overlapping hero by 24dp
        Surface(
            color = AuthTokens.Background,
            shape = RoundedCornerShape(
                topStart = AuthTokens.SheetTopRadius,
                topEnd = AuthTokens.SheetTopRadius
            ),
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = (heroHeight - 24.dp).coerceAtLeast(0.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = AuthTokens.SidePadding)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(top = 32.dp, bottom = 16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.auth_title_phone),
                        style = AuthTokens.TitleStyle,
                        color = AuthTokens.TextPrimary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.auth_subtitle_phone),
                        style = AuthTokens.BodyStyle,
                        color = AuthTokens.TextSecondary
                    )

                    Spacer(Modifier.height(24.dp))

                    val borderColor by animateColorAsState(
                        targetValue = when {
                            !errorMessage.isNullOrBlank() -> AuthTokens.Error
                            isPhoneFocused -> AuthTokens.Primary
                            else -> AuthTokens.Border
                        },
                        animationSpec = tween(200, easing = FastOutSlowInEasing),
                        label = "phone_border_color"
                    )
                    val borderWidth = if (isPhoneFocused || !errorMessage.isNullOrBlank()) 2.dp else 1.dp

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(AuthTokens.FieldHeight)
                            .clip(RoundedCornerShape(AuthTokens.InputRadius))
                            .background(AuthTokens.InputFill)
                            .border(
                                width = borderWidth,
                                color = borderColor,
                                shape = RoundedCornerShape(AuthTokens.InputRadius)
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                focusRequester.requestFocus()
                            }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "+91",
                            style = AuthTokens.InputTextStyle,
                            color = AuthTokens.TextPrimary
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 14.dp)
                                .width(1.dp)
                                .height(24.dp)
                                .background(AuthTokens.Border)
                        )
                        BasicTextField(
                            value = mobileNumber,
                            onValueChange = onPhoneChange,
                            singleLine = true,
                            enabled = !isLoading,
                            textStyle = AuthTokens.InputTextStyle.copy(color = AuthTokens.TextPrimary),
                            visualTransformation = remember { IndianPhoneVisualTransformation() },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (isPhoneValid && !isLoading) onContinueClick()
                                }
                            ),
                            cursorBrush = SolidColor(AuthTokens.Primary),
                            decorationBox = { innerTextField ->
                                Box(
                                    contentAlignment = Alignment.CenterStart,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (mobileNumber.isEmpty()) {
                                        Text(
                                            text = "98765 43210",
                                            style = AuthTokens.InputTextStyle,
                                            color = AuthTokens.TextSecondary
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(focusRequester)
                                .onFocusChanged { isPhoneFocused = it.isFocused }
                                .contentType(ContentType.PhoneNumber)
                                .testTag("auth_phone_input")
                        )
                    }

                    AnimatedVisibility(
                        visible = !errorMessage.isNullOrBlank(),
                        enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                        exit = fadeOut(tween(150)) + shrinkVertically(tween(150))
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            style = AuthTokens.CaptionStyle,
                            color = AuthTokens.Error,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }

                // Pinned footer above keyboard
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AuthPrimaryButton(
                        text = stringResource(R.string.auth_send_otp),
                        enabled = isPhoneValid,
                        loading = isLoading,
                        onClick = onContinueClick,
                        testTag = "send_otp_button"
                    )

                    Spacer(Modifier.height(12.dp))

                    val linkStyle = TextLinkStyles(
                        style = SpanStyle(
                            color = AuthTokens.Primary,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = TextDecoration.Underline
                        )
                    )
                    val legalText = buildAnnotatedString {
                        append("By continuing, you agree to our ")
                        withLink(
                            LinkAnnotation.Clickable(
                                tag = "terms",
                                styles = linkStyle,
                                linkInteractionListener = { onOpenLegalDoc(AuthLegalDoc.TERMS) }
                            )
                        ) {
                            append("Terms")
                        }
                        append(" and ")
                        withLink(
                            LinkAnnotation.Clickable(
                                tag = "privacy",
                                styles = linkStyle,
                                linkInteractionListener = { onOpenLegalDoc(AuthLegalDoc.PRIVACY) }
                            )
                        ) {
                            append("Privacy Policy")
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = legalText,
                            style = AuthTokens.CaptionStyle.copy(textAlign = TextAlign.Center),
                            color = AuthTokens.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OtpVerificationScreen(
    formattedPhone: String,
    otpCode: String,
    isLoading: Boolean,
    isSuccessState: Boolean,
    isWrongOtpError: Boolean,
    errorMessage: String?,
    shakeTrigger: Int,
    resendSeconds: Int,
    isSignupFlow: Boolean,
    fullName: String,
    focusRequester: FocusRequester,
    onBackClick: () -> Unit,
    onFullNameChange: (String) -> Unit,
    onOtpChange: (String) -> Unit,
    onVerifyClick: () -> Unit,
    onResendClick: () -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val shakeOffset = remember { Animatable(0f) }
    var isNameFocused by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(220L)
        runCatching {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            val sequence = listOf(14f, -14f, 10f, -10f, 5f, -5f, 0f)
            for (target in sequence) {
                shakeOffset.animateTo(
                    targetValue = target,
                    animationSpec = tween(durationMillis = 36, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AuthTokens.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Top bar with 48dp back arrow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            IconButton(
                onClick = onBackClick,
                enabled = !isLoading && !isSuccessState,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("otp_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = AuthTokens.TextPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = AuthTokens.SidePadding)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.auth_title_otp),
                    style = AuthTokens.TitleStyle,
                    color = AuthTokens.TextPrimary
                )
                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFECFDF5),
                        border = BorderStroke(1.dp, Color(0xFFA7F3D0)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Check your WhatsApp for the 6-digit OTP sent to $formattedPhone",
                            style = AuthTokens.BodyStyle.copy(fontWeight = FontWeight.SemiBold),
                            color = Color(0xFF065F46),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = !isLoading && !isSuccessState, role = Role.Button) {
                                onBackClick()
                            }
                            .padding(horizontal = 6.dp, vertical = 12.dp)
                            .testTag("change_phone_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.auth_change_number),
                            style = AuthTokens.BodyStyle.copy(
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = TextDecoration.Underline
                            ),
                            color = AuthTokens.Primary
                        )
                    }
                }

                if (isSignupFlow) {
                    Spacer(Modifier.height(16.dp))
                    val nameBorderColor by animateColorAsState(
                        targetValue = if (isNameFocused) AuthTokens.Primary else AuthTokens.Border,
                        animationSpec = tween(200, easing = FastOutSlowInEasing),
                        label = "signup_name_border"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(AuthTokens.FieldHeight)
                            .clip(RoundedCornerShape(AuthTokens.InputRadius))
                            .background(AuthTokens.InputFill)
                            .border(
                                width = if (isNameFocused) 2.dp else 1.dp,
                                color = nameBorderColor,
                                shape = RoundedCornerShape(AuthTokens.InputRadius)
                            )
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = fullName,
                            onValueChange = onFullNameChange,
                            singleLine = true,
                            enabled = !isLoading && !isSuccessState,
                            textStyle = AuthTokens.InputTextStyle.copy(color = AuthTokens.TextPrimary),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            cursorBrush = SolidColor(AuthTokens.Primary),
                            decorationBox = { innerTextField ->
                                Box(
                                    contentAlignment = Alignment.CenterStart,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (fullName.isEmpty()) {
                                        Text(
                                            text = "Full name",
                                            style = AuthTokens.InputTextStyle,
                                            color = AuthTokens.TextSecondary
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { isNameFocused = it.isFocused }
                                .testTag("auth_signup_name_input")
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                } else {
                    Spacer(Modifier.height(24.dp))
                }

                // Six equal OTP boxes with responsive scaling down to 360dp width
                OtpSixBoxInput(
                    otp = otpCode,
                    focusRequester = focusRequester,
                    isError = isWrongOtpError || !errorMessage.isNullOrBlank(),
                    isSuccess = isSuccessState,
                    enabled = !isLoading && !isSuccessState,
                    onOtpChange = onOtpChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { translationX = shakeOffset.value }
                )

                AnimatedVisibility(
                    visible = !errorMessage.isNullOrBlank(),
                    enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                    exit = fadeOut(tween(150)) + shrinkVertically(tween(150))
                ) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = AuthTokens.CaptionStyle,
                        color = AuthTokens.Error,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }

                Spacer(Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (resendSeconds > 0) {
                        Text(
                            text = "Resend code in 0:${resendSeconds.toString().padStart(2, '0')}",
                            style = AuthTokens.CaptionStyle.copy(fontFeatureSettings = "tnum"),
                            color = AuthTokens.TextSecondary
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = !isLoading && !isSuccessState, role = Role.Button) {
                                    onResendClick()
                                }
                                .padding(vertical = 12.dp, horizontal = 2.dp)
                                .testTag("resend_otp_button"),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = stringResource(R.string.auth_resend_otp),
                                style = AuthTokens.CaptionStyle.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textDecoration = TextDecoration.Underline
                                ),
                                color = AuthTokens.Primary
                            )
                        }
                    }
                }
            }

            // Pinned Verify button above keyboard
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 16.dp)
            ) {
                AuthPrimaryButton(
                    text = stringResource(R.string.auth_verify_otp),
                    enabled = otpCode.length == 6 && !isSuccessState && (!isSignupFlow || fullName.trim().length >= 2),
                    loading = isLoading,
                    onClick = onVerifyClick,
                    testTag = "verify_otp_button"
                )
            }
        }
    }
}

@Composable
private fun OtpSixBoxInput(
    otp: String,
    focusRequester: FocusRequester,
    isError: Boolean,
    isSuccess: Boolean,
    enabled: Boolean,
    onOtpChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    var isFocused by remember { mutableStateOf(false) }

    val textFieldValue = remember(otp) {
        TextFieldValue(text = otp, selection = TextRange(otp.length))
    }

    BoxWithConstraints(modifier = modifier) {
        val gap = 8.dp
        val boxWidth = ((maxWidth - (gap * 5)) / 6f).coerceAtMost(48.dp)

        BasicTextField(
            value = textFieldValue,
            onValueChange = { updated ->
                val clean = updated.text.filter(Char::isDigit).take(6)
                onOtpChange(clean)
            },
            enabled = enabled,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            cursorBrush = SolidColor(Color.Transparent),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .onFocusChanged { isFocused = it.isFocused }
                .contentType(ContentType.SmsOtpCode)
                .testTag("otp_input"),
            decorationBox = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            enabled = enabled,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            focusRequester.requestFocus()
                            keyboardController?.show()
                        },
                    horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(6) { index ->
                        val char = otp.getOrNull(index)?.toString().orEmpty()
                        val isActiveBox = isFocused && index == otp.length.coerceAtMost(5)
                        val borderColor by animateColorAsState(
                            targetValue = when {
                                isSuccess -> AuthTokens.Success
                                isError -> AuthTokens.Error
                                isActiveBox -> AuthTokens.Primary
                                else -> AuthTokens.Border
                            },
                            animationSpec = tween(200, easing = FastOutSlowInEasing),
                            label = "otp_box_border_$index"
                        )
                        val borderWidth = if (isSuccess || isError || isActiveBox) 2.dp else 1.dp

                        Box(
                            modifier = Modifier
                                .width(boxWidth)
                                .height(AuthTokens.FieldHeight)
                                .clip(RoundedCornerShape(AuthTokens.InputRadius))
                                .background(AuthTokens.InputFill)
                                .border(
                                    width = borderWidth,
                                    color = borderColor,
                                    shape = RoundedCornerShape(AuthTokens.InputRadius)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = char,
                                style = AuthTokens.OtpDigitStyle,
                                color = when {
                                    isSuccess -> AuthTokens.Success
                                    isError -> AuthTokens.Error
                                    else -> AuthTokens.TextPrimary
                                },
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun AuthPrimaryButton(
    text: String,
    enabled: Boolean,
    loading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val containerColor by animateColorAsState(
        targetValue = when {
            loading -> AuthTokens.Primary
            !enabled -> AuthTokens.Border
            isPressed -> AuthTokens.PrimaryPressed
            else -> AuthTokens.Primary
        },
        animationSpec = tween(200, easing = FastOutSlowInEasing),
        label = "auth_btn_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (enabled || loading) Color.White else AuthTokens.TextSecondary,
        animationSpec = tween(200, easing = FastOutSlowInEasing),
        label = "auth_btn_fg"
    )

    Surface(
        onClick = { if (enabled && !loading) onClick() },
        enabled = enabled && !loading,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(AuthTokens.InputRadius),
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        border = BorderStroke(0.dp, Color.Transparent),
        modifier = modifier
            .fillMaxWidth()
            .height(AuthTokens.ButtonHeight)
            .let { if (testTag != null) it.testTag(testTag) else it }
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (loading) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.2.dp,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Text(
                    text = text,
                    style = AuthTokens.ButtonStyle,
                    color = contentColor
                )
            }
        }
    }
}

@Composable
private fun animateFloatAsStateCompat(
    targetValue: Float,
    durationMillis: Int
): androidx.compose.runtime.State<Float> = androidx.compose.animation.core.animateFloatAsState(
    targetValue = targetValue,
    animationSpec = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
    label = "auth_float_anim"
)

private tailrec fun Context.findAuthActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findAuthActivity()
    else -> null
}
