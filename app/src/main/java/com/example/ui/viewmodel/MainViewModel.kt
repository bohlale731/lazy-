package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AchievementEntity
import com.example.data.local.GoalEntity
import com.example.data.local.LazyDatabase
import com.example.data.local.MilestoneEntity
import com.example.data.local.TaskEntity
import com.example.data.local.UserProfileEntity
import com.example.data.repository.LazyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = LazyDatabase.getDatabase(application)
    private val repository = LazyRepository(
        userDao = db.userDao(),
        goalDao = db.goalDao(),
        milestoneDao = db.milestoneDao(),
        taskDao = db.taskDao(),
        focusDao = db.focusDao(),
        achievementDao = db.achievementDao(),
        chatDao = db.chatDao()
    )

    val userProfile: StateFlow<UserProfileEntity?> = repository.userProfile.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val activeGoals: StateFlow<List<GoalEntity>> = repository.activeGoals.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allMilestones: StateFlow<List<MilestoneEntity>> = repository.allMilestones.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allTasks: StateFlow<List<TaskEntity>> = repository.allTasks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allFocusSessions = repository.allFocusSessions.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allAchievements = repository.allAchievements.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val chatMessages = repository.chatMessages.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _isAiThinking = MutableStateFlow(false)
    val isAiThinking: StateFlow<Boolean> = _isAiThinking.asStateFlow()

    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _newlyUnlockedBadge = MutableStateFlow<AchievementEntity?>(null)
    val newlyUnlockedBadge: StateFlow<AchievementEntity?> = _newlyUnlockedBadge.asStateFlow()

    init {
        viewModelScope.launch {
            repository.initializeDefaultDataIfNeeded()
        }
    }

    fun selectTab(index: Int) {
        _selectedTab.value = index
    }

    fun completeOnboarding(name: String, primaryGoal: String, hours: Int, interests: String) {
        viewModelScope.launch {
            val current = userProfile.value ?: UserProfileEntity()
            val updated = current.copy(
                name = name.ifBlank { "Achiever" },
                primaryGoal = primaryGoal.ifBlank { "Build Daily Focus Habit" },
                availableHoursPerDay = hours,
                selectedInterests = interests,
                onboarded = true
            )
            repository.updateProfile(updated)

            // Auto create first goal if none exists
            if (activeGoals.value.isEmpty()) {
                repository.addGoalWithAiBreakdown(
                    title = updated.primaryGoal,
                    category = "Personal",
                    priority = "High",
                    deadline = "2026-12-31",
                    autoAiBreakdown = true
                )
            }
        }
    }

    fun createGoal(title: String, category: String, priority: String, deadline: String, autoAiBreakdown: Boolean) {
        viewModelScope.launch {
            _isAiThinking.value = true
            repository.addGoalWithAiBreakdown(title, category, priority, deadline, autoAiBreakdown)
            _isAiThinking.value = false
        }
    }

    fun toggleMilestone(milestone: MilestoneEntity) {
        viewModelScope.launch {
            repository.toggleMilestone(milestone)
        }
    }

    fun addMilestone(goalId: Long, title: String) {
        viewModelScope.launch {
            repository.addMilestone(goalId, title)
        }
    }

    fun toggleTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.toggleTask(task)
        }
    }

    fun addTask(title: String, scheduledTime: String, durationMinutes: Int, priority: String) {
        viewModelScope.launch {
            repository.addTask(title, scheduledTime, durationMinutes, priority)
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
        }
    }

    fun sendUserChatMessage(message: String) {
        viewModelScope.launch {
            _isAiThinking.value = true
            repository.sendChatMessage(message)
            _isAiThinking.value = false
        }
    }

    fun recordFocusSession(durationMinutes: Int, sound: String) {
        viewModelScope.launch {
            repository.recordFocusSession(durationMinutes, sound)
        }
    }

    fun dismissBadgeDialog() {
        _newlyUnlockedBadge.value = null
    }
}
