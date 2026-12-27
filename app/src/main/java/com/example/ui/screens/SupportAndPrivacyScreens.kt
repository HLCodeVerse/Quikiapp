package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.DisposableEffect
import java.util.Locale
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
import androidx.compose.foundation.layout.statusBarsPadding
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
    onCreateTicket: (category: String, subject: String, description: String, orderId: String?, bookingId: String?, onCreated: (String) -> Unit) -> Unit,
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
    var startingAiChat by remember { mutableStateOf(false) }
    val activeChat = remember(tickets) {
        tickets.firstOrNull {
            !it.status.equals("closed", ignoreCase = true) &&
                !it.status.equals("resolved", ignoreCase = true)
        }
    }
    fun startOrOpenAiChat() {
        if (activeChat != null) {
            onOpenTicket(activeChat.id)
        } else if (!startingAiChat) {
            startingAiChat = true
            onCreateTicket(
                "other",
                "Quiki AI Live Support",
                "Started live AI support chat",
                null,
                null
            ) { tid ->
                startingAiChat = false
                onOpenTicket(tid)
            }
        }
    }

    LaunchedEffect(Unit) { onRefresh() }
    LaunchedEffect(autoOpenLiveChat, tickets.size) {
        if (autoOpenLiveChat && selectedTicket == null) {
            startOrOpenAiChat()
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
                        PrimaryButton(
                            text = when {
                                startingAiChat -> "Opening Quiki AI Chat..."
                                activeChat != null -> "Resume Quiki AI / Live Chat"
                                else -> "Chat with Quiki AI"
                            },
                            onClick = { startOrOpenAiChat() },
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
                                val label = (ord.orderNo ?: ord.id.take(8))?.takeIf { it.isNotBlank() } ?: ord.storeName.ifBlank { ord.id.take(8) }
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
                        onCreateTicket(category, subject.trim(), description.trim(), orderId, bookingId) { newTicketId ->
                            showCreateDialog = false
                            onOpenTicket(newTicketId)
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
 * Minimal, redesigned Live Chat with Quiki AI Support (English & Odia) + Executive handoff.
 */
@Composable
fun LiveSupportChatScreen(
    ticket: SupportTicket?,
    recentOrders: List<Order> = emptyList(),
    isAiTyping: Boolean = false,
    onBack: () -> Unit,
    onRefreshTicket: (String) -> Unit,
    onSendMessage: (ticketId: String, message: String, language: String, onSent: () -> Unit) -> Unit,
    onEscalateToExecutive: (ticketId: String, reason: String?) -> Unit = { _, _ -> },
    onToggleStatus: (ticketId: String, nextStatus: String) -> Unit
) {
    val accent = LocalQuickiAccent.current
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }
    var selectedLang by remember(ticket?.id) { mutableStateOf("english") }
    var langPicked by remember(ticket?.id) { mutableStateOf(false) }
    var selectedOrderId by remember(ticket?.id) { mutableStateOf(ticket?.orderId) }
    var autoSpeak by remember { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }
    val chatListState = rememberLazyListState()
    val isOdia = selectedLang == "odia"
    val isClosed = ticket?.status?.equals("CLOSED", true) == true || ticket?.status?.equals("RESOLVED", true) == true
    val isExecutiveMode = ticket?.status?.equals("ESCALATED", true) == true

    val tts = remember(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale("en", "IN")
                ttsReady = true
            }
        }
        engine
    }
    LaunchedEffect(selectedLang, ttsReady) {
        if (ttsReady) {
            runCatching { tts.language = if (isOdia) Locale("or", "IN") else Locale("en", "IN") }
        }
    }
    DisposableEffect(tts) {
        onDispose { runCatching { tts.stop(); tts.shutdown() } }
    }
    fun speakText(text: String) {
        if (ttsReady && text.isNotBlank()) {
            val clean = text.replace("**", "").replace("*", "").replace("_", "")
            tts.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "quiki_msg_${System.currentTimeMillis()}")
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim()
            if (!spoken.isNullOrBlank()) {
                draft = if (draft.isBlank()) spoken else "${draft.trim()} $spoken"
            }
        }
    }

    var lastSpokenMsgId by remember(ticket?.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(ticket?.messages?.size, autoSpeak) {
        val msgs = ticket?.messages.orEmpty()
        if (msgs.isNotEmpty()) {
            chatListState.animateScrollToItem(msgs.size - 1)
            val last = msgs.last()
            val isMine = last.senderRole.equals("customer", true) || last.senderRole.equals("user", true)
            if (autoSpeak && !isMine && last.id != lastSpokenMsgId) {
                lastSpokenMsgId = last.id
                speakText(last.message)
            }
        }
    }

    LaunchedEffect(ticket?.id, isClosed) {
        val tid = ticket?.id ?: return@LaunchedEffect
        if (!isClosed) {
            while (true) {
                delay(3_000L)
                onRefreshTicket(tid)
            }
        }
    }

    fun sendWithContext(rawText: String, clearDraft: Boolean = false) {
        val tid = ticket?.id ?: return
        val clean = rawText.trim()
        if (clean.isBlank()) return
        langPicked = true
        val pickedOrder = recentOrders.firstOrNull { it.id == selectedOrderId }
        val payload = if (pickedOrder != null && ticket.orderId == null && !clean.contains(pickedOrder.orderNo ?: pickedOrder.id.take(8), ignoreCase = true)) {
            "[Order #${pickedOrder.orderNo ?: pickedOrder.id.take(8)} • ${pickedOrder.storeName}] $clean"
        } else {
            clean
        }
        onSendMessage(tid, payload, selectedLang) { if (clearDraft) draft = "" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Surface(
            color = Color.White,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = accent.textPrimary)
                }
                Surface(
                    shape = CircleShape,
                    color = if (isExecutiveMode) Color(0xFFECFDF5) else Color(0xFFEEF2FF),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isExecutiveMode) Icons.Filled.SupportAgent else Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = if (isExecutiveMode) Color(0xFF059669) else Color(0xFF4F46E5),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = if (isExecutiveMode) "Support Executive" else "Quiki AI",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent.textPrimary,
                            maxLines = 1
                        )
                        if (!isClosed) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (isExecutiveMode) Color(0xFF10B981) else Color(0xFF6366F1))
                            )
                        }
                    }
                    Text(
                        text = when {
                            isAiTyping -> if (isOdia) "ଲେଖୁଛନ୍ତି..." else "Typing..."
                            isExecutiveMode -> if (isOdia) "ଲାଇଭ୍ ଏଜେଣ୍ଟ" else "Live Agent"
                            else -> if (isOdia) "ଓଡ଼ିଆ • ତ୍ୱରିତ ସହାୟତା" else "English • Instant Help"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = accent.textMuted,
                        maxLines = 1
                    )
                }
                Surface(
                    onClick = {
                        selectedLang = if (isOdia) "english" else "odia"
                        langPicked = true
                    },
                    shape = RoundedCornerShape(QuickiRadius.pill),
                    color = Color(0xFFF1F5F9),
                    border = BorderStroke(1.dp, accent.border)
                ) {
                    Text(
                        text = if (isOdia) "ଓଡ଼ିଆ" else "EN",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent.textPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                IconButton(onClick = { autoSpeak = !autoSpeak; if (!autoSpeak) tts.stop() }, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = if (autoSpeak) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                        contentDescription = "Voice reply",
                        tint = if (autoSpeak) accent.primary else accent.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (ticket != null && !isClosed && !isExecutiveMode) {
                    Surface(
                        onClick = { onEscalateToExecutive(ticket.id, "Customer requested human executive") },
                        shape = RoundedCornerShape(QuickiRadius.pill),
                        color = Color(0xFFECFDF5),
                        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "Executive",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF047857),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                } else if (ticket != null) {
                    TextButton(onClick = { onToggleStatus(ticket.id, if (isClosed) "OPEN" else "CLOSED") }) {
                        Text(
                            text = if (isClosed) "Reopen" else "End",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isClosed) accent.primary else accent.danger
                        )
                    }
                }
            }
        }

        if (ticket == null) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Connecting to Quiki AI...", style = MaterialTheme.typography.bodyMedium, color = accent.textMuted)
            }
        } else {
            LazyColumn(
                state = chatListState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!langPicked && !isClosed && !isExecutiveMode) {
                    item(key = "lang_picker") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Choose language • ଭାଷା ବାଛନ୍ତୁ",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = accent.textPrimary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Surface(
                                        onClick = { selectedLang = "english"; langPicked = true },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (!isOdia) accent.primary else Color(0xFFF1F5F9),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "English",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (!isOdia) Color.White else accent.textPrimary,
                                            modifier = Modifier.padding(vertical = 8.dp).fillMaxWidth(),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                    Surface(
                                        onClick = { selectedLang = "odia"; langPicked = true },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isOdia) accent.primary else Color(0xFFF1F5F9),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "ଓଡ଼ିଆ (Odia)",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (isOdia) Color.White else accent.textPrimary,
                                            modifier = Modifier.padding(vertical = 8.dp).fillMaxWidth(),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (recentOrders.isNotEmpty() && !isClosed) {
                    item(key = "last_2_orders") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (isOdia) "ଆପଣଙ୍କ ଶେଷ ୨ଟି ଅର୍ଡର:" else "Your last 2 orders:",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = accent.textMuted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                recentOrders.take(2).forEach { ord ->
                                    val picked = selectedOrderId == ord.id
                                    Surface(
                                        onClick = { selectedOrderId = if (picked) null else ord.id },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (picked) accent.primary.copy(alpha = 0.08f) else Color.White,
                                        border = BorderStroke(1.dp, if (picked) accent.primary else Color(0xFFE2E8F0)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "#${ord.orderNo ?: ord.id.take(8)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (picked) accent.primary else accent.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${ord.storeName} • ₹${ord.total}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                color = accent.textMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                items(ticket.messages, key = { it.id }) { msg ->
                    val isMine = msg.senderRole.equals("customer", true) || msg.senderRole.equals("user", true)
                    val isAi = msg.senderRole.equals("ai_assistant", true)
                    val cleanBody = msg.message.replace("**", "").trim()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (isMine) accent.primary else Color.White,
                            border = if (isMine) null else BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (isMine) 16.dp else 4.dp,
                                bottomEnd = if (isMine) 4.dp else 16.dp
                            ),
                            modifier = Modifier.widthIn(max = 290.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                if (!isMine) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (isAi) "Quiki AI" else "Executive",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isAi) Color(0xFF4F46E5) else Color(0xFF059669)
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.VolumeUp,
                                            contentDescription = "Read aloud",
                                            tint = accent.textMuted,
                                            modifier = Modifier.size(15.dp).clickable { speakText(cleanBody) }
                                        )
                                    }
                                    Spacer(Modifier.height(3.dp))
                                }
                                Text(
                                    text = cleanBody,
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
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
                if (isAiTyping) {
                    item(key = "typing_indicator") {
                        TypingDotsBubble(isExecutive = isExecutiveMode)
                    }
                }
            }

            if (!isClosed) {
                val quickReplies = if (isOdia) {
                    listOf(
                        "ମୋ ଅର୍ଡର କେଉଁଠି ଅଛି?",
                        "ଆଇଟମ୍ ମିସ୍ ଅଛି",
                        "ରିଫଣ୍ଡ / ୱାଲେଟ୍ ସ୍ଥିତି",
                        "Talk to Executive"
                    )
                } else {
                    listOf(
                        "Where is my order?",
                        "Missing or wrong item",
                        "Refund / Wallet status",
                        "Talk to Executive"
                    )
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(quickReplies) { qr ->
                        val isEscalateChip = qr == "Talk to Executive"
                        if (isEscalateChip && isExecutiveMode) return@items
                        Surface(
                            onClick = {
                                if (isEscalateChip) {
                                    onEscalateToExecutive(ticket.id, "Customer requested human executive")
                                } else {
                                    sendWithContext(qr, clearDraft = false)
                                }
                            },
                            shape = RoundedCornerShape(QuickiRadius.pill),
                            color = if (isEscalateChip) Color(0xFFECFDF5) else Color.White,
                            border = BorderStroke(1.dp, if (isEscalateChip) Color(0xFF10B981) else Color(0xFFE2E8F0))
                        ) {
                            Text(
                                text = qr,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isEscalateChip) Color(0xFF047857) else accent.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                val activeOrder = recentOrders.firstOrNull { it.id == selectedOrderId }
                if (activeOrder != null) {
                    Surface(
                        color = accent.primary.copy(alpha = 0.08f),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 3.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Order #${activeOrder.orderNo ?: activeOrder.id.take(8)} • ${activeOrder.storeName}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent.textMuted,
                                modifier = Modifier.clickable { selectedOrderId = null }.padding(start = 8.dp)
                            )
                        }
                    }
                }

                Surface(
                    color = Color.White,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isOdia) "or-IN" else "en-IN")
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, if (isOdia) "ଓଡ଼ିଆରେ କୁହନ୍ତୁ" else "Speak your question")
                                }
                                runCatching { voiceLauncher.launch(intent) }
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Filled.Mic, contentDescription = "Voice input", tint = accent.primary)
                        }
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            placeholder = {
                                Text(
                                    when {
                                        isExecutiveMode -> "Message executive..."
                                        isOdia -> "ଓଡ଼ିଆରେ ଲେଖନ୍ତୁ କିମ୍ବା ମାଇକ୍ ଦବାନ୍ତୁ..."
                                        else -> "Type or speak..."
                                    }
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { sendWithContext(draft, clearDraft = true) },
                            enabled = draft.isNotBlank() && !isAiTyping,
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(44.dp)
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

@Composable
private fun TypingDotsBubble(isExecutive: Boolean) {
    val accent = LocalQuickiAccent.current
    val transition = rememberInfiniteTransition(label = "typing_dots")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dot_phase"
    )
    Surface(
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 16.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = if (isExecutive) "Executive" else "Quiki AI",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isExecutive) Color(0xFF059669) else Color(0xFF4F46E5)
            )
            repeat(3) { idx ->
                val active = (phase.toInt() % 3) == idx
                Box(
                    modifier = Modifier
                        .size(if (active) 7.dp else 5.dp)
                        .clip(CircleShape)
                        .background((if (isExecutive) Color(0xFF059669) else Color(0xFF4F46E5)).copy(alpha = if (active) 1f else 0.35f))
                )
            }
        }
    }
}
