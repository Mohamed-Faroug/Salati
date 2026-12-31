package dev.salati

class Metrics(val rows: List<PrayerRecord>, val today: Long) {
    val days = rows.groupBy { it.day }
    val perfect = days.filterValues { it.size == 5 }.keys.filter { it <= today }.sorted()
    val current: Int
    val best: Int

    init {
        var run = 0
        var longest = 0
        var previous = -2L
        for (day in perfect) {
            run = if (previous + 1 == day) run + 1 else 1
            longest = maxOf(longest, run)
            previous = day
        }
        best = longest
        current = if (previous >= today - 1) run else 0
    }

    fun percent(start: Long, end: Long = today): Int {
        if (start > end) return 0
        val count =
            if (end - start <= 366L) {
                (start..end).sumOf { days[it]?.size ?: 0 }
            } else rows.count { it.day in start..end }
        return (count * 20L / (end - start + 1)).toInt()
    }
}
