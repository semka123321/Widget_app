package com.chaurma.schedule

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {

    private lateinit var store: ScheduleStore
    private lateinit var dayBar: LinearLayout
    private lateinit var lessonList: LinearLayout
    private var selectedDay = 0

    private val days = arrayOf("ПН", "ВТ", "СР", "ЧТ", "ПТ")

    private val bg: Int get() = when (store.getTheme()) {
        "light" -> Color.rgb(244, 242, 250)
        "dark" -> Color.rgb(16, 16, 24)
        else -> Color.rgb(5, 5, 8)
    }
    private val card: Int get() = when (store.getTheme()) {
        "light" -> Color.WHITE
        "dark" -> Color.rgb(37, 36, 49)
        else -> Color.rgb(22, 21, 30)
    }
    private val purple: Int get() = when (store.getTheme()) {
        "light" -> Color.rgb(112, 82, 200)
        else -> Color.rgb(167, 139, 250)
    }
    private val white: Int get() =
        if (store.getTheme() == "light") Color.rgb(30, 28, 40) else Color.WHITE
    private val gray: Int get() =
        if (store.getTheme() == "light") Color.rgb(110, 106, 125) else Color.LTGRAY

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Int = 20): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }

    private fun label(textValue: String, size: Float, color: Int) =
        TextView(this).apply {
            text = textValue
            textSize = size
            setTextColor(color)
        }

    private fun action(textValue: String, color: Int, onClick: () -> Unit) =
        TextView(this).apply {
            text = textValue
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(white)
            setPadding(dp(14), dp(15), dp(14), dp(15))
            background = rounded(color, 18)
            setOnClickListener { onClick() }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = ScheduleStore(this)
        buildScreen()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(25), dp(20), dp(12))
            setBackgroundColor(bg)
        }

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val heading = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        heading.addView(label("SCHEDULE", 12f, purple))
        heading.addView(label("Моё расписание", 27f, white).apply {
            setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(5), 0, dp(12))
        })
        top.addView(heading, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(action("⚙", purple) { showSettings() },
            LinearLayout.LayoutParams(dp(52), dp(48)))
        root.addView(top)

        root.addView(label("УЧЕБНАЯ НЕДЕЛЯ", 12f, gray).apply {
            setPadding(0, dp(10), 0, dp(8))
        })

        dayBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        root.addView(dayBar)

        root.addView(action("+ Добавить урок", purple) { showAddDialog() }.apply {
            setPadding(0, dp(15), 0, dp(15))
        }, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(12)
            bottomMargin = dp(8)
        })

        root.addView(action("Настроить расписание звонков", card) {
            startActivity(Intent(this, BellActivity::class.java))
        }, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(10)
        })

        val scroll = ScrollView(this)
        lessonList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(8), 0, dp(12))
        }
        scroll.addView(lessonList)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        setContentView(root)
        refresh()
    }

    private fun refresh() {
        dayBar.removeAllViews()
        lessonList.removeAllViews()

        days.forEachIndexed { index, day ->
            val selected = selectedDay == index
            val button = TextView(this).apply {
                text = day
                textSize = 13f
                gravity = Gravity.CENTER
                setTypeface(null, if (selected) Typeface.BOLD else Typeface.NORMAL)
                setTextColor(if (selected) Color.rgb(20, 16, 30) else white)
                background = rounded(if (selected) purple else card, 15)
                setOnClickListener {
                    selectedDay = index
                    refresh()
                }
            }
            dayBar.addView(button, LinearLayout.LayoutParams(0, dp(45), 1f).apply {
                setMargins(dp(2), 0, dp(2), 0)
            })
        }

        val lessons = store.getLessons(selectedDay).sortedBy { it.start }
            .take(store.getLessonCount())

        if (lessons.isEmpty()) {
            lessonList.addView(label("На этот день уроков пока нет", 15f, gray).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(35), 0, dp(35))
            })
        }

        lessons.forEach { lesson ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16), dp(15), dp(12), dp(15))
                background = rounded(card, 20)
            }

            val info = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
            }
            info.addView(label(lesson.subject, 17f, white).apply {
                setTypeface(null, Typeface.BOLD)
            })
            info.addView(label(
                "${lesson.start} – ${lesson.end}  •  Каб. ${lesson.room}",
                12f, gray
            ).apply { setPadding(0, dp(6), 0, 0) })

            item.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
            item.addView(TextView(this).apply {
                text = "✕"
                textSize = 18f
                setTextColor(Color.rgb(255, 110, 120))
                setPadding(dp(12), dp(8), dp(8), dp(8))
                setOnClickListener {
                    val updated = store.getLessons(selectedDay)
                    updated.remove(lesson)
                    store.saveLessons(selectedDay, updated)
                    refresh()
                }
            })

            lessonList.addView(item, LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(10)
            })
        }

        lessonList.addView(label(
            "Уроков: ${lessons.size} из ${store.getLessonCount()}",
            12f, gray
        ).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(8))
        })
    }

    private fun showSettings() {
        val themes = arrayOf("AMOLED — чёрная", "Тёмная", "Светлая")
        val keys = arrayOf("amoled", "dark", "light")
        val current = keys.indexOf(store.getTheme()).coerceAtLeast(0)

        AlertDialog.Builder(this)
            .setTitle("Тема оформления")
            .setSingleChoiceItems(themes, current) { dialog, which ->
                store.setTheme(keys[which])
                dialog.dismiss()
                recreate()
            }
            .setNegativeButton("Закрыть", null)
            .setNeutralButton("Количество уроков") { _, _ ->
                showLessonCount()
            }
            .show()
    }

    private fun showLessonCount() {
        val count = store.getLessonCount()
        AlertDialog.Builder(this)
            .setTitle("Сколько уроков в день?")
            .setSingleChoiceItems(
                Array(7) { "${it + 1} уроков" }, count - 1
            ) { dialog, which ->
                store.setLessonCount(which + 1)
                refresh()
                Toast.makeText(
                    this, "Сохранено: ${which + 1} уроков",
                    Toast.LENGTH_SHORT
                ).show()
                dialog.dismiss()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showAddDialog() {
        val existing = store.getLessons(selectedDay)
        if (existing.size >= store.getLessonCount()) {
            Toast.makeText(
                this, "Сначала увеличь количество уроков в настройках",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), 0)
        }

        fun field(hintText: String): EditText {
            val edit = EditText(this).apply {
                hint = hintText
                setSingleLine(true)
                setTextColor(white)
                setHintTextColor(gray)
                textSize = 15f
            }
            form.addView(edit)
            return edit
        }

        val subject = field("Название предмета")
        val room = field("Кабинет")
        val start = field("Начало, например 08:30")
        val end = field("Конец, например 09:10")

        AlertDialog.Builder(this)
            .setTitle("Новый урок")
            .setView(form)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить") { _, _ ->
                val name = subject.text.toString().trim()
                val cabinet = room.text.toString().trim()
                val from = start.text.toString().trim()
                val to = end.text.toString().trim()
                val regex = Regex("^([01][0-9]|2[0-3]):[0-5][0-9]$")

                if (name.isEmpty() || cabinet.isEmpty() ||
                    !regex.matches(from) || !regex.matches(to) || from >= to) {
                    Toast.makeText(this, "Проверь название, кабинет и время",
                        Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                existing.add(Lesson(name, cabinet, from, to))
                store.saveLessons(selectedDay, existing)
                refresh()
            }
            .show()
    }
}
