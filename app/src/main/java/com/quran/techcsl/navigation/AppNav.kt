package com.quran.techcsl.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.quran.techcsl.ui.screens.DashboardScreen
import com.quran.techcsl.ui.screens.ReadingScreen
import com.quran.techcsl.ui.screens.SearchScreen

private object Routes {
    const val DASHBOARD = "dashboard"
    const val SEARCH = "search"
    const val READING = "reading/{surahId}"
    fun reading(surahId: Int) = "reading/$surahId"
}

@Composable
fun AppNavHost(navController: NavHostController = rememberNavController()) {
    NavHost(navController = navController, startDestination = Routes.DASHBOARD) {
        composable(Routes.DASHBOARD) {
            DashboardScreen(
                onOpenSurah = { navController.navigate(Routes.reading(it)) },
                onOpenSearch = { navController.navigate(Routes.SEARCH) },
            )
        }
        composable(Routes.SEARCH) {
            SearchScreen(
                onBack = { navController.popBackStack() },
                onOpenSurah = { navController.navigate(Routes.reading(it)) },
            )
        }
        composable(Routes.READING) { backStackEntry ->
            val surahId = backStackEntry.arguments?.getString("surahId")?.toIntOrNull() ?: 1
            ReadingScreen(surahId = surahId, onBack = { navController.popBackStack() })
        }
    }
}
