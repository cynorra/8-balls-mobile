package com.rork.ballsurge.ui.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.rork.ballsurge.game.MatchMode
import com.rork.ballsurge.ui.screens.CollectionScreen
import com.rork.ballsurge.ui.screens.CustomizeScreen
import com.rork.ballsurge.ui.screens.InviteShareScreen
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
                onOpenInvite = { navController.navigate("invite") },
                onOpenSocial = { tab -> navController.navigate("social/$tab") },
            )
        }

        composable("invite") {
            InviteShareScreen(
                onBack = { navController.popBackStack() },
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
                onMatchReady = { readySalonId, oppName, oppAvatarRes ->
                    val encodedName = Uri.encode(oppName)
                    navController.navigate(
                        "match/$readySalonId/${MatchMode.VS_BOT.name}?oppName=$encodedName&oppAvatar=$oppAvatarRes",
                    ) {
                        popUpTo("matchmaking/{salonId}") { inclusive = true }
                    }
                },
            )
        }

        composable(
            route = "match/{salonId}/{mode}?oppName={oppName}&oppAvatar={oppAvatar}",
            arguments = listOf(
                navArgument("salonId") { type = NavType.StringType },
                navArgument("mode") { type = NavType.StringType },
                navArgument("oppName") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("oppAvatar") {
                    type = NavType.IntType
                    defaultValue = 0
                },
            ),
        ) { backStackEntry ->
            val salonId = backStackEntry.arguments?.getString("salonId") ?: "klasik"
            val modeName = backStackEntry.arguments?.getString("mode") ?: MatchMode.VS_BOT.name
            val mode = runCatching { MatchMode.valueOf(modeName) }.getOrDefault(MatchMode.VS_BOT)
            val oppName = backStackEntry.arguments?.getString("oppName")?.takeIf { it.isNotBlank() }
            val oppAvatarArg = backStackEntry.arguments?.getInt("oppAvatar") ?: 0
            val oppAvatarRes = oppAvatarArg.takeIf { it != 0 }

            MatchScreen(
                salonId = salonId,
                mode = mode,
                opponentName = oppName,
                opponentAvatarRes = oppAvatarRes,
                onExitToLobby = {
                    navController.navigate("lobby") {
                        popUpTo("lobby") { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onRematch = {
                    val rematchRoute = if (oppName != null && oppAvatarRes != null) {
                        "match/$salonId/${mode.name}?oppName=${Uri.encode(oppName)}&oppAvatar=$oppAvatarRes"
                    } else {
                        "match/$salonId/${mode.name}"
                    }
                    navController.navigate(rematchRoute) {
                        popUpTo("match/{salonId}/{mode}?oppName={oppName}&oppAvatar={oppAvatar}") { inclusive = true }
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
