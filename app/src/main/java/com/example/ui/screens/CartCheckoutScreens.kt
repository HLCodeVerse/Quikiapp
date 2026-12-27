package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.formatRupees
import com.example.core.safeEnum
import com.example.data.model.Address
import com.example.data.model.AppConfig
import com.example.data.model.StoreItem
import com.example.data.model.CartItem
import com.example.data.model.CartState
import com.example.data.model.Coupon
import com.example.data.model.OnlinePaymentCategory
import com.example.data.model.Order
import com.example.data.model.PaymentMethod
import com.example.data.remote.QuoteResult
import com.example.data.model.UiState
import com.example.data.model.Vertical
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.ui.components.BillSummary
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PrimaryButton
import com.example.ui.components.QuickiShowcaseImage
import com.example.ui.components.photoDrawableForKey
import com.example.ui.components.QtyStepper
import com.example.ui.components.QuickiShowcaseImage
import com.example.ui.components.QuickiTopBar
import com.example.ui.components.SecondaryButton
import com.example.ui.components.TopBar
import com.example.ui.components.VegIndicator
import com.example.ui.components.photoDrawableForKey
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.OfferGold
import com.example.ui.theme.OfferGoldText
import com.example.ui.theme.OfferGoldTint
import com.example.ui.theme.PriceTextStyle
import com.example.ui.theme.QuickiRadius
import com.example.ui.theme.QuickiSpacing
import kotlin.math.PI
import kotlin.math.sin

private fun cartThumbnailDrawable(line: CartItem, vertical: Vertical): Int = 0

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(
    cart: CartState,
    config: AppConfig,
    couponsState: UiState<List<Coupon>>,
    availableCoins: Long = 0L,
    onBack: () -> Unit,
    onIncrement: (String) -> Unit,
    onDecrement: (String) -> Unit,
    onApplyCoupon: (Coupon) -> Unit,
    onValidatePromoCode: ((String, () -> Unit) -> Unit)? = null,
    onRemoveCoupon: () -> Unit,
    onToggleRedeemCoins: () -> Unit = {},
    onClearCart: () -> Unit,
    onProceedCheckout: () -> Unit,
    onBrowseHome: () -> Unit,
    suggestions: List<com.example.data.model.StoreItem> = emptyList(),
    onAddSuggestion: ((com.example.data.model.StoreItem) -> Unit)? = null
) {
    val accent = LocalQuickiAccent.current
    var showClearConfirm by remember { mutableStateOf(false) }
    var showCouponSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        TopBar(
            title = "Your Cart",
            onBack = onBack,
            showBottomDivider = true,
            trailing = {
                if (!cart.empty) {
                    IconButton(
                        onClick = { showClearConfirm = true },
                        modifier = Modifier.testTag("cart_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Clear cart",
                            tint = accent.danger
                        )
                    }
                }
            }
        )

        if (cart.empty) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateView(
                    icon = Icons.Filled.ShoppingBag,
                    title = "Your cart is empty",
                    subtitle = "Add delicious dishes or fresh groceries from a store to get started.",
                    actionLabel = "Browse Menu",
                    onAction = onBrowseHome
                )
            }
            return@Column
        }

        val subtotal = cart.subtotal
        val delivery = cart.deliveryFee(config)
        val platform = cart.platformFee(config)
        val discount = cart.discount(config)
        val maxCoins = cart.maxRedeemableCoins(config, availableCoins)
        val coinDiscount = cart.coinDiscount(config, availableCoins)
        val grandTotal = cart.payableTotal(config, availableCoins)
        val coinsToEarn = cart.coinsToEarn(config, availableCoins)
        val coupons = (couponsState as? UiState.Success)?.data.orEmpty()

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 112.dp)
            ) {
                // Store header + delivery nudge
                item(key = "cart_store_header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = cart.storeName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = accent.textPrimary
                        )
                        val deliverySaved = if (delivery == 0) config.deliveryFee.toInt() else 0
                        val totalSaved = discount + deliverySaved
                        if (totalSaved > 0) {
                            Surface(
                                shape = RoundedCornerShape(QuickiRadius.input),
                                color = accent.success.copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "You're saving ${formatRupees(totalSaved)} on this order!",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = accent.success,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        } else if (delivery > 0) {
                            val remaining = (config.freeDeliveryAbove.toInt() - subtotal).coerceAtLeast(0)
                            Surface(
                                shape = RoundedCornerShape(QuickiRadius.input),
                                color = accent.tint,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Add ${formatRupees(remaining)} more for FREE delivery",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = accent.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = accent.divider)
                }

                // Divider-separated item rows with thumbnail, name, price, and QtyStepper
                items(cart.items.size) { index ->
                    val line = cart.items[index]
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(QuickiRadius.image),
                                color = accent.surfaceSoft,
                                modifier = Modifier.size(64.dp)
                            ) {
                                QuickiShowcaseImage(
                                    drawableRes = cartThumbnailDrawable(line, cart.vertical),
                                    contentDescription = line.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    VegIndicator(veg = line.veg, size = 12.dp)
                                    Text(
                                        text = line.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = accent.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (line.selectedAddOns.isNotEmpty()) {
                                    Text(
                                        text = line.selectedAddOns.joinToString(", "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = accent.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = formatRupees(line.lineTotal),
                                    style = PriceTextStyle,
                                    color = accent.textPrimary
                                )
                            }
                            QtyStepper(
                                quantity = line.quantity,
                                maxQuantity = line.maxStock,
                                onDecrement = { onDecrement(line.key) },
                                onIncrement = { onIncrement(line.key) },
                                testTagPrefix = "cart_${line.itemId}"
                            )
                        }
                        HorizontalDivider(
                            color = accent.divider,
                            modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal)
                        )
                    }
                }

                // Same-store cross-sell upsell strip from /v1/stores/:storeId/suggestions
                if (suggestions.isNotEmpty() && onAddSuggestion != null) {
                    item(key = "cart_suggestions_strip") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 6.dp)
                        ) {
                            Text(
                                text = "Complete your order",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent.textPrimary,
                                modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 6.dp)
                            )
                            androidx.compose.foundation.lazy.LazyRow(
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = QuickiSpacing.screenHorizontal),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(suggestions, key = { "sug_${it.id}" }) { sug ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, accent.divider),
                                        modifier = Modifier.width(156.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(82.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                            ) {
                                                QuickiShowcaseImage(
                                                    drawableRes = photoDrawableForKey(sug.imageKey) ?: 0,
                                                    imageUrl = sug.imageUrl,
                                                    contentDescription = sug.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Box(modifier = Modifier.padding(6.dp)) {
                                                    VegIndicator(veg = sug.veg, size = 12.dp)
                                                }
                                            }
                                            Text(
                                                text = sug.name,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = accent.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = formatRupees(sug.price),
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = accent.textPrimary
                                                )
                                                Surface(
                                                    onClick = { onAddSuggestion(sug) },
                                                    shape = RoundedCornerShape(QuickiRadius.pill),
                                                    color = accent.tint,
                                                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.35f))
                                                ) {
                                                    Text(
                                                        text = "+ Add",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = accent.primary,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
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

                // "Apply Coupon" row opening a bottom sheet
                item(key = "cart_coupon_row") {
                    Surface(
                        color = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 14.dp)
                            .clip(RoundedCornerShape(QuickiRadius.input))
                            .border(1.dp, if (cart.appliedCoupon != null) accent.primary else accent.divider, RoundedCornerShape(QuickiRadius.input))
                            .clickable { showCouponSheet = true }
                            .testTag("cart_apply_coupon_row")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                color = accent.tint,
                                shape = CircleShape,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.LocalOffer,
                                        contentDescription = null,
                                        tint = accent.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (cart.appliedCoupon != null) "${cart.appliedCoupon.code} Applied" else "Apply Coupon",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (cart.appliedCoupon != null) accent.primary else accent.textPrimary
                                )
                                Text(
                                    text = if (cart.appliedCoupon != null) {
                                        "Saving ${formatRupees(discount)} • Tap to change"
                                    } else if (coupons.isNotEmpty()) {
                                        "${coupons.size} offer${if (coupons.size > 1) "s" else ""} available"
                                    } else {
                                        "Check available savings"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = accent.textMuted
                                )
                            }
                            if (cart.appliedCoupon != null) {
                                TextButton(onClick = onRemoveCoupon) {
                                    Text("Remove", color = accent.danger, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Open coupons",
                                    tint = accent.textMuted
                                )
                            }
                        }
                    }
                }

                // Quicki Coins Wallet toggle
                item(key = "cart_coins_row") {
                    Surface(
                        color = if (cart.redeemCoins && coinDiscount > 0) OfferGoldTint else accent.surfaceSoft,
                        shape = RoundedCornerShape(QuickiRadius.input),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = QuickiSpacing.screenHorizontal)
                            .testTag("cart_coins_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Stars,
                                        contentDescription = null,
                                        tint = OfferGold,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Quiki Coins ($availableCoins available)",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = accent.textPrimary
                                        )
                                        Text(
                                            text = if (maxCoins > 0) "Use $maxCoins coins to save ${formatRupees(maxCoins)}" else "Earn +$coinsToEarn coins on this order",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = accent.textMuted
                                        )
                                    }
                                }
                                Switch(
                                    checked = cart.redeemCoins && maxCoins > 0,
                                    onCheckedChange = { onToggleRedeemCoins() },
                                    enabled = maxCoins > 0,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = OfferGold
                                    ),
                                    modifier = Modifier.testTag("cart_coins_switch")
                                )
                            }
                            if (maxCoins > 0) {
                                Text(
                                    text = "Plus earn +$coinsToEarn coins cashback on delivery",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = accent.success
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                }

                // Bill Summary
                item(key = "cart_bill_summary") {
                    BillSummary(
                        itemTotal = subtotal,
                        deliveryFee = delivery,
                        platformFee = platform,
                        grandTotal = grandTotal,
                        couponDiscount = discount,
                        coinDiscount = coinDiscount,
                        title = "Bill Details",
                        modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal)
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }

            // Pinned bottom button: "Proceed to Checkout →"
            Surface(
                color = Color.White,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 12.dp)
                ) {
                    PrimaryButton(
                        text = "Proceed to Checkout",
                        trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                        onClick = onProceedCheckout,
                        testTag = "cart_checkout_button"
                    )
                }
            }
        }
    }

    // Clear Cart Confirmation Dialog
    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = Color.White,
            title = {
                Text(
                    text = "Clear your cart?",
                    style = MaterialTheme.typography.titleLarge,
                    color = accent.textPrimary
                )
            },
            text = {
                Text(
                    text = "All items from ${cart.storeName} will be removed.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = accent.textMuted
                )
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Keep Items", color = accent.textMuted, fontWeight = FontWeight.SemiBold)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        onClearCart()
                    },
                    modifier = Modifier.testTag("confirm_clear_cart")
                ) {
                    Text("Clear Cart", color = accent.danger, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Coupons Bottom Sheet
    if (showCouponSheet) {
        val coupons = (couponsState as? UiState.Success)?.data.orEmpty()
        ModalBottomSheet(
            onDismissRequest = { showCouponSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = QuickiRadius.sheetTop, topEnd = QuickiRadius.sheetTop)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Available Coupons",
                    style = MaterialTheme.typography.titleLarge,
                    color = accent.textPrimary
                )
                if (onValidatePromoCode != null) {
                    var promoInput by remember { mutableStateOf("") }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = promoInput,
                            onValueChange = { promoInput = it.uppercase() },
                            placeholder = { Text("Enter promo code") },
                            singleLine = true,
                            shape = RoundedCornerShape(QuickiRadius.input),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accent.primary,
                                unfocusedBorderColor = accent.border
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cart_promo_input")
                        )
                        Button(
                            onClick = {
                                onValidatePromoCode(promoInput) {
                                    promoInput = ""
                                    showCouponSheet = false
                                }
                            },
                            enabled = promoInput.isNotBlank(),
                            shape = RoundedCornerShape(QuickiRadius.input),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent.primary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("cart_promo_apply")
                        ) {
                            Text("Apply", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (coupons.isEmpty()) {
                    Text(
                        text = if (onValidatePromoCode != null) "Enter a promo code above or check back soon for listed offers!" else "No coupons available right now. Check back soon!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = accent.textMuted,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    coupons.forEach { coupon ->
                        val isApplied = cart.appliedCoupon?.code == coupon.code
                        val eligible = coupon.computeDiscount(cart.subtotal, cart.vertical.name) > 0
                        Surface(
                            shape = RoundedCornerShape(QuickiRadius.card),
                            color = if (isApplied) accent.tint else accent.surfaceSoft,
                            border = BorderStroke(1.dp, if (isApplied) accent.primary else Color.Transparent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${coupon.code} • ${coupon.title}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isApplied) accent.primary else accent.textPrimary
                                    )
                                    Text(
                                        text = coupon.description ?: "Min order ${formatRupees(coupon.minOrder)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = accent.textMuted
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        if (isApplied) onRemoveCoupon() else onApplyCoupon(coupon)
                                        showCouponSheet = false
                                    },
                                    enabled = isApplied || eligible,
                                    modifier = Modifier.testTag("coupon_btn_${coupon.code}")
                                ) {
                                    Text(
                                        text = if (isApplied) "REMOVE" else if (eligible) "APPLY" else "LOCKED",
                                        color = when {
                                            isApplied -> accent.danger
                                            eligible -> accent.primary
                                            else -> accent.textMuted
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun BillRow(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: Color = Color(0xFF161616)
) {
    val accent = LocalQuickiAccent.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodyMedium,
            color = if (bold) accent.textPrimary else accent.textMuted
        )
        Text(
            text = value,
            style = if (bold) PriceTextStyle else MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    cart: CartState,
    config: AppConfig,
    addressesState: UiState<List<Address>>,
    defaultAddressText: String?,
    availableCoins: Long = 0L,
    walletBalance: Long = 0L,
    isPlacingOrder: Boolean,
    onBack: () -> Unit,
    onAddAddress: () -> Unit,
    onToggleRedeemCoins: () -> Unit = {},
    onPlaceOrder: (addressText: String, paymentMethod: PaymentMethod) -> Unit,
    serverQuote: QuoteResult? = null,
    quoteLoading: Boolean = false,
    quoteError: String? = null,
    onRefreshQuote: ((addressText: String, tipRupees: Int) -> Unit)? = null,
    onPlaceOrderWithTip: ((addressText: String, paymentMethod: PaymentMethod, tipRupees: Int) -> Unit)? = null,
    onEditAddressWithMap: ((Address?) -> Unit)? = null,
    onIncrementItem: ((String) -> Unit)? = null,
    onDecrementItem: ((String) -> Unit)? = null,
    onPlaceOrderWithOnlineCategory: ((addressText: String, paymentMethod: PaymentMethod, tipRupees: Int, onlineCategory: OnlinePaymentCategory?) -> Unit)? = null,
    suggestions: List<StoreItem> = emptyList(),
    onAddSuggestion: ((StoreItem) -> Unit)? = null
) {
    val accent = LocalQuickiAccent.current
    val addresses = (addressesState as? UiState.Success)?.data.orEmpty()
    var selectedAddr by remember(addresses, defaultAddressText) {
        mutableStateOf(
            addresses.firstOrNull { it.defaultAddress }?.formattedLine
                ?: addresses.firstOrNull()?.formattedLine
                ?: defaultAddressText.orEmpty()
        )
    }
    val selectedAddressObj = remember(addresses, selectedAddr) {
        addresses.firstOrNull { it.formattedLine == selectedAddr }
            ?: addresses.firstOrNull { it.defaultAddress }
            ?: addresses.firstOrNull()
    }
    val selectedAddrLabel = selectedAddressObj?.label ?: "Delivery"
    val missingDeliveryFields = remember(selectedAddressObj) {
        selectedAddressObj?.missingCheckoutFields
            ?: listOf("Receiver name", "Delivery address", "City", "6-digit PIN code", "Exact map pin")
    }
    val isDeliveryComplete = selectedAddressObj != null && selectedAddressObj.id.isNotBlank() && missingDeliveryFields.isEmpty()

    val speedOptions = remember {
        listOf(
            "ASAP" to "25–30 min",
            "Standard" to "35–45 min",
            "Later" to "Scheduled"
        )
    }
    var selectedSpeedIdx by remember { mutableStateOf(0) }
    val tipCap = config.maxTipRupees.toInt().coerceAtLeast(0)
    val tipOptions = remember(tipCap) {
        listOf(0, 10, 20, 30, 50).filter { it <= tipCap }.ifEmpty { listOf(0) }
    }
    var tipRupees by remember { mutableIntStateOf(0) }

    LaunchedEffect(selectedAddr, cart.items, cart.appliedCoupon?.code, cart.redeemCoins, tipRupees) {
        if (selectedAddr.isNotBlank() && !cart.empty) {
            onRefreshQuote?.invoke(selectedAddr, tipRupees)
        }
    }

    val maxCoins = cart.maxRedeemableCoins(config, availableCoins)
    val coinsBlockedByCoupon = cart.appliedCoupon?.stackableWithCoins == false
    val localSubtotal = cart.subtotal
    val localDiscount = cart.discount(config)
    val localCoinDiscount = cart.coinDiscount(config, availableCoins)
    val localDeliveryFee = cart.deliveryFee(config)
    val localPlatformFee = cart.platformFee(config)
    val localGrandTotal = cart.payableTotal(config, availableCoins) + tipRupees
    val localCoinsToEarn = cart.coinsToEarn(config, availableCoins)

    val validQuote = serverQuote?.takeIf { it.totalRupees > 0L || it.subtotalRupees > 0L }
    val itemTotal = validQuote?.subtotalRupees?.toInt() ?: localSubtotal
    val packingFee = 0
    val taxAmount = validQuote?.taxRupees?.toInt() ?: 0
    val deliveryFee = validQuote?.deliveryFeeRupees?.toInt() ?: localDeliveryFee
    val platformFee = validQuote?.platformFeeRupees?.toInt() ?: localPlatformFee
    val discount = validQuote?.discountRupees?.toInt() ?: localDiscount
    val coinDiscount = validQuote?.coinDiscountRupees?.toInt() ?: localCoinDiscount
    val effectiveTip = validQuote?.tipRupees?.toInt() ?: tipRupees
    val grandTotal = validQuote?.totalRupees?.toInt() ?: localGrandTotal
    val coinsToEarn = serverQuote?.coinEarnEstimate?.takeIf { it > 0L } ?: localCoinsToEarn
    val walletEnough = walletBalance >= grandTotal

    var paymentMethod by remember { mutableStateOf<PaymentMethod?>(null) }
    var onlineCategory by remember { mutableStateOf<OnlinePaymentCategory?>(null) }
    var highlightPaymentPrompt by remember { mutableStateOf(false) }
    var checkoutEntryReady by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(420L)
        checkoutEntryReady = true
    }
    var showAddressSheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val uiScope = rememberCoroutineScope()

    val cardBorder = Color(0xFFEBEDF0)
    val pageBg = Color(0xFFF6F7F9)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBg)
    ) {
        TopBar(title = "Checkout", onBack = onBack, showBottomDivider = true)

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = QuickiSpacing.screenHorizontal,
                    end = QuickiSpacing.screenHorizontal,
                    top = 14.dp,
                    bottom = 112.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Minimal Order Strip (Store + item count)
                if (cart.storeName.isNotBlank()) {
                    item(key = "checkout_store_strip") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Storefront,
                                contentDescription = null,
                                tint = accent.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = cart.storeName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${cart.itemCount} item${if (cart.itemCount == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = accent.textMuted
                            )
                        }
                    }
                }

                // 1a. Dynamic Delivery Fee Slab Nudge (Swiggy/Blinkit-style)
                run {
                    val nextTierText = when {
                        itemTotal < 500 -> "Add ₹${500 - itemTotal} more to lower delivery fee from ₹20 to ₹15!"
                        itemTotal < 800 -> "Add ₹${800 - itemTotal} more to lower delivery fee from ₹15 to ₹10!"
                        itemTotal < 20000 -> "Delivery fee locked at ₹10 • Free above ₹20,000"
                        else -> "FREE delivery unlocked on this order!"
                    }
                    val nudgeProgress = when {
                        itemTotal < 500 -> (itemTotal / 500f).coerceIn(0f, 1f)
                        itemTotal < 800 -> ((itemTotal - 500) / 300f).coerceIn(0f, 1f)
                        else -> 1f
                    }
                    item(key = "checkout_delivery_slab_nudge") {
                        Surface(
                            color = if (itemTotal >= 800) Color(0xFFECFDF5) else Color(0xFFFFF7ED),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (itemTotal >= 800) Color(0xFFA7F3D0) else Color(0xFFFED7AA)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = nextTierText,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (itemTotal >= 800) Color(0xFF065F46) else Color(0xFF9A3412)
                                )
                                LinearProgressIndicator(
                                    progress = { nudgeProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = if (itemTotal >= 800) Color(0xFF10B981) else Color(0xFFF97316),
                                    trackColor = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }

                // 1b. Editable Items & Quantity Card
                if (cart.items.isNotEmpty() && onIncrementItem != null && onDecrementItem != null) {
                    item(key = "checkout_items_card") {
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                cart.items.forEachIndexed { index, line ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        VegIndicator(veg = line.veg, size = 12.dp)
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = line.name,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = accent.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = formatRupees(line.lineTotal),
                                                style = PriceTextStyle,
                                                color = accent.textMuted
                                            )
                                        }
                                        QtyStepper(
                                            quantity = line.quantity,
                                            maxQuantity = line.maxStock,
                                            onDecrement = { onDecrementItem(line.key) },
                                            onIncrement = { onIncrementItem(line.key) },
                                            testTagPrefix = "checkout_"
                                        )
                                    }
                                    if (index < cart.items.lastIndex) {
                                        HorizontalDivider(
                                            color = accent.divider,
                                            modifier = Modifier.padding(horizontal = 14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Delivery Card (Receiver + Address + Exact Map Pin + inline Speed selector)
                item(key = "checkout_delivery_card") {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = if (!isDeliveryComplete) 1.25.dp else 1.dp,
                            color = if (!isDeliveryComplete) Color(0xFFF59E0B) else cardBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Address row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        when {
                                            !isDeliveryComplete && onEditAddressWithMap != null -> onEditAddressWithMap(selectedAddressObj)
                                            addresses.isEmpty() && selectedAddr.isBlank() -> onAddAddress()
                                            else -> showAddressSheet = true
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = if (isDeliveryComplete) accent.tint else Color(0xFFFFF4E5),
                                    shape = CircleShape,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isDeliveryComplete) Icons.Filled.LocationOn else Icons.Filled.WarningAmber,
                                            contentDescription = "Delivery address",
                                            tint = if (isDeliveryComplete) accent.primary else Color(0xFFD97706),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = if (selectedAddr.isBlank()) "Add delivery address" else "Deliver to $selectedAddrLabel",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = accent.textPrimary
                                    )
                                    if (!selectedAddressObj?.recipientName.isNullOrBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Person,
                                                contentDescription = null,
                                                tint = accent.primary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = buildString {
                                                    append(selectedAddressObj.recipientName)
                                                    if (selectedAddressObj.recipientPhone.isNotBlank()) {
                                                        append(" • +91 ${selectedAddressObj.recipientPhone}")
                                                    }
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = accent.textPrimary
                                            )
                                        }
                                    }
                                    Text(
                                        text = selectedAddr.ifBlank { "Tap to enter receiver name, address & pin on map" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = accent.textMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (selectedAddressObj?.hasValidCoordinates == true) {
                                        Text(
                                            text = String.format(
                                                java.util.Locale.US,
                                                "Map pin: %.5f, %.5f",
                                                selectedAddressObj.lat,
                                                selectedAddressObj.lng
                                            ),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                            color = accent.success
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        if (addresses.isEmpty() && selectedAddr.isBlank()) {
                                            if (onEditAddressWithMap != null) onEditAddressWithMap(null) else onAddAddress()
                                        } else {
                                            showAddressSheet = true
                                        }
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("checkout_change_address")
                                ) {
                                    Text(
                                        text = if (selectedAddr.isBlank()) "Add" else "Change",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = accent.primary
                                    )
                                }
                            }

                            if (!quoteError.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFFEF2F2),
                                    border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
                                        .testTag("checkout_unserviceable_banner")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.WarningAmber,
                                            contentDescription = null,
                                            tint = Color(0xFFDC2626),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Not deliverable to this address",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color(0xFF991B1B)
                                            )
                                            Text(
                                                text = quoteError,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFB91C1C)
                                            )
                                        }
                                        TextButton(
                                            onClick = { showAddressSheet = true },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Text(
                                                text = "Switch",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = Color(0xFFDC2626)
                                            )
                                        }
                                    }
                                }
                            }
                            if (!isDeliveryComplete) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFFFF4E5),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Complete delivery details before placing order",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color(0xFF92400E)
                                            )
                                            Text(
                                                text = "Missing: ${missingDeliveryFields.joinToString(", ")}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFB45309)
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                if (onEditAddressWithMap != null) onEditAddressWithMap(selectedAddressObj) else onAddAddress()
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("checkout_complete_details_btn")
                                        ) {
                                            Text(
                                                text = "Fill Now",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = accent.primary
                                            )
                                        }
                                    }
                                }
                            } else if (onEditAddressWithMap != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
                                        onClick = { onEditAddressWithMap(selectedAddressObj) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("checkout_edit_map_pin")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.LocationOn,
                                            contentDescription = null,
                                            tint = accent.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Edit Receiver / Map Pin",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = accent.primary
                                        )
                                    }
                                }
                            }

                        }
                    }
                }

                // 3. Categorized Payment Card (Pay Online: UPI / Cards / Netbanking + Wallet + Pay on Delivery)
                item(key = "checkout_payment_card") {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = if (highlightPaymentPrompt && paymentMethod == null) 1.75.dp else 1.dp,
                            color = if (highlightPaymentPrompt && paymentMethod == null) accent.primary else cardBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp, horizontal = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Choose payment method",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = accent.textPrimary
                                )
                                if (paymentMethod == null) {
                                    Surface(
                                        color = if (highlightPaymentPrompt) accent.primary.copy(alpha = 0.14f) else Color(0xFFFFF4E5),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = "Required",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (highlightPaymentPrompt) accent.primary else Color(0xFFB45309),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            // Category 1: PAY ONLINE (UPI / Credit & Debit Cards / Netbanking)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFFAFBFC),
                                border = BorderStroke(
                                    width = if (paymentMethod == PaymentMethod.RAZORPAY) 1.25.dp else 1.dp,
                                    color = if (paymentMethod == PaymentMethod.RAZORPAY) accent.primary.copy(alpha = 0.45f) else cardBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("payment_RAZORPAY")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "PAY ONLINE",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.6.sp
                                            ),
                                            color = accent.textMuted
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = accent.success.copy(alpha = 0.12f)
                                        ) {
                                            Text(
                                                text = "100% Secure",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = accent.success,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }

                                    OnlinePaymentCategory.entries.forEach { category ->
                                        val isSelected = paymentMethod == PaymentMethod.RAZORPAY &&
                                            (onlineCategory == category || (onlineCategory == null && category == OnlinePaymentCategory.UPI))
                                        val catIcon = when (category) {
                                            OnlinePaymentCategory.UPI -> Icons.Filled.QrCode2
                                            OnlinePaymentCategory.CARD -> Icons.Filled.CreditCard
                                            OnlinePaymentCategory.OTHER -> Icons.Filled.AccountBalance
                                        }
                                        val catTag = when (category) {
                                            OnlinePaymentCategory.UPI -> "payment_online_upi"
                                            OnlinePaymentCategory.CARD -> "payment_online_card"
                                            OnlinePaymentCategory.OTHER -> "payment_online_other"
                                        }
                                        Surface(
                                            onClick = {
                                                paymentMethod = PaymentMethod.RAZORPAY
                                                onlineCategory = category
                                                highlightPaymentPrompt = false
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSelected) accent.tint.copy(alpha = 0.85f) else Color.White,
                                            border = BorderStroke(
                                                width = if (isSelected) 1.3.dp else 1.dp,
                                                color = if (isSelected) accent.primary else cardBorder
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .testTag(catTag)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = if (isSelected) accent.primary.copy(alpha = 0.14f) else Color(0xFFF3F4F6),
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = catIcon,
                                                            contentDescription = category.label,
                                                            tint = if (isSelected) accent.primary else accent.textPrimary,
                                                            modifier = Modifier.size(19.dp)
                                                        )
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = category.label,
                                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                            color = accent.textPrimary
                                                        )
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = if (isSelected) accent.primary.copy(alpha = 0.12f) else Color(0xFFECFDF5)
                                                        ) {
                                                            Text(
                                                                text = category.badge,
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontSize = 10.sp
                                                                ),
                                                                color = if (isSelected) accent.primary else Color(0xFF047857),
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = category.subtitle,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = accent.textMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                RadioButton(
                                                    selected = isSelected,
                                                    onClick = {
                                                        paymentMethod = PaymentMethod.RAZORPAY
                                                        onlineCategory = category
                                                        highlightPaymentPrompt = false
                                                    },
                                                    colors = RadioButtonDefaults.colors(selectedColor = accent.primary)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Category 2: WALLET & PAY ON DELIVERY
                            Text(
                                text = "WALLET & PAY ON DELIVERY",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp
                                ),
                                color = accent.textMuted,
                                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                            )

                            listOf(
                                PaymentMethod.WALLET,
                                PaymentMethod.UPI_ON_DELIVERY,
                                PaymentMethod.CASH_ON_DELIVERY
                            ).forEach { method ->
                                val isSelected = paymentMethod == method
                                val isWallet = method == PaymentMethod.WALLET
                                val icon = when (method) {
                                    PaymentMethod.WALLET -> Icons.Filled.AccountBalanceWallet
                                    PaymentMethod.CASH_ON_DELIVERY -> Icons.Filled.Payments
                                    PaymentMethod.UPI_ON_DELIVERY -> Icons.Filled.QrCode2
                                    PaymentMethod.RAZORPAY -> Icons.Filled.CreditCard
                                }
                                val subtitle = when {
                                    isWallet && walletEnough -> "Balance ${formatRupees(walletBalance)} • Instant pay"
                                    isWallet -> "Balance ${formatRupees(walletBalance)} • Low balance"
                                    method == PaymentMethod.UPI_ON_DELIVERY -> "Scan rider QR at doorstep"
                                    else -> "Pay cash when delivered"
                                }
                                Surface(
                                    onClick = {
                                        paymentMethod = method
                                        onlineCategory = null
                                        highlightPaymentPrompt = false
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) accent.tint.copy(alpha = 0.7f) else pageBg,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.25.dp else 1.dp,
                                        color = if (isSelected) accent.primary else Color.Transparent
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("payment_${method.name}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (isSelected) accent.primary else accent.textMuted,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = method.label,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = accent.textPrimary
                                            )
                                            Text(
                                                text = subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isWallet && !walletEnough) accent.error else accent.textMuted
                                            )
                                        }
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = {
                                                paymentMethod = method
                                                onlineCategory = null
                                                highlightPaymentPrompt = false
                                            },
                                            colors = RadioButtonDefaults.colors(selectedColor = accent.primary)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Compact Savings Card (Coupon + optional Coins switch)
                item(key = "checkout_savings_card") {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = accent.tint,
                                    shape = CircleShape,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Percent,
                                            contentDescription = null,
                                            tint = accent.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (cart.appliedCoupon != null) {
                                            "${cart.appliedCoupon.code} applied"
                                        } else {
                                            "Coupons locked"
                                        },
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = accent.textPrimary
                                    )
                                    Text(
                                        text = if (cart.appliedCoupon != null) {
                                            "Saving ${formatRupees(discount)} on this order"
                                        } else {
                                            "Tap to pick an offer in cart"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (cart.appliedCoupon != null) accent.success else accent.textMuted
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Manage coupon",
                                    tint = accent.textMuted
                                )
                            }

                            if (maxCoins > 0 || coinsBlockedByCoupon) {
                                HorizontalDivider(
                                    color = cardBorder,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !coinsBlockedByCoupon) { onToggleRedeemCoins() }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        color = OfferGoldTint,
                                        shape = CircleShape,
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.Stars,
                                                contentDescription = null,
                                                tint = OfferGold,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (coinsBlockedByCoupon) {
                                                "Quiki Coins unavailable"
                                            } else {
                                                "Use $maxCoins Quiki Coins"
                                            },
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (coinsBlockedByCoupon) accent.textMuted else accent.textPrimary
                                        )
                                        Text(
                                            text = if (coinsBlockedByCoupon) {
                                                "Cannot be combined with ${cart.appliedCoupon?.code.orEmpty()}"
                                            } else {
                                                "Save ${formatRupees(maxCoins)} instantly"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (coinsBlockedByCoupon) accent.textMuted else OfferGoldText
                                        )
                                    }
                                    Switch(
                                        checked = !coinsBlockedByCoupon && cart.redeemCoins,
                                        enabled = !coinsBlockedByCoupon,
                                        onCheckedChange = { if (!coinsBlockedByCoupon) onToggleRedeemCoins() },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = OfferGold
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // 4b. Rider Tip Card
                if (tipOptions.size > 1) {
                    item(key = "checkout_tip_card") {
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Tip your delivery partner",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = accent.textPrimary
                                )
                                Text(
                                    text = "100% of your tip goes directly to the rider",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent.textMuted
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    tipOptions.forEach { amount ->
                                        val selected = tipRupees == amount
                                        Surface(
                                            onClick = { tipRupees = amount },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) accent.tint else pageBg,
                                            border = BorderStroke(
                                                width = if (selected) 1.25.dp else 1.dp,
                                                color = if (selected) accent.primary else cardBorder
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .testTag("checkout_tip_$amount")
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (amount == 0) "No tip" else "₹$amount",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = if (selected) accent.primary else accent.textPrimary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4b. Co-Purchase Recommendations ("Frequently Bought Together")
                if (suggestions.isNotEmpty() && onAddSuggestion != null) {
                    item(key = "checkout_suggestions_strip") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Frequently bought together",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent.textPrimary
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(suggestions, key = { "chk_sug_${it.id}" }) { sug ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, cardBorder),
                                        modifier = Modifier.width(156.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(82.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                            ) {
                                                QuickiShowcaseImage(
                                                    drawableRes = photoDrawableForKey(sug.imageKey) ?: 0,
                                                    imageUrl = sug.imageUrl,
                                                    contentDescription = sug.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Box(modifier = Modifier.padding(6.dp)) {
                                                    VegIndicator(veg = sug.veg, size = 12.dp)
                                                }
                                            }
                                            Text(
                                                text = sug.name,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = accent.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = formatRupees(sug.price),
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = accent.textPrimary
                                                )
                                                Surface(
                                                    onClick = { onAddSuggestion(sug) },
                                                    shape = RoundedCornerShape(QuickiRadius.pill),
                                                    color = accent.tint,
                                                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.35f))
                                                ) {
                                                    Text(
                                                        text = "+ Add",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = accent.primary,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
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

                // 5. Simple Bill Summary Card
                item(key = "checkout_bill_card") {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Bill summary",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = accent.textPrimary
                                )
                                if (quoteLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = accent.primary
                                    )
                                } else if (serverQuote != null) {
                                    Text(
                                        text = "Live quote",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = accent.success
                                    )
                                }
                            }
                            CheckoutBillRow("Item total", formatRupees(itemTotal), accent.textPrimary)
                            CheckoutBillRow(
                                label = "Delivery fee",
                                value = if (deliveryFee == 0) "FREE" else formatRupees(deliveryFee),
                                valueColor = if (deliveryFee == 0) accent.success else accent.textPrimary
                            )
                            CheckoutBillRow("Platform fee", formatRupees(platformFee), accent.textPrimary)
                            if (taxAmount > 0) {
                                CheckoutBillRow("Taxes & GST", formatRupees(taxAmount), accent.textPrimary)
                            }
                            if (effectiveTip > 0) {
                                CheckoutBillRow("Rider tip", formatRupees(effectiveTip), accent.textPrimary)
                            }
                            if (discount > 0) {
                                CheckoutBillRow("Coupon discount", "−${formatRupees(discount)}", accent.success)
                            }
                            if (coinDiscount > 0) {
                                CheckoutBillRow("Coins redeemed", "−${formatRupees(coinDiscount)}", accent.success)
                            }
                            HorizontalDivider(color = cardBorder)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Total to pay",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = accent.textPrimary
                                )
                                Text(
                                    text = formatRupees(grandTotal),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = accent.textPrimary
                                )
                            }
                            if (coinsToEarn > 0L) {
                                Surface(
                                    color = accent.success.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Bolt,
                                            contentDescription = null,
                                            tint = accent.success,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "You'll earn +$coinsToEarn Quiki Coins after delivery",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = accent.success
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Crisp Split Sticky Bottom Bar
            Surface(
                color = Color.White,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(modifier = Modifier.weight(0.9f)) {
                        Text(
                            text = formatRupees(grandTotal),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = accent.textPrimary
                        )
                        val selectedMethodCaption = when (paymentMethod) {
                            null -> "Select payment method"
                            PaymentMethod.RAZORPAY -> "Pay Online • ${onlineCategory?.label ?: "UPI"}"
                            else -> paymentMethod?.label ?: ""
                        }
                        Text(
                            text = selectedMethodCaption,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (paymentMethod == null) accent.primary else accent.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val chosenMethod = paymentMethod
                    val walletBlocked = chosenMethod == PaymentMethod.WALLET && !walletEnough
                    val deliveryBlocked = !quoteError.isNullOrBlank()
                    Box(modifier = Modifier.weight(1.35f)) {
                        PrimaryButton(
                            text = when {
                                !isDeliveryComplete -> "Complete Address"
                                deliveryBlocked -> "Not Deliverable"
                                chosenMethod == null -> "Choose Payment"
                                walletBlocked -> "Low Wallet Balance"
                                chosenMethod == PaymentMethod.RAZORPAY -> when (onlineCategory) {
                                    OnlinePaymentCategory.UPI -> "Pay ${formatRupees(grandTotal)} via UPI"
                                    OnlinePaymentCategory.CARD -> "Pay ${formatRupees(grandTotal)} via Card"
                                    else -> "Pay Online ${formatRupees(grandTotal)}"
                                }
                                chosenMethod == PaymentMethod.WALLET -> "Pay ${formatRupees(grandTotal)}"
                                else -> "Confirm Order"
                            },
                            enabled = !cart.empty && !walletBlocked && !deliveryBlocked && checkoutEntryReady && !quoteLoading,
                            loading = isPlacingOrder,
                            onClick = {
                                if (!checkoutEntryReady) return@PrimaryButton
                                if (!isDeliveryComplete) {
                                    if (onEditAddressWithMap != null) onEditAddressWithMap(selectedAddressObj)
                                    else onAddAddress()
                                } else if (chosenMethod == null) {
                                    highlightPaymentPrompt = true
                                    val paymentIndex = listState.layoutInfo.visibleItemsInfo
                                        .firstOrNull { it.key == "checkout_payment_card" }?.index
                                    uiScope.launch {
                                        if (paymentIndex != null) {
                                            listState.animateScrollToItem(paymentIndex)
                                        } else {
                                            val targetIdx = (if (cart.storeName.isNotBlank()) 1 else 0) +
                                                1 +
                                                (if (cart.items.isNotEmpty() && onIncrementItem != null && onDecrementItem != null) 1 else 0) +
                                                1
                                            listState.animateScrollToItem(targetIdx)
                                        }
                                    }
                                } else if (onPlaceOrderWithOnlineCategory != null) {
                                    onPlaceOrderWithOnlineCategory(selectedAddr, chosenMethod, tipRupees, onlineCategory)
                                } else if (onPlaceOrderWithTip != null) {
                                    onPlaceOrderWithTip(selectedAddr, chosenMethod, tipRupees)
                                } else {
                                    onPlaceOrder(selectedAddr, chosenMethod)
                                }
                            },
                            testTag = "place_order_button"
                        )
                    }
                }
            }
        }
    }

    // Bottom Sheet: Delivery Address Picker
    if (showAddressSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddressSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = QuickiRadius.sheetTop, topEnd = QuickiRadius.sheetTop)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Delivery address",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = accent.textPrimary
                )
                if (addresses.isEmpty()) {
                    Text(
                        text = "No saved addresses yet. Add your delivery address to continue.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = accent.textMuted
                    )
                } else {
                    addresses.forEach { addr ->
                        val isSel = selectedAddr == addr.formattedLine
                        Surface(
                            onClick = {
                                selectedAddr = addr.formattedLine
                                showAddressSheet = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSel) accent.tint else pageBg,
                            border = BorderStroke(1.dp, if (isSel) accent.primary else Color.Transparent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSel,
                                    onClick = {
                                        selectedAddr = addr.formattedLine
                                        showAddressSheet = false
                                    },
                                    colors = RadioButtonDefaults.colors(selectedColor = accent.primary)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(addr.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(addr.formattedLine, style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                                }
                            }
                        }
                    }
                }
                SecondaryButton(
                    text = "+ Add New Address",
                    onClick = {
                        showAddressSheet = false
                        onAddAddress()
                    },
                    testTag = "checkout_add_address"
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun CheckoutBillRow(
    label: String,
    value: String,
    valueColor: Color
) {
    val accent = LocalQuickiAccent.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = accent.textMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor
        )
    }
}

@Composable
fun OrderSuccessScreen(
    title: String,
    subtitle: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    onSecondary: () -> Unit,
    metaLines: List<Pair<String, String>> = emptyList(),
    order: Order? = null,
    secondaryLabel: String = "Back to Home",
    isLoadingOrder: Boolean = false
) {
    val accent = LocalQuickiAccent.current
    var popped by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { popped = true }
    val checkScale by animateFloatAsState(
        targetValue = if (popped) 1f else 0.55f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "success_check_pop"
    )

    val otpDigits = order?.deliveryOtp
        ?.trim()
        ?.takeIf { it.isNotBlank() && it != "0000" }
        .orEmpty()
    val orderNumber = order?.orderNo?.takeIf { it.isNotBlank() }
        ?: order?.id?.takeIf { it.isNotBlank() }?.take(10)?.uppercase()
    val paymentMethodObj = order?.paymentMethod?.takeIf { it.isNotBlank() }
        ?.let { safeEnum(it, PaymentMethod.CASH_ON_DELIVERY) }
    val paymentPaid = order?.paymentStatus.equals("PAID", ignoreCase = true) ||
        order?.paymentStatus.equals("CAPTURED", ignoreCase = true) ||
        order?.paymentStatus.equals("SUCCESS", ignoreCase = true)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF6F7F9))
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(10.dp))

            // Clean Hero Badge
            Box(contentAlignment = Alignment.Center) {
                Surface(
                    shape = CircleShape,
                    color = accent.success.copy(alpha = 0.14f),
                    modifier = Modifier
                        .size(92.dp)
                        .scale(checkScale)
                ) {}
                Surface(
                    shape = CircleShape,
                    color = accent.success,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .size(64.dp)
                        .scale(checkScale)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Confirmed",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!orderNumber.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accent.success.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = "ORDER #$orderNumber",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp
                            ),
                            color = accent.success,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = accent.textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (order != null && order.etaMinutes > 0L) {
                        "Est. arrival in ${order.etaMinutes} min • $subtitle"
                    } else {
                        subtitle
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = accent.textMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }

            // Dedicated Delivery OTP Card (real backend OTP only!)
            if (order != null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, if (otpDigits.isNotBlank()) accent.primary.copy(alpha = 0.28f) else Color(0xFFE5E7EB)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_success_otp_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Key,
                                contentDescription = "Delivery OTP",
                                tint = accent.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "DELIVERY HANDOVER OTP",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp
                                ),
                                color = accent.textPrimary
                            )
                        }
                        if (otpDigits.isNotBlank()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                otpDigits.forEach { ch ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = accent.tint,
                                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.35f)),
                                        modifier = Modifier.size(width = 44.dp, height = 50.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = ch.toString(),
                                                style = MaterialTheme.typography.headlineSmall.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = accent.primary
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = "Share this code with your delivery partner at doorstep",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent.textMuted,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isLoadingOrder) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = accent.primary
                                    )
                                }
                                Text(
                                    text = "Fetching your secure handover code from server...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = accent.textMuted
                                )
                            }
                        }
                    }
                }

                // Real Order Receipt Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_success_meta_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Storefront,
                                    contentDescription = null,
                                    tint = accent.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = order.storeName.ifBlank { "Order Summary" },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = accent.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (paymentPaid) accent.success.copy(alpha = 0.12f) else Color(0xFFFFF4E5)
                            ) {
                                Text(
                                    text = if (paymentPaid) "PAID" else order.paymentStatus.ifBlank { "PENDING" },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (paymentPaid) accent.success else Color(0xFFB45309),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (order.items.isNotEmpty()) {
                            HorizontalDivider(color = accent.divider)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                order.items.forEach { line ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "${line.quantity}× ${line.name}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            color = accent.textPrimary,
                                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = formatRupees((line.unitPrice + line.addOnTotal) * line.quantity),
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = accent.textPrimary
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = accent.divider)

                        if (paymentMethodObj != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Payment method", style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                                Text(paymentMethodObj.label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = accent.textPrimary)
                            }
                        }

                        if (order.addressText.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = accent.textMuted,
                                    modifier = Modifier.size(16.dp).padding(top = 1.dp)
                                )
                                Text(
                                    text = order.addressText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = accent.textMuted,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (order.total > 0L) {
                            HorizontalDivider(color = accent.divider)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (paymentPaid) "Total Paid" else "Amount Payable",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = accent.textPrimary
                                )
                                Text(
                                    text = formatRupees(order.total),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = accent.textPrimary
                                )
                            }
                        }
                    }
                }
            } else if (metaLines.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_success_meta_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        metaLines.forEach { (label, value) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = accent.textMuted
                                )
                                Text(
                                    text = value,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = accent.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pinned action footer
        Surface(
            color = Color.White,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PrimaryButton(
                    text = primaryLabel,
                    onClick = onPrimary,
                    testTag = "success_track_button"
                )
                SecondaryButton(
                    text = secondaryLabel,
                    onClick = onSecondary,
                    testTag = "success_order_more_button"
                )
            }
        }
    }
}
