package dev.salati

import androidx.room.*
import com.batoulapps.adhan.*
import java.time.*

enum class Salah(val en: String, val ar: String) {
    FAJR("Fajr", "الفجر"),
    DHUHR("Dhuhr", "الظهر"),
    ASR("Asr", "العصر"),
    MAGHRIB("Maghrib", "المغرب"),
    ISHA("Isha", "العشاء"),
}

enum class Place {
    MOSQUE,
    HOME,
    OTHER,
}

enum class Status {
    ON_TIME,
    DELAYED,
    QADA,
}

@Entity(indices = [Index(value = ["day", "prayer"], unique = true)])
data class PrayerRecord(
    val day: Long,
    val prayer: Salah,
    val scheduled: Long,
    val completed: Long,
    val place: Place,
    val status: Status,
    @PrimaryKey val id: String = "$day-$prayer",
    val points: Int = 1,
) {
    init {
        require(points == 1 && id == "$day-$prayer")
    }
}

@Entity(primaryKeys = ["day", "prayer"])
data class PrayerSchedule(val day: Long, val prayer: Salah, val time: Long)

@Entity
data class DailyStatistics(
    @PrimaryKey val day: Long,
    val total: Int,
    val mosque: Int,
    val home: Int,
)

@Entity
data class UserSettings(
    @PrimaryKey val id: Int = 1,
    val method: Int = 0,
    val hanafi: Boolean = false,
    val mask: Int = 31,
    val lead: Int = 0,
    val daily: Boolean = false,
    val sound: String = "",
) {
    fun enabled(p: Salah) = mask and (1 shl p.ordinal) != 0
}

@Entity
data class LocationSettings(
    val city: String,
    val arabic: String,
    val lat: Double,
    val lon: Double,
    val zone: String,
    @PrimaryKey val id: Int = 1,
) {
    fun zoneId(): ZoneId = if (zone.isEmpty()) ZoneId.systemDefault() else ZoneId.of(zone)
}

data class Config(val loc: LocationSettings?, val prefs: UserSettings) {
    fun zone() = loc?.zoneId() ?: ZoneId.systemDefault()

    fun today(now: Long = System.currentTimeMillis()): LocalDate =
        Instant.ofEpochMilli(now).atZone(zone()).toLocalDate()
}
