package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.QuickiNotificationHelper
import com.example.core.RazorpayCoordinator
import com.example.ui.navigation.QuickiAppRoot
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity(), PaymentResultWithDataListener {
    private val pendingDeepLink = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        QuickiNotificationHelper.ensureChannels(applicationContext)
        QuickiNotificationHelper.subscribeToUpdatesTopic()
        handleDeepLinkIntent(intent)

        enableEdgeToEdge()
        setContent {
            val deepLinkRoute by pendingDeepLink.collectAsStateWithLifecycle()
            QuickiAppRoot(
                pendingDeepLinkRoute = deepLinkRoute,
                onDeepLinkConsumed = { pendingDeepLink.value = null }
            )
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
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        RazorpayCoordinator.emitSuccess(razorpayPaymentId ?: paymentData?.paymentId)
    }

    override fun onPaymentError(code: Int, response: String?, paymentData: PaymentData?) {
        RazorpayCoordinator.emitError(code, response)
    }
}
