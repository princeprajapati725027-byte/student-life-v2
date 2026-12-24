package com.example.ui.advertiser

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CallEnd
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AD_SECTIONS
import com.example.data.AdCampaign
import com.example.data.AdMessage
import com.example.data.AdStatus
import com.example.data.AdThread
import com.example.data.ImageHelper
import com.example.data.PackageOption
import com.example.data.PaymentQrConfig
import com.example.data.UserProfile
import com.example.ui.components.BadgeTone
import com.example.ui.components.Base64ImagePreview
import com.example.ui.components.DisclosureBanner
import com.example.ui.components.PhotoPickerField
import com.example.ui.components.QrPaymentSection
import com.example.ui.components.StatusBadge
import com.example.ui.components.toneForStatus
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.RoseError
import kotlinx.coroutines.delay

/**
 * Agora-ready call integration hook. Plug Agora RTC token / App ID here when ready for live VoIP.
 */
interface CallSessionHook {
    fun onCallStarted(channelId: String, isVideo: Boolean)
    fun onCallEnded(channelId: String)
}

@Composable
fun AdvertiserDashboardScreen(
    currentUserId: String,
    profile: UserProfile?,
    adPackages: List<PackageOption>,
    myAds: List<AdCampaign>,
    thread: AdThread?,
    messages: List<AdMessage>,
    qrConfig: PaymentQrConfig,
    onSubmitAd: (AdCampaign) -> Unit,
    onSendMessage: (String, String, String, String) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val tabs = listOf("Submit Ad", "My Campaigns", "Admin Chat & Calls")
    var selectedTab by remember { mutableIntStateOf(0) }
    var activeCallType by remember { mutableStateOf<String?>(null) } // "Audio" or "Video"
    val brandName = profile?.businessName?.ifBlank { profile.fullName } ?: "Partner Brand"

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Advertiser Hub", style = MaterialTheme.typography.headlineSmall)
                Text(brandName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            StatusBadge(
                label = if (thread?.callApproved == true) "Calls Unlocked" else "Calls Locked",
                tone = if (thread?.callApproved == true) BadgeTone.SUCCESS else BadgeTone.PENDING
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
                var desc by remember { mutableStateOf("") }
                var imageData by remember { mutableStateOf("") }
                var targetSection by remember { mutableStateOf(AD_SECTIONS.first()) }
                var selectedPkg by remember(adPackages) { mutableStateOf(adPackages.firstOrNull() ?: PackageOption("home", "Home Banner", 499.0)) }
                var utr by remember { mutableStateOf("") }
                var screenshot by remember { mutableStateOf("") }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Ad Details", style = MaterialTheme.typography.titleMedium)
                                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Ad Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description / Call to Action") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                                PhotoPickerField("Ad Creative Banner (PNG/JPG/WEBP)", imageData, { imageData = it }, onToast)
                                Text("Target App Section", style = MaterialTheme.typography.labelLarge)
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AD_SECTIONS.forEach { sec ->
                                        FilterChip(selected = targetSection == sec, onClick = { targetSection = sec }, label = { Text(sec) })
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text("Select Ad Package", style = MaterialTheme.typography.titleMedium)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            adPackages.forEach { pkg ->
                                val selected = selectedPkg.id == pkg.id
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            RoundedCornerShape(14.dp)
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
                                            Text(pkg.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(ImageHelper.formatInr(pkg.priceInr), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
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
                                when {
                                    title.isBlank() -> onToast("Enter an ad title.")
                                    !ImageHelper.isValidUtr(utr) -> onToast("Enter a valid 12-digit UTR ID.")
                                    else -> {
                                        onSubmitAd(
                                            AdCampaign(
                                                advertiserName = brandName,
                                                title = title,
                                                description = desc,
                                                imageData = imageData,
                                                targetSection = targetSection,
                                                packageName = selectedPkg.name,
                                                amountInr = selectedPkg.priceInr,
                                                utr = utr.trim(),
                                                screenshotData = screenshot
                                            )
                                        )
                                        title = ""
                                        desc = ""
                                        imageData = ""
                                        utr = ""
                                        screenshot = ""
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("submit_ad_button")
                        ) {
                            Icon(Icons.Outlined.Campaign, null)
                            Text(" Submit Ad (${ImageHelper.formatInr(selectedPkg.priceInr)})")
                        }
                    }
                }
            }

            1 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(myAds, key = { it.id.ifBlank { it.utr } }) { ad ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(ad.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                StatusBadge(AdStatus.fromRaw(ad.status).label, toneForStatus(ad.status))
                            }
                            if (ad.imageData.isNotBlank()) {
                                Base64ImagePreview(
                                    base64 = ad.imageData,
                                    contentDescription = ad.title,
                                    modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(10.dp))
                                )
                            }
                            Text(
                                "${ad.targetSection} • ${ad.packageName} • ${ImageHelper.formatInr(ad.amountInr)} • UTR ${ad.utr}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            2 -> {
                val callsUnlocked = thread?.callApproved == true
                var draft by remember { mutableStateOf("") }
                Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!callsUnlocked) {
                        DisclosureBanner(
                            text = "Calls unlock only after Admin approval. Please message the Admin below to request an Audio or Video call.",
                            tone = BadgeTone.PENDING
                        )
                    } else {
                        DisclosureBanner(
                            text = "Admin approved Audio & Video calls for your account! Tap a call button to start.",
                            tone = BadgeTone.SUCCESS
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { activeCallType = "Audio" },
                            enabled = callsUnlocked,
                            modifier = Modifier.weight(1f).testTag("advertiser_audio_call_button")
                        ) {
                            Icon(if (callsUnlocked) Icons.Outlined.Call else Icons.Outlined.Lock, null, modifier = Modifier.size(18.dp))
                            Text(" Audio Call")
                        }
                        Button(
                            onClick = { activeCallType = "Video" },
                            enabled = callsUnlocked,
                            modifier = Modifier.weight(1f).testTag("advertiser_video_call_button")
                        ) {
                            Icon(if (callsUnlocked) Icons.Outlined.Videocam else Icons.Outlined.Lock, null, modifier = Modifier.size(18.dp))
                            Text(" Video Call")
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(messages, key = { it.id.ifBlank { "${it.senderId}_${it.text}" } }) { msg ->
                            val mine = msg.senderRole == "ADVERTISER"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    color = if (mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            msg.senderName.ifBlank { msg.senderRole },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (mine) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            msg.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (mine) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            placeholder = { Text("Message Admin about your campaign...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (draft.isNotBlank()) {
                                    onSendMessage(currentUserId, brandName, "ADVERTISER", draft)
                                    draft = ""
                                }
                            },
                            modifier = Modifier.testTag("send_ad_message_button")
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Send")
                        }
                    }
                }
            }
        }
    }

    activeCallType?.let { callType ->
        ActiveCallDialog(
            callType = callType,
            peerName = "Student Life Admin",
            channelId = "adv_$currentUserId",
            onEnd = { activeCallType = null }
        )
    }
}

@Composable
private fun ActiveCallDialog(
    callType: String,
    peerName: String,
    channelId: String,
    onEnd: () -> Unit
) {
    var seconds by remember { mutableIntStateOf(0) }
    var muted by remember { mutableStateOf(false) }
    var videoOff by remember { mutableStateOf(callType != "Video") }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            seconds += 1
        }
    }

    AlertDialog(
        onDismissRequest = onEnd,
        title = { Text("$callType Call • $peerName") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(92.dp).clip(CircleShape).background(IndigoPrimary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (callType == "Video" && !videoOff) Icons.Outlined.Videocam else Icons.Outlined.Call,
                        contentDescription = null,
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(40.dp)
                    )
                }
                Text(
                    String.format("%02d:%02d", seconds / 60, seconds % 60),
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    "Agora-ready room: $channelId\n(Connect Agora App ID/token for live RTC media)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { muted = !muted }) {
                        Icon(if (muted) Icons.Outlined.MicOff else Icons.Outlined.Mic, null)
                        Text(if (muted) " Unmute" else " Mute")
                    }
                    if (callType == "Video") {
                        OutlinedButton(onClick = { videoOff = !videoOff }) {
                            Icon(if (videoOff) Icons.Outlined.VideocamOff else Icons.Outlined.Videocam, null)
                            Text(if (videoOff) " Cam Off" else " Cam On")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onEnd,
                colors = ButtonDefaults.buttonColors(containerColor = RoseError)
            ) {
                Icon(Icons.Outlined.CallEnd, null)
                Text(" End Call")
            }
        },
        dismissButton = {}
    )
}
