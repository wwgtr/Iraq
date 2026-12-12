package com.quran.techcsl.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.quran.techcsl.ui.screens.AdhkarCategoryScreen
import com.quran.techcsl.ui.screens.HomeScreen
import com.quran.techcsl.ui.screens.ReadingScreen
import com.quran.techcsl.ui.screens.SearchScreen
import com.quran.techcsl.ui.screens.TafsirScreen

private object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val READING = "reading/{surahId}?ayah={ayah}"
    const val TAFSIR = "tafsir/{surahId}"
    const val ADHKAR_CATEGORY = "adhkarCategory/{categoryId}"

    fun reading(surahId: Int, ayah: Int? = null) =
        if (ayah != null) "reading/$surahId?ayah=$ayah" else "reading/$surahId"
    fun tafsir(surahId: Int) = "tafsir/$surahId"
    fun adhkarCategory(categoryId: String) = "adhkarCategory/$categoryId"
}

@Composable
fun AppNavHost(navController: NavHostController = rememberNavController()) {
    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                onOpenSurah = { surah, ayah -> navController.navigate(Routes.reading(surah, ayah)) },
                onOpenSearch = { navController.navigate(Routes.SEARCH) },
                onOpenAdhkarCategory = { navController.navigate(Routes.adhkarCategory(it)) },
            )
        }
        composable(Routes.SEARCH) {
            SearchScreen(
                onBack = { navController.popBackStack() },
                onOpenSurah = { navController.navigate(Routes.reading(it)) },
            )
        }
        composable(
            route = Routes.READING,
            arguments = listOf(
                navArgument("surahId") { type = NavType.IntType },
                navArgument("ayah") {
                    type = NavType.IntType
                    defaultValue = -1
                },
            ),
        ) { backStackEntry ->
            val surahId = backStackEntry.arguments?.getInt("surahId") ?: 1
            val ayah = backStackEntry.arguments?.getInt("ayah")?.takeIf { it > 0 }
            ReadingScreen(
                surahId = surahId,
                startAyah = ayah,
                onBack = { navController.popBackStack() },
                onOpenTafsir = { navController.navigate(Routes.tafsir(it)) },
            )
        }
        composable(
            route = Routes.TAFSIR,
            arguments = listOf(navArgument("surahId") { type = NavType.IntType }),
        ) { backStackEntry ->
            val surahId = backStackEntry.arguments?.getInt("surahId") ?: 1
            TafsirScreen(surahId = surahId, onBack = { navController.popBackStack() })
        }
        composable(Routes.ADHKAR_CATEGORY) { backStackEntry ->
            val categoryId = backStackEntry.arguments?.getString("categoryId") ?: ""
            AdhkarCategoryScreen(categoryId = categoryId, onBack = { navController.popBackStack() })
        }
    }
}
