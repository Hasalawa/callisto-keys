package com.callisto.keys.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.callisto.keys.BuildConfig
import com.callisto.keys.MainAppUiState
import com.callisto.keys.feature.dashboard.DashboardScreen
import com.callisto.keys.feature.onboarding.OnboardingScreen
import com.callisto.keys.feature.settings.AboutScreen
import com.callisto.keys.feature.settings.SettingsScreen

object CallistoRoutes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val DASHBOARD = "dashboard"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
}

@Composable
fun CallistoNavHost(
    appState: MainAppUiState,
    navController: NavHostController = rememberNavController(),
) {
    NavHost(
        navController = navController,
        startDestination = CallistoRoutes.SPLASH,
    ) {
        composable(CallistoRoutes.SPLASH) {
            SplashScreen(
                isAppStateReady = appState.isReady,
                onboardingCompleted = appState.onboardingCompleted,
                onNavigateToOnboarding = {
                    navController.navigate(CallistoRoutes.ONBOARDING) {
                        popUpTo(CallistoRoutes.SPLASH) { inclusive = true }
                    }
                },
                onNavigateToDashboard = {
                    navController.navigate(CallistoRoutes.DASHBOARD) {
                        popUpTo(CallistoRoutes.SPLASH) { inclusive = true }
                    }
                },
            )
        }

        composable(CallistoRoutes.ONBOARDING) {
            OnboardingScreen(
                onFinished = {
                    navController.navigate(CallistoRoutes.DASHBOARD) {
                        popUpTo(CallistoRoutes.ONBOARDING) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(CallistoRoutes.DASHBOARD) {
            DashboardScreen(
                onOpenOnboarding = { navController.navigate(CallistoRoutes.ONBOARDING) },
                onOpenSettings = { navController.navigate(CallistoRoutes.SETTINGS) },
                onOpenAbout = { navController.navigate(CallistoRoutes.ABOUT) },
            )
        }

        composable(CallistoRoutes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable(CallistoRoutes.ABOUT) {
            AboutScreen(
                versionName = BuildConfig.VERSION_NAME,
                versionCode = BuildConfig.VERSION_CODE.toLong(),
                onBack = { navController.popBackStack() },
            )
        }
    }
}
