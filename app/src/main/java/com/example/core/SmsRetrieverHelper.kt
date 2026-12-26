package com.example.core

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import com.google.android.gms.auth.api.phone.SmsRetriever
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Status

internal fun extractSixDigitOtp(message: String?): String? {
    if (message.isNullOrBlank()) return null
    val match = Regex("(?<!\\d)(\\d{6})(?!\\d)").find(message)
    return match?.groupValues?.getOrNull(1)
}

@Composable
fun SmsRetrieverEffect(
    enabled: Boolean,
    restartKey: Int = 0,
    onOtpReceived: (String) -> Unit
) {
    val context = LocalContext.current
    val currentOnOtpReceived by rememberUpdatedState(onOtpReceived)

    LaunchedEffect(enabled, restartKey, context) {
        if (!enabled) return@LaunchedEffect
        runCatching {
            SmsRetriever.getClient(context).startSmsRetriever()
        }
    }

    DisposableEffect(enabled, context) {
        if (!enabled) {
            return@DisposableEffect onDispose {}
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action != SmsRetriever.SMS_RETRIEVED_ACTION) return
                val status = IntentCompat.getParcelableExtra(
                    intent,
                    SmsRetriever.EXTRA_STATUS,
                    Status::class.java
                )
                if (status?.statusCode == CommonStatusCodes.SUCCESS) {
                    val message = intent.getStringExtra(SmsRetriever.EXTRA_SMS_MESSAGE)
                    val code = extractSixDigitOtp(message)
                    if (!code.isNullOrBlank()) {
                        currentOnOtpReceived(code)
                    }
                }
            }
        }

        val registered = runCatching {
            ContextCompat.registerReceiver(
                context,
                receiver,
                IntentFilter(SmsRetriever.SMS_RETRIEVED_ACTION),
                SmsRetriever.SEND_PERMISSION,
                null,
                ContextCompat.RECEIVER_EXPORTED
            )
            true
        }.getOrDefault(false)

        onDispose {
            if (registered) {
                runCatching { context.unregisterReceiver(receiver) }
            }
        }
    }
}
