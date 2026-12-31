package dev.salati

import android.net.Uri
import java.time.*
import kotlinx.coroutines.flow.first
import org.json.*

enum class Action {
    EXPORT,
    BACKUP,
    RESTORE,
}

suspend fun Repository.transfer(uri: Uri, action: Action) {
    val resolver = context.contentResolver
    if (action == Action.RESTORE) {
        val bytes =
            requireNotNull(resolver.openInputStream(uri)).use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    require(output.size() + n <= 32 * 1024 * 1024)
                    output.write(buffer, 0, n)
                }
                output.toByteArray()
            }
        val json = JSONObject(bytes.toString(Charsets.UTF_8))
        require(json.getInt("salati") == 1)
        require(!json.has("location") || json.optJSONObject("location") != null)
        val l =
            json.optJSONObject("location")?.run {
                LocationSettings(
                        getString("city"),
                        getString("ar"),
                        getDouble("lat"),
                        getDouble("lon"),
                        getString("zone"),
                    )
                    .also {
                        require(
                            it.lat in -90.0..90.0 &&
                                it.lon in -180.0..180.0 &&
                                it.city.length <= 100 &&
                                it.arabic.length <= 100
                        )
                        it.zoneId()
                    }
            }
        val p =
            UserSettings(
                method = json.getInt("method"),
                hanafi = json.getBoolean("hanafi"),
                mask = json.getInt("mask"),
                lead = json.getInt("lead"),
                daily = json.getBoolean("daily"),
            )
        require(
            p.method in methods.indices && p.mask in 0..31 && p.lead in listOf(0, 5, 10, 15, 30, 60)
        )
        val d = Display(json.getString("lang"), json.getInt("theme"))
        require(d.lang in listOf("", "ar", "en") && d.theme in 0..2)
        val items = json.getJSONArray("records")
        require(items.length() <= 200000)
        val rows =
            List(items.length()) { i ->
                items.getJSONObject(i).run {
                    PrayerRecord(
                        getLong("day"),
                        Salah.valueOf(getString("prayer")),
                        getLong("scheduled"),
                        getLong("completed"),
                        Place.valueOf(getString("place")),
                        Status.valueOf(getString("status")),
                    )
                }
            }
        require(rows.distinctBy { it.id }.size == rows.size)
        require(
            rows.all {
                it.day in 0..LocalDate.now(ZoneOffset.ofHours(14)).toEpochDay() &&
                    it.scheduled in (it.day - 1) * 86400000L..(it.day + 2) * 86400000L &&
                    it.completed > 0
            }
        )
        restore(Config(l, p), rows, d)
        refresh()
        return
    }
    val (c, rows) = snapshot()
    val d = display.first()
    requireNotNull(resolver.openOutputStream(uri, "wt")).bufferedWriter().use { out ->
        if (action == Action.EXPORT) {
            out.write("date,prayer,scheduled_utc,completed_utc,location,status,points\r\n")
            rows.forEach { r ->
                out.write(
                    listOf(
                            LocalDate.ofEpochDay(r.day),
                            r.prayer,
                            Instant.ofEpochMilli(r.scheduled),
                            Instant.ofEpochMilli(r.completed),
                            r.place,
                            r.status,
                            r.points,
                        )
                        .joinToString(",") + "\r\n"
                )
            }
        } else {
            val data = JSONArray()
            rows.forEach { r ->
                data.put(
                    JSONObject()
                        .put("day", r.day)
                        .put("prayer", r.prayer.name)
                        .put("scheduled", r.scheduled)
                        .put("completed", r.completed)
                        .put("place", r.place.name)
                        .put("status", r.status.name)
                )
            }
            val json =
                with(c.prefs) {
                    JSONObject()
                        .put("salati", 1)
                        .put("method", method)
                        .put("hanafi", hanafi)
                        .put("mask", mask)
                        .put("lead", lead)
                        .put("daily", daily)
                        .put("records", data)
                        .put("lang", d.lang)
                        .put("theme", d.theme)
                }
            c.loc?.run {
                json.put(
                    "location",
                    JSONObject()
                        .put("city", city)
                        .put("ar", arabic)
                        .put("lat", lat)
                        .put("lon", lon)
                        .put("zone", zone),
                )
            }
            out.write(json.toString())
        }
    }
}
