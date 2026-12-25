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
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Edit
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

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    config: AppConfig,
    unreadNotifications: Int,
    isSeeding: Boolean,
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
    onSeedDemo: () -> Unit,
    onDeleteAccount: () -> Unit,
    onLogout: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }

    val coins = profile?.coinsBalance ?: 50L
    val currentCode = BuildConfig.VERSION_CODE.toLong()
    val hasUpdate = config.latestVersionCode > currentCode

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentPadding = PaddingValues(bottom = 110.dp)
    ) {
        // Centered IMAGE 2 Profile Header with top-right settings icon
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 18.dp, start = 16.dp, end = 8.dp)
            ) {
                IconButton(
                    onClick = { showEditDialog = true },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("profile_edit_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Edit profile settings",
                        tint = accent.textPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accent.tint,
                        border = BorderStroke(3.dp, Color.White),
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(88.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = (profile?.name?.firstOrNull() ?: 'Q').uppercase(),
                                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = accent.primary
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = profile?.name?.ifBlank { "Quiki Customer" } ?: "Quiki Customer",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = accent.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    val contactLine = listOfNotNull(
                        profile?.phone?.takeIf { it.isNotBlank() }?.let { "+91 $it" },
                        profile?.email?.takeIf { it.isNotBlank() }
                    ).firstOrNull() ?: "Quiki Member"
                    Text(
                        text = contactLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = accent.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            HorizontalDivider(color = accent.divider)
        }

        // Flat divider-separated IMAGE 2 menu rows
        item {
            ProfileFlatRow(
                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                title = "My Orders",
                onClick = onOpenOrders,
                modifier = Modifier.testTag("profile_quick_orders")
            )
            ProfileFlatRow(
                icon = Icons.Filled.LocationOn,
                title = "Addresses",
                onClick = onOpenAddresses,
                modifier = Modifier.testTag("profile_quick_addresses")
            )
            ProfileFlatRow(
                icon = Icons.Filled.AccountBalanceWallet,
                title = "Quiki Wallet",
                badgeText = formatRupees(profile?.walletBalance ?: 0L),
                badgeBg = FoodTint,
                badgeColor = FoodPrimary,
                onClick = onOpenWallet,
                modifier = Modifier.testTag("profile_wallet_row")
            )
            ProfileFlatRow(
                icon = Icons.Filled.Stars,
                title = "Offers & Rewards",
                badgeText = "$coins pts",
                badgeBg = OfferGoldTint,
                badgeColor = OfferGoldText,
                onClick = onOpenRewards,
                modifier = Modifier.testTag("profile_rewards_row")
            )
            ProfileFlatRow(
                icon = Icons.Filled.LocalOffer,
                title = "Deals & Coupons",
                onClick = onOpenDeals
            )
            ProfileFlatRow(
                icon = Icons.Filled.Favorite,
                title = "Favourites",
                badgeText = ((profile?.favoriteStoreIds?.size ?: 0) + (profile?.favoriteItemKeys?.size ?: 0))
                    .takeIf { it > 0 }?.toString(),
                onClick = onOpenFavorites,
                modifier = Modifier.testTag("profile_quick_favs")
            )
            ProfileFlatRow(
                icon = Icons.Filled.Notifications,
                title = "Notifications",
                badgeText = unreadNotifications.takeIf { it > 0 }?.let { "$it new" },
                badgeBg = accent.tint,
                badgeColor = accent.primary,
                onClick = onOpenNotifications
            )
            ProfileFlatRow(
                icon = Icons.AutoMirrored.Filled.HelpOutline,
                title = "Help & Support",
                onClick = onOpenHelp
            )
            ProfileFlatRow(
                icon = Icons.Filled.PrivacyTip,
                title = "About Quiki & Privacy",
                onClick = onOpenPrivacy
            )
            ProfileFlatRow(
                icon = Icons.Filled.SystemUpdate,
                title = stringResource(R.string.app_version_title),
                badgeText = if (hasUpdate) "Update v${config.latestVersionName}" else "v${BuildConfig.VERSION_NAME}",
                badgeBg = if (hasUpdate) accent.tint else accent.surfaceSoft,
                badgeColor = if (hasUpdate) accent.primary else accent.textMuted,
                onClick = onOpenUpdate,
                modifier = Modifier.testTag("profile_update_row")
            )
            ProfileFlatRow(
                icon = Icons.AutoMirrored.Filled.Logout,
                title = "Log Out",
                tintColor = accent.danger,
                showChevron = false,
                onClick = onLogout,
                modifier = Modifier.testTag("logout_button")
            )
        }

        // Cloud Sync / Demo Mode compact footer strips
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(QuickiRadius.image),
                    color = GroceryTint,
                    modifier = Modifier.fillMaxWidth().testTag("profile_mobile_verified_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isCloudAccount) Icons.Filled.CloudDone else Icons.Filled.VerifiedUser,
                            contentDescription = "Account status",
                            tint = GroceryPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isCloudAccount) "Cloud Synced" else "Mobile Account Verified",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = GroceryPrimary
                            )
                            Text(
                                text = when {
                                    isCloudAccount && profile?.phone?.isNotBlank() == true ->
                                        "+91 ${profile.phone} · Synced with your Quiki account"
                                    isCloudAccount ->
                                        "Your orders & addresses are synced with your Quiki account"
                                    profile?.phone?.isNotBlank() == true ->
                                        "+91 ${profile.phone} · Saved on this device"
                                    else ->
                                        "Your orders & addresses are saved on this device"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = accent.textMuted
                            )
                        }
                    }
                }

                if (config.demoMode) {
                    Surface(
                        shape = RoundedCornerShape(QuickiRadius.image),
                        color = accent.surfaceSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = GroceryPrimary, modifier = Modifier.size(18.dp))
                                Text("Demo Catalog Ready", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = accent.textPrimary)
                            }
                            Button(
                                onClick = onSeedDemo,
                                enabled = !isSeeding,
                                shape = RoundedCornerShape(QuickiRadius.pill),
                                colors = ButtonDefaults.buttonColors(containerColor = GroceryPrimary),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("profile_seed_demo_button")
                            ) {
                                if (isSeeding) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), color = Color.White, strokeWidth = 2.dp)
                                } else {
                                    Text("Seed", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                    }
                }

                TextButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.fillMaxWidth().testTag("delete_account_button")
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = accent.textMuted, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete Account & Data", style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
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
            text = { Text("This permanently deletes your profile, saved addresses, orders, bookings, reviews, and notifications from Quiki.") },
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
private fun ProfileFlatRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    badgeBg: Color? = null,
    badgeColor: Color? = null,
    tintColor: Color? = null,
    showChevron: Boolean = true
) {
    val accent = LocalQuickiAccent.current
    val fg = tintColor ?: accent.textPrimary
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tintColor ?: accent.textPrimary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = fg,
                modifier = Modifier.weight(1f)
            )
            if (!badgeText.isNullOrBlank()) {
                Surface(
                    color = badgeBg ?: accent.surfaceSoft,
                    shape = RoundedCornerShape(QuickiRadius.pill)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeColor ?: accent.textMuted,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
            }
            if (showChevron) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = accent.textMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        HorizontalDivider(
            color = accent.divider,
            modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal)
        )
    }
}

@Composable
fun AddressesScreen(
    addressesState: UiState<List<Address>>,
    onBack: () -> Unit,
    onSaveAddress: (String?, String, String, String, String, String, String, Boolean, Double?, Double?) -> Unit,
    onSetDefault: (Address) -> Unit,
    onDeleteAddress: (String) -> Unit,
    onRetry: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    var showAddDialog by remember { mutableStateOf(false) }
    var showMapPicker by remember { mutableStateOf(false) }
    var editingAddressId by remember { mutableStateOf<String?>(null) }
    var mapPickerInitialText by remember { mutableStateOf<String?>(null) }
    var mapPickerShowRoute by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        TopBar(
            title = "Addresses",
            onBack = onBack,
            showBottomDivider = true,
            trailing = {
                IconButton(
                    onClick = {
                        editingAddressId = null
                        mapPickerInitialText = null
                        mapPickerShowRoute = false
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
                            subtitle = "Pin your home or work location on the live map with driving route & ETA.",
                            actionLabel = "Choose on Map",
                            onAction = {
                                editingAddressId = null
                                mapPickerInitialText = null
                                mapPickerShowRoute = false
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
                                        editingAddressId = null
                                        mapPickerInitialText = null
                                        mapPickerShowRoute = false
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
                                        Spacer(Modifier.height(4.dp))
                                        Text(addr.formattedLine, style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            if (!addr.defaultAddress) {
                                                TextButton(onClick = { onSetDefault(addr) }, contentPadding = PaddingValues(0.dp)) {
                                                    Text("Set as default", color = FoodPrimary, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                            TextButton(
                                                onClick = {
                                                    editingAddressId = addr.id
                                                    mapPickerInitialText = addr.formattedLine
                                                    mapPickerShowRoute = false
                                                    showMapPicker = true
                                                },
                                                contentPadding = PaddingValues(0.dp)
                                            ) {
                                                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = accent.primary, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Pin on Map", color = accent.primary, fontWeight = FontWeight.Bold)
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
        var city by remember { mutableStateOf("") }
        var state by remember { mutableStateOf("") }
        var pin by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Delivery Address") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            showAddDialog = false
                            editingAddressId = null
                            mapPickerInitialText = null
                            mapPickerShowRoute = false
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
                        label = { Text("Pincode (6 digits)") },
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
                            label = { Text("City / Town") },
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
                    onClick = {
                        val pinErr = com.example.core.validateCityForPin(city, pin)
                        val resolvedState = state.trim().ifBlank {
                            com.example.core.inferStateFromCityOrPin(city, pin)
                        }
                        when {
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
                                    null
                                )
                                showAddDialog = false
                            }
                        }
                    },
                    modifier = Modifier.testTag("add_address_dialog_save")
                ) { Text("Save", color = accent.primary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }

    if (showMapPicker) {
        val currentDefault = mapPickerInitialText
            ?: (addressesState as? UiState.Success)?.data
                ?.firstOrNull { it.defaultAddress }?.formattedLine
        com.example.ui.components.LocationPickerSheet(
            initialAddressText = currentDefault,
            initialShowRoute = mapPickerShowRoute,
            onDismiss = {
                showMapPicker = false
                editingAddressId = null
                mapPickerShowRoute = false
            },
            onConfirmLocation = { picked ->
                onSaveAddress(
                    editingAddressId,
                    picked.label,
                    picked.streetLine,
                    picked.landmark,
                    picked.city,
                    picked.state,
                    picked.pincode,
                    true,
                    picked.latitude,
                    picked.longitude
                )
                showMapPicker = false
                editingAddressId = null
                mapPickerShowRoute = false
            }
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

    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        TopBar(title = "Notifications", onBack = onBack, showBottomDivider = true)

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
