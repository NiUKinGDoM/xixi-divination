package com.xixi.hiking.nativeapp.divination

import android.content.Context
import com.xixi.hiking.nativeapp.data.Prefs
import org.json.JSONArray
import org.json.JSONObject

/**
 * 卦例存档（本地 SharedPreferences，纯离线）。
 *
 * 保存六爻排盘结果：问事类型、本卦/变卦、六亲六神世应、动爻、干支日期、整体分析文本。
 * 小六壬结果也存（同一套记录结构，module 字段区分）。
 * 可标注「应验 / 未验 / 待验证」，可删除。卦例起卦不依赖用户档案生辰（八字/紫微另用档案排盘）。
 */
data class DivRecord(
    val id: String,                 // 时间戳+随机
    val module: String,             // "六爻" | "小六壬"
    val question: String,           // 问事类型（如"财运"）
    val date: String,               // 起卦时间文本
    val summary: String,            // 一句话摘要（卦名+变卦）
    val detail: String,             // 排盘/断语全文（可展开）
    val verdict: String,            // "待验证" | "应验" | "未验"
    val createdAt: Long             // 毫秒时间戳
)

object DivRecordStore {
    private const val KEY = "div_records"   // JSON 数组

    fun load(ctx: Context): List<DivRecord> {
        val raw = Prefs.getString(ctx, KEY, "")
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                DivRecord(
                    id = o.optString("id", ""),
                    module = o.optString("module", "六爻"),
                    question = o.optString("question", "其他"),
                    date = o.optString("date", ""),
                    summary = o.optString("summary", ""),
                    detail = o.optString("detail", ""),
                    verdict = o.optString("verdict", "待验证"),
                    createdAt = o.optLong("createdAt", 0L)
                )
            }.sortedByDescending { it.createdAt }
        } catch (_: Exception) { emptyList() }
    }

    fun save(ctx: Context, list: List<DivRecord>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id); put("module", r.module); put("question", r.question)
                put("date", r.date); put("summary", r.summary); put("detail", r.detail)
                put("verdict", r.verdict); put("createdAt", r.createdAt)
            })
        }
        Prefs.setString(ctx, KEY, arr.toString())
    }

    fun add(ctx: Context, r: DivRecord) { save(ctx, listOf(r) + load(ctx)) }

    fun updateVerdict(ctx: Context, id: String, verdict: String) {
        save(ctx, load(ctx).map { if (it.id == id) it.copy(verdict = verdict) else it })
    }

    fun delete(ctx: Context, id: String) { save(ctx, load(ctx).filterNot { it.id == id }) }

    fun newId(): String = "${System.currentTimeMillis()}-${(Math.random() * 10000).toInt()}"
}
