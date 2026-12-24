package com.example.core

import android.app.Activity
import com.example.BuildConfig
import com.razorpay.Checkout
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.json.JSONObject

data class RazorpayPaymentResult(
    val success: Boolean,
    val paymentId: String? = null,
    val errorMessage: String? = null
)

object RazorpayCoordinator {
    private val _results = MutableSharedFlow<RazorpayPaymentResult>(extraBufferCapacity = 4)
    val results: SharedFlow<RazorpayPaymentResult> = _results.asSharedFlow()

    fun isConfigured(): Boolean {
        val key = BuildConfig.RAZORPAY_KEY_ID.trim()
        return key.isNotBlank() && key != "YOUR_RAZORPAY_KEY_ID"
    }

    fun startCheckout(
        activity: Activity,
        amountRupees: Int,
        customerName: String,
        customerEmail: String,
        customerPhone: String,
        description: String
    ) {
        val keyId = BuildConfig.RAZORPAY_KEY_ID.trim()
        if (keyId.isBlank() || keyId == "YOUR_RAZORPAY_KEY_ID") {
            _results.tryEmit(
                RazorpayPaymentResult(
                    success = false,
                    errorMessage = "Razorpay Key ID is missing. Add RAZORPAY_KEY_ID in AI Studio Secrets or choose Pay on Delivery."
                )
            )
            return
        }
        val paise = (amountRupees.coerceAtLeast(1)) * 100
        try {
            Checkout.preload(activity.applicationContext)
            val checkout = Checkout().apply {
                setKeyID(keyId)
            }
            val options = JSONObject().apply {
                put("name", "Quicki")
                put("description", description.take(120))
                put("currency", "INR")
                put("amount", paise)
                put("theme", JSONObject().put("color", "#E23744"))
                val prefill = JSONObject()
                if (customerName.isNotBlank()) prefill.put("name", customerName)
                if (customerEmail.isNotBlank()) prefill.put("email", customerEmail)
                val cleanPhone = customerPhone.filter { it.isDigit() }.takeLast(10)
                if (cleanPhone.length == 10) prefill.put("contact", cleanPhone)
                put("prefill", prefill)
            }
            checkout.open(activity, options)
        } catch (t: Throwable) {
            _results.tryEmit(
                RazorpayPaymentResult(
                    success = false,
                    errorMessage = t.localizedMessage ?: "Unable to open Razorpay checkout."
                )
            )
        }
    }

    fun emitSuccess(paymentId: String?) {
        _results.tryEmit(
            RazorpayPaymentResult(
                success = true,
                paymentId = paymentId?.takeIf { it.isNotBlank() } ?: "pay_rzp_${System.currentTimeMillis()}"
            )
        )
    }

    fun emitError(code: Int, description: String?) {
        val cleanMsg = when {
            description.isNullOrBlank() -> "Payment cancelled or failed (code $code)."
            description.trim().startsWith("{") -> {
                try {
                    val obj = JSONObject(description)
                    obj.optJSONObject("error")?.optString("description")?.takeIf { it.isNotBlank() }
                        ?: "Payment cancelled or failed."
                } catch (_: Exception) {
                    "Payment cancelled or failed."
                }
            }
            else -> description
        }
        _results.tryEmit(
            RazorpayPaymentResult(
                success = false,
                errorMessage = cleanMsg
            )
        )
    }
}
