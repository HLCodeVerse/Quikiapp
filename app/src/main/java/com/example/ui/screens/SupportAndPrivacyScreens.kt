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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import com.example.ui.theme.QuickiRadius
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import kotlinx.coroutines.delay
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.example.data.model.Order
import com.example.data.model.Booking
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
    onRefreshRefund: ((String) -> Unit)? = null,
    orders: List<Order> = emptyList(),
    bookings: List<Booking> = emptyList(),
    autoOpenLiveChat: Boolean = false
) {
    val accent = LocalQuickiAccent.current
    val context = LocalContext.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var replyText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { onRefresh() }
    LaunchedEffect(autoOpenLiveChat, tickets.size) {
        if (autoOpenLiveChat && selectedTicket == null) {
            val active = tickets.firstOrNull { !it.status.equals("closed", ignoreCase = true) && !it.status.equals("resolved", ignoreCase = true) }
            if (active != null) onOpenTicket(active.id)
            else showCreateDialog = true
        }
    }

    val faqs = remember(config) {
        listOf(
            "Can I cancel an order or booking?" to "Only home-service bookings can be cancelled directly from the app. Food and grocery orders cannot be cancelled once placed — raise a live support ticket for help.",
            "What is the delivery OTP?" to "Every order and service booking generates a unique OTP. Share it with your rider or service pro at arrival.",
            "How do Quiki Coins & Referrals work?" to "Earn 1–2 Quiki Coins per delivered order (each coin is worth ₹0.50). Referral bonus is +20 Coins (coins only) using a single-redeem code that resets automatically after completion.",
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
                        val activeChat = remember(tickets) {
                            tickets.firstOrNull {
                                !it.status.equals("closed", ignoreCase = true) &&
                                    !it.status.equals("resolved", ignoreCase = true)
                            }
                        }
                        PrimaryButton(
                            text = if (activeChat != null) "Resume Live Chat with Executive" else "Chat Live with Executive",
                            onClick = {
                                if (activeChat != null) onOpenTicket(activeChat.id)
                                else showCreateDialog = true
                            },
                            testTag = "support_live_chat_btn"
                        )
                        androidx.compose.material3.OutlinedButton(
                            onClick = { showCreateDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("support_raise_ticket_btn")
                        ) {
                            Text("Raise a New Ticket", fontWeight = FontWeight.Bold)
                        }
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
        var category by remember { mutableStateOf("order") }
        var subject by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        var refId by remember { mutableStateOf("") }
        val categories = listOf(
            "order" to "Order",
            "booking" to "Booking",
            "payment" to "Payment",
            "refund" to "Refund",
            "delivery" to "Delivery",
            "food_safety" to "Safety",
            "other" to "Other"
        )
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
                    val isBookingCat = category == "booking"
                    val isOrderCat = category in setOf("order", "delivery", "food_safety", "payment", "refund")
                    if (isOrderCat && orders.isNotEmpty()) {
                        Text("Select order to chat about", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accent.textMuted)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(orders.take(8), key = { "sup_ord_${it.id}" }) { ord ->
                                val label = ord.orderNo?.takeIf { it.isNotBlank() } ?: ord.storeName.ifBlank { ord.id.take(8) }
                                FilterChip(
                                    selected = refId == ord.id,
                                    onClick = { refId = if (refId == ord.id) "" else ord.id },
                                    label = { Text(label, maxLines = 1) }
                                )
                            }
                        }
                    } else if (isBookingCat && bookings.isNotEmpty()) {
                        Text("Select booking to chat about", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accent.textMuted)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(bookings.take(8), key = { "sup_bk_${it.id}" }) { bk ->
                                val label = bk.serviceTypeLabel.ifBlank { bk.providerName.ifBlank { bk.id.take(8) } }
                                FilterChip(
                                    selected = refId == bk.id,
                                    onClick = { refId = if (refId == bk.id) "" else bk.id },
                                    label = { Text(label, maxLines = 1) }
                                )
                            }
                        }
                    }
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
                        val orderId = if (category in setOf("order", "delivery", "food_safety") && refId.isNotBlank()) refId else null
                        val bookingId = if (category == "booking" && refId.isNotBlank()) refId else null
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
        val chatListState = rememberLazyListState()
        // Live support executive chat polling while ticket sheet is open
        LaunchedEffect(selectedTicket.id, isClosed) {
            if (!isClosed) {
                while (true) {
                    delay(4_000L)
                    onOpenTicket(selectedTicket.id)
                }
            }
        }
        LaunchedEffect(selectedTicket.messages.size) {
            if (selectedTicket.messages.isNotEmpty()) {
                chatListState.animateScrollToItem(selectedTicket.messages.lastIndex)
            }
        }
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
                            text = "${selectedTicket.ticketNo ?: selectedTicket.id.take(8)} • ${selectedTicket.status.uppercase()}" + (if (!isClosed) " • Live Chat" else ""),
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
                        state = chatListState,
                        modifier = Modifier.fillMaxWidth().height(260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(selectedTicket.messages, key = { it.id }, contentType = { "ticket_msg" }) { msg ->
                            val isMine = msg.senderRole.equals("customer", true) || msg.senderRole.equals("user", true)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    color = if (isMine) accent.tint else Color(0xFFEFF6FF),
                                    border = if (isMine) null else BorderStroke(1.dp, Color(0xFFBFDBFE)),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = if (isMine) "You" else (msg.senderName ?: "Support Executive"),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isMine) accent.textMuted else Color(0xFF1D4ED8)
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


/**
 * Dedicated full-screen Live Chat with Support Executive window.
 * Connects directly to GET /v1/tickets/:id and POST /v1/tickets/:id/messages with live 3s polling.
 */
@Composable
fun LiveSupportChatScreen(
    ticket: SupportTicket?,
    onBack: () -> Unit,
    onRefreshTicket: (String) -> Unit,
    onSendMessage: (ticketId: String, message: String, onSent: () -> Unit) -> Unit,
    onToggleStatus: (ticketId: String, nextStatus: String) -> Unit
) {
    val accent = LocalQuickiAccent.current
    var draft by remember { mutableStateOf("") }
    val chatListState = rememberLazyListState()
    val isClosed = ticket?.status?.equals("CLOSED", true) == true || ticket?.status?.equals("RESOLVED", true) == true

    LaunchedEffect(ticket?.id, isClosed) {
        val tid = ticket?.id ?: return@LaunchedEffect
        if (!isClosed) {
            while (true) {
                delay(3_000L)
                onRefreshTicket(tid)
            }
        }
    }
    LaunchedEffect(ticket?.messages?.size) {
        val count = ticket?.messages?.size ?: 0
        if (count > 0) {
            chatListState.animateScrollToItem(count - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF6F7FB))
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Live Executive Chat Header
        Surface(
            color = Color.White,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = accent.textPrimary)
                }
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF10B981).copy(alpha = 0.14f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.SupportAgent, contentDescription = null, tint = Color(0xFF059669), modifier = Modifier.size(22.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Support Executive",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = accent.textPrimary
                        )
                        if (!isClosed) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981))
                            )
                        }
                    }
                    Text(
                        text = ticket?.subject?.ifBlank { "Live Support Chat" } ?: "Connecting to executive...",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (ticket != null) {
                    TextButton(onClick = { onToggleStatus(ticket.id, if (isClosed) "OPEN" else "CLOSED") }) {
                        Text(
                            text = if (isClosed) "Reopen" else "End Chat",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isClosed) accent.primary else accent.danger
                        )
                    }
                }
            }
        }

        if (ticket == null) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Loading live chat...", style = MaterialTheme.typography.bodyMedium, color = accent.textMuted)
            }
        } else {
            LazyColumn(
                state = chatListState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "chat_intro") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFE0F2FE),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Ticket #${ticket.ticketNo ?: ticket.id.take(8)} • ${ticket.category.uppercase()} • Live Support",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color(0xFF0369A1),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                items(ticket.messages, key = { it.id }) { msg ->
                    val isMine = msg.senderRole.equals("customer", true) || msg.senderRole.equals("user", true)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (isMine) accent.primary else Color.White,
                            border = if (isMine) null else BorderStroke(1.dp, accent.border),
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (isMine) 16.dp else 4.dp,
                                bottomEnd = if (isMine) 4.dp else 16.dp
                            ),
                            modifier = Modifier.widthIn(max = 285.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                if (!isMine) {
                                    Text(
                                        text = "Support Executive",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF059669)
                                    )
                                    Spacer(Modifier.height(2.dp))
                                }
                                Text(
                                    text = msg.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isMine) Color.White else accent.textPrimary
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = formatTimestampShort(msg.createdAt),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (isMine) Color.White.copy(alpha = 0.78f) else accent.textMuted
                                )
                            }
                        }
                    }
                }
            }

            if (!isClosed) {
                val quickReplies = listOf("Where is my order?", "Refund status?", "Item issue")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(quickReplies) { qr ->
                        Surface(
                            onClick = { onSendMessage(ticket.id, qr) {} },
                            shape = RoundedCornerShape(QuickiRadius.pill),
                            color = Color.White,
                            border = BorderStroke(1.dp, accent.border)
                        ) {
                            Text(
                                text = qr,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = accent.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Surface(
                    color = Color.White,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            placeholder = { Text("Type a message to executive...") },
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val text = draft.trim()
                                if (text.isNotEmpty()) {
                                    onSendMessage(ticket.id, text) { draft = "" }
                                }
                            },
                            enabled = draft.isNotBlank(),
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                        }
                    }
                }
            } else {
                Surface(color = Color(0xFFFFF4E5), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "This chat is closed. Tap Reopen above to continue.",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF92400E),
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }
    }
}
