package io.github.error404e2.hokkaido2027.data

import android.content.Context

class PrefsStore(context: Context) {
    private val prefs = context.getSharedPreferences("hokkaido_2027_prefs", Context.MODE_PRIVATE)

    fun loadCheckedIds(): Set<String> =
        prefs.getStringSet(KEY_CHECKLIST, emptySet())?.toSet() ?: emptySet()

    fun saveCheckedIds(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_CHECKLIST, ids.toSet()).apply()
    }

    fun loadThemeMode(): ThemeMode {
        val raw = prefs.getString(KEY_THEME, ThemeMode.AUTO.name) ?: ThemeMode.AUTO.name
        return runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.AUTO)
    }

    fun saveThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
    }

    fun loadFx(): FxState? {
        val rate = prefs.getString(KEY_FX_RATE, null)?.toDoubleOrNull() ?: return null
        if (rate <= 5.0 || rate >= 100.0) return null
        val ts = prefs.getLong(KEY_FX_TS, 0L)
        val src = prefs.getString(KEY_FX_SRC, "") ?: ""
        return FxState(cnyToJpy = rate, isLive = ts > 0L, updatedAtMs = ts, source = src)
    }

    fun saveFx(state: FxState) {
        prefs.edit()
            .putString(KEY_FX_RATE, state.cnyToJpy.toString())
            .putLong(KEY_FX_TS, state.updatedAtMs)
            .putString(KEY_FX_SRC, state.source)
            .apply()
    }

    fun loadCachedJson(key: String): String? = prefs.getString("cache_$key", null)

    fun saveCachedJson(key: String, json: String) {
        prefs.edit().putString("cache_$key", json).apply()
    }

    companion object {
        private const val KEY_CHECKLIST = "checklist_ids"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_FX_RATE = "fx_rate"
        private const val KEY_FX_TS = "fx_ts"
        private const val KEY_FX_SRC = "fx_src"
    }
}
