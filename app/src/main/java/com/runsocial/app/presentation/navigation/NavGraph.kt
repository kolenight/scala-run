package com.runsocial.app.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.runsocial.app.presentation.screens.auth.*
import com.runsocial.app.presentation.screens.home.*
import com.runsocial.app.presentation.screens.run.*
import com.runsocial.app.presentation.screens.profile.*
import com.runsocial.app.presentation.screens.social.*
import com.runsocial.app.presentation.screens.achievements.*
import com.runsocial.app.presentation.screens.history.*
import com.runsocial.app.presentation.screens.stats.*

sealed class Screen(val route: String) {
    // Auth
    data object Login : Screen("login")
    data object Register : Screen("register")
    data object ForgotPassword : Screen("forgot_password")
    
    // Main
    data object Home : Screen("home")
    data object ActiveRun : Screen("active_run?ghostId={ghostId}&meetingId={meetingId}") {
        fun createRoute(ghostId: String? = null, meetingId: String? = null): String {
            val base = "active_run"
            val params = mutableListOf<String>()
            if (ghostId != null) params.add("ghostId=$ghostId")
            if (meetingId != null) params.add("meetingId=$meetingId")
            return if (params.isEmpty()) base else "$base?${params.joinToString("&")}"
        }
    }
    data object RunSummary : Screen("run_summary/{runId}") {
        fun createRoute(runId: String) = "run_summary/$runId"
    }
    
    // Profile
    data object Profile : Screen("profile")
    data object EditProfile : Screen("edit_profile")
    data object Settings : Screen("settings")
    data object Achievements : Screen("achievements")
    
    // Social
    data object Social : Screen("social")
    data object CreateMeeting : Screen("create_meeting")
    data object MeetingDetail : Screen("meeting/{meetingId}") {
        fun createRoute(meetingId: String) = "meeting/$meetingId"
    }
    
    // Ghost
    data object GhostMode : Screen("ghost_mode")
    
    // Statistics & History
    data object History : Screen("history")
    data object Stats : Screen("stats")
    data object Friends : Screen("friends")
    data object FriendProfile : Screen("friend_profile/{userId}") {
        fun createRoute(userId: String) = "friend_profile/$userId"
    }
}

@Composable
fun RunSocialNavGraph(
    navController: NavHostController,
    startDestination: String = Screen.Login.route
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        // Auth screens
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route)
                },
                onNavigateToForgotPassword = {
                    navController.navigate(Screen.ForgotPassword.route)
                }
            )
        }
        
        composable(Screen.Register.route) {
            RegisterScreen(
                onRegisterSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
        
        composable(Screen.ForgotPassword.route) {
            ForgotPasswordScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
        
        // Main screens
        composable(Screen.Home.route) {
            HomeScreen(
                onStartRun = {
                    navController.navigate(Screen.ActiveRun.createRoute())
                },
                onNavigateToProfile = {
                    navController.navigate(Screen.Profile.route)
                },
                onNavigateToSocial = {
                    navController.navigate(Screen.Social.route)
                },
                onNavigateToAchievements = {
                    navController.navigate(Screen.Achievements.route)
                },
                onNavigateToGhostMode = {
                    navController.navigate(Screen.GhostMode.route)
                },
                onNavigateToHistory = {
                    navController.navigate(Screen.History.route)
                },
                onNavigateToStats = {
                    navController.navigate(Screen.Stats.route)
                },
                onNavigateToFriends = {
                    navController.navigate(Screen.Friends.route)
                }
            )
        }
        
        composable(
            route = Screen.ActiveRun.route,
            arguments = listOf(
                navArgument("ghostId") { 
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("meetingId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) {
            ActiveRunScreen(
                onRunCompleted = { runId ->
                    navController.navigate(Screen.RunSummary.createRoute(runId)) {
                        popUpTo(Screen.Home.route)
                    }
                },
                onDiscardRun = {
                    navController.popBackStack()
                }
            )
        }
        
        composable(Screen.GhostMode.route) {
            GhostModeScreen(
                onNavigateBack = { navController.popBackStack() },
                onStartGhostRun = { ghostId ->
                    navController.navigate(Screen.ActiveRun.createRoute(ghostId)) {
                        popUpTo(Screen.GhostMode.route) { inclusive = true }
                    }
                }
            )
        }
        
        composable(
            route = Screen.RunSummary.route,
            arguments = listOf(navArgument("runId") { type = NavType.StringType })
        ) { backStackEntry ->
            val runId = backStackEntry.arguments?.getString("runId") ?: ""
            RunSummaryScreen(
                runId = runId,
                onNavigateBack = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                }
            )
        }
        
        // Profile
        composable(Screen.Profile.route) {
            ProfileScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToEditProfile = { navController.navigate(Screen.EditProfile.route) },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                onLogout = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
        
        composable(Screen.EditProfile.route) {
            EditProfileScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        
        composable(Screen.Settings.route) {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        
        composable(Screen.Achievements.route) {
            AchievementsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        
        // Social
        composable(Screen.Social.route) {
            SocialScreen(
                onNavigateBack = { navController.popBackStack() },
                onMeetingClick = { meetingId ->
                    navController.navigate(Screen.MeetingDetail.createRoute(meetingId))
                },
                onCreateMeeting = {
                    navController.navigate(Screen.CreateMeeting.route)
                }
            )
        }

        composable(Screen.CreateMeeting.route) {
            CreateMeetingScreen(
                onNavigateBack = { navController.popBackStack() },
                onMeetingCreated = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.MeetingDetail.route,
            arguments = listOf(navArgument("meetingId") { type = NavType.StringType })
        ) {
            MeetingDetailScreen(
                onNavigateBack = { navController.popBackStack() },
                onStartSocialRun = { meetingId ->
                    navController.navigate(Screen.ActiveRun.createRoute(meetingId = meetingId))
                }
            )
        }
        // Statistics & History
        composable(Screen.History.route) {
            HistoryScreen(
                onNavigateBack = { navController.popBackStack() },
                onRunClick = { runId ->
                    navController.navigate(Screen.RunSummary.createRoute(runId))
                }
            )
        }
        
        composable(Screen.Stats.route) {
            StatsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // Friends
        composable(Screen.Friends.route) {
            FriendsScreen(
                onNavigateBack = { navController.popBackStack() },
                onInviteToRun = { friendId ->
                    navController.navigate(Screen.CreateMeeting.route)
                },
                onNavigateToFriendProfile = { friendId ->
                    navController.navigate(Screen.FriendProfile.createRoute(friendId))
                }
            )
        }

        composable(
            route = Screen.FriendProfile.route,
            arguments = listOf(navArgument("userId") { type = NavType.StringType })
        ) {
            FriendProfileScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
