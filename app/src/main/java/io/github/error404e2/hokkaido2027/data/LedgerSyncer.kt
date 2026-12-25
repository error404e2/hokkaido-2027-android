package io.github.error404e2.hokkaido2027.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import kotlin.math.round

object LedgerSyncer {
    const val SHEET_URL =
        "https://docs.google.com/spreadsheets/d/1as338V0QfEGYuI0F08eoJMmAxj7NmUKg0JZoPkmR9h4/edit"

    private val PLAIN_JSON_MEDIA = "text/plain; charset=utf-8".toMediaType()
    private const val BROWSER_UA =
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    private const val HTTP_403_HINT =
        "HTTP 403：请确认 Apps Script 部署选了「所有人」且为 /exec 链接，或切换 VPN 节点"

    suspend fun testConnection(
        client: OkHttpClient,
        json: Json,
        webhookUrl: String,
        token: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = webhookUrl.trim()
            require(cleanUrl.startsWith("https://")) { "请填写 https:// 开头的 Apps Script 网页应用 URL" }
            val sep = if (cleanUrl.contains("?")) "&" else "?"
            val encToken = URLEncoder.encode(token.trim(), "UTF-8")
            val req = Request.Builder()
                .url("${cleanUrl}${sep}action=ping&token=$encToken&t=${System.currentTimeMillis()}")
                .header("User-Agent", BROWSER_UA)
                .header("Accept", "application/json, text/plain, */*")
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string() ?: ""
                if (resp.code == 403) throw IllegalStateException(HTTP_403_HINT)
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                val obj = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
                    ?: throw IllegalStateException("返回不是有效 JSON，请确认部署权限设为「所有人」")
                val ok = obj["ok"]?.jsonPrimitive?.booleanOrNull == true
                if (!ok) {
                    val err = obj["error"]?.jsonPrimitive?.contentOrNull ?: "未知错误"
                    throw IllegalStateException(
                        if (err == "unauthorized") "密钥 Token 不匹配" else err
                    )
                }
                val sheetName = obj["sheet"]?.jsonPrimitive?.contentOrNull ?: "工作表1"
                val lastRow = obj["lastRow"]?.jsonPrimitive?.intOrNull ?: 0
                "连接成功：$sheetName（当前共 $lastRow 行）"
            }
        }
    }

    suspend fun pushEntry(
        client: OkHttpClient,
        json: Json,
        webhookUrl: String,
        token: String,
        entry: ExpenseEntry,
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = webhookUrl.trim()
            require(cleanUrl.startsWith("https://")) { "未配置有效的 Apps Script URL" }

            val hkdValue: JsonPrimitive = entry.hkdText.toDoubleOrNull()?.let { JsonPrimitive(round2(it)) } ?: JsonPrimitive(entry.hkdText)
            val jpyValue: JsonPrimitive = entry.jpyText.toDoubleOrNull()?.let { JsonPrimitive(round2(it)) } ?: JsonPrimitive(entry.jpyText)

            val payload = buildJsonObject {
                put("token", token.trim())
                put("id", entry.id)
                put("name", entry.name)
                put("date", entry.date)
                put("payer", entry.payer)
                put("cny", round2(entry.cnyAmount))
                put("hkd", hkdValue)
                put("jpy", jpyValue)
                put("cashback", round2(entry.cashback))
                put("perPerson", entry.perPersonText)
                put("status", entry.status)
            }.toString()

            val req = Request.Builder()
                .url(cleanUrl)
                .post(payload.toRequestBody(PLAIN_JSON_MEDIA))
                .header("User-Agent", BROWSER_UA)
                .header("Accept", "application/json, text/plain, */*")
                .build()

            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string() ?: ""
                if (resp.code == 403) throw IllegalStateException(HTTP_403_HINT)
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                val obj = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
                    ?: throw IllegalStateException("返回不是有效 JSON，请确认部署权限设为「所有人」")
                val ok = obj["ok"]?.jsonPrimitive?.booleanOrNull == true
                if (!ok) {
                    val err = obj["error"]?.jsonPrimitive?.contentOrNull ?: "推送失败"
                    throw IllegalStateException(
                        if (err == "unauthorized") "密钥 Token 不匹配" else err
                    )
                }
                obj["row"]?.jsonPrimitive?.intOrNull ?: -1
            }
        }
    }

    private fun round2(v: Double): Double = round(v * 100.0) / 100.0
}
