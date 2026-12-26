package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.formatRupees
import com.example.core.formatTimestampShort
import com.example.data.model.AppConfig
import com.example.data.model.ConsentRecord
import com.example.data.model.NotificationPrefs
import com.example.data.model.PrivacyRequestDto
import com.example.data.model.RefundRecord
import com.example.data.model.SupportTicket
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PrimaryButton
import com.example.ui.components.TopBar
import com.example.ui.theme.FoodPrimary
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.LocalQuickiAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpAndSupportScreen(
    config: AppConfig,
    tickets: List<SupportTicket>,
    refunds: List<RefundRecord>,
    selectedTicket: SupportTicket?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onCreateTicket: (category: String, subject: String, description: String, orderId: String?, bookingId: String?, onCreated: () -> Unit) -> Unit,
    onOpenTicket: (String) -> Unit,
    onCloseTicketSheet: () -> Unit,
    onSendTicketMessage: (ticketId: String, message: String, onSent: () -> Unit) -> Unit,
    onUpdateTicketStatus: (ticketId: String, status: String) -> Unit,
    onRefreshRefund: ((String) -> Unit)? = null
) {
    val accent = LocalQuickiAccent.current
    val context = LocalContext.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var replyText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { onRefresh() }

    val faqs = remember(config) {
        listOf(
            "How do I cancel an order?" to "Food and grocery orders can be cancelled while status is Placed. Cancelling restores item stock immediately.",
            "What is the delivery OTP?" to "Every order and service booking generates a unique OTP. Share it with your rider or service pro at arrival.",
            "How do Quiki Coins & Referrals work?" to "Earn ${config.coinEarnPct}% Coins on orders, +25 Coins on bookings, +20 daily check-in, and +50 per referral. Redeem up to ₹${config.maxCoinRedeemPerOrder} per order.",
            "Payment methods & refunds" to "Quiki supports Wallet, COD, UPI on Delivery, and Pay Online (UPI, Cards & Netbanking). Refund requests appear below with live status."
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF6F7F9))
    ) {
        TopBar(
            title = "Help & Support",
            onBack = onBack,
            showBottomDivider = true,
            trailing = {
                TextButton(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("support_new_ticket_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Ticket", color = accent.primary, fontWeight = FontWeight.Bold)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Support contacts card
            item(key = "support_contact") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, accent.border),
                    elevation = CardDefaults.cardElevation(0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(shape = CircleShape, color = accent.tint, modifier = Modifier.size(40.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.SupportAgent, contentDescription = null, tint = accent.primary)
                                }
                            }
                            Column {
                                Text("24/7 Quiki Support", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("Get help with orders, bookings, or refunds", style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                            }
                        }
                        val phone = config.supportPhone?.takeIf { it.isNotBlank() }
                        val email = config.supportEmail?.takeIf { it.isNotBlank() }
                        if (phone != null || email != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (phone != null) {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).testTag("support_call_btn")
                                    ) {
                                        Icon(Icons.Filled.Call, contentDescription = "Call support", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Call", maxLines = 1)
                                    }
                                }
                                if (email != null) {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email")))
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).testTag("support_email_btn")
                                    ) {
                                        Icon(Icons.Filled.Email, contentDescription = "Email support", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Email", maxLines = 1)
                                    }
                                }
                            }
                        }
                        PrimaryButton(
                            text = "Raise a Support Ticket",
                            onClick = { showCreateDialog = true },
                            testTag = "support_raise_ticket_btn"
                        )
                    }
                }
            }

            // Support Tickets
            item(key = "tickets_header") {
                Text("Your Tickets (${tickets.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            }
            if (tickets.isEmpty()) {
                item(key = "tickets_empty") {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accent.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No support tickets yet. Tap 'Raise a Support Ticket' if you need help.",
                            style = MaterialTheme.typography.bodySmall,
                            color = accent.textMuted,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(tickets, key = { it.id }) { ticket ->
                    val statusColor = when (ticket.status.uppercase()) {
                        "RESOLVED", "CLOSED" -> GroceryPrimary
                        "IN_PROGRESS", "OPEN" -> FoodPrimary
                        else -> accent.textMuted
                    }
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, accent.border),
                        elevation = CardDefaults.cardElevation(0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenTicket(ticket.id) }
                            .testTag("support_ticket_${ticket.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ticket.subject.ifBlank { ticket.category.replace("_", " ") },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    color = statusColor.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = ticket.status.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = statusColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = ticket.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = accent.textMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${ticket.ticketNo ?: ticket.category.uppercase()} • ${formatTimestampShort(ticket.updatedAt ?: ticket.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent.textMuted
                            )
                        }
                    }
                }
            }

            // Refunds section
            item(key = "refunds_header") {
                Text("Refunds (${refunds.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            }
            if (refunds.isEmpty()) {
                item(key = "refunds_empty") {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accent.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No refund requests recorded.",
                            style = MaterialTheme.typography.bodySmall,
                            color = accent.textMuted,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(refunds, key = { it.id }) { ref ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, accent.border),
                        elevation = CardDefaults.cardElevation(0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = onRefreshRefund != null) { onRefreshRefund?.invoke(ref.id) }
                            .testTag("refund_card_${ref.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = accent.primary)
                                Column {
                                    Text(
                                        text = "${ref.entityType.replaceFirstChar { it.uppercase() }} Refund • ${formatRupees(ref.amount)}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = ref.reason?.takeIf { it.isNotBlank() } ?: "Status: ${ref.status}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = accent.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text(
                                text = ref.status.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (ref.status.equals("PROCESSED", true) || ref.status.equals("COMPLETED", true)) GroceryPrimary else FoodPrimary
                            )
                        }
                    }
                }
            }

            // FAQs
            item(key = "faq_header") {
                Text("Frequently Asked Questions", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            }
            items(faqs, key = { it.first }) { (heading, body) ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, accent.border),
                    elevation = CardDefaults.cardElevation(0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(heading, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Spacer(Modifier.height(4.dp))
                        Text(body, style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var category by remember { mutableStateOf("order_issue") }
        var subject by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        var refId by remember { mutableStateOf("") }
        val categories = listOf("order_issue" to "Order", "booking_issue" to "Booking", "payment" to "Payment", "general" to "General")
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New Support Ticket") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(categories) { (key, label) ->
                            FilterChip(
                                selected = category == key,
                                onClick = { category = key },
                                label = { Text(label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it.take(100) },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("ticket_subject_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it.take(500) },
                        label = { Text("Describe your issue") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("ticket_desc_input")
                    )
                    OutlinedTextField(
                        value = refId,
                        onValueChange = { refId = it.trim() },
                        label = { Text("Order/Booking ID (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val orderId = if (category == "order_issue" && refId.isNotBlank()) refId else null
                        val bookingId = if (category == "booking_issue" && refId.isNotBlank()) refId else null
                        onCreateTicket(category, subject.trim(), description.trim(), orderId, bookingId) {
                            showCreateDialog = false
                        }
                    },
                    enabled = subject.trim().length >= 3 && description.trim().length >= 5,
                    modifier = Modifier.testTag("ticket_submit_btn")
                ) {
                    Text("Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (selectedTicket != null) {
        val isClosed = selectedTicket.status.equals("CLOSED", true) || selectedTicket.status.equals("RESOLVED", true)
        ModalBottomSheet(
            onDismissRequest = onCloseTicketSheet,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(selectedTicket.subject, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(
                            text = "${selectedTicket.ticketNo ?: selectedTicket.id.take(8)} • ${selectedTicket.status.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent.textMuted
                        )
                    }
                    TextButton(
                        onClick = {
                            onUpdateTicketStatus(selectedTicket.id, if (isClosed) "OPEN" else "CLOSED")
                        },
                        modifier = Modifier.testTag("ticket_status_toggle_btn")
                    ) {
                        Text(if (isClosed) "Reopen" else "Close Ticket", color = if (isClosed) GroceryPrimary else accent.error)
                    }
                }
                HorizontalDivider(color = accent.border)
                if (selectedTicket.messages.isEmpty()) {
                    Text(selectedTicket.description, style = MaterialTheme.typography.bodyMedium, color = accent.textPrimary)
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().height(220.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(selectedTicket.messages, key = { it.id }) { msg ->
                            val isMine = msg.senderRole.equals("customer", true) || msg.senderRole.equals("user", true)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    color = if (isMine) accent.tint else Color(0xFFF3F4F6),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = if (isMine) "You" else (msg.senderName ?: "Support"),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = accent.textMuted
                                        )
                                        Text(msg.message, style = MaterialTheme.typography.bodySmall, color = accent.textPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
                if (!isClosed) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = replyText,
                            onValueChange = { replyText = it.take(400) },
                            placeholder = { Text("Write a reply...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("ticket_reply_input")
                        )
                        IconButton(
                            onClick = {
                                val text = replyText.trim()
                                if (text.isNotBlank()) {
                                    onSendTicketMessage(selectedTicket.id, text) { replyText = "" }
                                }
                            },
                            enabled = replyText.trim().isNotBlank(),
                            modifier = Modifier.testTag("ticket_reply_send_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send reply", tint = accent.primary)
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = { onUpdateTicketStatus(selectedTicket.id, "open") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("ticket_reopen_btn")
                    ) {
                        Text("Reopen Ticket", fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun PrivacyAndConsentScreen(
    profile: UserProfile?,
    consents: List<ConsentRecord>,
    privacyRequests: List<PrivacyRequestDto>,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onUpdateNotificationPrefs: (NotificationPrefs) -> Unit,
    onSetConsent: (purpose: String, granted: Boolean) -> Unit,
    onSubmitPrivacyRequest: (requestType: String, details: String, onSuccess: () -> Unit) -> Unit
) {
    val accent = LocalQuickiAccent.current
    var notifPrefs by remember(profile?.notificationPrefs) {
        mutableStateOf(profile?.notificationPrefs ?: NotificationPrefs())
    }
    var reqType by remember { mutableStateOf("ACCESS") }
    var reqDetails by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { onRefresh() }

    val consentPurposes = remember {
        listOf(
            "marketing_offers" to ("Promotional Offers" to "Receive personalized deals and coupon alerts"),
            "location_analytics" to ("Location Personalization" to "Improve store ETAs and nearby recommendations"),
            "service_communications" to ("Order & Safety SMS/Calls" to "Essential delivery OTP and partner coordination")
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF6F7F9))
    ) {
        TopBar(title = "Privacy & Notifications", onBack = onBack, showBottomDivider = true)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "notif_prefs_card") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, accent.border),
                    elevation = CardDefaults.cardElevation(0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Notification Preferences", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        PreferenceSwitchRow("Order & Booking Updates", "Live status and OTP alerts", notifPrefs.orderUpdates) {
                            notifPrefs = notifPrefs.copy(orderUpdates = it)
                            onUpdateNotificationPrefs(notifPrefs)
                        }
                        PreferenceSwitchRow("Promotions & Offers", "Discounts, coins & flash deals", notifPrefs.promotional) {
                            notifPrefs = notifPrefs.copy(promotional = it)
                            onUpdateNotificationPrefs(notifPrefs)
                        }
                        PreferenceSwitchRow("Push Notifications", "Mobile app push alerts", notifPrefs.push) {
                            notifPrefs = notifPrefs.copy(push = it)
                            onUpdateNotificationPrefs(notifPrefs)
                        }
                        PreferenceSwitchRow("SMS Alerts", "Fallback OTP and delivery SMS", notifPrefs.sms) {
                            notifPrefs = notifPrefs.copy(sms = it)
                            onUpdateNotificationPrefs(notifPrefs)
                        }
                    }
                }
            }

            item(key = "consents_card") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, accent.border),
                    elevation = CardDefaults.cardElevation(0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.PrivacyTip, contentDescription = null, tint = accent.primary)
                            Text("Data & DPDP Consents", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        }
                        consentPurposes.forEach { (purpose, labelPair) ->
                            val current = consents.firstOrNull { it.purpose == purpose }?.granted ?: (purpose == "service_communications")
                            PreferenceSwitchRow(labelPair.first, labelPair.second, current) { granted ->
                                onSetConsent(purpose, granted)
                            }
                        }
                    }
                }
            }

            item(key = "privacy_req_card") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, accent.border),
                    elevation = CardDefaults.cardElevation(0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Submit a Data Request", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("ACCESS" to "Export Data", "CORRECTION" to "Correction", "ERASURE" to "Delete Data").forEach { (key, label) ->
                                FilterChip(
                                    selected = reqType == key,
                                    onClick = { reqType = key },
                                    label = { Text(label) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = reqDetails,
                            onValueChange = { reqDetails = it.take(300) },
                            label = { Text("Request details") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("privacy_request_details_input")
                        )
                        PrimaryButton(
                            text = "Submit Request",
                            enabled = reqDetails.trim().length >= 5,
                            onClick = {
                                onSubmitPrivacyRequest(reqType, reqDetails.trim()) {
                                    reqDetails = ""
                                }
                            },
                            testTag = "privacy_request_submit_btn"
                        )
                    }
                }
            }

            if (privacyRequests.isNotEmpty()) {
                item(key = "privacy_req_history_title") {
                    Text("Submitted Requests", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                items(privacyRequests, key = { it.id }) { req ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, accent.border),
                        elevation = CardDefaults.cardElevation(0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(req.requestType.uppercase(), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                req.details?.takeIf { it.isNotBlank() }?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = accent.textMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                Text(formatTimestampShort(req.createdAt), style = MaterialTheme.typography.labelSmall, color = accent.textMuted)
                            }
                            Text(req.status.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accent.primary)
                        }
                    }
                }
            } else {
                item(key = "privacy_empty_hint") {
                    EmptyStateView(
                        icon = Icons.Filled.PrivacyTip,
                        title = "You control your data",
                        subtitle = "Manage notifications, DPDP consents, or request a data export anytime."
                    )
                }
            }
        }
    }
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val accent = LocalQuickiAccent.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = accent.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accent.primary
            )
        )
    }
}
