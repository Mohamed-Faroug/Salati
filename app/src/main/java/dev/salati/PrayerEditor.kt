package dev.salati

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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
fun placeNames() = listOf(tr("Mosque", "المسجد"), tr("Home", "المنزل"), tr("Other", "مكان آخر"))

@Composable
fun statusNames() = listOf(tr("On time", "في الوقت"), tr("Delayed", "متأخرة"), tr("Qada", "قضاء"))

@Composable
fun DayList(day: LocalDate) {
    val s = LocalState.current
    val times = remember(day, s.config) { s.config.times(day) }
    val records = remember(s.rows, day) { s.rows.filter { it.day == day.toEpochDay() } }
    var edit by rememberSaveable(day.toEpochDay()) { mutableStateOf<Salah?>(null) }
    val icons =
        listOf(
            Icons.Rounded.WbTwilight,
            Icons.Rounded.WbSunny,
            Icons.Rounded.WbCloudy,
            Icons.Rounded.NightsStay,
            Icons.Rounded.Bedtime,
        )
    val tones = listOf(Lilac, Peach, Sage, Color(0xFFEBCD85), Color(0xFFB7D2F8))
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(23.dp)).background(colors.surface)) {
        Salah.entries.forEach { prayer ->
            val r = records.find { it.prayer == prayer }
            val ms = r?.scheduled ?: times.find { it.prayer == prayer }?.time
            val done = r != null
            if (prayer.ordinal > 0)
                HorizontalDivider(
                    Modifier.padding(horizontal = 16.dp),
                    color = colors.outlineVariant,
                )
            Line(
                Modifier.background(if (done) colors.secondaryContainer else colors.surface)
                    .clickable(enabled = ms != null) { edit = prayer }
                    .padding(horizontal = 13.dp, vertical = 11.dp)
            ) {
                Box(
                    Modifier.size(39.dp)
                        .background(
                            if (done) Forest else tones[prayer.ordinal],
                            RoundedCornerShape(14.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icons[prayer.ordinal], null, tint = if (done) Mint else Forest)
                }
                Column(Modifier.weight(1f)) {
                    Text(tr(prayer.en, prayer.ar), fontWeight = FontWeight.Bold)
                    Text(
                        tr(prayer.ar, prayer.en),
                        fontFamily = if (ar) FontFamily.SansSerif else arabicBody,
                        color = colors.onSurfaceVariant,
                        fontSize = 14.sp,
                    )
                }
                if (r != null)
                    Icon(
                        listOf(Icons.Rounded.Mosque, Icons.Rounded.Home, Icons.Rounded.Place)[
                            r.place.ordinal],
                        placeNames()[r.place.ordinal],
                        Modifier.size(19.dp),
                        colors.primary,
                    )
                Column(horizontalAlignment = Alignment.End) {
                    Text(if (ms != null) time(ms) else "—", fontWeight = FontWeight.Medium)
                    Caption(
                        if (r != null) statusNames()[r.status.ordinal] + " · +" + num(1)
                        else tr("1 pt", "نقطة")
                    )
                }
                Icon(
                    if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    if (done) tr("Completed", "مكتملة") else tr("Record", "تسجيل"),
                    tint = if (done) colors.primary else colors.outline,
                )
            }
            if (edit == prayer && ms != null) Editor(day, prayer, ms, r) { edit = null }
        }
    }
}

@Composable
fun Choices(names: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .selectableGroup()
            .clip(MaterialTheme.shapes.large)
            .background(colors.background)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        names.forEachIndexed { i, label ->
            val active = selected == i
            Box(
                Modifier.weight(1f)
                    .clip(RoundedCornerShape(15.dp))
                    .background(if (active) colors.primary else colors.background)
                    .selectable(
                        selected = active,
                        role = Role.RadioButton,
                        onClick = { onSelect(i) },
                    )
                    .heightIn(min = 48.dp)
                    .padding(5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    color = if (active) colors.onPrimary else colors.onSurface,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Editor(day: LocalDate, prayer: Salah, ms: Long, r: PrayerRecord?, close: () -> Unit) {
    val model = LocalModel.current
    var place by rememberSaveable { mutableIntStateOf(r?.place?.ordinal ?: -1) }
    var status by rememberSaveable { mutableIntStateOf(r?.status?.ordinal ?: -1) }
    ModalBottomSheet(
        onDismissRequest = close,
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Heading(tr(prayer.en, prayer.ar) + " · " + time(ms))
            Caption(dateText(day))
            Heading(tr("Where did you pray?", "أين صليت؟"), size = 18)
            Choices(placeNames(), place) { place = it }
            Heading(tr("Prayer status", "حالة الصلاة"), size = 18)
            Choices(statusNames(), status) { status = it }
            Button(
                onClick = {
                    model.save(
                        PrayerRecord(
                            day.toEpochDay(),
                            prayer,
                            ms,
                            r?.completed ?: System.currentTimeMillis(),
                            Place.entries[place],
                            Status.entries[status],
                        )
                    )
                    close()
                },
                enabled = place >= 0 && status >= 0,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (r == null) tr("Record prayer  ·  +1 pt", "تسجيل الصلاة  ·  نقطة واحدة")
                    else tr("Save changes", "حفظ التغييرات")
                )
            }
            if (r != null)
                TextButton(
                    onClick = {
                        model.save(r, true)
                        close()
                    }
                ) {
                    Text(tr("Remove entry", "حذف السجل"), color = colors.error)
                }
        }
    }
}
