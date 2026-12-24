package com.example.ui.student

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ALL_BOARDS
import com.example.data.ALL_TARGET_EXAMS
import com.example.data.ImageHelper
import com.example.data.OrderStatus
import com.example.data.PackageOption
import com.example.data.PaymentQrConfig
import com.example.data.TimetableOrder
import com.example.data.UserProfile
import com.example.data.decodeTimetableSlot
import com.example.ui.components.QrPaymentSection
import com.example.ui.components.StatusBadge
import com.example.ui.components.toneForStatus

@Composable
fun CustomTimetableOrderSection(
    profile: UserProfile?,
    packages: List<PackageOption>,
    qrConfig: PaymentQrConfig,
    myOrders: List<TimetableOrder>,
    onSubmitOrder: (TimetableOrder) -> Unit,
    onApplyDeliveredSlots: (List<String>) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var classLevel by remember { mutableIntStateOf(profile?.classLevel ?: 10) }
    var board by remember { mutableStateOf(profile?.board ?: "CBSE") }
    var schoolTimings by remember { mutableStateOf("8:00 AM - 2:00 PM") }
    var coachingTimings by remember { mutableStateOf("4:00 PM - 6:30 PM") }
    var weakSubjects by remember { mutableStateOf("") }
    var strongSubjects by remember { mutableStateOf("") }
    var targetExam by remember { mutableStateOf("Board Exam") }
    var sportsSleep by remember { mutableStateOf("1 hr sports, 7.5 hrs sleep") }
    var selectedPkg by remember(packages) { mutableStateOf(packages.firstOrNull() ?: PackageOption("basic", "Basic Weekly Plan", 99.0)) }
    var utr by remember { mutableStateOf("") }
    var screenshotData by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Order Custom Timetable", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Submit your schedule requirements and pay securely via Admin UPI QR.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("1. Student Requirements", style = MaterialTheme.typography.titleMedium)

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (6..12).forEach { cls ->
                            FilterChip(
                                selected = classLevel == cls,
                                onClick = { classLevel = cls },
                                label = { Text("Class $cls") }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ALL_BOARDS.forEach { b ->
                            FilterChip(selected = board == b, onClick = { board = b }, label = { Text(b) })
                        }
                    }

                    OutlinedTextField(
                        value = schoolTimings, onValueChange = { schoolTimings = it },
                        label = { Text("School Timings") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = coachingTimings, onValueChange = { coachingTimings = it },
                        label = { Text("Coaching Timings (or None)") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = weakSubjects, onValueChange = { weakSubjects = it },
                        label = { Text("Weak Subjects") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = strongSubjects, onValueChange = { strongSubjects = it },
                        label = { Text("Strong Subjects") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ALL_TARGET_EXAMS.forEach { ex ->
                            FilterChip(selected = targetExam == ex, onClick = { targetExam = ex }, label = { Text(ex) })
                        }
                    }

                    OutlinedTextField(
                        value = sportsSleep, onValueChange = { sportsSleep = it },
                        label = { Text("Daily Sports / Sleep Hours") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            Text("2. Select Package", style = MaterialTheme.typography.titleMedium)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                packages.forEach { pkg ->
                    val selected = selectedPkg.id == pkg.id
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { selectedPkg = pkg }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pkg.name, style = MaterialTheme.typography.titleSmall)
                                if (pkg.description.isNotBlank()) {
                                    Text(pkg.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text(
                                ImageHelper.formatInr(pkg.priceInr),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        item {
            QrPaymentSection(
                qrConfig = qrConfig,
                amountInr = selectedPkg.priceInr,
                utr = utr,
                onUtrChange = { utr = it },
                screenshotData = screenshotData,
                onScreenshotSelected = { screenshotData = it },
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
                    if (!ImageHelper.isValidUtr(utr)) {
                        onToast("Enter a valid 12-digit numeric UTR ID.")
                        return@Button
                    }
                    onSubmitOrder(
                        TimetableOrder(
                            studentName = profile?.fullName?.ifBlank { "Student" } ?: "Student",
                            classLevel = classLevel,
                            board = board,
                            schoolTimings = schoolTimings,
                            coachingTimings = coachingTimings,
                            weakSubjects = weakSubjects,
                            strongSubjects = strongSubjects,
                            targetExam = targetExam,
                            sportsSleepHours = sportsSleep,
                            packageName = selectedPkg.name,
                            amountInr = selectedPkg.priceInr,
                            utr = utr.trim(),
                            screenshotData = screenshotData
                        )
                    )
                    utr = ""
                    screenshotData = ""
                },
                modifier = Modifier.fillMaxWidth().testTag("submit_timetable_order_button")
            ) {
                Text("Submit Order (${ImageHelper.formatInr(selectedPkg.priceInr)})")
            }
        }

        if (myOrders.isNotEmpty()) {
            item {
                Text("My Orders", style = MaterialTheme.typography.titleLarge)
            }
            items(myOrders, key = { it.id.ifBlank { it.utr } }) { order ->
                val statusEnum = OrderStatus.fromRaw(order.status)
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(order.packageName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            StatusBadge(statusEnum.label, toneForStatus(order.status))
                        }
                        Text(
                            "Class ${order.classLevel} • ${order.board} • Target: ${order.targetExam} • UTR: ${order.utr}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (order.adminNotes.isNotBlank()) {
                            Text("Admin note: ${order.adminNotes}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (statusEnum == OrderStatus.DELIVERED && order.deliveredSlots.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                order.deliveredSlots.forEach { encoded ->
                                    val slot = decodeTimetableSlot(encoded)
                                    Text(
                                        "• ${slot.startTime}–${slot.endTime}: ${slot.subject} ${if (slot.notes.isNotBlank()) "(${slot.notes})" else ""}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { onApplyDeliveredSlots(order.deliveredSlots) },
                                modifier = Modifier.fillMaxWidth().testTag("apply_delivered_timetable_button")
                            ) {
                                Text("Apply to My Daily Planner")
                            }
                        }
                    }
                }
            }
        }
    }
}
