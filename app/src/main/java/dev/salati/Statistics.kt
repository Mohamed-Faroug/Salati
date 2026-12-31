package dev.salati

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import java.time.*

@Composable
fun Metric(value: String, title: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Heading(value, size = 24, color = colors.primary)
        Caption(title)
    }
}

@Composable
fun Distribution(title: String, labels: List<String>, counts: List<Int>) {
    Panel {
        Heading(title)
        labels.forEachIndexed { i, name ->
            Line {
                Text(name, Modifier.weight(1f))
                Text(num(counts[i]))
            }
            LinearProgressIndicator(
                progress = { counts[i].toFloat() / counts.sum().coerceAtLeast(1) },
                modifier = Modifier.fillMaxWidth(),
                color = colors.primary,
                trackColor = colors.secondaryContainer,
            )
        }
    }
}

@Composable
fun ProgressChart(today: LocalDate, m: Metrics) {
    var mode by rememberSaveable { mutableIntStateOf(0) }
    val starts =
        listOf(
            today.minusDays(today.dayOfWeek.value - 1L),
            today.withDayOfMonth(1),
            today.withDayOfYear(1),
        )
    val start = starts[mode]
    val n = listOf(7, today.lengthOfMonth(), 12)[mode]
    var selected by
        rememberSaveable(mode, today) {
            mutableIntStateOf(
                listOf(today.dayOfWeek.value, today.dayOfMonth, today.monthValue)[mode] - 1
            )
        }
    fun date(i: Int) = if (mode == 2) start.plusMonths(i.toLong()) else start.plusDays(i.toLong())
    fun end(d: LocalDate) = if (mode == 2) minOf(d.plusMonths(1).minusDays(1), today) else d
    val chosen = date(selected.coerceIn(0, n - 1))
    Panel {
        Heading(tr("Consistency", "المواظبة"))
        Choices(listOf(tr("Week", "الأسبوع"), tr("Month", "الشهر"), tr("Year", "السنة")), mode) {
            mode = it
        }
        Heading(
            pct(m.percent(start.toEpochDay())) + "  ·  " + tr("to date", "حتى اليوم"),
            size = 19,
        )
        val scroll = rememberScrollState()
        val density = LocalDensity.current
        LaunchedEffect(mode, today, density) {
            val offset = with(density) { 48.dp.roundToPx() } * (selected - 2).coerceAtLeast(0)
            scroll.scrollTo(offset)
        }
        Row(Modifier.horizontalScroll(scroll), verticalAlignment = Alignment.Bottom) {
            repeat(n) { i ->
                val d = date(i)
                val fraction = m.percent(d.toEpochDay(), end(d).toEpochDay()) / 100f
                val label =
                    dateText(d, if (mode == 2) "MMMM" else "d MMM") +
                        " · " +
                        if (d <= today) pct((fraction * 100).toInt()) else tr("Upcoming", "قادم")
                Column(
                    Modifier.width(48.dp)
                        .semantics { contentDescription = label }
                        .clickable(d <= today) { selected = i },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier.height(96.dp)
                            .width(18.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (i == selected) colors.secondaryContainer else colors.background
                            ),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            Modifier.fillMaxWidth()
                                .fillMaxHeight(fraction)
                                .background(
                                    if (i == selected) colors.primary else Color(0xff57997D)
                                )
                        )
                    }
                    Text(
                        num(if (mode == 2) d.monthValue else d.dayOfMonth),
                        fontSize = 13.sp,
                        color = if (i == selected) colors.primary else colors.onSurfaceVariant,
                    )
                }
            }
        }
        val total = m.rows.count { it.day in chosen.toEpochDay()..end(chosen).toEpochDay() }
        Caption(
            dateText(chosen, if (mode == 2) "MMMM" else "EEE d MMM") +
                "  ·  " +
                num(total) +
                " / " +
                num((end(chosen).toEpochDay() - chosen.toEpochDay() + 1) * 5)
        )
    }
}

@Composable
fun Statistics(today: LocalDate) {
    val stateArabic = ar
    val rows = LocalState.current.rows
    val m = remember(rows, today) { Metrics(rows, today.toEpochDay()) }
    val placeCounts = remember(rows) { Place.entries.map { p -> rows.count { it.place == p } } }
    val statusCounts = remember(rows) { Status.entries.map { p -> rows.count { it.status == p } } }
    val counts = remember(rows) { Salah.entries.map { p -> rows.count { it.prayer == p } } }
    Page {
        PageTitle(tabNames()[2], Icons.Rounded.BarChart, Lilac)
        if (rows.isEmpty())
            Caption(
                tr(
                    "Record your first prayer to see your progress.",
                    "سجّل أول صلاة لمتابعة تقدّمك.",
                )
            )
        Panel {
            Line {
                Icon(
                    Icons.Rounded.LocalFireDepartment,
                    null,
                    Modifier.size(32.dp),
                    Color(0xffeb893e),
                )
                Heading(tr("Perfect-day streak", "سلسلة الأيام المكتملة"))
            }
            Line {
                AnimatedContent(m.current, Modifier.weight(1f)) {
                    Metric(num(it), tr("Current", "الحالية"))
                }
                Metric(num(m.best), tr("Personal best", "أفضل سلسلة"), Modifier.weight(1f))
            }
            Caption(
                tr(
                    "Five prayers make a perfect day. An unfinished day breaks the streak at midnight.",
                    "يكتمل اليوم بخمس صلوات. تنقطع السلسلة عند منتصف الليل إن لم يكتمل اليوم.",
                )
            )
            HorizontalDivider()
            Line {
                Metric(num(rows.size), tr("Total prayers", "مجموع الصلوات"), Modifier.weight(1f))
                Metric(num(m.perfect.size), tr("Perfect days", "أيام مكتملة"), Modifier.weight(1f))
            }
            if (rows.isNotEmpty()) {
                Caption(tr("Most consistent", "الأكثر انتظامًا"))
                Text(
                    Salah.entries
                        .filter { counts[it.ordinal] == counts.maxOrNull() }
                        .joinToString(" · ") { if (stateArabic) it.ar else it.en }
                )
            }
        }
        ProgressChart(today, m)
        Distribution(tr("Prayer location", "مكان الصلاة"), placeNames(), placeCounts)
        Distribution(tr("Prayer status", "حالة الصلاة"), statusNames(), statusCounts)
    }
}
