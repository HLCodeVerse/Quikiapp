package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.AnnotatedString
import com.example.core.extractSixDigitOtp
import com.example.ui.screens.IndianPhoneVisualTransformation
import com.example.ui.screens.MobileOtpSignInScreen
import com.example.ui.screens.formatPhoneSpaced
import com.example.ui.screens.normalizeIndianMobileInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AuthOtpUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `phone normalization and formatting handles 10 digits and country prefixes`() {
        assertEquals("9876543210", normalizeIndianMobileInput("+91 98765 43210"))
        assertEquals("9876543210", normalizeIndianMobileInput("09876543210"))
        assertEquals("98765", normalizeIndianMobileInput("98765"))
        assertEquals("98765 43210", formatPhoneSpaced("9876543210"))
        assertEquals("98765", formatPhoneSpaced("98765"))
    }

    @Test
    fun `indian phone visual transformation formats spaced digits and maps offsets`() {
        val vt = IndianPhoneVisualTransformation()
        val transformed = vt.filter(AnnotatedString("9876543210"))
        assertEquals("98765 43210", transformed.text.text)
        assertEquals(0, transformed.offsetMapping.originalToTransformed(0))
        assertEquals(5, transformed.offsetMapping.originalToTransformed(5))
        assertEquals(7, transformed.offsetMapping.originalToTransformed(6))
        assertEquals(11, transformed.offsetMapping.originalToTransformed(10))
        assertEquals(5, transformed.offsetMapping.transformedToOriginal(5))
        assertEquals(6, transformed.offsetMapping.transformedToOriginal(7))
        assertEquals(10, transformed.offsetMapping.transformedToOriginal(11))
    }

    @Test
    fun `extractSixDigitOtp parses SMS Retriever messages accurately`() {
        val msg = "<#> Your Quiki verification code is 482910. Valid for 10 min.\nFA+9qCX9VSu"
        assertEquals("482910", extractSixDigitOtp(msg))
        assertNull(extractSixDigitOtp("Your order #1234 is confirmed"))
        assertNull(extractSixDigitOtp("Account 1234567890 verified"))
        assertNull(extractSixDigitOtp(null))
    }

    @Test
    fun `sign in and otp screens render clean hierarchy and transition on 10 digit input`() {
        var verifiedPhone = ""
        composeRule.setContent {
            MobileOtpSignInScreen(
                apiClient = null,
                onMobileVerified = { phone, _ -> verifiedPhone = phone }
            )
        }

        composeRule.onNodeWithText("Quiki").assertIsDisplayed()
        composeRule.onNodeWithText("Food, groceries and services at your door").assertIsDisplayed()
        composeRule.onNodeWithText("Enter your mobile number").assertIsDisplayed()
        composeRule.onNodeWithText("We'll send you a 6-digit code").assertIsDisplayed()
        composeRule.onNodeWithTag("send_otp_button").assertIsNotEnabled()

        composeRule.onNodeWithTag("auth_phone_input").performTextInput("9876543210")
        composeRule.onNodeWithTag("send_otp_button").assertIsEnabled().performClick()

        composeRule.onNodeWithText("Verify your number").assertIsDisplayed()
        composeRule.onNodeWithText("Code sent to +91 98765 43210").assertIsDisplayed()
        composeRule.onNodeWithTag("change_phone_button").assertIsDisplayed()
        composeRule.onNodeWithTag("otp_back_button").assertIsDisplayed()
        composeRule.onNodeWithTag("verify_otp_button").assertIsNotEnabled()

        composeRule.onNodeWithTag("otp_input").performTextInput("482910")
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.waitForIdle()
        assertEquals("9876543210", verifiedPhone)
    }
}
