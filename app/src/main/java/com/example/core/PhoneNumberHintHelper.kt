package com.example.core

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import com.google.android.gms.auth.api.identity.GetPhoneNumberHintIntentRequest
import com.google.android.gms.auth.api.identity.Identity

@Composable
fun PhoneNumberHintEffect(
    enabled: Boolean,
    onPhoneNumberPicked: (String) -> Unit
) {
    val context = LocalContext.current
    val isInspection = LocalInspectionMode.current
    val currentOnPicked by rememberUpdatedState(onPhoneNumberPicked)
    var hasRequested by rememberSaveable { mutableStateOf(false) }

    val activity = context.findHostActivity()

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val host = activity ?: return@rememberLauncherForActivityResult
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            runCatching {
                Identity.getSignInClient(host).getPhoneNumberFromIntent(result.data)
            }.onSuccess { rawPhone ->
                if (!rawPhone.isNullOrBlank()) {
                    currentOnPicked(rawPhone)
                }
            }
        }
    }

    LaunchedEffect(enabled, activity, isInspection) {
        if (!enabled || hasRequested || isInspection || activity == null) return@LaunchedEffect
        hasRequested = true
        runCatching {
            val request = GetPhoneNumberHintIntentRequest.builder().build()
            Identity.getSignInClient(activity)
                .getPhoneNumberHintIntent(request)
                .addOnSuccessListener { pendingIntent ->
                    runCatching {
                        launcher.launch(IntentSenderRequest.Builder(pendingIntent).build())
                    }
                }
                .addOnFailureListener {
                    // Gracefully fall back to manual input if Play Services or SIM hint is unavailable.
                }
        }
    }
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}
