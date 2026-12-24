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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ALL_SKILLS
import com.example.data.ApplicationStatus
import com.example.data.ImageHelper
import com.example.data.UserProfile
import com.example.data.WorkApplication
import com.example.data.WorkProject
import com.example.ui.components.BadgeTone
import com.example.ui.components.DisclosureBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.VerifiedInlineTag
import com.example.ui.components.toneForStatus

@Composable
fun WorkHubScreen(
    profile: UserProfile?,
    projects: List<WorkProject>,
    myApplications: List<WorkApplication>,
    onSaveSkillProfile: (UserProfile) -> Unit,
    onApply: (WorkProject, String, String) -> Unit
) {
    val tabs = listOf("Opportunities", "My Applications", "Skill Profile")
    var selectedTab by remember { mutableIntStateOf(0) }
    var applyTarget by remember { mutableStateOf<WorkProject?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                FilterChip(selected = selectedTab == idx, onClick = { selectedTab = idx }, label = { Text(label) })
            }
        }

        when (selectedTab) {
            0 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    DisclosureBanner(
                        text = "100% Free for Students — Zero Registration Fee. Earnings depend on approved project completion (no guaranteed income).",
                        tone = BadgeTone.SUCCESS
                    )
                }
                if (projects.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.WorkOutline,
                            title = "No open projects right now",
                            subtitle = "Companies post live projects from the Company Dashboard. You can also seed demo samples in Profile."
                        )
                    }
                } else {
                    items(projects, key = { it.id.ifBlank { it.title } }) { project ->
                        val alreadyApplied = myApplications.any { it.projectId == project.id }
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(project.companyName, style = MaterialTheme.typography.labelLarge)
                                        if (project.companyVerified) VerifiedInlineTag("Verified")
                                    }
                                    StatusBadge(ImageHelper.formatInr(project.budgetInr), BadgeTone.SUCCESS)
                                }
                                Text(project.title, style = MaterialTheme.typography.titleMedium)
                                if (project.description.isNotBlank()) {
                                    Text(project.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StatusBadge(project.category, BadgeTone.PRIMARY)
                                    project.requiredSkills.forEach { skill ->
                                        StatusBadge(skill, BadgeTone.NEUTRAL)
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Deadline: ${project.deadline}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Button(
                                        onClick = { applyTarget = project },
                                        enabled = !alreadyApplied && project.status == "OPEN",
                                        modifier = Modifier.testTag("apply_project_button")
                                    ) {
                                        Text(if (alreadyApplied) "Applied" else if (project.status != "OPEN") project.status else "Apply Now")
                                    }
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
                items(myApplications, key = { it.id.ifBlank { it.projectId } }) { app ->
                    val status = ApplicationStatus.fromRaw(app.status)
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(app.projectTitle.ifBlank { "Project" }, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                StatusBadge(status.label, toneForStatus(app.status))
                            }
                            Text("Budget: ${ImageHelper.formatInr(app.budgetInr)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            Text("Pitch: ${app.pitch}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            2 -> {
                var selectedSkills by remember(profile) { mutableStateOf(profile?.skills?.toSet() ?: emptySet()) }
                var bio by remember(profile) { mutableStateOf(profile?.bio.orEmpty()) }
                var portfolio by remember(profile) { mutableStateOf(profile?.portfolioLinks?.joinToString("\n").orEmpty()) }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("My Skill Profile & Portfolio", style = MaterialTheme.typography.titleMedium)
                                Text("Select Skills", style = MaterialTheme.typography.labelLarge)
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
                                OutlinedTextField(
                                    value = bio, onValueChange = { bio = it },
                                    label = { Text("Short Bio") }, minLines = 3, modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = portfolio, onValueChange = { portfolio = it },
                                    label = { Text("Portfolio Links (one per line)") }, minLines = 2, modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        if (profile != null) {
                                            onSaveSkillProfile(
                                                profile.copy(
                                                    skills = selectedSkills.toList(),
                                                    bio = bio,
                                                    portfolioLinks = portfolio.lines().map { it.trim() }.filter { it.isNotBlank() }
                                                )
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Save Skill Profile") }
                            }
                        }
                    }
                }
            }
        }
    }

    applyTarget?.let { project ->
        var pitch by remember { mutableStateOf("") }
        var portfolio by remember { mutableStateOf(profile?.portfolioLinks?.firstOrNull().orEmpty()) }
        AlertDialog(
            onDismissRequest = { applyTarget = null },
            title = { Text("Apply: ${project.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = pitch, onValueChange = { pitch = it }, label = { Text("Why are you a great fit?") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = portfolio, onValueChange = { portfolio = it }, label = { Text("Portfolio Link (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (pitch.isNotBlank()) {
                        onApply(project, pitch, portfolio)
                        applyTarget = null
                    }
                }) { Text("Submit Application") }
            },
            dismissButton = { TextButton(onClick = { applyTarget = null }) { Text("Cancel") } }
        )
    }
}
