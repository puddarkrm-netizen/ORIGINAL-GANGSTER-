package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatbotDao {

    // --- Profiles ---
    @Query("SELECT * FROM local_profiles WHERE isMe = 1 LIMIT 1")
    fun observeMyProfile(): Flow<LocalProfileEntity?>

    @Query("SELECT * FROM local_profiles WHERE isMe = 1 LIMIT 1")
    suspend fun getMyProfileOnce(): LocalProfileEntity?

    @Query("SELECT * FROM local_profiles ORDER BY isMe DESC, updatedAtMs DESC")
    fun observeAllProfiles(): Flow<List<LocalProfileEntity>>

    @Query("SELECT * FROM local_profiles WHERE handle = :handle LIMIT 1")
    suspend fun findProfileByHandle(handle: String): LocalProfileEntity?

    @Query("SELECT * FROM local_profiles WHERE userId = :userId LIMIT 1")
    suspend fun findProfileById(userId: String): LocalProfileEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertProfile(profile: LocalProfileEntity)

    @Update
    suspend fun updateProfile(profile: LocalProfileEntity)

    @Query("DELETE FROM local_profiles WHERE isMe = 1")
    suspend fun clearMyProfile()

    @Query("UPDATE local_profiles SET isMe = 0 WHERE isMe = 1")
    suspend fun signOutActiveProfile()

    // --- Follows ---
    @Query("SELECT targetId FROM follow_edges")
    fun observeFollowingIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFollow(edge: FollowEdgeEntity)

    @Query("DELETE FROM follow_edges WHERE targetId = :targetId")
    suspend fun deleteFollow(targetId: String)

    // --- World / Room Messages ---
    @Query("SELECT * FROM world_messages ORDER BY createdAtMs ASC")
    fun observeWorldMessages(): Flow<List<WorldMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorldMessage(message: WorldMessageEntity)

    @Query("UPDATE world_messages SET reaction = :reaction, updatedAtMs = :updatedAtMs WHERE id = :id")
    suspend fun updateWorldReaction(id: String, reaction: String, updatedAtMs: Long)

    @Query("DELETE FROM world_messages WHERE id = :id")
    suspend fun deleteWorldMessage(id: String)

    // --- Direct Threads & Messages ---
    @Query("SELECT * FROM chat_threads ORDER BY lastMessageAtMs DESC")
    fun observeChatThreads(): Flow<List<ChatThreadEntity>>

    @Query("SELECT * FROM chat_threads WHERE id = :chatId LIMIT 1")
    suspend fun findThreadById(chatId: String): ChatThreadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertThread(thread: ChatThreadEntity)

    @Query("UPDATE chat_threads SET lastMessageText = :text, lastMessageSenderId = :senderId, lastMessageAtMs = :ts, updatedAtMs = :ts WHERE id = :chatId")
    suspend fun updateThreadPreview(chatId: String, text: String, senderId: String, ts: Long)

    @Query("SELECT * FROM chat_messages WHERE chatId = :chatId ORDER BY createdAtMs ASC")
    fun observeMessagesForChat(chatId: String): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessageEntity)

    @Query("UPDATE chat_messages SET reaction = :reaction, updatedAtMs = :updatedAtMs WHERE id = :id")
    suspend fun updateChatMessageReaction(id: String, reaction: String, updatedAtMs: Long)

    @Query("DELETE FROM chat_messages WHERE id = :id")
    suspend fun deleteChatMessage(id: String)
}
