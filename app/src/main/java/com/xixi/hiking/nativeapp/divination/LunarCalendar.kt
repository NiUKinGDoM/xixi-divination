package com.xixi.hiking.nativeapp.divination

import android.icu.util.ChineseCalendar
import java.util.Calendar
import java.util.GregorianCalendar

/**
 * 农历转换器 —— 基于 Android 系统自带的 [ChineseCalendar]（ICU），API 24+ 可用。
 *
 * 不用手抄 lunarInfo 表：那套压缩编码极易抄错一位就整段年份偏移，
 * 系统 ICU 日历经过完整校验，零维护、绝对准确。minSdk=24 正好支持。
 *
 * 只提供小六壬需要的：农历月、农历日、时辰索引。
 */
object LunarCalendar {

    data class Lunar(val year: Int, val month: Int, val day: Int, val isLeap: Boolean, val hourIndex: Int)

    /** 公历 Calendar → 农历（月/日/时辰索引） */
    fun fromCalendar(cal: Calendar): Lunar {
        val cc = ChineseCalendar()
        cc.timeInMillis = cal.timeInMillis
        return Lunar(
            // ★ICU 的 YEAR 是 60甲子周期内的序号(1~60)，不是农历公历年！
            //   连续农历年必须用 EXTENDED_YEAR（官方文档明确）。原来取 YEAR 会得出 0018 这种年份，
            //   导致年龄算成 2000 多岁、紫微大限乱跳。
            year = cc.get(ChineseCalendar.EXTENDED_YEAR),
            month = cc.get(ChineseCalendar.MONTH) + 1, // ICU 月从 0 起
            day = cc.get(ChineseCalendar.DAY_OF_MONTH),
            isLeap = cc.get(ChineseCalendar.IS_LEAP_MONTH) != 0,
            hourIndex = hourToShichen(cal.get(Calendar.HOUR_OF_DAY))
        )
    }

    /** 公历年月日 → 农历（时辰按传入 hour，默认 0=子） */
    fun fromSolar(year: Int, month: Int, day: Int, hour: Int): Lunar {
        val greg = GregorianCalendar(year, month - 1, day, hour, 0)
        return fromCalendar(greg)
    }

    /** 小时 → 时辰索引：子0 丑1 寅2 卯3 辰4 巳5 午6 未7 申8 酉9 戌10 亥11 */
    fun hourToShichen(hour: Int): Int = ((hour + 1) / 2) % 12

    private val STEMS = listOf("甲", "乙", "丙", "丁", "戊", "己", "庚", "辛", "壬", "癸")
    private val BRANCHES = listOf("子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥")

    /** 儒略日序数（JDN），用于干支纪日 —— 与时区无关，按公历年月日算 */
    private fun jdn(year: Int, month: Int, day: Int): Int {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        return day + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
    }

    /**
     * 公历日期 → 日干支。基准：1949-10-01 与 2000-01-07 都是甲子日（两者相差 18360=60×306，已互证）。
     */
    fun ganzhiOfDay(year: Int, month: Int, day: Int): Pair<String, String> {
        val idx = Math.floorMod(jdn(year, month, day) - 2433191, 60)
        return STEMS[idx % 10] to BRANCHES[idx % 12]
    }

    // ★农历→公历的反向转换已移除：ICU ChineseCalendar 反查字段不可靠（真机/测试均返回 null）。
    //   档案统一存公历生日，紫微用 fromSolar 正向换算农历，全程只走已验证方向。

    /** 今天日干支 */
    fun todayGanzhi(): Pair<String, String> {
        val c = Calendar.getInstance()
        return ganzhiOfDay(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    }
}
