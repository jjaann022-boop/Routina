package com.routina.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.routina.app.core.Routine

private sealed interface Screen {
    data object Home : Screen
    data object Permissions : Screen
    data object History : Screen
    data object Settings : Screen
    data class Edit(val routine: Routine, val isNew: Boolean) : Screen
}

@Composable
fun RoutinaApp() = RoutinaTheme {
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    val home = { screen = Screen.Home }
    BackHandler(enabled = screen != Screen.Home, onBack = home)
    // Surface also sets the default text color for everything inside it.
    Surface(Modifier.fillMaxSize(), color = Bg, contentColor = Ink) {
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            when (val current = screen) {
                Screen.Home -> HomeScreen(
                    onEdit = { routine, isNew -> screen = Screen.Edit(routine, isNew) },
                    onPermissions = { screen = Screen.Permissions },
                    onHistory = { screen = Screen.History },
                    onSettings = { screen = Screen.Settings }
                )
                Screen.Permissions -> PermissionsScreen(onBack = home)
                Screen.History -> HistoryScreen(onBack = home)
                Screen.Settings -> SettingsScreen(onBack = home)
                is Screen.Edit -> EditorScreen(current.routine, current.isNew, onDone = home)
            }
        }
    }
}
