package com.routina.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import com.routina.app.core.Store
import com.routina.app.engine.Scheduler
import com.routina.app.ui.RoutinaApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        Store.load(this)
        setContent { RoutinaApp() }
    }

    override fun onResume() {
        super.onResume()
        Scheduler.rescheduleAll(this)
    }
}
