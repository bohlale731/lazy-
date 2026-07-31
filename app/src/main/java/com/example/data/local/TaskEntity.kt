package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goalId: Long = 0,
    val title: String,
    val scheduledTime: String = "09:00 AM",
    val durationMinutes: Int = 30,
    val isCompleted: Boolean = false,
    val isAiSuggested: Boolean = false,
    val priority: String = "Medium",
    val dateString: String = "" // "YYYY-MM-DD" or "Today"
)
