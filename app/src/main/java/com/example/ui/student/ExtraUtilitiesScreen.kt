package com.example.ui.student

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.CertificateItem
import com.example.data.ImageHelper
import com.example.data.LANGUAGE_FLASHCARDS
import com.example.data.LanguageLog
import com.example.data.SUPPORT_ISSUE_TYPES
import com.example.data.SupportTicket
import com.example.ui.components.BadgeTone
import com.example.ui.components.Base64ImagePreview
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricCard
import com.example.ui.components.PhotoPickerField
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberPending
import com.example.ui.theme.IndigoBright
import com.example.ui.theme.RoseError

@Composable
fun LanguageTrackerTab(
    logs: List<LanguageLog>,
    onAddLog: (language: String, minutes: Long) -> Unit,
    onToast: (String) -> Unit
) {
    val languages = remember { LANGUAGE_FLASHCARDS.keys.toList() }
    var selectedLang by remember { mutableStateOf(languages.first()) }
    var cardIndex by remember(selectedLang) { mutableIntStateOf(0) }
    var flipped by remember(selectedLang, cardIndex) { mutableStateOf(false) }
    var minutesInput by remember { mutableStateOf("15") }

    val cards = LANGUAGE_FLASHCARDS[selectedLang].orEmpty()
    val currentCard = cards.getOrNull(cardIndex)
    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "flashcard_flip"
    )
    val totalMinutes = logs.filter { it.language == selectedLang }.sumOf { it.minutesPracticed }
    val streakDays = logs.map { it.dateLabel }.filter { it.isNotBlank() }.distinct().size

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                languages.forEach { lang ->
                    FilterChip(
                        selected = selectedLang == lang,
                        onClick = { selectedLang = lang },
                        label = { Text(lang) }
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Practice Time", "$totalMinutes min", Icons.Outlined.Translate, IndigoBright, selectedLang, Modifier.weight(1f))
                MetricCard("Active Days", "$streakDays day${if (streakDays == 1) "" else "s"}", Icons.Outlined.LocalFireDepartment, AmberPending, "Learning streak", Modifier.weight(1f))
            }
        }

        if (currentCard != null) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .graphicsLayer {
                            rotationY = rotation
                            cameraDistance = 12f * density
                        }
                        .clickable { flipped = !flipped }
                        .testTag("language_flashcard"),
                    colors = CardDefaults.cardColors(
                        containerColor = if (rotation > 90f) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp)
                            .graphicsLayer { rotationY = if (rotation > 90f) 180f else 0f },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusBadge(if (rotation > 90f) "Meaning" else "$selectedLang • Tap to flip", BadgeTone.PRIMARY)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (rotation > 90f) currentCard.back else currentCard.front,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = currentCard.pronunciation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = {
                        cardIndex = if (cardIndex == 0) cards.lastIndex else cardIndex - 1
                    }) { Text("Previous") }
                    Text("Card ${cardIndex + 1} of ${cards.size}", style = MaterialTheme.typography.labelMedium)
                    Button(onClick = {
                        cardIndex = (cardIndex + 1) % cards.size
                    }) { Text("Next Card") }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Log Daily Practice", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = minutesInput,
                            onValueChange = { if (it.all(Char::isDigit)) minutesInput = it },
                            label = { Text("Minutes") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val mins = minutesInput.toLongOrNull() ?: 0L
                                if (mins in 1..600) onAddLog(selectedLang, mins)
                                else onToast("Enter minutes between 1 and 600.")
                            },
                            modifier = Modifier.testTag("log_language_button")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null)
                            Text(" Log")
                        }
                    }
                }
            }
        }

        if (logs.isNotEmpty()) {
            item { Text("Recent Sessions", style = MaterialTheme.typography.titleSmall) }
            items(logs.take(10), key = { it.id.ifBlank { "${it.language}_${it.dateLabel}_${it.minutesPracticed}" } }) { log ->
                Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(log.language, style = MaterialTheme.typography.titleSmall)
                            Text(log.dateLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusBadge("+${log.minutesPracticed} min", BadgeTone.SUCCESS)
                    }
                }
            }
        }
    }
}

@Composable
fun CertificatesVaultTab(
    certificates: List<CertificateItem>,
    onAddCertificate: (CertificateItem) -> Unit,
    onDeleteCertificate: (String) -> Unit,
    onToast: (String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var issuer by remember { mutableStateOf("") }
    var dateLabel by remember { mutableStateOf(ImageHelper.formatShortDate(System.currentTimeMillis())) }
    var imageData by remember { mutableStateOf("") }
    var viewingCert by remember { mutableStateOf<CertificateItem?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Upload Certificate / Achievement", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(title, { title = it }, label = { Text("Title (e.g. Science Olympiad Gold)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(issuer, { issuer = it }, label = { Text("Issuer / School / Organization") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(dateLabel, { dateLabel = it }, label = { Text("Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    PhotoPickerField("Certificate Image (PNG/JPG/WEBP)", imageData, { imageData = it }, onToast)
                    Button(
                        onClick = {
                            if (title.isBlank()) {
                                onToast("Please enter a certificate title.")
                            } else {
                                onAddCertificate(
                                    CertificateItem(
                                        title = title,
                                        issuer = issuer,
                                        dateLabel = dateLabel,
                                        imageData = imageData
                                    )
                                )
                                title = ""; issuer = ""; imageData = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("save_certificate_button")
                    ) { Text("Save to Vault") }
                }
            }
        }

        if (certificates.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.WorkspacePremium,
                    title = "Your Vault is empty",
                    subtitle = "Save merit certificates, sports medals & competition awards securely."
                )
            }
        } else {
            items(certificates, key = { it.id.ifBlank { it.title } }) { cert ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().clickable { viewingCert = cert }
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (cert.imageData.isNotBlank()) {
                            Base64ImagePreview(
                                base64 = cert.imageData,
                                contentDescription = cert.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cert.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    listOf(cert.issuer, cert.dateLabel).filter { it.isNotBlank() }.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteCertificate(cert.id) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete certificate", tint = RoseError)
                            }
                        }
                    }
                }
            }
        }
    }

    viewingCert?.let { cert ->
        AlertDialog(
            onDismissRequest = { viewingCert = null },
            title = { Text(cert.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (cert.imageData.isNotBlank()) {
                        Base64ImagePreview(
                            base64 = cert.imageData,
                            contentDescription = cert.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                    Text("Issued by: ${cert.issuer.ifBlank { "Self-uploaded" }}", style = MaterialTheme.typography.bodySmall)
                    Text("Date: ${cert.dateLabel}", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { viewingCert = null }) { Text("Close") } }
        )
    }
}

@Composable
fun SupportCentreTab(
    tickets: List<SupportTicket>,
    onSubmitTicket: (issueType: String, description: String) -> Unit,
    onToast: (String) -> Unit
) {
    var issueType by remember { mutableStateOf(SUPPORT_ISSUE_TYPES.first()) }
    var description by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Help Desk Support Ticket", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Report issues related to timetables, payments, Work Hub, or ads. Admin replies appear right below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SUPPORT_ISSUE_TYPES.forEach { type ->
                            FilterChip(
                                selected = issueType == type,
                                onClick = { issueType = type },
                                label = { Text(type) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Describe your issue clearly") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("support_desc_input")
                    )
                    Button(
                        onClick = {
                            if (description.trim().length < 5) {
                                onToast("Please enter at least 5 characters describing the issue.")
                            } else {
                                onSubmitTicket(issueType, description.trim())
                                description = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("submit_ticket_button")
                    ) { Text("Submit Ticket") }
                }
            }
        }

        item { Text("My Tickets (${tickets.size})", style = MaterialTheme.typography.titleSmall) }

        if (tickets.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.SupportAgent,
                    title = "No support tickets yet",
                    subtitle = "Need help? Submit a ticket above and track Admin replies here."
                )
            }
        } else {
            items(tickets, key = { it.id.ifBlank { it.description.take(16) } }) { t ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(t.issueType, style = MaterialTheme.typography.titleSmall)
                            StatusBadge(t.status, if (t.status == "RESOLVED") BadgeTone.SUCCESS else BadgeTone.PENDING)
                        }
                        Text(t.description, style = MaterialTheme.typography.bodySmall)
                        if (t.adminReply.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Admin Reply: ${t.adminReply}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
