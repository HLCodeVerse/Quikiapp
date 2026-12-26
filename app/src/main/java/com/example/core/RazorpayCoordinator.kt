package com.example.core

import android.app.Activity
import com.example.BuildConfig
import com.razorpay.Checkout
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

data class RazorpayPaymentResult(
    val success: Boolean,
    val paymentId: String? = null,
    val orderId: String? = null,
    val signature: String? = null,
    val errorMessage: String? = null
)

object RazorpayCoordinator {
    private val _results = MutableSharedFlow<RazorpayPaymentResult>(extraBufferCapacity = 4)
    val results: SharedFlow<RazorpayPaymentResult> = _results.asSharedFlow()
    private val checkoutActive = AtomicBoolean(false)
    private val lastOpenAtMs = AtomicLong(0L)

    fun markCheckoutReturnedIfStale() {
        val elapsed = System.currentTimeMillis() - lastOpenAtMs.get()
        if (checkoutActive.get() && elapsed > 3_500L) {
            checkoutActive.set(false)
        }
    }

    fun isConfigured(): Boolean {
        val key = BuildConfig.RAZORPAY_KEY_ID.trim()
        return key.isNotBlank() && key != "YOUR_RAZORPAY_KEY_ID"
    }

    fun buildCheckoutOptionsJson(
        amountRupees: Int,
        customerName: String,
        customerEmail: String,
        customerPhone: String,
        description: String,
        razorpayOrderId: String? = null,
        amountPaiseOverride: Long? = null,
        preferredMethod: String? = null
    ): JSONObject {
        val paise = amountPaiseOverride?.takeIf { it > 0L } ?: ((amountRupees.coerceAtLeast(1)) * 100L)
        val normalizedMethod = preferredMethod?.trim()?.lowercase()?.takeIf { it == "upi" || it == "card" }
        return JSONObject().apply {
            put("name", "Quiki")
            put("description", description.take(120))
            put("currency", "INR")
            put("amount", paise)
            if (!razorpayOrderId.isNullOrBlank()) {
                put("order_id", razorpayOrderId)
            }
            put("theme", JSONObject().put("color", "#FF7A0F"))
            put("send_sms_hash", true)
            put("modal", JSONObject().put("confirm_close", false).put("animation", true))
            val prefill = JSONObject()
            if (customerName.isNotBlank()) prefill.put("name", customerName)
            if (customerEmail.isNotBlank()) prefill.put("email", customerEmail)
            val cleanPhone = customerPhone.filter { it.isDigit() }.takeLast(10)
            if (cleanPhone.length == 10) prefill.put("contact", cleanPhone)
            if (normalizedMethod != null) {
                prefill.put("method", normalizedMethod)
            }
            put("prefill", prefill)

            if (normalizedMethod != null) {
                val blockTitle = if (normalizedMethod == "upi") "Pay via UPI" else "Credit & Debit Cards"
                val instrument = JSONObject().put("method", normalizedMethod)
                val preferredBlock = JSONObject()
                    .put("name", blockTitle)
                    .put("instruments", org.json.JSONArray().put(instrument))
                val blocks = JSONObject().put("preferred", preferredBlock)
                val display = JSONObject()
                    .put("blocks", blocks)
                    .put("sequence", org.json.JSONArray().put("block.preferred"))
                    .put("preferences", JSONObject().put("show_default_blocks", true))
                put("config", JSONObject().put("display", display))
            }
        }
    }

    fun startCheckout(
        activity: Activity,
        amountRupees: Int,
        customerName: String,
        customerEmail: String,
        customerPhone: String,
        description: String,
        keyIdOverride: String? = null,
        razorpayOrderId: String? = null,
        amountPaiseOverride: Long? = null,
        preferredMethod: String? = null
    ) {
        val keyId = keyIdOverride?.trim()?.takeIf { it.isNotBlank() }
            ?: BuildConfig.RAZORPAY_KEY_ID.trim()
        if (keyId.isBlank() || keyId == "YOUR_RAZORPAY_KEY_ID") {
            _results.tryEmit(
                RazorpayPaymentResult(
                    success = false,
                    errorMessage = "Online payment gateway is not configured right now. Please choose another payment method."
                )
            )
            return
        }
        if (!checkoutActive.compareAndSet(false, true)) {
            val elapsed = System.currentTimeMillis() - lastOpenAtMs.get()
            if (elapsed < 4_000L) {
                return
            }
            checkoutActive.set(true)
        }
        lastOpenAtMs.set(System.currentTimeMillis())
        try {
            val checkout = Checkout().apply {
                setKeyID(keyId)
            }
            val options = buildCheckoutOptionsJson(
                amountRupees = amountRupees,
                customerName = customerName,
                customerEmail = customerEmail,
                customerPhone = customerPhone,
                description = description,
                razorpayOrderId = razorpayOrderId,
                amountPaiseOverride = amountPaiseOverride,
                preferredMethod = preferredMethod
            )
            checkout.open(activity, options)
        } catch (t: Throwable) {
            checkoutActive.set(false)
            _results.tryEmit(
                RazorpayPaymentResult(
                    success = false,
                    errorMessage = t.localizedMessage ?: "Unable to open online payment checkout."
                )
            )
        }
    }

    fun emitSuccess(
        paymentId: String?,
        orderId: String? = null,
        signature: String? = null
    ) {
        checkoutActive.set(false)
        val cleanId = paymentId?.takeIf { it.isNotBlank() }
        if (cleanId == null) {
            _results.tryEmit(
                RazorpayPaymentResult(
                    success = false,
                    errorMessage = "Payment callback was incomplete. Checking status with server..."
                )
            )
            return
        }
        _results.tryEmit(
            RazorpayPaymentResult(
                success = true,
                paymentId = cleanId,
                orderId = orderId?.takeIf { it.isNotBlank() },
                signature = signature?.takeIf { it.isNotBlank() }
            )
        )
    }

    fun emitError(code: Int, description: String?) {
        checkoutActive.set(false)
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
