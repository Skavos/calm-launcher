package io.github.skavos.calmlauncher.feature.stage

import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.skavos.calmlauncher.core.motion.Spring
import kotlin.math.abs

/** What the person is doing; the springs may still be on their way there. */
enum class Place { Home, Search, Gate, Page }

/**
 * Home, search, the breathing pause and the pages are one picture with one horizon. This holds
 * where it is and where it is going. Every movement can be caught, turned round or overtaken at
 * any time; [place] changes at once, so taps never wait for a movement to end.
 */
@Stable
class StageState(initial: Place = Place.Home) {

    /** 0 = home, 1 = search. */
    val pull = Spring(if (initial == Place.Search) 1f else 0f, response = 0.34f)
    val gate = Spring(if (initial == Place.Gate) 1f else 0f, response = 0.42f)
    val page = Spring(if (initial == Place.Page) 1f else 0f, response = 0.36f)
    val menu = Spring(response = 0.26f, damping = 0.86f)

    /** Menu entries taking the place of others ("Bearbeiten"). */
    val swap = Spring(1f, response = 0.22f)

    /** The tug of a side swipe and of pulling down, in dp. */
    val tugX = Spring(response = 0.3f, rest = REST_DP)
    val tugY = Spring(response = 0.3f, rest = REST_DP)

    /** Room for a second line above six favourites, in dp. */
    val raise = Spring(response = 0.34f, rest = REST_DP)

    /** "Trotzdem öffnen" rising after the breath. */
    val through = Spring(response = 0.3f)

    /** Cross-fade instead of movement when animations are switched off: 1 = just cut. */
    val cut = Spring(response = 0.24f)

    val springs = listOf(pull, gate, page, menu, swap, tugX, tugY, raise, through, cut)

    var place by mutableStateOf(initial)
        private set

    /** Animations are switched off in the system: nothing travels, pictures cross-fade. */
    var reducedMotion = false

    /** Something was opened from here; what is on screen stays until the app covers it. */
    var isLeaving = false
        private set

    val isHomeShown by derivedStateOf { pull.value < 0.4f && gate.value < 0.4f && page.value < 0.4f }

    /** Also while the list is being pulled all the way down: a layer that is taken away loses its finger. */
    val isSearchShown by derivedStateOf { (place == Place.Search || pull.value > 0.3f) && gate.value < 0.4f && page.value < 0.6f }
    val isGateShown by derivedStateOf { place == Place.Gate || gate.value > 0.001f }
    val isPageShown by derivedStateOf { place == Place.Page || page.value > 0.001f }

    fun openSearch(velocity: Float = pull.velocity) {
        place = Place.Search
        isLeaving = false
        go(pull, 1f, velocity)
        go(page, 0f)
    }

    fun openGate() {
        place = Place.Gate
        isLeaving = false
        through.snap(0f)
        go(gate, 1f)
        go(page, 0f)
    }

    fun openPage() {
        place = Place.Page
        isLeaving = false
        go(page, 1f)
        go(pull, 0f)
        go(gate, 0f)
    }

    fun goHome(velocity: Float = pull.velocity) {
        place = Place.Home
        isLeaving = false
        go(pull, 0f, velocity)
        go(gate, 0f)
        go(page, 0f)
        go(through, 0f)
    }

    /** The finger lets go of the horizon: where its swing would carry it decides, not only where it is. */
    fun letGo(velocity: Float): Place {
        val end = pull.value + velocity * SWING_SECONDS
        if (end > 0.5f) openSearch(velocity) else goHome(velocity)
        return place
    }

    fun onAppStarted() {
        isLeaving = true
    }

    /** There at once, without a movement: nobody is looking, or the same picture was already there. */
    fun snapTo(place: Place) {
        isLeaving = false
        this.place = place
        springs.forEach { if (it !== raise && it !== swap) it.snap(0f) }
        when (place) {
            Place.Home -> Unit
            Place.Search -> pull.snap(1f)
            Place.Gate -> gate.snap(1f)
            Place.Page -> page.snap(1f)
        }
    }

    fun go(spring: Spring, target: Float, velocity: Float = spring.velocity) {
        if (!reducedMotion) {
            spring.to(target, velocity)
            return
        }
        if (abs(spring.value - target) > 0.01f) {
            cut.snap(1f)
            cut.to(0f, 0f)
        }
        spring.snap(target)
    }

    private companion object {
        const val SWING_SECONDS = 0.16f
        const val REST_DP = 0.1f
    }
}

/** Beyond its ends the horizon still follows, but reluctantly. */
fun pulled(from: Float, fingerUp: Float): Float {
    val x = from + fingerUp
    return when {
        x > 1f -> 1f + (x - 1f) * RELUCTANCE
        x < 0f -> x * RELUCTANCE
        else -> x
    }
}

private const val RELUCTANCE = 0.18f
