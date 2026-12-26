package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AuditSuggestion
import com.example.data.ChannelProfile
import com.example.data.ScheduledPost
import com.example.data.SocialAccount
import com.example.ui.components.GradientBannerChip
import com.example.ui.components.MetricMiniTile
import com.example.ui.components.PlatformBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioAsyncDrawable
import com.example.ui.components.StudioCard
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.YouTubeRed

@Composable
fun HomeScreen(
    profile: ChannelProfile?,
    accounts: List<SocialAccount>,
    posts: List<ScheduledPost>,
    audits: List<AuditSuggestion>,
    onNavigateToAdvisor: (openAudit: Boolean) -> Unit,
    onNavigateToStudio: () -> Unit,
    onNavigateToSchedule: () -> Unit,
    onNavigateToAccounts: () -> Unit
) {
    val totalFollowers = accounts.sumOf { it.followersCount }
    val totalViews = accounts.sumOf { it.totalViews }
    val scheduledCount = posts.count { it.status == "scheduled" }
    val pendingAudits = audits.filter { it.status == "pending" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 8.5f)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = { onNavigateToAccounts() })
            ) {
                StudioAsyncDrawable(
                    resId = R.drawable.img_hero_studio,
                    contentDescription = "Channel command banner",
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(ObsidianBg.copy(alpha = 0.94f), ObsidianBg.copy(alpha = 0.35f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GradientBannerChip(
                            text = if (profile?.autonomyMode == "auto_apply") "Auto-Pilot ON" else "Ask-First Mode"
                        )
                        val ytAccount = accounts.firstOrNull { it.platform == "youtube" }
                        StatusPill(status = ytAccount?.connectionStatus ?: "studio_linked")
                    }
                    Column {
                        Text(
                            text = profile?.channelName ?: "CreatorPilot Studio",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${profile?.niche ?: "Multi-Platform Creator"} • ${accounts.count { it.autoPostEnabled }} active platforms",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricMiniTile(
                    label = "Followers",
                    value = formatCompactCount(totalFollowers),
                    accent = YouTubeRed,
                    icon = Icons.Rounded.TrendingUp,
                    modifier = Modifier.weight(1f)
                )
                MetricMiniTile(
                    label = "Total Views",
                    value = formatCompactCount(totalViews),
                    accent = CyanSecondary,
                    icon = Icons.Rounded.Insights,
                    modifier = Modifier.weight(1f)
                )
                MetricMiniTile(
                    label = "Scheduled",
                    value = scheduledCount.toString(),
                    accent = EmeraldSuccess,
                    icon = Icons.Rounded.CalendarMonth,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (pendingAudits.isNotEmpty()) {
            item {
                StudioCard(
                    borderColor = AmberTertiary.copy(alpha = 0.45f),
                    backgroundColor = CrimsonContainer.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier
                            .clickable { onNavigateToAdvisor(true) }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(AmberTertiary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = AmberTertiary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sir, ${pendingAudits.size} growth fixes ready!",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                            Text(
                                text = pendingAudits.first().title,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "Review",
                            style = MaterialTheme.typography.labelLarge,
                            color = AmberTertiary
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Quick Studio Actions",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    title = "AI Chat + Video",
                    subtitle = "Send & auto-post",
                    icon = Icons.Rounded.ChatBubble,
                    accent = CrimsonPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_quick_chat"),
                    onClick = { onNavigateToAdvisor(false) }
                )
                QuickActionTile(
                    title = "Analyze Video",
                    subtitle = "Score & SEO pack",
                    icon = Icons.Rounded.VideoLibrary,
                    accent = CyanSecondary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_quick_studio"),
                    onClick = onNavigateToStudio
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    title = "AI Thumbnail",
                    subtitle = "16:9 artwork",
                    icon = Icons.Rounded.Image,
                    accent = AmberTertiary,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToStudio
                )
                QuickActionTile(
                    title = "Channel Audit",
                    subtitle = "Find growth gaps",
                    icon = Icons.Rounded.Insights,
                    accent = EmeraldSuccess,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateToAdvisor(true) }
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Connected Platforms",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Manage",
                    style = MaterialTheme.typography.labelLarge,
                    color = CyanSecondary,
                    modifier = Modifier
                        .clickable { onNavigateToAccounts() }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }

        items(accounts, key = { it.id.ifBlank { it.platform } }) { acc ->
            StudioCard {
                Row(
                    modifier = Modifier
                        .clickable { onNavigateToAccounts() }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        PlatformBadge(platform = acc.platform)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = acc.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${acc.handle} • Best: ${acc.bestPostWindow}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = formatCompactCount(acc.followersCount),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        StatusPill(status = acc.connectionStatus)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Upcoming Queue",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "View All",
                    style = MaterialTheme.typography.labelLarge,
                    color = CyanSecondary,
                    modifier = Modifier
                        .clickable { onNavigateToSchedule() }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }

        if (posts.isEmpty()) {
            item {
                StudioCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        StudioAsyncDrawable(
                            resId = R.drawable.img_empty_calendar,
                            contentDescription = "No scheduled posts yet",
                            modifier = Modifier
                                .fillMaxWidth(0.65f)
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Queue is empty",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Send a video in AI Chat or use Studio to schedule your next viral upload.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { onNavigateToAdvisor(false) },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open AI Chat")
                        }
                    }
                }
            }
        } else {
            items(posts.take(3), key = { it.id }) { post ->
                StudioCard {
                    Column(
                        modifier = Modifier
                            .clickable { onNavigateToSchedule() }
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlatformBadge(platform = post.platform)
                            StatusPill(status = post.status)
                        }
                        Text(
                            text = post.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Schedule: ${post.scheduledFor}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, StudioOutline)
    ) {
        Row(
            modifier = Modifier.padding(13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}
