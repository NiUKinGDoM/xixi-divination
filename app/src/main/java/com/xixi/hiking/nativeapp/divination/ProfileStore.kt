package com.xixi.hiking.nativeapp.divination

import android.content.Context
import com.xixi.hiking.nativeapp.data.Prefs
import org.json.JSONArray
import org.json.JSONObject

/**
 * 用户档案存储（本地 SharedPreferences，纯离线）。
 *
 * 设计口径：
 *  - 支持多用户：昵称 / 性别 / 生辰；生辰**仅作档案**，不参与小六壬起卦
 *    （小六壬按问事当时的农历月日时起卦，与出生八字无关）。
 *  - 默认有一个「我」的档案，用户可增删切换。
 */
data class DivProfile(
    val id: String,
    val nickname: String,
    val gender: String,   // "男" | "女" | "保密"
    val birthday: String, // "YYYY-MM-DD"；★v1.0.1.8 起存【公历】，用 birthdayIsSolar 区分
    val birthHour: Int = -1,  // ★时辰序号 0=子..11=亥；-1=未填（八字/紫微排盘前必须补）
    val birthdayIsSolar: Boolean = false,  // ★老档案=false(农历，需重填公历)；新档案=true(公历)
    val birthMinute: Int = -1, // ★出生钟点(0..1439)，-1=未填；真太阳时校正用
    val birthCity: String = "" // ★出生城市(经度来源)，空=未填不校正
) {
    val hourName: String get() = if (birthHour in 0..11)
        listOf("子","丑","寅","卯","辰","巳","午","未","申","酉","戌","亥")[birthHour] else ""
}

object ProfileStore {
    private const val KEY_PROFILES = "div_profiles"      // JSON 数组
    private const val KEY_CURRENT = "div_current_profile" // 当前用户 id

    fun load(ctx: Context): List<DivProfile> {
        val raw = Prefs.getString(ctx, KEY_PROFILES, "")
        if (raw.isBlank()) return listOf(defaultProfile())
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                DivProfile(
                    id = o.optString("id", ""),
                    nickname = o.optString("nickname", "我"),
                    gender = o.optString("gender", "保密"),
                    birthday = o.optString("birthday", ""),
                    birthHour = o.optInt("birthHour", -1),   // 老档案默认未填
                    birthdayIsSolar = o.optBoolean("birthdayIsSolar", false),  // 老档案=农历
                    birthMinute = o.optInt("birthMinute", -1),   // 老档案未填
                    birthCity = o.optString("birthCity", "")     // 老档案未填
                )
            }
        } catch (t: Throwable) {
            listOf(defaultProfile())
        }
    }

    fun save(ctx: Context, list: List<DivProfile>) {
        val arr = JSONArray()
        list.forEach { p ->
            val o = JSONObject()
            o.put("id", p.id)
            o.put("nickname", p.nickname)
            o.put("gender", p.gender)
            o.put("birthday", p.birthday)
            o.put("birthHour", p.birthHour)
            o.put("birthdayIsSolar", p.birthdayIsSolar)
            o.put("birthMinute", p.birthMinute)
            o.put("birthCity", p.birthCity)
            arr.put(o)
        }
        Prefs.setString(ctx, KEY_PROFILES, arr.toString())
    }

    fun currentId(ctx: Context): String = Prefs.getString(ctx, KEY_CURRENT, "me")

    fun setCurrent(ctx: Context, id: String) = Prefs.setString(ctx, KEY_CURRENT, id)

    fun current(ctx: Context): DivProfile {
        val id = currentId(ctx)
        return load(ctx).firstOrNull { it.id == id } ?: load(ctx).firstOrNull() ?: defaultProfile()
    }

    fun defaultProfile() = DivProfile("me", "我", "保密", "")

    fun newId() = "u" + System.currentTimeMillis()
}
