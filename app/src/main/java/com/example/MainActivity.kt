package com.example

import android.content.Intent
import android.graphics.Color
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.view.Display
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.QuickiNotificationHelper
import com.example.core.RazorpayCoordinator
import com.example.ui.navigation.QuickiAppRoot
import com.razorpay.Checkout
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity(), PaymentResultWithDataListener {
    private val pendingDeepLink = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestHighestRefreshRate()
        window.addFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED)
        QuickiNotificationHelper.ensureChannels(applicationContext)
        QuickiNotificationHelper.subscribeToUpdatesTopic()
        runCatching { Checkout.preload(applicationContext) }
        handleDeepLinkIntent(intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                Color.TRANSPARENT,
                Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                Color.WHITE,
                Color.WHITE
            )
        )
        setContent {
            val deepLinkRoute by pendingDeepLink.collectAsStateWithLifecycle()
            QuickiAppRoot(
                pendingDeepLinkRoute = deepLinkRoute,
                onDeepLinkConsumed = { pendingDeepLink.value = null }
            )
        }
    }

    private fun requestHighestRefreshRate() {
        runCatching {
            val displayManager = getSystemService(DisplayManager::class.java)
            val defaultDisplay = displayManager?.getDisplay(Display.DEFAULT_DISPLAY) ?: return
            val modes = defaultDisplay.supportedModes
            val currentMode = defaultDisplay.mode
            val bestMode = modes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
                ?: modes.maxByOrNull { it.refreshRate }
            if (bestMode != null && bestMode.refreshRate > currentMode.refreshRate) {
                val attrs = window.attributes
                attrs.preferredDisplayModeId = bestMode.modeId
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    attrs.preferredRefreshRate = bestMode.refreshRate
                }
                window.attributes = attrs
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        val route = intent?.getStringExtra(QuickiNotificationHelper.EXTRA_DEEP_LINK_ROUTE)
        if (!route.isNullOrBlank()) {
            pendingDeepLink.value = route
            return
        }
        val uri = intent?.data
        if (uri != null && uri.scheme == "quiki" && uri.host == "order_track") {
            val orderId = uri.pathSegments.firstOrNull()
            if (!orderId.isNullOrBlank()) {
                pendingDeepLink.value = "order_track/$orderId"
            }
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        RazorpayCoordinator.emitSuccess(
            paymentId = razorpayPaymentId ?: paymentData?.paymentId,
            orderId = paymentData?.orderId,
            signature = paymentData?.signature
        )
        // Immediately pop any lingering com.razorpay.CheckoutActivity / WebView so user lands directly on Wallet / Order Success.
        runCatching {
            val bringFront = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            startActivity(bringFront)
        }
    }

    override fun onPaymentError(code: Int, response: String?, paymentData: PaymentData?) {
        RazorpayCoordinator.emitError(code, response)
    }

    override fun onResume() {
        super.onResume()
        RazorpayCoordinator.markCheckoutReturnedIfStale()
    }
}
