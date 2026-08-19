package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DateOption(
    val dmy: String, // "19/08/2026"
    val iso: String, // "2026-08-19"
    val shortDisplay: String, // "19/08"
    val fullDisplay: String // "19/08/2026 (Today)"
)

object DateUtils {
    private val dmyFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val shortFormat = SimpleDateFormat("dd/MM", Locale.getDefault())

    fun getUpcomingDates(daysCount: Int = 4): List<DateOption> {
        val calendar = Calendar.getInstance()
        val list = mutableListOf<DateOption>()
        val labels = listOf("Today", "Tomorrow", "In 2 days", "In 3 days")

        for (i in 0 until daysCount) {
            val date = calendar.time
            val dmy = dmyFormat.format(date)
            val iso = isoFormat.format(date)
            val shortD = shortFormat.format(date)
            val label = if (i < labels.size) " (${labels[i]})" else ""
            list.add(
                DateOption(
                    dmy = dmy,
                    iso = iso,
                    shortDisplay = shortD,
                    fullDisplay = "$dmy$label"
                )
            )
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }
        return list
    }

    fun dmyToIso(dmy: String): String {
        return try {
            val parts = dmy.split("/")
            if (parts.size == 3) {
                val d = parts[0].padStart(2, '0')
                val m = parts[1].padStart(2, '0')
                val y = parts[2]
                "$y-$m-$d"
            } else dmy
        } catch (_: Exception) {
            dmy
        }
    }
}
