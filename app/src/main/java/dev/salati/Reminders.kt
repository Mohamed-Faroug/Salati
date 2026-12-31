package dev.salati

import android.app.*
import android.content.*
import android.media.AudioAttributes
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import androidx.work.*
import dagger.hilt.android.HiltAndroidApp
import java.time.*
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@HiltAndroidApp
class Salati : Application() {
    @Inject lateinit var repository: Repository
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        WorkManager.getInstance(this)
            .enqueueUniquePeriodicWork(
                "schedule",
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<DailyWorker>(12, TimeUnit.HOURS).build(),
            )
    }
}

class DailyWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result =
        try {
            (applicationContext as Salati).repository.refresh()
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.retry()
        }
}

fun Context.exact() =
    Build.VERSION.SDK_INT < 31 ||
        getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

private val lock = Mutex()
private const val FIRE = "dev.salati.REMINDER"

suspend fun Repository.refresh(fired: Intent? = null) =
    lock.withLock {
        val (c, times) = rebuild()
        val list = events(c, times)
        val now = System.currentTimeMillis()
        if (fired?.action == FIRE) {
            list
                .firstOrNull {
                    it.key == fired.getIntExtra("key", -1) &&
                        it.time == fired.getLongExtra("time", 0) &&
                        now - it.time in 0..900000L
                }
                ?.let {
                    if (it.kind !in 5..9 || now - it.time < c.prefs.lead * 60000L)
                        context.notifyEvent(it, c.prefs, display.first().ar)
                }
        }
        val manager = context.getSystemService(AlarmManager::class.java)
        val canUseExact = context.exact()
        val upcoming = list.filter { it.time > now }.associateBy { it.key }
        for (key in 0..54) {
            val event = upcoming[key]
            val intent =
                Intent(context, ReminderReceiver::class.java)
                    .setAction(FIRE)
                    .putExtra("key", key)
                    .putExtra("time", event?.time ?: 0L)
            val flags =
                if (event == null) PendingIntent.FLAG_NO_CREATE
                else PendingIntent.FLAG_UPDATE_CURRENT
            val pending =
                PendingIntent.getBroadcast(
                    context,
                    key,
                    intent,
                    flags or PendingIntent.FLAG_IMMUTABLE,
                ) ?: continue
            if (event == null) {
                manager.cancel(pending)
                continue
            }
            try {
                if (canUseExact) {
                    manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, event.time, pending)
                    continue
                }
            } catch (_: SecurityException) {
                /* Access can change between the check and the call. */
            }
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, event.time, pending)
        }
    }

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            FIRE,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> Unit
            else -> return
        }
        val pending = goAsync()
        val app = context.applicationContext as Salati
        app.scope.launch {
            try {
                app.repository.refresh(intent)
            } catch (_: Exception) {
                WorkManager.getInstance(app)
                    .enqueue(OneTimeWorkRequestBuilder<DailyWorker>().build())
            } finally {
                pending.finish()
            }
        }
    }
}

@Suppress("MissingPermission")
private fun Context.notifyEvent(event: Event, p: UserSettings, ar: Boolean) {
    val manager = NotificationManagerCompat.from(this)
    if (!manager.areNotificationsEnabled()) return
    val sound = p.sound.takeIf { event.kind < 5 && it.isNotEmpty() }
    val id = sound?.let { "adhan_" + it.hashCode() } ?: "reminders"
    val label = if (ar) "تذكيرات الصلاة" else "Prayer reminders"
    val channel =
        NotificationChannel(
            id,
            if (sound == null) label else if (ar) "الأذان" else "Adhan",
            NotificationManager.IMPORTANCE_HIGH,
        )
    if (sound != null)
        channel.setSound(
            (sound).toUri(),
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build(),
        )
    manager.createNotificationChannel(channel)
    val prayer = Salah.entries[event.kind % 5]
    val title =
        when {
            event.kind == 10 -> if (ar) "راجع صلوات اليوم" else "Review today’s prayers"
            event.kind >= 5 ->
                if (ar)
                    "بقيت ${String.format(java.util.Locale.forLanguageTag("ar"),"%d",p.lead)} دقيقة على ${prayer.ar}"
                else "${prayer.en} in ${p.lead} min"
            ar -> "حان وقت صلاة ${prayer.ar}"
            else -> "Time for ${prayer.en}"
        }
    val open =
        PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
    val note =
        NotificationCompat.Builder(this, id)
            .setSmallIcon(R.drawable.moon)
            .setContentTitle(title)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
    try {
        manager.notify(event.key, note)
    } catch (_: SecurityException) {}
}
