package com.routina.app.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.routina.app.core.*
import com.routina.app.engine.RunnerService
import java.time.ZonedDateTime
import java.util.UUID
import kotlinx.coroutines.delay

private fun blank() = Routine(id = UUID.randomUUID().toString(), name = "")

private data class Template(val icon: ImageVector, val routine: () -> Routine)

/** A function so the names follow the current language. */
private fun templates() = listOf(
    Template(Icons.Rounded.SportsEsports) {
        blank().copy(name = tr("Night game download", "تنزيل لعبة بالليل"), hour = 2, minute = 0, color = 4,
            steps = listOf(Step(ActionType.INSTALL_APP), Step(ActionType.GO_HOME)))
    },
    Template(Icons.Rounded.Bedtime) {
        blank().copy(name = tr("Sleep mode", "وضع النوم"), hour = 23, minute = 30, color = 0, days = (1..7).toSet(),
            steps = listOf(Step(ActionType.DND, "on"), Step(ActionType.BRIGHTNESS, "10"),
                Step(ActionType.MEDIA_VOLUME, "0")))
    },
    Template(Icons.Rounded.WbSunny) {
        blank().copy(name = tr("Good morning", "صباح الخير"), hour = 7, minute = 0, color = 3, days = (1..7).toSet(),
            steps = listOf(Step(ActionType.DND, "off"), Step(ActionType.BRIGHTNESS, "70"),
                Step(ActionType.SPEAK, tr("Good morning", "صباح الخير"))))
    },
    Template(Icons.Rounded.BatteryAlert) {
        blank().copy(name = tr("Low battery", "البطارية ضعيفة"), color = 1,
            trigger = TriggerType.BATTERY_BELOW, triggerValue = "20",
            conditions = listOf(Condition(ConditionType.NOT_CHARGING)),
            steps = listOf(Step(ActionType.BRIGHTNESS, "20"),
                Step(ActionType.NOTIFY, tr("Plug in the charger", "وصّل الشاحن"))))
    },
    Template(Icons.Rounded.Headphones) {
        blank().copy(name = tr("Headset music", "موسيقى السماعة"), color = 2,
            trigger = TriggerType.HEADPHONES_PLUGGED,
            steps = listOf(Step(ActionType.MEDIA_VOLUME, "40"), Step(ActionType.OPEN_APP)))
    }
)

@Composable
fun HomeScreen(
    onEdit: (Routine, Boolean) -> Unit,
    onPermissions: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit
) {
    val context = LocalContext.current
    val routines by Store.routines.collectAsState()
    val missing = rememberPermissions().count { !it.granted && !it.optional }
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000)
            now = ZonedDateTime.now()
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(20.dp, 12.dp, 20.dp, 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("Routina", "روتينا"), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                        Text(tr("Your phone, on your terms", "جهازك يشتغل على مزاجك"), color = Muted)
                    }
                    IconButton(onHistory) { Icon(Icons.Rounded.History, tr("History", "السجل")) }
                    IconButton(onPermissions) { Icon(Icons.Rounded.Security, tr("Permissions", "الصلاحيات")) }
                    IconButton(onSettings) { Icon(Icons.Rounded.Settings, tr("Settings", "الإعدادات")) }
                }
            }
            item { NextCard(routines, now) }
            if (missing > 0) item {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                        .background(WarningBg).clickable(onClick = onPermissions).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.WarningAmber, null, tint = Warning)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        tr("Permissions off: $missing. Tap to review.", "صلاحيات غير مفعّلة: $missing — اضغط لإعدادها"),
                        Modifier.weight(1f)
                    )
                }
            }
            item { SectionTitle(tr("Templates", "قوالب جاهزة")) }
            item {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    templates().forEach { template ->
                        val preview = template.routine()
                        Column(
                            Modifier.width(140.dp).clip(RoundedCornerShape(20.dp)).background(Card)
                                .clickable { onEdit(template.routine(), true) }.padding(14.dp)
                        ) {
                            IconBadge(template.icon, preview.color)
                            Spacer(Modifier.height(10.dp))
                            Text(preview.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, minLines = 2)
                        }
                    }
                }
            }
            item { SectionTitle(tr("My routines", "روتيناتي")) }
            if (routines.isEmpty()) item {
                Text(
                    tr("No routines yet. Start from a template or tap New routine.", "لا يوجد روتينات بعد. ابدأ بقالب أو اضغط «روتين جديد»."),
                    color = Muted, modifier = Modifier.padding(vertical = 24.dp)
                )
            }
            items(routines, key = { it.id }) { routine ->
                RoutineCard(
                    routine,
                    onClick = { onEdit(routine, false) },
                    onToggle = { Store.save(context, routine.copy(enabled = it)) },
                    onRun = {
                        Toast.makeText(context, tr("Started", "بدأ التنفيذ"), Toast.LENGTH_SHORT).show()
                        RunnerService.start(context, routine.id)
                    }
                )
            }
        }
        ExtendedFloatingActionButton(
            onClick = { onEdit(blank(), true) },
            icon = { Icon(Icons.Rounded.Add, null) },
            text = { Text(tr("New routine", "روتين جديد"), fontWeight = FontWeight.Bold) },
            containerColor = Accent, contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomCenter).padding(20.dp)
        )
    }
}

@Composable
private fun NextCard(routines: List<Routine>, now: ZonedDateTime) {
    val next = routines.filter { it.enabled && it.trigger == TriggerType.TIME }
        .map { it to Schedule.next(it.hour, it.minute, it.days, now) }
        .minByOrNull { it.second.toInstant() }
    // The gradient is dark enough for white text in both themes.
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                .background(gradient(next?.first?.color ?: 0)).padding(22.dp)
        ) {
            Text(tr("Next routine", "الروتين القادم"), color = Color.White.copy(alpha = .8f), fontSize = 13.sp)
            if (next == null) {
                Text(tr("Nothing scheduled", "لا يوجد موعد مجدول"), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            } else {
                val (routine, at) = next
                Text(clock(routine.hour, routine.minute), fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
                Text(routine.name, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                // Round up so "in 1 minute" never reads as zero.
                val minutes = (java.time.Duration.between(now, at).seconds + 59) / 60
                Text(
                    tr(
                        "In ${minutes / 1440}d ${minutes % 1440 / 60}h ${minutes % 60}m",
                        "بعد ${minutes / 1440} يوم و${minutes % 1440 / 60} ساعة و${minutes % 60} دقيقة"
                    ),
                    color = Color.White.copy(alpha = .85f), fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun RoutineCard(r: Routine, onClick: () -> Unit, onToggle: (Boolean) -> Unit, onRun: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Card)
            .clickable(onClick = onClick).padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(r.steps.firstOrNull()?.type?.icon ?: Icons.Rounded.Bolt, r.color)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).alpha(if (r.enabled) 1f else .5f)) {
                Text(r.name, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
                Text(r.whenText, color = Muted, fontSize = 13.sp)
            }
            Switch(r.enabled, onToggle)
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                r.steps.take(6).forEach { Icon(it.type.icon, it.type.title, Modifier.size(18.dp), Muted) }
            }
            FilledTonalButton(onRun) {
                Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
                Text(tr("Run now", "تشغيل الآن"))
            }
        }
    }
}
