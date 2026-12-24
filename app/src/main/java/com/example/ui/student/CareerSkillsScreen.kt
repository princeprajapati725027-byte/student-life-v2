package com.example.ui.student

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CAREER_CATEGORIES
import com.example.data.CAREER_TRACKS
import com.example.data.CareerProgress
import com.example.data.CareerTrack
import com.example.ui.components.BadgeTone
import com.example.ui.components.DisclosureBanner
import com.example.ui.components.MetricCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoBright

@Composable
fun CareerSkillsScreen(
    progressList: List<CareerProgress>,
    onToggleStep: (trackId: String, step: String) -> Unit,
    onSaveNotes: (trackId: String, notes: String) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf("All") }
    var expandedTrackId by remember { mutableStateOf<String?>(CAREER_TRACKS.first().id) }

    val filteredTracks = remember(selectedCategory) {
        if (selectedCategory == "All") CAREER_TRACKS
        else CAREER_TRACKS.filter { it.category == selectedCategory }
    }
    val progressByTrack = remember(progressList) { progressList.associateBy { it.trackId } }
    val totalSteps = CAREER_TRACKS.sumOf { it.checklistItems.size }
    val doneSteps = CAREER_TRACKS.sumOf { track ->
        val saved = progressByTrack[track.id]?.completedSteps.orEmpty().toSet()
        track.checklistItems.count { it in saved }
    }
    val startedTracks = progressList.count { it.completedSteps.isNotEmpty() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Career & Skills Hub", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Verified roadmaps for Defence, Civil Services, STEM, Business & practical life skills.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricCard(
                    title = "Active Tracks",
                    value = "$startedTracks/${CAREER_TRACKS.size}",
                    icon = Icons.Outlined.RocketLaunch,
                    accent = IndigoBright,
                    subtitle = "Progress synced",
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Milestones Done",
                    value = "$doneSteps/$totalSteps",
                    icon = Icons.Outlined.School,
                    accent = EmeraldSuccess,
                    subtitle = "Checklist items",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CAREER_CATEGORIES.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        modifier = Modifier.testTag("career_cat_${cat.lowercase().replace(" ", "_").replace("&", "and")}")
                    )
                }
            }
        }

        items(filteredTracks, key = { it.id }) { track ->
            val progress = progressByTrack[track.id]
            val expanded = expandedTrackId == track.id
            CareerTrackCard(
                track = track,
                completedSteps = progress?.completedSteps.orEmpty().toSet(),
                savedNotes = progress?.notes.orEmpty(),
                expanded = expanded,
                onToggleExpand = {
                    expandedTrackId = if (expanded) null else track.id
                },
                onToggleStep = { step -> onToggleStep(track.id, step) },
                onSaveNotes = { notes -> onSaveNotes(track.id, notes) },
                onOpenUrl = { url ->
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        onToast("Unable to open link: $url")
                    }
                }
            )
        }

        item {
            DisclosureBanner(
                text = "Always verify final exam dates, age limits & eligibility on the official government/NTA portals linked inside each roadmap.",
                tone = BadgeTone.PRIMARY
            )
        }
    }
}

@Composable
private fun CareerTrackCard(
    track: CareerTrack,
    completedSteps: Set<String>,
    savedNotes: String,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleStep: (String) -> Unit,
    onSaveNotes: (String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val doneCount = track.checklistItems.count { it in completedSteps }
    val ratio = if (track.checklistItems.isEmpty()) 0f else doneCount.toFloat() / track.checklistItems.size.toFloat()
    var notesDraft by remember(track.id, savedNotes) { mutableStateOf(savedNotes) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(14.dp)
                    .testTag("career_track_${track.id}"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusBadge(track.badge, if (doneCount > 0) BadgeTone.SUCCESS else BadgeTone.PRIMARY)
                        Text(
                            "$doneCount/${track.checklistItems.size} done",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(track.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse roadmap" else "Expand roadmap",
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider()

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Eligibility & Age/Class", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            Text(track.eligibility, style = MaterialTheme.typography.bodySmall)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Exam Pattern / Path", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            Text(track.examPattern, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Text("Step-by-Step Roadmap", style = MaterialTheme.typography.titleSmall)
                    track.roadmapSteps.forEachIndexed { idx, step ->
                        Text("${idx + 1}. $step", style = MaterialTheme.typography.bodySmall)
                    }

                    Text("Interactive Syllabus Checklist", style = MaterialTheme.typography.titleSmall)
                    track.checklistItems.forEach { item ->
                        val checked = item in completedSteps
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleStep(item) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggleStep(item) },
                                modifier = Modifier.testTag("career_chk_${track.id}_${item.hashCode()}")
                            )
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Text("Free Official Resources", style = MaterialTheme.typography.titleSmall)
                    track.freeResources.forEach { res ->
                        OutlinedButton(
                            onClick = { onOpenUrl(res.url) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("  ${res.label}", maxLines = 1)
                        }
                    }

                    OutlinedTextField(
                        value = notesDraft,
                        onValueChange = { notesDraft = it },
                        label = { Text("Personal Preparation Notes") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(
                        onClick = { onSaveNotes(notesDraft) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Save Notes")
                    }
                }
            }
        }
    }
}
