package dev.salati

import android.Manifest.permission.*
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

val cities =
    listOf(
        LocationSettings("Makkah", "مكة المكرمة", 21.4225, 39.8262, "Asia/Riyadh"),
        LocationSettings("Madinah", "المدينة المنورة", 24.47, 39.61, "Asia/Riyadh"),
        LocationSettings("Riyadh", "الرياض", 24.71, 46.68, "Asia/Riyadh"),
        LocationSettings("Jeddah", "جدة", 21.49, 39.19, "Asia/Riyadh"),
        LocationSettings("Cairo", "القاهرة", 30.044, 31.236, "Africa/Cairo"),
        LocationSettings("Alexandria", "الإسكندرية", 31.2, 29.92, "Africa/Cairo"),
        LocationSettings("Dubai", "دبي", 25.2, 55.27, "Asia/Dubai"),
        LocationSettings("Doha", "الدوحة", 25.29, 51.53, "Asia/Qatar"),
        LocationSettings("Amman", "عمّان", 31.95, 35.93, "Asia/Amman"),
        LocationSettings("Jerusalem", "القدس", 31.77, 35.21, "Asia/Jerusalem"),
        LocationSettings("Baghdad", "بغداد", 33.32, 44.37, "Asia/Baghdad"),
        LocationSettings("Casablanca", "الدار البيضاء", 33.57, -7.59, "Africa/Casablanca"),
        LocationSettings("Algiers", "الجزائر", 36.75, 3.06, "Africa/Algiers"),
        LocationSettings("Tunis", "تونس", 36.81, 10.18, "Africa/Tunis"),
        LocationSettings("Istanbul", "إسطنبول", 41.01, 28.98, "Europe/Istanbul"),
        LocationSettings("Karachi", "كراتشي", 24.86, 67.01, "Asia/Karachi"),
        LocationSettings("Delhi", "دلهي", 28.61, 77.21, "Asia/Kolkata"),
        LocationSettings("Dhaka", "دكا", 23.81, 90.41, "Asia/Dhaka"),
        LocationSettings("Jakarta", "جاكرتا", -6.21, 106.85, "Asia/Jakarta"),
        LocationSettings("Kuala Lumpur", "كوالالمبور", 3.14, 101.69, "Asia/Kuala_Lumpur"),
        LocationSettings("London", "لندن", 51.51, -.13, "Europe/London"),
        LocationSettings("Paris", "باريس", 48.86, 2.35, "Europe/Paris"),
        LocationSettings("New York", "نيويورك", 40.71, -74.01, "America/New_York"),
        LocationSettings("Toronto", "تورونتو", 43.65, -79.38, "America/Toronto"),
        LocationSettings("Sydney", "سيدني", -33.87, 151.21, "Australia/Sydney"),
    )

@Composable
fun Language() {
    val d = LocalState.current.display
    val vm = LocalModel.current
    Choices(listOf("English", "العربية"), if (ar) 1 else 0) {
        vm.appearance(d.copy(lang = if (it == 1) "ar" else "en"))
    }
}

@Composable
fun Setup() {
    Page {
        BrandPanel(Peach) {
            Line {
                Column(Modifier.weight(1f)) {
                    Heading(tr("Salati", "صلاتي"), size = 38)
                    Text(
                        tr("Five prayers.\nOne day at a time.", "خمس صلوات\nيومًا بيوم"),
                        fontSize = 18.sp,
                    )
                }
                Mascot(98.dp)
            }
        }
        Language()
        Panel {
            Heading(tr("Find your prayer times", "حدّد مواقيت صلاتك"))
            Caption(
                tr(
                    "Choose a city or use GPS once. Your location stays on this device.",
                    "اختر مدينة أو استخدم موقعك مرة واحدة. يبقى موقعك على هذا الجهاز.",
                )
            )
            LocationPicker()
        }
        Restore()
    }
}

@Suppress("MissingPermission")
@Composable
fun LocationPicker() {
    val ctx = LocalContext.current
    val vm = LocalModel.current
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    val token = remember { CancellationTokenSource() }
    DisposableEffect(Unit) { onDispose { token.cancel() } }
    val request =
        rememberLauncherForActivityResult(RequestMultiplePermissions()) { result ->
            if (result.values.none { it }) {
                error = true
                busy = false
            } else
                runCatching {
                        LocationServices.getFusedLocationProviderClient(ctx)
                            .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, token.token)
                            .addOnCompleteListener { task ->
                                if (token.token.isCancellationRequested)
                                    return@addOnCompleteListener
                                busy = false
                                val l = if (task.isSuccessful) task.result else null
                                if (l == null) error = true
                                else
                                    vm.update {
                                        it.copy(
                                            loc =
                                                LocationSettings(
                                                    "GPS location",
                                                    "موقع الجهاز",
                                                    l.latitude,
                                                    l.longitude,
                                                    "",
                                                )
                                        )
                                    }
                            }
                    }
                    .onFailure {
                        busy = false
                        error = true
                    }
        }
    Button(
        onClick = {
            busy = true
            error = false
            request.launch(arrayOf(ACCESS_COARSE_LOCATION, ACCESS_FINE_LOCATION))
        },
        enabled = !busy,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Icon(Icons.Rounded.MyLocation, null)
        Spacer(Modifier.width(8.dp))
        Text(
            if (busy) tr("Locating…", "جارٍ التحديد…")
            else tr("Use current location", "استخدام موقعي الحالي")
        )
    }
    if (error)
        Caption(
            tr(
                "Location unavailable. Check permissions and GPS, or choose a city.",
                "الموقع غير متاح. تحقق من الأذونات وخدمات الموقع أو اختر مدينة.",
            ),
            color = colors.error,
        )
    OutlinedTextField(
        search,
        { search = it },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        leadingIcon = { Icon(Icons.Rounded.Search, null) },
        placeholder = { Text(tr("Search cities", "ابحث عن مدينة")) },
    )
    val results =
        cities.filter { it.city.contains(search.trim(), true) || it.arabic.contains(search.trim()) }
    if (results.isEmpty())
        Caption(
            tr("City unavailable offline. Try GPS.", "المدينة غير متاحة محليًا. جرّب تحديد الموقع.")
        )
    Column(Modifier.heightIn(max = 270.dp).verticalScroll(rememberScrollState())) {
        results.forEach { l ->
            Line(
                Modifier.clickable(!busy) { vm.update { it.copy(loc = l) } }
                    .heightIn(min = 52.dp)
                    .padding(horizontal = 6.dp)
            ) {
                Icon(Icons.Rounded.LocationOn, null, tint = colors.primary)
                Text(tr(l.city, l.arabic), Modifier.weight(1f))
                Caption(tr(l.arabic, l.city))
            }
        }
    }
}
