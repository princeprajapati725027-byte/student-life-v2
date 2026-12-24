package com.example.ui.admin

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AdCampaign
import com.example.data.AdMessage
import com.example.data.AdStatus
import com.example.data.AdThread
import com.example.data.AppNotification
import com.example.data.CommunityReport
import com.example.data.ImageHelper
import com.example.data.OrderStatus
import com.example.data.PackageOption
import com.example.data.PaymentQrConfig
import com.example.data.ScholarshipEvent
import com.example.data.SupportTicket
import com.example.data.TimetableOrder
import com.example.data.TxStatus
import com.example.data.TxType
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.data.encodeTimetableSlot
import com.example.ui.components.BadgeTone
import com.example.ui.components.Base64ImagePreview
import com.example.ui.components.MetricCard
import com.example.ui.components.PhotoPickerField
import com.example.ui.components.StatusBadge
import com.example.ui.components.toneForStatus
import com.example.ui.theme.AmberPending
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoBright
import com.example.ui.theme.RoseError
import kotlinx.coroutines.flow.Flow

@Composable
fun AdminDashboardScreen(
    users: List<UserProfile>,
    orders: List<TimetableOrder>,
    reports: List<CommunityReport>,
    ads: List<AdCampaign>,
    threads: List<AdThread>,
    transactions: List<WalletTransaction>,
    scholarships: List<ScholarshipEvent>,
    tickets: List<SupportTicket>,
    notifications: List<AppNotification>,
    qrConfig: PaymentQrConfig,
    timetablePackages: List<PackageOption>,
    adPackages: List<PackageOption>,
    commissionPercent: Double,
    observeMessages: (String) -> Flow<List<AdMessage>>,
    onUpdateOrder: (String, OrderStatus, List<String>?, String) -> Unit,
    onSaveQr: (String, String, String) -> Unit,
    onDeleteQr: () -> Unit,
    onSaveSettings: (Double, List<PackageOption>, List<PackageOption>) -> Unit,
    onVerifyCompany: (String, Boolean) -> Unit,
    onResolveReport: (CommunityReport, Boolean) -> Unit,
    onUpdateAdStatus: (String, AdStatus) -> Unit,
    onSendAdminReply: (String, String, String, String) -> Unit,
    onSetCallApproval: (String, Boolean) -> Unit,
    onUpdateTxStatus: (WalletTransaction, TxStatus) -> Unit,
    onSaveScholarship: (ScholarshipEvent) -> Unit,
    onDeleteScholarship: (String) -> Unit,
    onReplyTicket: (String, String, Boolean) -> Unit,
    onSendBroadcast: (String, String) -> Unit,
    onDeleteNotification: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val tabs = listOf(
        "Overview", "Orders", "QR Settings", "Packages", "Students",
        "Moderation", "Ads", "Chats", "Finance", "Scholarships", "Support"
    )
    var selectedTab by remember { mutableIntStateOf(0) }
    var buildOrder by remember { mutableStateOf<TimetableOrder?>(null) }
    var activeChatThread by remember { mutableStateOf<AdThread?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                FilterChip(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    label = { Text(label) },
                    modifier = Modifier.testTag("admin_tab_${label.lowercase().replace(" ", "_")}")
                )
            }
        }

        when (selectedTab) {
            0 -> {
                val pendingOrders = orders.count { it.status == OrderStatus.PENDING_VERIFICATION.name }
                val deliveredOrders = orders.count { it.status == OrderStatus.DELIVERED.name }
                val revenue = transactions
                    .filter { it.status == TxStatus.SUCCESSFUL.name && it.txType in listOf(TxType.TIMETABLE_ORDER.name, TxType.AD_PAYMENT.name) }
                    .sumOf { it.amountInr }
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item { Text("Admin Overview", style = MaterialTheme.typography.headlineSmall) }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricCard("Total Users", "${users.size}", Icons.Outlined.People, IndigoBright, modifier = Modifier.weight(1f))
                            MetricCard("Pending Orders", "$pendingOrders", Icons.Outlined.HourglassTop, AmberPending, modifier = Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricCard("Revenue", ImageHelper.formatInr(revenue), Icons.Outlined.AccountBalanceWallet, EmeraldSuccess, modifier = Modifier.weight(1f))
                            MetricCard("Delivered", "$deliveredOrders", Icons.Outlined.CheckCircle, EmeraldSuccess, modifier = Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricCard("Open Reports", "${reports.count { it.status == "OPEN" }}", Icons.Outlined.Schedule, RoseError, modifier = Modifier.weight(1f))
                            MetricCard("Pending Ads", "${ads.count { it.status == AdStatus.PENDING.name }}", Icons.Outlined.Campaign, AmberPending, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            1 -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(orders, key = { it.id.ifBlank { it.utr } }) { order ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${order.studentName} • Class ${order.classLevel}", style = MaterialTheme.typography.titleSmall)
                                StatusBadge(OrderStatus.fromRaw(order.status).label, toneForStatus(order.status))
                            }
                            Text("${order.packageName} (${ImageHelper.formatInr(order.amountInr)}) • UTR: ${order.utr}", style = MaterialTheme.typography.bodySmall)
                            Text("Target: ${order.targetExam} • School: ${order.schoolTimings} • Coaching: ${order.coachingTimings}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (order.screenshotData.isNotBlank()) {
                                Base64ImagePreview(order.screenshotData, "Payment screenshot", Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(10.dp)))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = { onUpdateOrder(order.id, OrderStatus.VERIFIED_IN_PROGRESS, null, "Payment verified") }) { Text("Approve") }
                                OutlinedButton(onClick = { onUpdateOrder(order.id, OrderStatus.REJECTED_REFUNDED, null, "Invalid/mismatch payment") }) { Text("Reject") }
                                Button(onClick = { buildOrder = order }) { Text("Build & Deliver") }
                            }
                        }
                    }
                }
            }

            2 -> {
                var upiId by remember(qrConfig) { mutableStateOf(qrConfig.upiId) }
                var merchant by remember(qrConfig) { mutableStateOf(qrConfig.merchantName) }
                var qrImage by remember(qrConfig) { mutableStateOf(qrConfig.qrImageData) }
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Permanent Payment QR Settings", style = MaterialTheme.typography.titleMedium)
                                Text("Saved QR immediately appears on Timetable Order, Company Recharge & Ad Payment screens.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                PhotoPickerField("Admin UPI QR Image (PNG/JPG/WEBP)", qrImage, { qrImage = it }, onToast)
                                OutlinedTextField(value = upiId, onValueChange = { upiId = it }, label = { Text("UPI ID (e.g. studentlife@okicici)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = merchant, onValueChange = { merchant = it }, label = { Text("Merchant Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { onSaveQr(upiId, merchant, qrImage) }, modifier = Modifier.weight(1f).testTag("save_admin_qr_button")) { Text("Save Permanently") }
                                    OutlinedButton(onClick = { qrImage = ""; upiId = ""; onDeleteQr() }, colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseError)) {
                                        Icon(Icons.Outlined.Delete, null)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                var feeText by remember(commissionPercent) { mutableStateOf(commissionPercent.toString()) }
                val ttList = remember(timetablePackages) { mutableStateListOf(*timetablePackages.toTypedArray()) }
                val adList = remember(adPackages) { mutableStateListOf(*adPackages.toTypedArray()) }
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Platform Service Fee (%)", style = MaterialTheme.typography.titleMedium)
                                OutlinedTextField(
                                    value = feeText, onValueChange = { feeText = it },
                                    label = { Text("Commission % (0–50)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true, modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    item { Text("Timetable Packages", style = MaterialTheme.typography.titleMedium) }
                    items(ttList.size) { i ->
                        val pkg = ttList[i]
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = pkg.name, onValueChange = { ttList[i] = pkg.copy(name = it) }, label = { Text("Name") }, singleLine = true, modifier = Modifier.weight(1.4f))
                            OutlinedTextField(value = pkg.priceInr.toInt().toString(), onValueChange = { ttList[i] = pkg.copy(priceInr = it.toDoubleOrNull() ?: pkg.priceInr) }, label = { Text("₹") }, singleLine = true, modifier = Modifier.weight(0.6f))
                        }
                    }
                    item { Text("Ad Packages", style = MaterialTheme.typography.titleMedium) }
                    items(adList.size) { i ->
                        val pkg = adList[i]
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = pkg.name, onValueChange = { adList[i] = pkg.copy(name = it) }, label = { Text("Name") }, singleLine = true, modifier = Modifier.weight(1.4f))
                            OutlinedTextField(value = pkg.priceInr.toInt().toString(), onValueChange = { adList[i] = pkg.copy(priceInr = it.toDoubleOrNull() ?: pkg.priceInr) }, label = { Text("₹") }, singleLine = true, modifier = Modifier.weight(0.6f))
                        }
                    }
                    item {
                        Button(onClick = { onSaveSettings(feeText.toDoubleOrNull() ?: commissionPercent, ttList.toList(), adList.toList()) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Save Packages & Commission")
                        }
                    }
                }
            }

            4 -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(users, key = { it.id.ifBlank { it.userId } }) { u ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(u.fullName.ifBlank { u.email }, style = MaterialTheme.typography.titleSmall)
                                Text("Class ${u.classLevel} • ${u.board} • ${u.schoolName} • ${u.city}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (u.companyName.isNotBlank()) {
                                    Text("Company: ${u.companyName}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            if (u.companyName.isNotBlank()) {
                                OutlinedButton(onClick = { onVerifyCompany(u.userId.ifBlank { u.id }, !u.companyVerified) }) {
                                    Text(if (u.companyVerified) "Revoke" else "Verify")
                                }
                            } else {
                                StatusBadge(u.role, BadgeTone.PRIMARY)
                            }
                        }
                    }
                }
            }

            5 -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(reports, key = { it.id.ifBlank { it.postId } }) { report ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(report.postTitle, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                StatusBadge(report.reason, BadgeTone.ERROR)
                            }
                            if (report.details.isNotBlank()) Text(report.details, style = MaterialTheme.typography.bodySmall)
                            if (report.status == "OPEN") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onResolveReport(report, false) }) { Text("Dismiss Report") }
                                    Button(onClick = { onResolveReport(report, true) }, colors = ButtonDefaults.buttonColors(containerColor = RoseError)) { Text("Delete Post") }
                                }
                            } else {
                                StatusBadge(report.status, BadgeTone.SUCCESS)
                            }
                        }
                    }
                }
            }

            6 -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(ads, key = { it.id.ifBlank { it.utr } }) { ad ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(ad.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                StatusBadge(AdStatus.fromRaw(ad.status).label, toneForStatus(ad.status))
                            }
                            Text("${ad.targetSection} • ${ImageHelper.formatInr(ad.amountInr)} • UTR ${ad.utr}", style = MaterialTheme.typography.bodySmall)
                            if (ad.imageData.isNotBlank()) Base64ImagePreview(ad.imageData, ad.title, Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(10.dp)))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onUpdateAdStatus(ad.id, AdStatus.APPROVED) }) { Text("Approve") }
                                OutlinedButton(onClick = { onUpdateAdStatus(ad.id, AdStatus.REJECTED) }) { Text("Reject") }
                            }
                        }
                    }
                }
            }

            7 -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(threads, key = { it.advertiserId }) { thread ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(thread.advertiserName, style = MaterialTheme.typography.titleSmall)
                                    Text(thread.lastMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                                StatusBadge(if (thread.callApproved) "Calls Approved" else "Calls Locked", if (thread.callApproved) BadgeTone.SUCCESS else BadgeTone.PENDING)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Approve Audio/Video Call", style = MaterialTheme.typography.labelLarge)
                                    Switch(checked = thread.callApproved, onCheckedChange = { onSetCallApproval(thread.advertiserId, it) })
                                }
                                OutlinedButton(onClick = { activeChatThread = thread }) { Text("Open Chat") }
                            }
                        }
                    }
                }
            }

            8 -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(transactions, key = { it.id.ifBlank { it.description } }) { tx ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${TxType.fromRaw(tx.txType).label} • ${ImageHelper.formatInr(tx.amountInr)}", style = MaterialTheme.typography.titleSmall)
                                StatusBadge(TxStatus.fromRaw(tx.status).label, toneForStatus(tx.status))
                            }
                            Text(tx.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (tx.utr.isNotBlank()) Text("UTR: ${tx.utr}", style = MaterialTheme.typography.labelSmall)
                            if (tx.payoutDetails.isNotBlank()) Text("Payout: ${tx.payoutDetails}", style = MaterialTheme.typography.labelSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(onClick = { onUpdateTxStatus(tx, TxStatus.SUCCESSFUL) }) { Text("Approve") }
                                OutlinedButton(onClick = { onUpdateTxStatus(tx, TxStatus.FAILED) }) { Text("Reject") }
                                OutlinedButton(onClick = { onUpdateTxStatus(tx, TxStatus.REFUNDED) }) { Text("Refund") }
                            }
                        }
                    }
                }
            }

            9 -> AdminScholarshipsTab(
                items = scholarships,
                onSave = onSaveScholarship,
                onDelete = onDeleteScholarship,
                onToast = onToast
            )

            10 -> AdminSupportAndNotificationsTab(
                tickets = tickets,
                notifications = notifications,
                onReplyTicket = onReplyTicket,
                onSendNotification = onSendBroadcast,
                onDeleteNotification = onDeleteNotification,
                onToast = onToast
            )
        }
    }

    buildOrder?.let { order ->
        val slotInputs = remember { mutableStateListOf(encodeTimetableSlot("06:00 AM", "07:30 AM", order.weakSubjects.ifBlank { "Maths" }, "Concept revision")) }
        var start by remember { mutableStateOf("08:00 PM") }
        var end by remember { mutableStateOf("09:30 PM") }
        var subj by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { buildOrder = null },
            title = { Text("Timetable Builder • ${order.studentName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    slotInputs.forEach { enc -> Text("• ${enc.replace("|", " | ")}", style = MaterialTheme.typography.bodySmall) }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(start, { start = it }, label = { Text("Start") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(end, { end = it }, label = { Text("End") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(subj, { subj = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    TextButton(onClick = {
                        if (subj.isNotBlank()) {
                            slotInputs.add(encodeTimetableSlot(start, end, subj, notes))
                            subj = ""; notes = ""
                        }
                    }) { Text("+ Add Slot") }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateOrder(order.id, OrderStatus.DELIVERED, slotInputs.toList(), "Custom plan delivered")
                    buildOrder = null
                }) { Text("Deliver Timetable") }
            },
            dismissButton = { TextButton(onClick = { buildOrder = null }) { Text("Cancel") } }
        )
    }

    activeChatThread?.let { thread ->
        val msgs by remember(thread.advertiserId) { observeMessages(thread.advertiserId) }.collectAsStateWithLifecycle(emptyList())
        var reply by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { activeChatThread = null },
            title = { Text("Chat • ${thread.advertiserName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    msgs.takeLast(8).forEach { m ->
                        Surface(
                            color = if (m.senderRole == "ADMIN") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("${m.senderName}: ${m.text}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(8.dp))
                        }
                    }
                    OutlinedTextField(
                        value = reply, onValueChange = { reply = it },
                        label = { Text("Reply as Admin") },
                        trailingIcon = {
                            IconButton(onClick = {
                                if (reply.isNotBlank()) {
                                    onSendAdminReply(thread.advertiserId, thread.advertiserName, "ADMIN", reply)
                                    reply = ""
                                }
                            }) { Icon(Icons.AutoMirrored.Outlined.Send, "Send") }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = { TextButton(onClick = { activeChatThread = null }) { Text("Close") } }
        )
    }
}
