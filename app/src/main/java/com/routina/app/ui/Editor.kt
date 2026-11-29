@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.routina.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.routina.app.core.*

@Composable
fun EditorScreen(initial: Routine, isNew: Boolean, onDone: () -> Unit) {
    val context = LocalContext.current
    var routine by remember(initial.id) { mutableStateOf(initial) }
    var picking by remember { mutableStateOf<Picker?>(null) }
    // Index of the item being edited; the list size means a new one.
    var editing by remember { mutableStateOf<Pair<Int, Step>?>(null) }
    var editingCondition by remember { mutableStateOf<Pair<Int, Condition>?>(null) }
    var editingTrigger by remember { mutableStateOf<Routine?>(null) }
    var timeDialog by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val problem = when {
        routine.name.isBlank() -> tr("Enter a name", "اكتب اسم الروتين")
        !triggerReady(routine) -> tr("Finish setting up the trigger", "أكمل إعداد المشغّل")
        routine.steps.isEmpty() -> tr("Add at least one step", "أضف خطوة واحدة على الأقل")
        routine.steps.any { !isComplete(it) } -> tr("Finish the highlighted steps", "أكمل إعداد الخطوات المعلّمة")
        else -> null
    }

    Column(Modifier.fillMaxSize()) {
        TopBar(if (isNew) tr("New routine", "روتين جديد") else tr("Edit routine", "تعديل الروتين"), onDone) {
            if (!isNew) IconButton({ confirmDelete = true }) { Icon(Icons.Rounded.Delete, tr("Delete", "حذف")) }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                routine.name, { routine = routine.copy(name = it.take(40)) },
                label = { Text(tr("Routine name", "اسم الروتين")) }, singleLine = true,
                shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Gradients.indices.forEach { index ->
                    Box(
                        Modifier.size(36.dp).clip(CircleShape).background(gradient(index))
                            .border(if (routine.color == index) 3.dp else 0.dp,
                                if (routine.color == index) Ink else Color.Transparent, CircleShape)
                            .clickable { routine = routine.copy(color = index) }
                    )
                }
            }

            SectionTitle(tr("When", "متى؟"))
            SelectorRow(
                routine.trigger.icon, routine.color, routine.trigger.title,
                if (routine.trigger == TriggerType.TIME) tr("Tap to change the trigger", "اضغط لتغيير المشغّل")
                else routine.whenText
            ) { picking = Picker.TRIGGER }
            if (routine.trigger.input != Input.NONE) {
                TextButton({ editingTrigger = routine }) { Text(tr("Trigger settings", "إعدادات المشغّل")) }
            }
            if (routine.trigger == TriggerType.TIME) {
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(gradient(routine.color))
                        .clickable { timeDialog = true }.padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(clock(routine.hour, routine.minute), fontSize = 44.sp,
                        fontWeight = FontWeight.ExtraBold, color = Color.White)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    weekDays.forEach { (day, label) ->
                        FilterChip(day in routine.days, {
                            val days = if (day in routine.days) routine.days - day else routine.days + day
                            routine = routine.copy(days = days)
                        }, label = { Text(label) })
                    }
                }
                if (routine.days.isEmpty()) {
                    Text(tr("No days selected = runs once", "بدون أيام = ينفّذ مرة واحدة"), color = Muted, fontSize = 13.sp)
                }
            }
            triggerNote(routine.trigger)?.let { Text(it, color = Muted, fontSize = 13.sp) }

            SectionTitle(tr("Only if (optional)", "بشرط أن (اختياري)"))
            routine.conditions.forEachIndexed { index, condition ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Card)
                        .clickable(enabled = condition.type.input != Input.NONE) {
                            editingCondition = index to condition
                        }
                        .padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                        Text(condition.type.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        if (condition.summary.isNotEmpty()) Text(condition.summary, color = Muted, fontSize = 12.sp)
                    }
                    IconButton({
                        routine = routine.copy(conditions = routine.conditions.filterIndexed { i, _ -> i != index })
                    }) { Icon(Icons.Rounded.Close, tr("Remove", "إزالة"), tint = Muted) }
                }
            }
            if (routine.conditions.isNotEmpty()) {
                Text(
                    tr("All must be true. \"Run now\" ignores them.", "يجب أن تتحقق كلها. زر «تشغيل الآن» يتجاهلها."),
                    color = Muted, fontSize = 12.sp
                )
            }
            OutlinedButton({ picking = Picker.CONDITION }, Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.FilterAlt, null)
                Text(tr("Add condition", "إضافة شرط"))
            }

            SectionTitle(tr("Then, in order", "ماذا يحدث؟ (بالترتيب)"))
            routine.steps.forEachIndexed { index, step ->
                StepRow(
                    index, step, routine.color, routine.steps.lastIndex,
                    onClick = { if (step.type.input != Input.NONE) editing = index to step },
                    onMove = { delta ->
                        val list = routine.steps.toMutableList()
                        list.add(index + delta, list.removeAt(index))
                        routine = routine.copy(steps = list)
                    },
                    onRemove = {
                        routine = routine.copy(steps = routine.steps.filterIndexed { i, _ -> i != index })
                    }
                )
            }
            OutlinedButton({ picking = Picker.ACTION }, Modifier.fillMaxWidth().height(52.dp)) {
                Icon(Icons.Rounded.Add, null)
                Text(tr("Add step", "إضافة خطوة"))
            }
            Spacer(Modifier.height(8.dp))
        }
        Column(Modifier.padding(20.dp, 8.dp)) {
            if (problem != null) Text(problem, color = Muted, fontSize = 13.sp)
            Button(
                {
                    Store.save(context, routine.copy(name = routine.name.trim(), enabled = true))
                    onDone()
                },
                Modifier.fillMaxWidth().height(54.dp), enabled = problem == null
            ) { Text(tr("Save routine", "حفظ الروتين"), fontWeight = FontWeight.Bold, fontSize = 16.sp) }
        }
    }

    when (picking) {
        Picker.TRIGGER -> PickerSheet(
            TriggerType.entries.groupBy { it.category.title }, { it.title }, { it.icon }, { it.category.ordinal },
            onDismiss = { picking = null }
        ) { type ->
            picking = null
            if (type != routine.trigger) {
                val next = routine.copy(
                    trigger = type, triggerValue = defaultValue(type.input), triggerLabel = ""
                )
                routine = next
                if (type.input != Input.NONE) editingTrigger = next
            }
        }
        Picker.CONDITION -> PickerSheet(
            mapOf(tr("Conditions", "الشروط") to ConditionType.entries),
            { it.title }, { Icons.Rounded.FilterAlt }, { it.ordinal },
            onDismiss = { picking = null }
        ) { type ->
            picking = null
            val condition = Condition(type, defaultValue(type.input))
            if (type.input == Input.NONE) routine = routine.copy(conditions = routine.conditions + condition)
            else editingCondition = routine.conditions.size to condition
        }
        Picker.ACTION -> PickerSheet(
            ActionType.entries.groupBy { it.category.title }, { it.title }, { it.icon }, { it.category.ordinal },
            onDismiss = { picking = null }
        ) { type ->
            picking = null
            val step = Step(type, defaultValue(type.input, type))
            if (type.input == Input.NONE) routine = routine.copy(steps = routine.steps + step)
            else editing = routine.steps.size to step
        }
        null -> Unit
    }

    editing?.let { (index, step) ->
        StepDialog(step, onDismiss = { editing = null }) { result ->
            val list = routine.steps.toMutableList()
            if (index < list.size) list[index] = result else list.add(result)
            routine = routine.copy(steps = list)
            editing = null
        }
    }

    editingCondition?.let { (index, condition) ->
        ConditionDialog(condition, onDismiss = { editingCondition = null }) { result ->
            val list = routine.conditions.toMutableList()
            if (index < list.size) list[index] = result else list.add(result)
            routine = routine.copy(conditions = list)
            editingCondition = null
        }
    }

    editingTrigger?.let { draft ->
        TriggerDialog(draft, onDismiss = { editingTrigger = null }) { result ->
            routine = routine.copy(triggerValue = result.triggerValue.trim(), triggerLabel = result.triggerLabel.trim())
            editingTrigger = null
        }
    }

    if (timeDialog) TimeDialog(routine.hour, routine.minute, { timeDialog = false }) { hour, minute ->
        routine = routine.copy(hour = hour, minute = minute)
        timeDialog = false
    }

    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text(tr("Delete this routine?", "حذف الروتين؟")) },
        confirmButton = {
            TextButton({ Store.delete(context, routine.id); onDone() }) { Text(tr("Delete", "حذف")) }
        },
        dismissButton = { TextButton({ confirmDelete = false }) { Text(tr("Cancel", "إلغاء")) } }
    )
}

private enum class Picker { TRIGGER, CONDITION, ACTION }

/** Warns about extra permissions or limits a trigger has. */
private fun triggerNote(type: TriggerType): String? = when {
    type == TriggerType.TIME || type == TriggerType.MANUAL -> null
    type == TriggerType.BOOT -> tr("Runs after the phone restarts.", "يعمل بعد إعادة تشغيل الجهاز.")
    type == TriggerType.NOTIFICATION -> tr("Needs notification access.", "يتطلب صلاحية قراءة الإشعارات.")
    type == TriggerType.BLUETOOTH_CONNECTED || type == TriggerType.BLUETOOTH_DISCONNECTED -> tr(
        "Needs the accessibility service, plus Nearby devices on Android 12+.",
        "يتطلب خدمة إمكانية الوصول، ومعها صلاحية الأجهزة القريبة على أندرويد 12 وأحدث."
    )
    else -> tr("Needs the accessibility service.", "يتطلب تفعيل خدمة إمكانية الوصول.")
}

@Composable
private fun SelectorRow(icon: ImageVector, color: Int, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Card)
            .clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon, color)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Muted, fontSize = 12.sp)
        }
        Icon(Icons.Rounded.ExpandMore, null, tint = Muted)
    }
}

@Composable
private fun <T> PickerSheet(
    groups: Map<String, List<T>>,
    name: @Composable (T) -> String,
    icon: (T) -> ImageVector,
    color: (T) -> Int,
    onDismiss: () -> Unit,
    onPick: (T) -> Unit
) {
    ModalBottomSheet(onDismiss) {
        LazyColumn(contentPadding = PaddingValues(20.dp, 0.dp, 20.dp, 24.dp)) {
            groups.forEach { (title, list) ->
                item { SectionTitle(title) }
                items(list) { entry ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .clickable { onPick(entry) }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconBadge(icon(entry), color(entry))
                        Spacer(Modifier.width(14.dp))
                        Text(name(entry), fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun StepRow(
    index: Int, step: Step, color: Int, last: Int,
    onClick: () -> Unit, onMove: (Int) -> Unit, onRemove: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Card)
            .clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(step.type.icon, color)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("${index + 1}. ${step.type.title}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            if (!isComplete(step)) Text(tr("Tap to set up", "اضغط للإعداد"), color = Warning, fontSize = 12.sp)
            else if (step.summary.isNotEmpty()) Text(step.summary, color = Muted, fontSize = 12.sp, maxLines = 1)
        }
        Column {
            Icon(Icons.Rounded.KeyboardArrowUp, tr("Move up", "لأعلى"),
                Modifier.clip(CircleShape).clickable(enabled = index > 0) { onMove(-1) }.padding(2.dp),
                if (index > 0) Ink else CardHigh)
            Icon(Icons.Rounded.KeyboardArrowDown, tr("Move down", "لأسفل"),
                Modifier.clip(CircleShape).clickable(enabled = index < last) { onMove(1) }.padding(2.dp),
                if (index < last) Ink else CardHigh)
        }
        IconButton(onRemove) { Icon(Icons.Rounded.Close, tr("Remove", "إزالة"), tint = Muted) }
    }
}
