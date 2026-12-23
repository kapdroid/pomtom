package com.kapdroid.pomtom.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.kapdroid.pomtom.audio.presentation.AudioMixerScreen
import com.kapdroid.pomtom.designsystem.components.MessageDialog
import com.kapdroid.pomtom.designsystem.theme.PomtomTheme
import com.kapdroid.pomtom.designsystem.util.LocalBarSpace
import com.kapdroid.pomtom.designsystem.util.WithWindowMetrics
import com.kapdroid.pomtom.designsystem.util.softCard
import com.kapdroid.pomtom.domain.entity.FocusSession
import com.kapdroid.pomtom.domain.entity.SessionPhase
import com.kapdroid.pomtom.domain.entity.SessionStatus
import com.kapdroid.pomtom.domain.repository.SessionRepository
import com.kapdroid.pomtom.domain.usecase.ObserveActiveSessionUseCase
import com.kapdroid.pomtom.goals.navigation.GoalsListRoute
import com.kapdroid.pomtom.goals.navigation.NewGoalRoute
import com.kapdroid.pomtom.goals.navigation.goalsGraph
import com.kapdroid.pomtom.goals.presentation.NewGoalScreen
import com.kapdroid.pomtom.onboarding.presentation.OnboardingScreen
import com.kapdroid.pomtom.settings.presentation.SettingsScreen
import com.kapdroid.pomtom.stats.navigation.StatsHomeRoute
import com.kapdroid.pomtom.stats.navigation.statsGraph
import com.kapdroid.pomtom.timer.navigation.TimerHomeRoute
import com.kapdroid.pomtom.timer.navigation.TimerSessionRoute
import com.kapdroid.pomtom.timer.navigation.TimerStrictRoute
import com.kapdroid.pomtom.timer.navigation.timerGraph
import com.kapdroid.pomtom.timer.presentation.CelebrateScreen
import com.kapdroid.pomtom.timer.presentation.SessionRunningScreen
import com.kapdroid.pomtom.timer.presentation.StrictScreen
import com.kapdroid.pomtom.timer.presentation.util.leftLine
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.datetime.Clock
import org.koin.compose.koinInject

private val FocusSession.endsAtMs get() = resumedAtMs + plannedMs - actualMs

@Composable
fun AppNavHost(startDestination: Any = TimerTabRoute) {
    val navController: NavHostController = rememberNavController()
    val currentBackStack by navController.currentBackStackEntryAsState()
    val currentDestination = currentBackStack?.destination
    val showShell = shouldShowAppShell(currentDestination)

    // The only way to a tab, also from a card on Home: another kind of navigation would be saved and
    // restored as part of the Timer tab, which then opens the wrong screen.
    val openTab = { route: Any ->
        navController.navigate(route) {
            popUpTo(TimerTabRoute) { inclusive = false; saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    var leftAfterMs by rememberSaveable { mutableStateOf<Long?>(null) }
    leftAfterMs?.let { ms -> MessageDialog("Focus ended", leftLine(ms), "OK", onButton = { leftAfterMs = null }) }

    // Leave the finished session's screen behind: its view model would also react to the next session.
    val onCelebrate = { sessionId: String, goalId: String? ->
        navController.navigate(CelebrateRoute(sessionId, goalId)) { popUpTo(TimerTabRoute) }
    }

    // The session screen is what finishes a session. If the user is browsing elsewhere when time
    // is up, bring it back. Polls the wall clock because a long delay() stands still in deep sleep.
    val observeActiveSession: ObserveActiveSessionUseCase = koinInject()
    val sessions: SessionRepository = koinInject()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(observeActiveSession, lifecycle) {
        var running: FocusSession? = null
        observeActiveSession().collectLatest { session ->
            if (session?.status != SessionStatus.RUNNING) {
                // Its screen, open under the sound mixer, may have finished it first: show the result.
                val ended = running?.takeIf { session == null && Clock.System.now().toEpochMilliseconds() >= it.endsAtMs }
                    // Stopped in its very last moment: nothing to celebrate.
                    ?.takeIf { sessions.getById(it.id)?.status == SessionStatus.COMPLETED }
                running = null
                val here = navController.currentDestination ?: return@collectLatest
                val showsItself = here.hasRoute(TimerSessionRoute::class) || here.hasRoute(TimerStrictRoute::class) ||
                    here.hasRoute(CelebrateRoute::class) || here.hasRoute(NewGoalRoute::class)
                if (ended == null || showsItself) return@collectLatest
                // Or it ended in the background with no screen at all; then celebrate here.
                if (!navController.popBackStack(TimerSessionRoute, inclusive = false) && ended.phase == SessionPhase.FOCUS) {
                    onCelebrate(ended.id, ended.goalId)
                }
                return@collectLatest
            }
            running = session
            while (Clock.System.now().toEpochMilliseconds() < session.endsAtMs) delay(500)
            // A screen opened while the app is hidden doesn't start, so it couldn't finish anything.
            lifecycle.currentStateFlow.first { it.isAtLeast(Lifecycle.State.STARTED) }
            val here = navController.currentDestination
            // A half-typed goal is worth more than the celebration; the session still ends by itself.
            if (here?.hasRoute(TimerSessionRoute::class) == false && !here.hasRoute(TimerStrictRoute::class) &&
                !here.hasRoute(NewGoalRoute::class)
            ) {
                // Return to the screen that is already open below (the sound mixer, say) if there is one;
                // recreating it would cancel the view model halfway through finishing the session.
                if (!navController.popBackStack(TimerSessionRoute, inclusive = false)) {
                    navController.navigate(TimerSessionRoute) { popUpTo(TimerTabRoute) }
                }
            }
        }
    }

    val colors = PomtomTheme.colors
    val backdrop = Brush.verticalGradient(colors.backdrop.ifEmpty { listOf(colors.bg0, colors.bg0) })
    val gesture = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    WithWindowMetrics { metrics ->
        // Sideways there is no height to spare, so the tabs stand on the left instead.
        val rail = metrics.isLandscape
        val sideInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Start)
        val beside = if (rail && showShell) {
            Modifier.windowInsetsPadding(sideInsets).padding(start = BAR_HEIGHT + BAR_MARGIN * 2)
        } else Modifier
        Box(Modifier.fillMaxSize().background(backdrop)) {
            CompositionLocalProvider(LocalBarSpace provides if (rail) gesture else BAR_HEIGHT + BAR_MARGIN * 2 + gesture) {
                NavHost(
                    navController = navController,
                    startDestination = startDestination,
                    modifier = Modifier.fillMaxSize().then(beside),
                ) {
                    composable<OnboardingRoute> {
                        OnboardingScreen(
                            onComplete = {
                                navController.navigate(TimerTabRoute) {
                                    popUpTo(OnboardingRoute) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                        )
                    }
                    composable<TimerTabRoute> {
                        TimerTabHost(
                            onOpenAudioMixer = { navController.navigate(AudioMixerRoute) },
                            onOpenGoals = { openTab(GoalsTabRoute) },
                            onCreateGoal = { navController.navigate(NewGoalRoute) },
                            // Strict navigates via the OUTER nav controller so the route
                            // sits at the top of the outer back stack — that's what makes
                            // shouldShowAppShell() see TimerStrictRoute as the current
                            // destination and hide the bottom nav.
                            onOpenStrict = { _ -> navController.navigate(TimerStrictRoute) { launchSingleTop = true } },
                            onOpenSession = { _ -> navController.navigate(TimerSessionRoute) { launchSingleTop = true } },
                        )
                    }
                    composable<TimerSessionRoute> {
                        SessionRunningScreen(
                            onBack = { navController.popBackStack(TimerTabRoute, inclusive = false) },
                            onCelebrate = onCelebrate,
                            onOpenAudioMixer = { navController.navigate(AudioMixerRoute) },
                        )
                    }
                    composable<TimerStrictRoute> {
                        StrictScreen(
                            // Explicit pop target so an emergency exit always lands on the
                            // Timer tab's home — never on whatever happened to be one
                            // entry deeper in the back stack. inclusive=false keeps
                            // TimerTabRoute itself.
                            onExit = { left ->
                                leftAfterMs = left
                                navController.popBackStack(TimerTabRoute, inclusive = false)
                            },
                            onCelebrate = onCelebrate,
                        )
                    }
                    composable<GoalsTabRoute> {
                        GoalsTabHost(onCreate = { navController.navigate(NewGoalRoute) })
                    }
                    composable<NewGoalRoute> {
                        NewGoalScreen(onBack = { navController.popBackStack() })
                    }
                    composable<StatsTabRoute> { StatsTabHost() }
                    composable<YouTabRoute> { SettingsScreen() }
                    composable<AudioMixerRoute> { AudioMixerScreen(onClose = { navController.popBackStack() }) }
                    composable<CelebrateRoute> { entry ->
                        val args: CelebrateRoute = entry.toRoute()
                        CelebrateScreen(
                            sessionId = args.sessionId,
                            goalId = args.goalId,
                            onStartBreak = {
                                navController.navigate(TimerSessionRoute) { popUpTo(TimerTabRoute) }
                            },
                            onClose = {
                                navController.popBackStack(TimerTabRoute, inclusive = false)
                            },
                            onSetNextGoal = {
                                // First drop this screen, or the Timer tab would bring it back.
                                navController.popBackStack(TimerTabRoute, inclusive = false)
                                openTab(GoalsTabRoute)
                            },
                        )
                    }
                }
            }
            if (showShell) {
                TabBar(
                    current = currentDestination,
                    rail = rail,
                    modifier = if (rail) Modifier.align(Alignment.CenterStart).windowInsetsPadding(sideInsets) else Modifier.align(Alignment.BottomCenter),
                    onSelect = openTab,
                )
            }
        }
    }
}

@Composable
private fun TimerTabHost(
    onOpenAudioMixer: () -> Unit,
    onOpenGoals: () -> Unit,
    onCreateGoal: () -> Unit,
    onOpenSession: (sessionId: String) -> Unit,
    onOpenStrict: (sessionId: String) -> Unit,
) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = TimerHomeRoute) {
        timerGraph(
            onOpenAudioMixer = onOpenAudioMixer,
            onOpenGoals = onOpenGoals,
            onCreateGoal = onCreateGoal,
            onOpenSession = onOpenSession,
            onOpenStrict = onOpenStrict,
        )
    }
}

@Composable
private fun GoalsTabHost(onCreate: () -> Unit) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = GoalsListRoute) { goalsGraph(onCreate) }
}

@Composable
private fun StatsTabHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = StatsHomeRoute) {
        statsGraph(navController = navController)
    }
}

private val BAR_HEIGHT = 64.dp
private val BAR_MARGIN = 10.dp

/** Floats over the bottom of the screen, which keeps [LocalBarSpace] free at its end, or stands beside it as a [rail]. */
@Composable
private fun TabBar(current: NavDestination?, rail: Boolean, modifier: Modifier, onSelect: (Any) -> Unit) {
    val items = listOf(
        BottomNavItem("Timer", Icons.Rounded.Timer, TimerTabRoute),
        BottomNavItem("Goals", Icons.Rounded.TrackChanges, GoalsTabRoute),
        BottomNavItem("Stats", Icons.Rounded.BarChart, StatsTabRoute),
        BottomNavItem("Settings", Icons.Rounded.Tune, YouTabRoute),
    )
    val look = Modifier
        .shadow(10.dp, CircleShape, spotColor = Color.Black.copy(alpha = 0.35f), ambientColor = Color.Transparent)
        .softCard(CircleShape)
    val tab: @Composable (BottomNavItem) -> Unit = { item ->
        BottomNavTab(item, active = current?.hasRoute(item.route::class) == true, rail = rail) { onSelect(item.route) }
    }
    if (rail) {
        Column(
            modifier.padding(start = BAR_MARGIN).then(look).width(BAR_HEIGHT).padding(7.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) { items.forEach { tab(it) } }
        return
    }
    Row(
        modifier
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = BAR_MARGIN)
            .widthIn(max = 480.dp)
            .fillMaxWidth()
            .then(look)
            .height(BAR_HEIGHT)
            .padding(7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Like Android's own tab bar: labels stop growing at 1.3x so the bar keeps its height.
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(1.3f))) {
            items.forEach { tab(it) }
        }
    }
}

private data class BottomNavItem(val label: String, val icon: ImageVector, val route: Any)

@Composable
private fun BottomNavTab(item: BottomNavItem, active: Boolean, rail: Boolean, onClick: () -> Unit) {
    val colors = PomtomTheme.colors
    // Night uses its warm light, day its ink.
    val fill = if (colors.sky) colors.amber else colors.ink
    val content = if (!active) colors.ink2 else if (colors.sky) colors.onAccent else colors.surface
    Row(
        Modifier
            .clip(CircleShape)
            .then(if (active) Modifier.background(fill) else Modifier)
            .selectable(selected = active, role = Role.Tab, onClick = onClick)
            .then(if (rail) Modifier.size(BAR_HEIGHT - 14.dp) else Modifier.fillMaxHeight().padding(horizontal = 11.dp))
            .semantics { if (rail || !active) contentDescription = item.label },
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(item.icon, contentDescription = null, tint = content)
        if (active && !rail) Text(item.label, maxLines = 1, softWrap = false, style = PomtomTheme.typography.label, color = content)
    }
}

private fun shouldShowAppShell(destination: NavDestination?): Boolean {
    if (destination == null) return true
    val hidden = listOf(TimerSessionRoute, TimerStrictRoute, AudioMixerRoute, NewGoalRoute, OnboardingRoute)
    val celebrateHidden = destination.hasRoute(CelebrateRoute::class)
    return !celebrateHidden && hidden.none { destination.hasRoute(it::class) }
}
