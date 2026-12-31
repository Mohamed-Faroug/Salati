package dev.salati

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import java.time.*
import java.time.format.*
import java.util.Locale

val Mint = Color(0xFFAEE9CF)
val Forest = Color(0xFF193F35)
val Cream = Color(0xFFF8F4E8)
val Peach = Color(0xFFFFAE70)
val Sage = Color(0xFFBDD6CB)
val Lilac = Color(0xFFCDBFF1)
val Ink = Color(0xFF302246)
val Light =
    lightColorScheme(
        primary = Forest,
        onPrimary = Cream,
        background = Cream,
        surface = Color(0xFFFFFDF6),
        surfaceContainer = Color(0xFFFFFDF6),
        surfaceContainerLow = Cream,
        surfaceContainerHigh = Color(0xFFF1EFE5),
        onSurface = Forest,
        onBackground = Forest,
        onSurfaceVariant = Color(0xFF50615B),
        secondaryContainer = Color(0xFFDCEDE3),
        onSecondaryContainer = Forest,
        outlineVariant = Color(0xFFDDE2D8),
        outline = Color(0xFF66746C),
        secondary = Color(0xFF355E9B),
        tertiary = Color(0xFF714DA3),
    )
val Dark =
    darkColorScheme(
        primary = Mint,
        onPrimary = Forest,
        background = Color(0xFF171918),
        surface = Color(0xFF282B28),
        surfaceContainer = Color(0xFF202320),
        surfaceContainerLow = Color(0xFF202320),
        surfaceContainerHigh = Color(0xFF303530),
        secondaryContainer = Color(0xFF25473C),
        onSecondaryContainer = Mint,
        outlineVariant = Color(0xFF40473F),
        onSurface = Cream,
        onBackground = Cream,
        onSurfaceVariant = Color(0xFFC3CCC5),
        outline = Color(0xFF9BAEA1),
        secondary = Color(0xFFADCAFC),
        tertiary = Lilac,
    )
val colors
    @Composable get() = MaterialTheme.colorScheme
val arabicTitle = FontFamily(Font(R.font.arabic_title, FontWeight.Bold))
val arabicBody = FontFamily(Font(R.font.arabic_body))
val LocalState = staticCompositionLocalOf<State> { error("Missing state") }
val LocalModel = staticCompositionLocalOf<SalatiModel> { error("Missing model") }
val ar
    @Composable get() = LocalState.current.display.ar
val locale
    @Composable get() = if (ar) Locale.forLanguageTag("ar") else Locale.US

@Composable fun tr(en: String, arabic: String) = if (ar) arabic else en

@Composable fun num(n: Number) = String.format(locale, "%d", n.toLong())

@Composable fun pct(n: Int) = java.text.NumberFormat.getPercentInstance(locale).format(n / 100.0)

@Composable
fun dateText(d: LocalDate, pattern: String = "EEE, d MMM yyyy") =
    d.format(DateTimeFormatter.ofPattern(pattern, locale).withDecimalStyle(DecimalStyle.of(locale)))

@Composable
fun time(ms: Long) =
    dateTime(ms)
        .format(
            DateTimeFormatter.ofPattern("h:mm a", locale).withDecimalStyle(DecimalStyle.of(locale))
        )

@Composable
fun dateTime(ms: Long) = Instant.ofEpochMilli(ms).atZone(LocalState.current.config.zone())

@Composable
fun Heading(
    s: String,
    modifier: Modifier = Modifier,
    size: Int = 21,
    color: Color = Color.Unspecified,
) {
    Text(
        s,
        modifier,
        fontSize = size.sp,
        lineHeight = (size + 8).sp,
        fontWeight = FontWeight.Bold,
        fontFamily = if (ar) arabicTitle else FontFamily.SansSerif,
        color = color,
        letterSpacing = 0.sp,
    )
}

@Composable
fun Caption(s: String, modifier: Modifier = Modifier, color: Color = colors.onSurfaceVariant) =
    Text(s, modifier, color = color, fontSize = 14.sp, lineHeight = 20.sp)

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors =
            CardDefaults.cardColors(
                containerColor = colors.surface,
                contentColor = colors.onSurface,
            ),
    ) {
        Column(
            Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
fun Line(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) =
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )

@Composable
fun Page(content: @Composable ColumnScope.() -> Unit) =
    Column(
        Modifier.widthIn(max = 680.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )

@Composable
fun tabNames() =
    listOf(
        tr("Home", "الرئيسية"),
        tr("History", "السجل"),
        tr("Statistics", "الإحصائيات"),
        tr("Settings", "الإعدادات"),
    )
