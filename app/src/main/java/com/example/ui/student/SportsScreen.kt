package com.example.ui.student

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ALL_SPORTS
import com.example.data.ImageHelper
import com.example.data.SportEntryType
import com.example.data.SportsLog
import com.example.ui.components.BadgeTone
import com.example.ui.components.HeroDrawableBanner
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberPending
import com.example.ui.theme.EmeraldSuccess

@Composable
fun SportsScreen(
    logs: List<SportsLog>,
    onAddLog: (SportsLog) -> Unit,
    onDeleteLog: (String) -> Unit
) {
    var entryType by remember { mutableStateOf(SportEntryType.PR) }
    var sport by remember { mutableStateOf(ALL_SPORTS.first()) }
    var title by remember { mutableStateOf("") }
    var metricText by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("sec") }
    var lowerIsBetter by remember { mutableStateOf(true) }
    var dateLabel by remember { mutableStateOf(ImageHelper.formatShortDate(System.currentTimeMillis())) }
    var location by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val prRecords = logs.filter { it.entryType == SportEntryType.PR.name }
    val bestByEvent = prRecords.groupBy { "${it.sport}: ${it.eventTitle}" }.mapValues { (_, list) ->
        if (list.first().lowerIsBetter) list.minByOrNull { it.metricValue }
        else list.maxByOrNull { it.metricValue }
    }.values.filterNotNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HeroDrawableBanner(
                drawableRes = R.drawable.img_sports_banner,
                contentDescription = "Youth athletics running track"
            )
        }
        item {
            Text("Sports & Athletics", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Log Personal Records (PRs), upcoming competitions, and medals.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (bestByEvent.isNotEmpty()) {
            item { Text("Personal Best Highlights", style = MaterialTheme.typography.titleMedium) }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    bestByEvent.forEach { best ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.EmojiEvents, null, tint = EmeraldSuccess)
                                    Text("PB", style = MaterialTheme.typography.labelLarge, color = EmeraldSuccess)
                                }
                                Text("${best.metricValue} ${best.metricUnit}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text("${best.sport} • ${best.eventTitle}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Log Entry", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SportEntryType.entries.forEach { type ->
                            FilterChip(
                                selected = entryType == type,
                                onClick = { entryType = type },
                                label = { Text(type.label.substringBefore(" ")) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ALL_SPORTS.forEach { sp ->
                            FilterChip(selected = sport == sp, onClick = { sport = sp }, label = { Text(sp) })
                        }
                    }
                    OutlinedTextField(
                        value = title, onValueChange = { title = it },
                        label = {
                            Text(
                                when (entryType) {
                                    SportEntryType.PR -> "Event (e.g. 100m Sprint, 1600m Run)"
                                    SportEntryType.COMPETITION -> "Competition Name"
                                    SportEntryType.ACHIEVEMENT -> "Medal / Achievement Title"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (entryType == SportEntryType.PR) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = metricText, onValueChange = { metricText = it },
                                label = { Text("Metric") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = unit, onValueChange = { unit = it },
                                label = { Text("Unit (sec/m/pts)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = lowerIsBetter, onCheckedChange = { lowerIsBetter = it })
                            Text("Lower is better (e.g., race time)", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    OutlinedTextField(
                        value = dateLabel, onValueChange = { dateLabel = it },
                        label = { Text("Date") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    if (entryType != SportEntryType.PR) {
                        OutlinedTextField(
                            value = location, onValueChange = { location = it },
                            label = { Text("Location / Venue") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = notes, onValueChange = { notes = it },
                        label = { Text("Notes (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                onAddLog(
                                    SportsLog(
                                        entryType = entryType.name,
                                        sport = sport,
                                        eventTitle = title,
                                        metricValue = metricText.toDoubleOrNull() ?: 0.0,
                                        metricUnit = unit,
                                        lowerIsBetter = lowerIsBetter,
                                        dateLabel = dateLabel,
                                        location = location,
                                        notes = notes
                                    )
                                )
                                title = ""
                                metricText = ""
                                location = ""
                                notes = ""
                            }
                        },
                        enabled = title.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("save_sports_log_button")
                    ) {
                        Icon(Icons.Outlined.Timer, null)
                        Text(" Save ${entryType.label}")
                    }
                }
            }
        }

        item { Text("History & Upcoming", style = MaterialTheme.typography.titleMedium) }
        items(logs, key = { it.id.ifBlank { "${it.eventTitle}_${it.dateLabel}" } }) { log ->
            val type = SportEntryType.fromRaw(log.entryType)
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusBadge(log.sport, BadgeTone.PRIMARY)
                            StatusBadge(
                                type.label,
                                if (type == SportEntryType.ACHIEVEMENT) BadgeTone.SUCCESS else if (type == SportEntryType.COMPETITION) BadgeTone.PENDING else BadgeTone.NEUTRAL
                            )
                        }
                        Text(log.eventTitle, style = MaterialTheme.typography.titleSmall)
                        val detail = buildString {
                            if (type == SportEntryType.PR && log.metricValue > 0) append("${log.metricValue} ${log.metricUnit} • ")
                            append(log.dateLabel)
                            if (log.location.isNotBlank()) append(" • ${log.location}")
                        }
                        Text(detail, style = MaterialTheme.typography.bodySmall, color = AmberPending)
                        if (log.notes.isNotBlank()) {
                            Text(log.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = { if (log.id.isNotBlank()) onDeleteLog(log.id) }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete record")
                    }
                }
            }
        }
    }
}
