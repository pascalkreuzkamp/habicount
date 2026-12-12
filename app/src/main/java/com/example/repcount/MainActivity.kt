package com.example.repcount

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import android.util.Log
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.example.repcount.ui.AppNavigation
import com.example.repcount.ui.DashboardViewModel
import com.example.repcount.ui.theme.RepcountTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val dashboardViewModel: DashboardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntentForTimer(intent)

        setContent {
            RepcountTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation(dashboardViewModel = dashboardViewModel)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntentForTimer(intent)
    }

    private fun handleIntentForTimer(intent: Intent?) {

        intent?.getIntExtra(NfcDispatcherActivity.EXTRA_START_TIMER_CATEGORY_ID, -1)?.let { categoryId ->

            if (categoryId != -1) {

                Log.d("MainActivity", "Received intent to start timer for ID $categoryId.")

                // Start right away on the main dispatcher

                lifecycleScope.launch {

                    dashboardViewModel.startTimerFromNfc(categoryId)

                }

                // Remove the extra once handling has started

                intent.removeExtra(NfcDispatcherActivity.EXTRA_START_TIMER_CATEGORY_ID)

            }

        }

    }}