package app.box.typewriter

import android.graphics.Color as AColor
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.box.typewriter.data.Settings
import app.box.typewriter.ui.components.BoxIcon
import app.box.typewriter.ui.components.BoxIconImage
import app.box.typewriter.ui.components.LocalChromeFont
import app.box.typewriter.data.ThemeMode
import app.box.typewriter.ui.components.PinPad
import app.box.typewriter.ui.editor.ChecklistScreen
import app.box.typewriter.ui.editor.EditorScreen
import app.box.typewriter.util.AppLock
import app.box.typewriter.ui.home.HomeScreen
import app.box.typewriter.ui.studio.StudioScreen
import app.box.typewriter.ui.theme.BoxTheme
import app.box.typewriter.ui.theme.LocalBoxColors
import app.box.typewriter.ui.theme.ResolvedFonts
import app.box.typewriter.ui.theme.boxColors
import app.box.typewriter.ui.theme.rememberFonts
import kotlinx.coroutines.launch

private const val ROUTE_HOME = "home"
private const val ROUTE_STUDIO = "studio"
private const val ROUTE_EDITOR = "editor/{noteId}"
private const val ROUTE_CHECKLIST = "checklist/{noteId}"

class MainActivity : ComponentActivity() {
    private var stoppedAt = 0L

    // Lock again when the app comes back after being away for more than half a minute.
    override fun onStop() {
        super.onStop()
        stoppedAt = SystemClock.elapsedRealtime()
    }

    override fun onStart() {
        super.onStart()
        if (stoppedAt != 0L && SystemClock.elapsedRealtime() - stoppedAt > 30_000L) AppLock.locked = true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as BoxApp

        setContent {
            val loaded by app.settingsRepo.settings.collectAsState(initial = null)
            val sysDark = isSystemInDarkTheme()
            val settings = loaded
            if (settings == null) {
                // DataStore is still reading: show the desk colour instead of flashing the wrong theme.
                Box(Modifier.fillMaxSize().background(boxColors(sysDark, Settings().paper).desk))
                return@setContent
            }

            val dark = when (settings.themeMode) {
                ThemeMode.System -> sysDark
                ThemeMode.Day -> false
                ThemeMode.Night -> true
            }
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(AColor.TRANSPARENT, AColor.TRANSPARENT) { dark },
                    navigationBarStyle = SystemBarStyle.auto(AColor.TRANSPARENT, AColor.TRANSPARENT) { dark },
                )
                onDispose { }
            }

            val scope = rememberCoroutineScope()
            val update: ((Settings) -> Settings) -> Unit = { f ->
                scope.launch { app.settingsRepo.update(f) }
            }

            BoxTheme(dark = dark, paper = settings.paper) {
                BoxRoot(settings, update)
            }
        }
    }
}

@Composable
private fun BoxRoot(settings: Settings, onSettings: ((Settings) -> Settings) -> Unit) {
    val c = LocalBoxColors.current
    val fonts = rememberFonts(settings)
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val showBar = route == ROUTE_HOME || route == ROUTE_STUDIO

    CompositionLocalProvider(LocalChromeFont provides fonts.chrome) {
    val pin = settings.pinHash
    if (pin != null && AppLock.locked) {
        PinGate(pin)
    } else {
    Column(Modifier.fillMaxSize().background(c.desk)) {
        NavHost(
            navController = nav,
            startDestination = ROUTE_HOME,
            modifier = Modifier.weight(1f),
            enterTransition = { fadeIn(tween(220)) },
            exitTransition = { fadeOut(tween(160)) },
            popEnterTransition = { fadeIn(tween(220)) },
            popExitTransition = { fadeOut(tween(160)) },
        ) {
            composable(ROUTE_HOME) {
                HomeScreen(
                    settings = settings,
                    onSettings = onSettings,
                    fonts = fonts,
                    onNewNote = { nav.navigate("editor/-1") },
                    onNewList = { nav.navigate("checklist/-1") },
                    onOpenNote = { id, kind ->
                        if (kind == "list") nav.navigate("checklist/$id") else nav.navigate("editor/$id")
                    },
                )
            }
            composable(ROUTE_STUDIO) {
                StudioScreen(settings, fonts, onSettings)
            }
            composable(
                route = ROUTE_EDITOR,
                arguments = listOf(navArgument("noteId") { type = NavType.LongType; defaultValue = -1L }),
                // the sheet is "fed into" the machine: fade + slight zoom
                enterTransition = { fadeIn(tween(320)) + scaleIn(tween(320), initialScale = 0.94f) },
                popExitTransition = { fadeOut(tween(220)) + scaleOut(tween(220), targetScale = 0.94f) },
            ) {
                EditorScreen(
                    settings = settings,
                    onSettings = onSettings,
                    onBack = { nav.popBackStack() },
                    onOpenChecklist = { id ->
                        nav.navigate("checklist/$id") { popUpTo(ROUTE_EDITOR) { inclusive = true } }
                    },
                )
            }
            composable(
                route = ROUTE_CHECKLIST,
                arguments = listOf(navArgument("noteId") { type = NavType.LongType; defaultValue = -1L }),
                enterTransition = { fadeIn(tween(320)) + scaleIn(tween(320), initialScale = 0.94f) },
                popExitTransition = { fadeOut(tween(220)) + scaleOut(tween(220), targetScale = 0.94f) },
            ) {
                ChecklistScreen(
                    fonts = fonts,
                    onBack = { nav.popBackStack() },
                    onOpenText = { id ->
                        nav.navigate("editor/$id") { popUpTo(ROUTE_CHECKLIST) { inclusive = true } }
                    },
                )
            }
        }
        if (showBar) BoxNavBar(nav, route, fonts)
    }
    }
    }
}

@Composable
private fun PinGate(stored: String) {
    val c = LocalBoxColors.current
    var error by remember { mutableStateOf(false) }
    Box(
        Modifier.fillMaxSize().background(c.desk).statusBarsPadding().navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        PinPad(
            title = "Keep Sheets",
            subtitle = "Enter your PIN",
            error = error,
            onComplete = { pin ->
                if (AppLock.verify(pin, stored)) {
                    error = false
                    AppLock.locked = false
                } else {
                    error = true
                }
            },
        )
    }
}

@Composable
private fun BoxNavBar(nav: NavHostController, route: String?, fonts: ResolvedFonts) {
    val c = LocalBoxColors.current
    val pill = RoundedCornerShape(30.dp)
    fun go(target: String) {
        if (route == target) return
        nav.navigate(target) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 56.dp, vertical = 10.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .shadow(10.dp, pill)
                .clip(pill)
                .background(c.panel)
                .border(1.dp, c.outline, pill)
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            NavItem(BoxIcon.Home, "Home", route == ROUTE_HOME, fonts, Modifier.weight(1f)) { go(ROUTE_HOME) }
            NavItem(BoxIcon.Sliders, "Studio", route == ROUTE_STUDIO, fonts, Modifier.weight(1f)) { go(ROUTE_STUDIO) }
        }
    }
}

@Composable
private fun NavItem(
    icon: BoxIcon,
    label: String,
    selected: Boolean,
    fonts: ResolvedFonts,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val c = LocalBoxColors.current
    val bg by animateColorAsState(
        if (selected) c.accent.copy(alpha = 0.16f) else Color.Transparent,
        tween(180), label = "navBg",
    )
    Row(
        modifier
            .height(44.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(bg)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BoxIconImage(icon, if (selected) c.accent else c.ink.copy(alpha = 0.6f), size = 22.dp)
        AnimatedVisibility(visible = selected) {
            Text(
                label, fontFamily = fonts.chrome, fontSize = 13.sp, color = c.accent,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}
