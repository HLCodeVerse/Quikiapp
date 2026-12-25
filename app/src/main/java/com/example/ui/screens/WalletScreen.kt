package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.core.formatRupees
import com.example.core.formatTimestampShort
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ListLoadingSkeleton
import com.example.ui.components.PrimaryButton
import com.example.ui.components.TopBar
import com.example.ui.theme.DangerRed
import com.example.ui.theme.FoodDark
import com.example.ui.theme.FoodPrimary
import com.example.ui.theme.FoodTint
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.QuickiRadius
import com.example.ui.theme.QuickiSpacing
import com.example.ui.theme.SuccessGreen

private enum class WalletTopUpMethod(val code: String, val title: String, val subtitle: String) {
    TEST_PAY("TEST_PAY", "Test Pay (Instant)", "Testing mode • Adds money immediately"),
    RAZORPAY("RAZORPAY", "Razorpay Online", "UPI, Cards & NetBanking")
}

@Composable
fun WalletScreen(
    profile: UserProfile?,
    transactionsState: UiState<List<WalletTransaction>>,
    isApiMode: Boolean = false,
    onBack: () -> Unit,
    onTopUpWallet: (amount: Long, paymentMethod: String, useRazorpay: Boolean, onDone: () -> Unit) -> Unit,
    onRetry: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    val balance = profile?.walletBalance ?: 0L
    val razorpayReady = remember(isApiMode) { isApiMode || BuildConfig.RAZORPAY_KEY_ID.isNotBlank() }
    var showAddMoneySheet by remember { mutableStateOf(false) }
    var presetAmount by remember { mutableStateOf("500") }

    val txList = (transactionsState as? UiState.Success)?.data.orEmpty()
    val totalAdded = remember(txList) { txList.filter { it.amount > 0L }.sumOf { it.amount } }
    val totalSpent = remember(txList) { txList.filter { it.amount < 0L }.sumOf { -it.amount } }

    Scaffold(
        containerColor = Color.White,
        topBar = {
            TopBar(
                title = "Quiki Wallet",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color.White),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Balance Hero Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 12.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(FoodPrimary, FoodDark)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.22f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Available Balance",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(QuickiRadius.pill)
                            ) {
                                Text(
                                    text = "1-Tap Pay",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = formatRupees(balance),
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 36.sp
                            ),
                            color = Color.White,
                            modifier = Modifier.testTag("wallet_balance_text")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = {
                                    presetAmount = "500"
                                    showAddMoneySheet = true
                                },
                                shape = RoundedCornerShape(QuickiRadius.pill),
                                color = Color.White,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("wallet_add_money_button")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        tint = FoodPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Add Money",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = FoodPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick Top-Up Chips
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Quick Top-Up",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent.textPrimary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(100, 250, 500, 1000, 2000)) { amt ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    presetAmount = amt.toString()
                                    showAddMoneySheet = true
                                },
                                label = {
                                    Text(
                                        text = "+₹$amt",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = FoodPrimary
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = FoodTint,
                                    labelColor = FoodPrimary
                                ),
                                border = BorderStroke(1.dp, FoodPrimary.copy(alpha = 0.25f)),
                                modifier = Modifier.testTag("wallet_quick_chip_$amt")
                            )
                        }
                    }
                }
            }

            // Summary Stats Strip
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WalletStatTile(
                        label = "Total Added",
                        value = formatRupees(totalAdded),
                        valueColor = SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                    WalletStatTile(
                        label = "Total Spent",
                        value = formatRupees(totalSpent),
                        valueColor = accent.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Why Quicki Wallet perks
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.surfaceSoft)
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Filled.FlashOn, contentDescription = null, tint = FoodPrimary, modifier = Modifier.size(16.dp))
                        Text("Zero failed payments", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = accent.textPrimary)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.surfaceSoft)
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                        Text("Saved in database", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = accent.textPrimary)
                    }
                }
            }

            // Transactions Section Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = QuickiSpacing.screenHorizontal, end = QuickiSpacing.screenHorizontal, top = 18.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Transaction History",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = accent.textPrimary
                    )
                    Text(
                        text = "${txList.size} entries",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent.textMuted
                    )
                }
            }

            when (transactionsState) {
                is UiState.Loading -> item { ListLoadingSkeleton(3) }
                is UiState.Error -> item { ErrorStateView(transactionsState.message, onRetry) }
                is UiState.Success -> {
                    if (transactionsState.data.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Filled.AccountBalanceWallet,
                                title = "No wallet transactions yet",
                                subtitle = "Add money to your Quiki Wallet for instant 1-tap checkout on Food, Grocery & Services.",
                                actionLabel = "Add ₹500 Now",
                                onAction = {
                                    presetAmount = "500"
                                    showAddMoneySheet = true
                                }
                            )
                        }
                    } else {
                        items(transactionsState.data, key = { it.id }) { tx ->
                            WalletTransactionRow(tx = tx)
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal),
                                color = accent.divider
                            )
                        }
                    }
                }
            }

            if (!isApiMode && !razorpayReady) {
                item {
                    Surface(
                        color = FoodTint,
                        shape = RoundedCornerShape(QuickiRadius.input),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 14.dp)
                    ) {
                        Text(
                            text = "Testing Mode: Live Razorpay key is not set in AI Studio Secrets yet. Use Test Pay to add wallet balance instantly and test full wallet checkout.",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent.textPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }

    if (showAddMoneySheet) {
        AddMoneyBottomSheet(
            initialAmount = presetAmount,
            isApiMode = isApiMode,
            razorpayReady = razorpayReady,
            onDismiss = { showAddMoneySheet = false },
            onConfirm = { amount, method ->
                val useRzp = method == WalletTopUpMethod.RAZORPAY && razorpayReady
                onTopUpWallet(amount, method.code, useRzp) {
                    showAddMoneySheet = false
                }
            }
        )
    }
}

@Composable
private fun WalletStatTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val accent = LocalQuickiAccent.current
    Surface(
        shape = RoundedCornerShape(QuickiRadius.card),
        color = Color.White,
        border = BorderStroke(1.dp, accent.divider),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent.textMuted
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = valueColor
            )
        }
    }
}

@Composable
private fun WalletTransactionRow(tx: WalletTransaction) {
    val accent = LocalQuickiAccent.current
    val isCredit = tx.amount >= 0L
    val tint = if (isCredit) SuccessGreen else DangerRed
    val bgTint = if (isCredit) Color(0xFFE7F6EC) else Color(0xFFFFECEC)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = bgTint,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isCredit) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                    contentDescription = if (isCredit) "Credit" else "Debit",
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tx.title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = accent.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val dateLabel = formatTimestampShort(tx.createdAt)
            Text(
                text = listOf(dateLabel, tx.paymentMethod.replace('_', ' ')).filter { it.isNotBlank() }.joinToString(" • "),
                style = MaterialTheme.typography.labelSmall,
                color = accent.textMuted
            )
        }
        Text(
            text = (if (isCredit) "+" else "-") + formatRupees(kotlin.math.abs(tx.amount)),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = tint
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddMoneyBottomSheet(
    initialAmount: String,
    isApiMode: Boolean,
    razorpayReady: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Long, WalletTopUpMethod) -> Unit
) {
    val accent = LocalQuickiAccent.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var amountText by remember { mutableStateOf(initialAmount) }
    var selectedMethod by remember(isApiMode, razorpayReady) {
        mutableStateOf(if (isApiMode || razorpayReady) WalletTopUpMethod.RAZORPAY else WalletTopUpMethod.TEST_PAY)
    }
    val parsedAmount = amountText.toLongOrNull() ?: 0L
    val isValid = parsedAmount in 10L..10_000L

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = QuickiRadius.sheetTop, topEnd = QuickiRadius.sheetTop)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Add Money to Quiki Wallet",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accent.textPrimary
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter(Char::isDigit).take(5) },
                label = { Text("Enter amount (₹10 – ₹10,000)") },
                prefix = { Text("₹ ", fontWeight = FontWeight.Bold) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(QuickiRadius.input),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FoodPrimary,
                    focusedLabelColor = FoodPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wallet_amount_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(100, 250, 500, 1000).forEach { amt ->
                    val selected = parsedAmount == amt.toLong()
                    FilterChip(
                        selected = selected,
                        onClick = { amountText = amt.toString() },
                        label = { Text("₹$amt", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FoodTint,
                            selectedLabelColor = FoodPrimary
                        )
                    )
                }
            }

            val methods = remember(isApiMode, razorpayReady) {
                when {
                    isApiMode -> listOf(WalletTopUpMethod.RAZORPAY)
                    razorpayReady -> WalletTopUpMethod.entries
                    else -> listOf(WalletTopUpMethod.TEST_PAY)
                }
            }
            Text(
                text = "Payment Source",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accent.textPrimary
            )
            methods.forEach { method ->
                val isSelected = selectedMethod == method
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            width = if (isSelected) 1.2.dp else 1.dp,
                            color = if (isSelected) FoodPrimary else accent.divider,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .background(if (isSelected) FoodTint else Color.White)
                        .clickable { selectedMethod = method }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = { selectedMethod = method },
                        colors = RadioButtonDefaults.colors(selectedColor = FoodPrimary)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(method.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = accent.textPrimary)
                        Text(method.subtitle, style = MaterialTheme.typography.labelSmall, color = accent.textMuted)
                    }
                    if (isSelected) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = FoodPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            PrimaryButton(
                text = if (isValid) "Add ${formatRupees(parsedAmount)}" else "Enter valid amount",
                enabled = isValid,
                onClick = { onConfirm(parsedAmount, selectedMethod) },
                testTag = "wallet_confirm_add_money_button"
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}
