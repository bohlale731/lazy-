package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sender: String, // "user" or "ai"
    val message: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isActionablePlan: Boolean = false
)
