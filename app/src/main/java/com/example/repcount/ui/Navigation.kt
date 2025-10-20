package com.example.repcount.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

 @OptIn(ExperimentalMaterial3Api::class)
 @Composable
fun AppNavigation() {
    val navController = rememberNavController()
    Scaffold(
        bottomBar = { BottomNavBar(navController = navController) }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "dashboard",
            modifier = Modifier.padding(padding)
        ) {
            composable("dashboard") {
                DashboardScreen(navController = navController)
            }
            composable("statistics") {
                StatisticsScreen(navController = navController) // navController übergeben
            }
            composable(
                route = "detail/{categoryId}",
                arguments = listOf(navArgument("categoryId") { type = NavType.IntType })
            ) { backStackEntry ->
                DetailScreen(
                    categoryId = backStackEntry.arguments?.getInt("categoryId") ?: 0,
                    navController = navController
                )
            }
            // Neue Route für Aktivitäts-Statistiken
            composable(
                route = "activity_stats/{categoryId}",
                arguments = listOf(navArgument("categoryId") { type = NavType.IntType })
            ) { backStackEntry ->
                // Platzhalter - Erstellen wir im nächsten Paket
                 ActivityStatsScreen(
                     categoryId = backStackEntry.arguments?.getInt("categoryId") ?: 0,
                     navController = navController
                 )
            }
        }
    }
}