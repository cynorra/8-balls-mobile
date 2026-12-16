package com.rork.ballsurge.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.rork.ballsurge.game.MatchMode
import com.rork.ballsurge.ui.screens.CollectionScreen
import com.rork.ballsurge.ui.screens.CustomizeScreen
import com.rork.ballsurge.ui.screens.LobbyScreen
import com.rork.ballsurge.ui.screens.MatchScreen
import com.rork.ballsurge.ui.screens.MatchmakingScreen
import com.rork.ballsurge.ui.screens.ProfileScreen
import com.rork.ballsurge.ui.screens.RewardsScreen
import com.rork.ballsurge.ui.screens.SalonSelectScreen
import com.rork.ballsurge.ui.screens.SettingsScreen
import com.rork.ballsurge.ui.screens.ShopScreen
import com.rork.ballsurge.ui.screens.SocialHubScreen
import com.rork.ballsurge.ui.screens.SplashScreen
import com.rork.ballsurge.ui.screens.WheelScreen

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "splash",
    ) {
        composable("splash") {
            SplashScreen(
                onFinished = {
                    navController.navigate("lobby") {
                        popUpTo("splash") { inclusive = true }
                    }
                },
            )
        }

        composable("lobby") {
            LobbyScreen(
                onPlay1v1 = { navController.navigate("salons") },
                onPractice = { navController.navigate("match/klasik/${MatchMode.PRACTICE.name}") },
                onPassAndPlay = { navController.navigate("match/klasik/${MatchMode.PASS_AND_PLAY.name}") },
                onOpenShop = { navController.navigate("shop") },
                onOpenCues = { navController.navigate("cues") },
                onOpenCustomize = { navController.navigate("customize") },
                onOpenProfile = { navController.navigate("profile") },
                onOpenSettings = { navController.navigate("settings") },
                onOpenWheel = { navController.navigate("wheel") },
                onOpenRewards = { navController.navigate("rewards") },
                onOpenSocial = { tab -> navController.navigate("social/$tab") },
            )
        }

        composable("salons") {
            SalonSelectScreen(
                onBack = { navController.popBackStack() },
                onSelectSalon = { salonId -> navController.navigate("matchmaking/$salonId") },
                onOpenShop = { navController.navigate("shop") },
            )
        }

        composable(
            route = "matchmaking/{salonId}",
            arguments = listOf(navArgument("salonId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val salonId = backStackEntry.arguments?.getString("salonId") ?: "klasik"
            MatchmakingScreen(
                salonId = salonId,
                onCancel = { navController.popBackStack() },
                onMatchReady = { readySalonId ->
                    navController.navigate("match/$readySalonId/${MatchMode.VS_BOT.name}") {
                        popUpTo("matchmaking/{salonId}") { inclusive = true }
                    }
                },
            )
        }

        composable(
            route = "match/{salonId}/{mode}",
            arguments = listOf(
                navArgument("salonId") { type = NavType.StringType },
                navArgument("mode") { type = NavType.StringType },
            ),
        ) { backStackEntry ->
            val salonId = backStackEntry.arguments?.getString("salonId") ?: "klasik"
            val modeName = backStackEntry.arguments?.getString("mode") ?: MatchMode.VS_BOT.name
            val mode = runCatching { MatchMode.valueOf(modeName) }.getOrDefault(MatchMode.VS_BOT)

            MatchScreen(
                salonId = salonId,
                mode = mode,
                onExitToLobby = {
                    navController.navigate("lobby") {
                        popUpTo("lobby") { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onRematch = {
                    navController.navigate("match/$salonId/${mode.name}") {
                        popUpTo("match/{salonId}/{mode}") { inclusive = true }
                    }
                },
            )
        }

        composable("shop") {
            ShopScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable("cues") {
            CollectionScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable("customize") {
            CustomizeScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable("profile") {
            ProfileScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable("settings") {
            SettingsScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable("wheel") {
            WheelScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable("rewards") {
            RewardsScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = "social/{tab}",
            arguments = listOf(navArgument("tab") { type = NavType.StringType }),
        ) { backStackEntry ->
            val tab = backStackEntry.arguments?.getString("tab") ?: "leaderboard"
            SocialHubScreen(
                initialTab = tab,
                onBack = { navController.popBackStack() },
                onPlaySalon = { salonId -> navController.navigate("matchmaking/$salonId") },
            )
        }
    }
}
