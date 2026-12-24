package com.example.ui.student

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.AdCampaign
import com.example.data.ExamCountdown
import com.example.data.ImageHelper
import com.example.data.PackageOption
import com.example.data.PaymentQrConfig
import com.example.data.StudyMaterial
import com.example.data.StudyTask
import com.example.data.TimetableOrder
import com.example.data.TimetableSlot
import com.example.data.UserProfile
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SponsoredAdCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoBright
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import java.util.concurrent.TimeUnit

@Composable
fun StudyPlannerScreen(
    profile: UserProfile?,
    slots: List<TimetableSlot>,
    exams: List<ExamCountdown>,
    tasks: List<StudyTask>,
    materials: List<StudyMaterial>,
    orders: List<TimetableOrder>,
    packages: List<PackageOption>,
    qrConfig: PaymentQrConfig,
    approvedAds: List<AdCampaign>,
    onAddSlot: (TimetableSlot) -> Unit,
    onDeleteSlot: (String) -> Unit,
    onAddExam: (String, Long) -> Unit,
    onDeleteExam: (String) -> Unit,
    onAddTask: (String, String) -> Unit,
    onToggleTask: (String, Boolean) -> Unit,
    onDeleteTask: (String) -> Unit,
    onSubmitOrder: (TimetableOrder) -> Unit,
    onApplyDeliveredSlots: (List<String>) -> Unit,
    onToast: (String) -> Unit
) {
    val tabs = listOf("Timetable", "Pomodoro", "Tasks", "Exams", "Materials", "Custom Plan")
    var selectedTab by remember { mutableIntStateOf(0) }
    val studyAd = approvedAds.firstOrNull {
        it.targetSection == "Study Section" || it.targetSection == "Featured Placement"
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { idx, title ->
                FilterChip(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    label = { Text(title) },
                    modifier = Modifier.testTag("study_tab_$idx")
                )
            }
        }

        when (selectedTab) {
            0 -> TimetableTab(slots, studyAd, onAddSlot, onDeleteSlot) { selectedTab = 5 }
            1 -> PomodoroTab()
            2 -> TasksTab(tasks, onAddTask, onToggleTask, onDeleteTask)
            3 -> ExamsTab(exams, onAddExam, onDeleteExam)
            4 -> MaterialsTab(materials, studyAd)
            5 -> CustomTimetableOrderSection(
                profile = profile,
                packages = packages,
                qrConfig = qrConfig,
                myOrders = orders,
                onSubmitOrder = onSubmitOrder,
                onApplyDeliveredSlots = {
                    onApplyDeliveredSlots(it)
                    selectedTab = 0
                },
                onToast = onToast
            )
        }
    }
}

@Composable
private fun TimetableTab(
    slots: List<TimetableSlot>,
    studyAd: AdCampaign?,
    onAddSlot: (TimetableSlot) -> Unit,
    onDeleteSlot: (String) -> Unit,
    onOpenOrder: () -> Unit
) {
    var start by remember { mutableStateOf("06:00 AM") }
    var end by remember { mutableStateOf("07:30 AM") }
    var subject by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (studyAd != null) {
            item { SponsoredAdCard(studyAd) }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Need a Personalized Timetable?", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Tailored to school, coaching, sports & exam target",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Button(onClick = onOpenOrder, modifier = Modifier.testTag("order_custom_tt_cta")) {
                        Icon(Icons.Outlined.WorkspacePremium, null, modifier = Modifier.size(16.dp))
                        Text(" Order")
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Add Daily Slot", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = start, onValueChange = { start = it },
                            label = { Text("Start") }, singleLine = true, modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = end, onValueChange = { end = it },
                            label = { Text("End") }, singleLine = true, modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = subject, onValueChange = { subject = it },
                        label = { Text("Subject / Activity") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes, onValueChange = { notes = it },
                        label = { Text("Topic / Notes (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (subject.isNotBlank()) {
                                onAddSlot(TimetableSlot(startTime = start, endTime = end, subject = subject, notes = notes, source = "Self"))
                                subject = ""
                                notes = ""
                            }
                        },
                        enabled = subject.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("add_slot_button")
                    ) {
                        Icon(Icons.Outlined.Add, null)
                        Text(" Add to Timetable")
                    }
                }
            }
        }
        if (slots.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Schedule,
                    title = "No timetable slots yet",
                    subtitle = "Add your own study slots above or order a custom Admin-crafted timetable."
                )
            }
        } else {
            items(slots, key = { it.id.ifBlank { "${it.startTime}_${it.subject}" } }) { slot ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(slot.subject, style = MaterialTheme.typography.titleMedium)
                                StatusBadge(
                                    slot.source,
                                    if (slot.source.contains("Admin", true)) BadgeTone.SUCCESS else BadgeTone.PRIMARY
                                )
                            }
                            Text(
                                "${slot.startTime} – ${slot.endTime}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (slot.notes.isNotBlank()) {
                                Text(slot.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { if (slot.id.isNotBlank()) onDeleteSlot(slot.id) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete slot")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PomodoroTab() {
    var isFocusMode by remember { mutableStateOf(true) }
    var isRunning by remember { mutableStateOf(false) }
    val totalSeconds = if (isFocusMode) 25 * 60 else 5 * 60
    var secondsLeft by remember { mutableIntStateOf(totalSeconds) }

    LaunchedEffect(isRunning, isFocusMode) {
        while (isRunning && secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
        if (secondsLeft == 0 && isRunning) {
            isRunning = false
            isFocusMode = !isFocusMode
            secondsLeft = if (isFocusMode) 25 * 60 else 5 * 60
        }
    }

    val mins = secondsLeft / 60
    val secs = secondsLeft % 60
    val progress = secondsLeft.toFloat() / totalSeconds.toFloat()
    val ringColor = if (isFocusMode) IndigoBright else EmeraldSuccess

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(
                selected = isFocusMode,
                onClick = { isFocusMode = true; isRunning = false; secondsLeft = 25 * 60 },
                label = { Text("Focus • 25 min") }
            )
            FilterChip(
                selected = !isFocusMode,
                onClick = { isFocusMode = false; isRunning = false; secondsLeft = 5 * 60 },
                label = { Text("Break • 5 min") }
            )
        }

        Box(modifier = Modifier.size(220.dp), contentAlignment = Alignment.Center) {
            val trackColor = MaterialTheme.colorScheme.surfaceVariant
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = String.format("%02d:%02d", mins, secs),
                    style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFamily),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isFocusMode) "Deep Study Session" else "Recharge Break",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = { isRunning = !isRunning },
                modifier = Modifier.testTag("pomodoro_toggle_button")
            ) {
                Icon(if (isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, null)
                Text(if (isRunning) " Pause" else " Start")
            }
            OutlinedButton(
                onClick = {
                    isRunning = false
                    secondsLeft = totalSeconds
                },
                modifier = Modifier.testTag("pomodoro_reset_button")
            ) {
                Icon(Icons.Outlined.Refresh, null)
                Text(" Reset")
            }
        }
    }
}

@Composable
private fun TasksTab(
    tasks: List<StudyTask>,
    onAddTask: (String, String) -> Unit,
    onToggleTask: (String, Boolean) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("Maths") }
    val doneCount = tasks.count { it.completed }
    val progress = if (tasks.isEmpty()) 0f else doneCount.toFloat() / tasks.size.toFloat()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Revision Progress", style = MaterialTheme.typography.titleSmall)
                        Text("$doneCount / ${tasks.size} done", style = MaterialTheme.typography.labelLarge, color = EmeraldSuccess)
                    }
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(8.dp))
                    OutlinedTextField(
                        value = title, onValueChange = { title = it },
                        label = { Text("Task / Chapter to revise") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = subject, onValueChange = { subject = it },
                            label = { Text("Subject") }, singleLine = true, modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (title.isNotBlank()) {
                                    onAddTask(title, subject)
                                    title = ""
                                }
                            },
                            enabled = title.isNotBlank()
                        ) { Text("Add") }
                    }
                }
            }
        }
        items(tasks, key = { it.id.ifBlank { it.title } }) { task ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = task.completed,
                        onCheckedChange = { if (task.id.isNotBlank()) onToggleTask(task.id, it) }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.bodyLarge,
                            textDecoration = if (task.completed) TextDecoration.LineThrough else null
                        )
                        Text(task.subject, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { if (task.id.isNotBlank()) onDeleteTask(task.id) }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete task")
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamsTab(
    exams: List<ExamCountdown>,
    onAddExam: (String, Long) -> Unit,
    onDeleteExam: (String) -> Unit
) {
    var examName by remember { mutableStateOf("") }
    var daysAhead by remember { mutableStateOf("30") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Add Exam Countdown", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = examName, onValueChange = { examName = it },
                        label = { Text("Exam Name (e.g., CBSE Boards, JEE Main)") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = daysAhead, onValueChange = { if (it.all(Char::isDigit)) daysAhead = it },
                        label = { Text("Days from today") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val d = daysAhead.toLongOrNull()?.coerceIn(1L, 730L) ?: 30L
                            if (examName.isNotBlank()) {
                                onAddExam(examName, System.currentTimeMillis() + TimeUnit.DAYS.toMillis(d))
                                examName = ""
                            }
                        },
                        enabled = examName.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add Countdown") }
                }
            }
        }
        items(exams, key = { it.id.ifBlank { it.examName } }) { exam ->
            val daysLeft = TimeUnit.MILLISECONDS.toDays((exam.examDateMillis - System.currentTimeMillis()).coerceAtLeast(0L))
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(exam.examName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Target: ${ImageHelper.formatShortDate(exam.examDateMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusBadge("$daysLeft days left", if (daysLeft <= 14) BadgeTone.ERROR else BadgeTone.PENDING)
                    IconButton(onClick = { if (exam.id.isNotBlank()) onDeleteExam(exam.id) }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete exam")
                    }
                }
            }
        }
    }
}

@Composable
private fun MaterialsTab(
    firestoreMaterials: List<StudyMaterial>,
    studyAd: AdCampaign?
) {
    val context = LocalContext.current
    var selectedClass by remember { mutableIntStateOf(0) } // 0 = All

    // Curated NCERT official links combined with Admin-added materials
    val defaults = remember {
        listOf(
            StudyMaterial("def_6", 6, "Maths & Science", "NCERT Class 6 Official Textbooks", "https://ncert.nic.in/textbook.php", "CBSE"),
            StudyMaterial("def_7", 7, "All Subjects", "NCERT Class 7 E-Textbooks", "https://ncert.nic.in/textbook.php", "CBSE"),
            StudyMaterial("def_8", 8, "Science & Maths", "NCERT Class 8 Revision Notes", "https://ncert.nic.in/textbook.php", "CBSE"),
            StudyMaterial("def_9", 9, "Maths & Science", "NCERT Class 9 Exemplar PDFs", "https://ncert.nic.in/exemplar-problems.php", "CBSE"),
            StudyMaterial("def_10", 10, "Board Prep", "CBSE Class 10 Sample Papers", "https://cbseacademic.nic.in/sqp_classx.html", "CBSE"),
            StudyMaterial("def_11", 11, "Physics & Chem", "NCERT Class 11 Official Portal", "https://ncert.nic.in/textbook.php", "CBSE"),
            StudyMaterial("def_12", 12, "Board & JEE/NEET", "CBSE Class 12 Sample Question Papers", "https://cbseacademic.nic.in/sqp_classxii.html", "CBSE")
        )
    }

    val combined = (firestoreMaterials + defaults).filter { selectedClass == 0 || it.classLevel == selectedClass }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (studyAd != null) {
            item { SponsoredAdCard(studyAd) }
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(selected = selectedClass == 0, onClick = { selectedClass = 0 }, label = { Text("All") })
                (6..12).forEach { cls ->
                    FilterChip(
                        selected = selectedClass == cls,
                        onClick = { selectedClass = cls },
                        label = { Text("Class $cls") }
                    )
                }
            }
        }
        items(combined, key = { it.id }) { mat ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusBadge("Class ${mat.classLevel}", BadgeTone.PRIMARY)
                            StatusBadge(mat.board, BadgeTone.NEUTRAL)
                        }
                        Text(mat.title, style = MaterialTheme.typography.titleSmall)
                        Text(mat.subject, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(mat.url)))
                        } catch (_: Exception) {
                        }
                    }) {
                        Icon(Icons.Outlined.OpenInNew, contentDescription = "Open material")
                    }
                }
            }
        }
    }
}
