package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AttachedVideo
import com.example.core.copyTextToClipboard
import com.example.core.sharePostWithOptionalVideo
import com.example.data.GeneratedContentPack
import com.example.data.VideoAnalysisResult
import com.example.ui.AsyncUiState
import com.example.ui.components.StudioCard
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceElevated

@Composable
fun StudioScreen(
    studioVideo: AttachedVideo?,
    packState: AsyncUiState<GeneratedContentPack>,
    analysisState: AsyncUiState<VideoAnalysisResult>,
    thumbnailState: AsyncUiState<Bitmap>,
    onAttachVideo: (Uri) -> Unit,
    onRemoveVideo: () -> Unit,
    onGeneratePack: (topic: String, platform: String) -> Unit,
    onAnalyzeVideo: (topicOrTitle: String) -> Unit,
    onGenerateThumbnail: (prompt: String) -> Unit,
    onSavePackToSchedule: (title: String, pack: GeneratedContentPack, platform: String) -> Unit
) {
    val context = LocalContext.current
    var topic by remember { mutableStateOf("") }
    var selectedPlatform by remember { mutableStateOf("all") }
    var thumbPrompt by remember { mutableStateOf("") }
    var selectedTitleIndex by remember { mutableIntStateOf(0) }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onAttachVideo(uri)
    }

    LaunchedEffect(packState) {
        if (packState is AsyncUiState.Success) {
            selectedTitleIndex = 0
            if (packState.data.thumbnailPrompt.isNotBlank()) {
                thumbPrompt = packState.data.thumbnailPrompt
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("AI Creator Studio", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text(
                    "Analyze videos, optimize SEO tags, generate thumbnails & schedule across all 3 platforms",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Video Picker + Topic Input
        item {
            StudioCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (studioVideo != null) {
                        Surface(
                            color = CyanContainer,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CyanSecondary.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (studioVideo.previewFrame != null) {
                                    Image(
                                        bitmap = studioVideo.previewFrame.asImageBitmap(),
                                        contentDescription = "Selected video frame",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        studioVideo.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${studioVideo.durationLabel} ${studioVideo.sizeLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyanSecondary
                                    )
                                }
                                IconButton(onClick = onRemoveVideo) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove video", tint = Color.White)
                                }
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                videoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("studio_pick_video_button")
                        ) {
                            Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Attach Video for AI Analysis & Upload")
                        }
                    }

                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("Video Topic / Rough Title") },
                        placeholder = { Text("e.g., Top 5 Free AI Editing Apps 2027") },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CrimsonPrimary,
                            unfocusedBorderColor = StudioOutline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_topic_input")
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("all" to "All 3", "youtube" to "YouTube", "tiktok" to "TikTok", "instagram" to "Instagram")
                            .forEach { (key, label) ->
                                FilterChip(
                                    selected = selectedPlatform == key,
                                    onClick = { selectedPlatform = key },
                                    label = { Text(label) }
                                )
                            }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onGeneratePack(topic.ifBlank { studioVideo?.displayName.orEmpty() }, selectedPlatform) },
                            enabled = packState !is AsyncUiState.Loading,
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("studio_generate_pack_button")
                        ) {
                            if (packState is AsyncUiState.Loading) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("SEO Pack")
                            }
                        }

                        Button(
                            onClick = { onAnalyzeVideo(topic) },
                            enabled = analysisState !is AsyncUiState.Loading,
                            colors = ButtonDefaults.buttonColors(containerColor = CyanSecondary, contentColor = ObsidianBg),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("studio_analyze_video_button")
                        ) {
                            if (analysisState is AsyncUiState.Loading) {
                                CircularProgressIndicator(color = ObsidianBg, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            } else {
                                Icon(Icons.Rounded.Insights, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Analyze Video")
                            }
                        }
                    }
                }
            }
        }

        // Video Scorecard Result
        when (analysisState) {
            is AsyncUiState.Error -> item {
                Text(analysisState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            is AsyncUiState.Success -> item {
                val res = analysisState.data
                StudioCard(borderColor = CyanSecondary.copy(alpha = 0.45f)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("AI Video Scorecard", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(res.bestPlatform, style = MaterialTheme.typography.labelSmall, color = CyanSecondary)
                        }
                        ScoreRow("Hook Power", res.hookScore, CrimsonPrimary)
                        ScoreRow("Visual Framing", res.visualScore, CyanSecondary)
                        ScoreRow("SEO Potential", res.seoScore, EmeraldSuccess)
                        Text(res.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        if (res.strengths.isNotEmpty()) {
                            Text("Strengths", style = MaterialTheme.typography.labelLarge, color = EmeraldSuccess)
                            res.strengths.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                        if (res.improvements.isNotEmpty()) {
                            Text("How to Boost Views", style = MaterialTheme.typography.labelLarge, color = AmberTertiary)
                            res.improvements.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }
                }
            }
            else -> Unit
        }

        // SEO Pack Output
        when (packState) {
            is AsyncUiState.Error -> item {
                Text(packState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            is AsyncUiState.Success -> item {
                val pack = packState.data
                val chosenTitle = pack.titles.getOrElse(selectedTitleIndex) { pack.titles.firstOrNull().orEmpty() }
                StudioCard(borderColor = CrimsonPrimary.copy(alpha = 0.45f)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Viral Titles (Pick One)", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        pack.titles.forEachIndexed { idx, t ->
                            Surface(
                                color = if (idx == selectedTitleIndex) CrimsonPrimary.copy(alpha = 0.18f) else StudioSurfaceElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (idx == selectedTitleIndex) CrimsonPrimary else StudioOutline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedTitleIndex = idx }
                            ) {
                                Text(
                                    text = t,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (idx == selectedTitleIndex) FontWeight.Bold else FontWeight.Normal,
                                    color = Color.White,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("SEO Description", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            IconButton(onClick = { copyTextToClipboard(context, "Description", pack.description) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy description", tint = CyanSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(pack.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        Text("Optimized Tags (${pack.tags.size})", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Text(
                            pack.tags.joinToString(", "),
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanSecondary
                        )

                        Text("TikTok Caption", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Text(pack.tiktokCaption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        Text("Instagram Reels Caption", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Text(pack.instagramCaption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        Text("Best Schedule: ${pack.recommendedSchedule}", style = MaterialTheme.typography.labelLarge, color = AmberTertiary)

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onSavePackToSchedule(chosenTitle, pack, selectedPlatform) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Schedule")
                            }
                            Button(
                                onClick = {
                                    sharePostWithOptionalVideo(
                                        context = context,
                                        title = chosenTitle,
                                        description = pack.description,
                                        tags = pack.tags,
                                        videoUri = studioVideo?.uri,
                                        targetPlatform = selectedPlatform
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Upload")
                            }
                        }
                    }
                }
            }
            else -> Unit
        }

        // AI Thumbnail Generator
        item {
            StudioCard(borderColor = AmberTertiary.copy(alpha = 0.4f)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("AI Thumbnail Generator (16:9)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    OutlinedTextField(
                        value = thumbPrompt,
                        onValueChange = { thumbPrompt = it },
                        label = { Text("Thumbnail Visual Idea") },
                        placeholder = { Text("Excited tech creator holding glowing phone, neon red & cyan rim lighting") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_thumbnail_prompt")
                    )
                    Button(
                        onClick = { onGenerateThumbnail(thumbPrompt) },
                        enabled = thumbnailState !is AsyncUiState.Loading,
                        colors = ButtonDefaults.buttonColors(containerColor = AmberTertiary, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_generate_thumbnail_button")
                    ) {
                        if (thumbnailState is AsyncUiState.Loading) {
                            CircularProgressIndicator(color = ObsidianBg, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Generating 16:9 Thumbnail (30-60s)...")
                        } else {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Generate Thumbnail")
                        }
                    }

                    when (thumbnailState) {
                        is AsyncUiState.Success -> {
                            Image(
                                bitmap = thumbnailState.data.asImageBitmap(),
                                contentDescription = "AI generated YouTube thumbnail",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }
                        is AsyncUiState.Error -> {
                            Text(
                                thumbnailState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        else -> Unit
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun ScoreRow(label: String, score: Int, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("$score/100", style = MaterialTheme.typography.labelLarge, color = color)
        }
        LinearProgressIndicator(
            progress = { (score / 100f).coerceIn(0f, 1f) },
            color = color,
            trackColor = StudioSurfaceElevated,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
        )
    }
}
