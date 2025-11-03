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
import com.example.repcount.ui.DashboardViewModel
import com.example.repcount.ui.SettingsScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation(dashboardViewModel: DashboardViewModel) {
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
                DashboardScreen(
                    viewModel = dashboardViewModel,
                    navController = navController
                )
            }
            composable("statistics") {
                StatisticsScreen(navController = navController)
            }
            composable(
                route = "detail/{categoryId}/{date}", // Geändert
                arguments = listOf(
                    navArgument("categoryId") { type = NavType.IntType },
                    navArgument("date") { type = NavType.StringType } // Hinzugefügt
                )
            ) { backStackEntry ->
                DetailScreen(
                    categoryId = backStackEntry.arguments?.getInt("categoryId") ?: 0,
                    dateString = backStackEntry.arguments?.getString("date"), // Hinzugefügt
                    navController = navController
                )
            }
            composable(
                route = "activity_stats/{categoryId}",
                arguments = listOf(navArgument("categoryId") { type = NavType.IntType })
            ) { backStackEntry ->
                 ActivityStatsScreen(
                     categoryId = backStackEntry.arguments?.getInt("categoryId") ?: 0,
                     navController = navController
                 )
            }
            composable("settings") {
                SettingsScreen(navController = navController)
            }
        }
    }
}