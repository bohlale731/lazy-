package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String = "Achiever",
    val availableHoursPerDay: Int = 3,
    val notificationEnabled: Boolean = true,
    val onboarded: Boolean = false,
    val currentStreak: Int = 1,
    val longestStreak: Int = 1,
    val totalPoints: Int = 150,
    val productivityScore: Int = 78,
    val selectedInterests: String = "Software Development, Fitness, Reading",
    val primaryGoal: String = "Become a Software Engineer",
    val lastActiveMillis: Long = System.currentTimeMillis()
)
