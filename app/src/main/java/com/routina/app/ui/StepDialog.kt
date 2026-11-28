package com.routina.app.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.routina.app.core.ActionType
import com.routina.app.core.Schedule
import com.routina.app.core.Step
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

fun defaultValue(type: ActionType) = when (type) {
    ActionType.WAIT -> "5"
    ActionType.MEDIA_VOLUME, ActionType.BRIGHTNESS -> "50"
    ActionType.DND, ActionType.FLASHLIGHT -> "on"
    else -> ""
}

fun isComplete(step: Step) = when (step.type) {
    ActionType.GO_HOME -> true
    ActionType.INSTALL_APP -> Schedule.parsePackage(step.value) != null
    ActionType.WAIT -> step.value.toIntOrNull() in 1..3600
    else -> step.value.isNotBlank()
}

private fun launchableApps(context: Context): List<Pair<String, String>> {
    val pm = context.packageManager
    val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(query, 0)
        .map { it.loadLabel(pm).toString() to it.activityInfo.packageName }
        .distinctBy { it.second }
        .sortedBy { it.first.lowercase() }
}

@Composable
fun StepDialog(initial: Step, onDismiss: () -> Unit, onSave: (Step) -> Unit) {
    var step by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(step.type.title) },
        confirmButton = {
            TextButton({ onSave(step.copy(value = step.value.trim())) }, enabled = isComplete(step)) {
                Text("تم")
            }
        },
        dismissButton = { TextButton(onDismiss) { Text("إلغاء") } },
        text = {
            when (step.type) {
                ActionType.OPEN_APP -> AppPicker(step) { step = it }
                ActionType.MEDIA_VOLUME, ActionType.BRIGHTNESS -> Column {
                    Text("${step.value}%", fontSize = 28.sp)
                    Slider(
                        step.value.toFloatOrNull() ?: 50f,
                        { step = step.copy(value = it.roundToInt().toString()) },
                        valueRange = 0f..100f
                    )
                }
                ActionType.DND, ActionType.FLASHLIGHT -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("on" to "تشغيل", "off" to "إيقاف").forEach { (value, label) ->
                        FilterChip(step.value == value, { step = step.copy(value = value) },
                            label = { Text(label) })
                    }
                }
                ActionType.INSTALL_APP -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("افتح صفحة اللعبة في Google Play ← مشاركة ← نسخ الرابط، ثم الصقه هنا.",
                        color = Muted, fontSize = 13.sp)
                    Field(step.value, "رابط المتجر") { step = step.copy(value = it) }
                    Field(step.label, "اسم اللعبة (اختياري)") { step = step.copy(label = it) }
                }
                else -> Field(
                    step.value,
                    when (step.type) {
                        ActionType.WAIT -> "عدد الثواني (1 - 3600)"
                        ActionType.OPEN_URL -> "الرابط"
                        ActionType.STORE_SEARCH -> "كلمة البحث"
                        ActionType.TAP_TEXT -> "النص المكتوب على الزر بالضبط"
                        else -> "نص التذكير"
                    },
                    if (step.type == ActionType.WAIT) KeyboardType.Number else KeyboardType.Text
                ) { step = step.copy(value = it) }
            }
        }
    )
}

@Composable
private fun Field(value: String, label: String, keyboard: KeyboardType = KeyboardType.Text, onChange: (String) -> Unit) {
    OutlinedTextField(
        value, onChange, label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard), modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun AppPicker(step: Step, onPick: (Step) -> Unit) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    val apps by produceState(emptyList<Pair<String, String>>()) {
        value = withContext(Dispatchers.IO) { launchableApps(context) }
    }
    Column {
        Field(search, "ابحث عن تطبيق") { search = it }
        LazyColumn(Modifier.height(320.dp)) {
            items(apps.filter { it.first.contains(search, true) }, key = { it.second }) { (name, pkg) ->
                Row(Modifier.fillMaxWidth().clickable { onPick(step.copy(value = pkg, label = name)) }) {
                    RadioButton(step.value == pkg, { onPick(step.copy(value = pkg, label = name)) })
                    Text(name, Modifier.padding(top = 12.dp))
                }
            }
        }
    }
}
