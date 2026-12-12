package com.xixi.hiking.nativeapp.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * ★★2026-12-08 买断解锁（服务器验签版）
 *
 * 密钥**不在 App 里** —— App 把码发给服务器 /api/verify，
 * 服务器验签后返回 { ok, day, token }。App 只存 token，离线也认。
 *
 * 码格式（仅显示/传输用，App 不验签）：12 位 Base32 乱码
 *   `H6WB AAA U6UDR` = 4 位日期 + 3 位随机 + 5 位签名
 *
 * ★为什么这样设计：
 *   - 网页/App 都拿不到密钥 ⇒ 看源码、反编译都造不出码
 *   - token 是服务器签发的凭证，App 只存不验 ⇒ 离线可用
 *   - 破解者改本地存储另说（个人 App 防不住改包），目标是挡住"看网页源码造码"
 */
object Premium {

    const val KEY_CODE = "premium_code"
    const val KEY_BUYER = "premium_buyer"     // 复用旧 key 存生成日期
    const val KEY_AT = "premium_at"
    const val KEY_TOKEN = "premium_token"     // ★服务器签发的凭证
    const val KEY_DEVICE = "premium_device"   // ★一机一码：本机唯一 ID

    /** 验签服务器（与出码网页同域） */
    private const val VERIFY_URL = "https://xixi-bead.pages.dev/api/verify"
    private const val CHECK_URL = "https://xixi-bead.pages.dev/api/check"

    var unlocked by mutableStateOf(false)
        private set

    /** 码的生成日期（yyMMdd），解锁后供 UI 显示 */
    var codeDay by mutableStateOf("")
        private set

    var unlockedAt by mutableStateOf("")
        private set

    /** ★复验发现资格失效时置 true，UI 层据此弹窗告知用户 */
    var revokedNotice by mutableStateOf("")

    /** ★激活成功触发彩带：用计数避免连续触发被合并 */
    var celebrateTick by mutableStateOf(0)
        private set

    fun celebrate() { celebrateTick++ }

    /** App 启动时调一次：token 在就认（离线可用） */
    fun init(ctx: Context) {
        val token = Prefs.getString(ctx, KEY_TOKEN, "")
        // token 形如 "base64(base64." ：两段用 . 分隔才算有效格式
        unlocked = token.count { it == '.' } == 1 && token.length > 20
        if (unlocked) {
            codeDay = Prefs.getString(ctx, KEY_BUYER, "")
            unlockedAt = Prefs.getString(ctx, KEY_AT, "")
        }
    }

    data class VerifyResult(val ok: Boolean, val day: String, val token: String, val error: String = "")

    /** 一机一码：本机唯一 ID（首次生成后固定，卸载重装会变） */
    private fun deviceId(ctx: Context): String {
        var id = Prefs.getString(ctx, KEY_DEVICE, "")
        if (id.isBlank()) {
            id = java.util.UUID.randomUUID().toString().replace("-", "")
            Prefs.setString(ctx, KEY_DEVICE, id)
        }
        return id
    }

    /** 联网验签（IO 线程调用） */
    private fun verifyRemote(code: String, devId: String): VerifyResult {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(VERIFY_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 12000
                readTimeout = 12000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            val body = JSONObject()
                .put("code", code)
                .put("deviceId", devId)
                .toString()
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val text = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            val j = JSONObject(text)
            return VerifyResult(
                ok = j.optBoolean("ok", false),
                day = j.optString("day", ""),
                token = j.optString("token", ""),
                error = j.optString("error", "")
            )
        } catch (e: Throwable) {
            return VerifyResult(false, "", "", e.message ?: "网络错误")
        } finally {
            conn?.disconnect()
        }
    }

    /** 校验码格式（本地只做格式检查，不验签） */
    fun looksValid(input: String): Boolean {
        val t = input.trim().uppercase(Locale.US)
        return t.length == 12 && t.all { it in "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567" }
    }

    /**
     * 校验并解锁（suspend，调用方在协程里）。
     * 返回生成日期（显示用），失败返回 null。
     */
    suspend fun unlock(ctx: Context, input: String): String? = withContext(Dispatchers.IO) {
        val code = input.trim().uppercase(Locale.US)
        if (!looksValid(code)) return@withContext null
        val r = verifyRemote(code, deviceId(ctx))
        if (!r.ok || r.day.length != 6 || r.token.isBlank()) return@withContext null
        Prefs.setString(ctx, KEY_CODE, code)
        Prefs.setString(ctx, KEY_BUYER, r.day)
        Prefs.setString(ctx, KEY_TOKEN, r.token)
        val at = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        Prefs.setString(ctx, KEY_AT, at)
        codeDay = r.day
        unlockedAt = at
        unlocked = true
        r.day
    }

    /** 服务器明确说失效的原因（这些才清除本地解锁；网络错误不清除=离线可用） */
    private val HARD_FAIL = listOf("码已被网站删除", "码绑定在另一台设备", "凭证签名不对", "凭证格式错", "无凭证")

    /**
     * ★App 启动联网复验（2026-12-08 用户要求：网站删码后手机也要失效）。
     * 用 token 查 /api/check：服务器明确拒绝 ⇒ 清除解锁；网络错误 ⇒ 保留（离线可用）。
     */
    suspend fun revalidate(ctx: Context) = withContext(Dispatchers.IO) {
        val token = Prefs.getString(ctx, KEY_TOKEN, "")
        if (token.isBlank()) return@withContext
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(CHECK_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"; connectTimeout = 10000; readTimeout = 10000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            val body = JSONObject().put("token", token).put("deviceId", deviceId(ctx)).toString()
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val text = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            val j = JSONObject(text)
            val ok = j.optBoolean("ok", false)
            val reason = j.optString("reason", "")
            if (!ok && reason in HARD_FAIL) {
                // 服务器明确说资格没了 ⇒ 清除本地解锁 + 通知 UI 弹窗
                clear(ctx)
                revokedNotice = when (reason) {
                    "码绑定在另一台设备" -> "该兑换码已在另一台设备使用，本机功能已重新锁定。"
                    else -> "兑换码已失效，本机功能已重新锁定。"
                }
            }
        } catch (e: Throwable) {
            // 网络错误 ⇒ 什么都不做，保留离线可用
        } finally {
            conn?.disconnect()
        }
    }

    /** 取消解锁（用户主动撤销买断状态，清空本地凭据） */
    fun clear(ctx: Context) {
        Prefs.setString(ctx, KEY_CODE, "")
        Prefs.setString(ctx, KEY_BUYER, "")
        Prefs.setString(ctx, KEY_AT, "")
        Prefs.setString(ctx, KEY_TOKEN, "")
        unlocked = false
        codeDay = ""
        unlockedAt = ""
    }
}
