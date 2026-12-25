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
        val hkd = prefs.getString(KEY_FX_HKD, null)?.toDoubleOrNull()?.takeIf { it in 0.5..3.0 } ?: 1.09
        val ts = prefs.getLong(KEY_FX_TS, 0L)
        val src = prefs.getString(KEY_FX_SRC, "") ?: ""
        return FxState(cnyToJpy = rate, cnyToHkd = hkd, isLive = ts > 0L, updatedAtMs = ts, source = src)
    }

    fun saveFx(state: FxState) {
        prefs.edit()
            .putString(KEY_FX_RATE, state.cnyToJpy.toString())
            .putString(KEY_FX_HKD, state.cnyToHkd.toString())
            .putLong(KEY_FX_TS, state.updatedAtMs)
            .putString(KEY_FX_SRC, state.source)
            .apply()
    }

    fun loadWebhookUrl(): String = prefs.getString(KEY_LEDGER_URL, "")?.trim() ?: ""

    fun saveWebhookUrl(url: String) {
        prefs.edit().putString(KEY_LEDGER_URL, url.trim()).apply()
    }

    fun loadWebhookToken(): String = prefs.getString(KEY_LEDGER_TOKEN, "hokkaido2027")?.trim()?.ifEmpty { "hokkaido2027" } ?: "hokkaido2027"

    fun saveWebhookToken(token: String) {
        prefs.edit().putString(KEY_LEDGER_TOKEN, token.trim().ifEmpty { "hokkaido2027" }).apply()
    }

    fun loadPayers(): List<String> {
        val raw = prefs.getString(KEY_LEDGER_PAYERS, null) ?: return DEFAULT_PAYERS
        val parsed = raw.split(",", "，").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        return if (parsed.isEmpty()) DEFAULT_PAYERS else parsed
    }

    fun savePayers(payers: List<String>) {
        val clean = payers.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        prefs.edit().putString(KEY_LEDGER_PAYERS, (if (clean.isEmpty()) DEFAULT_PAYERS else clean).joinToString(",")).apply()
    }

    fun loadExpensesJson(): String? = prefs.getString(KEY_EXPENSES_JSON, null)

    fun saveExpensesJson(raw: String) {
        prefs.edit().putString(KEY_EXPENSES_JSON, raw).apply()
    }

    fun loadIgnoredVersionCode(): Int = prefs.getInt(KEY_IGNORED_VERSION, 0)

    fun saveIgnoredVersionCode(code: Int) {
        prefs.edit().putInt(KEY_IGNORED_VERSION, code).apply()
    }

    fun loadCachedJson(key: String): String? = prefs.getString("cache_$key", null)

    fun saveCachedJson(key: String, json: String) {
        prefs.edit().putString("cache_$key", json).apply()
    }

    companion object {
        private const val KEY_CHECKLIST = "checklist_ids"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_FX_RATE = "fx_rate"
        private const val KEY_FX_HKD = "fx_hkd"
        private const val KEY_FX_TS = "fx_ts"
        private const val KEY_FX_SRC = "fx_src"
        private const val KEY_LEDGER_URL = "ledger_webhook_url"
        private const val KEY_LEDGER_TOKEN = "ledger_webhook_token"
        private const val KEY_LEDGER_PAYERS = "ledger_payers"
        private const val KEY_EXPENSES_JSON = "ledger_expenses_json"
        private const val KEY_IGNORED_VERSION = "ignored_version_code"
        val DEFAULT_PAYERS = listOf("安", "楠", "同行人3")
    }
}
