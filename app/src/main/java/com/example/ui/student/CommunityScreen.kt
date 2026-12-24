package com.example.ui.student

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AdCampaign
import com.example.data.COMMUNITY_TOPICS
import com.example.data.CommunityComment
import com.example.data.CommunityPost
import com.example.data.REPORT_REASONS
import com.example.ui.components.BadgeTone
import com.example.ui.components.Base64ImagePreview
import com.example.ui.components.PhotoPickerField
import com.example.ui.components.SponsoredAdCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.RoseError
import kotlinx.coroutines.flow.Flow

@Composable
fun CommunityScreen(
    currentUserId: String,
    posts: List<CommunityPost>,
    approvedAds: List<AdCampaign>,
    observeComments: (String) -> Flow<List<CommunityComment>>,
    onCreatePost: (String, String, String, String) -> Unit,
    onToggleLike: (CommunityPost) -> Unit,
    onAddComment: (String, String, String) -> Unit,
    onReportPost: (CommunityPost, String, String) -> Unit,
    onToast: (String) -> Unit
) {
    var selectedTopic by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var activeCommentPost by remember { mutableStateOf<CommunityPost?>(null) }
    var activeReportPost by remember { mutableStateOf<CommunityPost?>(null) }

    val communityAd = approvedAds.firstOrNull {
        it.targetSection == "Community Feed" || it.targetSection == "Featured Placement"
    }

    val filtered = posts.filter { post ->
        (selectedTopic == "All" || post.topic.equals(selectedTopic, true)) &&
            (searchQuery.isBlank() ||
                post.title.contains(searchQuery, true) ||
                post.content.contains(searchQuery, true))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Student Community", style = MaterialTheme.typography.headlineSmall)
                Button(onClick = { showCreateDialog = true }, modifier = Modifier.testTag("create_post_button")) {
                    Icon(Icons.Outlined.Add, null, modifier = Modifier.size(18.dp))
                    Text(" Post")
                }
            }
        }
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                placeholder = { Text("Search topics, discussions...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                COMMUNITY_TOPICS.forEach { topic ->
                    FilterChip(
                        selected = selectedTopic == topic,
                        onClick = { selectedTopic = topic },
                        label = { Text(topic) }
                    )
                }
            }
        }
        if (communityAd != null) {
            item { SponsoredAdCard(communityAd) }
        }
        items(filtered, key = { it.id.ifBlank { it.title } }) { post ->
            val liked = currentUserId in post.likedByUids
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(post.authorName, style = MaterialTheme.typography.titleSmall)
                            if (post.authorClass.isNotBlank()) {
                                Text(post.authorClass, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        StatusBadge(post.topic, BadgeTone.PRIMARY)
                    }
                    Text(post.title, style = MaterialTheme.typography.titleMedium)
                    Text(post.content, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (post.imageData.isNotBlank()) {
                        Base64ImagePreview(
                            base64 = post.imageData,
                            contentDescription = post.title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onToggleLike(post) }) {
                                Icon(
                                    imageVector = if (liked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Like post",
                                    tint = if (liked) RoseError else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text("${post.likeCount}", style = MaterialTheme.typography.labelLarge)
                            IconButton(onClick = { activeCommentPost = post }) {
                                Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Comments")
                            }
                            Text("${post.commentCount}", style = MaterialTheme.typography.labelLarge)
                        }
                        IconButton(onClick = { activeReportPost = post }) {
                            Icon(Icons.Outlined.Flag, contentDescription = "Report post", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var topic by remember { mutableStateOf("Education") }
        var content by remember { mutableStateOf("") }
        var imageData by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Community Post") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        COMMUNITY_TOPICS.drop(1).forEach { t ->
                            FilterChip(selected = topic == t, onClick = { topic = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Content") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    PhotoPickerField("Optional Image", imageData, { imageData = it }, onToast)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank() && content.isNotBlank()) {
                            onCreatePost(title, topic, content, imageData)
                            showCreateDialog = false
                        }
                    }
                ) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") } }
        )
    }

    activeCommentPost?.let { post ->
        val comments by remember(post.id) { observeComments(post.id) }.collectAsStateWithLifecycle(emptyList())
        var commentText by remember { mutableStateOf("") }
        var replyToId by remember { mutableStateOf("") }
        var replyToName by remember { mutableStateOf("") }
        val topLevel = comments.filter { it.parentCommentId.isBlank() }

        AlertDialog(
            onDismissRequest = { activeCommentPost = null },
            title = { Text("Comments • ${post.title}", maxLines = 1) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    topLevel.forEach { c ->
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(c.authorName, style = MaterialTheme.typography.labelLarge)
                                    TextButton(onClick = { replyToId = c.id; replyToName = c.authorName }) { Text("Reply") }
                                }
                                Text(c.content, style = MaterialTheme.typography.bodySmall)
                                comments.filter { it.parentCommentId == c.id }.forEach { reply ->
                                    Text(
                                        "↳ ${reply.authorName}: ${reply.content}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(start = 12.dp, top = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (replyToName.isNotBlank()) {
                        Text("Replying to $replyToName", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    OutlinedTextField(
                        value = commentText, onValueChange = { commentText = it },
                        label = { Text(if (replyToId.isBlank()) "Add a comment" else "Write a reply") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (commentText.isNotBlank()) {
                        onAddComment(post.id, commentText, replyToId)
                        commentText = ""
                        replyToId = ""
                        replyToName = ""
                    }
                }) { Text("Send") }
            },
            dismissButton = { TextButton(onClick = { activeCommentPost = null }) { Text("Close") } }
        )
    }

    activeReportPost?.let { post ->
        var reason by remember { mutableStateOf(REPORT_REASONS.first()) }
        var details by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { activeReportPost = null },
            title = { Text("Report Post") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    REPORT_REASONS.forEach { r ->
                        FilterChip(selected = reason == r, onClick = { reason = r }, label = { Text(r) })
                    }
                    OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text("Details (optional)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onReportPost(post, reason, details)
                    activeReportPost = null
                }) { Text("Submit Report") }
            },
            dismissButton = { TextButton(onClick = { activeReportPost = null }) { Text("Cancel") } }
        )
    }
}
