package io.github.skavos.calmlauncher.data.focus

import androidx.compose.runtime.Immutable

/** A focus group the person set up in Curbox. */
@Immutable
data class CurboxGroup(val id: String, val name: String, val canEndEarly: Boolean)

/** What Calm can do with Curbox right now. */
sealed interface CurboxStatus {
    /** Curbox is not installed (or too old to have the API). */
    data object NotInstalled : CurboxStatus

    /** Installed, but Calm is not allowed yet (or access was revoked in Curbox). */
    data object NotAllowed : CurboxStatus

    data class Ready(val groups: List<CurboxGroup>) : CurboxStatus
}

/**
 * Curbox's local API (on-device Binder, no network). Curbox does the hard blocking:
 * apps, websites and Shorts of the chosen focus group; Calm only starts and reads it.
 */
interface CurboxFocus {
    suspend fun status(): CurboxStatus

    /** Asks for a focus session of [groupId] that ends at [endsAtMillis]; null if Curbox took it. */
    suspend fun start(groupId: String, endsAtMillis: Long): CurboxProblem?

    /** Ends the running session; false if Curbox refused (group set to "no early exit"). */
    suspend fun stop(): Boolean

    /** End of the running Curbox session in epoch millis, 0 if none, null if unknown. */
    suspend fun activeUntil(): Long?
}

/** Why Curbox does not (or may not) block along; each has its own sentence and its own way out. */
enum class CurboxProblem {
    NotInstalled,

    /** Calm may not steer Curbox (any more). */
    NotAllowed,

    /** The chosen group no longer exists in Curbox. */
    GroupGone,

    /** Curbox answered with a refusal, or took the session and then did not run it. */
    NotStarted,

    /** No answer: whether its session still runs cannot be told. */
    NoAnswer,
}

/** Without Curbox (and in tests): Calm's own focus only. */
object NoCurbox : CurboxFocus {
    override suspend fun status(): CurboxStatus = CurboxStatus.NotInstalled
    override suspend fun start(groupId: String, endsAtMillis: Long) = CurboxProblem.NotInstalled
    override suspend fun stop() = true
    override suspend fun activeUntil(): Long? = null
}
