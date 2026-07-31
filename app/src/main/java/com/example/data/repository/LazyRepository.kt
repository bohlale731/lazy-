package com.example.data.repository

import com.example.data.api.GeminiCoachService
import com.example.data.local.AchievementDao
import com.example.data.local.AchievementEntity
import com.example.data.local.ChatDao
import com.example.data.local.ChatMessageEntity
import com.example.data.local.FocusDao
import com.example.data.local.FocusSessionEntity
import com.example.data.local.GoalDao
import com.example.data.local.GoalEntity
import com.example.data.local.MilestoneDao
import com.example.data.local.MilestoneEntity
import com.example.data.local.TaskDao
import com.example.data.local.TaskEntity
import com.example.data.local.UserDao
import com.example.data.local.UserProfileEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

class LazyRepository(
    private val userDao: UserDao,
    private val goalDao: GoalDao,
    private val milestoneDao: MilestoneDao,
    private val taskDao: TaskDao,
    private val focusDao: FocusDao,
    private val achievementDao: AchievementDao,
    private val chatDao: ChatDao
) {
    val userProfile: Flow<UserProfileEntity?> = userDao.getUserProfile()
    val activeGoals: Flow<List<GoalEntity>> = goalDao.getActiveGoals()
    val allMilestones: Flow<List<MilestoneEntity>> = milestoneDao.getAllMilestones()
    val allTasks: Flow<List<TaskEntity>> = taskDao.getAllTasks()
    val allFocusSessions: Flow<List<FocusSessionEntity>> = focusDao.getAllFocusSessions()
    val allAchievements: Flow<List<AchievementEntity>> = achievementDao.getAllAchievements()
    val chatMessages: Flow<List<ChatMessageEntity>> = chatDao.getAllMessages()

    suspend fun initializeDefaultDataIfNeeded() {
        val currentProfile = userDao.getUserProfileSync()
        if (currentProfile == null) {
            // Seed Profile
            val initialProfile = UserProfileEntity(
                name = "Alex",
                availableHoursPerDay = 3,
                onboarded = false,
                currentStreak = 6,
                longestStreak = 12,
                totalPoints = 320,
                productivityScore = 84,
                selectedInterests = "Software Engineering, Fitness, Personal Growth",
                primaryGoal = "Become a Software Engineer"
            )
            userDao.insertOrUpdateProfile(initialProfile)

            // Seed Initial Goal
            val goalId = goalDao.insertGoal(
                GoalEntity(
                    title = "Become a Software Engineer",
                    category = "Career",
                    priority = "High",
                    deadlineDate = "2026-12-31"
                )
            )

            // Seed Initial Milestones
            val milestones = listOf(
                MilestoneEntity(goalId = goalId, title = "Learn HTML & CSS Basics", isCompleted = true, orderIndex = 1),
                MilestoneEntity(goalId = goalId, title = "Master Modern JavaScript & ES6", isCompleted = true, orderIndex = 2),
                MilestoneEntity(goalId = goalId, title = "Build 2 Full-Stack Portfolio Projects", isCompleted = false, orderIndex = 3),
                MilestoneEntity(goalId = goalId, title = "Master React & Jetpack Compose", isCompleted = false, orderIndex = 4),
                MilestoneEntity(goalId = goalId, title = "Apply for Software Engineering Roles", isCompleted = false, orderIndex = 5)
            )
            milestoneDao.insertMilestones(milestones)

            // Seed Tasks
            val tasks = listOf(
                TaskEntity(goalId = goalId, title = "Complete 20-min Jetpack Compose tutorial", scheduledTime = "09:30 AM", durationMinutes = 20, isCompleted = true, priority = "High", dateString = "Today"),
                TaskEntity(goalId = goalId, title = "Review state management patterns", scheduledTime = "11:00 AM", durationMinutes = 30, isCompleted = false, priority = "High", dateString = "Today"),
                TaskEntity(goalId = goalId, title = "Morning 20-min brisk walk & workout", scheduledTime = "01:00 PM", durationMinutes = 20, isCompleted = true, priority = "Medium", dateString = "Today"),
                TaskEntity(goalId = goalId, title = "Evening AI Coach reflection & recap", scheduledTime = "08:00 PM", durationMinutes = 15, isCompleted = false, priority = "Low", dateString = "Today")
            )
            taskDao.insertTasks(tasks)

            // Seed Achievements
            val achievements = listOf(
                AchievementEntity("first_goal", "First Goal", "Created your first ambitious roadmap", "🏅", isUnlocked = true, unlockedAtMillis = System.currentTimeMillis()),
                AchievementEntity("streak_7", "7-Day Streak", "Maintained daily momentum for 7 days", "🔥", isUnlocked = false),
                AchievementEntity("streak_30", "30-Day Streak", "Achieved 30 days of consistent focus", "🚀", isUnlocked = false),
                AchievementEntity("tasks_100", "100 Tasks", "Cleared 100 productive tasks", "💯", isUnlocked = false),
                AchievementEntity("master", "Productivity Master", "Reached an 85+ Productivity Score", "👑", isUnlocked = false),
                AchievementEntity("focus_pioneer", "Focus Pioneer", "Logged 5+ hours in Focus Mode", "⚡", isUnlocked = true, unlockedAtMillis = System.currentTimeMillis())
            )
            achievementDao.insertAchievements(achievements)

            // Seed Welcome Chat Message
            chatDao.insertMessage(
                ChatMessageEntity(
                    sender = "ai",
                    message = "Hey Alex! Welcome to Lazy 👋 I'm your AI productivity coach. Whenever you feel unmotivated or overwhelmed, talk to me. We'll reduce the workload into small, 20-minute wins!",
                    timestampMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun updateProfile(profile: UserProfileEntity) {
        userDao.insertOrUpdateProfile(profile)
    }

    suspend fun addGoalWithAiBreakdown(
        title: String,
        category: String,
        priority: String,
        deadline: String,
        autoAiBreakdown: Boolean = true
    ): Long {
        val goalId = goalDao.insertGoal(
            GoalEntity(
                title = title,
                category = category,
                priority = priority,
                deadlineDate = deadline
            )
        )

        if (autoAiBreakdown) {
            val milestoneTitles = GeminiCoachService.generateGoalMilestones(title)
            val milestoneEntities = milestoneTitles.mapIndexed { index, mTitle ->
                MilestoneEntity(
                    goalId = goalId,
                    title = mTitle,
                    isCompleted = false,
                    orderIndex = index + 1
                )
            }
            milestoneDao.insertMilestones(milestoneEntities)
        }
        return goalId
    }

    suspend fun toggleMilestone(milestone: MilestoneEntity) {
        val updated = milestone.copy(isCompleted = !milestone.isCompleted)
        milestoneDao.updateMilestone(updated)
        awardPoints(15)
    }

    suspend fun addMilestone(goalId: Long, title: String) {
        milestoneDao.insertMilestone(
            MilestoneEntity(goalId = goalId, title = title, isCompleted = false)
        )
    }

    suspend fun toggleTask(task: TaskEntity) {
        val updated = task.copy(isCompleted = !task.isCompleted)
        taskDao.updateTask(updated)
        if (updated.isCompleted) {
            awardPoints(20)
        }
    }

    suspend fun addTask(title: String, scheduledTime: String, durationMinutes: Int, priority: String) {
        taskDao.insertTask(
            TaskEntity(
                title = title,
                scheduledTime = scheduledTime,
                durationMinutes = durationMinutes,
                priority = priority,
                isCompleted = false,
                dateString = "Today"
            )
        )
    }

    suspend fun deleteTask(taskId: Long) {
        taskDao.deleteTask(taskId)
    }

    suspend fun recordFocusSession(durationMinutes: Int, ambientSound: String) {
        focusDao.insertFocusSession(
            FocusSessionEntity(
                durationMinutes = durationMinutes,
                ambientSound = ambientSound,
                completedAtMillis = System.currentTimeMillis(),
                dateString = "Today"
            )
        )
        awardPoints(durationMinutes * 2)
    }

    suspend fun sendChatMessage(userMessage: String): String {
        // Save user message
        chatDao.insertMessage(
            ChatMessageEntity(
                sender = "user",
                message = userMessage
            )
        )

        // Get AI response
        val aiResponse = GeminiCoachService.getCoachResponse(userMessage)

        // Save AI response
        chatDao.insertMessage(
            ChatMessageEntity(
                sender = "ai",
                message = aiResponse
            )
        )

        return aiResponse
    }

    private suspend fun awardPoints(points: Int) {
        val current = userDao.getUserProfileSync() ?: return
        val newPoints = current.totalPoints + points
        val newScore = (current.productivityScore + 1).coerceAtMost(99)
        userDao.insertOrUpdateProfile(current.copy(totalPoints = newPoints, productivityScore = newScore))
    }
}
