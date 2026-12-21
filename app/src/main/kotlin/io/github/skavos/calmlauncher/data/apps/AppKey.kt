package io.github.skavos.calmlauncher.data.apps

/**
 * Stable, persistable identity of a launchable activity in a specific user profile:
 * `package/activity#userSerial`. The serial number (not the UserHandle) survives reboots.
 */
@JvmInline
value class AppKey(val value: String) {

    val packageName: String get() = value.substringBefore('/')
    val activityName: String get() = value.substringAfter('/').substringBeforeLast('#')
    val userSerial: Long? get() = value.substringAfterLast('#', missingDelimiterValue = "").toLongOrNull()

    companion object {
        fun of(packageName: String, activityName: String, userSerial: Long): AppKey =
            AppKey("$packageName/$activityName#$userSerial")
    }
}
