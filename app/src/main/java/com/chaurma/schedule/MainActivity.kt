package com.chaurma.schedule

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import android.os.Bundle
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {
    private lateinit var store: ScheduleStore
    private lateinit var dayBar: LinearLayout
    private lateinit var lessonList: LinearLayout
    private var selectedDay = 0
    private val days = arrayOf("ПН", "ВТ", "СР", "ЧТ", "ПТ")

    private val bg get() = when (store.getTheme()) {
        "light" -> Color.rgb(244, 242, 250)
        "dark" -> Color.rgb(16, 16, 24)
        else -> Color.rgb(5, 5, 8)
    }
    private val card get() = when (store.getTheme()) {
        "light" -> Color.WHITE
        "dark" -> Color.rgb(37, 36, 49)
        else -> Color.rgb(22, 21, 30)
    }
    private val purple get() = if (store.getTheme() == "light") Color.rgb(112, 82, 200) else Color.rgb(167, 139, 250)
    private val white get() = if (store.getTheme() == "light") Color.rgb(30, 28, 40) else Color.WHITE
    private val gray get() = if (store.getTheme() == "light") Color.rgb(110, 106, 125) else Color.LTGRAY

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun rounded(color: Int, radius: Int = 20) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }
    private fun label(value: String, size: Float, color: Int) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
    }
    private fun action(value: String, color: Int, onClick: () -> Unit) = TextView(this).apply {
        text = value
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

    override fun onResume() {
        super.onResume()
        if (::store.isInitialized && ::lessonList.isInitialized) refresh()
        if (::store.isInitialized) ScheduleWidgetProvider.updateAll(this)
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
        val heading = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        heading.addView(label("SCHEDULE", 12f, purple))
        heading.addView(label("Моё расписание", 27f, white).apply {
            setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(5), 0, dp(12))
        })
        top.addView(heading, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(action("⚙", purple) { showSettings() }, LinearLayout.LayoutParams(dp(52), dp(48)))
        root.addView(top)

        root.addView(label("УЧЕБНАЯ НЕДЕЛЯ", 12f, gray).apply {
            setPadding(0, dp(10), 0, dp(8))
        })
        dayBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        root.addView(dayBar)

        root.addView(action("+ Заполнить следующий урок", purple) { editFirstEmpty() },
            LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(12)
                bottomMargin = dp(8)
            })
        root.addView(action("Настроить расписание звонков", card) {
            startActivity(Intent(this, BellActivity::class.java))
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })

        root.addView(action("Загрузить фото расписания", card) {
            chooseSchedulePhoto()
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })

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

    private val photoRequestCode = 7301

    private fun chooseSchedulePhoto() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
        }
        startActivityForResult(intent, photoRequestCode)
    }

    @Deprecated("Используется для совместимости с текущей Activity")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != photoRequestCode || resultCode != RESULT_OK) return
        val uri: Uri = data?.data ?: return
        recognizeSchedulePhoto(uri)
    }

    private fun recognizeSchedulePhoto(uri: Uri) {
        Toast.makeText(this, "Распознаю расписание...", Toast.LENGTH_SHORT).show()

        try {
            val image = InputImage.fromFilePath(this, uri)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

            recognizer.process(image)
                .addOnSuccessListener { result ->
                    recognizer.close()
                    val recognized = result.text.trim()

                    if (recognized.isBlank()) {
                        Toast.makeText(this, "Не удалось распознать текст. Попробуй другое фото.", Toast.LENGTH_LONG).show()
                    } else {
                        AlertDialog.Builder(this)
                            .setTitle("Распознанный текст")
                            .setMessage(recognized)
                            .setPositiveButton("Понятно", null)
                            .setNeutralButton("Скопировать") { _, _ ->
                                val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                clipboard.setPrimaryClip(
                                    android.content.ClipData.newPlainText("Расписание", recognized)
                                )
                                Toast.makeText(this, "Текст скопирован", Toast.LENGTH_SHORT).show()
                            }
                            .show()
                    }
                }
                .addOnFailureListener { error ->
                    recognizer.close()
                    Toast.makeText(
                        this,
                        "Ошибка распознавания: ${error.localizedMessage ?: "неизвестная ошибка"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
        } catch (error: Exception) {
            Toast.makeText(
                this,
                "Не удалось открыть фото: ${error.localizedMessage ?: "ошибка"}",
                Toast.LENGTH_LONG
            ).show()
        }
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

        val bells = store.getBellPeriods()
        val lessons = store.getLessons(selectedDay)
        lessons.forEachIndexed { index, lesson ->
            val filled = lesson.subject.isNotBlank()
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16), dp(15), dp(12), dp(15))
                background = rounded(card, 20)
                setOnClickListener { editLesson(index) }
            }

            val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            info.addView(label("УРОК ${index + 1}  •  ${bells.getOrNull(index)?.start ?: lesson.start}–${bells.getOrNull(index)?.end ?: lesson.end}", 11f, purple))
            info.addView(label(
                if (filled) lesson.subject else "Нажми, чтобы вписать предмет",
                17f, if (filled) white else gray
            ).apply {
                setTypeface(null, Typeface.BOLD)
                setPadding(0, dp(7), 0, 0)
            })
            info.addView(label(
                if (lesson.room.isNotBlank()) "Кабинет ${lesson.room}" else "Кабинет не указан",
                12f, gray
            ).apply { setPadding(0, dp(5), 0, 0) })

            item.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
            item.addView(TextView(this).apply {
                text = if (filled) "✎" else "+"
                textSize = 22f
                gravity = Gravity.CENTER
                setTextColor(purple)
                setPadding(dp(12), dp(8), dp(8), dp(8))
                setOnClickListener { editLesson(index) }
            })
            lessonList.addView(item, LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(10)
            })
        }

        lessonList.addView(label(
            "Заполнено: ${lessons.count { it.subject.isNotBlank() }} из ${store.getLessonCount()}",
            12f, gray
        ).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(8))
        })
    }

    private fun editFirstEmpty() {
        val lessons = store.getLessons(selectedDay)
        val index = lessons.indexOfFirst { it.subject.isBlank() }
        if (index < 0) {
            Toast.makeText(this, "Все уроки уже заполнены", Toast.LENGTH_SHORT).show()
        } else editLesson(index)
    }

    private fun editLesson(index: Int) {
        val lesson = store.getLessons(selectedDay).getOrNull(index) ?: return
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
        }

        fun field(hintText: String, value: String): EditText {
            val edit = EditText(this).apply {
                hint = hintText
                setText(value)
                setSingleLine(true)
                setTextColor(white)
                setHintTextColor(gray)
                textSize = 15f
            }
            form.addView(edit)
            return edit
        }

        val subject = field("Название предмета", lesson.subject)
        val room = field("Номер кабинета", lesson.room)
        val bell = store.getBellPeriods().getOrNull(index)
        form.addView(label(
            "Время по звонкам: ${bell?.start ?: lesson.start} – ${bell?.end ?: lesson.end}",
            13f, purple
        ).apply { setPadding(0, dp(12), 0, dp(5)) })

        val dialog = AlertDialog.Builder(this)
            .setTitle("Урок ${index + 1}")
            .setView(form)
            .setNegativeButton("Отмена", null)
            .setNeutralButton("Очистить") { _, _ ->
                store.saveLesson(selectedDay, index, "", "")
                refresh()
            }
            .setPositiveButton("Сохранить", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = subject.text.toString().trim()
                val cabinet = room.text.toString().trim()
                if (name.isEmpty() || cabinet.isEmpty()) {
                    Toast.makeText(this, "Впиши предмет и кабинет", Toast.LENGTH_SHORT).show()
                } else {
                    store.saveLesson(selectedDay, index, name, cabinet)
                    refresh()
                    dialog.dismiss()
                }
            }
        }
        dialog.show()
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
            .setNeutralButton("Количество уроков") { _, _ -> showLessonCount() }
            .show()
    }

    private fun showLessonCount() {
        val count = store.getLessonCount()
        AlertDialog.Builder(this)
            .setTitle("Сколько уроков в день?")
            .setSingleChoiceItems(Array(7) { "${it + 1} уроков" }, count - 1) { dialog, which ->
                store.setLessonCount(which + 1)
                refresh()
                Toast.makeText(this, "Сохранено: ${which + 1} уроков", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
}
