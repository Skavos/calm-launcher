package io.github.skavos.calmlauncher.core.time

import java.time.Duration
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow

/**
 * Emits the current time immediately and then exactly at every minute boundary.
 * [now] is read on every tick, so time-zone and clock changes are picked up.
 */
fun minuteTicks(now: () -> LocalDateTime): Flow<LocalDateTime> = flow {
    while (true) {
        val current = now()
        emit(current)
        val nextMinute = current.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)
        delay(Duration.between(current, nextMinute).toMillis().coerceAtLeast(1L))
    }
}

/**
 * The same, but looks at the clock again with every [returns]. The wait for the next minute
 * neither runs on while the phone sleeps nor notices a changed clock: without this, coming back
 * could show the old time for up to a minute.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun minuteTicks(returns: Flow<Any>, now: () -> LocalDateTime): Flow<LocalDateTime> = returns.flatMapLatest { minuteTicks(now) }
