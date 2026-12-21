package io.github.skavos.calmlauncher.data.apps

/**
 * Stable, persistable identity of a launchable activity in a specific user profile:
 * `package/activity#userSerial`. The serial number (not the UserHandle) survives reboots.
 * Pinned shortcuts (web apps added from a browser) use `package/shortcut:id#userSerial`;
 * a class name can never contain ':', so the two never collide.
 */
@JvmInline
value class AppKey(val value: String) {

    val packageName: String get() = value.substringBefore('/')
    val activityName: String get() = value.substringAfter('/').substringBeforeLast('#')
    val userSerial: Long? get() = value.substringAfterLast('#', missingDelimiterValue = "").toLongOrNull()

    val isShortcut: Boolean get() = activityName.startsWith(SHORTCUT_PREFIX)

    /** The shortcut id of a pinned shortcut, null for an app. */
    val shortcutId: String? get() = activityName.takeIf { isShortcut }?.removePrefix(SHORTCUT_PREFIX)

    companion object {
        private const val SHORTCUT_PREFIX = "shortcut:"

        fun of(packageName: String, activityName: String, userSerial: Long): AppKey =
            AppKey("$packageName/$activityName#$userSerial")

        fun ofShortcut(packageName: String, shortcutId: String, userSerial: Long): AppKey =
            of(packageName, SHORTCUT_PREFIX + shortcutId, userSerial)
    }
}
