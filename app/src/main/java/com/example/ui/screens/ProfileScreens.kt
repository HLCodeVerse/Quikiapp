package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.ui.platform.LocalContext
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.example.ui.components.QuickiTopBar
import com.example.ui.components.TopBar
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
    onOpenPrivacy: () -> Unit,
    onOpenUpdate: () -> Unit,
    onSeedDemo: () -> Unit = {},
    onDeleteAccount: () -> Unit,
    onLogout: () -> Unit,
    ordersCount: Int = 0
) {
    val accent = LocalQuickiAccent.current
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showEditSheet by remember { mutableStateOf(false) }

    val displayName = profile?.name?.trim()?.ifBlank { "Quiki Customer" } ?: "Quiki Customer"
    val initials = displayName
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "Q" }
    val phoneDigits = profile?.phone?.filter { it.isDigit() }?.takeLast(10).orEmpty()
    val formattedPhone = if (phoneDigits.length == 10) "+91 ${phoneDigits.take(5)} ${phoneDigits.takeLast(5)}" else profile?.phone?.takeIf { it.isNotBlank() }?.let { "+91 $it" }
    val coins = profile?.coinsBalance ?: 0L
    val walletBalance = profile?.walletBalance ?: 0L
    val favCount = (profile?.favoriteStoreIds?.size ?: 0) + (profile?.favoriteItemKeys?.size ?: 0)
    val addressSnippet = profile?.defaultAddressText?.trim()?.takeIf { it.isNotBlank() }
    val currentCode = BuildConfig.VERSION_CODE.toLong()
    val hasUpdate = config.latestVersionCode > currentCode

    val pageBg = Color(0xFFF4F5F8)
    val cardBorder = Color(0xFFE9EBF0)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Sleek Top Title Row
        item(key = "profile_top_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Profile",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = accent.textPrimary
                )
                Surface(
                    onClick = { showEditSheet = true },
                    shape = RoundedCornerShape(QuickiRadius.pill),
                    color = Color.White,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("profile_edit_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit profile",
                            tint = accent.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Edit",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = accent.textPrimary
                        )
                    }
                }
            }
        }

        // 2. Modern Obsidian Hero Identity Card with subtle radial glow
        item(key = "profile_hero_card") {
            val glowColor = accent.primary
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF14171F),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .testTag("profile_mobile_verified_card")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(glowColor.copy(alpha = 0.32f), Color.Transparent),
                                    center = Offset(size.width * 0.92f, size.height * 0.12f),
                                    radius = size.width * 0.72f
                                ),
                                center = Offset(size.width * 0.92f, size.height * 0.12f),
                                radius = size.width * 0.72f
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(GroceryPrimary.copy(alpha = 0.18f), Color.Transparent),
                                    center = Offset(size.width * 0.10f, size.height * 1.0f),
                                    radius = size.width * 0.55f
                                ),
                                center = Offset(size.width * 0.10f, size.height * 1.0f),
                                radius = size.width * 0.55f
                            )
                        }
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Luminous monogram avatar
                            Box(
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(accent.primary, Color(0xFFFF7A59))
                                        )
                                    )
                                    .padding(2.5.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1F2430)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!formattedPhone.isNullOrBlank()) {
                                    Text(
                                        text = formattedPhone,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.78f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                profile?.email?.takeIf { it.isNotBlank() }?.let { email ->
                                    Text(
                                        text = email,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.62f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isCloudAccount) Icons.Filled.CloudDone else Icons.Filled.VerifiedUser,
                                    contentDescription = "Account verification status",
                                    tint = Color(0xFF34D399),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isCloudAccount) "Verified & Cloud Synced" else "Verified Account",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                            if (!profile?.referralCode.isNullOrBlank()) {
                                Surface(
                                    onClick = onOpenRewards,
                                    color = Color.White.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(QuickiRadius.pill),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        text = "Code: ${profile.referralCode}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = OfferGold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Bento Quick-Stats Row (Orders | Wallet | Coins)
        item(key = "profile_bento_stats") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProfileStatTile(
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    iconTint = Color(0xFF4F46E5),
                    iconBg = Color(0xFFEEF2FF),
                    value = if (ordersCount > 0) "$ordersCount" else "View",
                    label = "Orders",
                    onClick = onOpenOrders,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_quick_orders")
                )
                ProfileStatTile(
                    icon = Icons.Filled.AccountBalanceWallet,
                    iconTint = FoodPrimary,
                    iconBg = FoodTint,
                    value = formatRupees(walletBalance),
                    label = "Wallet",
                    onClick = onOpenWallet,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_wallet_row")
                )
                ProfileStatTile(
                    icon = Icons.Filled.Stars,
                    iconTint = OfferGoldText,
                    iconBg = OfferGoldTint,
                    value = "$coins",
                    label = "Coins",
                    onClick = onOpenRewards,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_rewards_row")
                )
            }
        }

        // 4. Saved & Offers Group
        item(key = "profile_group_saved") {
            ProfileSectionLabel("SAVED & OFFERS")
            Spacer(Modifier.height(8.dp))
            ProfileMenuGroupCard(borderColor = cardBorder) {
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
                ProfileGroupDivider()
                ProfileModernRow(
                    icon = Icons.Filled.LocalOffer,
                    iconTint = OfferGoldText,
                    iconBg = OfferGoldTint,
                    title = "Deals & Coupons",
                    subtitle = "Browse active offers & savings",
                    onClick = onOpenDeals
                )
            }
        }

        // 5. Preferences & Support Group
        item(key = "profile_group_support") {
            ProfileSectionLabel("SUPPORT & PREFERENCES")
            Spacer(Modifier.height(8.dp))
            ProfileMenuGroupCard(borderColor = cardBorder) {
                ProfileModernRow(
                    icon = Icons.Filled.Notifications,
                    iconTint = Color(0xFF4F46E5),
                    iconBg = Color(0xFFEEF2FF),
                    title = "Notifications",
                    subtitle = "Order updates, OTPs & offers",
                    badgeText = unreadNotifications.takeIf { it > 0 }?.let { "$it new" },
                    badgeBg = accent.tint,
                    badgeColor = accent.primary,
                    onClick = onOpenNotifications
                )
                ProfileGroupDivider()
                ProfileModernRow(
                    icon = Icons.AutoMirrored.Filled.HelpOutline,
                    iconTint = Color(0xFF0284C7),
                    iconBg = Color(0xFFE0F2FE),
                    title = "Help & Support",
                    subtitle = "Tickets, refunds & 24/7 assistance",
                    onClick = onOpenHelp
                )
                ProfileGroupDivider()
                ProfileModernRow(
                    icon = Icons.Filled.PrivacyTip,
                    iconTint = Color(0xFF0F766E),
                    iconBg = Color(0xFFCCFBF1),
                    title = "Privacy & Controls",
                    subtitle = "Notification settings, consents & data",
                    onClick = onOpenPrivacy
                )
            }
        }

        // 6. App Update & Sign Out
        item(key = "profile_group_app") {
            ProfileSectionLabel("APP & ACCOUNT")
            Spacer(Modifier.height(8.dp))
            ProfileMenuGroupCard(borderColor = cardBorder) {
                ProfileModernRow(
                    icon = Icons.Filled.SystemUpdate,
                    iconTint = if (hasUpdate) accent.primary else accent.textMuted,
                    iconBg = if (hasUpdate) accent.tint else Color(0xFFF1F5F9),
                    title = stringResource(R.string.app_version_title),
                    subtitle = if (hasUpdate) "New update v${config.latestVersionName} ready" else "Up to date · v${BuildConfig.VERSION_NAME}",
                    badgeText = if (hasUpdate) "Update" else "v${BuildConfig.VERSION_NAME}",
                    badgeBg = if (hasUpdate) accent.primary else Color(0xFFF1F5F9),
                    badgeColor = if (hasUpdate) Color.White else accent.textMuted,
                    onClick = onOpenUpdate,
                    modifier = Modifier.testTag("profile_update_row")
                )
                ProfileGroupDivider()
                ProfileModernRow(
                    icon = Icons.AutoMirrored.Filled.Logout,
                    iconTint = accent.danger,
                    iconBg = Color(0xFFFEE2E2),
                    title = "Log Out",
                    subtitle = "Sign out of this device",
                    titleColor = accent.danger,
                    showChevron = false,
                    onClick = onLogout,
                    modifier = Modifier.testTag("logout_button")
                )
            }
        }

        // 7. Minimal Footer
        item(key = "profile_footer") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                TextButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.testTag("delete_account_button")
                ) {
                    Icon(
                        Icons.Filled.DeleteForever,
                        contentDescription = null,
                        tint = accent.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Delete Account & Data",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = accent.textMuted
                    )
                }
                Text(
                    text = "Quiki v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent.textMuted.copy(alpha = 0.7f)
                )
            }
        }
    }

    if (showEditSheet) {
        var nameInput by remember(profile) { mutableStateOf(profile?.name.orEmpty()) }
        var phoneInput by remember(profile) { mutableStateOf(profile?.phone?.filter { it.isDigit() }?.takeLast(10).orEmpty()) }
        var editError by remember { mutableStateOf<String?>(null) }

        ModalBottomSheet(
            onDismissRequest = { showEditSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = QuickiRadius.sheetTop, topEnd = QuickiRadius.sheetTop)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Edit Profile",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = accent.textPrimary
                )
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = {
                        nameInput = it
                        editError = null
                    },
                    label = { Text("Full Name") },
                    leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_name")
                )
                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = {
                        phoneInput = it.filter { ch -> ch.isDigit() }.take(10)
                        editError = null
                    },
                    label = { Text("10-digit Mobile Number") },
                    leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                    prefix = { Text("+91 ") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_phone")
                )
                if (!editError.isNullOrBlank()) {
                    Text(editError!!, style = MaterialTheme.typography.bodySmall, color = accent.error)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showEditSheet = false },
                        shape = RoundedCornerShape(QuickiRadius.pill),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text("Cancel", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            when {
                                nameInput.trim().length < 2 -> editError = "Enter at least 2 characters for name."
                                phoneInput.length != 10 -> editError = "Enter a valid 10-digit mobile number."
                                else -> {
                                    onUpdateProfile(nameInput.trim(), phoneInput)
                                    showEditSheet = false
                                }
                            }
                        },
                        shape = RoundedCornerShape(QuickiRadius.pill),
                        colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp)
                            .testTag("edit_profile_save")
                    ) {
                        Text("Save Changes", fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Account?", fontWeight = FontWeight.Bold) },
            text = {
                Text("This permanently deletes your profile, saved addresses, orders, bookings, reviews, and notifications from Quiki.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteAccount()
                    }
                ) {
                    Text("Delete", color = accent.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProfileSectionLabel(text: String) {
    val accent = LocalQuickiAccent.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
        color = accent.textMuted,
        modifier = Modifier.padding(horizontal = 6.dp)
    )
}

@Composable
private fun ProfileMenuGroupCard(
    borderColor: Color,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.5.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun ProfileGroupDivider() {
    HorizontalDivider(
        color = Color(0xFFF0F2F5),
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
    modifier: Modifier = Modifier
) {
    val accent = LocalQuickiAccent.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE9EBF0)),
        shadowElevation = 0.5.dp,
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = accent.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent.textMuted,
                maxLines = 1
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
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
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
            verticalArrangement = Arrangement.spacedBy(1.dp)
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
                    style = MaterialTheme.typography.labelSmall,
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
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = badgeColor ?: accent.textPrimary,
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
    onMarkAllRead: (() -> Unit)? = null
) {
    val accent = LocalQuickiAccent.current
    val context = LocalContext.current
    val hasUnread = (notificationsState as? UiState.Success)?.data?.any { !it.read } == true
    var notifGranted by remember { mutableStateOf(QuickiNotificationHelper.hasNotificationPermission(context)) }
    var locationGranted by remember { mutableStateOf(QuickiNotificationHelper.hasLocationPermission(context)) }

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

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, accent.border),
            elevation = CardDefaults.cardElevation(0.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.notif_perm_title), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(stringResource(R.string.notif_perm_subtitle), style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                QuickiNotificationHelper.showOrderOrBookingNotification(
                                    context = context,
                                    title = "Quiki Test Alert",
                                    body = "Push & live order notifications are working properly!",
                                    notificationId = 1002
                                )
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (notifGranted) GroceryPrimary else FoodPrimary),
                        modifier = Modifier.testTag("enable_push_notifications_button")
                    ) {
                        Text(if (notifGranted) "Test Alert" else stringResource(R.string.notif_perm_allow))
                    }
                }
                HorizontalDivider(color = accent.border)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Live Tracking Location", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(stringResource(R.string.loc_perm_subtitle), style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = {
                            if (!locationGranted) {
                                locationLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (locationGranted) GroceryPrimary else accent.border),
                        modifier = Modifier.testTag("enable_location_permission_button")
                    ) {
                        Text(
                            text = if (locationGranted) "Granted" else stringResource(R.string.notif_perm_allow),
                            color = if (locationGranted) GroceryPrimary else accent.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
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
                                    if (!n.read) onMarkRead(n.id)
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
