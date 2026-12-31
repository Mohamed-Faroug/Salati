package dev.salati

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.*
import java.time.*

@Composable
fun notificationAccess(): Boolean {
    val ctx = LocalContext.current
    var granted by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        granted = NotificationManagerCompat.from(ctx).areNotificationsEnabled()
        onPauseOrDispose {}
    }
    return granted
}

@Composable
fun Home(today: LocalDate, now: Long, settings: () -> Unit) {
    val state = LocalState.current
    val c = state.config
    val location = c.loc ?: return
    val count = state.stats[today.toEpochDay()]?.total ?: 0
    val times =
        remember(c, today) {
            (-1L..2L).flatMap { c.times(today.plusDays(it)) }.sortedBy { it.time }
        }
    val next = times.firstOrNull { it.time > now }
    val prev = times.lastOrNull { it.time <= now }
    val enabled = notificationAccess()
    Page {
        Line {
            Mascot(56.dp)
            Column(Modifier.weight(1f)) {
                Heading(tr("Salati", "صلاتي"), size = 32)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.LocationOn,
                        null,
                        Modifier.size(16.dp),
                        tint = colors.primary,
                    )
                    Caption(
                        tr(location.city, location.arabic) + "  ·  " + dateText(today, "d MMM yyyy")
                    )
                }
            }
            FilledTonalIconButton(onClick = settings) {
                Icon(Icons.Rounded.Settings, tabNames()[3])
            }
        }
        val language = locale.language
        val lunar =
            remember(today, language) {
                val fmt =
                    android.icu.text.SimpleDateFormat(
                        "d MMMM y",
                        java.util.Locale.forLanguageTag(language + "-u-ca-islamic-umalqura"),
                    )
                fmt.format(
                    java.util.Date.from(
                        today.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant()
                    )
                )
            }
        Line {
            Column(Modifier.weight(1f)) {
                Heading(tr("Assalamu alaikum", "السلام عليكم"), size = 19)
                Caption(lunar + tr(" AH", " هـ"))
            }
        }
        if (next != null)
            BrandPanel(Forest) {
                val on = enabled && c.prefs.enabled(next.prayer)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Icon(
                        if (on) Icons.Rounded.Notifications else Icons.Rounded.NotificationsOff,
                        if (on) tr("Alerts on", "التنبيهات مفعلة")
                        else tr("Alerts off", "التنبيهات متوقفة"),
                        Modifier.size(17.dp),
                        Mint,
                    )
                    Caption(tr("Next prayer", "الصلاة القادمة"), color = Mint)
                }
                Line {
                    Heading(tr(next.prayer.en, next.prayer.ar), Modifier.weight(1f), 30)
                    Text(time(next.time), fontSize = 21.sp, fontWeight = FontWeight.Medium)
                }
                val sec = (next.time - now + 999) / 1000
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Caption(tr("Starts in", "متبقٍّ"), color = Cream)
                    Text(
                        String.format(
                            locale,
                            "%02d:%02d:%02d",
                            sec / 3600,
                            sec / 60 % 60,
                            sec % 60,
                        ),
                        fontSize = 20.sp,
                        fontFamily = if (ar) arabicBody else FontFamily.Monospace,
                        style = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                        color = Peach,
                    )
                }
                Spacer(Modifier.height(6.dp))
                if (prev != null)
                    LinearProgressIndicator(
                        progress = {
                            ((now - prev.time).toFloat() / (next.time - prev.time)).coerceIn(0f, 1f)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        color = Peach,
                        trackColor = Color.White.copy(alpha = .22f),
                    )
            }
        else
            Caption(tr("Times unavailable at this latitude", "المواقيت غير متاحة عند خط العرض هذا"))
        Line(Modifier.padding(vertical = 3.dp)) {
            Box(contentAlignment = Alignment.Center) {
                val fraction by animateFloatAsState(count / 5f)
                CircularProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.size(56.dp),
                    strokeWidth = 5.dp,
                    trackColor = colors.secondaryContainer,
                )
                Text(pct(count * 20), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Column(Modifier.weight(1f)) {
                Heading(tr("Today’s prayers", "صلوات اليوم"), size = 20)
                Caption(num(count) + tr(" of 5 prayers", " من ٥ صلوات"))
            }
            Text(
                num(count) + tr(" pts", " نقاط"),
                Modifier.clip(CircleShape)
                    .background(Lilac)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                color = Ink,
                fontWeight = FontWeight.Bold,
            )
        }
        DayList(today)
        if (!enabled) EnableAlerts()
    }
}
