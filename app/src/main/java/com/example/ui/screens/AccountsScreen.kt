package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.ChannelProfile
import com.example.data.LiveYouTubeStats
import com.example.data.SocialAccount
import com.example.ui.AsyncUiState
import com.example.ui.components.PlatformBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ObsidianBg

@Composable
fun AccountsScreen(
    userEmail: String?,
    profile: ChannelProfile?,
    accounts: List<SocialAccount>,
    savedApiKey: String,
    savedChannelInput: String,
    liveYouTubeState: AsyncUiState<LiveYouTubeStats>,
    onUpdateProfile: (Map<String, Any>) -> Unit,
    onUpdateAccount: (platform: String, Map<String, Any>) -> Unit,
    onSyncYouTubeApi: (apiKey: String, channelInput: String) -> Unit,
    onSignOut: () -> Unit
) {
    var apiKeyText by remember { mutableStateOf(savedApiKey) }
    var channelInputText by remember { mutableStateOf(savedChannelInput) }
    var editingAccount by remember { mutableStateOf<SocialAccount?>(null) }

    LaunchedEffect(savedApiKey) { if (apiKeyText.isBlank() && savedApiKey.isNotBlank()) apiKeyText = savedApiKey }
    LaunchedEffect(savedChannelInput) { if (channelInputText.isBlank() && savedChannelInput.isNotBlank()) channelInputText = savedChannelInput }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Accounts & API Settings", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text(
                    "Signed in as ${userEmail ?: "Creator"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Built-In Free AI + Optional Free YouTube Data API v3 Key
        item {
            StudioCard(borderColor = EmeraldSuccess.copy(alpha = 0.45f)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, tint = EmeraldSuccess)
                        Text("Built-in Gemini AI Active (Free)", style = MaterialTheme.typography.titleSmall, color = EmeraldSuccess)
                    }
                    Text(
                        "CreatorPilot AI Chat, SEO Pack, Video Analyzer & Audit run via built-in Firebase AI Logic — no AI API key needed!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Key, contentDescription = null, tint = CyanSecondary, modifier = Modifier.size(18.dp))
                        Text("Optional Free YouTube Data API v3 Key", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    }
                    Text(
                        "Stored ONLY on this device. Connect your free Google Cloud YouTube Data API v3 key to sync real live subscriber counts, views & recent videos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = channelInputText,
                        onValueChange = { channelInputText = it },
                        label = { Text("YouTube @handle or Channel ID") },
                        placeholder = { Text("@yourchannel or UC...") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_yt_channel_input")
                    )
                    OutlinedTextField(
                        value = apiKeyText,
                        onValueChange = { apiKeyText = it },
                        label = { Text("YouTube Data API v3 Key (Optional)") },
                        placeholder = { Text("AIza...") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_yt_api_key_input")
                    )
                    Button(
                        onClick = { onSyncYouTubeApi(apiKeyText, channelInputText) },
                        enabled = liveYouTubeState !is AsyncUiState.Loading,
                        colors = ButtonDefaults.buttonColors(containerColor = CyanSecondary, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_sync_youtube_button")
                    ) {
                        if (liveYouTubeState is AsyncUiState.Loading) {
                            CircularProgressIndicator(color = ObsidianBg, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Syncing Live YouTube Stats...")
                        } else {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save Key & Sync Live Stats")
                        }
                    }

                    when (liveYouTubeState) {
                        is AsyncUiState.Success -> {
                            val s = liveYouTubeState.data
                            Text(
                                "Live Sync OK: ${s.title} • ${formatCompactCount(s.subscribers)} subs • ${formatCompactCount(s.views)} views • ${s.videoCount} videos",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSuccess
                            )
                        }
                        is AsyncUiState.Error -> {
                            Text(liveYouTubeState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        else -> Unit
                    }
                }
            }
        }

        // AI Autonomy & Channel Controls
        if (profile != null) {
            item {
                StudioCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("AI Manager Control Mode", style = MaterialTheme.typography.titleMedium, color = Color.White)

                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = profile.autonomyMode == "ask_first",
                                onClick = { onUpdateProfile(mapOf("autonomyMode" to "ask_first")) },
                                shape = SegmentedButtonDefaults.itemShape(0, 2)
                            ) {
                                Text("Ask First")
                            }
                            SegmentedButton(
                                selected = profile.autonomyMode == "auto_apply",
                                onClick = { onUpdateProfile(mapOf("autonomyMode" to "auto_apply")) },
                                shape = SegmentedButtonDefaults.itemShape(1, 2)
                            ) {
                                Text("Auto-Pilot")
                            }
                        }

                        Text("Assistant Language", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = profile.assistantLanguage == "hinglish",
                                onClick = { onUpdateProfile(mapOf("assistantLanguage" to "hinglish")) },
                                shape = SegmentedButtonDefaults.itemShape(0, 2)
                            ) {
                                Text("Roman Urdu")
                            }
                            SegmentedButton(
                                selected = profile.assistantLanguage == "english",
                                onClick = { onUpdateProfile(mapOf("assistantLanguage" to "english")) },
                                shape = SegmentedButtonDefaults.itemShape(1, 2)
                            ) {
                                Text("English")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Auto-Optimize Tags", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text("Generate SEO tags automatically for every draft", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = profile.autoOptimizeTags,
                                onCheckedChange = { onUpdateProfile(mapOf("autoOptimizeTags" to it)) }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Auto Cross-Post Captions", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text("Adapt YouTube videos for TikTok & Reels", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = profile.autoCrossPostCopy,
                                onCheckedChange = { onUpdateProfile(mapOf("autoCrossPostCopy" to it)) }
                            )
                        }
                    }
                }
            }
        }

        // Connected Social Accounts
        item {
            Text("Connected Accounts (YouTube, TikTok & IG)", style = MaterialTheme.typography.titleMedium, color = Color.White)
        }

        items(accounts, key = { it.id.ifBlank { it.platform } }) { acc ->
            StudioCard {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            PlatformBadge(platform = acc.platform)
                            StatusPill(status = acc.connectionStatus)
                        }
                        Text(acc.displayName, style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Text("${acc.handle} • ${formatCompactCount(acc.followersCount)} followers", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Best window: ${acc.bestPostWindow}", style = MaterialTheme.typography.labelSmall, color = CyanSecondary)
                    }
                    IconButton(onClick = { editingAccount = acc }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit account", tint = Color.White)
                    }
                }
            }
        }

        item {
            StudioCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Platform API Honesty Note", style = MaterialTheme.typography.labelLarge, color = CyanSecondary)
                    Text(
                        "YouTube live channel stats sync directly when you add your free YouTube Data API v3 key above. Direct silent background uploads to YouTube, TikTok, and Instagram require verified OAuth2 apps, so CreatorPilot schedules exact slots here and launches native one-tap Upload/Share with your video, title, description & tags ready.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sign Out")
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    editingAccount?.let { acc ->
        EditAccountDialog(
            account = acc,
            onDismiss = { editingAccount = null },
            onSave = { handle, name, window, bio, autoPost ->
                onUpdateAccount(
                    acc.platform,
                    mapOf(
                        "handle" to handle.ifBlank { acc.handle },
                        "displayName" to name.ifBlank { acc.displayName },
                        "bestPostWindow" to window.ifBlank { acc.bestPostWindow },
                        "bioNotes" to bio,
                        "autoPostEnabled" to autoPost
                    )
                )
                editingAccount = null
            }
        )
    }
}

@Composable
private fun EditAccountDialog(
    account: SocialAccount,
    onDismiss: () -> Unit,
    onSave: (handle: String, displayName: String, window: String, bio: String, autoPost: Boolean) -> Unit
) {
    var handle by remember { mutableStateOf(account.handle) }
    var displayName by remember { mutableStateOf(account.displayName) }
    var window by remember { mutableStateOf(account.bestPostWindow) }
    var bio by remember { mutableStateOf(account.bioNotes) }
    var autoPost by remember { mutableStateOf(account.autoPostEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit ${account.platform.replaceFirstChar { it.uppercase() }}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text("Display Name") }, singleLine = true)
                OutlinedTextField(value = handle, onValueChange = { handle = it }, label = { Text("Handle (@...)") }, singleLine = true)
                OutlinedTextField(value = window, onValueChange = { window = it }, label = { Text("Best Post Window") }, singleLine = true)
                OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Bio / Strategy Notes") }, maxLines = 2)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Include in AI Cross-Post")
                    Switch(checked = autoPost, onCheckedChange = { autoPost = it })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(handle, displayName, window, bio, autoPost) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
