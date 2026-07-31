package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val durationMinutes: Int,
    val ambientSound: String = "Rain Sounds",
    val completedAtMillis: Long = System.currentTimeMillis(),
    val dateString: String = ""
)
