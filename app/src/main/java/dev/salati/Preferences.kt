package dev.salati

import android.Manifest.permission.*
import android.content.*
import android.net.Uri
import android.os.*
import android.provider.Settings
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import androidx.core.net.toUri
import androidx.lifecycle.compose.*

fun Context.openSettings(intent: Intent) {
    runCatching { startActivity(intent) }
        .onFailure {
            runCatching {
                startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        ("package:$packageName").toUri(),
                    )
                )
            }
        }
}

@Composable
fun EnableAlerts() {
    val ctx = LocalContext.current
    var denied by rememberSaveable { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(RequestPermission()) { denied = !it }
    OutlinedButton(
        modifier = Modifier.fillMaxWidth(),
        onClick = {
            if (Build.VERSION.SDK_INT >= 33 && !denied) request.launch(POST_NOTIFICATIONS)
            else
                ctx.openSettings(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                )
        },
    ) {
        Text(tr("Enable prayer notifications", "تفعيل إشعارات الصلاة"))
    }
}

@Composable
fun Toggle(label: String, on: Boolean, change: (Boolean) -> Unit) {
    Line(
        Modifier.toggleable(value = on, role = Role.Switch, onValueChange = change)
            .heightIn(min = 52.dp)
    ) {
        Text(label, Modifier.weight(1f))
        Switch(on, null)
    }
}

@Composable
fun Restore() {
    val vm = LocalModel.current
    var pending by rememberSaveable { mutableStateOf<Uri?>(null) }
    val restore = rememberLauncherForActivityResult(OpenDocument()) { pending = it }
    TextButton(onClick = { restore.launch(arrayOf("application/json", "text/plain")) }) {
        Text(tr("Restore backup", "استعادة نسخة احتياطية"))
    }
    pending?.let { uri ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = {
                Text(
                    tr(
                        "Replace all local records and settings?",
                        "استبدال جميع السجلات والإعدادات المحلية؟",
                    )
                )
            },
            text = {
                Text(
                    tr(
                        "Choose your Adhan file again after restoring.",
                        "أعد اختيار ملف الأذان بعد الاستعادة.",
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.file(uri, Action.RESTORE)
                        pending = null
                    }
                ) {
                    Text(tr("Restore", "استعادة"))
                }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text(tr("Cancel", "إلغاء")) }
            },
        )
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    icon: ImageVector,
    accent: Color,
    initial: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(initial) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors =
            CardDefaults.cardColors(
                containerColor = colors.surface,
                contentColor = colors.onSurface,
            ),
    ) {
        val description = if (expanded) tr("Expanded", "مفتوح") else tr("Collapsed", "مغلق")
        Line(
            Modifier.clickable(role = Role.Button) { expanded = !expanded }
                .semantics { stateDescription = description }
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Box(
                Modifier.size(40.dp).background(accent, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = Forest)
            }
            Heading(title, Modifier.weight(1f), 19)
            Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
        }
        androidx.compose.animation.AnimatedVisibility(visible = expanded) {
            Column(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content,
            )
        }
    }
}

@Composable
fun Preferences(openMaker: () -> Unit) {
    val state = LocalState.current
    val vm = LocalModel.current
    val ctx = LocalContext.current
    val p = state.config.prefs
    fun set(f: (UserSettings) -> UserSettings) {
        vm.update { it.copy(prefs = f(it.prefs)) }
    }
    var choosing by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.config.loc) { choosing = false }
    val export =
        rememberLauncherForActivityResult(CreateDocument("text/csv")) {
            it?.let { vm.file(it, Action.EXPORT) }
        }
    val backup =
        rememberLauncherForActivityResult(CreateDocument("application/json")) {
            it?.let { vm.file(it, Action.BACKUP) }
        }
    val sound =
        rememberLauncherForActivityResult(OpenDocument()) { uri ->
            if (uri != null) {
                runCatching {
                        ctx.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION,
                        )
                    }
                    .onSuccess { set { it.copy(sound = uri.toString()) } }
                    .onFailure { vm.reportFailure() }
            }
        }
    Page {
        PageTitle(tabNames()[3], Icons.Rounded.Settings, Sage)
        SettingsGroup(tr("Appearance", "المظهر"), Icons.Rounded.Palette, Lilac, true) {
            Language()
            Choices(
                listOf(tr("System", "النظام"), tr("Light", "فاتح"), tr("Dark", "داكن")),
                state.display.theme,
            ) {
                vm.appearance(state.display.copy(theme = it))
            }
        }
        SettingsGroup(tr("Prayer times", "مواقيت الصلاة"), Icons.Rounded.Schedule, Peach) {
            state.config.loc?.let { l ->
                TextButton(onClick = { choosing = !choosing }) {
                    Text(tr("Change location · " + l.city, "تغيير الموقع · " + l.arabic))
                }
            }
            if (choosing) LocationPicker()
            Caption(tr("Calculation method", "طريقة الحساب"))
            listOf(
                    tr("Muslim World League", "رابطة العالم الإسلامي"),
                    tr("Umm al-Qura", "أم القرى"),
                    tr("Egyptian Survey", "الهيئة المصرية العامة للمساحة"),
                    tr("Karachi", "كراتشي"),
                    tr("North America (ISNA)", "أمريكا الشمالية"),
                )
                .forEachIndexed { i, name ->
                    Line(
                        Modifier.selectable(
                                p.method == i,
                                role = Role.RadioButton,
                                onClick = { set { it.copy(method = i) } },
                            )
                            .heightIn(min = 48.dp)
                    ) {
                        RadioButton(p.method == i, null)
                        Text(name)
                    }
                }
            Caption(tr("Asr calculation", "حساب العصر"))
            Choices(
                listOf(tr("Standard", "الجمهور"), tr("Hanafi", "الحنفي")),
                if (p.hanafi) 1 else 0,
            ) { i ->
                set { it.copy(hanafi = i == 1) }
            }
        }
        SettingsGroup(tr("Reminders", "التذكيرات"), Icons.Rounded.Notifications, Sage) {
            if (!notificationAccess()) EnableAlerts()
            Salah.entries.forEach { prayer ->
                Toggle(tr(prayer.en, prayer.ar), p.enabled(prayer)) {
                    set { it.copy(mask = it.mask xor (1 shl prayer.ordinal)) }
                }
            }
            Caption(tr("Minutes before each enabled prayer", "دقائق قبل كل صلاة مفعّلة"))
            val lead = listOf(0, 5, 10, 15, 30, 60)
            Choices(lead.map { if (it == 0) tr("Off", "لا") else num(it) }, lead.indexOf(p.lead)) {
                i ->
                set { it.copy(lead = lead[i]) }
            }
            Toggle(tr("Daily check-in · 9 PM", "مراجعة يومية · ٩ مساءً"), p.daily) { value ->
                set { it.copy(daily = value) }
            }
            TextButton(onClick = { sound.launch(arrayOf("audio/*")) }) {
                Text(tr("Choose Adhan audio", "اختيار ملف الأذان"))
            }
            if (p.sound.isNotEmpty())
                TextButton(onClick = { set { it.copy(sound = "") } }) {
                    Text(tr("Reset to default sound", "استعادة الصوت الافتراضي"))
                }
            var exact by remember { mutableStateOf(ctx.exact()) }
            LifecycleResumeEffect(Unit) {
                exact = ctx.exact()
                onPauseOrDispose {}
            }
            if (Build.VERSION.SDK_INT >= 31 && !exact)
                TextButton(
                    onClick = {
                        ctx.openSettings(
                            Intent(
                                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                ("package:" + ctx.packageName).toUri(),
                            )
                        )
                    }
                ) {
                    Text(tr("Allow exact alarms", "السماح بالمنبّهات الدقيقة"))
                }
            Caption(
                tr(
                    "Android may delay or silence alerts due to alarm permissions, battery limits or sound settings.",
                    "قد يؤخر أندرويد التنبيهات أو يكتمها بسبب أذونات المنبه أو قيود البطارية أو إعدادات الصوت.",
                )
            )
            TextButton(
                onClick = {
                    ctx.openSettings(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                }
            ) {
                Text(tr("Battery optimization", "تحسين البطارية"))
            }
        }
        SettingsGroup(tr("Your data", "بياناتك"), Icons.Rounded.Folder, Color(0xFFB7D2F8)) {
            Caption(
                tr(
                    "Files are unencrypted. Backups include location. Store them privately.",
                    "الملفات غير مشفرة. تتضمن النسخ الاحتياطية موقعك. احفظها في مكان خاص.",
                )
            )
            TextButton(onClick = { export.launch("Salati.csv") }) {
                Text(tr("Export CSV", "تصدير CSV"))
            }
            TextButton(onClick = { backup.launch("Salati.json") }) {
                Text(tr("Create backup", "إنشاء نسخة احتياطية"))
            }
            Restore()
        }
        MakerLink(openMaker)
    }
}
