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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.example.data.ALL_BOARDS
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.ui.components.BadgeTone
import com.example.ui.components.PhotoPickerField
import com.example.ui.components.StatusBadge
import com.example.ui.theme.RoseError

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    userEmail: String,
    isEmailVerified: Boolean,
    isTrueAdmin: Boolean,
    activeRole: UserRole,
    demoMode: Boolean,
    onSwitchRole: (UserRole) -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onSeedDemoData: () -> Unit,
    onSaveProfile: (UserProfile) -> Unit,
    onSignOut: () -> Unit,
    onToast: (String) -> Unit
) {
    var fullName by remember(profile) { mutableStateOf(profile?.fullName.orEmpty()) }
    var classLevel by remember(profile) { mutableIntStateOf(profile?.classLevel ?: 10) }
    var board by remember(profile) { mutableStateOf(profile?.board ?: "CBSE") }
    var schoolName by remember(profile) { mutableStateOf(profile?.schoolName.orEmpty()) }
    var city by remember(profile) { mutableStateOf(profile?.city.orEmpty()) }
    var photoData by remember(profile) { mutableStateOf(profile?.photoData.orEmpty()) }
    var companyName by remember(profile) { mutableStateOf(profile?.companyName.orEmpty()) }
    var businessName by remember(profile) { mutableStateOf(profile?.businessName.orEmpty()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Profile & Role Switch", style = MaterialTheme.typography.headlineSmall)
                StatusBadge(
                    label = if (isEmailVerified) "Email Verified" else "Unverified",
                    tone = if (isEmailVerified) BadgeTone.SUCCESS else BadgeTone.PENDING
                )
            }
            Text(userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Switch Active Workspace Role", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        UserRole.entries.forEach { role ->
                            FilterChip(
                                selected = activeRole == role,
                                onClick = { onSwitchRole(role) },
                                label = {
                                    Text(
                                        if (role == UserRole.ADMIN && !isTrueAdmin) "Admin (Restricted)"
                                        else role.label
                                    )
                                },
                                modifier = Modifier.testTag("switch_role_${role.name.lowercase()}")
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Demo Sandbox Tools", style = MaterialTheme.typography.titleSmall)
                            Text("Quickly load sample Work Hub projects & posts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = demoMode, onCheckedChange = onToggleDemoMode)
                    }
                    if (demoMode) {
                        OutlinedButton(
                            onClick = onSeedDemoData,
                            modifier = Modifier.fillMaxWidth().testTag("seed_demo_data_button")
                        ) {
                            Icon(Icons.Outlined.Science, null)
                            Text(" Seed Sample Projects & Community Posts")
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Account Details", style = MaterialTheme.typography.titleMedium)
                    PhotoPickerField("Profile Photo", photoData, { photoData = it }, onToast, circular = true)
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (6..12).forEach { cls ->
                            FilterChip(selected = classLevel == cls, onClick = { classLevel = cls }, label = { Text("Class $cls") })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ALL_BOARDS.forEach { b ->
                            FilterChip(selected = board == b, onClick = { board = b }, label = { Text(b) })
                        }
                    }
                    OutlinedTextField(value = schoolName, onValueChange = { schoolName = it }, label = { Text("School Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = companyName, onValueChange = { companyName = it }, label = { Text("Company Name (for Company role)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = businessName, onValueChange = { businessName = it }, label = { Text("Advertiser Brand Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (profile != null) {
                                onSaveProfile(
                                    profile.copy(
                                        fullName = fullName,
                                        classLevel = classLevel,
                                        board = board,
                                        schoolName = schoolName,
                                        city = city,
                                        photoData = photoData,
                                        companyName = companyName,
                                        businessName = businessName
                                    )
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("save_profile_button")
                    ) { Text("Save Profile") }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseError),
                modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, null)
                Text(" Sign Out")
            }
        }
    }
}
