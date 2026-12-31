package dev.salati

import java.time.*
import org.junit.Assert.*
import org.junit.Test

class DomainTest {
    private fun day(day: Long) =
        Salah.entries.map { PrayerRecord(day, it, 100, 200, Place.MOSQUE, Status.QADA) }

    private val cairo =
        Config(LocationSettings("Cairo", "القاهرة", 30.044, 31.236, "Africa/Cairo"), UserSettings())

    @Test
    fun editCannotChangeScore() {
        val r = day(1).first()
        val updated = r.copy(place = Place.HOME, status = Status.ON_TIME)
        assertEquals(r.id, updated.id)
        assertEquals(1, updated.points)
        assertThrows(IllegalArgumentException::class.java) { updated.copy(points = 2) }
    }

    @Test
    fun incompleteTodayKeepsYesterday() {
        val m = Metrics(day(1) + day(2) + day(3).take(2), 3)
        assertEquals(2, m.best)
        assertEquals(2, m.current)
        assertEquals(80, m.percent(1))
        assertEquals(0, Metrics(m.rows, 4).current)
    }

    @Test
    fun historicalRemovalRecomputesStreak() {
        val m = Metrics(day(1) + day(2).drop(1) + day(3), 3)
        assertEquals(1, m.current)
        assertEquals(1, m.best)
        assertEquals(2, m.perfect.size)
    }

    @Test
    fun empty() {
        val m = Metrics(emptyList(), 100)
        assertEquals(0, m.current)
        assertEquals(0, m.percent(94))
        assertEquals(0, m.best)
    }

    @Test
    fun scheduleAndHanafi() {
        val d = LocalDate.of(2026, 4, 24)
        val times = cairo.times(d)
        assertEquals(5, times.size)
        assertTrue(times.zipWithNext().all { it.first.time < it.second.time })
        assertTrue(times.all { cairo.today(it.time) == d })
        assertTrue(cairo.copy(prefs = UserSettings(hanafi = true)).times(d)[2].time > times[2].time)
    }

    @Test
    fun remindersRespectMaskAndLead() {
        val c = cairo.copy(prefs = UserSettings(mask = 1, lead = 15, daily = true))
        val times = c.times(LocalDate.of(2026, 12, 31))
        val alarms = events(c, times)
        assertEquals(3, alarms.size)
        assertEquals(times.first().time - 900000, alarms.single { it.kind == 5 }.time)
        assertEquals(
            21,
            Instant.ofEpochMilli(alarms.single { it.kind == 10 }.time).atZone(c.zone()).hour,
        )
    }

    @Test
    fun dailyReminderDoesNotRequireFajr() {
        val c = cairo.copy(prefs = UserSettings(mask = 0, daily = true))
        val d = LocalDate.of(2026, 5, 1)
        val alarms = events(c, c.times(d).drop(1))
        assertEquals(10, alarms.single().kind)
        assertEquals(
            d.atTime(21, 0),
            Instant.ofEpochMilli(alarms.single().time).atZone(c.zone()).toLocalDateTime(),
        )
    }

    @Test
    fun fiveDayWindowHasNoAlarmCollisions() {
        val c = cairo.copy(prefs = UserSettings(daily = true, lead = 30))
        val times = (0L..4L).flatMap { c.times(LocalDate.of(2026, 12, 30).plusDays(it)) }
        assertEquals((0..54).toSet(), events(c, times).map { it.key }.toSet())
    }

    @Test
    fun consistencyIncludesMissingDaysAndExcludesFutureDates() {
        val m = Metrics(day(1) + day(3) + day(5), 4)
        assertEquals(50, m.percent(1))
        assertEquals(0, m.percent(5))
        assertEquals(2, m.perfect.size)
    }

    @Test
    fun locationDeterminesCalendarBoundary() {
        val instant = Instant.parse("2026-12-31T23:00:00Z").toEpochMilli()
        assertEquals(LocalDate.of(2027, 1, 1), cairo.today(instant))
        assertTrue(Config(null, UserSettings()).times(cairo.today(instant)).isEmpty())
    }
}
