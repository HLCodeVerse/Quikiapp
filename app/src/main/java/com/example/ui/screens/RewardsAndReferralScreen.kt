package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.buildReferralCode
import com.example.core.formatTimestampShort
import com.example.core.todayDateKey
import com.example.data.model.AppConfig
import com.example.data.model.CoinTransaction
import com.example.data.model.ReferralsSummaryDto
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ListLoadingSkeleton
import com.example.ui.components.TopBar
import com.example.ui.theme.DealAmber
import com.example.ui.theme.FoodDark
import com.example.ui.theme.FoodPrimary
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.GroceryTint
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.OfferGold
import com.example.ui.theme.OfferGoldText
import com.example.ui.theme.OfferGoldTint

@Composable
fun RewardsAndReferralScreen(
    profile: UserProfile?,
    transactionsState: UiState<List<CoinTransaction>>,
    onBack: () -> Unit,
    onClaimDailyCheckIn: () -> Unit,
    onApplyReferralCode: (String, () -> Unit) -> Unit,
    onShowMessage: (String) -> Unit,
    onRetry: () -> Unit,
    config: AppConfig = AppConfig(),
    referralsSummary: ReferralsSummaryDto? = null
) {
    val accent = LocalQuickiAccent.current
    val context = LocalContext.current
    val coins = profile?.coinsBalance ?: 0L
    val myCode = referralsSummary?.referralCode?.takeIf { it.isNotBlank() }
        ?: profile?.referralCode?.takeIf { it.isNotBlank() }
        ?: buildReferralCode(profile?.uid ?: "QUICKI")
    val claimedToday = profile?.lastCheckInDate == todayDateKey()
    var friendCodeInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(accent.background)
    ) {
        TopBar(
            title = "Offers & Rewards",
            onBack = onBack,
            showBottomDivider = true
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Gold Wallet Hero Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth().testTag("rewards_wallet_card")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF2B1A00), Color(0xFF5C3D00), OfferGold)
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "QUICKI COINS WALLET",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = OfferGoldTint
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Stars,
                                            contentDescription = null,
                                            tint = OfferGold,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Text(
                                            text = "$coins Coins",
                                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = Color.White
                                        )
                                    }
                                    Text(
                                        text = String.format(java.util.Locale.US, "1 Coin = ₹0.50 (Worth ₹%.2f) • Instant discount at checkout", coins * 0.5),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                }
                            }

                            Surface(
                                color = Color.Black.copy(alpha = 0.24f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Filled.Today, contentDescription = null, tint = OfferGold, modifier = Modifier.size(22.dp))
                                        Column {
                                            Text(
                                                text = if (claimedToday) "Today's check-in claimed" else "Daily Check-In Reward",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White
                                            )
                                            Text(
                                                text = "+20 Coins free every day",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.82f)
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = onClaimDailyCheckIn,
                                        enabled = !claimedToday,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (claimedToday) Color.White.copy(alpha = 0.2f) else OfferGold,
                                            contentColor = if (claimedToday) Color.White else OfferGoldText,
                                            disabledContainerColor = Color.White.copy(alpha = 0.2f),
                                            disabledContentColor = Color.White.copy(alpha = 0.85f)
                                        ),
                                        modifier = Modifier.testTag("rewards_checkin_button")
                                    ) {
                                        Text(
                                            text = if (claimedToday) "Claimed" else "+20 Claim",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Refer & Earn Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, accent.border),
                    elevation = CardDefaults.cardElevation(0.dp),
                    modifier = Modifier.fillMaxWidth().testTag("rewards_referral_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = GroceryTint,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = GroceryPrimary, modifier = Modifier.size(22.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Refer Friends & Earn", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                                Text(
                                    text = "Earn +20 Quiki Coins (₹10 value) per completed referral. Code resets after each single redeem.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = accent.textMuted
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = OfferGoldTint,
                            border = BorderStroke(1.dp, DealAmber.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Your Invite Code", style = MaterialTheme.typography.labelSmall, color = OfferGoldText.copy(alpha = 0.78f))
                                    Text(
                                        text = myCode,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = OfferGoldText
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("Quiki Referral Code", myCode))
                                            onShowMessage("Referral code $myCode copied!")
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, OfferGoldText.copy(alpha = 0.35f)),
                                        modifier = Modifier.testTag("rewards_copy_code")
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy code", tint = OfferGoldText, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Copy", color = OfferGoldText, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                    }
                                    Button(
                                        onClick = {
                                            val shareText = "Use my one-time Quiki invite code $myCode on food, groceries & home services!"
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, shareText)
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Share Quiki Invite"))
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = GroceryPrimary),
                                        modifier = Modifier.testTag("rewards_share_code")
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = "Share code", tint = Color.White, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Share", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                        }

                        val refCount = referralsSummary?.referralCount ?: profile?.referralCount ?: 0L
                        val refEarned = referralsSummary?.bonusEarnedCoins ?: (refCount * 20L)
                        Text(
                            text = "Invited friends: $refCount • Bonus earned: $refEarned Coins",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = GroceryPrimary
                        )

                        if (!referralsSummary?.referrals.isNullOrEmpty()) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Recent Referrals",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = accent.textPrimary
                                )
                                referralsSummary?.referrals.orEmpty().take(5).forEach { ref ->
                                    Surface(
                                        color = Color(0xFFF6F7F9),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = ref.friendName.ifBlank { "Invited Friend" },
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = ref.status.ifBlank { "COMPLETED" },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = accent.textMuted
                                                )
                                            }
                                            Text(
                                                text = "+${ref.rewardCoins} Coins",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = GroceryPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = accent.border)

                        if (!profile?.referredBy.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = GroceryTint,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = GroceryPrimary, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Applied invite code ${profile?.referredBy} (20 Coins bonus on first delivered order)",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = GroceryPrimary
                                    )
                                }
                            }
                        } else {
                            Text("Have a friend's referral code?", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = friendCodeInput,
                                    onValueChange = { friendCodeInput = it.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '-' }.take(20) },
                                    label = { Text("Enter invite code") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).testTag("rewards_redeem_input")
                                )
                                Button(
                                    onClick = {
                                        onApplyReferralCode(friendCodeInput) {
                                            friendCodeInput = ""
                                        }
                                    },
                                    enabled = friendCodeInput.trim().length >= 4,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = FoodPrimary),
                                    modifier = Modifier.height(54.dp).testTag("rewards_redeem_button")
                                ) {
                                    Text("Redeem", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // How to Earn Banner
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = FoodDark.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, FoodPrimary.copy(alpha = 0.18f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("How Quiki Coins Work", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = FoodPrimary)
                        Text("• Earn 1–2 Quiki Coins on every delivered order (each coin = ₹0.50).", style = MaterialTheme.typography.bodySmall, color = accent.textPrimary)
                        Text("• Refer a friend for +20 Quiki Coins (single-redeem code resets automatically after completion).", style = MaterialTheme.typography.bodySmall, color = accent.textPrimary)
                        Text("• Redeem coins right in Cart or Checkout for instant savings.", style = MaterialTheme.typography.bodySmall, color = accent.textPrimary)
                    }
                }
            }

            // Ledger Header
            item {
                Text("Coins Activity", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
            }

            when (transactionsState) {
                is UiState.Loading -> item { ListLoadingSkeleton(3) }
                is UiState.Error -> item { ErrorStateView(transactionsState.message, onRetry) }
                is UiState.Success -> {
                    if (transactionsState.data.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Filled.Stars,
                                title = "No coin activity yet",
                                subtitle = "Claim daily check-in, apply a referral code, or place an order to earn Quiki Coins."
                            )
                        }
                    } else {
                        items(transactionsState.data, key = { it.id }) { tx ->
                            val isCredit = tx.amount >= 0L
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                border = BorderStroke(1.dp, accent.border),
                                elevation = CardDefaults.cardElevation(0.dp)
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
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isCredit) OfferGoldTint else FoodPrimary.copy(alpha = 0.12f),
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Filled.Stars,
                                                    contentDescription = null,
                                                    tint = if (isCredit) OfferGoldText else FoodPrimary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Column {
                                            Text(
                                                text = tx.title,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${tx.type} • ${formatTimestampShort(tx.createdAt)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = accent.textMuted
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isCredit) "+${tx.amount}" else tx.amount.toString(),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (isCredit) GroceryPrimary else FoodPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
