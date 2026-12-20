package com.example.util

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import java.util.Calendar

data class MeetupTimeSlot(
    val id: String,
    val label: String,
    val startMillis: Long,
    val endMillis: Long
)

/**
 * Zero-permission meetup scheduling helper using Android's standard Calendar ACTION_INSERT intent
 * and concise Safe-Meetup check-in message templates.
 */
object MeetupScheduleHelper {
    private const val DEFAULT_DURATION_MILLIS = 30L * 60_000L // 30 minutes

    fun suggestedSlots(nowMillis: Long = System.currentTimeMillis()): List<MeetupTimeSlot> {
        val slots = mutableListOf<MeetupTimeSlot>()

        val todayPlus2 = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.HOUR_OF_DAY, 2)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        slots += MeetupTimeSlot(
            id = "today_2h",
            label = "In ~2h",
            startMillis = todayPlus2.timeInMillis,
            endMillis = todayPlus2.timeInMillis + DEFAULT_DURATION_MILLIS
        )

        val tomorrowMorning = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        slots += MeetupTimeSlot(
            id = "tomorrow_10",
            label = "Tomorrow 10am",
            startMillis = tomorrowMorning.timeInMillis,
            endMillis = tomorrowMorning.timeInMillis + DEFAULT_DURATION_MILLIS
        )

        val tomorrowAfternoon = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 14)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        slots += MeetupTimeSlot(
            id = "tomorrow_14",
            label = "Tomorrow 2pm",
            startMillis = tomorrowAfternoon.timeInMillis,
            endMillis = tomorrowAfternoon.timeInMillis + DEFAULT_DURATION_MILLIS
        )

        val nextSat = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            val currentDow = get(Calendar.DAY_OF_WEEK)
            val daysUntilSat = ((Calendar.SATURDAY - currentDow + 7) % 7).let { if (it == 0) 7 else it }
            add(Calendar.DAY_OF_YEAR, daysUntilSat)
            set(Calendar.HOUR_OF_DAY, 11)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        slots += MeetupTimeSlot(
            id = "sat_11",
            label = "Sat 11am",
            startMillis = nextSat.timeInMillis,
            endMillis = nextSat.timeInMillis + DEFAULT_DURATION_MILLIS
        )
        return slots
    }

    fun checkInMessage(kind: CheckInKind, safeZoneName: String): String {
        val place = safeZoneName.trim().ifBlank { "the Safe Zone" }
        return when (kind) {
            CheckInKind.PROPOSED -> "Meetup proposed at $place — let me know if this time works!"
            CheckInKind.ON_MY_WAY -> "On my way to $place for our Safe-Meetup handover."
            CheckInKind.ARRIVED -> "I've arrived at $place for our Safe-Meetup handover."
        }
    }

    enum class CheckInKind { PROPOSED, ON_MY_WAY, ARRIVED }

    fun openAddToCalendar(
        context: Context,
        listingTitle: String,
        safeZoneName: String,
        slot: MeetupTimeSlot
    ): Boolean {
        val title = "LocalTrust Pickup: ${listingTitle.trim().take(80)}"
        val location = safeZoneName.trim().ifBlank { "Public Safe-Meetup Zone" }.take(120)
        val intent = Intent(Intent.ACTION_INSERT)
            .setData(CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE, title)
            .putExtra(CalendarContract.Events.EVENT_LOCATION, location)
            .putExtra(
                CalendarContract.Events.DESCRIPTION,
                "Safe-Meetup pay-on-pickup handover. Inspect the item in person before sharing your 4-digit PIN."
            )
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, slot.startMillis)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, slot.endMillis)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
