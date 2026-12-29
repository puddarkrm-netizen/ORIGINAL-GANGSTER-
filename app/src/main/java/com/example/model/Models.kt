package com.example.model

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

object OrbitConstants {
    val REGIONS = listOf("Americas", "Europe", "Asia-Pacific", "Middle East", "Africa")
    val GRADIENTS = listOf(
        "coral_dusk",
        "ocean_breeze",
        "kyoto_moss",
        "amber_gold",
        "twilight_ink",
        "amalfi_sky"
    )
    val REACTION_EMOJIS = listOf("❤️", "🔥", "😂", "👏", "👋", "✨")
    const val VISIBILITY_PUBLIC = "public"
    const val MAX_IMAGE_DATA_CHARS = 240_000
    const val MAX_VIDEO_DATA_CHARS = 440_000
    const val MAX_VIDEO_THUMB_CHARS = 110_000
    const val MAX_LOCAL_VIDEO_FILE_BYTES = 25 * 1024 * 1024L // 25 MB local cap
}

data class UserProfile(
    val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val nicknameClaimed: Boolean = false,
    val bio: String = "",
    val city: String = "",
    val countryCode: String = "",
    val region: String = "Americas",
    val photoData: String = "",
    val statusNote: String = "",
    val visibility: String = OrbitConstants.VISIBILITY_PUBLIC,
    val online: Boolean = true,
    val postsCount: Long = 0L,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val createdAt: Long? = null,
    val updatedAt: Long? = null
)

data class WorldMessage(
    val id: String = "",
    val senderId: String = "",
    val senderNickname: String = "",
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
    val visibility: String = OrbitConstants.VISIBILITY_PUBLIC,
    val createdAt: Long? = null,
    val updatedAt: Long? = null
)

data class Post(
    val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorPhoto: String = "",
    val authorCity: String = "",
    val authorCountry: String = "",
    val region: String = "Americas",
    val caption: String = "",
    val imageData: String = "",
    val gradientKey: String = "coral_dusk",
    val visibility: String = OrbitConstants.VISIBILITY_PUBLIC,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val createdAt: Long? = null,
    val updatedAt: Long? = null
)

data class ChatThread(
    val id: String = "",
    val memberUids: List<String> = emptyList(),
    val participantAId: String = "",
    val participantAName: String = "",
    val participantAHandle: String = "",
    val participantAPhoto: String = "",
    val participantACity: String = "",
    val participantBId: String = "",
    val participantBName: String = "",
    val participantBHandle: String = "",
    val participantBPhoto: String = "",
    val participantBCity: String = "",
    val lastMessageText: String = "",
    val lastMessageSenderId: String = "",
    val lastMessageAt: Long? = null,
    val createdAt: Long? = null,
    val updatedAt: Long? = null
) {
    fun peerId(myUid: String): String =
        if (participantAId == myUid) participantBId else participantAId

    fun peerName(myUid: String): String =
        if (participantAId == myUid) participantBName else participantAName

    fun peerHandle(myUid: String): String =
        if (participantAId == myUid) participantBHandle else participantAHandle

    fun peerPhoto(myUid: String): String =
        if (participantAId == myUid) participantBPhoto else participantAPhoto

    fun peerCity(myUid: String): String =
        if (participantAId == myUid) participantBCity else participantACity
}

data class ChatMessage(
    val id: String = "",
    val memberUids: List<String> = emptyList(),
    val senderId: String = "",
    val text: String = "",
    val imageData: String = "",
    val videoData: String = "",
    val videoUrl: String = "",
    val videoThumbData: String = "",
    val videoDurationMs: Long = 0L,
    val reaction: String = "",
    val replyStoryNote: String = "",
    val createdAt: Long? = null,
    val updatedAt: Long? = null
)

fun sanitizeNickname(raw: String): String =
    raw.trim().removePrefix("@").lowercase().replace(Regex("[^a-z0-9_]"), "").take(24)

fun isValidNicknameFormat(raw: String): Boolean {
    val clean = sanitizeNickname(raw)
    return clean.length in 3..24 && clean.matches(Regex("^[a-z0-9_]+$"))
}

fun formatDuration(durationMs: Long): String {
    val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%d:%02d".format(mins, secs)
}

fun buildChatId(uidA: String, uidB: String): String {
    val pair = listOf(uidA, uidB).sorted()
    return "${pair[0]}_${pair[1]}"
}

fun countryCodeToFlag(code: String): String {
    val clean = code.trim().uppercase()
    if (clean.length != 2 || !clean.all { it in 'A'..'Z' }) return "🌍"
    val first = Character.codePointAt(clean, 0) - 0x41 + 0x1F1E6
    val second = Character.codePointAt(clean, 1) - 0x41 + 0x1F1E6
    return String(Character.toChars(first)) + String(Character.toChars(second))
}

fun formatRelativeTime(timestampMs: Long?): String {
    val ts = timestampMs ?: return "Just now"
    val diffMs = (System.currentTimeMillis() - ts).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = mins / 60L
    val days = hours / 24L
    return when {
        mins < 1L -> "Just now"
        mins < 60L -> "${mins}m"
        hours < 24L -> "${hours}h"
        days < 7L -> "${days}d"
        else -> "${days / 7L}w"
    }
}
