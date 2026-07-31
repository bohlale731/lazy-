package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.LazyBottomNavBar
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FocusScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.RewardsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.LazyTheme
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            LazyTheme {
                val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
                val activeGoals by viewModel.activeGoals.collectAsStateWithLifecycle()
                val allMilestones by viewModel.allMilestones.collectAsStateWithLifecycle()
                val allTasks by viewModel.allTasks.collectAsStateWithLifecycle()
                val focusSessions by viewModel.allFocusSessions.collectAsStateWithLifecycle()
                val achievements by viewModel.allAchievements.collectAsStateWithLifecycle()
                val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
                val isAiThinking by viewModel.isAiThinking.collectAsStateWithLifecycle()
                val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()

                var pendingCoachPrompt by remember { mutableStateOf("") }

                if (userProfile?.onboarded != true) {
                    OnboardingScreen(
                        onComplete = { name, primaryGoal, hours, interests ->
                            viewModel.completeOnboarding(name, primaryGoal, hours, interests)
                        }
                    )
                } else {
                    Scaffold(
                        bottomBar = {
                            LazyBottomNavBar(
                                selectedTab = selectedTab,
                                onTabSelected = { viewModel.selectTab(it) }
                            )
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            Crossfade(targetState = selectedTab, label = "tab_crossfade") { tab ->
                                when (tab) {
                                    0 -> DashboardScreen(
                                        userProfile = userProfile,
                                        activeGoals = activeGoals,
                                        allMilestones = allMilestones,
                                        allTasks = allTasks,
                                        onToggleTask = { viewModel.toggleTask(it) },
                                        onNavigateToCoach = { prompt ->
                                            pendingCoachPrompt = prompt
                                            viewModel.selectTab(2)
                                        },
                                        onNavigateToFocus = { viewModel.selectTab(3) },
                                        onNavigateToGoals = { viewModel.selectTab(1) },
                                        onNavigateToStats = { viewModel.selectTab(4) }
                                    )
                                    1 -> GoalsScreen(
                                        activeGoals = activeGoals,
                                        allMilestones = allMilestones,
                                        isAiThinking = isAiThinking,
                                        onCreateGoal = { title, cat, prio, deadline, autoAi ->
                                            viewModel.createGoal(title, cat, prio, deadline, autoAi)
                                        },
                                        onToggleMilestone = { viewModel.toggleMilestone(it) },
                                        onAddMilestone = { goalId, title ->
                                            viewModel.addMilestone(goalId, title)
                                        }
                                    )
                                    2 -> {
                                        val prompt = pendingCoachPrompt
                                        pendingCoachPrompt = ""
                                        AiCoachScreen(
                                            messages = chatMessages,
                                            isAiThinking = isAiThinking,
                                            initialPrompt = prompt,
                                            onSendMessage = { viewModel.sendUserChatMessage(it) }
                                        )
                                    }
                                    3 -> FocusScreen(
                                        onRecordSession = { mins, sound ->
                                            viewModel.recordFocusSession(mins, sound)
                                        }
                                    )
                                    4 -> StatsScreen(
                                        userProfile = userProfile,
                                        allTasks = allTasks,
                                        activeGoals = activeGoals,
                                        focusSessions = focusSessions
                                    )
                                    5 -> RewardsScreen(
                                        userProfile = userProfile,
                                        achievements = achievements
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
