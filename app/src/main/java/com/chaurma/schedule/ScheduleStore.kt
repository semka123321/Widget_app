package com.chaurma.schedule

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class ScheduleStore(context: Context) {

    private val prefs = context.getSharedPreferences(
        "schedule_data", Context.MODE_PRIVATE
    )

    fun getLessonCount(): Int = prefs.getInt("lesson_count", 7).coerceIn(1, 7)

    fun setLessonCount(count: Int) {
        prefs.edit().putInt("lesson_count", count.coerceIn(1, 7)).apply()
    }

    fun getTheme(): String = prefs.getString("app_theme", "amoled") ?: "amoled"

    fun setTheme(theme: String) {
        prefs.edit().putString("app_theme", theme).apply()
    }

    fun getLessons(day: Int): MutableList<Lesson> {
        val result = mutableListOf<Lesson>()
        val data = prefs.getString("day_$day", "[]") ?: "[]"

        try {
            val array = JSONArray(data)
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                result.add(
                    Lesson(
                        item.optString("subject"),
                        item.optString("room"),
                        item.optString("start"),
                        item.optString("end")
                    )
                )
            }
        } catch (_: Exception) {
            return mutableListOf()
        }
        return result
    }

    fun saveLessons(day: Int, lessons: List<Lesson>) {
        val array = JSONArray()
        lessons.forEach {
            val item = JSONObject()
            item.put("subject", it.subject)
            item.put("room", it.room)
            item.put("start", it.start)
            item.put("end", it.end)
            array.put(item)
        }
        prefs.edit().putString("day_$day", array.toString()).apply()
    }

    private fun defaultBells(): MutableList<BellPeriod> {
        return mutableListOf(
            BellPeriod(1, "08:30", "09:10"),
            BellPeriod(2, "09:20", "10:00"),
            BellPeriod(3, "10:15", "10:55"),
            BellPeriod(4, "11:10", "11:50"),
            BellPeriod(5, "12:10", "12:50"),
            BellPeriod(6, "13:10", "13:50"),
            BellPeriod(7, "14:00", "14:40")
        )
    }

    fun getBellPeriods(): MutableList<BellPeriod> {
        val data = prefs.getString("bells", null)
        if (data == null) return defaultBells()

        val result = mutableListOf<BellPeriod>()

        try {
            val array = JSONArray(data)
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                result.add(
                    BellPeriod(
                        item.getInt("number"),
                        item.getString("start"),
                        item.getString("end")
                    )
                )
            }
        } catch (_: Exception) {
            return defaultBells()
        }

        val defaults = defaultBells()
        val count = getLessonCount()
        while (result.size < count) {
            result.add(defaults[result.size])
        }
        return result.take(count).toMutableList()
    }

    fun saveBellPeriods(periods: List<BellPeriod>) {
        val array = JSONArray()
        periods.forEach {
            val item = JSONObject()
            item.put("number", it.number)
            item.put("start", it.start)
            item.put("end", it.end)
            array.put(item)
        }
        prefs.edit().putString("bells", array.toString()).apply()
    }
}
