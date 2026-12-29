package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.UserProfile
import com.example.model.WorldMessage

@Entity(
    tableName = "local_profiles",
    indices = [Index(value = ["handle"], unique = true)]
)
data class LocalProfileEntity(
    @PrimaryKey val userId: String,
    val isMe: Boolean = false,
    val displayName: String,
    val handle: String,
    val bio: String = "",
    val city: String = "",
    val countryCode: String = "",
    val region: String = "Americas",
    val photoData: String = "",
    val statusNote: String = "",
    val online: Boolean = true,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    fun toModel(): UserProfile = UserProfile(
        id = userId,
        userId = userId,
        displayName = displayName,
        handle = handle,
        nicknameClaimed = true,
        bio = bio,
        city = city,
        countryCode = countryCode,
        region = region,
        photoData = photoData,
        statusNote = statusNote,
        online = online,
        followersCount = followersCount,
        followingCount = followingCount,
        createdAt = createdAtMs,
        updatedAt = updatedAtMs
    )
}

@Entity(tableName = "world_messages")
data class WorldMessageEntity(
    @PrimaryKey val id: String,
    val senderId: String,
    val senderNickname: String,
    val senderCity: String = "",
    val senderCountry: String = "",
    val senderPhoto: String = "",
    val text: String = "",
    val imageData: String = "",
    val videoData: String = "",
    val videoUrl: String = "",
    val videoThumbData: String = "",
    val videoDurationMs: Long = 0L,
    val reaction: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    fun toModel(): WorldMessage = WorldMessage(
        id = id,
        senderId = senderId,
        senderNickname = senderNickname,
        senderCity = senderCity,
        senderCountry = senderCountry,
        senderPhoto = senderPhoto,
        text = text,
        imageData = imageData,
        videoData = videoData,
        videoUrl = videoUrl,
        videoThumbData = videoThumbData,
        videoDurationMs = videoDurationMs,
        reaction = reaction,
        createdAt = createdAtMs,
        updatedAt = updatedAtMs
    )
}

@Entity(tableName = "chat_threads")
data class ChatThreadEntity(
    @PrimaryKey val id: String,
    val participantAId: String,
    val participantAName: String,
    val participantAHandle: String,
    val participantAPhoto: String = "",
    val participantACity: String = "",
    val participantBId: String,
    val participantBName: String,
    val participantBHandle: String,
    val participantBPhoto: String = "",
    val participantBCity: String = "",
    val lastMessageText: String = "",
    val lastMessageSenderId: String = "",
    val lastMessageAtMs: Long = System.currentTimeMillis(),
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    fun toModel(): ChatThread = ChatThread(
        id = id,
        memberUids = listOf(participantAId, participantBId),
        participantAId = participantAId,
        participantAName = participantAName,
        participantAHandle = participantAHandle,
        participantAPhoto = participantAPhoto,
        participantACity = participantACity,
        participantBId = participantBId,
        participantBName = participantBName,
        participantBHandle = participantBHandle,
        participantBPhoto = participantBPhoto,
        participantBCity = participantBCity,
        lastMessageText = lastMessageText,
        lastMessageSenderId = lastMessageSenderId,
        lastMessageAt = lastMessageAtMs,
        createdAt = createdAtMs,
        updatedAt = updatedAtMs
    )
}

@Entity(
    tableName = "chat_messages",
    indices = [Index(value = ["chatId", "createdAtMs"])]
)
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val chatId: String,
    val senderId: String,
    val text: String = "",
    val imageData: String = "",
    val videoData: String = "",
    val videoUrl: String = "",
    val videoThumbData: String = "",
    val videoDurationMs: Long = 0L,
    val reaction: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    fun toModel(): ChatMessage = ChatMessage(
        id = id,
        senderId = senderId,
        text = text,
        imageData = imageData,
        videoData = videoData,
        videoUrl = videoUrl,
        videoThumbData = videoThumbData,
        videoDurationMs = videoDurationMs,
        reaction = reaction,
        createdAt = createdAtMs,
        updatedAt = updatedAtMs
    )
}

@Entity(tableName = "follow_edges")
data class FollowEdgeEntity(
    @PrimaryKey val targetId: String,
    val createdAtMs: Long = System.currentTimeMillis()
)
