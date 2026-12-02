package com.trailmap.data

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Tiny SharedPreferences-backed store for user prefs (saved trails, map theme, rides). */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("trailmap", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun savedIds(): Set<String> = sp.getStringSet(KEY_SAVED, emptySet())?.toSet() ?: emptySet()

    fun setSavedIds(ids: Set<String>) {
        sp.edit().putStringSet(KEY_SAVED, ids).apply()
    }

    /** One of "SYSTEM" | "LIGHT" | "DARK". */
    fun mapTheme(): String = sp.getString(KEY_MAP_THEME, "SYSTEM") ?: "SYSTEM"

    fun setMapTheme(value: String) {
        sp.edit().putString(KEY_MAP_THEME, value).apply()
    }

    /**
     * What the map's trail lines are coloured by, "DIFFICULTY" or "SURFACE", kept per mode:
     * ALL opens on surface, the question the app exists for; MTB on difficulty. One global key,
     * as shipped in 0.29.0, meant a first launch drew every unrated greenway grey under a seven-row
     * difficulty legend. The old global value, if one was saved, seeds the MTB key only.
     */
    fun colorBy(mtb: Boolean): String {
        sp.getString(if (mtb) KEY_COLOR_BY_MTB else KEY_COLOR_BY_ALL, null)?.let { return it }
        if (mtb) sp.getString(KEY_COLOR_BY_LEGACY, null)?.let { return it }
        return if (mtb) "DIFFICULTY" else "SURFACE"
    }

    fun setColorBy(mtb: Boolean, value: String) {
        sp.edit().putString(if (mtb) KEY_COLOR_BY_MTB else KEY_COLOR_BY_ALL, value).apply()
    }

    /** Refetch trails automatically as the map is panned. Defaults on. */
    fun autoLoadOnPan(): Boolean = sp.getBoolean(KEY_AUTO_LOAD, true)

    fun setAutoLoadOnPan(on: Boolean) {
        sp.edit().putBoolean(KEY_AUTO_LOAD, on).apply()
    }

    /** Overpass mirror that last answered, so a dead primary isn't re-tried on every launch. */
    fun preferredEndpoint(): String? = sp.getString(KEY_ENDPOINT, null)

    fun setPreferredEndpoint(url: String) {
        sp.edit().putString(KEY_ENDPOINT, url).apply()
    }

    fun rides(): List<Ride> =
        sp.getString(KEY_RIDES, null)?.let { raw ->
            runCatching { json.decodeFromString<List<Ride>>(raw) }.getOrDefault(emptyList())
        } ?: emptyList()

    fun setRides(rides: List<Ride>) {
        sp.edit().putString(KEY_RIDES, json.encodeToString(rides)).apply()
    }

    /** Levels you set on trails, by trail id ([UserLevels]). */
    fun userLevels(): Map<String, UserLevel> =
        sp.getString(KEY_USER_LEVELS, null)?.let { raw ->
            runCatching { json.decodeFromString<Map<String, UserLevel>>(raw) }.getOrDefault(emptyMap())
        } ?: emptyMap()

    fun setUserLevels(levels: Map<String, UserLevel>) {
        sp.edit().putString(KEY_USER_LEVELS, json.encodeToString(levels)).apply()
    }

    /** Map layers drawn from your myvitals activity. Conditions default on; ridden trails and tracks off. */
    fun layer(name: String, default: Boolean): Boolean = sp.getBoolean("layer_$name", default)

    fun setLayer(name: String, on: Boolean) {
        sp.edit().putBoolean("layer_$name", on).apply()
    }

    private companion object {
        const val KEY_SAVED = "saved_trail_ids"
        const val KEY_MAP_THEME = "map_theme"
        private const val KEY_COLOR_BY_LEGACY = "color_by"
        private const val KEY_COLOR_BY_ALL = "color_by_all"
        private const val KEY_COLOR_BY_MTB = "color_by_mtb"
        const val KEY_AUTO_LOAD = "auto_load_on_pan"
        const val KEY_ENDPOINT = "preferred_endpoint"
        const val KEY_RIDES = "rides"
        const val KEY_USER_LEVELS = "user_levels"
    }
}
