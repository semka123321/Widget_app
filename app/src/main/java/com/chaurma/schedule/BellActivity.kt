package com.chaurma.schedule

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.*

class BellActivity : Activity() {

    private val bg = Color.rgb(9, 9, 13)
    private val card = Color.rgb(25, 24, 34)
    private val purple = Color.rgb(167, 139, 250)
    private val white = Color.WHITE
    private val gray = Color.LTGRAY

    private lateinit var store: ScheduleStore
    private lateinit var list: LinearLayout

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
            text = "Расписание звонков"
            textSize = 27f
            setTextColor(white)
            setPadding(0, dp(10), 0, dp(8))
        })

        root.addView(TextView(this).apply {
            text = "Нажми на урок, чтобы изменить время"
            textSize = 13f
            setTextColor(gray)
            setPadding(0, 0, 0, dp(15))
        })

        val scroll = ScrollView(this)
        list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        scroll.addView(list)

        root.addView(
            scroll,
            LinearLayout.LayoutParams( -1, 0, 1f)
        )

        val back = Button(this).apply {
            text = "Назад"
            setOnClickListener { finish() }
        }
        root.addView(back)

        setContentView(root)
        refresh()
    }

    private fun refresh() {
        list.removeAllViews()

        store.getBellPeriods().forEach { period ->
            val item = TextView(this).apply {
                text = "УРОК ${period.number}\n${period.start}  —  ${period.end}"
                textSize = 17f
                setTextColor(white)
                setPadding(dp(18), dp(17), dp(18), dp(17))
                setBackgroundColor(card)
                setOnClickListener { editPeriod(period) }
            }

            val params = LinearLayout.LayoutParams(-1, -2)
            params.bottomMargin = dp(10)
            list.addView(item, params)
        }


        val reset = Button(this).apply {
            text = "Сбросить время по умолчанию"
            setOnClickListener {
                AlertDialog.Builder(this@BellActivity)
                    .setMessage("Вернуть стандартное расписание звонков?")
                    .setNegativeButton("Отмена", null)
                    .setPositiveButton("Сбросить") { _, _ ->
                        store.saveBellPeriods(
                            listOf(
                                BellPeriod(1, "08:30", "09:10"),
                                BellPeriod(2, "09:20", "10:00"),
                                BellPeriod(3, "10:15", "10:55"),
                                BellPeriod(4, "11:10", "11:50"),
                                BellPeriod(5, "12:10", "12:50"),
                                BellPeriod(6, "13:10", "13:50"),
                                BellPeriod(7, "14:00", "14:40")
                            )
                        )
                        refresh()
                    }
                    .show()
            }
        }

        list.addView(reset)
    }

    private fun editPeriod(period: BellPeriod) {
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), 0)
        }

        fun field(value: String, hintText: String): EditText {
            val edit = EditText(this).apply {
                setText(value)
                hint = hintText
                setSingleLine(true)
                setTextColor(white)
                setHintTextColor(gray)
            }
            form.addView(edit)
            return edit
        }

        val start = field(period.start, "Начало")
        val end = field(period.end, "Конец")

        AlertDialog.Builder(this)
            .setTitle("Урок ${period.number}")
            .setView(form)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить") { _, _ ->
                val from = start.text.toString().trim()
                val to = end.text.toString().trim()

                val regex = Regex("^([01][0-9]|2[0-3]):[0-5][0-9]$")

                if (!regex.matches(from) || !regex.matches(to)) {
                    Toast.makeText(
                        this,
                        "Введи время в формате ЧЧ:ММ",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setPositiveButton
                }

                val periods = store.getBellPeriods()
                val index = periods.indexOfFirst {
                    it.number == period.number
                }

                if (index >= 0) {
                    periods[index] = period.copy(
                        start = from,
                        end = to
                    )
                    store.saveBellPeriods(periods)
                    refresh()
                }
            }
            .show()
    }
}
