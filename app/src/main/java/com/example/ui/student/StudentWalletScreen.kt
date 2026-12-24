package com.example.ui.student

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ImageHelper
import com.example.data.TxStatus
import com.example.data.TxType
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.ui.components.BadgeTone
import com.example.ui.components.DisclosureBanner
import com.example.ui.components.MetricCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.toneForStatus
import com.example.ui.theme.AmberPending
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoBright

@Composable
fun StudentWalletScreen(
    profile: UserProfile?,
    commissionPercent: Double,
    transactions: List<WalletTransaction>,
    onSubmitWithdrawal: (Double, String, Boolean) -> Unit,
    onToast: (String) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var payoutDetails by remember { mutableStateOf("") }
    var guardianChecked by remember { mutableStateOf(false) }

    val available = profile?.walletAvailable ?: 0.0
    val pending = profile?.walletPending ?: 0.0
    val totalEarned = profile?.walletTotalEarned ?: 0.0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("My Wallet & Earnings", style = MaterialTheme.typography.headlineSmall)
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    title = "Available",
                    value = ImageHelper.formatInr(available),
                    icon = Icons.Outlined.AccountBalanceWallet,
                    accent = EmeraldSuccess,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Pending",
                    value = ImageHelper.formatInr(pending),
                    icon = Icons.Outlined.HourglassTop,
                    accent = AmberPending,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            MetricCard(
                title = "Total Earned (All Time)",
                value = ImageHelper.formatInr(totalEarned),
                icon = Icons.Outlined.TrendingUp,
                accent = IndigoBright,
                subtitle = "Platform fee on withdrawals: ${commissionPercent}%"
            )
        }
        item {
            DisclosureBanner(
                text = "Zero student registration fee. Earnings come strictly from approved completed work projects — no guaranteed income. Students under 18 require guardian supervision for withdrawals.",
                tone = BadgeTone.PENDING
            )
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Request Withdrawal", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Amount (₹, min ₹100)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("withdrawal_amount_input")
                    )
                    OutlinedTextField(
                        value = payoutDetails,
                        onValueChange = { payoutDetails = it },
                        label = { Text("Verified UPI ID or Bank Account + IFSC") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("withdrawal_details_input")
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = guardianChecked, onCheckedChange = { guardianChecked = it })
                        Text(
                            "I confirm this payout account is legally eligible and supervised by a guardian (required if under 18).",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Button(
                        onClick = {
                            val amt = amountText.toDoubleOrNull() ?: 0.0
                            when {
                                amt < 100.0 -> onToast("Minimum withdrawal is ₹100.")
                                payoutDetails.isBlank() -> onToast("Enter your verified UPI ID or Bank details.")
                                !guardianChecked -> onToast("Please confirm guardian supervision.")
                                else -> {
                                    onSubmitWithdrawal(amt, payoutDetails, true)
                                    amountText = ""
                                    payoutDetails = ""
                                    guardianChecked = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("submit_withdrawal_button")
                    ) { Text("Submit Withdrawal Request") }
                }
            }
        }
        item { Text("Transaction Receipts", style = MaterialTheme.typography.titleMedium) }
        items(transactions, key = { it.id.ifBlank { it.description } }) { tx ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(TxType.fromRaw(tx.txType).label, style = MaterialTheme.typography.titleSmall)
                        StatusBadge(TxStatus.fromRaw(tx.status).label, toneForStatus(tx.status))
                    }
                    Text(tx.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "Gross: ${ImageHelper.formatInr(tx.amountInr)} • Fee: ${ImageHelper.formatInr(tx.commissionInr)} • Net: ${ImageHelper.formatInr(tx.netAmountInr)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (tx.utr.isNotBlank()) {
                        Text("UTR: ${tx.utr}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
