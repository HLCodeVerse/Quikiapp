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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.formatRupees
import com.example.data.model.Address
import com.example.data.model.AppConfig
import com.example.data.model.CartState
import com.example.data.model.Coupon
import com.example.data.model.PaymentMethod
import com.example.data.model.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.QuantityStepper
import com.example.ui.components.QuickiTopBar
import com.example.ui.components.VegIndicator
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.GroceryTint
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.OfferGold
import com.example.ui.theme.OfferGoldText
import com.example.ui.theme.OfferGoldTint

@Composable
fun CartScreen(
    cart: CartState,
    config: AppConfig,
    couponsState: UiState<List<Coupon>>,
    availableCoins: Long = 50L,
    onBack: () -> Unit,
    onIncrement: (String) -> Unit,
    onDecrement: (String) -> Unit,
    onApplyCoupon: (Coupon) -> Unit,
    onRemoveCoupon: () -> Unit,
    onToggleRedeemCoins: () -> Unit = {},
    onClearCart: () -> Unit,
    onProceedCheckout: () -> Unit,
    onBrowseHome: () -> Unit
) {
    val accent = LocalQuickiAccent.current

    Column(modifier = Modifier.fillMaxSize().background(accent.background)) {
        QuickiTopBar(
            title = "Your Cart",
            subtitle = if (cart.empty) "Empty" else cart.storeName,
            onBack = onBack,
            trailing = {
                if (!cart.empty) {
                    IconButton(onClick = onClearCart) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Clear cart", tint = accent.error)
                    }
                }
            }
        )

        if (cart.empty) {
            EmptyStateView(
                icon = Icons.Filled.ShoppingBag,
                title = "Your cart is empty",
                subtitle = "Add delicious meals or everyday groceries from one store to checkout.",
                actionLabel = "Explore Quicki",
                onAction = onBrowseHome
            )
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

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Free delivery progress nudge or Swiggy savings celebration banner
                val deliverySaved = if (delivery == 0) config.deliveryFee.toInt() else 0
                val totalSaved = discount + deliverySaved
                if (totalSaved > 0) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = GroceryTint,
                            border = BorderStroke(1.dp, GroceryPrimary.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "You saved ${formatRupees(totalSaved)} on this order!",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = GroceryPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
                if (delivery > 0) {
                    item {
                        val remaining = (config.freeDeliveryAbove.toInt() - subtotal).coerceAtLeast(0)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accent.tint,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Add ${formatRupees(remaining)} more for FREE delivery!",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = accent.primary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                // Cart Items
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, accent.border),
                        elevation = CardDefaults.cardElevation(0.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(cart.storeName, style = MaterialTheme.typography.titleMedium)
                            Text("Single-store cart • Prices verified at checkout", style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                            Spacer(Modifier.height(10.dp))
                            cart.items.forEachIndexed { idx, line ->
                                if (idx > 0) HorizontalDivider(color = accent.border, modifier = Modifier.padding(vertical = 10.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    VegIndicator(veg = line.veg, size = 14.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(line.name, style = MaterialTheme.typography.titleSmall)
                                        if (line.selectedAddOns.isNotEmpty()) {
                                            Text(
                                                text = line.selectedAddOns.joinToString(", "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = accent.textMuted
                                            )
                                        }
                                        Text(
                                            text = formatRupees(line.lineTotal),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                    QuantityStepper(
                                        quantity = line.quantity,
                                        maxStock = line.maxStock,
                                        onAdd = { onIncrement(line.key) },
                                        onRemove = { onDecrement(line.key) },
                                        testTagPrefix = "cart_${line.itemId}"
                                    )
                                }
                            }
                        }
                    }
                }

                // Coupons Section
                if (coupons.isNotEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, accent.border),
                            elevation = CardDefaults.cardElevation(0.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = accent.offer, modifier = Modifier.size(18.dp))
                                    Text("Apply Coupon", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                }
                                coupons.forEach { coupon ->
                                    val isApplied = cart.appliedCoupon?.code == coupon.code
                                    val eligible = coupon.computeDiscount(subtotal, cart.vertical.name) > 0
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isApplied) accent.tint else accent.background,
                                        border = BorderStroke(1.dp, if (isApplied) accent.primary else accent.border),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    "${coupon.code} • ${coupon.title}",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = if (isApplied) accent.primary else accent.textPrimary
                                                )
                                                Text(
                                                    coupon.description ?: "Min order ${formatRupees(coupon.minOrder)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = accent.textMuted
                                                )
                                            }
                                            TextButton(
                                                onClick = { if (isApplied) onRemoveCoupon() else onApplyCoupon(coupon) },
                                                enabled = isApplied || eligible,
                                                modifier = Modifier.testTag("coupon_btn_${coupon.code}")
                                            ) {
                                                Text(
                                                    text = if (isApplied) "REMOVE" else if (eligible) "APPLY" else "LOCKED",
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Quicki Coins Wallet Redemption Card
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = if (cart.redeemCoins && coinDiscount > 0) OfferGoldTint else Color.White),
                        border = BorderStroke(1.dp, if (cart.redeemCoins && coinDiscount > 0) OfferGold else accent.border),
                        elevation = CardDefaults.cardElevation(0.dp),
                        modifier = Modifier.fillMaxWidth().testTag("cart_coins_card")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.Stars, contentDescription = null, tint = OfferGold, modifier = Modifier.size(20.dp))
                                    Column {
                                        Text(
                                            text = "Quicki Coins Wallet ($availableCoins available)",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = accent.textPrimary
                                        )
                                        Text(
                                            text = if (maxCoins > 0) "Redeem $maxCoins Coins to save ${formatRupees(maxCoins)}" else "Need more coins or eligible total",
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
                            Surface(color = GroceryTint, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = "You will earn +$coinsToEarn Quicki Coins cashback on this order!",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = GroceryPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                // Bill Breakup
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, accent.border),
                        elevation = CardDefaults.cardElevation(0.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Bill Details", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            BillRow("Item Total", formatRupees(subtotal))
                            BillRow(
                                label = "Delivery Fee",
                                value = if (delivery == 0) "FREE" else formatRupees(delivery),
                                valueColor = if (delivery == 0) Color(0xFF0B7A43) else accent.textPrimary
                            )
                            BillRow("Platform Fee", formatRupees(platform))
                            if (discount > 0) {
                                BillRow(
                                    label = "Coupon (${cart.appliedCoupon?.code.orEmpty()})",
                                    value = "-${formatRupees(discount)}",
                                    valueColor = Color(0xFF0B7A43)
                                )
                            }
                            if (coinDiscount > 0) {
                                BillRow(
                                    label = "Quicki Coins ($coinDiscount Coins)",
                                    value = "-${formatRupees(coinDiscount)}",
                                    valueColor = OfferGoldText
                                )
                            }
                            HorizontalDivider(color = accent.border)
                            BillRow("To Pay", formatRupees(grandTotal), bold = true)
                        }
                    }
                }
            }

            Surface(
                color = Color.White,
                shadowElevation = 8.dp,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column {
                        Text(formatRupees(grandTotal), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                        Text("Total payable", style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                    }
                    Button(
                        onClick = onProceedCheckout,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                        modifier = Modifier.weight(1f).height(52.dp).testTag("cart_checkout_button")
                    ) {
                        Text("Proceed to Checkout", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

@Composable
fun BillRow(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: Color = Color(0xFF1C1C28)
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodyMedium,
            color = if (bold) Color(0xFF1C1C28) else Color(0xFF6B6B7B)
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = valueColor
        )
    }
}

@Composable
fun CheckoutScreen(
    cart: CartState,
    config: AppConfig,
    addressesState: UiState<List<Address>>,
    defaultAddressText: String?,
    availableCoins: Long = 50L,
    isPlacingOrder: Boolean,
    onBack: () -> Unit,
    onAddAddress: () -> Unit,
    onToggleRedeemCoins: () -> Unit = {},
    onPlaceOrder: (addressText: String, paymentMethod: PaymentMethod) -> Unit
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
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH_ON_DELIVERY) }
    val coinDiscount = cart.coinDiscount(config, availableCoins)
    val maxCoins = cart.maxRedeemableCoins(config, availableCoins)
    val grandTotal = cart.payableTotal(config, availableCoins)
    val coinsToEarn = cart.coinsToEarn(config, availableCoins)

    Column(modifier = Modifier.fillMaxSize().background(accent.background)) {
        QuickiTopBar(title = "Checkout", subtitle = cart.storeName, onBack = onBack)

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Delivery Address
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, accent.border),
                        elevation = CardDefaults.cardElevation(0.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                                    Text("Delivery Address", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                }
                                TextButton(onClick = onAddAddress) { Text("+ Add New") }
                            }
                            if (addresses.isEmpty() && selectedAddr.isBlank()) {
                                OutlinedButton(
                                    onClick = onAddAddress,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Add a delivery address")
                                }
                            } else {
                                if (addresses.isNotEmpty()) {
                                    addresses.forEach { addr ->
                                        val isSel = selectedAddr == addr.formattedLine
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSel) accent.tint else accent.background,
                                            border = BorderStroke(1.dp, if (isSel) accent.primary else accent.border),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { selectedAddr = addr.formattedLine }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                RadioButton(
                                                    selected = isSel,
                                                    onClick = { selectedAddr = addr.formattedLine },
                                                    colors = RadioButtonDefaults.colors(selectedColor = accent.primary)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(addr.label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                                    Text(addr.formattedLine, style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Text(selectedAddr, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }

                // Payment Method (Cash or UPI on Delivery)
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, accent.border),
                        elevation = CardDefaults.cardElevation(0.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                                Text("Payment Method", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            }
                            PaymentMethod.entries.forEach { method ->
                                val isSel = paymentMethod == method
                                val icon = when (method) {
                                    PaymentMethod.CASH_ON_DELIVERY -> Icons.Filled.Payments
                                    PaymentMethod.UPI_ON_DELIVERY -> Icons.Filled.QrCode2
                                    PaymentMethod.RAZORPAY -> Icons.Filled.CreditCard
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSel) accent.tint else accent.background,
                                    border = BorderStroke(1.dp, if (isSel) accent.primary else accent.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { paymentMethod = method }
                                        .testTag("payment_${method.name}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (isSel) accent.primary else accent.textMuted
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(method.label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                            Text(method.subtitle, style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                                        }
                                        RadioButton(
                                            selected = isSel,
                                            onClick = { paymentMethod = method },
                                            colors = RadioButtonDefaults.colors(selectedColor = accent.primary)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Order Summary
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, accent.border),
                        elevation = CardDefaults.cardElevation(0.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Order Summary (${cart.itemCount} items)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            if (maxCoins > 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Redeem $maxCoins Quicki Coins", style = MaterialTheme.typography.bodyMedium, color = OfferGoldText)
                                    Switch(
                                        checked = cart.redeemCoins,
                                        onCheckedChange = { onToggleRedeemCoins() },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = OfferGold)
                                    )
                                }
                            }
                            BillRow("Item Subtotal", formatRupees(cart.subtotal))
                            BillRow("Delivery Fee", if (cart.deliveryFee(config) == 0) "FREE" else formatRupees(cart.deliveryFee(config)))
                            BillRow("Platform Fee", formatRupees(cart.platformFee(config)))
                            val d = cart.discount(config)
                            if (d > 0) BillRow("Discount", "-${formatRupees(d)}", valueColor = Color(0xFF0B7A43))
                            if (coinDiscount > 0) BillRow("Quicki Coins ($coinDiscount Coins)", "-${formatRupees(coinDiscount)}", valueColor = OfferGoldText)
                            HorizontalDivider(color = accent.border)
                            BillRow(
                                label = if (paymentMethod == PaymentMethod.RAZORPAY) "Pay Online Total" else "Payable on Delivery",
                                value = formatRupees(grandTotal),
                                bold = true
                            )
                            Text(
                                text = "Earn +$coinsToEarn Quicki Coins cashback on completion",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = GroceryPrimary
                            )
                        }
                    }
                }
            }

            Surface(
                color = Color.White,
                shadowElevation = 8.dp,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            ) {
                Button(
                    onClick = { onPlaceOrder(selectedAddr, paymentMethod) },
                    enabled = !isPlacingOrder && selectedAddr.isNotBlank() && !cart.empty,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(54.dp)
                        .testTag("place_order_button")
                ) {
                    if (isPlacingOrder) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Confirming price & stock...")
                    } else {
                        Text(
                            text = if (paymentMethod == PaymentMethod.RAZORPAY) {
                                "Pay ${formatRupees(grandTotal)} via Razorpay"
                            } else {
                                "Place Order • ${formatRupees(grandTotal)}"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OrderSuccessScreen(
    title: String,
    subtitle: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    onSecondary: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(accent.background)
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.size(96.dp),
            shape = CircleShape,
            color = Color(0xFFEAF7F0)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.CheckCircle, contentDescription = "Success", tint = Color(0xFF0B7A43), modifier = Modifier.size(56.dp))
            }
        }
        Spacer(Modifier.height(22.dp))
        Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = accent.textMuted, textAlign = TextAlign.Center)
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onPrimary,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("success_track_button")
        ) {
            Text(primaryLabel, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        }
        Spacer(Modifier.height(10.dp))
        TextButton(onClick = onSecondary) {
            Text("Back to Home", color = accent.textMuted)
        }
    }
}
