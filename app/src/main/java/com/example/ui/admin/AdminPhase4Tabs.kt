package com.example.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppNotification
import com.example.data.ScholarshipEvent
import com.example.data.SupportTicket
import com.example.ui.components.BadgeTone
import com.example.ui.components.StatusBadge
import com.example.ui.theme.RoseError

@Composable
fun AdminScholarshipsTab(
    items: List<ScholarshipEvent>,
    onSave: (ScholarshipEvent) -> Unit,
    onDelete: (String) -> Unit,
    onToast: (String) -> Unit
) {
    var editingId by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var entryType by remember { mutableStateOf("SCHOLARSHIP") }
    var eligibility by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var applyUrl by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    fun resetForm() {
        editingId = ""; title = ""; entryType = "SCHOLARSHIP"
        eligibility = ""; deadline = ""; amount = ""; applyUrl = ""; description = ""
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (editingId.isBlank()) "Add Scholarship / Event" else "Edit Scholarship / Event", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("SCHOLARSHIP" to "Scholarship", "EVENT" to "Event").forEach { (k, l) ->
                            FilterChip(selected = entryType == k, onClick = { entryType = k }, label = { Text(l) })
                        }
                    }
                    OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(eligibility, { eligibility = it }, label = { Text("Eligibility") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(deadline, { deadline = it }, label = { Text("Deadline") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(amount, { amount = it }, label = { Text("Reward / Grant") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(applyUrl, { applyUrl = it }, label = { Text("Apply URL (https://...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(description, { description = it }, label = { Text("Short Description") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (title.isBlank()) onToast("Title is required.")
                                else {
                                    onSave(
                                        ScholarshipEvent(
                                            id = editingId,
                                            title = title.trim(),
                                            entryType = entryType,
                                            eligibility = eligibility.trim(),
                                            deadline = deadline.trim(),
                                            amountOrPrize = amount.trim(),
                                            applyUrl = applyUrl.trim(),
                                            description = description.trim()
                                        )
                                    )
                                    resetForm()
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("admin_save_scholarship_btn")
                        ) { Text(if (editingId.isBlank()) "Publish" else "Update") }
                        if (editingId.isNotBlank()) {
                            OutlinedButton(onClick = { resetForm() }) { Text("Cancel") }
                        }
                    }
                }
            }
        }

        items(items, key = { it.id.ifBlank { it.title } }) { entry ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        StatusBadge(entry.entryType, if (entry.entryType == "EVENT") BadgeTone.PENDING else BadgeTone.SUCCESS)
                        Text(entry.title, style = MaterialTheme.typography.titleSmall)
                        Text("Due: ${entry.deadline.ifBlank { "Open" }} • ${entry.amountOrPrize}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = {
                        editingId = entry.id; title = entry.title; entryType = entry.entryType
                        eligibility = entry.eligibility; deadline = entry.deadline
                        amount = entry.amountOrPrize; applyUrl = entry.applyUrl; description = entry.description
                    }) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
                    IconButton(onClick = { onDelete(entry.id) }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = RoseError)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminSupportAndNotificationsTab(
    tickets: List<SupportTicket>,
    notifications: List<AppNotification>,
    onReplyTicket: (ticketId: String, reply: String, markResolved: Boolean) -> Unit,
    onSendNotification: (title: String, message: String) -> Unit,
    onDeleteNotification: (String) -> Unit,
    onToast: (String) -> Unit
) {
    var notifTitle by remember { mutableStateOf("") }
    var notifMsg by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Send Broadcast Notification", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Delivered immediately to every signed-in user's top-bar notification bell.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(notifTitle, { notifTitle = it }, label = { Text("Headline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(notifMsg, { notifMsg = it }, label = { Text("Message") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (notifTitle.isBlank() || notifMsg.isBlank()) onToast("Enter headline and message.")
                            else { onSendNotification(notifTitle.trim(), notifMsg.trim()); notifTitle = ""; notifMsg = "" }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("admin_send_broadcast_btn")
                    ) { Text("Send to All Users") }
                }
            }
        }

        if (notifications.isNotEmpty()) {
            item { Text("Active Broadcasts (${notifications.size})", style = MaterialTheme.typography.titleSmall) }
            items(notifications, key = { it.id.ifBlank { it.title } }) { n ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(n.title, style = MaterialTheme.typography.titleSmall)
                            Text(n.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onDeleteNotification(n.id) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Remove notification", tint = RoseError)
                        }
                    }
                }
            }
        }

        item { HorizontalDivider() }
        item { Text("Help Desk Tickets (${tickets.size})", style = MaterialTheme.typography.titleMedium) }

        items(tickets, key = { it.id.ifBlank { it.description.take(12) } }) { t ->
            var replyDraft by remember(t.id, t.adminReply) { mutableStateOf(t.adminReply) }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${t.userName} • ${t.issueType}", style = MaterialTheme.typography.titleSmall)
                            Text(t.userRole, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusBadge(t.status, if (t.status == "RESOLVED") BadgeTone.SUCCESS else BadgeTone.PENDING)
                    }
                    Text(t.description, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = replyDraft,
                        onValueChange = { replyDraft = it },
                        label = { Text("Admin Reply") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onReplyTicket(t.id, replyDraft, false) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Save Reply") }
                        Button(
                            onClick = { onReplyTicket(t.id, replyDraft, true) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Resolve") }
                    }
                }
            }
        }
    }
}
