package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CreatorRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access CreatorPilot.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeProfile(): Flow<ChannelProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid/profile/settings"
        emitAll(
            userDoc(uid).collection("profile").document("settings")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            ChannelProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeSocialAccounts(): Flow<List<SocialAccount>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/socialAccounts"
        emitAll(
            userDoc(uid).collection("socialAccounts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SocialAccount::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy {
                        when (it.platform) {
                            "youtube" -> 0
                            "tiktok" -> 1
                            else -> 2
                        }
                    }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeScheduledPosts(): Flow<List<ScheduledPost>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/scheduledPosts"
        emitAll(
            userDoc(uid).collection("scheduledPosts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ScheduledPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAuditSuggestions(): Flow<List<AuditSuggestion>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/auditSuggestions"
        emitAll(
            userDoc(uid).collection("auditSuggestions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AuditSuggestion::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeChatMessages(): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/chatMessages"
        emitAll(
            userDoc(uid).collection("chatMessages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureSeedData(displayName: String?): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val profileRef = userDoc(uid).collection("profile").document("settings")
            path = profileRef.path
            val profileSnap = profileRef.get().await()
            val cleanName = displayName?.takeIf { it.isNotBlank() }?.take(80) ?: "My Creator Studio"
            val handleBase = cleanName.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "creator" }.take(20)

            if (!profileSnap.exists()) {
                profileRef.set(
                    mapOf(
                        "userId" to uid,
                        "channelName" to cleanName,
                        "niche" to "Tech & Tutorials",
                        "targetAudience" to "Urdu, Hindi & English viewers",
                        "assistantLanguage" to "hinglish",
                        "autonomyMode" to "ask_first",
                        "defaultVisibility" to "public",
                        "defaultCategory" to "Science & Technology",
                        "autoOptimizeTags" to true,
                        "autoCrossPostCopy" to true,
                        "youtubeChannelId" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val accountsRef = userDoc(uid).collection("socialAccounts")
            val existingAccounts = accountsRef.get().await()
            if (existingAccounts.isEmpty) {
                val defaults = listOf(
                    "youtube" to mapOf(
                        "userId" to uid,
                        "platform" to "youtube",
                        "handle" to "@$handleBase",
                        "displayName" to cleanName,
                        "followersCount" to 0L,
                        "totalViews" to 0L,
                        "videoCount" to 0L,
                        "connectionStatus" to "studio_linked",
                        "autoPostEnabled" to true,
                        "bestPostWindow" to "Fri & Sun, 7:00 PM",
                        "bioNotes" to "Connect free YouTube Data API v3 key in Settings for live sync",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    "tiktok" to mapOf(
                        "userId" to uid,
                        "platform" to "tiktok",
                        "handle" to "@$handleBase",
                        "displayName" to "$cleanName Shorts",
                        "followersCount" to 0L,
                        "totalViews" to 0L,
                        "videoCount" to 0L,
                        "connectionStatus" to "studio_linked",
                        "autoPostEnabled" to true,
                        "bestPostWindow" to "Daily, 8:30 PM",
                        "bioNotes" to "Cross-post short hooks from YouTube videos",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    "instagram" to mapOf(
                        "userId" to uid,
                        "platform" to "instagram",
                        "handle" to "@$handleBase",
                        "displayName" to cleanName,
                        "followersCount" to 0L,
                        "totalViews" to 0L,
                        "videoCount" to 0L,
                        "connectionStatus" to "studio_linked",
                        "autoPostEnabled" to true,
                        "bestPostWindow" to "Tue, Thu & Sat, 6:00 PM",
                        "bioNotes" to "Reels captions & hashtag packs synced via AI",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                defaults.forEach { (id, payload) ->
                    accountsRef.document(id).set(payload).await()
                }
            }

            val chatRef = userDoc(uid).collection("chatMessages")
            if (chatRef.get().await().isEmpty) {
                chatRef.add(
                    mapOf(
                        "userId" to uid,
                        "sender" to "assistant",
                        "content" to "Assalam-o-Alaikum Sir! Main aapka **CreatorPilot AI Manager** hoon.\n\nMujhse seedha chat par baat karein — main aapke **YouTube, TikTok aur Instagram** accounts dekh sakta hoon, settings update kar sakta hoon, SEO titles/tags aur thumbnails plan kar sakta hoon, aur posts schedule bhi kar sakta hoon.\n\nBataiye, aaj channel ke liye kya karein?",
                        "actionSummary" to "",
                        "actionType" to "",
                        "actionPayload" to "",
                        "actionStatus" to "none",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateChannelProfile(updates: Map<String, Any>): Result<Unit> {
        var path = "users/profile"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("profile").document("settings")
            path = ref.path
            val allowed = setOf(
                "channelName", "niche", "targetAudience", "assistantLanguage",
                "autonomyMode", "defaultVisibility", "defaultCategory",
                "autoOptimizeTags", "autoCrossPostCopy", "youtubeChannelId"
            )
            val safeUpdates = updates.filterKeys { it in allowed }.toMutableMap()
            safeUpdates["updatedAt"] = FieldValue.serverTimestamp()
            ref.update(safeUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSocialAccount(platform: String, updates: Map<String, Any>): Result<Unit> {
        val docId = platform.lowercase().takeIf { it in setOf("youtube", "tiktok", "instagram") }
            ?: return Result.failure(IllegalArgumentException("Unsupported platform: $platform"))
        var path = "users/socialAccounts/$docId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("socialAccounts").document(docId)
            path = ref.path
            val allowed = setOf(
                "handle", "displayName", "followersCount", "totalViews",
                "videoCount", "connectionStatus", "autoPostEnabled",
                "bestPostWindow", "bioNotes"
            )
            val safeUpdates = updates.filterKeys { it in allowed }.toMutableMap()
            safeUpdates["updatedAt"] = FieldValue.serverTimestamp()
            ref.update(safeUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createScheduledPost(
        title: String,
        description: String,
        tags: List<String>,
        platform: String,
        tiktokCaption: String = "",
        instagramCaption: String = "",
        thumbnailPrompt: String = "",
        scheduledFor: String = "Tomorrow, 7:00 PM",
        status: String = "scheduled",
        createdByAi: Boolean = false
    ): Result<String> {
        var path = "users/scheduledPosts"
        return try {
            val uid = requireUserId()
            val colRef = userDoc(uid).collection("scheduledPosts")
            val docRef = colRef.document()
            path = docRef.path
            val cleanPlatform = platform.lowercase().takeIf { it in setOf("youtube", "tiktok", "instagram", "all") } ?: "all"
            val cleanStatus = status.lowercase().takeIf { it in setOf("draft", "scheduled", "published") } ?: "scheduled"
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().ifBlank { "Untitled Video" }.take(180),
                "description" to description.trim().take(4000),
                "tags" to tags.map { it.trim().take(40) }.filter { it.isNotBlank() }.take(25),
                "platform" to cleanPlatform,
                "tiktokCaption" to tiktokCaption.trim().take(2000),
                "instagramCaption" to instagramCaption.trim().take(2000),
                "thumbnailPrompt" to thumbnailPrompt.trim().take(1000),
                "scheduledFor" to scheduledFor.trim().ifBlank { "Tomorrow, 7:00 PM" }.take(100),
                "status" to cleanStatus,
                "createdByAi" to createdByAi,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateScheduledPost(postId: String, updates: Map<String, Any>): Result<Unit> {
        var path = "users/scheduledPosts/$postId"
        return try {
            require(postId.isNotBlank()) { "Post ID cannot be blank" }
            val uid = requireUserId()
            val ref = userDoc(uid).collection("scheduledPosts").document(postId)
            path = ref.path
            val allowed = setOf(
                "title", "description", "tags", "platform",
                "tiktokCaption", "instagramCaption", "thumbnailPrompt",
                "scheduledFor", "status"
            )
            val safeUpdates = updates.filterKeys { it in allowed }.toMutableMap()
            safeUpdates["updatedAt"] = FieldValue.serverTimestamp()
            ref.update(safeUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteScheduledPost(postId: String): Result<Unit> {
        var path = "users/scheduledPosts/$postId"
        return try {
            require(postId.isNotBlank()) { "Post ID cannot be blank" }
            val uid = requireUserId()
            val ref = userDoc(uid).collection("scheduledPosts").document(postId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addAuditSuggestion(
        title: String,
        message: String,
        category: String,
        severity: String,
        proposedFix: String,
        expectedImpact: String = "",
        targetField: String = "",
        targetValue: String = ""
    ): Result<String> {
        var path = "users/auditSuggestions"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("auditSuggestions").document()
            path = docRef.path
            val cleanCat = category.lowercase().takeIf {
                it in setOf("title", "tags", "thumbnail", "schedule", "settings", "cross_platform")
            } ?: "settings"
            val cleanSev = severity.lowercase().takeIf {
                it in setOf("high", "medium", "tip")
            } ?: "medium"
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().ifBlank { "Growth Tip" }.take(140),
                    "message" to message.trim().ifBlank { "Check this optimization." }.take(1200),
                    "category" to cleanCat,
                    "severity" to cleanSev,
                    "proposedFix" to proposedFix.trim().ifBlank { "Review setting" }.take(600),
                    "expectedImpact" to expectedImpact.trim().take(200),
                    "targetField" to targetField.trim().take(80),
                    "targetValue" to targetValue.trim().take(400),
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAuditStatus(suggestionId: String, status: String): Result<Unit> {
        var path = "users/auditSuggestions/$suggestionId"
        return try {
            require(suggestionId.isNotBlank()) { "Suggestion ID cannot be blank" }
            val uid = requireUserId()
            val ref = userDoc(uid).collection("auditSuggestions").document(suggestionId)
            path = ref.path
            val cleanStatus = status.lowercase().takeIf { it in setOf("pending", "applied", "dismissed") } ?: "applied"
            ref.update(
                mapOf(
                    "status" to cleanStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addChatMessage(
        sender: String,
        content: String,
        actionSummary: String = "",
        actionType: String = "",
        actionPayload: String = "",
        actionStatus: String = "none"
    ): Result<String> {
        var path = "users/chatMessages"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("chatMessages").document()
            path = docRef.path
            val cleanSender = if (sender == "user") "user" else "assistant"
            val cleanStatus = actionStatus.takeIf { it in setOf("none", "pending", "executed", "cancelled") } ?: "none"
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "sender" to cleanSender,
                    "content" to content.trim().ifBlank { "..." }.take(6000),
                    "actionSummary" to actionSummary.trim().take(300),
                    "actionType" to actionType.trim().take(80),
                    "actionPayload" to actionPayload.trim().take(4000),
                    "actionStatus" to cleanStatus,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateChatActionStatus(
        messageId: String,
        actionStatus: String,
        actionSummary: String
    ): Result<Unit> {
        var path = "users/chatMessages/$messageId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("chatMessages").document(messageId)
            path = ref.path
            val cleanStatus = actionStatus.takeIf { it in setOf("none", "pending", "executed", "cancelled") } ?: "executed"
            ref.update(
                mapOf(
                    "actionStatus" to cleanStatus,
                    "actionSummary" to actionSummary.trim().take(300)
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
