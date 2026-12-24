package com.example.ui.student

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AdCampaign
import com.example.data.ExamCountdown
import com.example.data.ImageHelper
import com.example.data.StudyTask
import com.example.data.TimetableSlot
import com.example.data.UserProfile
import com.example.ui.components.BadgeTone
import com.example.ui.components.DisclosureBanner
import com.example.ui.components.MetricCard
import com.example.ui.components.SponsoredAdCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberPending
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoBright
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.RoleCompany
import java.util.concurrent.TimeUnit

@Composable
fun HomeScreen(
    profile: UserProfile?,
    fallbackName: String,
    slots: List<TimetableSlot>,
    exams: List<ExamCountdown>,
    tasks: List<StudyTask>,
    approvedAds: List<AdCampaign>,
    onNavigate: (String) -> Unit
) {
    val homeAd = approvedAds.firstOrNull {
        it.targetSection == "Home Banner" || it.targetSection == "Featured Placement"
    }
    val completedTasks = tasks.count { it.completed }
    val nextExam = exams.minByOrNull { it.examDateMillis }
    val daysToExam = nextExam?.let {
        TimeUnit.MILLISECONDS.toDays((it.examDateMillis - System.currentTimeMillis()).coerceAtLeast(0L))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(listOf(IndigoPrimary, IndigoBright, EmeraldSuccess))
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Namaste, ${profile?.fullName?.ifBlank { fallbackName } ?: fallbackName}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Class ${profile?.classLevel ?: 10} • ${profile?.board ?: "CBSE"}" +
                                (if (!profile?.schoolName.isNullOrBlank()) " • ${profile?.schoolName}" else ""),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusBadge(
                                label = "Wallet ${ImageHelper.formatInr(profile?.walletAvailable ?: 0.0)}",
                                tone = BadgeTone.SUCCESS
                            )
                            if (nextExam != null && daysToExam != null) {
                                StatusBadge(
                                    label = "${nextExam.examName}: ${daysToExam}d left",
                                    tone = BadgeTone.PENDING
                                )
                            }
                        }
                    }
                }
            }
        }

        if (homeAd != null) {
            item {
                SponsoredAdCard(ad = homeAd)
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    title = "Daily Tasks",
                    value = "$completedTasks/${tasks.size}",
                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                    accent = IndigoBright,
                    subtitle = "Completed today",
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Timetable Slots",
                    value = "${slots.size}",
                    icon = Icons.Outlined.Schedule,
                    accent = EmeraldSuccess,
                    subtitle = "Active schedule",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Text(
                text = "Quick Modules",
                style = MaterialTheme.typography.titleMedium
            )
        }

        item {
            val actions = listOf(
                Triple("Study Planner", "study", Icons.AutoMirrored.Outlined.MenuBook to IndigoBright),
                Triple("Diet Planner", "diet", Icons.Outlined.Restaurant to EmeraldSuccess),
                Triple("Sports & PRs", "sports", Icons.Outlined.DirectionsRun to AmberPending),
                Triple("Community", "community", Icons.Outlined.Forum to IndigoPrimary),
                Triple("Work Hub", "work", Icons.Outlined.WorkOutline to RoleCompany),
                Triple("My Wallet", "wallet", Icons.Outlined.AccountBalanceWallet to EmeraldSuccess),
                Triple("Career & Skills", "career", Icons.Outlined.RocketLaunch to IndigoBright),
                Triple("Tools & Vault", "tools", Icons.Outlined.Build to AmberPending)
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                actions.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { (label, route, iconPair) ->
                            QuickActionTile(
                                label = label,
                                icon = iconPair.first,
                                accent = iconPair.second,
                                onClick = { onNavigate(route) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_tile_$route")
                            )
                        }
                    }
                }
            }
        }

        if (slots.isNotEmpty()) {
            item {
                Text(text = "Today's Next Slots", style = MaterialTheme.typography.titleMedium)
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        slots.take(3).forEach { slot ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(slot.subject, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${slot.startTime} – ${slot.endTime}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusBadge(label = slot.source, tone = BadgeTone.PRIMARY)
                            }
                        }
                    }
                }
            }
        }

        item {
            DisclosureBanner(
                text = "100% Free for Students — Zero Registration Fee. Optional Custom Timetable service and Work Hub project payouts are transparently tracked.",
                tone = BadgeTone.PRIMARY
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
            }
            Text(text = label, style = MaterialTheme.typography.titleSmall, maxLines = 1)
        }
    }
}
