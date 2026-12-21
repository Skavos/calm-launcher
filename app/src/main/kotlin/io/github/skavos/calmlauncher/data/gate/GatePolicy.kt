package io.github.skavos.calmlauncher.data.gate

import io.github.skavos.calmlauncher.data.rest.NightRest
import io.github.skavos.calmlauncher.data.rest.RestPhase
import io.github.skavos.calmlauncher.data.settings.LauncherSettings

/** Why the pause appears; decides its wording. */
enum class GateReason { Distracting, Night, Morning, Focus }

/**
 * The rule for launches from Calm:
 * - during Nachtruhe and the first half hour after waking, every app except the always
 *   allowed and the essential ones (phone, Calm, settings) gets the pause;
 * - otherwise only distracting apps do.
 * - during a focus session distracting apps get the pause without "Trotzdem öffnen".
 * The accessibility catch-all only ever stops distracting apps (see AppContainer).
 */
object GatePolicy {

    fun reasonFor(
        packageName: String,
        settings: LauncherSettings,
        minuteOfDay: Int,
        isEssential: (String) -> Boolean,
        focusActive: Boolean = false,
    ): GateReason? {
        val phase = if (settings.nightRestEnabled) {
            NightRest.phaseAt(minuteOfDay, settings.bedtimeMinute, settings.wakeMinute)
        } else {
            RestPhase.None
        }
        val restricted = packageName !in settings.alwaysAllowedPackages && !isEssential(packageName)
        return when {
            focusActive && packageName in settings.distractingPackages -> GateReason.Focus
            phase == RestPhase.Night && restricted -> GateReason.Night
            phase == RestPhase.Morning && restricted -> GateReason.Morning
            packageName in settings.distractingPackages -> GateReason.Distracting
            else -> null
        }
    }

    /**
     * The time the pause names: wake-up at night, the end of the morning half hour after it,
     * the end of the session during focus ([focusEndMinute], minute of the day).
     */
    fun untilFor(reason: GateReason, settings: LauncherSettings, focusEndMinute: Int? = null): String? = when (reason) {
        GateReason.Night -> NightRest.format(settings.wakeMinute)
        GateReason.Morning -> NightRest.format(settings.wakeMinute + NightRest.MORNING_MINUTES)
        GateReason.Focus -> focusEndMinute?.let(NightRest::format)
        GateReason.Distracting -> null
    }
}
