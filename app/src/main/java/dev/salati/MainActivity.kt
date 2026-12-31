package dev.salati

import android.os.*
import android.widget.Toast
import androidx.activity.*
import androidx.activity.compose.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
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
import androidx.lifecycle.compose.*
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.compose.*
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val model by viewModels<SalatiModel>()

    override fun onResume() {
        super.onResume()
        model.resume()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by model.state.collectAsStateWithLifecycle()
            val s = state ?: return@setContent
            val dark =
                when (s.display.theme) {
                    1 -> false
                    2 -> true
                    else -> isSystemInDarkTheme()
                }
            SideEffect {
                androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
                    .apply {
                        isAppearanceLightStatusBars = !dark
                        isAppearanceLightNavigationBars = !dark
                    }
            }
            val typography = remember(s.display.ar) { salatiTypography(s.display.ar) }
            MaterialTheme(colorScheme = if (dark) Dark else Light, typography = typography) {
                CompositionLocalProvider(
                    LocalState provides s,
                    LocalModel provides model,
                    LocalLayoutDirection provides
                        if (s.display.ar) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) {
                    LaunchedEffect(s.display.ar) {
                        model.feedback.collect { ok ->
                            val msg =
                                if (s.display.ar) (if (ok) "تمت العملية" else "تعذر إتمام العملية")
                                else if (ok) "Done" else "Couldn’t complete this action"
                            Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                    Shell(s)
                }
            }
        }
    }
}

@Composable
fun Shell(s: State) {
    val controller = rememberNavController()
    val entry by controller.currentBackStackEntryAsState()
    val names = tabNames()
    val icons =
        listOf(
            Icons.Rounded.Home,
            Icons.Rounded.CalendarMonth,
            Icons.Rounded.BarChart,
            Icons.Rounded.Settings,
        )
    fun go(i: Int) {
        controller.navigate("page$i") {
            popUpTo("page0") { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    val clock =
        produceState(System.currentTimeMillis(), s.config.zone()) {
            lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                while (true) {
                    value = System.currentTimeMillis()
                    delay(1000 - value % 1000)
                }
            }
        }
    val today by remember(s.config, clock) { derivedStateOf { s.config.today(clock.value) } }
    Scaffold(
        bottomBar = {
            if (s.config.loc != null && entry?.destination?.route != "maker")
                NavigationBar(containerColor = colors.surface) {
                    names.forEachIndexed { i, name ->
                        NavigationBarItem(
                            selected = entry?.destination?.route == "page$i",
                            onClick = { go(i) },
                            icon = { Icon(icons[i], null) },
                            label = { Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors =
                                NavigationBarItemDefaults.colors(
                                    selectedIconColor = Forest,
                                    indicatorColor = Peach,
                                    selectedTextColor = colors.primary,
                                ),
                        )
                    }
                }
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            if (s.config.loc == null) Setup()
            else
                NavHost(controller, "page0") {
                    composable("page0") { Home(today, clock.value) { go(3) } }
                    composable("page1") { History(today) }
                    composable("page2") { Statistics(today) }
                    composable("page3") {
                        Preferences { controller.navigate("maker") { launchSingleTop = true } }
                    }
                    composable("maker") { Maker { controller.popBackStack() } }
                }
        }
    }
}
