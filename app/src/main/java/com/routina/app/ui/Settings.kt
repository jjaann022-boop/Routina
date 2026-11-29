@file:OptIn(ExperimentalLayoutApi::class)

package com.routina.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.routina.app.core.Language
import com.routina.app.core.Prefs
import com.routina.app.core.ThemeMode
import com.routina.app.core.tr

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        TopBar(tr("Settings", "الإعدادات"), onBack)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Choices(
                tr("Appearance", "المظهر"), ThemeMode.entries, Prefs.theme,
                {
                    when (it) {
                        ThemeMode.SYSTEM -> tr("System", "حسب الجهاز")
                        ThemeMode.LIGHT -> tr("Light", "فاتح")
                        ThemeMode.DARK -> tr("Dark", "غامق")
                    }
                }
            ) { Prefs.setTheme(context, it) }
            Choices(
                tr("Language", "اللغة"), Language.entries, Prefs.language,
                {
                    when (it) {
                        Language.SYSTEM -> tr("System", "حسب الجهاز")
                        Language.ARABIC -> "العربية"
                        Language.ENGLISH -> "English"
                    }
                }
            ) { Prefs.setLanguage(context, it) }
        }
    }
}

@Composable
private fun <T> Choices(title: String, options: List<T>, selected: T, name: (T) -> String, onPick: (T) -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Card).padding(16.dp)) {
        SectionTitle(title)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach {
                FilterChip(it == selected, { onPick(it) }, label = { Text(name(it)) })
            }
        }
    }
}
