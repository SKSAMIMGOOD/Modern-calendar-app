package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.ui.screens.CalendarDashboard
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.CalendarViewModel
import com.example.ui.viewmodel.CalendarViewModelFactory

class MainActivity : ComponentActivity() {
    
    // Instantiate our Room-backed ViewModel cleanly using the static Factory
    private val calendarViewModel: CalendarViewModel by viewModels {
        CalendarViewModelFactory(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Drive modern edge-to-edge immersive navigation bleed-through
        enableEdgeToEdge()
        
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Black // Base system background fallback
                ) {
                    CalendarDashboard(viewModel = calendarViewModel)
                }
            }
        }
    }
}
