package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.core.InAppApkUpdater
import com.example.core.InAppUpdateState
import com.example.data.model.AppConfig
import com.example.ui.theme.LocalQuickiAccent
import java.io.File

/**
 * Safely opens an HTTPS release link in the user's browser.
 * Used only as a fallback when a release has no direct .apk asset or download fails.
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
    updateState: InAppUpdateState = InAppUpdateState.Idle,
    onDismiss: () -> Unit,
    onUpdateNow: () -> Unit,
    onCancelDownload: () -> Unit = {},
    onInstallNow: (File) -> Unit = {},
    onRequestInstallPermission: () -> Unit = {},
    onOpenBrowserFallback: () -> Unit = {},
    onUninstallOldApp: () -> Unit = {}
) {
    val accent = LocalQuickiAccent.current
    val isDownloading = updateState is InAppUpdateState.Downloading
    val canDismissDialog = !isForced && !isDownloading

    val targetVersion = config.latestVersionName.ifBlank { config.latestVersionCode.toString() }

    val iconTint = when (updateState) {
        is InAppUpdateState.ReadyToInstall -> Color(0xFF16A34A)
        is InAppUpdateState.Error -> accent.error
        is InAppUpdateState.NeedsInstallPermission,
        is InAppUpdateState.SignatureMismatch -> Color(0xFFD97706)
        else -> if (isForced) accent.error else accent.primary
    }
    val iconContainerColor = when (updateState) {
        is InAppUpdateState.ReadyToInstall -> Color(0xFF16A34A).copy(alpha = 0.12f)
        is InAppUpdateState.Error -> accent.error.copy(alpha = 0.12f)
        is InAppUpdateState.NeedsInstallPermission,
        is InAppUpdateState.SignatureMismatch -> Color(0xFFD97706).copy(alpha = 0.14f)
        else -> if (isForced) accent.error.copy(alpha = 0.12f) else accent.tint
    }
    val iconVector = when (updateState) {
        is InAppUpdateState.Downloading -> Icons.Filled.Download
        is InAppUpdateState.ReadyToInstall -> Icons.Filled.CheckCircle
        is InAppUpdateState.NeedsInstallPermission,
        is InAppUpdateState.SignatureMismatch -> Icons.Filled.Security
        is InAppUpdateState.Error -> Icons.Filled.ErrorOutline
        InAppUpdateState.Idle -> Icons.Filled.SystemUpdate
    }

    AlertDialog(
        onDismissRequest = { if (canDismissDialog) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = canDismissDialog,
            dismissOnClickOutside = canDismissDialog
        ),
        shape = RoundedCornerShape(24.dp),
        containerColor = Color.White,
        icon = {
            Surface(
                shape = CircleShape,
                color = iconContainerColor,
                modifier = Modifier.size(60.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = stringResource(R.string.update_icon_cd),
                        tint = iconTint,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        },
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val titleText = when (updateState) {
                    is InAppUpdateState.Downloading -> stringResource(R.string.update_downloading_title)
                    is InAppUpdateState.ReadyToInstall -> stringResource(R.string.update_ready_title)
                    is InAppUpdateState.NeedsInstallPermission -> stringResource(R.string.update_permission_title)
                    is InAppUpdateState.SignatureMismatch -> stringResource(R.string.update_signature_mismatch_title)
                    is InAppUpdateState.Error -> stringResource(R.string.update_error_title)
                    InAppUpdateState.Idle -> config.updateTitle.ifBlank { stringResource(R.string.update_available_title) }
                }
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = accent.textPrimary,
                    textAlign = TextAlign.Center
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
                            text = "v$targetVersion",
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
            AnimatedContent(
                targetState = updateState,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                contentKey = { state -> state::class },
                label = "update_dialog_body"
            ) { state ->
                when (state) {
                    InAppUpdateState.Idle -> {
                        val cleanedNotes = rememberCleanUpdateNotes(config.updateMessage)
                            .ifBlank { stringResource(R.string.update_default_message) }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = accent.surfaceSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "What's new",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = accent.textPrimary
                                )
                                Text(
                                    text = cleanedNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = accent.textMuted
                                )
                            }
                        }
                    }

                    is InAppUpdateState.Downloading -> {
                        val isDeterminate = state.progressPercent >= 0
                        val targetProgress = if (isDeterminate) {
                            (state.progressPercent / 100f).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        val animatedProgress by animateFloatAsState(
                            targetValue = targetProgress,
                            animationSpec = tween(durationMillis = 160),
                            label = "update_download_progress"
                        )
                        val downloadedLabel = InAppApkUpdater.formatFileSize(state.downloadedBytes)
                        val sizeLabel = if (state.totalBytes > 0L) {
                            "$downloadedLabel / ${InAppApkUpdater.formatFileSize(state.totalBytes)}"
                        } else {
                            downloadedLabel
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.update_downloading_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = accent.textMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (isDeterminate) {
                                LinearProgressIndicator(
                                    progress = { animatedProgress },
                                    color = accent.primary,
                                    trackColor = accent.tint,
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50))
                                        .testTag("update_progress_bar")
                                )
                            } else {
                                LinearProgressIndicator(
                                    color = accent.primary,
                                    trackColor = accent.tint,
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50))
                                        .testTag("update_progress_bar")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isDeterminate) "${state.progressPercent}%" else "Connecting…",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = accent.primary,
                                    modifier = Modifier.testTag("update_progress_percent")
                                )
                                Text(
                                    text = sizeLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent.textMuted
                                )
                            }
                        }
                    }

                    is InAppUpdateState.NeedsInstallPermission -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.update_permission_message),
                                style = MaterialTheme.typography.bodyMedium,
                                color = accent.textMuted,
                                textAlign = TextAlign.Center
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFD97706).copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = "Downloaded • ${InAppApkUpdater.formatFileSize(state.sizeBytes)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFFB45309),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    is InAppUpdateState.ReadyToInstall -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.update_ready_message),
                                style = MaterialTheme.typography.bodyMedium,
                                color = accent.textMuted,
                                textAlign = TextAlign.Center
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFF16A34A).copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = "Ready • ${InAppApkUpdater.formatFileSize(state.sizeBytes)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFF15803D),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    is InAppUpdateState.SignatureMismatch -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.update_signature_mismatch_message),
                                style = MaterialTheme.typography.bodySmall,
                                color = accent.textMuted,
                                textAlign = TextAlign.Center
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFD97706).copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = "Verified • ${InAppApkUpdater.formatFileSize(state.sizeBytes)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFFB45309),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                            if (state.detail.isNotBlank()) {
                                Text(
                                    text = state.detail,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                    ),
                                    color = accent.textMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                            TextButton(
                                onClick = onUninstallOldApp,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("update_uninstall_old_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.update_uninstall_old),
                                    color = accent.error,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    is InAppUpdateState.Error -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = accent.error,
                                textAlign = TextAlign.Center
                            )
                            TextButton(
                                onClick = onOpenBrowserFallback,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("update_browser_fallback_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.update_open_browser),
                                    color = accent.textMuted,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (updateState) {
                InAppUpdateState.Idle -> {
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
                }

                is InAppUpdateState.Downloading -> {
                    TextButton(
                        onClick = onCancelDownload,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("update_cancel_button")
                    ) {
                        Text(
                            text = stringResource(R.string.update_cancel),
                            color = accent.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                is InAppUpdateState.NeedsInstallPermission -> {
                    Button(
                        onClick = onRequestInstallPermission,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("update_allow_install_button")
                    ) {
                        Text(
                            text = stringResource(R.string.update_allow_install),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                is InAppUpdateState.ReadyToInstall -> {
                    Button(
                        onClick = { onInstallNow(updateState.apkFile) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("update_install_now_button")
                    ) {
                        Text(
                            text = stringResource(R.string.update_install_now),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                is InAppUpdateState.SignatureMismatch -> {
                    Button(
                        onClick = onOpenBrowserFallback,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("update_signature_browser_button")
                    ) {
                        Text(
                            text = stringResource(R.string.update_open_browser),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                is InAppUpdateState.Error -> {
                    Button(
                        onClick = onUpdateNow,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isForced) accent.error else accent.primary
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("update_retry_button")
                    ) {
                        Text(
                            text = stringResource(R.string.retry),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        dismissButton = if (canDismissDialog) {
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

private fun rememberCleanUpdateNotes(raw: String): String {
    val lines = raw
        .replace(Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL), "")
        .replace(Regex("""https?://\S+"""), "")
        .lines()
        .map { line ->
            line.trim()
                .removePrefix("#").removePrefix("#").removePrefix("#").trim()
                .removePrefix("-").removePrefix("*").trim()
                .replace("**", "")
                .replace("`", "")
        }
        .filter { line ->
            if (line.isBlank()) return@filter false
            val low = line.lowercase()
            !low.contains("github") &&
                !low.contains("commit") &&
                !low.contains("workflow") &&
                !low.contains("sha") &&
                !low.contains("ci ") &&
                !low.contains("changelog") &&
                !low.startsWith("full ") &&
                !low.startsWith("automated ") &&
                !low.startsWith("build ") &&
                !low.contains("run number")
        }
        .take(4)
    return lines.joinToString("\n") { "• $it" }.take(220)
}

