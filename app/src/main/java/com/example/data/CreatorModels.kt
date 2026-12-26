package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class ChannelProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val channelName: String = "My Creator Studio",
    val niche: String = "Tech & Tutorials",
    val targetAudience: String = "Urdu, Hindi & English creators",
    val assistantLanguage: String = "hinglish",
    val autonomyMode: String = "ask_first",
    val defaultVisibility: String = "public",
    val defaultCategory: String = "Science & Technology",
    val autoOptimizeTags: Boolean = true,
    val autoCrossPostCopy: Boolean = true,
    val youtubeChannelId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SocialAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val platform: String = "youtube",
    val handle: String = "@creator",
    val displayName: String = "Creator Channel",
    val followersCount: Long = 0L,
    val totalViews: Long = 0L,
    val videoCount: Long = 0L,
    val connectionStatus: String = "studio_linked",
    val autoPostEnabled: Boolean = true,
    val bestPostWindow: String = "Fri & Sun, 7:00 PM",
    val bioNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ScheduledPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val tags: List<String> = emptyList(),
    val platform: String = "all",
    val tiktokCaption: String = "",
    val instagramCaption: String = "",
    val thumbnailPrompt: String = "",
    val scheduledFor: String = "Tomorrow, 7:00 PM",
    val status: String = "draft",
    val createdByAi: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditSuggestion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "tags",
    val severity: String = "medium",
    val proposedFix: String = "",
    val expectedImpact: String = "",
    val targetField: String = "",
    val targetValue: String = "",
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = "assistant",
    val content: String = "",
    val actionSummary: String = "",
    val actionType: String = "",
    val actionPayload: String = "",
    val actionStatus: String = "none",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class GeneratedContentPack(
    val titles: List<String> = emptyList(),
    val description: String = "",
    val tags: List<String> = emptyList(),
    val tiktokCaption: String = "",
    val instagramCaption: String = "",
    val recommendedSchedule: String = "Friday, 7:00 PM",
    val thumbnailPrompt: String = ""
)

data class LiveYouTubeStats(
    val channelId: String,
    val title: String,
    val customUrl: String,
    val subscribers: Long,
    val views: Long,
    val videoCount: Long,
    val recentVideoTitles: List<String>
)

data class VideoAnalysisResult(
    val hookScore: Int = 75,
    val visualScore: Int = 75,
    val seoScore: Int = 70,
    val bestPlatform: String = "YouTube Shorts & TikTok",
    val summary: String = "",
    val strengths: List<String> = emptyList(),
    val improvements: List<String> = emptyList()
)
