package io.github.skavos.calmlauncher.data.usage

/** Minimal, Android-free view of a UsageEvents.Event. */
data class UsageEventLite(
    val packageName: String,
    val className: String,
    val type: Type,
    val timeMillis: Long,
) {
    enum class Type { Resumed, Paused, ScreenOff }
}

object UsageAggregator {

    /**
     * Sums foreground time per package between [fromMillis] and [toMillis]. A package counts as
     * foreground while at least one of its activities is resumed, so activity hand-overs inside
     * one app are never double counted. Screen-off ends every open interval. [excluded]
     * packages (the launcher itself, System UI) are left out.
     */
    fun foregroundMillis(
        events: List<UsageEventLite>,
        fromMillis: Long,
        toMillis: Long,
        excluded: Set<String> = emptySet(),
    ): Map<String, Long> {
        val resumed = HashMap<String, MutableSet<String>>()
        val since = HashMap<String, Long>()
        val totals = HashMap<String, Long>()

        fun close(packageName: String, at: Long) {
            val start = since.remove(packageName) ?: return
            val duration = at.coerceAtMost(toMillis) - start.coerceAtLeast(fromMillis)
            if (duration > 0) totals[packageName] = (totals[packageName] ?: 0L) + duration
        }

        for (event in events.sortedBy { it.timeMillis }) {
            when (event.type) {
                UsageEventLite.Type.Resumed -> {
                    val activities = resumed.getOrPut(event.packageName) { HashSet() }
                    if (activities.isEmpty()) since[event.packageName] = event.timeMillis
                    activities += event.className
                }
                UsageEventLite.Type.Paused -> {
                    val activities = resumed[event.packageName] ?: continue
                    activities -= event.className
                    if (activities.isEmpty()) close(event.packageName, event.timeMillis)
                }
                UsageEventLite.Type.ScreenOff -> {
                    since.keys.toList().forEach { close(it, event.timeMillis) }
                    resumed.clear()
                }
            }
        }
        since.keys.toList().forEach { close(it, toMillis) }
        return totals.filterKeys { it !in excluded }
    }
}
