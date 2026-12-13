package com.xixi.hiking.nativeapp.divination

import kotlin.math.PI
import kotlin.math.sin
import java.lang.Math.floorMod

/**
 * 八字（四柱）核心引擎 —— 传统节气口径。
 *
 * 设计口径：
 *  - 年柱以**立春**为界（不是农历正月初一），月柱以**12 节**交接为界（不是农历月）。
 *  - 节气用太阳视黄经 VSOP87 简化算法求交节点，误差 < 1 分钟，足够定月柱。
 *  - 日柱复用 LunarCalendar.ganzhiOfDay（已双基准验证）；时柱用五鼠遁。
 *  - 大运：阳男阴女顺行、阴男阳女逆行；起运岁数按生日到节交接的天数 ÷3。
 *  - 纯逻辑、不依赖 Android API，可在 JVM 单测。
 */
object BaZiEngine {

    val STEMS = listOf("甲", "乙", "丙", "丁", "戊", "己", "庚", "辛", "壬", "癸")
    val BRANCHES = listOf("子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥")

    /** 12 节的太阳黄经（月柱分界）：立春315°起，每30°一节 */
    private val JIE_LONGITUDES = listOf(
        315.0, 345.0, 15.0, 45.0, 75.0, 105.0,
        135.0, 165.0, 195.0, 225.0, 255.0, 285.0
    )
    /** 12 节对应的月支（寅月起） */
    private val JIE_BRANCHES = listOf("寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥", "子", "丑")
    private val JIE_NAMES = listOf("立春","惊蛰","清明","立夏","芒种","小暑","立秋","白露","寒露","立冬","大雪","小寒")

    // ── 天文 ──────────────────────────────────────────────

    private fun jdn(y: Int, m: Int, d: Int): Int {
        val a = (14 - m) / 12
        val yy = y + 4800 - a
        val mm = m + 12 * a - 3
        return d + (153 * mm + 2) / 5 + 365 * yy + yy / 4 - yy / 100 + yy / 400 - 32045
    }

    /** 太阳视黄经（度），VSOP87 简化算法 */
    private fun sunLongitude(jd: Double): Double {
        val t = (jd - 2451545.0) / 36525.0
        val l0 = 280.46646 + 36000.76983 * t + 0.0003032 * t * t
        val m = 357.52911 + 35999.05029 * t - 0.0001537 * t * t
        val mr = m * PI / 180.0
        val c = (1.914602 - 0.004817 * t - 0.000014 * t * t) * sin(mr) +
                (0.019993 - 0.000101 * t) * sin(2 * mr) +
                0.000289 * sin(3 * mr)
        val raw = (l0 + c) % 360.0
        return if (raw < 0) raw + 360.0 else raw
    }

    /** 某年中第 idx 个「节」的儒略日（含小数，UTC） */
    fun jieJd(year: Int, idx: Int): Double {
        val target = JIE_LONGITUDES[idx]
        // 初值：立春≈2/4，之后每节约30.44天；小寒(11)在次年1月，但按本年第11节算≈year+1年1月
        val baseMonth = 2 + idx
        val yy = if (baseMonth > 12) year + 1 else year
        val mm = if (baseMonth > 12) baseMonth - 12 else baseMonth
        var jd = jdn(yy, mm, 6).toDouble()
        repeat(8) {
            val diff = ((target - sunLongitude(jd) + 540) % 360) - 180
            jd += diff * 365.25 / 360.0
        }
        return jd
    }

    /** 节令定位结果：节序(0立春..11小寒)、该节起始JD、八字年(立春为界) */
    private data class JiePos(val idx: Int, val startJd: Double, val baziYear: Int)

    /**
     * 公历日期 → 所在「节」+ 八字年。
     * 年柱以立春为界：未过本年立春仍算上一年。
     */
    private fun jieIndexAt(year: Int, month: Int, day: Int): JiePos {
        // 北京时间当日 00:00 对应的 UTC 儒略日
        val jd = jdn(year, month, day).toDouble() + 8.0 / 24.0
        // 八字年：过了本年立春(节0)才算本年
        val baziYear = if (jd >= jieJd(year, 0)) year else year - 1
        // 节序：取 <= jd 的最后一个节（跨年候选：上年大雪→本年小寒）
        var bestIdx = 10   // 默认大雪(子月)，对应上年12月
        var bestJd = jieJd(year - 1, 10)
        for (y in intArrayOf(year - 1, year)) {
            for (k in 0..11) {
                val t = jieJd(y, k)
                if (t <= jd && t >= bestJd) { bestIdx = k; bestJd = t }
            }
        }
        return JiePos(bestIdx, bestJd, baziYear)
    }

    // ── 四柱 ──────────────────────────────────────────────

    data class Pillar(val stem: String, val branch: String) {
        override fun toString() = stem + branch
    }

    data class BaZi(
        val year: Pillar, val month: Pillar, val day: Pillar, val hour: Pillar,
        val gender: String,          // "男" | "女"
        val solar: String,           // 公历日期文本
        val lunar: String,           // 农历日期文本
        val hourName: String,        // 时辰名
        val yunDirection: String,    // "顺行" | "逆行"
        val startAge: Int            // 起运岁数（虚岁近似，向下取整）
    ) {
        val dayElement get() = BRANCH_ELEMENT[day.branch] ?: "木"
        val yearYang get() = STEMS.indexOf(year.stem) % 2 == 0
    }

    /** 排四柱。solarYear/month/day 为公历，hourIdx 为时辰序号(0子…11亥) */
    fun cast(
        solarYear: Int, solarMonth: Int, solarDay: Int, hourIdx: Int,
        gender: String, lunarText: String = ""
    ): BaZi {
        val jp = jieIndexAt(solarYear, solarMonth, solarDay)
        val jieIdx = jp.idx
        val jieStart = jp.startJd

        // 年柱：八字年（立春为界）
        val yearIdx = floorMod(jp.baziYear - 1984, 60)   // 1984 甲子
        val year = Pillar(STEMS[yearIdx % 10], BRANCHES[yearIdx % 12])

        // 月柱：节序定月支，五虎遁定月干
        val monthBranch = JIE_BRANCHES[jieIdx]
        val yearStemIdx = STEMS.indexOf(year.stem)
        val firstMonthStemIdx = ((yearStemIdx % 5) * 2 + 2) % 10   // 寅月干
        val monthOrder = JIE_BRANCHES.indexOf(monthBranch)         // 寅=0…丑=11
        val month = Pillar(STEMS[(firstMonthStemIdx + monthOrder) % 10], monthBranch)

        // 日柱：复用已验证的日干支
        val (ds, db) = LunarCalendar.ganzhiOfDay(solarYear, solarMonth, solarDay)
        val day = Pillar(ds, db)

        // 时柱：五鼠遁
        val dayStemIdx = STEMS.indexOf(day.stem)
        val firstHourStemIdx = ((dayStemIdx % 5) * 2) % 10   // 子时干
        val hour = Pillar(STEMS[(firstHourStemIdx + hourIdx) % 10], BRANCHES[hourIdx])

        // 大运方向：阳男阴女顺行，阴男阳女逆行
        val yang = yearIdx % 2 == 0
        val forward = if (gender == "女") !yang else yang
        // 起运：生日到「下一节」或「上一节」的天数 ÷3
        val jdNow = jdn(solarYear, solarMonth, solarDay).toDouble() + 8.0 / 24.0
        val nextJd = if (jieIdx + 1 <= 11) jieJd(solarYear, jieIdx + 1) else jieJd(solarYear + 1, 0)
        val days = if (forward) nextJd - jdNow else jdNow - jieStart
        val startAge = kotlin.math.max(1, kotlin.math.floor(days / 3.0).toInt())

        return BaZi(
            year, month, day, hour, gender,
            "$solarYear-${solarMonth.toString().padStart(2,'0')}-${solarDay.toString().padStart(2,'0')}",
            lunarText, BRANCHES[hourIdx],
            if (forward) "顺行" else "逆行", startAge
        )
    }

    /** 大运第 n 步（n 从 1 起）的干支 */
    fun daYun(b: BaZi, n: Int): Pillar {
        val f = if (b.yunDirection == "顺行") 1 else -1
        val mi = STEMS.indexOf(b.month.stem)
        val bi = BRANCHES.indexOf(b.month.branch)
        return Pillar(STEMS[floorMod(mi + f * n, 10)], BRANCHES[floorMod(bi + f * n, 12)])
    }

    /** 流年干支（公历年 → 干支，立春为界；简化按整年算，流年用年柱即可） */
    fun liuNian(year: Int): Pillar {
        val idx = floorMod(year - 1984, 60)
        return Pillar(STEMS[idx % 10], BRANCHES[idx % 12])
    }

    private val STEM_ELEMENT = mapOf(
        "甲" to "木", "乙" to "木", "丙" to "火", "丁" to "火", "戊" to "土",
        "己" to "土", "庚" to "金", "辛" to "金", "壬" to "水", "癸" to "水"
    )

    /** 天干十神（以日干为我）：同我=比劫、我生=食伤、我克=财、克我=官杀、生我=印 */
    fun tenGod(dayStem: String, otherStem: String): String {
        if (dayStem == otherStem) return "比肩"
        val meEl = STEM_ELEMENT[dayStem] ?: return "—"
        val itEl = STEM_ELEMENT[otherStem] ?: return "—"
        val same = floorMod(STEMS.indexOf(dayStem), 2) == floorMod(STEMS.indexOf(otherStem), 2)
        return when {
            SHENG_OF[meEl] == itEl -> if (same) "食神" else "伤官"   // 我生
            KE_OF[meEl] == itEl -> if (same) "偏财" else "正财"      // 我克
            KE_OF[itEl] == meEl -> if (same) "七杀" else "正官"      // 克我
            SHENG_OF[itEl] == meEl -> if (same) "正印" else "偏印"   // 生我
            else -> "比肩"
        }
    }
}
