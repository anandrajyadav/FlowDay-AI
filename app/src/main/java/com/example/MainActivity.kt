package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.firebase.configureAppCheck
import com.example.ui.FlowDayScreen
import com.example.ui.FlowDayViewModel
import com.example.ui.theme.FlowDayTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase calls.
        configureAppCheck(this, intent)

        // STEP 2: Enable edge-to-edge and launch FlowDay AI UI.
        enableEdgeToEdge()
        setContent {
            FlowDayTheme {
                val viewModel: FlowDayViewModel = viewModel(
                    factory = FlowDayViewModel.Factory(applicationContext)
                )
                FlowDayScreen(viewModel = viewModel)
            }
        }
    }
}
