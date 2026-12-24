package com.example.ui.company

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
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ALL_SKILLS
import com.example.data.ApplicationStatus
import com.example.data.ImageHelper
import com.example.data.PaymentQrConfig
import com.example.data.TxStatus
import com.example.data.TxType
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.data.WorkApplication
import com.example.data.WorkProject
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricCard
import com.example.ui.components.QrPaymentSection
import com.example.ui.components.StatusBadge
import com.example.ui.components.toneForStatus
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoleCompany

@Composable
fun CompanyDashboardScreen(
    profile: UserProfile?,
    applications: List<WorkApplication>,
    transactions: List<WalletTransaction>,
    qrConfig: PaymentQrConfig,
    commissionPercent: Double,
    onPostProject: (WorkProject) -> Unit,
    onUpdateApplication: (WorkApplication, ApplicationStatus) -> Unit,
    onSubmitRecharge: (Double, String, String) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val tabs = listOf("Post Project", "Applications", "Company Wallet")
    var selectedTab by remember { mutableIntStateOf(0) }
    val companyName = profile?.companyName?.ifBlank { profile.fullName } ?: "Partner Company"
    val verified = profile?.companyVerified == true

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Company Dashboard", style = MaterialTheme.typography.headlineSmall)
                Text(companyName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            StatusBadge(
                label = if (verified) "Verified by Admin" else "Verification Pending",
                tone = if (verified) BadgeTone.SUCCESS else BadgeTone.PENDING
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                FilterChip(selected = selectedTab == idx, onClick = { selectedTab = idx }, label = { Text(label) })
            }
        }

        when (selectedTab) {
            0 -> {
                var title by remember { mutableStateOf("") }
                var category by remember { mutableStateOf("Writing") }
                var selectedSkills by remember { mutableStateOf(setOf("Writing")) }
                var budget by remember { mutableStateOf("800") }
                var deadline by remember { mutableStateOf("31 Jan 2027") }
                var description by remember { mutableStateOf("") }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Post New Work Project", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Projects immediately appear in the Student Work Hub.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Project Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Text("Skills Required", style = MaterialTheme.typography.labelLarge)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    ALL_SKILLS.chunked(3).forEach { row ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            row.forEach { sk ->
                                                val active = sk in selectedSkills
                                                FilterChip(
                                                    selected = active,
                                                    onClick = { selectedSkills = if (active) selectedSkills - sk else selectedSkills + sk },
                                                    label = { Text(sk) }
                                                )
                                            }
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = budget, onValueChange = { if (it.all(Char::isDigit)) budget = it },
                                        label = { Text("Budget (₹)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true, modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = deadline, onValueChange = { deadline = it },
                                        label = { Text("Deadline") }, singleLine = true, modifier = Modifier.weight(1f)
                                    )
                                }
                                OutlinedTextField(
                                    value = description, onValueChange = { description = it },
                                    label = { Text("Description & Deliverables") }, minLines = 3, modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        val b = budget.toDoubleOrNull() ?: 0.0
                                        if (title.isBlank() || b <= 0.0) {
                                            onToast("Enter a project title and valid budget.")
                                            return@Button
                                        }
                                        onPostProject(
                                            WorkProject(
                                                companyName = companyName,
                                                companyVerified = verified,
                                                title = title,
                                                category = category,
                                                description = description,
                                                requiredSkills = selectedSkills.toList(),
                                                budgetInr = b,
                                                deadline = deadline
                                            )
                                        )
                                        title = ""
                                        description = ""
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("post_project_button")
                                ) {
                                    Icon(Icons.Outlined.Add, null)
                                    Text(" Publish to Student Work Hub")
                                }
                            }
                        }
                    }
                }
            }

            1 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (applications.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Business,
                            title = "No student applications yet",
                            subtitle = "Post a project to start receiving applications from skilled students."
                        )
                    }
                } else {
                    items(applications, key = { it.id.ifBlank { it.studentId } }) { app ->
                        val status = ApplicationStatus.fromRaw(app.status)
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(app.studentName, style = MaterialTheme.typography.titleMedium)
                                        Text(app.projectTitle, style = MaterialTheme.typography.bodySmall, color = RoleCompany)
                                    }
                                    StatusBadge(status.label, toneForStatus(app.status))
                                }
                                if (app.studentSkills.isNotEmpty()) {
                                    Text("Skills: ${app.studentSkills.joinToString(", ")}", style = MaterialTheme.typography.labelSmall)
                                }
                                Text("Pitch: ${app.pitch}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (app.portfolioLink.isNotBlank()) {
                                    Text("Portfolio: ${app.portfolioLink}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                if (status != ApplicationStatus.COMPLETED) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(onClick = { onUpdateApplication(app, ApplicationStatus.SHORTLISTED) }) { Text("Shortlist") }
                                        OutlinedButton(onClick = { onUpdateApplication(app, ApplicationStatus.ASSIGNED) }) { Text("Assign") }
                                        Button(onClick = { onUpdateApplication(app, ApplicationStatus.COMPLETED) }) { Text("Complete & Pay") }
                                    }
                                } else {
                                    Text(
                                        "Completed • Payout queued (platform fee ${commissionPercent}%)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldSuccess
                                    )
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                var rechargeAmt by remember { mutableStateOf("1000") }
                var utr by remember { mutableStateOf("") }
                var screenshot by remember { mutableStateOf("") }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        MetricCard(
                            title = "Company Wallet Balance",
                            value = ImageHelper.formatInr(profile?.walletAvailable ?: 0.0),
                            icon = Icons.Outlined.AccountBalanceWallet,
                            accent = RoleCompany,
                            subtitle = "Platform commission on payouts: ${commissionPercent}%"
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = rechargeAmt,
                            onValueChange = { if (it.all(Char::isDigit)) rechargeAmt = it },
                            label = { Text("Recharge Amount (₹, min ₹100)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        QrPaymentSection(
                            qrConfig = qrConfig,
                            amountInr = rechargeAmt.toDoubleOrNull() ?: 0.0,
                            utr = utr,
                            onUtrChange = { utr = it },
                            screenshotData = screenshot,
                            onScreenshotSelected = { screenshot = it },
                            onCopyUpi = { upi ->
                                ImageHelper.copyToClipboard(context, "UPI ID", upi)
                                onToast("UPI ID copied!")
                            },
                            onImageError = onToast
                        )
                    }
                    item {
                        Button(
                            onClick = {
                                val amt = rechargeAmt.toDoubleOrNull() ?: 0.0
                                when {
                                    amt < 100.0 -> onToast("Minimum recharge is ₹100.")
                                    !ImageHelper.isValidUtr(utr) -> onToast("Enter a valid 12-digit UTR number.")
                                    else -> {
                                        onSubmitRecharge(amt, utr, screenshot)
                                        utr = ""
                                        screenshot = ""
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("submit_company_recharge_button")
                        ) { Text("Submit Wallet Recharge") }
                    }
                    item { Text("Payment History", style = MaterialTheme.typography.titleMedium) }
                    items(transactions, key = { it.id.ifBlank { it.description } }) { tx ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(TxType.fromRaw(tx.txType).label, style = MaterialTheme.typography.titleSmall)
                                    Text(tx.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(ImageHelper.formatInr(tx.amountInr), style = MaterialTheme.typography.titleSmall)
                                    StatusBadge(TxStatus.fromRaw(tx.status).label, toneForStatus(tx.status))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
