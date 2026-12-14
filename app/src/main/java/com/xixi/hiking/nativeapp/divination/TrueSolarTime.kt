package com.xixi.hiking.nativeapp.divination

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import java.lang.Math.floorMod

/**
 * 真太阳时校正：钟表时间 → 出生地真实太阳时。
 *
 * 公式（多来源一致，NOAA 太阳计算器）：
 *   ① 夏令时还原：1986-1991 中国大陆夏令时期间钟表时间先减 60 分钟
 *   ② 地方平太阳时 = 钟表时间 + (出生地东经 − 120°) × 4 分钟
 *   ③ 真太阳时 = 地方平太阳时 + 均时差 EoT（全年 −14 分 ~ +16 分）
 *   ④ 按真太阳时重新切时辰（子23-1、丑1-3……）
 *
 * 均时差用 NOAA 简化算法（Fractional Year + 两正弦叠加），JVM 可单测，
 * 用公开锚点校验：2月中旬≈−14分、11月初≈+16分、4月中/6月中/9月初/12月底≈0。
 *
 * ★流派提示：术数界对「是否必须用真太阳时」有分歧（传统派用、现代派有直接用区时的）。
 *   本程序在档案补齐城市与钟点后才校正，未填则标注「未校正」，不静默处理。
 */
object TrueSolarTime {

    data class Result(
        val clockMinute: Int,       // 原始钟表时刻（分钟，0..1439）
        val solarMinute: Int,       // 校正后真太阳时（分钟，可能跨日，用 floorMod）
        val eotMinutes: Double,     // 当日均时差（分钟）
        val longitudeMinutes: Double,// 经度修正（分钟）
        val deltaMinutes: Int,      // 总校正（分钟，四舍五入）
        val originalHourIdx: Int,   // 钟表时刻对应时辰
        val solarHourIdx: Int,      // 真太阳时对应时辰
        val changed: Boolean,       // 是否跨时辰
        val corrected: Boolean      // 是否完成了完整校正（城市+钟点齐全）
    )

    /** 均时差（分钟）：NOAA Fractional Year 算法 */
    fun equationOfTime(year: Int, month: Int, day: Int, clockMinute: Int): Double {
        // 一年中的天数（含闰年）
        val daysInMonth = intArrayOf(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        val leap = (year % 4 == 0 && year % 100 != 0) || year % 400 == 0
        var dayOfYear = (1 until month).sumOf { daysInMonth[it - 1] } + day
        if (leap && month > 2) dayOfYear += 1
        val hours = clockMinute / 60.0
        val gamma = 2.0 * PI / 365.0 * (dayOfYear - 1 + (hours - 12.0) / 24.0)
        // NOAA 两项近似（误差 < 30 秒）
        val eqTime = 229.18 * (
            0.000075 + 0.001868 * cos(gamma) - 0.032077 * sin(gamma) -
            0.014615 * cos(2 * gamma) - 0.040849 * sin(2 * gamma)
        )
        return eqTime
    }

    /** 小时 → 时辰索引：子0 丑1 寅2 卯3 辰4 巳5 午6 未7 申8 酉9 戌10 亥11（23点归子） */
    fun hourToShichen(minute: Int): Int = ((floorMod(minute, 1440) / 60 + 1) / 2) % 12

    /** 城市经度表（统一数据源 CityData，陕西10地市完整+全国主要城市） */
    val CITY_LONGITUDE: Map<String, Double> get() = CityData.BY_NAME

    /**
     * 中国夏令时判定（1986-1991）。日期来自国务院办公厅通知与万年历，多源一致：
     * 1986-05-04~09-14 / 1987-04-12~09-13 / 1988-04-10~09-11 /
     * 1989-04-16~09-17 / 1990-04-15~09-16 / 1991-04-14~09-15。
     * 夏令时中出生者钟表时间需减 1 小时才是标准时。
     */
    fun isChinaDst(year: Int, month: Int, day: Int): Boolean {
        val md = month * 100 + day
        return when (year) {
            1986 -> md in 504..914
            1987 -> md in 412..913
            1988 -> md in 410..911
            1989 -> md in 416..917
            1990 -> md in 415..916
            1991 -> md in 414..915
            else -> false
        }
    }

    /**
     * 完整校正。city 为空或不在表中、birthMinute<0 → 返回 corrected=false（不校正，标注）。
     * 1986-1991 夏令时：若 clockMinute 是当时钟表时间，先减60分（本程序按此口径）。
     */
    fun correct(
        year: Int, month: Int, day: Int,
        birthMinute: Int, city: String
    ): Result {
        val originalIdx = if (birthMinute >= 0) hourToShichen(birthMinute) else -1
        val longitude = CITY_LONGITUDE[city]
        if (birthMinute < 0 || longitude == null) {
            return Result(birthMinute, birthMinute, 0.0, 0.0, 0, originalIdx, originalIdx, false, false)
        }
        // ① 夏令时还原：1986-1991 中国大陆，按国务院/万年历公布的逐年准确起止日扣 1 小时
        var clock = birthMinute
        if (isChinaDst(year, month, day)) clock -= 60
        // ② 经度校正
        val lonMin = (longitude - 120.0) * 4.0
        // ③ 均时差
        val eot = equationOfTime(year, month, day, floorMod(clock, 1440))
        val delta = Math.round(lonMin + eot).toInt()
        val solar = floorMod(clock + delta, 1440)
        val solarIdx = hourToShichen(solar)
        return Result(
            birthMinute, solar, eot, lonMin, delta,
            originalIdx, solarIdx, solarIdx != originalIdx, true
        )
    }

    /** 校正说明文案（UI 用） */
    fun describe(r: Result, city: String): String {
        if (!r.corrected) return "未校正真太阳时（档案未填出生城市/钟点）"
        val before = "%02d:%02d".format(floorMod(r.clockMinute, 1440) / 60, floorMod(r.clockMinute, 1440) % 60)
        val after = "%02d:%02d".format(r.solarMinute / 60, r.solarMinute % 60)
        val shichen = listOf("子","丑","寅","卯","辰","巳","午","未","申","酉","戌","亥")
        val base = "$city 真太阳时 $after（钟表 $before，经度${if (r.longitudeMinutes >= 0) "+" else ""}${r.longitudeMinutes.round1()}分 / 均时差${if (r.eotMinutes >= 0) "+" else ""}${r.eotMinutes.round1()}分）"
        return if (r.changed)
            "$base → 时辰由${shichen[r.originalHourIdx]}时校正为${shichen[r.solarHourIdx]}时"
        else "$base → 时辰仍为${shichen[r.solarHourIdx]}时"
    }

    private fun Double.round1() = Math.round(this * 10) / 10.0
}
