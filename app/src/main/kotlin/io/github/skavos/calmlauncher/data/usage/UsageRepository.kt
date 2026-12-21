package io.github.skavos.calmlauncher.data.usage

interface UsageRepository {

    /** Whether the user granted usage access (PACKAGE_USAGE_STATS via app ops). */
    fun hasPermission(): Boolean

    /** Today's usage, or null without permission. Never regresses to 0 while locked. */
    suspend fun today(): UsageSnapshot?
}
