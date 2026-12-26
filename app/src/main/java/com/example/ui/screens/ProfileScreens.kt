package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.QuickiNotificationHelper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.example.BuildConfig
import com.example.R
import com.example.core.formatRupees
import com.example.core.formatTimestampShort
import com.example.data.model.Address
import com.example.data.model.AppConfig
import com.example.data.model.AppNotification
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ListLoadingSkeleton
import com.example.ui.components.PrimaryButton
import com.example.ui.components.QuickiTopBar
import com.example.ui.components.SecondaryButton
import com.example.ui.components.TopBar
import com.example.ui.theme.ErrorTint
import com.example.ui.theme.FoodDark
import com.example.ui.theme.FoodPrimary
import com.example.ui.theme.FoodTint
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.GroceryTint
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.OfferGold
import com.example.ui.theme.OfferGoldText
import com.example.ui.theme.OfferGoldTint
import com.example.ui.theme.QuickiRadius
import com.example.ui.theme.QuickiSpacing
import com.example.ui.theme.ServicesPrimary
import com.example.ui.theme.ServicesTint
import com.example.ui.theme.SuccessGreen
import androidx.compose.ui.res.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    profile: UserProfile?,
    config: AppConfig,
    unreadNotifications: Int,
    isSeeding: Boolean = false,
    isCloudAccount: Boolean = false,
    onUpdateProfile: (name: String, phone: String) -> Unit,
    onOpenOrders: () -> Unit,
    onOpenWallet: () -> Unit = {},
    onOpenAddresses: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenRewards: () -> Unit = {},
    onOpenDeals: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenLiveChat: (() -> Unit)? = null,
    onOpenPrivacy: () -> Unit,
    onOpenUpdate: () -> Unit,
    onSeedDemo: () -> Unit = {},
    onDeleteAccount: () -> Unit,
    onLogout: () -> Unit,
    ordersCount: Int = 0,
    onUploadAvatar: ((base64DataUri: String, fileName: String) -> Unit)? = null
) {
    val accent = LocalQuickiAccent.current
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val showHeaderDivider by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8
        }
    }


    var showEditSheet by remember { mutableStateOf(false) }
    var copiedReferral by remember { mutableStateOf(false) }

    LaunchedEffect(copiedReferral) {
        if (copiedReferral) {
            delay(2000)
            copiedReferral = false
        }
    }

    val isProfileLoaded = profile != null
    val rawName = profile?.name?.trim().orEmpty()
    val displayName = rawName.ifBlank { if (isProfileLoaded) "Quicki Customer" else "Your Account" }
    val initials = displayName
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "Q" }
    val phoneDigits = profile?.phone?.filter { it.isDigit() }?.takeLast(10).orEmpty()
    val formattedPhone = when {
        phoneDigits.length == 10 -> "+91 ${phoneDigits.take(5)} ${phoneDigits.takeLast(5)}"
        !profile?.phone.isNullOrBlank() -> "+91 ${profile.phone}"
        else -> null
    }
    val isProfileIncomplete = isProfileLoaded && (
        rawName.isBlank() ||
            rawName.equals("Quiki Customer", ignoreCase = true) ||
            rawName.equals("Quicki Customer", ignoreCase = true) ||
            phoneDigits.length != 10
        )

    val coins = profile?.coinsBalance ?: 0L
    val walletBalance = profile?.walletBalance ?: 0L
    val walletFrozen = profile?.walletFrozen == true
    val favCount = (profile?.favoriteStoreIds?.size ?: 0) + (profile?.favoriteItemKeys?.size ?: 0)
    val addressSnippet = profile?.defaultAddressText?.trim()?.takeIf { it.isNotBlank() }
    val referralCode = profile?.referralCode?.trim()?.takeIf { it.isNotBlank() }
    val currentCode = BuildConfig.VERSION_CODE.toLong()
    val hasUpdate = config.latestVersionCode > currentCode

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(accent.surfaceSoft)
    ) {
        // Seamless white top header matching the Scaffold's white status bar inset
        Surface(
            color = accent.card,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(start = QuickiSpacing.screenHorizontal, end = 12.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.nav_profile),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.3).sp
                        ),
                        color = accent.textPrimary,
                        modifier = Modifier.semantics { heading() }
                    )
                    Surface(
                        onClick = { showEditSheet = true },
                        shape = RoundedCornerShape(QuickiRadius.pill),
                        color = accent.tint,
                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.2f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .semantics { role = Role.Button }
                            .testTag("profile_edit_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = null,
                                tint = accent.dark,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Edit",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = accent.dark
                            )
                        }
                    }
                }
                if (showHeaderDivider) {
                    HorizontalDivider(color = accent.divider, thickness = 1.dp)
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Warm Local Identity + Quick Actions Band (white backing for seamless top flow)
            item(key = "profile_identity_band", contentType = "identity") {
                Surface(
                    color = accent.card,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = QuickiSpacing.screenHorizontal,
                                end = QuickiSpacing.screenHorizontal,
                                top = 6.dp,
                                bottom = 18.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Identity Card — warm subtle wash aligned with Quicki Local palette
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = accent.card,
                            border = BorderStroke(1.dp, accent.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .testTag("profile_mobile_verified_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                accent.tint.copy(alpha = 0.65f),
                                                accent.card
                                            )
                                        )
                                    )
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    ProfileAvatar(
                                        photoUrl = profile?.photoUrl,
                                        initials = initials,
                                        displayName = displayName,
                                        size = 64.dp
                                    )

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = displayName,
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = accent.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!formattedPhone.isNullOrBlank()) {
                                            Text(
                                                text = formattedPhone,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = accent.textMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        profile?.email?.takeIf { it.isNotBlank() }?.let { email ->
                                            Text(
                                                text = email,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = accent.textMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                    }
                                }

                                // Actionable nudge when name or valid mobile number is missing
                                if (isProfileIncomplete) {
                                    Surface(
                                        onClick = { showEditSheet = true },
                                        shape = RoundedCornerShape(12.dp),
                                        color = accent.card,
                                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.28f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .semantics { role = Role.Button }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Person,
                                                contentDescription = null,
                                                tint = accent.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = if (phoneDigits.length != 10) {
                                                    "Add your mobile number for live order updates"
                                                } else {
                                                    "Add your name to personalize your account"
                                                },
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = accent.textPrimary,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Icon(
                                                imageVector = Icons.Filled.ChevronRight,
                                                contentDescription = null,
                                                tint = accent.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Bento Quick-Actions Row (Orders | Wallet | Coins)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ProfileStatTile(
                                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                                iconTint = ServicesPrimary,
                                iconBg = ServicesTint,
                                value = if (ordersCount > 0) "$ordersCount" else "View",
                                label = "Orders",
                                onClick = onOpenOrders,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_quick_orders")
                            )
                            ProfileStatTile(
                                icon = if (walletFrozen) Icons.Filled.ErrorOutline else Icons.Filled.AccountBalanceWallet,
                                iconTint = if (walletFrozen) accent.danger else FoodPrimary,
                                iconBg = if (walletFrozen) ErrorTint else FoodTint,
                                value = if (isProfileLoaded) formatRupees(walletBalance) else "—",
                                label = if (walletFrozen) "Frozen" else "Wallet",
                                labelColor = if (walletFrozen) accent.danger else accent.textMuted,
                                onClick = onOpenWallet,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_wallet_row")
                            )
                            ProfileStatTile(
                                icon = Icons.Filled.Stars,
                                iconTint = OfferGoldText,
                                iconBg = OfferGoldTint,
                                value = if (isProfileLoaded) "$coins" else "—",
                                label = if (isProfileLoaded && coins > 0L) String.format(java.util.Locale.US, "₹%.2f value", coins * 0.5) else "Coins (₹0.50 ea)",
                                onClick = onOpenRewards,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_rewards_row")
                            )
                        }
                    }
                }
            }

            // 2. Referral Code Strip (shown only when a real referral code exists)
            if (referralCode != null) {
                item(key = "profile_referral_strip", contentType = "referral") {
                    val copyBg by animateColorAsState(
                        targetValue = if (copiedReferral) GroceryTint else accent.card,
                        animationSpec = tween(180),
                        label = "copy_btn_bg"
                    )
                    val copyTint by animateColorAsState(
                        targetValue = if (copiedReferral) GroceryPrimary else OfferGoldText,
                        animationSpec = tween(180),
                        label = "copy_btn_tint"
                    )
                    Surface(
                        onClick = onOpenRewards,
                        shape = RoundedCornerShape(18.dp),
                        color = OfferGoldTint,
                        border = BorderStroke(1.dp, OfferGold.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = QuickiSpacing.screenHorizontal)
                            .semantics { role = Role.Button }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(OfferGold.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CardGiftcard,
                                    contentDescription = null,
                                    tint = OfferGoldText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = "Refer & earn 20 coins (1-time code)",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = OfferGoldText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Code: $referralCode",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = OfferGoldText.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Quicki referral code", referralCode))
                                    copiedReferral = true
                                },
                                shape = RoundedCornerShape(QuickiRadius.pill),
                                color = copyBg,
                                border = BorderStroke(1.dp, copyTint.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .semantics {
                                        role = Role.Button
                                        contentDescription = if (copiedReferral) "Referral code copied" else "Copy referral code $referralCode"
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (copiedReferral) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                        contentDescription = null,
                                        tint = copyTint,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (copiedReferral) "Copied" else "Copy",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = copyTint,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Live Chat with Support Executive Banner Card
            item(key = "profile_live_chat_card", contentType = "live_chat") {
                Surface(
                    onClick = { (onOpenLiveChat ?: onOpenHelp)() },
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF0F172A),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = QuickiSpacing.screenHorizontal)
                        .testTag("profile_live_chat_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF10B981).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                contentDescription = null,
                                tint = Color(0xFF34D399),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF10B981))
                                )
                                Text(
                                    text = "LIVE SUPPORT EXECUTIVE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.6.sp
                                    ),
                                    color = Color(0xFF34D399)
                                )
                            }
                            Text(
                                text = "Chat Live with an Executive",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "Instant help with any order, booking or refund",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(QuickiRadius.pill),
                            color = Color.White
                        ) {
                            Text(
                                text = "Chat",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color(0xFF0F172A),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // 4. Account & Saved Group
            item(key = "profile_group_saved", contentType = "menu_group") {
                Column(modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal)) {
                    ProfileSectionLabel("YOUR ACCOUNT & SAVED")
                    Spacer(Modifier.height(8.dp))
                    ProfileMenuGroupCard(borderColor = accent.border) {
                        ProfileModernRow(
                            icon = Icons.AutoMirrored.Filled.ReceiptLong,
                            iconTint = ServicesPrimary,
                            iconBg = ServicesTint,
                            title = "Orders & Bookings",
                            subtitle = if (ordersCount > 0) "$ordersCount total orders & bookings" else "Track live orders & history",
                            onClick = onOpenOrders
                        )
                        ProfileGroupDivider()
                        ProfileModernRow(
                            icon = Icons.Filled.AccountBalanceWallet,
                            iconTint = FoodPrimary,
                            iconBg = FoodTint,
                            title = "Quiki Wallet",
                            subtitle = if (isProfileLoaded) "Balance: ${formatRupees(walletBalance)}" else "Manage wallet & top-ups",
                            onClick = onOpenWallet
                        )
                        ProfileGroupDivider()
                        ProfileModernRow(
                            icon = Icons.Filled.Stars,
                            iconTint = OfferGoldText,
                            iconBg = OfferGoldTint,
                            title = "Quiki Coins & Referrals",
                            subtitle = if (isProfileLoaded) "$coins coins (₹${String.format(java.util.Locale.US, "%.2f", coins * 0.5)}) • 1-time invite" else "Earn coins & invite friends",
                            onClick = onOpenRewards
                        )
                        ProfileGroupDivider()
                        ProfileModernRow(
                            icon = Icons.Filled.LocationOn,
                            iconTint = GroceryPrimary,
                            iconBg = GroceryTint,
                            title = "Saved Addresses",
                            subtitle = addressSnippet ?: "Add your delivery location",
                            onClick = onOpenAddresses,
                            modifier = Modifier.testTag("profile_quick_addresses")
                        )
                        ProfileGroupDivider()
                        ProfileModernRow(
                            icon = Icons.Filled.Favorite,
                            iconTint = FoodPrimary,
                            iconBg = FoodTint,
                            title = "Favourites",
                            subtitle = "Saved restaurants, stores & dishes",
                            badgeText = favCount.takeIf { it > 0 }?.toString(),
                            onClick = onOpenFavorites,
                            modifier = Modifier.testTag("profile_quick_favs")
                        )
                    }
                }
            }

            // 5. Preferences & Support Group
            item(key = "profile_group_support", contentType = "menu_group") {
                Column(modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal)) {
                    ProfileSectionLabel("SUPPORT & PREFERENCES")
                    Spacer(Modifier.height(8.dp))
                    ProfileMenuGroupCard(borderColor = accent.border) {
                        ProfileModernRow(
                            icon = Icons.Filled.Notifications,
                            iconTint = ServicesPrimary,
                            iconBg = ServicesTint,
                            title = "Notifications",
                            subtitle = "Order updates & delivery alerts",
                            badgeText = unreadNotifications.takeIf { it > 0 }?.let { "$it new" },
                            badgeBg = accent.tint,
                            badgeColor = accent.dark,
                            onClick = onOpenNotifications
                        )
                        ProfileGroupDivider()
                        ProfileModernRow(
                            icon = Icons.AutoMirrored.Filled.HelpOutline,
                            iconTint = Color(0xFF0284C7),
                            iconBg = Color(0xFFE0F2FE),
                            title = "Help & Live Support",
                            subtitle = "Live chat with executive, tickets & refunds",
                            onClick = onOpenHelp
                        )
                        ProfileGroupDivider()
                        ProfileModernRow(
                            icon = Icons.Filled.PrivacyTip,
                            iconTint = Color(0xFF0F766E),
                            iconBg = Color(0xFFCCFBF1),
                            title = "Privacy & Controls",
                            subtitle = "Notification settings & consents",
                            onClick = onOpenPrivacy
                        )
                    }
                }
            }

            // 6. App & Session Group
            item(key = "profile_group_app", contentType = "menu_group") {
                Column(modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal)) {
                    ProfileSectionLabel("APP & SESSION")
                    Spacer(Modifier.height(8.dp))
                    ProfileMenuGroupCard(borderColor = accent.border) {
                        ProfileModernRow(
                            icon = Icons.Filled.SystemUpdate,
                            iconTint = if (hasUpdate) accent.primary else accent.textMuted,
                            iconBg = if (hasUpdate) accent.tint else accent.surfaceSoft,
                            title = stringResource(R.string.app_version_title),
                            subtitle = if (hasUpdate) {
                                "Version ${config.latestVersionName} available"
                            } else {
                                "Up to date · v${BuildConfig.VERSION_NAME}"
                            },
                            badgeText = if (hasUpdate) "Update" else "v${BuildConfig.VERSION_NAME}",
                            badgeBg = if (hasUpdate) accent.primary else accent.surfaceSoft,
                            badgeColor = if (hasUpdate) Color.White else accent.textMuted,
                            onClick = onOpenUpdate,
                            modifier = Modifier.testTag("profile_update_row")
                        )
                        ProfileGroupDivider()
                        ProfileModernRow(
                            icon = Icons.AutoMirrored.Filled.Logout,
                            iconTint = accent.danger,
                            iconBg = ErrorTint,
                            title = stringResource(R.string.logout),
                            subtitle = "Sign out of this device",
                            titleColor = accent.danger,
                            showChevron = false,
                            onClick = onLogout,
                            modifier = Modifier.testTag("logout_button")
                        )
                    }
                }
            }

            // 7. Clean Version Footer
            item(key = "profile_footer", contentType = "footer") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${stringResource(R.string.app_name)} v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent.textMuted.copy(alpha = 0.72f)
                    )
                }
            }
        }
    }

    if (showEditSheet) {
        EditProfileSheet(
            profile = profile,
            initials = initials,
            onDismiss = { showEditSheet = false },
            onSave = { name, phone ->
                onUpdateProfile(name, phone)
                showEditSheet = false
            },
            onUploadAvatar = onUploadAvatar
        )
    }


}

@Composable
private fun ProfileAvatar(
    photoUrl: String?,
    initials: String,
    displayName: String,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val accent = LocalQuickiAccent.current
    val context = LocalContext.current
    val isInspection = LocalInspectionMode.current
    val cleanUrl = photoUrl?.trim()?.takeIf { it.isNotBlank() }
    var imageFailed by remember(cleanUrl) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(accent.primaryGradient)
            .padding(2.5.dp)
            .clip(CircleShape)
            .background(accent.tint),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.34f).sp
            ),
            color = accent.dark,
            maxLines = 1
        )
        if (!isInspection && cleanUrl != null && !imageFailed) {
            val request = remember(cleanUrl) {
                ImageRequest.Builder(context)
                    .data(cleanUrl)
                    .crossfade(true)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = "Profile photo of $displayName",
                contentScale = ContentScale.Crop,
                onError = { imageFailed = true },
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileSheet(
    profile: UserProfile?,
    initials: String,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String) -> Unit,
    onUploadAvatar: ((base64DataUri: String, fileName: String) -> Unit)? = null
) {
    val accent = LocalQuickiAccent.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && onUploadAvatar != null) {
            runCatching {
                val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null && bytes.isNotEmpty() && bytes.size <= 3_500_000) {
                    val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    val ext = if (mime.contains("png", true)) "png" else "jpg"
                    onUploadAvatar("data:$mime;base64,$b64", "avatar_${System.currentTimeMillis()}.$ext")
                }
            }
        }
    }
    val initialName = remember(profile) { profile?.name.orEmpty().trim() }
    val initialPhone = remember(profile) { profile?.phone?.filter { it.isDigit() }?.takeLast(10).orEmpty() }

    var nameInput by remember(profile) { mutableStateOf(initialName) }
    var phoneInput by remember(profile) { mutableStateOf(initialPhone) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }

    val hasChanges = nameInput.trim() != initialName || phoneInput != initialPhone

    fun attemptSave() {
        val trimmedName = nameInput.trim()
        nameError = if (trimmedName.length < 2) "Enter at least 2 characters for your name." else null
        phoneError = if (phoneInput.length != 10) "Enter a valid 10-digit mobile number." else null
        if (nameError == null && phoneError == null) {
            focusManager.clearFocus()
            onSave(trimmedName, phoneInput)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = accent.card,
        shape = RoundedCornerShape(topStart = QuickiRadius.sheetTop, topEnd = QuickiRadius.sheetTop)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Edit Profile",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = accent.textPrimary
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = accent.textMuted
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ProfileAvatar(
                    photoUrl = profile?.photoUrl,
                    initials = nameInput.trim()
                        .split(" ")
                        .filter { it.isNotBlank() }
                        .take(2)
                        .joinToString("") { it.first().uppercase() }
                        .ifBlank { initials },
                    displayName = nameInput.trim().ifBlank { "Customer" },
                    size = 52.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = nameInput.trim().ifBlank { "Your name" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Used on delivery labels and invoices",
                        style = MaterialTheme.typography.bodySmall,
                        color = accent.textMuted
                    )
                }
                if (onUploadAvatar != null) {
                    TextButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_profile_photo_btn")
                    ) {
                        Text(
                            text = "Photo",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = accent.primary
                        )
                    }
                }
            }

            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accent.primary,
                focusedLabelColor = accent.primary,
                cursorColor = accent.primary,
                unfocusedBorderColor = accent.border,
                errorBorderColor = accent.error,
                errorLabelColor = accent.error
            )

            OutlinedTextField(
                value = nameInput,
                onValueChange = {
                    nameInput = it
                    nameError = null
                },
                label = { Text("Full Name") },
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                singleLine = true,
                isError = nameError != null,
                supportingText = nameError?.let { err -> { Text(err) } },
                shape = RoundedCornerShape(QuickiRadius.input),
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_profile_name")
            )
            OutlinedTextField(
                value = phoneInput,
                onValueChange = {
                    phoneInput = it.filter { ch -> ch.isDigit() }.take(10)
                    phoneError = null
                },
                label = { Text("10-digit Mobile Number") },
                leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                prefix = { Text("+91 ") },
                singleLine = true,
                isError = phoneError != null,
                supportingText = phoneError?.let { err -> { Text(err) } },
                shape = RoundedCornerShape(QuickiRadius.input),
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { attemptSave() }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_profile_phone")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SecondaryButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    strokeColor = accent.border,
                    textColor = accent.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                PrimaryButton(
                    text = "Save Changes",
                    onClick = ::attemptSave,
                    enabled = hasChanges,
                    testTag = "edit_profile_save",
                    modifier = Modifier.weight(1.4f)
                )
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun ProfileSectionLabel(text: String) {
    val accent = LocalQuickiAccent.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.7.sp
        ),
        color = accent.textMuted,
        modifier = Modifier
            .padding(horizontal = 6.dp)
            .semantics { heading() }
    )
}

@Composable
private fun ProfileMenuGroupCard(
    borderColor: Color,
    content: @Composable () -> Unit
) {
    val accent = LocalQuickiAccent.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = accent.card,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun ProfileGroupDivider() {
    val accent = LocalQuickiAccent.current
    HorizontalDivider(
        color = accent.divider,
        thickness = 1.dp,
        modifier = Modifier.padding(start = 68.dp, end = 16.dp)
    )
}

@Composable
private fun ProfileStatTile(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    labelColor: Color? = null
) {
    val accent = LocalQuickiAccent.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = accent.card,
        border = BorderStroke(1.dp, accent.border),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics { role = Role.Button }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"
                ),
                color = accent.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = labelColor ?: accent.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfileModernRow(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    badgeBg: Color? = null,
    badgeColor: Color? = null,
    titleColor: Color? = null,
    showChevron: Boolean = true
) {
    val accent = LocalQuickiAccent.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .semantics(mergeDescendants = true) { role = Role.Button }
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = titleColor ?: accent.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = accent.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!badgeText.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Surface(
                color = badgeBg ?: accent.surfaceSoft,
                shape = RoundedCornerShape(QuickiRadius.pill)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = badgeColor ?: accent.textPrimary,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
        if (showChevron) {
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = accent.textMuted.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}


@Composable
fun AddressesScreen(
    addressesState: UiState<List<Address>>,
    onBack: () -> Unit,
    onSaveAddress: (String?, String, String, String, String, String, String, Boolean, Double?, Double?, String, String, ((String) -> Unit)?, () -> Unit) -> Unit,
    onSetDefault: (Address) -> Unit,
    onDeleteAddress: (String) -> Unit,
    onRetry: () -> Unit,
    isSaving: Boolean = false
) {
    val accent = LocalQuickiAccent.current
    var showAddDialog by remember { mutableStateOf(false) }
    var showMapPicker by remember { mutableStateOf(false) }
    var editingAddress by remember { mutableStateOf<Address?>(null) }
    var mapPickerInitialText by remember { mutableStateOf<String?>(null) }
    var mapPickerShowRoute by remember { mutableStateOf(false) }
    var mapPickerError by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        TopBar(
            title = "Addresses",
            onBack = onBack,
            showBottomDivider = true,
            trailing = {
                IconButton(
                    onClick = {
                        editingAddress = null
                        mapPickerInitialText = null
                        mapPickerShowRoute = false
                        mapPickerError = null
                        showMapPicker = true
                    },
                    modifier = Modifier.testTag("add_address_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add address on map", tint = accent.primary)
                }
            }
        )

        when (addressesState) {
            is UiState.Loading -> ListLoadingSkeleton(2)
            is UiState.Error -> ErrorStateView(addressesState.message, onRetry)
            is UiState.Success -> {
                val list = addressesState.data
                if (list.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        EmptyStateView(
                            icon = Icons.Filled.LocationOn,
                            title = "No saved addresses",
                            subtitle = "Pin your home or work location on the live map with receiver name & exact coordinates.",
                            actionLabel = "Choose on Map",
                            onAction = {
                                editingAddress = null
                                mapPickerInitialText = null
                                mapPickerShowRoute = false
                                mapPickerError = null
                                showMapPicker = true
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { showAddDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, GroceryPrimary.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("empty_add_manual_address_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = GroceryPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Manually", color = GroceryPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        editingAddress = null
                                        mapPickerInitialText = null
                                        mapPickerShowRoute = false
                                        mapPickerError = null
                                        showMapPicker = true
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, accent.primary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("pick_on_map_button")
                                ) {
                                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Pick on Map", color = accent.primary, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { showAddDialog = true },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, GroceryPrimary.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("add_new_address_inline")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, tint = GroceryPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Add Manually", color = GroceryPrimary, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                        items(list, key = { it.id }) { addr ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                border = BorderStroke(1.dp, if (addr.defaultAddress) GroceryPrimary else accent.border),
                                elevation = CardDefaults.cardElevation(0.dp)
                            ) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(addr.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            if (addr.defaultAddress) {
                                                Surface(color = GroceryTint, shape = RoundedCornerShape(50)) {
                                                    Text("DEFAULT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = GroceryPrimary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                                }
                                            }
                                        }
                                        if (addr.recipientName.isNotBlank()) {
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                text = buildString {
                                                    append("Receiver: ")
                                                    append(addr.recipientName)
                                                    if (addr.recipientPhone.isNotBlank()) {
                                                        append(" · ")
                                                        append(addr.recipientPhone)
                                                    }
                                                },
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = accent.textPrimary
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(addr.formattedLine, style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                                        Spacer(Modifier.height(4.dp))
                                        if (addr.isCheckoutComplete) {
                                            Text(
                                                text = String.format(
                                                    java.util.Locale.US,
                                                    "Map pin: %.5f, %.5f",
                                                    addr.lat ?: 0.0,
                                                    addr.lng ?: 0.0
                                                ),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                                color = GroceryPrimary
                                            )
                                        } else {
                                            Text(
                                                text = "Missing: ${addr.missingCheckoutFields.joinToString(", ")}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = Color(0xFFB45309)
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            if (!addr.defaultAddress) {
                                                TextButton(onClick = { onSetDefault(addr) }, contentPadding = PaddingValues(0.dp)) {
                                                    Text("Set as default", color = FoodPrimary, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                            TextButton(
                                                onClick = {
                                                    editingAddress = addr
                                                    mapPickerInitialText = addr.formattedLine
                                                    mapPickerShowRoute = false
                                                    mapPickerError = null
                                                    showMapPicker = true
                                                },
                                                contentPadding = PaddingValues(0.dp)
                                            ) {
                                                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = accent.primary, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    if (addr.isCheckoutComplete) "Edit / Map Pin" else "Complete Details",
                                                    color = accent.primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    IconButton(onClick = { onDeleteAddress(addr.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete address", tint = accent.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var label by remember { mutableStateOf("Home") }
        var recipientName by remember { mutableStateOf("") }
        var recipientPhone by remember { mutableStateOf("") }
        var fullAddr by remember { mutableStateOf("") }
        var landmark by remember { mutableStateOf("") }
        var city by remember { mutableStateOf("") }
        var state by remember { mutableStateOf("") }
        var pin by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { if (!isSaving) showAddDialog = false },
            title = { Text("Add Delivery Address") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedButton(
                        onClick = {
                            showAddDialog = false
                            editingAddress = null
                            mapPickerInitialText = null
                            mapPickerShowRoute = false
                            mapPickerError = null
                            showMapPicker = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accent.primary),
                        modifier = Modifier.fillMaxWidth().testTag("dialog_pick_on_map_button")
                    ) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Location on Live Map", color = accent.primary, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Home", "Work", "Other").forEach { tag ->
                            FilterChip(selected = label == tag, onClick = { label = tag }, label = { Text(tag) })
                        }
                    }
                    OutlinedTextField(
                        value = recipientName,
                        onValueChange = {
                            recipientName = it
                            errorMsg = null
                        },
                        label = { Text("Receiver Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("addr_recipient_name_input")
                    )
                    OutlinedTextField(
                        value = recipientPhone,
                        onValueChange = { recipientPhone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(13) },
                        label = { Text("Receiver Phone (optional)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth().testTag("addr_recipient_phone_input")
                    )
                    OutlinedTextField(
                        value = fullAddr,
                        onValueChange = {
                            fullAddr = it
                            errorMsg = null
                        },
                        label = { Text("Street / Flat *") },
                        modifier = Modifier.fillMaxWidth().testTag("addr_street_input")
                    )
                    OutlinedTextField(
                        value = landmark,
                        onValueChange = { landmark = it },
                        label = { Text("Landmark (optional)") },
                        modifier = Modifier.fillMaxWidth().testTag("addr_landmark_input")
                    )
                    OutlinedTextField(
                        value = pin,
                        onValueChange = {
                            val clean = it.filter { ch -> ch.isDigit() }.take(6)
                            pin = clean
                            if (clean.length == 6) {
                                com.example.core.inferRegionFromPin(clean)?.let { info ->
                                    if (city.isBlank()) city = info.suggestedCity
                                    if (state.isBlank()) state = info.state
                                }
                            }
                            errorMsg = null
                        },
                        label = { Text("Pincode (6 digits) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("addr_pin_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = city,
                            onValueChange = {
                                city = it
                                errorMsg = null
                            },
                            label = { Text("City / Town *") },
                            modifier = Modifier.weight(1f).testTag("addr_city_input")
                        )
                        OutlinedTextField(
                            value = state,
                            onValueChange = {
                                state = it
                                errorMsg = null
                            },
                            label = { Text("State") },
                            modifier = Modifier.weight(1f).testTag("addr_state_input")
                        )
                    }
                    if (!errorMsg.isNullOrBlank()) {
                        Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = accent.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isSaving,
                    onClick = {
                        val pinErr = com.example.core.validateCityForPin(city, pin)
                        val resolvedState = state.trim().ifBlank {
                            com.example.core.inferStateFromCityOrPin(city, pin)
                        }
                        when {
                            recipientName.trim().length < 2 -> errorMsg = "Enter receiver name (at least 2 characters)."
                            fullAddr.trim().length < 4 -> errorMsg = "Enter at least 4 characters for street / flat."
                            pinErr != null -> errorMsg = pinErr
                            resolvedState.length < 2 -> errorMsg = "Enter a valid state."
                            else -> {
                                onSaveAddress(
                                    null,
                                    label,
                                    fullAddr.trim(),
                                    landmark.trim(),
                                    city.trim(),
                                    resolvedState,
                                    pin,
                                    true,
                                    null,
                                    null,
                                    recipientName.trim(),
                                    recipientPhone.trim(),
                                    { err -> errorMsg = err },
                                    { showAddDialog = false }
                                )
                            }
                        }
                    },
                    modifier = Modifier.testTag("add_address_dialog_save")
                ) { Text(if (isSaving) "Saving..." else "Save", color = accent.primary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(enabled = !isSaving, onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showMapPicker) {
        val targetAddr = editingAddress
        val currentDefault = mapPickerInitialText
            ?: targetAddr?.formattedLine
            ?: (addressesState as? UiState.Success)?.data
                ?.firstOrNull { it.defaultAddress }?.formattedLine
        com.example.ui.components.LocationPickerSheet(
            initialAddressText = currentDefault,
            initialShowRoute = mapPickerShowRoute,
            title = if (targetAddr != null) "Edit Delivery Address & Pin" else "Add Delivery Address & Pin",
            initialAddress = targetAddr,
            initialRecipientName = targetAddr?.recipientName.orEmpty(),
            initialRecipientPhone = targetAddr?.recipientPhone.orEmpty(),
            requireReceiverDetails = true,
            autoDetectGpsOnOpen = targetAddr == null || !targetAddr.hasValidCoordinates,
            isSaving = isSaving,
            externalError = mapPickerError,
            confirmButtonLabel = if (targetAddr != null) "Update Address" else "Save Address",
            onDismiss = {
                if (!isSaving) {
                    showMapPicker = false
                    editingAddress = null
                    mapPickerShowRoute = false
                    mapPickerError = null
                }
            },
            onConfirmLocation = { picked ->
                mapPickerError = null
                onSaveAddress(
                    targetAddr?.id,
                    picked.label,
                    picked.streetLine,
                    picked.landmark,
                    picked.city,
                    picked.state,
                    picked.pincode,
                    true,
                    picked.latitude,
                    picked.longitude,
                    picked.recipientName,
                    picked.recipientPhone,
                    { err -> mapPickerError = err },
                    {
                        showMapPicker = false
                        editingAddress = null
                        mapPickerShowRoute = false
                        mapPickerError = null
                    }
                )
            }
        )
    }
}

@Composable
fun NotificationsScreen(
    notificationsState: UiState<List<AppNotification>>,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit,
    onRetry: () -> Unit,
    onMarkAllRead: (() -> Unit)? = null,
    onDeleteNotification: ((String) -> Unit)? = null
) {
    val accent = LocalQuickiAccent.current
    val context = LocalContext.current
    val hasUnread = (notificationsState as? UiState.Success)?.data?.any { !it.read } == true
    var notifGranted by remember { mutableStateOf(QuickiNotificationHelper.hasNotificationPermission(context)) }
    var locationGranted by remember { mutableStateOf(QuickiNotificationHelper.hasLocationPermission(context)) }
    var openedNotification by remember { mutableStateOf<AppNotification?>(null) }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifGranted = granted
        if (granted) {
            QuickiNotificationHelper.showOrderOrBookingNotification(
                context = context,
                title = "Live Order Alerts Active",
                body = "You'll receive instant order updates, OTP alerts & delivery map updates here.",
                notificationId = 1001
            )
        }
    }
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        locationGranted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        TopBar(
            title = "Notifications",
            onBack = onBack,
            showBottomDivider = true,
            trailing = if (onMarkAllRead != null && hasUnread) {
                {
                    androidx.compose.material3.TextButton(
                        onClick = onMarkAllRead,
                        modifier = Modifier.testTag("notifications_mark_all_read")
                    ) {
                        Text(
                            text = "Mark all read",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = accent.primary
                        )
                    }
                }
            } else null
        )

        if (!notifGranted || !locationGranted) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, accent.border),
                elevation = CardDefaults.cardElevation(0.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!notifGranted) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.notif_perm_title), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(stringResource(R.string.notif_perm_subtitle), style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FoodPrimary),
                                modifier = Modifier.testTag("enable_push_notifications_button")
                            ) {
                                Text(stringResource(R.string.notif_perm_allow))
                            }
                        }
                    }
                    if (!notifGranted && !locationGranted) HorizontalDivider(color = accent.border)
                    if (!locationGranted) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Live Tracking Location", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(stringResource(R.string.loc_perm_subtitle), style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                            }
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = {
                                    locationLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, accent.border),
                                modifier = Modifier.testTag("enable_location_permission_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.notif_perm_allow),
                                    color = accent.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        when (notificationsState) {
            is UiState.Loading -> ListLoadingSkeleton(3)
            is UiState.Error -> ErrorStateView(notificationsState.message, onRetry)
            is UiState.Success -> {
                if (notificationsState.data.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Filled.Notifications,
                        title = "All caught up",
                        subtitle = "Order updates, booking alerts and offers will appear here."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(notificationsState.data, key = { it.id }) { n ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = if (n.read) Color.White else accent.tint),
                                border = BorderStroke(1.dp, if (n.read) accent.border else accent.primary.copy(alpha = 0.25f)),
                                elevation = CardDefaults.cardElevation(0.dp),
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable {
                                    openedNotification = n
                                    if (onDeleteNotification != null) onDeleteNotification(n.id)
                                    else if (!n.read) onMarkRead(n.id)
                                }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(n.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Spacer(Modifier.height(3.dp))
                                    Text(n.body, style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                                    Spacer(Modifier.height(4.dp))
                                    Text(formatTimestampShort(n.createdAt), style = MaterialTheme.typography.labelSmall, color = accent.textMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    openedNotification?.let { n ->
        AlertDialog(
            onDismissRequest = { openedNotification = null },
            title = { Text(n.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(n.body, style = MaterialTheme.typography.bodyMedium, color = accent.textPrimary)
                    Text(formatTimestampShort(n.createdAt), style = MaterialTheme.typography.labelSmall, color = accent.textMuted)
                }
            },
            confirmButton = {
                TextButton(onClick = { openedNotification = null }) {
                    Text("Close", fontWeight = FontWeight.Bold, color = accent.primary)
                }
            }
        )
    }
}

@Composable
fun InfoPageScreen(
    title: String,
    sections: List<Pair<String, String>>,
    onBack: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        TopBar(title = title, onBack = onBack, showBottomDivider = true)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(sections) { (heading, body) ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, accent.border),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(heading, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Spacer(Modifier.height(6.dp))
                        Text(body, style = MaterialTheme.typography.bodyMedium, color = accent.textMuted)
                    }
                }
            }
        }
    }
}
