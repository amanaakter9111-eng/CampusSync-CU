package com.example.util

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import com.example.data.ExamDeadline
import com.example.data.RoutineItem
import java.util.Calendar

object CalendarExporter {

    fun addRoutineToGoogleCalendar(context: Context, item: RoutineItem): Result<Unit> {
        return try {
            val startCal = Calendar.getInstance().apply {
                val mins = item.startTimeMinutes.toInt()
                set(Calendar.HOUR_OF_DAY, mins / 60)
                set(Calendar.MINUTE, mins % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis < System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            val endMillis = startCal.timeInMillis + item.durationMinutes * 60_000L

            val intent = Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startCal.timeInMillis)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
                putExtra(CalendarContract.Events.TITLE, "[CU] ${item.title}")
                putExtra(CalendarContract.Events.EVENT_LOCATION, item.location.ifBlank { "University of Chittagong" })
                putExtra(CalendarContract.Events.DESCRIPTION, "Category: ${item.categoryEnum.label}\n${item.notes}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun addExamToGoogleCalendar(context: Context, exam: ExamDeadline): Result<Unit> {
        return try {
            val startMillis = exam.examDateMillis
            val endMillis = startMillis + 2 * 60 * 60_000L
            val intent = Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
                putExtra(CalendarContract.Events.TITLE, "[CU Exam] ${exam.courseCode}: ${exam.title}")
                putExtra(CalendarContract.Events.EVENT_LOCATION, exam.room.ifBlank { "University of Chittagong" })
                putExtra(CalendarContract.Events.DESCRIPTION, "Syllabus: ${exam.syllabusTopics}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
