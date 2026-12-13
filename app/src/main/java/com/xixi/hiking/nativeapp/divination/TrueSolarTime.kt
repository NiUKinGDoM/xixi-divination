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

    /** 常用城市东经（公开数据，精度0.1°）；默认不填，用户选了才校正 */
    val CITY_LONGITUDE: Map<String, Double> = mapOf(
        "北京" to 116.4, "天津" to 117.2, "上海" to 121.5, "重庆" to 106.5,
        "哈尔滨" to 126.6, "沈阳" to 123.4, "长春" to 125.3, "大连" to 121.6,
        "西安" to 108.9, "咸阳" to 108.7, "宝鸡" to 107.2, "兰州" to 103.8,
        "银川" to 106.3, "西宁" to 101.8, "乌鲁木齐" to 87.6, "拉萨" to 91.1,
        "成都" to 104.1, "昆明" to 102.7, "贵阳" to 106.7, "南宁" to 108.3,
        "广州" to 113.3, "深圳" to 114.1, "香港" to 114.2, "澳门" to 113.5,
        "海口" to 110.3, "台北" to 121.5, "厦门" to 118.1, "福州" to 119.3,
        "杭州" to 120.2, "南京" to 118.8, "苏州" to 120.6, "合肥" to 117.3,
        "武汉" to 114.3, "长沙" to 112.9, "南昌" to 115.9, "济南" to 117.0,
        "青岛" to 120.4, "郑州" to 113.6, "太原" to 112.5, "石家庄" to 114.5,
        "呼和浩特" to 111.7
    )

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
        // ① 夏令时还原（1986-1991 中国大陆，4月中旬~9月中旬，简化按整年处理会误伤；
        //    这里只在 4..9 月扣 1 小时，且明确标注口径）
        var clock = birthMinute
        if (year in 1986..1991 && month in 4..9) clock -= 60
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
