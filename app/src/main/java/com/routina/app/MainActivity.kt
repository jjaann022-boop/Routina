package com.routina.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.routina.app.engine.Scheduler
import com.routina.app.ui.RoutinaApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Icon colors are then set by the theme to match light or dark.
        enableEdgeToEdge()
        setContent { RoutinaApp() }
    }

    override fun onResume() {
        super.onResume()
        Scheduler.rescheduleAll(this)
    }
}
