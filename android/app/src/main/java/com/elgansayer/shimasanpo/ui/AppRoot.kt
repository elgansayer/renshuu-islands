package com.elgansayer.shimasanpo.ui

import android.os.SystemClock
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.elgansayer.shimasanpo.ui.screens.BackupScreen
import com.elgansayer.shimasanpo.ui.screens.BuilderScreen
import com.elgansayer.shimasanpo.ui.screens.IslandScreen
import com.elgansayer.shimasanpo.ui.screens.OfflineScreen
import com.elgansayer.shimasanpo.ui.screens.RoutineScreen
import com.elgansayer.shimasanpo.ui.screens.IslandsScreen
import com.elgansayer.shimasanpo.ui.screens.StudyScreen
import com.elgansayer.shimasanpo.ui.screens.PlayerScreen
import com.elgansayer.shimasanpo.ui.screens.ProgressScreen
import com.elgansayer.shimasanpo.ui.screens.ReviewScreen
import com.elgansayer.shimasanpo.ui.screens.SettingsScreen
import com.elgansayer.shimasanpo.ui.screens.VoicesScreen
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.theme.ShimaSanpoTheme
import kotlinx.serialization.json.booleanOrNull
import android.graphics.Color as AndroidColor
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import com.elgansayer.shimasanpo.ui.theme.Space
import com.elgansayer.shimasanpo.ui.theme.ThemeMode
import com.elgansayer.shimasanpo.ui.theme.isDark

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("islands", "Islands", Icons.Filled.Map),
    Tab("study", "Study", Icons.Filled.School),
    Tab("review", "Review", Icons.AutoMirrored.Filled.MenuBook),
    Tab("progress", "Progress", Icons.Filled.Insights),
    Tab("settings", "Settings", Icons.Filled.Settings),
)

@Composable
fun AppRoot(model: AppModel, openPlayer: Int, openRoute: Pair<String, Int>? = null) {
    val learner by model.learner.collectAsStateWithLifecycle()
    val native by model.native.collectAsStateWithLifecycle()
    val nativeReady by model.graph.nativeReady.collectAsStateWithLifecycle()
    val ready by model.ready.collectAsStateWithLifecycle()
    val loadError by model.loadError.collectAsStateWithLifecycle()
    val dark = ThemeMode.of(native.themeMode, learner.setting("dark")?.booleanOrNull).isDark()
    SystemBarIcons(dark)
    ShimaSanpoTheme(dark, learner.settingNumber("fontSize"), native.textScale / 100f) {
        Surface(Modifier.fillMaxSize(), color = Ri.c.bg) {
            when {
                // Outside the shell's Scaffold, these screens keep clear of the system bars themselves.
                loadError != null -> Box(Modifier.safeDrawingPadding()) {
                    EmptyNote("The course could not be opened: $loadError. Reinstall the app if this continues; your saved progress is kept.")
                }
                ready == null || !nativeReady -> Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = Ri.c.primary)
                        Spacer(Modifier.heightIn(min = 16.dp))
                        Text("Opening your islands…", color = Ri.c.textSecondary)
                    }
                }
                !native.onboardingDone -> Box(Modifier.safeDrawingPadding()) { VoicesScreen(model, onboarding = true, onBack = {}) }
                else -> Shell(model, openPlayer, openRoute)
            }
        }
    }
}

/** Status and navigation bar icons follow the app's theme, not the system's. */
@Composable
private fun SystemBarIcons(dark: Boolean) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    LaunchedEffect(activity, dark) {
        activity.enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT) { dark },
            // The scrims of enableEdgeToEdge's defaults, shown behind three-button navigation.
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.argb(0xe6, 0xFF, 0xFF, 0xFF), AndroidColor.argb(0x80, 0x1b, 0x1b, 0x1b)) { dark },
        )
    }
}

@Composable
private fun Shell(model: AppModel, openPlayer: Int, openRoute: Pair<String, Int>?) {
    val nav = rememberNavController()
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { model.messages.collect { snack.showSnackbar(it) } }
    LaunchedEffect(openPlayer) { if (openPlayer > 0) nav.navigate("player") { launchSingleTop = true } }
    LaunchedEffect(openRoute) { openRoute?.first?.let { r -> nav.navigate(r) { launchSingleTop = true } } }
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: "islands"
    // The tab whose stack is showing stays highlighted on the screens opened from it.
    val tab = remember(entry) { TABS.map { it.route }.lastOrNull { r -> runCatching { nav.getBackStackEntry(r) }.isSuccess } ?: "islands" }
    val density = androidx.compose.ui.platform.LocalDensity.current
    // Island focus mode (app.js:604) hides the app's own navigation while the island is open.
    var focus by remember { mutableStateOf(false) }
    LaunchedEffect(route) { if (!route.startsWith("island/")) focus = false }
    // Side rail only on windows that are both wide and tall (tablets, unfolded phones). A phone in
    // landscape keeps the bottom bar, so all five tabs stay visible even at the largest font size.
    val window = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize
    val wide = with(density) { window.width.toDp() >= 600.dp && window.height.toDp() >= 480.dp }
    // Switching tabs restores the other tab's saved screens. Tapping the tab that is already open
    // (for example Islands while an island page is showing) returns to that tab's first screen.
    val go: (String) -> Unit = { r ->
        // Islands is always at the bottom of the stack and switching tabs pops back to it, so at
        // most one other tab is in the stack: the open tab is the last one found.
        val openTab = TABS.map { it.route }.lastOrNull { t -> runCatching { nav.getBackStackEntry(t) }.isSuccess }
        if (openTab != r || !nav.popBackStack(r, inclusive = false)) {
            nav.navigate(r) { popUpTo("islands") { saveState = true }; launchSingleTop = true; restoreState = true }
        }
    }

    Row(Modifier.fillMaxSize()) {
        if (wide && !focus) {
            NavigationRail(containerColor = Ri.c.surface1) {
                // Scrolls so every tab stays reachable in landscape at large font sizes.
                Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.heightIn(min = 12.dp))
                    val labelStyle = navLabelStyle(RAIL_LABEL_WIDTH)
                    TABS.forEach { t ->
                        NavigationRailItem(selected = tab == t.route, onClick = { go(t.route) }, icon = { Icon(t.icon, null) }, label = { NavLabel(t.label, labelStyle) })
                    }
                }
            }
        }
        Scaffold(
            modifier = Modifier.weight(1f),
            containerColor = Ri.c.bg,
            snackbarHost = { SnackbarHost(snack) },
            bottomBar = {
                Column {
                    if (route != "player" && !focus) MiniPlayer(model) { nav.navigate("player") { launchSingleTop = true } }
                    if (!wide && !focus) BoxWithConstraints {
                        // NavigationBar spaces its items 8dp apart; keep 4dp clear of each label's neighbours.
                        val labelStyle = navLabelStyle((maxWidth - 8.dp * (TABS.size - 1)) / TABS.size - 4.dp)
                        NavigationBar(containerColor = Ri.c.surface1) {
                            TABS.forEach { t ->
                                NavigationBarItem(
                                    selected = tab == t.route, onClick = { go(t.route) },
                                    icon = { Icon(t.icon, null) }, label = { NavLabel(t.label, labelStyle) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Ri.c.onPrimaryContainer, selectedTextColor = Ri.c.primary, indicatorColor = Ri.c.primaryContainer,
                                        unselectedIconColor = Ri.c.textSecondary, unselectedTextColor = Ri.c.textSecondary,
                                    ),
                                )
                            }
                        }
                    }
                }
            },
        ) { pad ->
            Box(Modifier.padding(pad).trackTouches(model)) { Routes(model, nav) { focus = it } }
        }
    }
    StudyClock(model, route)
}

/** Routes whose time on screen counts as practice (prefixes of the destination route). */
private val STUDY_ROUTES = listOf("island/", "course", "coach", "lab", "dictionary", "kanji", "exams", "builder", "review")

/** Remembers the last touch anywhere in the app, without consuming it. */
private fun Modifier.trackTouches(model: AppModel): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial)
            model.lastTouchMs = SystemClock.elapsedRealtime()
        }
    }
}

/**
 * Native: practice minutes on study screens. Counts while the app is in front, a study screen is
 * open, the learner touched the screen in the last two minutes or a preview is playing, and the
 * player is not playing (the player counts its own time).
 */
@Composable
private fun StudyClock(model: AppModel, route: String) {
    val study = STUDY_ROUTES.any { route.startsWith(it) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(study) {
        if (!study) return@LaunchedEffect
        model.lastTouchMs = SystemClock.elapsedRealtime()
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var pending = 0.0
            try {
                while (true) {
                    delay(STUDY_TICK_MS)
                    val active = SystemClock.elapsedRealtime() - model.lastTouchMs < STUDY_IDLE_MS || model.preview.playing.value != null
                    if (active && model.player.view.value.status != "PLAYING") pending += STUDY_TICK_MS / 1000.0
                    if (pending >= 30) { model.addStudyTime(pending); pending = 0.0 }
                }
            } finally {
                if (pending > 0) model.addStudyTime(pending)
            }
        }
    }
}

private const val STUDY_TICK_MS = 5_000L
private const val STUDY_IDLE_MS = 120_000L

@Composable
private fun Routes(model: AppModel, nav: NavHostController, onFocusChange: (Boolean) -> Unit) {
    val back: () -> Unit = { nav.popBackStack() }
    NavHost(nav, startDestination = "islands") {
        composable("islands") {
            IslandsScreen(model, openIsland = { id ->
                // journey.js `choose-island`: picking an island from the hub resets its stage and sentence set.
                model.ready.value?.content?.let { c -> model.update { st -> com.elgansayer.shimasanpo.core.lesson.LessonRules.chooseIsland(st, id, c.linesOf(st, id)) } }
                nav.navigate("island/$id")
            }, openPlayer = { nav.navigate("player") { launchSingleTop = true } }, openBuilder = { nav.navigate("builder") })
        }
        composable(
            "island/{id}?entry={entry}",
            arguments = listOf(navArgument("id") { type = NavType.StringType }, navArgument("entry") { type = NavType.StringType; defaultValue = "" }),
        ) { e ->
            IslandScreen(
                model, e.arguments?.getString("id") ?: "", onBack = back,
                openPlayer = { nav.navigate("player") { launchSingleTop = true } }, openVoices = { nav.navigate("voices") },
                entry = e.arguments?.getString("entry")?.takeIf { it.isNotEmpty() }, onFocusChange = onFocusChange,
            )
        }
        composable("player") {
            PlayerScreen(model, onBack = back, openIsland = { nav.navigate("island/$it") }, openVoices = { nav.navigate("voices") })
        }
        composable("review") { ReviewScreen(model, openIsland = { nav.navigate("island/$it") }, openIslands = { nav.popBackStack("islands", inclusive = false) }) }
        composable("progress") { ProgressScreen(model, onOpen = { r -> nav.navigate(r) }) }
        composable("study") { StudyScreen(open = { nav.navigate(it) }) }
        composable("settings") { SettingsScreen(model, open = { nav.navigate(it) }) }
        composable("voices") { VoicesScreen(model, onboarding = false, onBack = back) }
        composable("backup") { BackupScreen(model, onBack = back) }
        composable("offline") { OfflineScreen(model, onBack = back, open = { nav.navigate(it) }) }
        composable("routine") { RoutineScreen(model, onBack = back) }
        composable("builder") { BuilderScreen(model, onBack = back, openIsland = { id -> nav.popBackStack(); nav.navigate("island/$id") }) }
        extraRoutes(model, nav)
    }
}

@Composable
fun MiniPlayer(model: AppModel, open: () -> Unit) {
    val v by model.player.view.collectAsStateWithLifecycle()
    if (!v.ready || v.lineId == null || (v.status == "IDLE" && !v.playWhenReady)) return
    val t = Ri.c
    HorizontalDivider(color = t.borderSubtle)
    Row(
        Modifier.fillMaxWidth().background(t.surface1).clickable(role = Role.Button, onClickLabel = "Open the player", onClick = open)
            .padding(start = Space.lg, end = Space.xs, top = Space.sm, bottom = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IslandArtwork(islandColor(null, v.level), v.level, Modifier.size(48.dp))
        Spacer(Modifier.width(Space.md))
        Column(Modifier.weight(1f)) {
            Text(v.islandName.ifEmpty { "Island player" }, style = MaterialTheme.typography.titleSmall, color = t.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                when {
                    v.done -> "End of playlist"
                    v.error != null -> "Audio stopped"
                    v.inGap -> v.clipLabel ?: "Pause"
                    else -> "Line ${v.lineInIsland} of ${v.islandLineCount}"
                },
                style = MaterialTheme.typography.bodyMedium, color = t.textSecondary, maxLines = 1,
            )
        }
        IconButton(onClick = { model.player.playPause() }, Modifier.size(48.dp).semantics { contentDescription = if (v.playWhenReady) "Pause" else "Play" }) {
            Icon(if (v.playWhenReady) Icons.Filled.Pause else Icons.Filled.PlayArrow, null, tint = t.primary)
        }
        IconButton(onClick = { model.player.nextLine() }, Modifier.size(48.dp).semantics { contentDescription = "Next line" }, enabled = !v.done) {
            Icon(Icons.Filled.SkipNext, null, tint = t.textPrimary)
        }
    }
}

/** Width a navigation rail item gives its label. */
private val RAIL_LABEL_WIDTH = 72.dp

/** Smallest tab label size; below this a label is clipped rather than shrunk further. */
private const val MIN_NAV_LABEL_SP = 8f

/**
 * One label size for every tab: the largest, up to labelMedium, at which the longest label fits
 * [itemWidth] on one line. Shrinking each label on its own left the tabs at uneven sizes.
 */
@Composable
private fun navLabelStyle(itemWidth: Dp): TextStyle {
    val base = MaterialTheme.typography.labelMedium
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(base, itemWidth, density) {
        val maxPx = with(density) { itemWidth.roundToPx() }
        fun fits(size: Float) = TABS.all { measurer.measure(it.label, base.copy(fontSize = size.sp), softWrap = false, maxLines = 1).size.width <= maxPx }
        var size = base.fontSize.value
        while (size > MIN_NAV_LABEL_SP && !fits(size)) size -= 0.5f
        base.copy(fontSize = size.sp, lineHeight = (size * 1.25f).sp)
    }
}

/** A navigation label on one line, at the size every tab shares. TalkBack reads the full label. */
@Composable
private fun NavLabel(text: String, style: TextStyle) {
    Text(text, style = style, maxLines = 1, softWrap = false)
}
