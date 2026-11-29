package com.routina.app.core

import android.content.Context
import com.routina.app.engine.Scheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/** Small JSON store on top of SharedPreferences. */
object Store {
    private val state = MutableStateFlow<List<Routine>>(emptyList())
    val routines = state.asStateFlow()
    private val logState = MutableStateFlow<List<String>>(emptyList())
    val log = logState.asStateFlow()
    private var loaded = false

    private fun prefs(c: Context) = c.getSharedPreferences("routina", Context.MODE_PRIVATE)

    @Synchronized
    fun load(c: Context) {
        if (loaded) return
        val p = prefs(c)
        state.value = runCatching {
            val array = JSONArray(p.getString("routines", "[]"))
            // One unreadable entry must not wipe the others.
            (0 until array.length()).mapNotNull {
                runCatching { fromJson(array.getJSONObject(it)) }.getOrNull()
            }
        }.getOrDefault(emptyList())
        logState.value = p.getString("log", "").orEmpty().split("\n").filter { it.isNotBlank() }
        loaded = true
    }

    fun get(c: Context, id: String): Routine? {
        load(c)
        return state.value.firstOrNull { it.id == id }
    }

    @Synchronized
    fun save(c: Context, routine: Routine) {
        load(c)
        val list = state.value.toMutableList()
        val index = list.indexOfFirst { it.id == routine.id }
        if (index >= 0) list[index] = routine else list.add(routine)
        persist(c, list)
        Scheduler.schedule(c, routine)
    }

    @Synchronized
    fun delete(c: Context, id: String) {
        load(c)
        Scheduler.cancel(c, id)
        persist(c, state.value.filterNot { it.id == id })
    }

    @Synchronized
    fun addLog(c: Context, line: String) {
        load(c)
        val lines = (listOf(line.replace("\n", " ")) + logState.value).take(60)
        logState.value = lines
        prefs(c).edit().putString("log", lines.joinToString("\n")).apply()
    }

    private fun persist(c: Context, list: List<Routine>) {
        state.value = list
        val array = JSONArray()
        list.forEach { array.put(toJson(it)) }
        prefs(c).edit().putString("routines", array.toString()).apply()
    }

    private fun toJson(r: Routine) = JSONObject()
        .put("id", r.id).put("name", r.name).put("enabled", r.enabled)
        .put("trigger", r.trigger.name).put("hour", r.hour).put("minute", r.minute)
        .put("triggerValue", r.triggerValue).put("triggerLabel", r.triggerLabel)
        .put("days", JSONArray(r.days.sorted())).put("color", r.color)
        .put("conditions", JSONArray().also { a ->
            r.conditions.forEach { a.put(JSONObject().put("type", it.type.name).put("value", it.value)) }
        })
        .put("steps", JSONArray().also { a ->
            r.steps.forEach {
                a.put(JSONObject().put("type", it.type.name).put("value", it.value).put("label", it.label))
            }
        })

    private fun fromJson(o: JSONObject): Routine {
        val days = o.getJSONArray("days")
        val steps = o.getJSONArray("steps")
        // Missing in routines saved by version 1.0.
        val conditions = o.optJSONArray("conditions") ?: JSONArray()
        return Routine(
            id = o.getString("id"),
            name = o.getString("name"),
            enabled = o.getBoolean("enabled"),
            trigger = TriggerType.valueOf(o.getString("trigger")),
            hour = o.getInt("hour"),
            minute = o.getInt("minute"),
            days = List(days.length()) { days.getInt(it) }.toSet(),
            color = o.optInt("color"),
            triggerValue = o.optString("triggerValue"),
            triggerLabel = o.optString("triggerLabel"),
            conditions = List(conditions.length()) {
                val c = conditions.getJSONObject(it)
                Condition(ConditionType.valueOf(c.getString("type")), c.optString("value"))
            },
            steps = List(steps.length()) {
                val s = steps.getJSONObject(it)
                Step(ActionType.valueOf(s.getString("type")), s.optString("value"), s.optString("label"))
            }
        )
    }
}
