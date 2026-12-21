package io.github.skavos.calmlauncher.data.focus

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Parses Curbox's API answers (plain org.json, so it runs in JVM tests). */
object CurboxJson {

    /** `list("FOCUS_GROUPS")`: a JSON array of groups; broken entries are skipped. */
    fun groups(json: String?): List<CurboxGroup> {
        if (json == null) return emptyList()
        return try {
            val array = JSONArray(json)
            (0 until array.length()).mapNotNull { i ->
                val item = array.optJSONObject(i) ?: return@mapNotNull null
                val id = item.optString("id", "").takeIf(String::isNotBlank) ?: return@mapNotNull null
                CurboxGroup(
                    id = id,
                    name = item.optString("name", "").ifBlank { id },
                    canEndEarly = item.optBoolean("exitable", true),
                )
            }.sortedBy { it.name.lowercase() }
        } catch (e: JSONException) {
            emptyList()
        }
    }

    /**
     * `query("FOCUS_ACTIVE")`: every value is a string. Returns the end in epoch millis, 0 when
     * no session runs, null when the answer is unusable.
     */
    fun focusEnd(json: String?, nowMillis: Long): Long? {
        if (json == null) return null
        return try {
            val item = JSONObject(json)
            if (item.optString("active") != "true") return 0L
            val endsAt = item.optString("focus_ends_at").toLongOrNull() ?: 0L
            if (endsAt > 0L) return endsAt
            // Older Curbox (API < 4): only whole minutes left; a running session has at least one.
            val minutes = item.optString("focus_remaining").toLongOrNull() ?: 0L
            nowMillis + maxOf(minutes, 1L) * 60_000L
        } catch (e: JSONException) {
            null
        }
    }
}
