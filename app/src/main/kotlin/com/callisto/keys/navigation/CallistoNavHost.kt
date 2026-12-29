package com.callisto.keys.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.callisto.keys.BuildConfig
import com.callisto.keys.MainAppUiState
import com.callisto.keys.feature.dashboard.DashboardScreen
import com.callisto.keys.feature.onboarding.OnboardingScreen
import com.callisto.keys.feature.personalization.presentation.PersonalizationDashboardScreen
import com.callisto.keys.feature.personalization.presentation.PersonalizationSettingsScreen
import com.callisto.keys.feature.settings.AboutScreen
import com.callisto.keys.feature.settings.PersonalDictionaryScreen
import com.callisto.keys.feature.settings.SettingsScreen
import com.callisto.keys.feature.settings.SnippetManagerScreen
import com.callisto.keys.feature.settings.privacy.PrivacySecurityDashboardScreen
import com.callisto.keys.feature.settings.swipe.SwipeSettingsScreen
import com.callisto.keys.feature.themes.CustomThemeStudioScreen
import com.callisto.keys.feature.themes.ThemeStoreScreen

object CallistoRoutes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val DASHBOARD = "dashboard"
    const val SETTINGS = "settings"
    const val PERSONAL_DICTIONARY = "personal_dictionary"
    const val SNIPPET_MANAGER = "snippet_manager"
    const val SWIPE_SETTINGS = "swipe_settings"
    const val PERSONALIZATION_DASHBOARD = "personalization_dashboard"
    const val PERSONALIZATION_SETTINGS = "personalization_settings"
    const val PRIVACY_SECURITY = "privacy_security"
    const val THEME_STORE = "theme_store"
    const val THEME_STUDIO = "theme_studio"
    const val THEME_STUDIO_ROUTE = "theme_studio?themeId={themeId}&sourceId={sourceId}"
    const val ABOUT = "about"

    fun studioRoute(themeId: String? = null, sourceId: String? = null): String {
        val params = buildList {
            if (!themeId.isNullOrBlank()) add("themeId=$themeId")
            if (!sourceId.isNullOrBlank()) add("sourceId=$sourceId")
        }
        return if (params.isEmpty()) THEME_STUDIO else "$THEME_STUDIO?${params.joinToString("&")}"
    }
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
                onOpenThemeStore = { navController.navigate(CallistoRoutes.THEME_STORE) },
                onOpenThemeStudio = { navController.navigate(CallistoRoutes.studioRoute()) },
                onOpenPersonalization = { navController.navigate(CallistoRoutes.PERSONALIZATION_DASHBOARD) },
                onOpenPrivacySecurity = { navController.navigate(CallistoRoutes.PRIVACY_SECURITY) },
                onOpenAbout = { navController.navigate(CallistoRoutes.ABOUT) },
            )
        }

        composable(CallistoRoutes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenThemeStore = { navController.navigate(CallistoRoutes.THEME_STORE) },
                onOpenThemeStudio = { navController.navigate(CallistoRoutes.studioRoute()) },
                onOpenPersonalDictionary = { navController.navigate(CallistoRoutes.PERSONAL_DICTIONARY) },
                onOpenSnippetManager = { navController.navigate(CallistoRoutes.SNIPPET_MANAGER) },
                onOpenSwipeSettings = { navController.navigate(CallistoRoutes.SWIPE_SETTINGS) },
                onOpenPersonalizationSettings = { navController.navigate(CallistoRoutes.PERSONALIZATION_SETTINGS) },
                onOpenPrivacySecurity = { navController.navigate(CallistoRoutes.PRIVACY_SECURITY) },
                onOpenAbout = { navController.navigate(CallistoRoutes.ABOUT) },
            )
        }

        composable(CallistoRoutes.PERSONAL_DICTIONARY) {
            PersonalDictionaryScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable(CallistoRoutes.SNIPPET_MANAGER) {
            SnippetManagerScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable(CallistoRoutes.SWIPE_SETTINGS) {
            SwipeSettingsScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable(CallistoRoutes.PERSONALIZATION_DASHBOARD) {
            PersonalizationDashboardScreen(
                onBack = { navController.popBackStack() },
                onOpenPersonalizationSettings = { navController.navigate(CallistoRoutes.PERSONALIZATION_SETTINGS) },
                onOpenPersonalDictionary = { navController.navigate(CallistoRoutes.PERSONAL_DICTIONARY) },
                onOpenThemes = { navController.navigate(CallistoRoutes.THEME_STORE) },
            )
        }

        composable(CallistoRoutes.PERSONALIZATION_SETTINGS) {
            PersonalizationSettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenPersonalDictionary = { navController.navigate(CallistoRoutes.PERSONAL_DICTIONARY) },
            )
        }

        composable(CallistoRoutes.PRIVACY_SECURITY) {
            PrivacySecurityDashboardScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable(CallistoRoutes.THEME_STORE) {
            ThemeStoreScreen(
                onBack = { navController.popBackStack() },
                onCreateCustomTheme = { navController.navigate(CallistoRoutes.studioRoute()) },
                onEditCustomTheme = { id -> navController.navigate(CallistoRoutes.studioRoute(themeId = id)) },
                onCustomizeFromTheme = { sourceId ->
                    navController.navigate(CallistoRoutes.studioRoute(sourceId = sourceId))
                },
            )
        }

        composable(
            route = CallistoRoutes.THEME_STUDIO_ROUTE,
            arguments = listOf(
                navArgument("themeId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("sourceId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) {
            CustomThemeStudioScreen(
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
