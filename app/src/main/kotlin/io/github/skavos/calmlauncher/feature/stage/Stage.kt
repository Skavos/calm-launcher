package io.github.skavos.calmlauncher.feature.stage

import androidx.activity.BackEventCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.skavos.calmlauncher.core.designsystem.CalmTheme
import io.github.skavos.calmlauncher.core.designsystem.Dimens
import io.github.skavos.calmlauncher.core.designsystem.LocalScenery
import io.github.skavos.calmlauncher.core.designsystem.Palette
import io.github.skavos.calmlauncher.core.designsystem.Scenery
import io.github.skavos.calmlauncher.core.gesture.SwipeClassifier
import io.github.skavos.calmlauncher.core.gesture.SwipeDirection
import io.github.skavos.calmlauncher.core.motion.Spring
import io.github.skavos.calmlauncher.core.motion.progress
import io.github.skavos.calmlauncher.core.motion.rubberBand
import io.github.skavos.calmlauncher.core.motion.runSprings
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.gate.GateGrace
import io.github.skavos.calmlauncher.feature.gate.Breath
import io.github.skavos.calmlauncher.feature.gate.BreatheWhile
import io.github.skavos.calmlauncher.feature.gate.GateSea
import io.github.skavos.calmlauncher.feature.gate.GateSky
import io.github.skavos.calmlauncher.feature.gate.Pause
import io.github.skavos.calmlauncher.feature.home.EventUi
import io.github.skavos.calmlauncher.feature.home.FavoriteUi
import io.github.skavos.calmlauncher.feature.home.HomeActions
import io.github.skavos.calmlauncher.feature.home.HomeSea
import io.github.skavos.calmlauncher.feature.home.HomeSky
import io.github.skavos.calmlauncher.feature.home.HomeUiState
import io.github.skavos.calmlauncher.feature.home.StageClock
import io.github.skavos.calmlauncher.feature.search.SearchActions
import io.github.skavos.calmlauncher.feature.search.SearchField
import io.github.skavos.calmlauncher.feature.search.SearchSea
import io.github.skavos.calmlauncher.feature.search.SearchUiState
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow

/** What the stage itself asks for, apart from apps and entries. */
@Immutable
class StageActions(
    /** Left, right or down; up is the search and stays on the stage. */
    val onSwipe: (SwipeDirection) -> Unit = {},
    val onLongPress: () -> Unit = {},
    val onDoubleTap: () -> Unit = {},
    val onQueryChange: (String) -> Unit = {},
    val onGo: () -> Unit = {},
    /** "Zurück zum Alltag" or "Handy weglegen". */
    val onPauseLeft: () -> Unit = {},
    /** The system's back during the pause: back, but never a locked phone. */
    val onPauseBack: () -> Unit = onPauseLeft,
    val onOpenAnyway: () -> Unit = {},
)

/**
 * Home, search, the breathing pause and the pages as one continuous picture: a sky to read, a
 * sea to act in and a horizon that moves between them. Nothing is replaced, so every movement
 * can be caught, turned round or overtaken. Stateless apart from what a finger is doing.
 */
@Composable
fun Stage(
    stage: StageState,
    home: HomeUiState,
    search: SearchUiState,
    query: String,
    pause: Pause?,
    showDefaultHomeHint: Boolean,
    homeActions: HomeActions,
    searchActions: SearchActions,
    actions: StageActions,
    modifier: Modifier = Modifier,
    /** Settings, collected notifications, related apps; null while there is none. */
    page: (@Composable () -> Unit)? = null,
    /** Drawn above everything, e.g. the offer to undo. */
    overlay: @Composable BoxScope.(StageScene) -> Unit = {},
) {
    val colors = LocalScenery.current
    val haptics = LocalHapticFeedback.current
    val keyboard = rememberKeyboard()
    val menu = remember(stage, haptics) { HoldMenuState(stage, haptics) }

    Move(stage)
    BreatheWhile(pause.takeIf { stage.place == Place.Gate })
    LaunchedEffect(stage.place) { menu.close() }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val metrics = rememberStageMetrics(maxWidth, maxHeight)
        val light = rememberStageLight(colors)
        val scene = remember(stage, menu, metrics, keyboard, pause) { StageScene(stage, menu, metrics, keyboard) { pause.breathLevel() } }
        val focusRequester = remember { FocusRequester() }
        val focusManager = LocalFocusManager.current
        val softKeyboard = LocalSoftwareKeyboardController.current
        LaunchedEffect(stage.place) {
            if (stage.place == Place.Search) {
                focusRequester.requestFocus()
            } else {
                softKeyboard?.hide()
                focusManager.clearFocus()
            }
        }
        StageBack(stage, menu, actions)

        Box(Modifier.fillMaxSize().fadeAfterCut(scene, light, home.focusLeft)) {
            WithStageFontScale {
                Box(Modifier.fillMaxSize().stageGestures(scene, actions)) {
                    FreeSpace(stage, actions)
                    Box(Modifier.fillMaxSize().sky(scene, light)) {
                        HomeSky(home, homeActions, scene, colors)
                        if (pause != null && stage.isGateShown) GateSky(pause, scene, colors)
                    }
                    Box(Modifier.fillMaxSize().sea(scene, light, home.focusLeft)) {
                        SearchSea(
                            state = search,
                            actions = searchActions,
                            scene = scene,
                            menu = menu,
                            colors = colors,
                            onBrowse = {
                                softKeyboard?.hide()
                                focusManager.clearFocus()
                            },
                        )
                        HomeSea(home, showDefaultHomeHint, homeActions, scene, menu, colors)
                        SearchField(
                            query = query,
                            onQueryChange = actions.onQueryChange,
                            onGo = actions.onGo,
                            onOpen = { stage.openSearch() },
                            focusRequester = focusRequester,
                            scene = scene,
                            colors = colors,
                        )
                        if (pause != null && stage.isGateShown) GateSea(pause, actions, scene, colors)
                        HoldMenuLayer(menu, scene, colors)
                    }
                }
            }
            if (page != null && stage.isPageShown) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = progress(stage.page.value, 0.35f, 0.95f)
                            translationY = ((1 - stage.page.value) * 56).dp.toPx()
                        },
                ) { CompositionLocalProvider(LocalStageMetrics provides metrics, content = page) }
            }
            overlay(scene)
        }
    }
}

/**
 * The pause alone, for an app that was opened past Calm: the same picture as on the [Stage],
 * without composing home and search while someone waits for it.
 */
@Composable
fun PauseStage(stage: StageState, pause: Pause, time: String, actions: StageActions, modifier: Modifier = Modifier) {
    val colors = LocalScenery.current
    val haptics = LocalHapticFeedback.current
    val menu = remember(stage, haptics) { HoldMenuState(stage, haptics) }
    Move(stage)
    BreatheWhile(pause)
    BackHandler { actions.onPauseBack() }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val metrics = rememberStageMetrics(maxWidth, maxHeight)
        val light = rememberStageLight(colors)
        val scene = remember(stage, menu, metrics, pause) { StageScene(stage, menu, metrics, Keyboard.None) { pause.breathLevel() } }
        WithStageFontScale {
            Box(Modifier.fillMaxSize().sky(scene, light)) {
                StageClock(time, scene, Color(colors.onSky))
                GateSky(pause, scene, colors)
            }
            Box(Modifier.fillMaxSize().sea(scene, light, focusLeft = null)) {
                GateSea(pause, actions, scene, colors)
            }
        }
    }
}

@Composable
private fun rememberStageLight(colors: Scenery): StageLight {
    val density = LocalDensity.current.density
    return remember(colors, density) { StageLight(colors, density) }
}

/** Keeps the springs running, and still where the system's animations are switched off. */
@Composable
private fun Move(stage: StageState) {
    LaunchedEffect(stage) { runSprings(stage.springs) }
    LaunchedEffect(stage) {
        val scale = currentCoroutineContext()[MotionDurationScale] ?: return@LaunchedEffect
        snapshotFlow { scale.scaleFactor }.collect { stage.reducedMotion = it == 0f }
    }
}

/** Also read while the pause closes, so that the sky does not jump. During focus nobody breathes. */
private fun Pause?.breathLevel(): Float = this?.takeUnless { it.isClosed }?.let { Breath.level(it.elapsedMillis) } ?: 0f

/**
 * Names and numbers of the stage have their fixed places: beyond 150 % they would leave them.
 * Pages reflow and keep the full size.
 */
@Composable
private fun WithStageFontScale(content: @Composable () -> Unit) {
    val full = LocalDensity.current
    val density = remember(full) { Density(full.density, full.fontScale.coerceAtMost(LARGEST_FONT_SCALE)) }
    CompositionLocalProvider(LocalDensity provides density, content = content)
}

/** Nothing is here but gestures: double tap locks, a long press opens the settings. */
@Composable
private fun FreeSpace(stage: StageState, actions: StageActions) {
    val current by rememberUpdatedState(actions)
    val haptics = LocalHapticFeedback.current
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(stage) {
                detectTapGestures(
                    onDoubleTap = { if (stage.place == Place.Home) current.onDoubleTap() },
                    onLongPress = {
                        if (stage.place == Place.Home) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            current.onLongPress()
                        }
                    },
                )
            },
    )
}

/** The system's back gesture moves the same horizon as the finger does. */
@Composable
private fun StageBack(stage: StageState, menu: HoldMenuState, actions: StageActions) {
    // Back on the home screen has nowhere to go: consume it.
    BackHandler(enabled = stage.place == Place.Home) {}
    BackHandler(enabled = stage.place == Place.Gate) { actions.onPauseBack() }
    PeekBack(enabled = stage.place == Place.Search, spring = stage.pull, onBack = { stage.goHome() }, onStay = { stage.openSearch(0f) })
    PeekBack(enabled = stage.place == Place.Page, spring = stage.page, onBack = { stage.goHome() }, onStay = { stage.openPage() })
    BackHandler(enabled = menu.isOpen) { menu.close() }
}

@Composable
private fun PeekBack(enabled: Boolean, spring: Spring, onBack: () -> Unit, onStay: () -> Unit) {
    PredictiveBackHandler(enabled = enabled) { progress: Flow<BackEventCompat> ->
        try {
            progress.collect { spring.hold(1 - it.progress * PEEK) }
            onBack()
        } catch (e: CancellationException) {
            onStay()
            throw e
        }
    }
}

/**
 * Swipes on home and the way back from search. Sits outside everything and only acts on what
 * nobody inside has taken, so a row opens, a list scrolls and a menu slides undisturbed.
 */
@Composable
private fun Modifier.stageGestures(scene: StageScene, actions: StageActions): Modifier {
    val current by rememberUpdatedState(actions)
    val stage = scene.stage
    return pointerInput(scene) {
        val travel = scene.metrics.travel.dp.toPx()
        val minSwipe = Dimens.MinSwipeDistance.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val startedAtHome = stage.place == Place.Home
            if (scene.menu.isOpen || !(startedAtHome || stage.place == Place.Search)) return@awaitEachGesture
            val tracker = VelocityTracker()
            tracker.addPointerInputChange(down)
            var axis: Orientation? = null
            var base = 0f
            var origin = Offset.Zero
            while (true) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                if (change.isConsumed && axis == null) return@awaitEachGesture
                tracker.addPointerInputChange(change)
                val total = change.position - down.position
                if (axis == null && change.pressed && total.getDistance() > viewConfiguration.touchSlop) {
                    axis = if (abs(total.y) >= abs(total.x)) Orientation.Vertical else Orientation.Horizontal
                    if (axis == Orientation.Horizontal && !startedAtHome) return@awaitEachGesture
                    // Caught wherever it is at this moment, also in the middle of a movement.
                    base = stage.pull.value
                    origin = total
                }
                val moved = total - origin
                if (change.pressed) {
                    when (axis) {
                        Orientation.Vertical -> stage.drag(base - moved.y / travel, scene.metrics.travel)
                        Orientation.Horizontal -> stage.tugX.hold(rubberBand(moved.x.toDp().value, TUG, TUG_SOFTNESS))
                        null -> Unit
                    }
                    if (axis != null) change.consume()
                    continue
                }
                if (axis == null) break
                change.consume()
                val isTugged = stage.tugX.value != 0f || stage.tugY.value != 0f
                stage.go(stage.tugX, 0f, 0f)
                stage.go(stage.tugY, 0f, 0f)
                if (axis == Orientation.Vertical && !(startedAtHome && isTugged)) {
                    stage.letGo(-tracker.calculateVelocity().y / travel)
                } else {
                    SwipeClassifier.classify(total.x, total.y, minSwipe)
                        ?.takeUnless { it == SwipeDirection.Up }
                        ?.let { current.onSwipe(it) }
                }
                break
            }
        }
    }
}

/** [to] below 0: pulled down at home, where only the notification shade is left to open. */
private fun StageState.drag(to: Float, travel: Float) {
    if (to < 0f) {
        pull.hold(0f)
        tugY.hold(rubberBand(-to * travel, TUG, TUG_SOFTNESS))
    } else {
        tugY.hold(0f)
        pull.hold(pulled(0f, to))
    }
}

private const val LARGEST_FONT_SCALE = 1.5f
private const val PEEK = 0.22f
private const val TUG = 26f
private const val TUG_SOFTNESS = 90f

@Composable
private fun StagePreview(place: Place, pause: Pause? = null) {
    CalmTheme(Palette.Day) {
        Stage(
            stage = remember { StageState(place) },
            home = HomeUiState(
                time = "13:12",
                date = "Donnerstag, 14. Januar",
                favorites = listOf("Telefon", "Kalender", "Karten", "Kamera").map { FavoriteUi(AppKey.of("preview.$it", "Main", 0), it) },
                nextEvent = EventUi("15:00", "Referat besprechen"),
                screenTime = "1 Std. 5 Min.",
                isLoaded = true,
            ),
            search = SearchUiState.Initial,
            query = "",
            pause = pause,
            showDefaultHomeHint = false,
            homeActions = HomeActions(),
            searchActions = SearchActions(),
            actions = StageActions(),
        )
    }
}

@Preview(widthDp = 384, heightDp = 832)
@Composable
private fun HomePreview() = StagePreview(Place.Home)

@Preview(widthDp = 384, heightDp = 832)
@Composable
private fun PausePreview() = StagePreview(Place.Gate, remember { Pause("preview", "Clips", GateGrace({ 0L })) })
