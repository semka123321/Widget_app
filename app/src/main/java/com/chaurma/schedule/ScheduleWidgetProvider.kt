package com.chaurma.schedule

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.util.Calendar
import java.util.Locale

class ScheduleWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        manager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { id -> updateOne(context, manager, id) }
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ScheduleWidgetProvider::class.java))
            if (ids.isNotEmpty()) ScheduleWidgetProvider().onUpdate(context, manager, ids)
        }

        private fun updateOne(context: Context, manager: AppWidgetManager, id: Int) {
            val views = RemoteViews(context.packageName, R.layout.schedule_widget)
            val intent = Intent(context, MainActivity::class.java)
            val pending = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)

            val calendar = Calendar.getInstance()
            val day = when (calendar.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                else -> -1
            }

            if (day == -1) {
                views.setTextViewText(R.id.widget_main_title, "Выходной")
                views.setTextViewText(R.id.widget_main_meta, "Отдыхай! Уроков сегодня нет")
                views.setViewVisibility(R.id.widget_next_block, android.view.View.GONE)
            } else {
                val store = ScheduleStore(context)
                val lessons = store.getLessons(day)
                val now = String.format(
                    Locale.US, "%02d:%02d",
                    calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE)
                )
                val currentIndex = lessons.indexOfFirst { now >= it.start && now < it.end }
                val nextIndex = if (currentIndex >= 0) {
                    (currentIndex + 1 until lessons.size).firstOrNull { lessons[it].start > now }
                } else {
                    lessons.indices.firstOrNull { lessons[it].start > now }
                }

                if (currentIndex >= 0) {
                    val current = lessons[currentIndex]
                    views.setTextViewText(
                        R.id.widget_main_title,
                        current.subject.ifBlank { "Урок ${currentIndex + 1}" }
                    )
                    views.setTextViewText(
                        R.id.widget_main_meta,
                        "Кабинет ${current.room.ifBlank { "—" }}  •  ${current.start}–${current.end}"
                    )
                    views.setTextViewText(R.id.widget_status, "СЕЙЧАС")
                } else if (nextIndex != null) {
                    val beforeFirst = now < lessons.firstOrNull()?.start.orEmpty()
                    views.setTextViewText(R.id.widget_main_title, if (beforeFirst) "До занятий" else "Перемена")
                    views.setTextViewText(R.id.widget_main_meta, "Следующий урок скоро начнётся")
                    views.setTextViewText(R.id.widget_status, if (beforeFirst) "РАСПИСАНИЕ" else "ПЕРЕМЕНА")
                } else {
                    views.setTextViewText(R.id.widget_main_title, "Уроки закончились")
                    views.setTextViewText(R.id.widget_main_meta, "На сегодня всё")
                    views.setTextViewText(R.id.widget_status, "ГОТОВО")
                }

                if (nextIndex != null) {
                    val next = lessons[nextIndex]
                    views.setViewVisibility(R.id.widget_next_block, android.view.View.VISIBLE)
                    views.setTextViewText(
                        R.id.widget_next_title,
                        next.subject.ifBlank { "Урок ${nextIndex + 1}" }
                    )
                    views.setTextViewText(
                        R.id.widget_next_meta,
                        "Каб. ${next.room.ifBlank { "—" }}  •  ${next.start}–${next.end}"
                    )
                } else {
                    views.setViewVisibility(R.id.widget_next_block, android.view.View.GONE)
                }
            }
            manager.updateAppWidget(id, views)
        }
    }
}
