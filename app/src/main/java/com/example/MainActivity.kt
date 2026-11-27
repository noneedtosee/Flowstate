package com.example

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.MainScreen
import com.example.ui.OpalViewModel
import com.example.ui.theme.ApexFocusTheme

class MainActivity : ComponentActivity() {

    private val viewModel: OpalViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            ApexFocusTheme {
                MainScreen(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        try {
            viewModel.refreshPermissions()
            viewModel.refreshUsageStats(force = false)
            viewModel.onScreenResumed()
        } catch (e: Exception) {
            Log.e("MainActivity", "Error in onResume refresh", e)
        }
    }
}
