package com.chaurma.schedule

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class ScheduleStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = context.getSharedPreferences("schedule_data", Context.MODE_PRIVATE)

    fun getLessonCount(): Int = prefs.getInt("lesson_count", 7).coerceIn(1, 7)

    fun setLessonCount(count: Int) {
        prefs.edit().putInt("lesson_count", count.coerceIn(1, 7)).apply()
        ScheduleWidgetProvider.updateAll(appContext)
    }

    fun getTheme(): String = prefs.getString("app_theme", "amoled") ?: "amoled"

    fun setTheme(theme: String) {
        prefs.edit().putString("app_theme", theme).apply()
        ScheduleWidgetProvider.updateAll(appContext)
    }

    private fun defaultBells(): MutableList<BellPeriod> = mutableListOf(
        BellPeriod(1, "08:30", "09:10"),
        BellPeriod(2, "09:20", "10:00"),
        BellPeriod(3, "10:15", "10:55"),
        BellPeriod(4, "11:10", "11:50"),
        BellPeriod(5, "12:10", "12:50"),
        BellPeriod(6, "13:10", "13:50"),
        BellPeriod(7, "14:00", "14:40")
    )

    fun getBellPeriods(): MutableList<BellPeriod> {
        val data = prefs.getString("bells", null) ?: return defaultBells().take(getLessonCount()).toMutableList()
        val result = mutableListOf<BellPeriod>()
        try {
            val array = JSONArray(data)
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                result.add(BellPeriod(
                    item.optInt("number", i + 1),
                    item.optString("start"),
                    item.optString("end")
                ))
            }
        } catch (_: Exception) {
            return defaultBells().take(getLessonCount()).toMutableList()
        }

        val defaults = defaultBells()
        while (result.size < getLessonCount()) {
            result.add(defaults[result.size])
        }
        return result.take(getLessonCount()).toMutableList()
    }

    fun saveBellPeriods(periods: List<BellPeriod>) {
        val array = JSONArray()
        periods.forEach {
            array.put(JSONObject().apply {
                put("number", it.number)
                put("start", it.start)
                put("end", it.end)
            })
        }
        prefs.edit().putString("bells", array.toString()).apply()
        ScheduleWidgetProvider.updateAll(appContext)
    }

    fun getLessons(day: Int): MutableList<Lesson> {
        val saved = mutableListOf<Lesson>()
        try {
            val array = JSONArray(prefs.getString("day_$day", "[]") ?: "[]")
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                saved.add(Lesson(
                    item.optString("subject"),
                    item.optString("room"),
                    item.optString("start"),
                    item.optString("end")
                ))
            }
        } catch (_: Exception) {
            // Повреждённые данные заменяются пустыми плашками.
        }

        val bells = getBellPeriods()
        return MutableList(getLessonCount()) { index ->
            val bell = bells.getOrNull(index) ?: BellPeriod(index + 1, "", "")
            val old = saved.getOrNull(index)
            Lesson(
                old?.subject ?: "",
                old?.room ?: "",
                bell.start,
                bell.end
            )
        }
    }

    fun saveLessons(day: Int, lessons: List<Lesson>) {
        val array = JSONArray()
        lessons.forEach {
            array.put(JSONObject().apply {
                put("subject", it.subject)
                put("room", it.room)
                put("start", it.start)
                put("end", it.end)
            })
        }
        prefs.edit().putString("day_$day", array.toString()).apply()
        ScheduleWidgetProvider.updateAll(appContext)
    }

    fun saveLesson(day: Int, slot: Int, subject: String, room: String) {
        val lessons = getLessons(day)
        if (slot !in lessons.indices) return
        lessons[slot] = lessons[slot].copy(subject = subject, room = room)
        saveLessons(day, lessons)
    }
}
