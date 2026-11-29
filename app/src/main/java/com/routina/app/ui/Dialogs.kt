@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.routina.app.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.routina.app.core.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private fun launchableApps(context: Context): List<Pair<String, String>> {
    val pm = context.packageManager
    val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(query, 0)
        .map { it.loadLabel(pm).toString() to it.activityInfo.packageName }
        .distinctBy { it.second }
        .sortedBy { it.first.lowercase() }
}

@Composable
private fun Dialog(
    title: String, canSave: Boolean, onDismiss: () -> Unit, onSave: () -> Unit,
    content: @Composable () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        confirmButton = { TextButton(onSave, enabled = canSave) { Text(tr("Done", "تم")) } },
        dismissButton = { TextButton(onDismiss) { Text(tr("Cancel", "إلغاء")) } },
        text = content
    )
}

@Composable
fun StepDialog(initial: Step, onDismiss: () -> Unit, onSave: (Step) -> Unit) {
    var step by remember { mutableStateOf(initial) }
    Dialog(step.type.title, isComplete(step), onDismiss, { onSave(step.copy(value = step.value.trim())) }) {
        when (step.type.input) {
            Input.APP -> AppPicker(step.value, false) { pkg, name -> step = step.copy(value = pkg, label = name) }
            Input.PERCENT -> PercentSlider(step.value) { step = step.copy(value = it) }
            Input.TOGGLE -> Chips(toggles, step.value) { step = step.copy(value = it) }
            Input.CHOICE -> Chips(choices(step.type), step.value) { step = step.copy(value = it) }
            Input.NUMBER -> Field(
                step.value,
                if (step.type == ActionType.WAIT) tr("Seconds (1 - 3600)", "عدد الثواني (1 - 3600)")
                else tr("Minutes (1 - 1440)", "عدد الدقائق (1 - 1440)"),
                KeyboardType.Number
            ) { step = step.copy(value = it) }
            else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (step.type == ActionType.INSTALL_APP) Hint(
                    tr(
                        "Open the game's page in Google Play, choose Share, copy the link and paste it here.",
                        "افتح صفحة اللعبة في Google Play ← مشاركة ← نسخ الرابط، ثم الصقه هنا."
                    )
                )
                Field(
                    step.value,
                    when (step.type) {
                        ActionType.INSTALL_APP -> tr("Store link", "رابط المتجر")
                        ActionType.OPEN_URL -> tr("Link", "الرابط")
                        ActionType.STORE_SEARCH -> tr("Search words", "كلمة البحث")
                        ActionType.NAVIGATE -> tr("Place or address", "المكان أو العنوان")
                        ActionType.TAP_TEXT -> tr("Exact text on the button", "النص المكتوب على الزر بالضبط")
                        ActionType.WAIT_TEXT -> tr("Text to wait for (up to 60s)", "النص المنتظر (حتى 60 ثانية)")
                        ActionType.DIAL, ActionType.SMS_DRAFT -> tr("Phone number", "رقم الهاتف")
                        else -> tr("Text", "النص")
                    },
                    if (step.type == ActionType.DIAL || step.type == ActionType.SMS_DRAFT) KeyboardType.Phone
                    else KeyboardType.Text
                ) { step = step.copy(value = it) }
                if (step.type == ActionType.INSTALL_APP) {
                    Field(step.label, tr("Game name (optional)", "اسم اللعبة (اختياري)")) {
                        step = step.copy(label = it)
                    }
                }
                if (step.type == ActionType.SMS_DRAFT) {
                    Field(step.label, tr("Message", "نص الرسالة")) { step = step.copy(label = it) }
                }
            }
        }
    }
}

@Composable
fun TriggerDialog(initial: Routine, onDismiss: () -> Unit, onSave: (Routine) -> Unit) {
    var routine by remember { mutableStateOf(initial) }
    Dialog(routine.trigger.title, triggerReady(routine), onDismiss, { onSave(routine) }) {
        when (routine.trigger.input) {
            Input.PERCENT -> PercentSlider(routine.triggerValue, 1f) {
                routine = routine.copy(triggerValue = it)
            }
            Input.APP -> AppPicker(routine.triggerValue, false) { pkg, name ->
                routine = routine.copy(triggerValue = pkg, triggerLabel = name)
            }
            Input.NOTIFICATION -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Hint(tr("Pick an app, a keyword, or both.", "اختر تطبيقاً أو كلمة، أو الاثنين."))
                Field(routine.triggerLabel, tr("Contains the word", "يحتوي على كلمة")) {
                    routine = routine.copy(triggerLabel = it)
                }
                AppPicker(routine.triggerValue, true) { pkg, _ -> routine = routine.copy(triggerValue = pkg) }
            }
            else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val bluetooth = routine.trigger != TriggerType.APP_INSTALLED
                Field(
                    routine.triggerValue,
                    if (bluetooth) tr("Device name (empty = any)", "اسم الجهاز (فارغ = أي جهاز)")
                    else tr("Store link (empty = any app)", "رابط المتجر (فارغ = أي تطبيق)")
                ) { routine = routine.copy(triggerValue = it) }
            }
        }
    }
}

@Composable
fun ConditionDialog(initial: Condition, onDismiss: () -> Unit, onSave: (Condition) -> Unit) {
    var condition by remember { mutableStateOf(initial) }
    Dialog(condition.type.title, isComplete(condition), onDismiss, { onSave(condition) }) {
        when (condition.type.input) {
            Input.PERCENT -> PercentSlider(condition.value) { condition = condition.copy(value = it) }
            Input.DAYS -> {
                val days = Rules.parseDays(condition.value)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    weekDays.forEach { (day, label) ->
                        FilterChip(day in days, {
                            val next = if (day in days) days - day else days + day
                            condition = condition.copy(value = next.sorted().joinToString(","))
                        }, label = { Text(label) })
                    }
                }
            }
            Input.TIME_RANGE -> {
                val range = Rules.parseRange(condition.value) ?: (1320 to 420)
                var editingEnd by remember { mutableStateOf<Boolean?>(null) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(false, true).forEach { end ->
                        val value = if (end) range.second else range.first
                        OutlinedButton({ editingEnd = end }, Modifier.fillMaxWidth()) {
                            Text((if (end) tr("To  ", "إلى  ") else tr("From  ", "من  ")) + clock(value / 60, value % 60))
                        }
                    }
                }
                editingEnd?.let { end ->
                    val value = if (end) range.second else range.first
                    TimeDialog(value / 60, value % 60, { editingEnd = null }) { h, m ->
                        val minutes = h * 60 + m
                        val next = if (end) range.first to minutes else minutes to range.second
                        condition = condition.copy(value = "${next.first}-${next.second}")
                        editingEnd = null
                    }
                }
            }
            else -> Unit
        }
    }
}

@Composable
fun TimeDialog(hour: Int, minute: Int, onDismiss: () -> Unit, onPick: (Int, Int) -> Unit) {
    val state = rememberTimePickerState(hour, minute, is24Hour = false)
    Dialog(tr("Time", "الوقت"), true, onDismiss, { onPick(state.hour, state.minute) }) { TimeInput(state) }
}

@Composable
private fun Hint(text: String) = Text(text, color = Muted, fontSize = 13.sp)

@Composable
private fun PercentSlider(value: String, min: Float = 0f, onChange: (String) -> Unit) {
    Column {
        Text("$value%", fontSize = 28.sp)
        Slider(
            value.toFloatOrNull() ?: 50f, { onChange(it.roundToInt().toString()) },
            valueRange = min..100f
        )
    }
}

@Composable
private fun Chips(options: List<Pair<String, String>>, selected: String, onPick: (String) -> Unit) {
    FlowRow(
        Modifier.verticalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (key, label) ->
            FilterChip(selected == key, { onPick(key) }, label = { Text(label) })
        }
    }
}

@Composable
private fun Field(
    value: String, label: String, keyboard: KeyboardType = KeyboardType.Text, onChange: (String) -> Unit
) {
    OutlinedTextField(
        value, onChange, label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard), modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun AppPicker(selected: String, allowAny: Boolean, onPick: (String, String) -> Unit) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    val apps by produceState(emptyList<Pair<String, String>>()) {
        value = withContext(Dispatchers.IO) { launchableApps(context) }
    }
    val any = if (allowAny) listOf(tr("Any app", "أي تطبيق") to "") else emptyList()
    Column {
        Field(search, tr("Search apps", "ابحث عن تطبيق")) { search = it }
        LazyColumn(Modifier.height(260.dp)) {
            items(any + apps.filter { it.first.contains(search, true) }, key = { it.second }) { (name, pkg) ->
                Row(
                    Modifier.fillMaxWidth().clickable { onPick(pkg, name) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected == pkg, { onPick(pkg, name) })
                    Text(name)
                }
            }
        }
    }
}
