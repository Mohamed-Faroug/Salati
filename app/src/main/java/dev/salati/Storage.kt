package dev.salati

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.*
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.*
import kotlinx.coroutines.flow.*

@Dao
interface Queries {
    @Query("SELECT * FROM PrayerRecord ORDER BY day DESC,scheduled")
    suspend fun exportRows(): List<PrayerRecord>

    @Query("SELECT * FROM PrayerRecord ORDER BY day DESC,scheduled")
    fun records(): Flow<List<PrayerRecord>>

    @Query("SELECT * FROM UserSettings LIMIT 1") suspend fun settings(): UserSettings?

    @Query("SELECT * FROM LocationSettings LIMIT 1") suspend fun location(): LocationSettings?

    @Query("SELECT * FROM PrayerSchedule ORDER BY time")
    suspend fun schedule(): List<PrayerSchedule>

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(row: PrayerRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(row: UserSettings)

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(row: LocationSettings)

    @Insert suspend fun insert(rows: List<PrayerSchedule>)

    @Delete suspend fun remove(row: PrayerRecord)

    @Query("DELETE FROM PrayerSchedule") suspend fun clearSchedule()

    @Query("DELETE FROM LocationSettings") suspend fun clearLocation()

    @Query("DELETE FROM PrayerRecord") suspend fun clearRecords()

    @Query("DELETE FROM DailyStatistics") suspend fun clearStats()

    @Query("DELETE FROM DailyStatistics WHERE day=:day") suspend fun invalidate(day: Long)

    @Query(
        """INSERT OR REPLACE INTO DailyStatistics(day,total,mosque,home)
        SELECT day, count(*), sum(place='MOSQUE'), sum(place='HOME') FROM PrayerRecord
        WHERE :target IS NULL OR day=:target GROUP BY day"""
    )
    suspend fun aggregate(target: Long?)

    @Query("SELECT * FROM DailyStatistics") fun stats(): Flow<List<DailyStatistics>>
}

@Database(
    entities =
        [
            PrayerRecord::class,
            PrayerSchedule::class,
            DailyStatistics::class,
            UserSettings::class,
            LocationSettings::class,
        ],
    version = 2,
)
abstract class SalatiDb : RoomDatabase() {
    abstract fun queries(): Queries

    companion object {
        val migration =
            object : Migration(1, 2) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS DailyStatistics(day INTEGER NOT NULL PRIMARY KEY,total INTEGER NOT NULL,mosque INTEGER NOT NULL,home INTEGER NOT NULL)"
                    )
                    db.execSQL(
                        """INSERT OR REPLACE INTO DailyStatistics SELECT day,count(*),sum(place='MOSQUE'),sum(place='HOME') FROM PrayerRecord GROUP BY day"""
                    )
                }
            }
    }
}

private val Context.store by preferencesDataStore("display")

data class Display(val lang: String = "", val theme: Int = 0) {
    val ar
        get() = lang == "ar" || (lang.isEmpty() && java.util.Locale.getDefault().language == "ar")
}

@Singleton
class Repository @Inject constructor(@ApplicationContext val context: Context) {
    private val db =
        Room.databaseBuilder(context, SalatiDb::class.java, "salati.db")
            .addMigrations(SalatiDb.migration)
            .build()
    private val dao = db.queries()
    private val language = stringPreferencesKey("language")
    private val mode = intPreferencesKey("theme")
    val display = context.store.data.map { Display(it[language].orEmpty(), it[mode] ?: 0) }

    suspend fun appearance(d: Display) {
        context.store.edit {
            it[language] = d.lang
            it[mode] = d.theme
        }
    }

    val records = dao.records()

    suspend fun snapshot() = db.withTransaction { read() to dao.exportRows() }

    val stats = dao.stats().map { list -> list.associateBy { it.day } }

    suspend fun read() =
        db.withTransaction { Config(dao.location(), dao.settings() ?: UserSettings()) }

    val config =
        db.invalidationTracker.createFlow("UserSettings", "LocationSettings").map { read() }

    suspend fun update(transform: (Config) -> Config) =
        db.withTransaction {
            val new = transform(read())
            dao.put(new.prefs)
            new.loc?.let { dao.put(it) }
            dao.clearSchedule()
        }

    suspend fun record(row: PrayerRecord, delete: Boolean) =
        db.withTransaction {
            if (delete) dao.remove(row) else dao.put(row)
            dao.invalidate(row.day)
            dao.aggregate(row.day)
        }

    suspend fun rebuild() =
        db.withTransaction {
            val c = read()
            val date = c.today()
            val times = (-1L..3L).flatMap { c.times(date.plusDays(it)) }.sortedBy { it.time }
            if (dao.schedule() != times) {
                dao.clearSchedule()
                dao.insert(times)
            }
            c to times
        }

    suspend fun restore(c: Config, rows: List<PrayerRecord>, d: Display) {
        db.withTransaction {
            dao.clearRecords()
            dao.clearStats()
            dao.clearLocation()
            update { c }
            rows.forEach { dao.put(it) }
            dao.aggregate(null)
        }
        appearance(d)
    }
}
