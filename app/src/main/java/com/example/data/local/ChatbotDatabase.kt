package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LocalProfileEntity::class,
        WorldMessageEntity::class,
        ChatThreadEntity::class,
        ChatMessageEntity::class,
        FollowEdgeEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ChatbotDatabase : RoomDatabase() {
    abstract fun dao(): ChatbotDao

    companion object {
        @Volatile
        private var INSTANCE: ChatbotDatabase? = null

        fun getInstance(context: Context): ChatbotDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ChatbotDatabase::class.java,
                    "chatbot_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
