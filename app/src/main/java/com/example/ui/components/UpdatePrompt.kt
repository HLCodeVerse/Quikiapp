package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.data.model.AppConfig
import com.example.ui.theme.LocalQuickiAccent

/**
 * Safely opens an HTTPS release link in the user's browser.
 * Returns false if the URL is blank, non-HTTPS, or no browser can handle it.
 */
fun openExternalUpdateUrl(context: Context, rawUrl: String): Boolean {
    val trimmed = rawUrl.trim()
    if (!trimmed.startsWith("https://")) return false
    return try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

@Composable
fun UpdatePromptDialog(
    config: AppConfig,
    isForced: Boolean,
    onDismiss: () -> Unit,
    onUpdateNow: () -> Unit
) {
    val accent = LocalQuickiAccent.current

    AlertDialog(
        onDismissRequest = { if (!isForced) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !isForced,
            dismissOnClickOutside = !isForced
        ),
        shape = RoundedCornerShape(20.dp),
        containerColor = Color.White,
        icon = {
            Surface(
                shape = CircleShape,
                color = if (isForced) accent.error.copy(alpha = 0.12f) else accent.tint,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.SystemUpdate,
                        contentDescription = stringResource(R.string.update_icon_cd),
                        tint = if (isForced) accent.error else accent.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        },
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = config.updateTitle.ifBlank { stringResource(R.string.update_available_title) },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = accent.textPrimary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accent.tint
                    ) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} → v${config.latestVersionName.ifBlank { config.latestVersionCode.toString() }}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = accent.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                    if (isForced) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accent.error.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = stringResource(R.string.update_required_badge),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent.error,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = config.updateMessage.ifBlank { stringResource(R.string.update_default_message) },
                    style = MaterialTheme.typography.bodyMedium,
                    color = accent.textMuted
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.update_browser_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent.textMuted
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onUpdateNow,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isForced) accent.error else accent.primary
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("update_now_button")
            ) {
                Text(
                    text = stringResource(R.string.update_now),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = if (!isForced) {
            {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("update_later_button")
                ) {
                    Text(
                        text = stringResource(R.string.update_later),
                        color = accent.textMuted,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        } else {
            null
        }
    )
}
