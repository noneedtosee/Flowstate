package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ai.configureAppCheck
import com.example.ui.MainScreen
import com.example.ui.OpalViewModel
import com.example.ui.theme.ApexFocusTheme
import com.example.widget.FlowstateWidgetNavigation

class MainActivity : ComponentActivity() {

    private val viewModel: OpalViewModel by viewModels()
    private var requestedWidgetTab by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure App Check with launch intent before any UI, ViewModels, or Firebase operations
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        requestedWidgetTab = intent?.getStringExtra(FlowstateWidgetNavigation.EXTRA_WIDGET_TAB)

        setContent {
            ApexFocusTheme {
                MainScreen(
                    viewModel = viewModel,
                    requestedWidgetTab = requestedWidgetTab,
                    onConsumeWidgetTab = { requestedWidgetTab = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        requestedWidgetTab = intent.getStringExtra(FlowstateWidgetNavigation.EXTRA_WIDGET_TAB)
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
