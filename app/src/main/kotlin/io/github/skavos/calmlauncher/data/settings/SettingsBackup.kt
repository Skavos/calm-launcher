package io.github.skavos.calmlauncher.data.settings

import io.github.skavos.calmlauncher.data.apps.AppKey
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Human-readable JSON backup of all settings, written and read through the system file picker
 * (the user decides where it goes; Calm itself has no network access). Unknown fields are
 * ignored so that older versions can read newer files.
 */
object SettingsBackup {

    private const val FORMAT = "calm-settings"
    const val VERSION = 1
    private const val DAY = 24 * 60
    private const val MAX_FOCUS_MINUTES = 24 * 60

    fun encode(settings: LauncherSettings): String {
        val json = JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("favorites", JSONArray(settings.favorites.map { it.value }))
            .put("swipeLeft", settings.swipeLeft?.value ?: JSONObject.NULL)
            .put("swipeRight", settings.swipeRight?.value ?: JSONObject.NULL)
            .put(
                "tools",
                JSONObject().apply {
                    settings.tools.toSortedMap(compareBy { it.value }).forEach { (favorite, tools) ->
                        put(favorite.value, JSONArray(tools.map { it.value }))
                    }
                },
            )
            .put("distractingPackages", JSONArray(settings.distractingPackages.sorted()))
            .put("collectedPackages", JSONArray(settings.collectedPackages.sorted()))
            .put("hiddenApps", JSONArray(settings.hiddenApps.map { it.value }.sorted()))
            .put(
                "customLabels",
                JSONObject().apply {
                    settings.customLabels.toSortedMap(compareBy { it.value }).forEach { (app, label) -> put(app.value, label) }
                },
            )
            .put("nightRestEnabled", settings.nightRestEnabled)
            .put("bedtimeMinute", settings.bedtimeMinute)
            .put("wakeMinute", settings.wakeMinute)
            .put("freeDays", JSONArray(settings.freeDays.map { it.value }.sorted()))
            .put("freeDaysEnabled", settings.freeDaysEnabled)
            .put("freeBedtimeMinute", settings.freeBedtimeMinute)
            .put("freeWakeMinute", settings.freeWakeMinute)
            .put("mutedMoments", JSONArray(settings.mutedMoments.map { it.name }.sorted()))
            .put("wantedMoments", JSONArray(SettingsCodec.wantedMoments(settings.mutedMoments).sorted()))
            .put("showNextEvent", settings.showNextEvent)
            .put("keepJournal", settings.keepJournal)
            .put("alwaysAllowedPackages", JSONArray(settings.alwaysAllowedPackages.sorted()))
            .put("focusMinutes", settings.focusMinutes)
            .put("curboxGroupId", settings.curboxGroupId ?: JSONObject.NULL)
            .put("curboxGroupName", settings.curboxGroupName ?: JSONObject.NULL)
            .put("showScreenTime", settings.showScreenTime)
            .put("showStatusBar", settings.showStatusBar)
            .put("alwaysDark", settings.alwaysDark)
        return json.toString(2)
    }

    /** @throws IllegalArgumentException if [text] is not a Calm settings file. */
    fun decode(text: String): LauncherSettings {
        val json = try {
            JSONObject(text)
        } catch (e: JSONException) {
            throw IllegalArgumentException("Not JSON", e)
        }
        require(json.optString("format") == FORMAT) { "Not a Calm settings file" }
        require(json.optInt("version", 0) in 1..VERSION) { "Unsupported version" }
        val defaults = LauncherSettings()
        val tools = json.optJSONObject("tools")?.let { obj ->
            obj.keys().asSequence().associate { favorite -> AppKey(favorite) to obj.optJSONArray(favorite).appKeys() }
                .filterKeys { it.isValid() }
                .filterValues { it.isNotEmpty() }
        }.orEmpty()
        return LauncherSettings(
            favorites = json.optJSONArray("favorites").appKeys().take(Favorites.MAX),
            swipeLeft = json.optKey("swipeLeft"),
            swipeRight = json.optKey("swipeRight"),
            tools = tools.mapValues { (_, list) -> list.take(Favorites.MAX_TOOLS) },
            distractingPackages = json.optJSONArray("distractingPackages").strings().toSet(),
            collectedPackages = json.optJSONArray("collectedPackages").strings().toSet(),
            hiddenApps = json.optJSONArray("hiddenApps").appKeys().toSet(),
            customLabels = json.optJSONObject("customLabels")?.let { obj ->
                obj.keys().asSequence()
                    .mapNotNull { app ->
                        val key = AppKey(app).takeIf { it.isValid() }
                        val label = SettingsCodec.cleanLabel(obj.optString(app, ""))
                        if (key == null || label == null) null else key to label
                    }
                    .toMap()
            }.orEmpty(),
            nightRestEnabled = json.optBoolean("nightRestEnabled", defaults.nightRestEnabled),
            bedtimeMinute = json.optMinute("bedtimeMinute", defaults.bedtimeMinute),
            wakeMinute = json.optMinute("wakeMinute", defaults.wakeMinute),
            freeDays = SettingsCodec.decodeDays(json.optJSONArray("freeDays").strings()),
            freeDaysEnabled = json.optBoolean("freeDaysEnabled", defaults.freeDaysEnabled),
            freeBedtimeMinute = json.optMinute("freeBedtimeMinute", defaults.freeBedtimeMinute),
            freeWakeMinute = json.optMinute("freeWakeMinute", defaults.freeWakeMinute),
            mutedMoments = SettingsCodec.mutedMoments(
                muted = json.optJSONArray("mutedMoments").strings(),
                wanted = json.optJSONArray("wantedMoments").strings(),
            ),
            showNextEvent = json.optBoolean("showNextEvent", defaults.showNextEvent),
            keepJournal = json.optBoolean("keepJournal", defaults.keepJournal),
            alwaysAllowedPackages = json.optJSONArray("alwaysAllowedPackages").strings().toSet(),
            focusMinutes = json.optInt("focusMinutes", defaults.focusMinutes).takeIf { it in 1..MAX_FOCUS_MINUTES }
                ?: defaults.focusMinutes,
            curboxGroupId = json.optStringOrNull("curboxGroupId"),
            curboxGroupName = json.optStringOrNull("curboxGroupName"),
            showScreenTime = json.optBoolean("showScreenTime", defaults.showScreenTime),
            showStatusBar = json.optBoolean("showStatusBar", defaults.showStatusBar),
            alwaysDark = json.optBoolean("alwaysDark", defaults.alwaysDark),
        )
    }

    /** A minute of the day, or [fallback] for anything else. */
    private fun JSONObject.optMinute(name: String, fallback: Int): Int =
        optInt(name, fallback).takeIf { it in 0 until DAY } ?: fallback

    private fun JSONObject.optStringOrNull(name: String): String? =
        if (isNull(name)) null else optString(name, "").takeIf(String::isNotBlank)

    private fun JSONArray?.strings(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { optString(it, "").takeIf(String::isNotBlank) }
    }

    private fun JSONArray?.appKeys(): List<AppKey> = strings().map(::AppKey).filter { it.isValid() }.distinct()

    private fun JSONObject.optKey(name: String): AppKey? =
        if (isNull(name)) null else optString(name, "").takeIf(String::isNotBlank)?.let(::AppKey)?.takeIf { it.isValid() }

    /** "package/activity#serial" with non-empty package and activity. */
    private fun AppKey.isValid(): Boolean {
        val slash = value.indexOf('/')
        val hash = value.lastIndexOf('#')
        return slash > 0 && hash > slash + 1 && value.substring(hash + 1).toLongOrNull() != null
    }
}
