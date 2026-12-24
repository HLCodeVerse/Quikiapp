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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.ui.platform.LocalContext
import com.example.core.QuickiNotificationHelper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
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
import com.example.ui.theme.FoodDark
import com.example.ui.theme.FoodPrimary
import com.example.ui.theme.FoodTint
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.GroceryTint
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.OfferGold
import com.example.ui.theme.OfferGoldText
import com.example.ui.theme.OfferGoldTint
import androidx.compose.ui.res.stringResource

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    config: AppConfig,
    unreadNotifications: Int,
    isSeeding: Boolean,
    isCloudAccount: Boolean = true,
    isLinkingGoogle: Boolean = false,
    onConnectGoogleSync: () -> Unit = {},
    onUpdateProfile: (name: String, phone: String) -> Unit,
    onOpenOrders: () -> Unit,
    onOpenAddresses: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenRewards: () -> Unit = {},
    onOpenDeals: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenUpdate: () -> Unit,
    onSeedDemo: () -> Unit,
    onDeleteAccount: () -> Unit,
    onLogout: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(accent.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Zomato / Swiggy Food-Crimson Hero Profile Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF1F1215), FoodDark, FoodPrimary)
                        )
                    )
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = CircleShape, color = Color.White, modifier = Modifier.size(62.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = (profile?.name?.firstOrNull() ?: 'Q').uppercase(),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = FoodPrimary
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile?.name?.ifBlank { "Quicki Customer" } ?: "Quicki Customer",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (profile != null && profile.email.isNotBlank()) {
                            Text(
                                text = profile.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (profile != null && profile.phone.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "+91 ${profile.phone}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.18f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showEditDialog = true }
                            .testTag("profile_edit_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit profile", tint = Color.White, modifier = Modifier.size(15.dp))
                            Text("Edit", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        }
                    }
                }
            }
        }

        // 3 Quick-Action Bento Tiles (Orders, Favourites, Addresses)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProfileQuickBento(
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    title = "Orders",
                    iconTint = FoodPrimary,
                    iconBg = FoodTint,
                    onClick = onOpenOrders,
                    modifier = Modifier.weight(1f).testTag("profile_quick_orders")
                )
                ProfileQuickBento(
                    icon = Icons.Filled.Favorite,
                    title = "Favourites",
                    iconTint = FoodPrimary,
                    iconBg = FoodTint,
                    onClick = onOpenFavorites,
                    modifier = Modifier.weight(1f).testTag("profile_quick_favs")
                )
                ProfileQuickBento(
                    icon = Icons.Filled.LocationOn,
                    title = "Addresses",
                    iconTint = GroceryPrimary,
                    iconBg = GroceryTint,
                    onClick = onOpenAddresses,
                    modifier = Modifier.weight(1f).testTag("profile_quick_addresses")
                )
            }
        }

        // Quicki Coins & Refer & Earn Gold Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = OfferGoldTint),
                border = BorderStroke(1.dp, OfferGold.copy(alpha = 0.55f)),
                elevation = CardDefaults.cardElevation(0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenRewards)
                    .testTag("profile_rewards_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(shape = CircleShape, color = Color.White, modifier = Modifier.size(44.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Stars, contentDescription = null, tint = OfferGold, modifier = Modifier.size(24.dp))
                            }
                        }
                        Column {
                            Text(
                                text = "${profile?.coinsBalance ?: 50L} Quicki Coins",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = OfferGoldText
                            )
                            Text(
                                text = "Refer & Earn +50 Coins • Daily check-in +20",
                                style = MaterialTheme.typography.bodySmall,
                                color = OfferGoldText.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Open rewards", tint = OfferGoldText)
                }
            }
        }

        // Cloud Database Sync Banner
        item {
            if (isCloudAccount) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = GroceryTint,
                    border = BorderStroke(1.dp, GroceryPrimary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth().testTag("profile_cloud_synced_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.CloudDone, contentDescription = "Cloud synced", tint = GroceryPrimary, modifier = Modifier.size(22.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Cloud Firestore Synced", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = GroceryPrimary)
                            Text(
                                "Profile, addresses, favourites, orders & bookings are live in Firebase Firestore.",
                                style = MaterialTheme.typography.bodySmall,
                                color = accent.textMuted
                            )
                        }
                    }
                }
            } else {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, FoodPrimary.copy(alpha = 0.35f)),
                    elevation = CardDefaults.cardElevation(0.dp),
                    modifier = Modifier.fillMaxWidth().testTag("profile_local_sync_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(shape = CircleShape, color = FoodTint, modifier = Modifier.size(38.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.CloudUpload, contentDescription = null, tint = FoodPrimary, modifier = Modifier.size(20.dp))
                                }
                            }
                            Column {
                                Text("Local Mode Only", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = FoodPrimary)
                                Text("Sign in with Google to save & sync your data to Cloud Firestore.", style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onConnectGoogleSync,
                            enabled = !isLinkingGoogle,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FoodPrimary),
                            modifier = Modifier.testTag("profile_connect_google_button")
                        ) {
                            if (isLinkingGoogle) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Text("Sync Cloud", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            }
        }

        // Demo Seed Data card (Grocery Emerald highlight)
        if (config.demoMode) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = GroceryTint),
                    border = BorderStroke(1.dp, GroceryPrimary.copy(alpha = 0.28f)),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = GroceryPrimary, modifier = Modifier.size(18.dp))
                                Text("Demo Mode Active", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = GroceryPrimary)
                            }
                            Text("Load 5 restaurants, 3 grocery stores, 64 items, pros, banners & coupons.", style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                        }
                        Spacer(Modifier.width(10.dp))
                        Button(
                            onClick = onSeedDemo,
                            enabled = !isSeeding,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GroceryPrimary),
                            modifier = Modifier.testTag("profile_seed_demo_button")
                        ) {
                            if (isSeeding) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Text("Seed")
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, accent.border),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Column {
                    ProfileMenuRow(
                        icon = Icons.Filled.LocationOn,
                        title = "Saved Addresses",
                        subtitle = profile?.defaultAddressText ?: "Manage delivery addresses",
                        iconTint = GroceryPrimary,
                        iconBg = GroceryTint,
                        onClick = onOpenAddresses
                    )
                    HorizontalDivider(color = accent.border)
                    ProfileMenuRow(
                        icon = Icons.Filled.Favorite,
                        title = "Favourites",
                        subtitle = "${profile?.favoriteStoreIds?.size ?: 0} places • ${profile?.favoriteItemKeys?.size ?: 0} items saved",
                        iconTint = FoodPrimary,
                        iconBg = FoodTint,
                        onClick = onOpenFavorites
                    )
                    HorizontalDivider(color = accent.border)
                    ProfileMenuRow(
                        icon = Icons.Filled.Stars,
                        title = "Quicki Coins & Referrals",
                        subtitle = "${profile?.coinsBalance ?: 50L} Coins • Code: ${profile?.referralCode?.takeIf { it.isNotBlank() } ?: "Quicki Wallet"}",
                        iconTint = OfferGoldText,
                        iconBg = OfferGoldTint,
                        onClick = onOpenRewards,
                        modifier = Modifier.testTag("profile_rewards_row")
                    )
                    HorizontalDivider(color = accent.border)
                    ProfileMenuRow(
                        icon = Icons.Filled.LocalOffer,
                        title = "Deals & Coupons",
                        subtitle = "Active promo codes & price drops",
                        iconTint = accent.offerText,
                        iconBg = accent.offerTint,
                        onClick = onOpenDeals
                    )
                    HorizontalDivider(color = accent.border)
                    ProfileMenuRow(
                        icon = Icons.Filled.Notifications,
                        title = "Notifications",
                        subtitle = if (unreadNotifications > 0) "$unreadNotifications unread updates" else "All caught up",
                        iconTint = FoodPrimary,
                        iconBg = FoodTint,
                        onClick = onOpenNotifications
                    )
                    HorizontalDivider(color = accent.border)
                    ProfileMenuRow(
                        icon = Icons.AutoMirrored.Filled.HelpOutline,
                        title = "Help & Support",
                        subtitle = "FAQs & order help",
                        iconTint = GroceryPrimary,
                        iconBg = GroceryTint,
                        onClick = onOpenHelp
                    )
                    HorizontalDivider(color = accent.border)
                    ProfileMenuRow(
                        icon = Icons.Filled.PrivacyTip,
                        title = "Privacy Policy",
                        subtitle = "How Quicki protects your data",
                        iconTint = GroceryPrimary,
                        iconBg = GroceryTint,
                        onClick = onOpenPrivacy
                    )
                    HorizontalDivider(color = accent.border)
                    val currentCode = BuildConfig.VERSION_CODE.toLong()
                    val hasUpdate = config.latestVersionCode > currentCode
                    val versionSubtitle = if (hasUpdate) {
                        "v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE}) • Update available: v${config.latestVersionName}"
                    } else {
                        "v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE}) • Up to date"
                    }
                    ProfileMenuRow(
                        icon = Icons.Filled.SystemUpdate,
                        title = stringResource(R.string.app_version_title),
                        subtitle = versionSubtitle,
                        iconTint = FoodPrimary,
                        iconBg = FoodTint,
                        onClick = onOpenUpdate,
                        modifier = Modifier.testTag("profile_update_row")
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onLogout,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, FoodPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = FoodPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Log Out", fontWeight = FontWeight.Bold, color = FoodPrimary)
                }
                TextButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.fillMaxWidth().testTag("delete_account_button")
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = accent.error, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete Account & Data", color = accent.error)
                }
            }
        }
    }

    if (showEditDialog) {
        var nameInput by remember(profile) { mutableStateOf(profile?.name.orEmpty()) }
        var phoneInput by remember(profile) { mutableStateOf(profile?.phone?.filter { it.isDigit() }?.take(10).orEmpty()) }
        var editError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = {
                            nameInput = it
                            editError = null
                        },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_profile_name")
                    )
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = {
                            phoneInput = it.filter { ch -> ch.isDigit() }.take(10)
                            editError = null
                        },
                        label = { Text("10-digit Mobile Number") },
                        prefix = { Text("+91 ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth().testTag("edit_profile_phone")
                    )
                    if (!editError.isNullOrBlank()) {
                        Text(editError!!, style = MaterialTheme.typography.bodySmall, color = accent.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when {
                            nameInput.trim().length < 2 -> editError = "Enter at least 2 characters for name."
                            phoneInput.length != 10 -> editError = "Enter a valid 10-digit mobile number."
                            else -> {
                                onUpdateProfile(nameInput.trim(), phoneInput)
                                showEditDialog = false
                            }
                        }
                    },
                    modifier = Modifier.testTag("edit_profile_save")
                ) {
                    Text("Save", color = FoodPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Account?") },
            text = { Text("This permanently deletes your profile, saved addresses, orders, bookings, reviews, and notifications from Quicki.") },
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
private fun ProfileQuickBento(
    icon: ImageVector,
    title: String,
    iconTint: Color,
    iconBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalQuickiAccent.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, accent.border),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(shape = CircleShape, color = iconBg, modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(20.dp))
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = accent.textPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color,
    iconBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalQuickiAccent.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(shape = RoundedCornerShape(10.dp), color = iconBg, modifier = Modifier.size(40.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = accent.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = accent.textMuted)
    }
}

@Composable
fun AddressesScreen(
    addressesState: UiState<List<Address>>,
    onBack: () -> Unit,
    onSaveAddress: (String?, String, String, String, String, String, Boolean) -> Unit,
    onSetDefault: (Address) -> Unit,
    onDeleteAddress: (String) -> Unit,
    onRetry: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    var showAddDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(accent.background)) {
        QuickiTopBar(
            title = "Saved Addresses",
            onBack = onBack,
            trailing = {
                IconButton(onClick = { showAddDialog = true }, modifier = Modifier.testTag("add_address_button")) {
                    Icon(Icons.Filled.Add, contentDescription = "Add address", tint = accent.primary)
                }
            }
        )

        when (addressesState) {
            is UiState.Loading -> ListLoadingSkeleton(2)
            is UiState.Error -> ErrorStateView(addressesState.message, onRetry)
            is UiState.Success -> {
                val list = addressesState.data
                if (list.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Filled.LocationOn,
                        title = "No saved addresses",
                        subtitle = "Add your home or work address for faster checkout.",
                        actionLabel = "Add Address",
                        onAction = { showAddDialog = true }
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            OutlinedButton(
                                onClick = { showAddDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, GroceryPrimary.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_new_address_inline")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = GroceryPrimary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add New Delivery Address", color = GroceryPrimary, fontWeight = FontWeight.Bold)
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
                                        Spacer(Modifier.height(4.dp))
                                        Text(addr.formattedLine, style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                                        if (!addr.defaultAddress) {
                                            TextButton(onClick = { onSetDefault(addr) }, contentPadding = PaddingValues(0.dp)) {
                                                Text("Set as default", color = FoodPrimary, fontWeight = FontWeight.Bold)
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
        var fullAddr by remember { mutableStateOf("") }
        var landmark by remember { mutableStateOf("") }
        var city by remember { mutableStateOf("Bengaluru") }
        var pin by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Delivery Address") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Home", "Work", "Other").forEach { tag ->
                            FilterChip(selected = label == tag, onClick = { label = tag }, label = { Text(tag) })
                        }
                    }
                    OutlinedTextField(
                        value = fullAddr,
                        onValueChange = {
                            fullAddr = it
                            errorMsg = null
                        },
                        label = { Text("Street / Flat") },
                        modifier = Modifier.fillMaxWidth().testTag("addr_street_input")
                    )
                    OutlinedTextField(
                        value = landmark,
                        onValueChange = { landmark = it },
                        label = { Text("Landmark (optional)") },
                        modifier = Modifier.fillMaxWidth().testTag("addr_landmark_input")
                    )
                    OutlinedTextField(
                        value = city,
                        onValueChange = {
                            city = it
                            errorMsg = null
                        },
                        label = { Text("City") },
                        modifier = Modifier.fillMaxWidth().testTag("addr_city_input")
                    )
                    OutlinedTextField(
                        value = pin,
                        onValueChange = {
                            pin = it.filter { ch -> ch.isDigit() }.take(6)
                            errorMsg = null
                        },
                        label = { Text("Pincode") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("addr_pin_input")
                    )
                    if (!errorMsg.isNullOrBlank()) {
                        Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = accent.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when {
                            fullAddr.trim().length < 4 -> errorMsg = "Enter at least 4 characters for street / flat."
                            city.trim().length < 2 -> errorMsg = "Enter a valid city name."
                            pin.length < 4 -> errorMsg = "Enter a valid 4–6 digit pincode."
                            else -> {
                                onSaveAddress(null, label, fullAddr.trim(), landmark.trim(), city.trim(), pin, true)
                                showAddDialog = false
                            }
                        }
                    },
                    modifier = Modifier.testTag("add_address_dialog_save")
                ) { Text("Save", color = GroceryPrimary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun NotificationsScreen(
    notificationsState: UiState<List<AppNotification>>,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit,
    onRetry: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    val context = LocalContext.current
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

    Column(modifier = Modifier.fillMaxSize().background(accent.background)) {
        QuickiTopBar(title = "Notifications & Permissions", onBack = onBack)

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
                                    title = "Quicki Test Alert",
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
    Column(modifier = Modifier.fillMaxSize().background(accent.background)) {
        QuickiTopBar(title = title, onBack = onBack)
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
