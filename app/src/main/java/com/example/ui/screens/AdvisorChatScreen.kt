package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AttachedVideo
import com.example.core.sharePostWithOptionalVideo
import com.example.data.AuditSuggestion
import com.example.data.ChatMessage
import com.example.ui.AsyncUiState
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioAsyncDrawable
import com.example.ui.components.StudioCard
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import org.json.JSONObject

@Composable
fun AdvisorChatScreen(
    initialShowAudit: Boolean,
    messages: List<ChatMessage>,
    audits: List<AuditSuggestion>,
    attachedVideo: AttachedVideo?,
    videoUrisByMessage: Map<String, Uri>,
    chatBusy: Boolean,
    chatError: String?,
    auditState: AsyncUiState<Int>,
    onSendMessage: (String) -> Unit,
    onAttachVideo: (Uri) -> Unit,
    onRemoveVideo: () -> Unit,
    onApproveAction: (ChatMessage) -> Unit,
    onCancelAction: (ChatMessage) -> Unit,
    onClearChatError: () -> Unit,
    onRunAudit: () -> Unit,
    onApplyAudit: (AuditSuggestion) -> Unit,
    onDismissAudit: (String) -> Unit
) {
    var showAudit by remember(initialShowAudit) { mutableStateOf(initialShowAudit) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .imePadding()
    ) {
        // Header + Segmented Switch
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StudioAsyncDrawable(
                    resId = R.drawable.img_ai_advisor,
                    contentDescription = "CreatorPilot AI Manager avatar",
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI Channel Manager", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text(
                        "Send videos, analyze accounts & auto-edit settings",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanSecondary
                    )
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !showAudit,
                    onClick = { showAudit = false },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("advisor_tab_chat")
                ) {
                    Text("AI Chat")
                }
                val pendingCount = audits.count { it.status == "pending" }
                SegmentedButton(
                    selected = showAudit,
                    onClick = { showAudit = true },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("advisor_tab_audit")
                ) {
                    Text(if (pendingCount > 0) "Audit ($pendingCount)" else "Audit")
                }
            }
        }

        if (!showAudit) {
            ChatPane(
                messages = messages,
                attachedVideo = attachedVideo,
                videoUrisByMessage = videoUrisByMessage,
                chatBusy = chatBusy,
                chatError = chatError,
                onSendMessage = onSendMessage,
                onAttachVideo = onAttachVideo,
                onRemoveVideo = onRemoveVideo,
                onApproveAction = onApproveAction,
                onCancelAction = onCancelAction,
                onClearChatError = onClearChatError
            )
        } else {
            AuditPane(
                audits = audits,
                auditState = auditState,
                onRunAudit = onRunAudit,
                onApplyAudit = onApplyAudit,
                onDismissAudit = onDismissAudit
            )
        }
    }
}

@Composable
private fun ChatPane(
    messages: List<ChatMessage>,
    attachedVideo: AttachedVideo?,
    videoUrisByMessage: Map<String, Uri>,
    chatBusy: Boolean,
    chatError: String?,
    onSendMessage: (String) -> Unit,
    onAttachVideo: (Uri) -> Unit,
    onRemoveVideo: () -> Unit,
    onApproveAction: (ChatMessage) -> Unit,
    onCancelAction: (ChatMessage) -> Unit,
    onClearChatError: () -> Unit
) {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onAttachVideo(uri)
    }

    LaunchedEffect(messages.size, chatBusy) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem((messages.size - 1).coerceAtLeast(0))
        }
    }

    val quickPrompts = listOf(
        "Mera account aur channel analyze karo",
        "Auto tags ON kar do",
        "Best upload time batao",
        "Viral video idea do"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val linkedUri = videoUrisByMessage[msg.id]
                ChatBubble(
                    message = msg,
                    linkedVideoUri = linkedUri,
                    onApprove = { onApproveAction(msg) },
                    onCancel = { onCancelAction(msg) },
                    onSharePost = { title, desc, tags, platform ->
                        sharePostWithOptionalVideo(
                            context = context,
                            title = title,
                            description = desc,
                            tags = tags,
                            videoUri = linkedUri,
                            targetPlatform = platform
                        )
                    }
                )
            }
            if (chatBusy) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 6.dp)
                    ) {
                        CircularProgressIndicator(
                            color = CyanSecondary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            "CreatorPilot is thinking & preparing action...",
                            style = MaterialTheme.typography.bodySmall,
                            color = CyanSecondary
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = chatError != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = chatError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onClearChatError) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss error", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Quick Prompt Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickPrompts.forEach { prompt ->
                FilterChip(
                    selected = false,
                    onClick = { onSendMessage(prompt) },
                    label = { Text(prompt, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = StudioSurfaceElevated,
                        labelColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        }

        // Attached Video Preview
        AnimatedVisibility(visible = attachedVideo != null) {
            attachedVideo?.let { video ->
                Surface(
                    color = CyanContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CyanSecondary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (video.previewFrame != null) {
                            Image(
                                bitmap = video.previewFrame.asImageBitmap(),
                                contentDescription = "Attached video frame preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ObsidianBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = CyanSecondary)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = video.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${video.durationLabel} ${video.sizeLabel} • AI will auto-write SEO & schedule",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanSecondary,
                                maxLines = 1
                            )
                        }
                        IconButton(onClick = onRemoveVideo) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove video", tint = Color.White)
                        }
                    }
                }
            }
        }

        // Input Composer
        Surface(
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = {
                        videoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    modifier = Modifier.testTag("chat_attach_video_button")
                ) {
                    Icon(
                        Icons.Rounded.VideoLibrary,
                        contentDescription = "Attach video to chat",
                        tint = if (attachedVideo != null) CyanSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            if (attachedVideo != null) "Add instruction or hit Send..."
                            else "Ask AI or edit any channel..."
                        )
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CrimsonPrimary,
                        unfocusedBorderColor = StudioOutline,
                        focusedContainerColor = ObsidianBg,
                        unfocusedContainerColor = ObsidianBg
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )

                IconButton(
                    onClick = {
                        onSendMessage(inputText)
                        inputText = ""
                    },
                    enabled = !chatBusy && (inputText.isNotBlank() || attachedVideo != null),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (!chatBusy && (inputText.isNotBlank() || attachedVideo != null)) CrimsonPrimary
                            else StudioSurfaceElevated
                        )
                        .testTag("chat_send_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send message",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    linkedVideoUri: Uri?,
    onApprove: () -> Unit,
    onCancel: () -> Unit,
    onSharePost: (title: String, desc: String, tags: List<String>, platform: String) -> Unit
) {
    val isUser = message.sender == "user"
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = if (isUser) CrimsonContainer else StudioSurface,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            border = BorderStroke(1.dp, if (isUser) CrimsonPrimary.copy(alpha = 0.45f) else StudioOutline),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(
                modifier = Modifier.padding(13.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (message.actionType.isNotBlank() && message.actionType != "NONE") {
                    Surface(
                        color = ObsidianBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyanSecondary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = message.actionSummary.ifBlank { message.actionType },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CyanSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(status = message.actionStatus)
                            }

                            if (message.actionStatus == "pending") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = onApprove,
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Approve & Run")
                                    }
                                    OutlinedButton(
                                        onClick = onCancel,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Cancel")
                                    }
                                }
                            }

                            if (message.actionType == "CREATE_SCHEDULED_POST" && message.actionPayload.isNotBlank()) {
                                val postJson = remember(message.actionPayload) {
                                    try { JSONObject(message.actionPayload) } catch (_: Exception) { null }
                                }
                                if (postJson != null) {
                                    val tags = (0 until (postJson.optJSONArray("tags")?.length() ?: 0))
                                        .mapNotNull { postJson.optJSONArray("tags")?.optString(it) }
                                    Button(
                                        onClick = {
                                            onSharePost(
                                                postJson.optString("title"),
                                                postJson.optString("description"),
                                                tags,
                                                postJson.optString("platform", "all")
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            if (linkedVideoUri != null) "Upload / Share Video Now"
                                            else "Share Caption & Tags"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditPane(
    audits: List<AuditSuggestion>,
    auditState: AsyncUiState<Int>,
    onRunAudit: () -> Unit,
    onApplyAudit: (AuditSuggestion) -> Unit,
    onDismissAudit: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioCard(borderColor = CyanSecondary.copy(alpha = 0.4f)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Proactive AI Channel Audit",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        "CreatorPilot inspects your YouTube, TikTok & Instagram setup, spots growth leaks, and suggests fixes you can apply in one tap.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onRunAudit,
                        enabled = auditState !is AsyncUiState.Loading,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("run_audit_button")
                    ) {
                        if (auditState is AsyncUiState.Loading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Analyzing Channel...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Run Deep Channel Audit")
                        }
                    }
                    if (auditState is AsyncUiState.Error) {
                        Text(
                            auditState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        if (audits.isEmpty()) {
            item {
                Text(
                    "No audit tips yet. Tap 'Run Deep Channel Audit' so AI can analyze your accounts and tell you what to improve!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        } else {
            items(audits, key = { it.id }) { suggestion ->
                StudioCard(
                    borderColor = when (suggestion.severity) {
                        "high" -> CrimsonPrimary.copy(alpha = 0.45f)
                        "medium" -> AmberTertiary.copy(alpha = 0.35f)
                        else -> StudioOutline
                    }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(status = suggestion.severity)
                            StatusPill(status = suggestion.status)
                        }
                        Text(
                            suggestion.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            suggestion.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            color = EmeraldContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Fix: ${suggestion.proposedFix}" +
                                    if (suggestion.expectedImpact.isNotBlank()) " (${suggestion.expectedImpact})" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSuccess,
                                modifier = Modifier.padding(9.dp)
                            )
                        }
                        if (suggestion.status == "pending") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onApplyAudit(suggestion) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Apply Fix")
                                }
                                OutlinedButton(
                                    onClick = { onDismissAudit(suggestion.id) },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Dismiss")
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
