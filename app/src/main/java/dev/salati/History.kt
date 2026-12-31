package dev.salati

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

private val levels =
    listOf(
        Color(0xffe8e9df),
        Color(0xffc4e8d4),
        Color(0xff94d2b4),
        Color(0xff55ab87),
        Color(0xff287656),
        Forest,
    )

@Composable
fun HeatCell(
    day: LocalDate?,
    selected: LocalDate,
    today: LocalDate,
    modifier: Modifier,
    numbered: Boolean = false,
    choose: (LocalDate) -> Unit,
) {
    if (day == null) {
        Spacer(modifier)
        return
    }
    val count = LocalState.current.stats[day.toEpochDay()]?.total ?: 0
    val label = dateText(day) + " · " + num(count) + "/" + num(5)
    val shape = RoundedCornerShape(24)
    val active = day == selected
    Box(
        modifier
            .padding(2.dp)
            .clip(shape)
            .background(if (day > today) colors.onSurface.copy(alpha = .06f) else levels[count])
            .then(if (active) Modifier.border(2.dp, colors.primary, shape) else Modifier)
            .semantics {
                contentDescription = label
                this.selected = active
            }
            .clickable { choose(day) },
        contentAlignment = Alignment.Center,
    ) {
        if (numbered)
            Text(
                num(day.dayOfMonth),
                fontSize = 13.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                color =
                    when {
                        day > today -> colors.onSurfaceVariant
                        count > 3 -> Color.White
                        else -> Forest
                    },
            )
        else if (active)
            Box(Modifier.size(6.dp).background(if (count > 3) Color.White else Forest, CircleShape))
    }
}

@Composable
fun History(today: LocalDate) {
    val state = LocalState.current
    var yearly by rememberSaveable { mutableStateOf(false) }
    var epoch by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    val selected = LocalDate.ofEpochDay(epoch)
    val start = if (yearly) selected.withDayOfYear(1) else selected.withDayOfMonth(1)
    val last = if (yearly) start.plusYears(1) else start.plusMonths(1)
    val first = start.minusDays(start.dayOfWeek.value - 1L)
    val weeks = ((last.toEpochDay() - first.toEpochDay() + 6) / 7).toInt()
    val stats = state.stats[epoch]
    fun shift(by: Long) {
        val d = if (yearly) selected.plusYears(by) else selected.plusMonths(by)
        epoch = minOf(today, d).toEpochDay()
    }
    Page {
        PageTitle(tabNames()[1], Icons.Rounded.CalendarMonth, Sage)
        Choices(listOf(tr("Month", "الشهر"), tr("Year", "السنة")), if (yearly) 1 else 0) {
            yearly = it == 1
        }
        Panel {
            Line {
                IconButton(
                    onClick = { shift(-1) },
                    enabled = start.year > 1970 || !yearly && start.monthValue > 1,
                ) {
                    Icon(
                        if (ar) Icons.Rounded.ChevronRight else Icons.Rounded.ChevronLeft,
                        tr("Previous", "السابق"),
                    )
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Heading(dateText(start, if (yearly) "yyyy" else "MMMM yyyy"))
                }
                IconButton(onClick = { shift(1) }, enabled = last <= today) {
                    Icon(
                        if (ar) Icons.Rounded.ChevronLeft else Icons.Rounded.ChevronRight,
                        tr("Next", "التالي"),
                    )
                }
            }
            if (yearly)
                key(start) {
                    val scroll = rememberScrollState()
                    val cell = 24.dp
                    val density = LocalDensity.current
                    LaunchedEffect(start, density) {
                        val index = (epoch - first.toEpochDay()) / 7
                        scroll.scrollTo(
                            with(density) {
                                (cell * (index.toInt() - 5).coerceAtLeast(0)).roundToPx()
                            }
                        )
                    }
                    Row(Modifier.horizontalScroll(scroll)) {
                        repeat(weeks) { week ->
                            val monday = first.plusWeeks(week.toLong())
                            Column {
                                Box(Modifier.size(cell)) {
                                    val d = monday.plusDays(6)
                                    if (d.dayOfMonth <= 7 && d < last) Caption(num(d.monthValue))
                                }
                                repeat(7) { i ->
                                    HeatCell(
                                        monday.plusDays(i.toLong()).takeIf {
                                            it >= start && it < last
                                        },
                                        selected,
                                        today,
                                        Modifier.size(cell),
                                    ) {
                                        epoch = it.toEpochDay()
                                    }
                                }
                            }
                        }
                    }
                }
            else
                Column {
                    Row {
                        repeat(7) { i ->
                            Text(
                                dateText(first.plusDays(i.toLong()), "EEEEE"),
                                Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    repeat(weeks) { week ->
                        Row {
                            repeat(7) { i ->
                                val d = first.plusDays(week * 7L + i)
                                HeatCell(
                                    d.takeIf { it >= start && it < last },
                                    selected,
                                    today,
                                    Modifier.weight(1f).aspectRatio(1f),
                                    numbered = true,
                                ) {
                                    epoch = it.toEpochDay()
                                }
                            }
                        }
                    }
                }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                levels.forEachIndexed { i, color ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(13.dp).background(color, RoundedCornerShape(4.dp)))
                        Caption(" " + num(i))
                    }
                }
            }
        }
        Heading(dateText(selected))
        if (selected > today) Caption(tr("Upcoming day", "يوم قادم"))
        else {
            Caption(
                num(stats?.total ?: 0) +
                    " / " +
                    num(5) +
                    "   ·   " +
                    placeNames()[0] +
                    " " +
                    num(stats?.mosque ?: 0) +
                    "   ·   " +
                    placeNames()[1] +
                    " " +
                    num(stats?.home ?: 0)
            )
            if (stats == null)
                Caption(
                    tr(
                        "No entries yet. Tap a prayer to add one.",
                        "لا توجد سجلات. اضغط على صلاة لإضافتها.",
                    )
                )
            DayList(selected)
        }
    }
}
