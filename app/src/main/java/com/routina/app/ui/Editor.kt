@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.routina.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.routina.app.core.*

@Composable
fun EditorScreen(initial: Routine, isNew: Boolean, onDone: () -> Unit) {
    val context = LocalContext.current
    var routine by remember(initial.id) { mutableStateOf(initial) }
    var picking by remember { mutableStateOf(false) }
    // Index of the step being edited; steps.size means a new one.
    var editing by remember { mutableStateOf<Pair<Int, Step>?>(null) }
    var timeDialog by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val problem = when {
        routine.name.isBlank() -> "اكتب اسم الروتين"
        routine.steps.isEmpty() -> "أضف خطوة واحدة على الأقل"
        routine.steps.any { !isComplete(it) } -> "أكمل إعداد الخطوات المعلّمة"
        else -> null
    }

    Column(Modifier.fillMaxSize()) {
        TopBar(if (isNew) "روتين جديد" else "تعديل الروتين", onDone) {
            if (!isNew) IconButton({ confirmDelete = true }) { Icon(Icons.Rounded.Delete, "حذف") }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                routine.name, { routine = routine.copy(name = it.take(40)) },
                label = { Text("اسم الروتين") }, singleLine = true,
                shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Gradients.indices.forEach { index ->
                    Box(
                        Modifier.size(36.dp).clip(CircleShape).background(gradient(index))
                            .border(if (routine.color == index) 3.dp else 0.dp,
                                if (routine.color == index) Color.White else Color.Transparent, CircleShape)
                            .clickable { routine = routine.copy(color = index) }
                    )
                }
            }

            SectionTitle("متى؟")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TriggerType.entries.forEach {
                    FilterChip(routine.trigger == it, { routine = routine.copy(trigger = it) },
                        label = { Text(it.title) })
                }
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
                if (routine.days.isEmpty()) Text("بدون أيام = ينفّذ مرة واحدة", color = Muted, fontSize = 13.sp)
            }
            if (routine.trigger == TriggerType.CHARGER_ON || routine.trigger == TriggerType.CHARGER_OFF) {
                Text("يتطلب تفعيل خدمة إمكانية الوصول", color = Muted, fontSize = 13.sp)
            }

            SectionTitle("ماذا يحدث؟ (بالترتيب)")
            routine.steps.forEachIndexed { index, step ->
                StepRow(
                    index, step, routine.color, routine.steps.lastIndex,
                    onClick = { if (step.type != ActionType.GO_HOME) editing = index to step },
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
            OutlinedButton({ picking = true }, Modifier.fillMaxWidth().height(52.dp)) {
                Icon(Icons.Rounded.Add, null)
                Text("إضافة خطوة")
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
            ) { Text("حفظ الروتين", fontWeight = FontWeight.Bold, fontSize = 16.sp) }
        }
    }

    if (picking) ModalBottomSheet({ picking = false }) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp, 0.dp, 20.dp, 24.dp)) {
            ActionType.entries.forEach { type ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable {
                        picking = false
                        val step = Step(type, defaultValue(type))
                        if (type == ActionType.GO_HOME) routine = routine.copy(steps = routine.steps + step)
                        else editing = routine.steps.size to step
                    }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconBadge(type.icon, type.ordinal)
                    Spacer(Modifier.width(14.dp))
                    Text(type.title, fontSize = 16.sp)
                }
            }
        }
    }

    editing?.let { (index, step) ->
        StepDialog(step, onDismiss = { editing = null }) { result ->
            val list = routine.steps.toMutableList()
            if (index < list.size) list[index] = result else list.add(result)
            routine = routine.copy(steps = list)
            editing = null
        }
    }

    if (timeDialog) {
        val state = rememberTimePickerState(routine.hour, routine.minute, is24Hour = false)
        AlertDialog(
            onDismissRequest = { timeDialog = false },
            confirmButton = {
                TextButton({
                    routine = routine.copy(hour = state.hour, minute = state.minute)
                    timeDialog = false
                }) { Text("تم") }
            },
            dismissButton = { TextButton({ timeDialog = false }) { Text("إلغاء") } },
            text = { TimeInput(state) }
        )
    }

    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("حذف الروتين؟") },
        confirmButton = {
            TextButton({ Store.delete(context, routine.id); onDone() }) { Text("حذف") }
        },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("إلغاء") } }
    )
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
            if (!isComplete(step)) Text("اضغط للإعداد", color = Color(0xFFFFC857), fontSize = 12.sp)
            else if (step.summary.isNotEmpty()) Text(step.summary, color = Muted, fontSize = 12.sp, maxLines = 1)
        }
        Column {
            Icon(Icons.Rounded.KeyboardArrowUp, "لأعلى",
                Modifier.clip(CircleShape).clickable(enabled = index > 0) { onMove(-1) }.padding(2.dp),
                if (index > 0) Color.White else CardHigh)
            Icon(Icons.Rounded.KeyboardArrowDown, "لأسفل",
                Modifier.clip(CircleShape).clickable(enabled = index < last) { onMove(1) }.padding(2.dp),
                if (index < last) Color.White else CardHigh)
        }
        IconButton(onRemove) { Icon(Icons.Rounded.Close, "إزالة", tint = Muted) }
    }
}
