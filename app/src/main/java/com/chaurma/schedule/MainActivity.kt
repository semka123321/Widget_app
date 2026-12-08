package com.chaurma.schedule

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.content.Intent
import android.graphics.Color
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {

    private val bg = Color.rgb(9, 9, 13)
    private val card = Color.rgb(25, 24, 34)
    private val purple = Color.rgb(167, 139, 250)
    private val white = Color.WHITE
    private val gray = Color.LTGRAY

    private val days = arrayOf("ПН", "ВТ", "СР", "ЧТ", "ПТ")
    private var selectedDay = 0

    private lateinit var store: ScheduleStore
    private lateinit var dayBar: LinearLayout
    private lateinit var lessonList: LinearLayout

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        store = ScheduleStore(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(30), dp(20), dp(15))
            setBackgroundColor(bg)
        }

        root.addView(TextView(this).apply {
            text = "SCHEDULE"
            textSize = 14f
            setTextColor(purple)
        })

        root.addView(TextView(this).apply {
            text = "Моё расписание"
            textSize = 29f
            setTextColor(white)
            setPadding(0, dp(8), 0, dp(20))
        })

        root.addView(TextView(this).apply {
            text = "УЧЕБНАЯ НЕДЕЛЯ"
            textSize = 12f
            setTextColor(gray)
        })

        dayBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(12), 0, dp(16))
        }
        root.addView(dayBar)

        val addButton = Button(this).apply {
            text = "+ Добавить урок"
            setTextColor(white)
            setBackgroundColor(Color.rgb(105, 75, 180))
            setOnClickListener { showAddDialog() }
        }
        root.addView(addButton)

        val bellButton = Button(this).apply {
            text = "Настроить расписание звонков"
            setTextColor(white)
            setBackgroundColor(card)
            setOnClickListener {
                startActivity(Intent(this@MainActivity, BellActivity::class.java))
            }
        }
        root.addView(bellButton)

        val scroll = ScrollView(this)
        lessonList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(15), 0, dp(15))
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
            val button = TextView(this).apply {
                text = day
                textSize = 13f
                gravity = Gravity.CENTER
                setTextColor(white)
                setPadding(dp(12), dp(12), dp(12), dp(12))
                setBackgroundColor(if (selectedDay == index) purple else card)
                setOnClickListener {
                    selectedDay = index
                    refresh()
                }
            }

            val params = LinearLayout.LayoutParams(0, dp(45), 1f)
            params.setMargins(dp(2), 0, dp(2), 0)
            dayBar.addView(button, params)
        }

        val lessons = store.getLessons(selectedDay).sortedBy { it.start }

        if (lessons.isEmpty()) {
            lessonList.addView(TextView(this).apply {
                text = "На этот день уроков пока нет"
                textSize = 15f
                setTextColor(gray)
                gravity = Gravity.CENTER
                setPadding(0, dp(40), 0, dp(40))
            })
        }

        lessons.forEachIndexed { index, lesson ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(15), dp(14), dp(10), dp(14))
                setBackgroundColor(card)
            }

            val info = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
            }

            info.addView(TextView(this).apply {
                text = lesson.subject
                textSize = 17f
                setTextColor(white)
            })

            info.addView(TextView(this).apply {
                text = "${lesson.start} – ${lesson.end}  •  Каб. ${lesson.room}"
                textSize = 12f
                setTextColor(gray)
                setPadding(0, dp(6), 0, 0)
            })

            item.addView(info, LinearLayout.LayoutParams(0, -2, 1f))

            item.addView(TextView(this).apply {
                text = "✕"
                textSize = 20f
                setTextColor(Color.rgb(255, 110, 110))
                setPadding(dp(12), dp(8), dp(8), dp(8))
                setOnClickListener {
                    val updated = store.getLessons(selectedDay)
                    updated.removeAt(index)
                    store.saveLessons(selectedDay, updated)
                    refresh()
                }
            })

            val params = LinearLayout.LayoutParams(-1, -2)
            params.bottomMargin = dp(9)
            lessonList.addView(item, params)
        }
    }

    private fun showAddDialog() {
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
        val end = field("Конец, например 09:15")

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
                    !regex.matches(from) || !regex.matches(to) ||
                    from >= to) {
                    Toast.makeText(
                        this, "Проверь название, кабинет и время",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setPositiveButton
                }

                val lessons = store.getLessons(selectedDay)
                lessons.add(Lesson(name, cabinet, from, to))
                store.saveLessons(selectedDay, lessons)
                refresh()
            }
            .show()
    }
}
