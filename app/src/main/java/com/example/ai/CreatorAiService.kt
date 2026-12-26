package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.AuditSuggestion
import com.example.data.ChannelProfile
import com.example.data.ChatMessage
import com.example.data.GeneratedContentPack
import com.example.data.LiveYouTubeStats
import com.example.data.ScheduledPost
import com.example.data.SocialAccount
import com.example.data.VideoAnalysisResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "CreatorAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class AiActionProposal(
    val actionType: String = "NONE",
    val actionSummary: String = "",
    val payloadJson: String = ""
)

data class AiChatTurnResult(
    val reply: String,
    val proposal: AiActionProposal = AiActionProposal()
)

data class GeneratedAuditItem(
    val title: String,
    val message: String,
    val category: String,
    val severity: String,
    val proposedFix: String,
    val expectedImpact: String,
    val targetField: String,
    val targetValue: String
)

class CreatorAiService {

    private val chatResponseSchema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string(
                description = "Friendly, pro creator-manager response in Roman Urdu/Hinglish (or English if user prefers english)."
            ),
            "actionType" to Schema.enumeration(
                values = listOf(
                    "NONE",
                    "UPDATE_CHANNEL_SETTINGS",
                    "UPDATE_ACCOUNT",
                    "CREATE_SCHEDULED_POST",
                    "UPDATE_POST",
                    "DELETE_POST",
                    "APPLY_AUDIT_FIX",
                    "ADD_AUDIT_TIP"
                ),
                description = "Action to perform in the user's CreatorPilot studio when requested or clearly helpful."
            ),
            "actionSummary" to Schema.string(
                description = "Short 1-line summary of the action (empty if NONE)."
            ),
            "actionPayloadJson" to Schema.string(
                description = "Valid compact JSON object string containing fields for the action. Examples: " +
                    "UPDATE_CHANNEL_SETTINGS: {\"channelName\":\"...\",\"niche\":\"...\",\"autonomyMode\":\"ask_first|auto_apply\",\"defaultVisibility\":\"public|unlisted|private\",\"assistantLanguage\":\"hinglish|english\",\"autoOptimizeTags\":true,\"autoCrossPostCopy\":true,\"defaultCategory\":\"...\"}. " +
                    "UPDATE_ACCOUNT: {\"platform\":\"youtube|tiktok|instagram\",\"handle\":\"@...\",\"displayName\":\"...\",\"autoPostEnabled\":true,\"bestPostWindow\":\"...\",\"bioNotes\":\"...\"}. " +
                    "CREATE_SCHEDULED_POST: {\"title\":\"...\",\"description\":\"...\",\"tags\":[\"tag1\",\"tag2\"],\"platform\":\"youtube|tiktok|instagram|all\",\"tiktokCaption\":\"...\",\"instagramCaption\":\"...\",\"thumbnailPrompt\":\"...\",\"scheduledFor\":\"Tomorrow, 7:00 PM\",\"status\":\"scheduled\"}. " +
                    "UPDATE_POST: {\"postId\":\"...\",\"title\":\"...\",\"description\":\"...\",\"tags\":[\"...\"],\"scheduledFor\":\"...\",\"status\":\"draft|scheduled|published\"}. " +
                    "DELETE_POST: {\"postId\":\"...\"}. " +
                    "APPLY_AUDIT_FIX: {\"suggestionId\":\"...\"}. " +
                    "ADD_AUDIT_TIP: {\"title\":\"...\",\"message\":\"...\",\"category\":\"title|tags|thumbnail|schedule|settings|cross_platform\",\"severity\":\"high|medium|tip\",\"proposedFix\":\"...\",\"expectedImpact\":\"...\"}."
            )
        )
    )

    private val contentPackSchema = Schema.obj(
        properties = mapOf(
            "titles" to Schema.array(
                items = Schema.string(),
                description = "3 high-CTR video titles"
            ),
            "description" to Schema.string(
                description = "Full SEO-optimized YouTube description with hook, sections, and CTA"
            ),
            "tags" to Schema.array(
                items = Schema.string(),
                description = "15 high-ranking SEO tags without # symbol"
            ),
            "tiktokCaption" to Schema.string(
                description = "Short punchy TikTok caption with hook and 5 hashtags"
            ),
            "instagramCaption" to Schema.string(
                description = "Engaging Instagram Reels caption with CTA and 6 hashtags"
            ),
            "recommendedSchedule" to Schema.string(
                description = "Best upload day and time label, e.g., Friday, 7:00 PM"
            ),
            "thumbnailPrompt" to Schema.string(
                description = "Vivid visual prompt to generate a bold clickable 16:9 YouTube thumbnail with no small text"
            )
        )
    )

    private val auditListSchema = Schema.obj(
        properties = mapOf(
            "suggestions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short recommendation title"),
                        "message" to Schema.string(description = "Proactive advice addressed to Sir explaining what to improve and why"),
                        "category" to Schema.enumeration(
                            values = listOf("title", "tags", "thumbnail", "schedule", "settings", "cross_platform")
                        ),
                        "severity" to Schema.enumeration(values = listOf("high", "medium", "tip")),
                        "proposedFix" to Schema.string(description = "Exact fix to apply"),
                        "expectedImpact" to Schema.string(description = "Short impact estimate e.g. +20% CTR"),
                        "targetField" to Schema.string(
                            description = "Optional profile field key like autoOptimizeTags, autoCrossPostCopy, autonomyMode, defaultVisibility, or empty string"
                        ),
                        "targetValue" to Schema.string(
                            description = "Optional value for targetField e.g. true, auto_apply, public, or empty string"
                        )
                    )
                ),
                description = "3 to 5 prioritized growth recommendations"
            )
        )
    )

    private val primaryChatModel: GenerativeModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, chatResponseSchema, 4096)
    }

    private val fallbackChatModel: GenerativeModel by lazy {
        createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, chatResponseSchema, 4096)
    }

    private val primaryPackModel: GenerativeModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, contentPackSchema, 4096)
    }

    private val fallbackPackModel: GenerativeModel by lazy {
        createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, contentPackSchema, 4096)
    }

    private val videoAnalysisSchema = Schema.obj(
        properties = mapOf(
            "hookScore" to Schema.integer(description = "Estimated opening hook potential from 0 to 100"),
            "visualScore" to Schema.integer(description = "Visual clarity, lighting, and framing score from 0 to 100"),
            "seoScore" to Schema.integer(description = "Topic searchability and viral trend score from 0 to 100"),
            "bestPlatform" to Schema.string(description = "Best platform match e.g. YouTube Long, YouTube Shorts, TikTok, or Instagram Reels"),
            "summary" to Schema.string(description = "Crisp honest analysis addressed to Sir explaining what works and what to improve"),
            "strengths" to Schema.array(items = Schema.string(), description = "3 concrete strengths"),
            "improvements" to Schema.array(items = Schema.string(), description = "3 concrete improvements to boost views and retention")
        )
    )

    private val primaryAnalysisModel: GenerativeModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, videoAnalysisSchema, 4096)
    }

    private val fallbackAnalysisModel: GenerativeModel by lazy {
        createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, videoAnalysisSchema, 4096)
    }

    private val primaryAuditModel: GenerativeModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, auditListSchema, 8192)
    }

    private val fallbackAuditModel: GenerativeModel by lazy {
        createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, auditListSchema, 8192)
    }

    private val thumbnailModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(AspectRatio.LANDSCAPE_16x9)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        )
    }

    private fun createJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(message) ||
                TRANSIENT_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun buildContextSnapshot(
        profile: ChannelProfile?,
        accounts: List<SocialAccount>,
        posts: List<ScheduledPost>,
        audits: List<AuditSuggestion>,
        liveStats: LiveYouTubeStats?
    ): String {
        val sb = StringBuilder()
        sb.appendLine("=== CREATOR STUDIO LIVE STATE ===")
        if (profile != null) {
            sb.appendLine(
                "Profile: name='${profile.channelName}', niche='${profile.niche}', audience='${profile.targetAudience}', " +
                    "language='${profile.assistantLanguage}', autonomyMode='${profile.autonomyMode}', " +
                    "defaultVisibility='${profile.defaultVisibility}', category='${profile.defaultCategory}', " +
                    "autoOptimizeTags=${profile.autoOptimizeTags}, autoCrossPostCopy=${profile.autoCrossPostCopy}"
            )
        }
        if (liveStats != null) {
            sb.appendLine(
                "LIVE YouTube Data API v3 Stats: channel='${liveStats.title}' (${liveStats.customUrl}), " +
                    "subs=${liveStats.subscribers}, views=${liveStats.views}, videos=${liveStats.videoCount}, " +
                    "recentTitles=${liveStats.recentVideoTitles.take(5)}"
            )
        }
        sb.appendLine("Connected Social Accounts:")
        accounts.forEach { acc ->
            sb.appendLine(
                "- [${acc.platform}] handle='${acc.handle}', displayName='${acc.displayName}', " +
                    "followers=${acc.followersCount}, views=${acc.totalViews}, videos=${acc.videoCount}, " +
                    "status='${acc.connectionStatus}', autoPost=${acc.autoPostEnabled}, " +
                    "bestWindow='${acc.bestPostWindow}', bio='${acc.bioNotes}'"
            )
        }
        sb.appendLine("Scheduled/Draft Posts (${posts.size}):")
        posts.take(10).forEach { p ->
            sb.appendLine(
                "- id='${p.id}', title='${p.title}', platform='${p.platform}', status='${p.status}', " +
                    "scheduledFor='${p.scheduledFor}', tags=${p.tags.take(8)}"
            )
        }
        val pendingAudits = audits.filter { it.status == "pending" }
        sb.appendLine("Pending Audit Suggestions (${pendingAudits.size}):")
        pendingAudits.take(6).forEach { a ->
            sb.appendLine("- id='${a.id}', title='${a.title}', severity='${a.severity}', fix='${a.proposedFix}'")
        }
        return sb.toString()
    }

    suspend fun chatWithManager(
        userMessage: String,
        profile: ChannelProfile?,
        accounts: List<SocialAccount>,
        posts: List<ScheduledPost>,
        audits: List<AuditSuggestion>,
        recentMessages: List<ChatMessage>,
        liveStats: LiveYouTubeStats?,
        videoFrame: Bitmap? = null,
        videoFileName: String? = null,
        videoDuration: String? = null
    ): AiChatTurnResult {
        val langRule = if (profile?.assistantLanguage == "english") {
            "Reply in crisp, friendly, pro English. Address the user as 'Sir' naturally when giving advice."
        } else {
            "Reply in natural, friendly Roman Urdu / Hinglish (like a smart pro YouTube manager talking to 'Sir'). Keep it crisp, helpful, and actionable."
        }

        val recentHistoryText = recentMessages.takeLast(8).joinToString("\n") { m ->
            "${if (m.sender == "user") "Creator" else "CreatorPilot"}: ${m.content.take(300)}"
        }

        val videoInstruction = if (videoFileName != null) {
            """
            The creator JUST ATTACHED a video right here in chat!
            Video file: '$videoFileName' (duration: ${videoDuration ?: "unknown"}).
            Analyze the attached video frame carefully, identify the likely topic/vibe, and AUTOMATICALLY choose actionType="CREATE_SCHEDULED_POST" with a viral high-CTR YouTube title, SEO description, 15 SEO tags, TikTok caption, Instagram Reels caption, best schedule time, and a vivid thumbnailPrompt!
            Also note honestly that the post will be saved to their queue and they can tap "Upload / Share Video" on the chat card to push the actual video file to YouTube, TikTok, or Instagram with captions pre-copied.
            """.trimIndent()
        } else ""

        val systemPrompt = """
            You are CreatorPilot, an elite AI Social Media & YouTube Channel Manager for YouTube, TikTok, and Instagram.
            $langRule
            You can read and modify the user's CreatorPilot channel state via structured actions:
            - UPDATE_CHANNEL_SETTINGS: when the user asks to change channel name, niche, autonomy, visibility, category, language, or auto-tags.
            - UPDATE_ACCOUNT: when the user wants to edit YouTube, TikTok, or Instagram handle, bio, schedule window, or auto-post.
            - CREATE_SCHEDULED_POST: when the user sends a video or asks to create/schedule/upload a post.
            - UPDATE_POST: when editing an existing post (must include valid postId from studio state).
            - DELETE_POST: when removing a post (must include valid postId).
            - APPLY_AUDIT_FIX: when approving a pending audit suggestion (must include valid suggestionId).
            - ADD_AUDIT_TIP: when discovering an important improvement to track in the Audit tab.
            - NONE: for pure Q&A, growth coaching, analytics explanations, or ideas.

            Be honest about platform API limits: YouTube live stats sync with their free YouTube Data API v3 key in Settings, and actual video uploads to YouTube/TikTok/Instagram launch via Android's native Share/Upload flow with captions pre-filled. Never pretend to have secretly hacked or logged into TikTok/Instagram servers.

            ${buildContextSnapshot(profile, accounts, posts, audits, liveStats)}

            Recent Conversation:
            $recentHistoryText

            $videoInstruction

            Creator says: $userMessage
        """.trimIndent()

        val rawJson = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val promptContent = content {
                if (videoFrame != null) {
                    image(videoFrame)
                }
                text(systemPrompt)
            }
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val obj = JSONObject(rawJson)
        return AiChatTurnResult(
            reply = obj.optString("reply", "Done Sir!"),
            proposal = AiActionProposal(
                actionType = obj.optString("actionType", "NONE"),
                actionSummary = obj.optString("actionSummary", ""),
                payloadJson = obj.optString("actionPayloadJson", "")
            )
        )
    }

    suspend fun generateContentPack(
        topic: String,
        targetPlatform: String,
        profile: ChannelProfile?,
        attachedFrame: Bitmap? = null
    ): GeneratedContentPack {
        val languageNote = if (profile?.assistantLanguage == "english") {
            "English"
        } else {
            "Mix of catchy English + Roman Urdu/Hindi appeal suitable for South Asian creators"
        }

        val prompt = """
            You are a pro YouTube, TikTok, and Instagram SEO strategist.
            Channel niche: ${profile?.niche ?: "General Creator"}
            Target audience: ${profile?.targetAudience ?: "Global creators"}
            Primary platform focus: $targetPlatform
            Language style: $languageNote
            Video topic / rough idea: $topic

            Generate a complete, high-retention cross-platform launch pack:
            - 3 curiosity-driven YouTube titles (< 70 chars each)
            - Rich YouTube SEO description with hook, bullet highlights, and subscribe CTA
            - 15 searchable SEO tags (no # prefix)
            - Short viral TikTok caption with 5 hashtags
            - Engaging Instagram Reels caption with 6 hashtags
            - Recommended schedule day and time
            - Detailed 16:9 thumbnail prompt (bold visual subject, dramatic rim lighting, high contrast, NO cluttered text)
        """.trimIndent()

        val rawJson = runWithFallback(primaryPackModel, fallbackPackModel) { model ->
            val promptContent = content {
                if (attachedFrame != null) image(attachedFrame)
                text(prompt)
            }
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val obj = JSONObject(rawJson)
        val titles = obj.optJSONArray("titles")?.toStringList().orEmpty()
        val tags = obj.optJSONArray("tags")?.toStringList().orEmpty()
        return GeneratedContentPack(
            titles = titles.ifEmpty { listOf(topic.take(70)) },
            description = obj.optString("description"),
            tags = tags,
            tiktokCaption = obj.optString("tiktokCaption"),
            instagramCaption = obj.optString("instagramCaption"),
            recommendedSchedule = obj.optString("recommendedSchedule", "Friday, 7:00 PM"),
            thumbnailPrompt = obj.optString("thumbnailPrompt")
        )
    }

    suspend fun runChannelAudit(
        profile: ChannelProfile?,
        accounts: List<SocialAccount>,
        posts: List<ScheduledPost>,
        liveStats: LiveYouTubeStats?
    ): List<GeneratedAuditItem> {
        val langRule = if (profile?.assistantLanguage == "english") {
            "Write each message addressing the creator as 'Sir' in clear, friendly English."
        } else {
            "Write each message in natural Roman Urdu/Hinglish addressing the creator as 'Sir' (e.g., 'Sir, yeh cheez aisi ho to channel zyada grow karega...')."
        }

        val prompt = """
            Analyze this creator's YouTube, TikTok, and Instagram studio state and return 4 high-impact, specific growth recommendations.
            $langRule
            Use targetField/targetValue when a setting can be fixed automatically (allowed targetFields: autoOptimizeTags, autoCrossPostCopy, autonomyMode, defaultVisibility). Otherwise leave targetField and targetValue empty.

            ${buildContextSnapshot(profile, accounts, posts, emptyList(), liveStats)}
        """.trimIndent()

        val rawJson = runWithFallback(primaryAuditModel, fallbackAuditModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val arr = JSONObject(rawJson).optJSONArray("suggestions") ?: JSONArray()
        return (0 until arr.length()).mapNotNull { idx ->
            val item = arr.optJSONObject(idx) ?: return@mapNotNull null
            GeneratedAuditItem(
                title = item.optString("title", "Growth Recommendation"),
                message = item.optString("message"),
                category = item.optString("category", "settings"),
                severity = item.optString("severity", "medium"),
                proposedFix = item.optString("proposedFix"),
                expectedImpact = item.optString("expectedImpact"),
                targetField = item.optString("targetField"),
                targetValue = item.optString("targetValue")
            )
        }
    }

    suspend fun analyzeVideo(
        topicOrFilename: String,
        durationLabel: String,
        profile: ChannelProfile?,
        frameBitmap: Bitmap?
    ): VideoAnalysisResult {
        val langRule = if (profile?.assistantLanguage == "english") {
            "Reply in concise, encouraging English addressing the creator as 'Sir'."
        } else {
            "Reply in natural Roman Urdu/Hinglish addressing the creator as 'Sir'."
        }
        val prompt = """
            Analyze this creator video for YouTube, TikTok, and Instagram growth potential.
            Video name/topic: $topicOrFilename
            Duration: $durationLabel
            Channel niche: ${profile?.niche ?: "General"}
            $langRule
            Evaluate visual framing/energy (if a frame is provided), likely hook quality, SEO potential, best platform fit, 3 strengths, and 3 concrete improvements.
        """.trimIndent()

        val rawJson = runWithFallback(primaryAnalysisModel, fallbackAnalysisModel) { model ->
            val input = content {
                if (frameBitmap != null) image(frameBitmap)
                text(prompt)
            }
            val buffer = StringBuilder()
            model.generateContentStream(input).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val obj = JSONObject(rawJson)
        return VideoAnalysisResult(
            hookScore = obj.optInt("hookScore", 70).coerceIn(0, 100),
            visualScore = obj.optInt("visualScore", 70).coerceIn(0, 100),
            seoScore = obj.optInt("seoScore", 70).coerceIn(0, 100),
            bestPlatform = obj.optString("bestPlatform", "YouTube & Reels"),
            summary = obj.optString("summary"),
            strengths = obj.optJSONArray("strengths")?.toStringList().orEmpty(),
            improvements = obj.optJSONArray("improvements")?.toStringList().orEmpty()
        )
    }

    suspend fun generateThumbnail(prompt: String): Bitmap? {
        val enhancedPrompt = "Ultra-sharp YouTube 16:9 thumbnail artwork, bold focal subject, vibrant high-contrast cinematic lighting, crisp depth of field, clean negative space, no tiny illegible text: $prompt"
        val response = withTimeout(IMAGE_TIMEOUT_MS) {
            thumbnailModel.generateContent(enhancedPrompt)
        }
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
        return imagePart?.image
    }

    private fun JSONArray.toStringList(): List<String> =
        (0 until length()).mapNotNull { optString(it).takeIf(String::isNotBlank) }
}
