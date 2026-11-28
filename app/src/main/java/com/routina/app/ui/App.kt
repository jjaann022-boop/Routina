package com.routina.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.routina.app.core.Routine

private sealed interface Screen {
    data object Home : Screen
    data object Permissions : Screen
    data object History : Screen
    data class Edit(val routine: Routine, val isNew: Boolean) : Screen
}

@Composable
fun RoutinaApp() = RoutinaTheme {
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    val home = { screen = Screen.Home }
    BackHandler(enabled = screen != Screen.Home, onBack = home)
    Box(Modifier.fillMaxSize().background(Bg).safeDrawingPadding()) {
        when (val current = screen) {
            Screen.Home -> HomeScreen(
                onEdit = { routine, isNew -> screen = Screen.Edit(routine, isNew) },
                onPermissions = { screen = Screen.Permissions },
                onHistory = { screen = Screen.History }
            )
            Screen.Permissions -> PermissionsScreen(onBack = home)
            Screen.History -> HistoryScreen(onBack = home)
            is Screen.Edit -> EditorScreen(current.routine, current.isNew, onDone = home)
        }
    }
}
