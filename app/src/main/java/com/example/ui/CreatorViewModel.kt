package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.AiActionProposal
import com.example.ai.CreatorAiService
import com.example.core.AttachedVideo
import com.example.core.inspectPickedVideo
import com.example.data.AuditSuggestion
import com.example.data.ChannelProfile
import com.example.data.ChatMessage
import com.example.data.CreatorRepository
import com.example.data.GeneratedContentPack
import com.example.data.LiveYouTubeStats
import com.example.data.LocalPreferences
import com.example.data.ScheduledPost
import com.example.data.SocialAccount
import com.example.data.VideoAnalysisResult
import com.example.data.YouTubeApiClient
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "CreatorViewModel"

sealed interface AsyncUiState<out T> {
    data object Idle : AsyncUiState<Nothing>
    data object Loading : AsyncUiState<Nothing>
    data class Success<T>(val data: T) : AsyncUiState<T>
    data class Error(val message: String) : AsyncUiState<Nothing>
}

class CreatorViewModel(
    private val repository: CreatorRepository,
    private val localPrefs: LocalPreferences,
    private val aiService: CreatorAiService,
    private val youTubeApiClient: YouTubeApiClient,
    private val displayName: String?
) : ViewModel() {

    val profile: StateFlow<ChannelProfile?> = repository.observeProfile()
        .catch { error ->
            handleStreamError("observeProfile", error)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val socialAccounts: StateFlow<List<SocialAccount>> = repository.observeSocialAccounts()
        .catch { error ->
            handleStreamError("observeSocialAccounts", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val scheduledPosts: StateFlow<List<ScheduledPost>> = repository.observeScheduledPosts()
        .catch { error ->
            handleStreamError("observeScheduledPosts", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val auditSuggestions: StateFlow<List<AuditSuggestion>> = repository.observeAuditSuggestions()
        .catch { error ->
            handleStreamError("observeAuditSuggestions", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val chatMessages: StateFlow<List<ChatMessage>> = repository.observeChatMessages()
        .catch { error ->
            handleStreamError("observeChatMessages", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val savedYouTubeApiKey: StateFlow<String> = localPrefs.youtubeApiKey
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "")

    val savedYouTubeChannelInput: StateFlow<String> = localPrefs.youtubeChannelInput
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "")

    private val _liveYouTubeState = MutableStateFlow<AsyncUiState<LiveYouTubeStats>>(AsyncUiState.Idle)
    val liveYouTubeState: StateFlow<AsyncUiState<LiveYouTubeStats>> = _liveYouTubeState.asStateFlow()

    private val _chatBusy = MutableStateFlow(false)
    val chatBusy: StateFlow<Boolean> = _chatBusy.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _attachedChatVideo = MutableStateFlow<AttachedVideo?>(null)
    val attachedChatVideo: StateFlow<AttachedVideo?> = _attachedChatVideo.asStateFlow()

    private val _lastChatVideoUriByMessage = MutableStateFlow<Map<String, Uri>>(emptyMap())
    val lastChatVideoUriByMessage: StateFlow<Map<String, Uri>> = _lastChatVideoUriByMessage.asStateFlow()

    private val _studioPackState = MutableStateFlow<AsyncUiState<GeneratedContentPack>>(AsyncUiState.Idle)
    val studioPackState: StateFlow<AsyncUiState<GeneratedContentPack>> = _studioPackState.asStateFlow()

    private val _thumbnailState = MutableStateFlow<AsyncUiState<Bitmap>>(AsyncUiState.Idle)
    val thumbnailState: StateFlow<AsyncUiState<Bitmap>> = _thumbnailState.asStateFlow()

    private val _videoAnalysisState = MutableStateFlow<AsyncUiState<VideoAnalysisResult>>(AsyncUiState.Idle)
    val videoAnalysisState: StateFlow<AsyncUiState<VideoAnalysisResult>> = _videoAnalysisState.asStateFlow()

    private val _auditState = MutableStateFlow<AsyncUiState<Int>>(AsyncUiState.Idle)
    val auditState: StateFlow<AsyncUiState<Int>> = _auditState.asStateFlow()

    private val _toastEvent = MutableStateFlow<String?>(null)
    val toastEvent: StateFlow<String?> = _toastEvent.asStateFlow()

    private val _studioVideo = MutableStateFlow<AttachedVideo?>(null)
    val studioVideo: StateFlow<AttachedVideo?> = _studioVideo.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeedData(displayName).onFailure { err ->
                Log.e(TAG, "Failed to seed initial studio data", err)
                _toastEvent.value = err.localizedMessage ?: "Failed to load studio profile."
            }
        }
    }

    private fun handleStreamError(source: String, error: Throwable) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        Log.e(TAG, "$source stream error", fsError ?: error)
        _toastEvent.value = (fsError ?: error).localizedMessage ?: "Sync error."
    }

    fun consumeToast() {
        _toastEvent.value = null
    }

    fun clearChatError() {
        _chatError.value = null
    }

    fun attachVideoToChat(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val video = inspectPickedVideo(context.applicationContext, uri)
                _attachedChatVideo.value = video
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _chatError.value = "Could not read video: ${e.localizedMessage}"
            }
        }
    }

    fun removeChatVideo() {
        _attachedChatVideo.value = null
    }

    fun attachVideoToStudio(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val video = inspectPickedVideo(context.applicationContext, uri)
                _studioVideo.value = video
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _toastEvent.value = "Could not read video: ${e.localizedMessage}"
            }
        }
    }

    fun removeStudioVideo() {
        _studioVideo.value = null
    }

    fun sendChatMessage(rawPrompt: String) {
        val attached = _attachedChatVideo.value
        val userText = rawPrompt.trim().ifBlank {
            if (attached != null) "Maine yeh video bheja hai — iska SEO title, description, tags aur cross-platform captions bana kar schedule kar do!" else return
        }
        if (_chatBusy.value) return

        viewModelScope.launch {
            _chatBusy.value = true
            _chatError.value = null
            val displayUserText = if (attached != null) {
                "Video Attached: ${attached.displayName} (${attached.durationLabel})\n$userText"
            } else userText

            val userMsgId = repository.addChatMessage(sender = "user", content = displayUserText).getOrNull()
            if (userMsgId != null && attached != null) {
                _lastChatVideoUriByMessage.value = _lastChatVideoUriByMessage.value + (userMsgId to attached.uri)
            }
            _attachedChatVideo.value = null

            try {
                val currentLive = (_liveYouTubeState.value as? AsyncUiState.Success)?.data
                val result = aiService.chatWithManager(
                    userMessage = userText,
                    profile = profile.value,
                    accounts = socialAccounts.value,
                    posts = scheduledPosts.value,
                    audits = auditSuggestions.value,
                    recentMessages = chatMessages.value,
                    liveStats = currentLive,
                    videoFrame = attached?.previewFrame,
                    videoFileName = attached?.displayName,
                    videoDuration = attached?.durationLabel
                )

                val proposal = result.proposal
                val hasAction = proposal.actionType != "NONE" && proposal.payloadJson.isNotBlank()
                val shouldAutoRun = hasAction && (
                    profile.value?.autonomyMode == "auto_apply" ||
                        userText.contains("kar do", ignoreCase = true) ||
                        userText.contains("apply", ignoreCase = true)
                    )

                if (shouldAutoRun) {
                    val execSummary = executeAiAction(proposal)
                    val assistantMsgId = repository.addChatMessage(
                        sender = "assistant",
                        content = result.reply,
                        actionSummary = execSummary,
                        actionType = proposal.actionType,
                        actionPayload = proposal.payloadJson,
                        actionStatus = "executed"
                    ).getOrNull()
                    if (assistantMsgId != null && attached != null) {
                        _lastChatVideoUriByMessage.value = _lastChatVideoUriByMessage.value + (assistantMsgId to attached.uri)
                    }
                } else {
                    val assistantMsgId = repository.addChatMessage(
                        sender = "assistant",
                        content = result.reply,
                        actionSummary = if (hasAction) proposal.actionSummary else "",
                        actionType = if (hasAction) proposal.actionType else "",
                        actionPayload = if (hasAction) proposal.payloadJson else "",
                        actionStatus = if (hasAction) "pending" else "none"
                    ).getOrNull()
                    if (assistantMsgId != null && attached != null) {
                        _lastChatVideoUriByMessage.value = _lastChatVideoUriByMessage.value + (assistantMsgId to attached.uri)
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat timed out", e)
                _chatError.value = "AI response timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat failed", e)
                _chatError.value = e.localizedMessage ?: "AI Manager encountered an error."
            } finally {
                _chatBusy.value = false
            }
        }
    }

    fun approveChatAction(message: ChatMessage) {
        if (message.actionType.isBlank() || message.actionPayload.isBlank()) return
        viewModelScope.launch {
            try {
                val summary = executeAiAction(
                    AiActionProposal(
                        actionType = message.actionType,
                        actionSummary = message.actionSummary,
                        payloadJson = message.actionPayload
                    )
                )
                repository.updateChatActionStatus(message.id, "executed", summary)
                _toastEvent.value = summary
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _toastEvent.value = e.localizedMessage ?: "Could not execute action."
            }
        }
    }

    fun cancelChatAction(message: ChatMessage) {
        viewModelScope.launch {
            repository.updateChatActionStatus(message.id, "cancelled", "Cancelled by creator")
        }
    }

    private suspend fun executeAiAction(proposal: AiActionProposal): String {
        val obj = JSONObject(proposal.payloadJson)
        return when (proposal.actionType) {
            "UPDATE_CHANNEL_SETTINGS" -> {
                val map = mutableMapOf<String, Any>()
                obj.optString("channelName").takeIf(String::isNotBlank)?.let { map["channelName"] = it }
                obj.optString("niche").takeIf(String::isNotBlank)?.let { map["niche"] = it }
                obj.optString("targetAudience").takeIf(String::isNotBlank)?.let { map["targetAudience"] = it }
                obj.optString("assistantLanguage").takeIf { it in setOf("hinglish", "english") }?.let { map["assistantLanguage"] = it }
                obj.optString("autonomyMode").takeIf { it in setOf("ask_first", "auto_apply") }?.let { map["autonomyMode"] = it }
                obj.optString("defaultVisibility").takeIf { it in setOf("public", "unlisted", "private") }?.let { map["defaultVisibility"] = it }
                obj.optString("defaultCategory").takeIf(String::isNotBlank)?.let { map["defaultCategory"] = it }
                if (obj.has("autoOptimizeTags")) map["autoOptimizeTags"] = obj.optBoolean("autoOptimizeTags")
                if (obj.has("autoCrossPostCopy")) map["autoCrossPostCopy"] = obj.optBoolean("autoCrossPostCopy")
                repository.updateChannelProfile(map).getOrThrow()
                "Updated channel settings"
            }
            "UPDATE_ACCOUNT" -> {
                val platform = obj.optString("platform", "youtube").lowercase()
                val map = mutableMapOf<String, Any>()
                obj.optString("handle").takeIf(String::isNotBlank)?.let { map["handle"] = it }
                obj.optString("displayName").takeIf(String::isNotBlank)?.let { map["displayName"] = it }
                obj.optString("bestPostWindow").takeIf(String::isNotBlank)?.let { map["bestPostWindow"] = it }
                obj.optString("bioNotes").takeIf(String::isNotBlank)?.let { map["bioNotes"] = it }
                if (obj.has("autoPostEnabled")) map["autoPostEnabled"] = obj.optBoolean("autoPostEnabled")
                repository.updateSocialAccount(platform, map).getOrThrow()
                "Updated ${platform.replaceFirstChar(Char::uppercase)} account"
            }
            "CREATE_SCHEDULED_POST" -> {
                val tags = obj.optJSONArray("tags")?.toList().orEmpty()
                val title = obj.optString("title", "AI Scheduled Video")
                repository.createScheduledPost(
                    title = title,
                    description = obj.optString("description"),
                    tags = tags,
                    platform = obj.optString("platform", "all"),
                    tiktokCaption = obj.optString("tiktokCaption"),
                    instagramCaption = obj.optString("instagramCaption"),
                    thumbnailPrompt = obj.optString("thumbnailPrompt"),
                    scheduledFor = obj.optString("scheduledFor", "Tomorrow, 7:00 PM"),
                    status = obj.optString("status", "scheduled"),
                    createdByAi = true
                ).getOrThrow()
                "Scheduled: ${title.take(40)}"
            }
            "UPDATE_POST" -> {
                val postId = obj.optString("postId")
                val map = mutableMapOf<String, Any>()
                obj.optString("title").takeIf(String::isNotBlank)?.let { map["title"] = it }
                obj.optString("description").takeIf(String::isNotBlank)?.let { map["description"] = it }
                obj.optString("scheduledFor").takeIf(String::isNotBlank)?.let { map["scheduledFor"] = it }
                obj.optString("status").takeIf { it in setOf("draft", "scheduled", "published") }?.let { map["status"] = it }
                obj.optJSONArray("tags")?.toList()?.takeIf { it.isNotEmpty() }?.let { map["tags"] = it }
                repository.updateScheduledPost(postId, map).getOrThrow()
                "Updated scheduled post"
            }
            "DELETE_POST" -> {
                val postId = obj.optString("postId")
                repository.deleteScheduledPost(postId).getOrThrow()
                "Deleted post from queue"
            }
            "APPLY_AUDIT_FIX" -> {
                val suggestionId = obj.optString("suggestionId")
                val match = auditSuggestions.value.firstOrNull { it.id == suggestionId }
                if (match != null) {
                    applyAuditSuggestion(match)
                    "Applied: ${match.title}"
                } else {
                    repository.updateAuditStatus(suggestionId, "applied").getOrThrow()
                    "Marked audit suggestion applied"
                }
            }
            "ADD_AUDIT_TIP" -> {
                repository.addAuditSuggestion(
                    title = obj.optString("title", "AI Growth Tip"),
                    message = obj.optString("message"),
                    category = obj.optString("category", "settings"),
                    severity = obj.optString("severity", "tip"),
                    proposedFix = obj.optString("proposedFix", "Review recommendation"),
                    expectedImpact = obj.optString("expectedImpact")
                ).getOrThrow()
                "Added new growth tip to Audit"
            }
            else -> "No channel changes required"
        }
    }

    fun generateStudioPack(topic: String, platform: String) {
        if (topic.isBlank()) {
            _studioPackState.value = AsyncUiState.Error("Enter a video topic or attach a video first.")
            return
        }
        viewModelScope.launch {
            _studioPackState.value = AsyncUiState.Loading
            try {
                val pack = aiService.generateContentPack(
                    topic = topic,
                    targetPlatform = platform,
                    profile = profile.value,
                    attachedFrame = _studioVideo.value?.previewFrame
                )
                _studioPackState.value = AsyncUiState.Success(pack)
            } catch (e: TimeoutCancellationException) {
                _studioPackState.value = AsyncUiState.Error("SEO generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "SEO pack generation failed", e)
                _studioPackState.value = AsyncUiState.Error(e.localizedMessage ?: "Failed to generate content pack.")
            }
        }
    }

    fun analyzeStudioVideo(topicOrTitle: String) {
        val video = _studioVideo.value
        val label = topicOrTitle.trim().ifBlank { video?.displayName.orEmpty() }
        if (label.isBlank()) {
            _videoAnalysisState.value = AsyncUiState.Error("Attach a video or enter a video title to analyze.")
            return
        }
        viewModelScope.launch {
            _videoAnalysisState.value = AsyncUiState.Loading
            try {
                val result = aiService.analyzeVideo(
                    topicOrFilename = label,
                    durationLabel = video?.durationLabel ?: "Unknown",
                    profile = profile.value,
                    frameBitmap = video?.previewFrame
                )
                _videoAnalysisState.value = AsyncUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                _videoAnalysisState.value = AsyncUiState.Error("Video analysis timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Video analysis failed", e)
                _videoAnalysisState.value = AsyncUiState.Error(e.localizedMessage ?: "Analysis failed.")
            }
        }
    }

    fun generateAiThumbnail(prompt: String) {
        if (prompt.isBlank()) {
            _thumbnailState.value = AsyncUiState.Error("Enter a thumbnail visual idea first.")
            return
        }
        viewModelScope.launch {
            _thumbnailState.value = AsyncUiState.Loading
            try {
                val bitmap = aiService.generateThumbnail(prompt)
                if (bitmap != null) {
                    _thumbnailState.value = AsyncUiState.Success(bitmap)
                } else {
                    _thumbnailState.value = AsyncUiState.Error("No image was returned by the model.")
                }
            } catch (e: TimeoutCancellationException) {
                _thumbnailState.value = AsyncUiState.Error("Thumbnail generation timed out after 60s. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Thumbnail generation failed", e)
                _thumbnailState.value = AsyncUiState.Error(
                    e.localizedMessage ?: "Thumbnail generation failed. Ensure Firebase Blaze billing is active for image models."
                )
            }
        }
    }

    fun savePackAsScheduledPost(
        title: String,
        pack: GeneratedContentPack,
        platform: String
    ) {
        viewModelScope.launch {
            repository.createScheduledPost(
                title = title,
                description = pack.description,
                tags = pack.tags,
                platform = platform,
                tiktokCaption = pack.tiktokCaption,
                instagramCaption = pack.instagramCaption,
                thumbnailPrompt = pack.thumbnailPrompt,
                scheduledFor = pack.recommendedSchedule,
                status = "scheduled",
                createdByAi = true
            ).onSuccess {
                _toastEvent.value = "Saved to Schedule queue!"
            }.onFailure {
                _toastEvent.value = it.localizedMessage ?: "Could not save post."
            }
        }
    }

    fun markPostStatus(postId: String, newStatus: String) {
        viewModelScope.launch {
            repository.updateScheduledPost(postId, mapOf("status" to newStatus))
                .onSuccess { _toastEvent.value = "Post marked as $newStatus" }
                .onFailure { _toastEvent.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            repository.deleteScheduledPost(postId)
                .onSuccess { _toastEvent.value = "Post removed" }
                .onFailure { _toastEvent.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    fun runChannelAudit() {
        viewModelScope.launch {
            _auditState.value = AsyncUiState.Loading
            try {
                val live = (_liveYouTubeState.value as? AsyncUiState.Success)?.data
                val suggestions = aiService.runChannelAudit(
                    profile = profile.value,
                    accounts = socialAccounts.value,
                    posts = scheduledPosts.value,
                    liveStats = live
                )
                suggestions.forEach { item ->
                    repository.addAuditSuggestion(
                        title = item.title,
                        message = item.message,
                        category = item.category,
                        severity = item.severity,
                        proposedFix = item.proposedFix,
                        expectedImpact = item.expectedImpact,
                        targetField = item.targetField,
                        targetValue = item.targetValue
                    )
                }
                _auditState.value = AsyncUiState.Success(suggestions.size)
                _toastEvent.value = "${suggestions.size} new AI growth tips ready!"
            } catch (e: TimeoutCancellationException) {
                _auditState.value = AsyncUiState.Error("Audit timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Audit failed", e)
                _auditState.value = AsyncUiState.Error(e.localizedMessage ?: "Audit failed.")
            }
        }
    }

    fun applyAuditSuggestion(suggestion: AuditSuggestion) {
        viewModelScope.launch {
            val profileUpdates = mutableMapOf<String, Any>()
            when (suggestion.targetField) {
                "autoOptimizeTags" -> profileUpdates["autoOptimizeTags"] = suggestion.targetValue.equals("true", true)
                "autoCrossPostCopy" -> profileUpdates["autoCrossPostCopy"] = suggestion.targetValue.equals("true", true)
                "autonomyMode" -> if (suggestion.targetValue in setOf("ask_first", "auto_apply")) {
                    profileUpdates["autonomyMode"] = suggestion.targetValue
                }
                "defaultVisibility" -> if (suggestion.targetValue in setOf("public", "unlisted", "private")) {
                    profileUpdates["defaultVisibility"] = suggestion.targetValue
                }
            }
            if (profileUpdates.isNotEmpty()) {
                repository.updateChannelProfile(profileUpdates)
            }
            repository.updateAuditStatus(suggestion.id, "applied")
                .onSuccess { _toastEvent.value = "Applied: ${suggestion.title}" }
                .onFailure { _toastEvent.value = it.localizedMessage ?: "Could not apply fix." }
        }
    }

    fun dismissAuditSuggestion(suggestionId: String) {
        viewModelScope.launch {
            repository.updateAuditStatus(suggestionId, "dismissed")
        }
    }

    fun updateProfileSettings(updates: Map<String, Any>) {
        viewModelScope.launch {
            repository.updateChannelProfile(updates)
                .onSuccess { _toastEvent.value = "Channel settings saved" }
                .onFailure { _toastEvent.value = it.localizedMessage ?: "Failed to save settings" }
        }
    }

    fun updateSocialAccount(platform: String, updates: Map<String, Any>) {
        viewModelScope.launch {
            repository.updateSocialAccount(platform, updates)
                .onSuccess { _toastEvent.value = "${platform.replaceFirstChar(Char::uppercase)} updated" }
                .onFailure { _toastEvent.value = it.localizedMessage ?: "Failed to update account" }
        }
    }

    fun saveAndSyncYouTubeApi(apiKey: String, channelIdOrHandle: String) {
        viewModelScope.launch {
            _liveYouTubeState.value = AsyncUiState.Loading
            localPrefs.saveYouTubeConfig(apiKey, channelIdOrHandle)
            repository.updateChannelProfile(mapOf("youtubeChannelId" to channelIdOrHandle.trim()))

            if (apiKey.isBlank()) {
                _liveYouTubeState.value = AsyncUiState.Error("Saved channel handle. Add a free YouTube Data API v3 key to pull live stats.")
                return@launch
            }

            youTubeApiClient.fetchLiveChannelStats(apiKey, channelIdOrHandle)
                .onSuccess { stats ->
                    _liveYouTubeState.value = AsyncUiState.Success(stats)
                    repository.updateSocialAccount(
                        "youtube",
                        mapOf(
                            "displayName" to stats.title,
                            "handle" to stats.customUrl,
                            "followersCount" to stats.subscribers,
                            "totalViews" to stats.views,
                            "videoCount" to stats.videoCount,
                            "connectionStatus" to "live_api"
                        )
                    )
                    _toastEvent.value = "Synced live stats for ${stats.title}!"
                }
                .onFailure { err ->
                    _liveYouTubeState.value = AsyncUiState.Error(err.localizedMessage ?: "YouTube API sync failed.")
                }
        }
    }

    private fun JSONArray.toList(): List<String> =
        (0 until length()).mapNotNull { optString(it).takeIf(String::isNotBlank) }

    companion object {
        fun provideFactory(
            context: Context,
            displayName: String?
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                CreatorViewModel(
                    repository = CreatorRepository(context.applicationContext),
                    localPrefs = LocalPreferences(context.applicationContext),
                    aiService = CreatorAiService(),
                    youTubeApiClient = YouTubeApiClient(),
                    displayName = displayName
                )
            }
        }
    }
}
