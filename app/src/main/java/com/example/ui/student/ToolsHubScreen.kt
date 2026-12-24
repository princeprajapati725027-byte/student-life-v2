package com.example.ui.student

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AttendanceRecord
import com.example.data.BUDGET_CATEGORIES
import com.example.data.BudgetEntry
import com.example.data.CertificateItem
import com.example.data.DEFAULT_SCHOLARSHIPS_EVENTS
import com.example.data.ImageHelper
import com.example.data.LanguageLog
import com.example.data.ScholarshipEvent
import com.example.data.SupportTicket
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoBright
import com.example.ui.theme.RoseError
import java.util.Locale

@Composable
fun ToolsHubScreen(
    scholarships: List<ScholarshipEvent>,
    attendance: List<AttendanceRecord>,
    budgetEntries: List<BudgetEntry>,
    languageLogs: List<LanguageLog>,
    certificates: List<CertificateItem>,
    myTickets: List<SupportTicket>,
    onAddSubject: (String) -> Unit,
    onMarkAttendance: (String, Boolean) -> Unit,
    onDeleteSubject: (String) -> Unit,
    onAddBudget: (BudgetEntry) -> Unit,
    onDeleteBudget: (String) -> Unit,
    onAddLanguageLog: (String, Long) -> Unit,
    onAddCertificate: (CertificateItem) -> Unit,
    onDeleteCertificate: (String) -> Unit,
    onSubmitTicket: (String, String) -> Unit,
    onToast: (String) -> Unit
) {
    val tabs = listOf("Scholarships", "Attendance", "Budget", "Languages", "Certificates", "Support")
    var selectedTab by remember { mutableIntStateOf(0) }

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
                    modifier = Modifier.testTag("tools_tab_${label.lowercase()}")
                )
            }
        }

        when (selectedTab) {
            0 -> ScholarshipsBoardTab(scholarships, onToast)
            1 -> AttendanceTrackerTab(attendance, onAddSubject, onMarkAttendance, onDeleteSubject, onToast)
            2 -> BudgetTrackerTab(budgetEntries, onAddBudget, onDeleteBudget, onToast)
            3 -> LanguageTrackerTab(languageLogs, onAddLanguageLog, onToast)
            4 -> CertificatesVaultTab(certificates, onAddCertificate, onDeleteCertificate, onToast)
            5 -> SupportCentreTab(myTickets, onSubmitTicket, onToast)
        }
    }
}

@Composable
private fun ScholarshipsBoardTab(
    firestoreItems: List<ScholarshipEvent>,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var filterType by remember { mutableStateOf("ALL") }
    var search by remember { mutableStateOf("") }

    val combined = remember(firestoreItems) {
        if (firestoreItems.isEmpty()) DEFAULT_SCHOLARSHIPS_EVENTS else firestoreItems + DEFAULT_SCHOLARSHIPS_EVENTS
    }
    val visible = remember(combined, filterType, search) {
        combined.filter { item ->
            val typeOk = filterType == "ALL" || item.entryType == filterType
            val q = search.trim()
            val queryOk = q.isBlank() ||
                item.title.contains(q, true) ||
                item.eligibility.contains(q, true) ||
                item.description.contains(q, true)
            typeOk && queryOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search scholarships or competitions") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL" to "All", "SCHOLARSHIP" to "Scholarships", "EVENT" to "Events").forEach { (key, label) ->
                    FilterChip(
                        selected = filterType == key,
                        onClick = { filterType = key },
                        label = { Text(label) }
                    )
                }
            }
        }
        items(visible, key = { it.id.ifBlank { it.title } }) { item ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        StatusBadge(
                            if (item.entryType == "EVENT") "Event / Competition" else "Scholarship",
                            if (item.entryType == "EVENT") BadgeTone.PENDING else BadgeTone.SUCCESS
                        )
                        if (item.deadline.isNotBlank()) {
                            Text("Due: ${item.deadline}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text(item.title, style = MaterialTheme.typography.titleMedium)
                    if (item.amountOrPrize.isNotBlank()) {
                        Text("Reward: ${item.amountOrPrize}", style = MaterialTheme.typography.labelLarge, color = EmeraldSuccess)
                    }
                    if (item.eligibility.isNotBlank()) {
                        Text("Eligibility: ${item.eligibility}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (item.description.isNotBlank()) {
                        Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (item.applyUrl.isNotBlank()) {
                        OutlinedButton(onClick = {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.applyUrl)))
                            } catch (_: Exception) {
                                onToast("Could not open link: ${item.applyUrl}")
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, modifier = Modifier.size(16.dp))
                            Text("  Official Apply Link")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttendanceTrackerTab(
    records: List<AttendanceRecord>,
    onAddSubject: (String) -> Unit,
    onMark: (String, Boolean) -> Unit,
    onDelete: (String) -> Unit,
    onToast: (String) -> Unit
) {
    var subjectName by remember { mutableStateOf("") }
    val lowCount = records.count { it.totalClasses > 0 && it.percentage < 75f }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = subjectName,
                        onValueChange = { subjectName = it },
                        label = { Text("Add Subject (e.g. Physics)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (subjectName.isBlank()) onToast("Enter a subject name.")
                            else { onAddSubject(subjectName.trim()); subjectName = "" }
                        },
                        modifier = Modifier.testTag("add_attendance_subject")
                    ) { Text("Add") }
                }
            }
        }

        if (lowCount > 0) {
            item {
                Surface(color = RoseError.copy(alpha = 0.12f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = RoseError)
                        Text(
                            "$lowCount subject${if (lowCount == 1) "" else "s"} below 75% attendance warning threshold.",
                            style = MaterialTheme.typography.bodySmall,
                            color = RoseError,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (records.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.EventAvailable,
                    title = "No subjects tracked yet",
                    subtitle = "Add your school/coaching subjects above and mark Present or Absent daily."
                )
            }
        } else {
            items(records, key = { it.id.ifBlank { it.subjectName } }) { rec ->
                val pct = rec.percentage
                val isLow = rec.totalClasses > 0 && pct < 75f
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.subjectName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Present: ${rec.presentCount} • Absent: ${rec.absentCount} • Total: ${rec.totalClasses}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusBadge(
                                label = "${String.format(Locale.US, "%.0f", pct)}%${if (isLow) " LOW" else ""}",
                                tone = if (isLow) BadgeTone.ERROR else BadgeTone.SUCCESS
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (pct / 100f).coerceIn(0f, 1f) },
                            color = if (isLow) RoseError else EmeraldSuccess,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = { onMark(rec.id, true) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.CheckCircle, null, modifier = Modifier.size(16.dp))
                                Text(" Present")
                            }
                            OutlinedButton(
                                onClick = { onMark(rec.id, false) },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseError),
                                modifier = Modifier.weight(1f)
                            ) { Text("Absent") }
                            IconButton(onClick = { onDelete(rec.id) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete subject", tint = RoseError)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetTrackerTab(
    entries: List<BudgetEntry>,
    onAddEntry: (BudgetEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onToast: (String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var entryType by remember { mutableStateOf("EXPENSE") }
    var category by remember { mutableStateOf("Pocket Money") }

    val totalIncome = entries.filter { it.entryType == "INCOME" }.sumOf { it.amountInr }
    val totalExpense = entries.filter { it.entryType == "EXPENSE" }.sumOf { it.amountInr }
    val balance = totalIncome - totalExpense
    val categoryTotals = remember(entries) {
        entries.filter { it.entryType == "EXPENSE" }
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amountInr } }
            .entries.sortedByDescending { it.value }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCard("Income", ImageHelper.formatInr(totalIncome), Icons.Outlined.TrendingUp, EmeraldSuccess, modifier = Modifier.weight(1f))
                MetricCard("Expense", ImageHelper.formatInr(totalExpense), Icons.Outlined.TrendingDown, RoseError, modifier = Modifier.weight(1f))
            }
        }
        item {
            MetricCard(
                title = "Remaining Balance",
                value = ImageHelper.formatInr(balance),
                icon = Icons.Outlined.AccountBalanceWallet,
                accent = if (balance >= 0) IndigoBright else RoseError,
                subtitle = if (balance >= 0) "Within your budget" else "Overspent this period",
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Log Income / Expense (₹)", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("INCOME" to "Income / Pocket Money", "EXPENSE" to "Expense").forEach { (key, label) ->
                            FilterChip(selected = entryType == key, onClick = { entryType = key }, label = { Text(label) })
                        }
                    }
                    OutlinedTextField(title, { title = it }, label = { Text("Description (e.g. Monthly Allowance, Notebook)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        amountText, { amountText = it },
                        label = { Text("Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BUDGET_CATEGORIES.forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                        }
                    }
                    Button(
                        onClick = {
                            val amt = amountText.toDoubleOrNull() ?: 0.0
                            if (title.isBlank() || amt <= 0.0) {
                                onToast("Enter a valid title and positive ₹ amount.")
                            } else {
                                onAddEntry(BudgetEntry(title = title.trim(), category = category, entryType = entryType, amountInr = amt))
                                title = ""; amountText = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("save_budget_button")
                    ) { Text("Add Entry") }
                }
            }
        }

        if (categoryTotals.isNotEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Expense Category Breakdown", style = MaterialTheme.typography.titleSmall)
                        categoryTotals.forEach { (cat, sum) ->
                            val frac = if (totalExpense > 0) (sum / totalExpense).toFloat() else 0f
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(cat, style = MaterialTheme.typography.bodySmall)
                                    Text(ImageHelper.formatInr(sum), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                }
                                LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)))
                            }
                        }
                    }
                }
            }
        }

        items(entries, key = { it.id.ifBlank { "${it.title}_${it.amountInr}" } }) { entry ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.title, style = MaterialTheme.typography.titleSmall)
                        Text("${entry.category} • ${entry.dateLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        "${if (entry.entryType == "INCOME") "+" else "-"}${ImageHelper.formatInr(entry.amountInr)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (entry.entryType == "INCOME") EmeraldSuccess else RoseError
                    )
                    IconButton(onClick = { onDeleteEntry(entry.id) }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete entry", tint = RoseError)
                    }
                }
            }
        }
    }
}
