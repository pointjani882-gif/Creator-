package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.copyTextToClipboard
import com.example.core.sharePostWithOptionalVideo
import com.example.data.ScheduledPost
import com.example.ui.components.PlatformBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioAsyncDrawable
import com.example.ui.components.StudioCard
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ObsidianBg

@Composable
fun ScheduleScreen(
    posts: List<ScheduledPost>,
    onMarkStatus: (postId: String, status: String) -> Unit,
    onDeletePost: (postId: String) -> Unit,
    onOpenAdvisor: () -> Unit
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf("all") }

    val filtered = remember(posts, filter) {
        if (filter == "all") posts
        else posts.filter { it.platform == filter || it.platform == "all" }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Schedule & Queue", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text(
                    "Manage drafts, exact scheduled slots (e.g., Today 10:00 PM), and launch uploads.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("all" to "All (${posts.size})", "youtube" to "YouTube", "tiktok" to "TikTok", "instagram" to "Instagram")
                    .forEach { (key, label) ->
                        FilterChip(
                            selected = filter == key,
                            onClick = { filter = key },
                            label = { Text(label) }
                        )
                    }
            }
        }

        if (filtered.isEmpty()) {
            item {
                StudioCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StudioAsyncDrawable(
                            resId = R.drawable.img_empty_calendar,
                            contentDescription = "Empty schedule illustration",
                            modifier = Modifier
                                .fillMaxWidth(0.7f)
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Text("No posts in this queue yet", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Text(
                            "Tell AI Chat 'Raat 10 baje schedule kar do' or send a video to auto-fill this calendar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onOpenAdvisor,
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Schedule via AI Chat")
                        }
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { post ->
                StudioCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PlatformBadge(platform = post.platform)
                                StatusPill(status = post.status)
                            }
                            IconButton(onClick = { onDeletePost(post.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete post",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = post.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Scheduled for: ${post.scheduledFor}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanSecondary
                        )
                        if (post.description.isNotBlank()) {
                            Text(
                                text = post.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (post.tags.isNotEmpty()) {
                            Text(
                                text = post.tags.take(6).joinToString(" ") { if (it.startsWith("#")) it else "#$it" },
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSuccess,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    sharePostWithOptionalVideo(
                                        context = context,
                                        title = post.title,
                                        description = post.description,
                                        tags = post.tags,
                                        targetPlatform = post.platform
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Upload / Share")
                            }

                            if (post.status != "published") {
                                OutlinedButton(
                                    onClick = { onMarkStatus(post.id, "published") },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Done")
                                }
                            } else {
                                IconButton(
                                    onClick = {
                                        copyTextToClipboard(
                                            context,
                                            "Post Copy",
                                            "${post.title}\n\n${post.description}\n\n${post.tags.joinToString(" ")}"
                                        )
                                    }
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy post text", tint = CyanSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
