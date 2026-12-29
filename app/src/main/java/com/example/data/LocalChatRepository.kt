package com.example.data

import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatThreadEntity
import com.example.data.local.ChatbotDao
import com.example.data.local.FollowEdgeEntity
import com.example.data.local.LocalProfileEntity
import com.example.data.local.WorldMessageEntity
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.UserProfile
import com.example.model.WorldMessage
import com.example.model.buildChatId
import com.example.model.isValidNicknameFormat
import com.example.model.sanitizeNickname
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class LocalChatRepository(
    private val dao: ChatbotDao
) {
    fun observeMyProfile(): Flow<UserProfile?> =
        dao.observeMyProfile().map { it?.toModel() }

    fun observeAllProfiles(): Flow<List<UserProfile>> =
        dao.observeAllProfiles().map { list -> list.map { it.toModel() } }

    fun observeFollowingIds(): Flow<Set<String>> =
        dao.observeFollowingIds().map { it.toSet() }

    fun observeWorldMessages(): Flow<List<WorldMessage>> =
        dao.observeWorldMessages().map { list -> list.map { it.toModel() } }

    fun observeThreads(): Flow<List<ChatThread>> =
        dao.observeChatThreads().map { list -> list.map { it.toModel() } }

    fun observeMessages(chatId: String): Flow<List<ChatMessage>> =
        dao.observeMessagesForChat(chatId).map { list -> list.map { it.toModel() } }

    suspend fun isNicknameAvailable(rawHandle: String, excludeUserId: String? = null): Boolean {
        val clean = sanitizeNickname(rawHandle)
        if (!isValidNicknameFormat(clean)) return false
        val existing = dao.findProfileByHandle(clean)
        return existing == null || existing.userId == excludeUserId
    }

    suspend fun claimLocalNickname(
        rawHandle: String,
        city: String,
        countryCode: String
    ): Result<UserProfile> {
        val clean = sanitizeNickname(rawHandle)
        if (!isValidNicknameFormat(clean)) {
            return Result.failure(IllegalArgumentException("Use 3–24 lowercase letters, numbers, or underscores."))
        }
        return try {
            val existing = dao.findProfileByHandle(clean)
            if (existing != null && !existing.isMe) {
                return Result.failure(IllegalStateException("That nickname is already used on this device."))
            }
            val now = System.currentTimeMillis()
            val newId = existing?.userId ?: "local_${UUID.randomUUID().toString().take(8)}"
            dao.signOutActiveProfile()
            val entity = LocalProfileEntity(
                userId = newId,
                isMe = true,
                displayName = clean,
                handle = clean,
                bio = existing?.bio ?: "Chatting on this device with @$clean.",
                city = city.trim().take(60),
                countryCode = countryCode.trim().uppercase().take(2),
                region = existing?.region ?: "Americas",
                photoData = existing?.photoData ?: "",
                statusNote = existing?.statusNote ?: "",
                online = true,
                followersCount = existing?.followersCount ?: 0L,
                followingCount = existing?.followingCount ?: 0L,
                createdAtMs = existing?.createdAtMs ?: now,
                updatedAtMs = now
            )
            if (existing == null) dao.insertProfile(entity) else dao.updateProfile(entity)
            Result.success(entity.toModel())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun switchNickname(): Result<Unit> = runCatching {
        dao.signOutActiveProfile()
    }

    suspend fun updateMyProfile(
        displayName: String,
        handle: String,
        bio: String,
        city: String,
        countryCode: String,
        region: String,
        statusNote: String,
        photoData: String
    ): Result<UserProfile> {
        val cleanHandle = sanitizeNickname(handle)
        val cleanName = displayName.trim().take(60)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Display name cannot be empty."))
        if (!isValidNicknameFormat(cleanHandle)) {
            return Result.failure(IllegalArgumentException("Use 3–24 lowercase letters, numbers, or underscores."))
        }
        return try {
            val current = dao.getMyProfileOnce()
                ?: return Result.failure(IllegalStateException("No active nickname profile found."))
            val conflict = dao.findProfileByHandle(cleanHandle)
            if (conflict != null && conflict.userId != current.userId) {
                return Result.failure(IllegalStateException("That nickname is already taken on this device."))
            }
            val updated = current.copy(
                displayName = cleanName,
                handle = cleanHandle,
                bio = bio.trim().take(240),
                city = city.trim().take(60),
                countryCode = countryCode.trim().uppercase().take(2),
                region = region,
                statusNote = statusNote.trim().take(80),
                photoData = photoData,
                updatedAtMs = System.currentTimeMillis()
            )
            dao.updateProfile(updated)
            Result.success(updated.toModel())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getOrCreateLocalContact(rawHandle: String, myUid: String): Result<UserProfile> {
        val clean = sanitizeNickname(rawHandle)
        if (!isValidNicknameFormat(clean)) {
            return Result.failure(IllegalArgumentException("Enter a valid nickname (3–24 letters, numbers, or underscores)."))
        }
        return try {
            val existing = dao.findProfileByHandle(clean)
            if (existing != null) {
                if (existing.userId == myUid) {
                    return Result.failure(IllegalArgumentException("That is your own nickname!"))
                }
                return Result.success(existing.toModel())
            }
            val now = System.currentTimeMillis()
            val peer = LocalProfileEntity(
                userId = "peer_${UUID.randomUUID().toString().take(8)}",
                isMe = false,
                displayName = clean,
                handle = clean,
                bio = "Saved local contact",
                createdAtMs = now,
                updatedAtMs = now
            )
            dao.insertProfile(peer)
            Result.success(peer.toModel())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleFollow(targetUid: String, currentlyFollowing: Boolean): Result<Unit> = runCatching {
        if (currentlyFollowing) dao.deleteFollow(targetUid) else dao.insertFollow(FollowEdgeEntity(targetUid))
    }

    suspend fun ensureThread(me: UserProfile, peer: UserProfile): Result<String> = runCatching {
        val chatId = buildChatId(me.userId, peer.userId)
        val existing = dao.findThreadById(chatId)
        if (existing == null) {
            val now = System.currentTimeMillis()
            val orderedA = if (me.userId <= peer.userId) me else peer
            val orderedB = if (me.userId <= peer.userId) peer else me
            dao.upsertThread(
                ChatThreadEntity(
                    id = chatId,
                    participantAId = orderedA.userId,
                    participantAName = orderedA.displayName,
                    participantAHandle = orderedA.handle,
                    participantAPhoto = orderedA.photoData,
                    participantACity = orderedA.city,
                    participantBId = orderedB.userId,
                    participantBName = orderedB.displayName,
                    participantBHandle = orderedB.handle,
                    participantBPhoto = orderedB.photoData,
                    participantBCity = orderedB.city,
                    lastMessageText = "",
                    lastMessageSenderId = me.userId,
                    lastMessageAtMs = now,
                    createdAtMs = now,
                    updatedAtMs = now
                )
            )
        }
        chatId
    }

    suspend fun sendWorldMessage(
        sender: UserProfile,
        text: String,
        imageData: String = "",
        videoData: String = "",
        videoUrl: String = "",
        videoThumbData: String = "",
        videoDurationMs: Long = 0L
    ): Result<Unit> = runCatching {
        val cleanText = text.trim().take(1000)
        require(cleanText.isNotEmpty() || imageData.isNotEmpty() || videoData.isNotEmpty() || videoUrl.isNotEmpty()) {
            "Type a message or pick a photo or video."
        }
        val now = System.currentTimeMillis()
        dao.insertWorldMessage(
            WorldMessageEntity(
                id = UUID.randomUUID().toString(),
                senderId = sender.userId,
                senderNickname = sender.handle.ifBlank { sender.displayName }.take(24),
                senderCity = sender.city,
                senderCountry = sender.countryCode,
                senderPhoto = sender.photoData,
                text = cleanText,
                imageData = imageData,
                videoData = videoData,
                videoUrl = videoUrl.trim().take(1000),
                videoThumbData = videoThumbData,
                videoDurationMs = videoDurationMs,
                reaction = "",
                createdAtMs = now,
                updatedAtMs = now
            )
        )
    }

    suspend fun setWorldReaction(messageId: String, emoji: String): Result<Unit> = runCatching {
        dao.updateWorldReaction(messageId, emoji.take(16), System.currentTimeMillis())
    }

    suspend fun deleteWorldMessage(messageId: String): Result<Unit> = runCatching {
        dao.deleteWorldMessage(messageId)
    }

    suspend fun sendDirectMessage(
        chatId: String,
        senderId: String,
        text: String,
        imageData: String = "",
        videoData: String = "",
        videoUrl: String = "",
        videoThumbData: String = "",
        videoDurationMs: Long = 0L
    ): Result<Unit> = runCatching {
        val cleanText = text.trim().take(1000)
        require(cleanText.isNotEmpty() || imageData.isNotEmpty() || videoData.isNotEmpty() || videoUrl.isNotEmpty()) {
            "Type a message or pick a photo or video."
        }
        val now = System.currentTimeMillis()
        dao.insertChatMessage(
            ChatMessageEntity(
                id = UUID.randomUUID().toString(),
                chatId = chatId,
                senderId = senderId,
                text = cleanText,
                imageData = imageData,
                videoData = videoData,
                videoUrl = videoUrl.trim().take(1000),
                videoThumbData = videoThumbData,
                videoDurationMs = videoDurationMs,
                reaction = "",
                createdAtMs = now,
                updatedAtMs = now
            )
        )
        val preview = when {
            cleanText.isNotEmpty() -> cleanText
            videoData.isNotEmpty() || videoUrl.isNotEmpty() -> "🎥 Video"
            imageData.isNotEmpty() -> "📷 Photo"
            else -> ""
        }
        dao.updateThreadPreview(chatId, preview, senderId, now)
    }

    suspend fun setChatMessageReaction(messageId: String, emoji: String): Result<Unit> = runCatching {
        dao.updateChatMessageReaction(messageId, emoji.take(16), System.currentTimeMillis())
    }

    suspend fun deleteChatMessage(messageId: String): Result<Unit> = runCatching {
        dao.deleteChatMessage(messageId)
    }
}
