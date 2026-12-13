package com.xixi.hiking.nativeapp.divination

import java.lang.Math.floorMod

/**
 * 紫微斗数核心引擎（十四主星 + 十二宫 + 四化 + 大限流年）。
 *
 * 规则依据（已交叉核对多个来源，取三万盘验证版）：
 *  - 命宫：寅起正月顺数生月，再从该宫起子时**逆数**生时。
 *  - 五行局：命宫干支纳音 → 水二/木三/金四/土五/火六。
 *  - 紫微星：农历日 ÷ 局数，不整除则补最小数 X；商从寅顺数到宫，
 *    X 为奇数则**逆退** X 宫、偶数则**顺进** X 宫（起点本身不算）。
 *  - 紫微星系逆排：紫微→天机→空→太阳→武曲→天同→空空→廉贞。
 *  - 天府星：寅申宫紫府同宫；其余 子..巳→x+y=6，午..亥→x+y=18（子=1..亥=12）。
 *  - 天府星系顺排：天府→太阴→贪狼→巨门→天相→天梁→七杀→空空空→破军。
 *  - 四化按生年天干；大限从命宫起、阳男阴女顺行。
 *  - 纯逻辑无 Android 依赖，可 JVM 单测。
 */
object ZiWeiEngine {

    val BRANCHES = listOf("子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥")
    val STEMS = listOf("甲", "乙", "丙", "丁", "戊", "己", "庚", "辛", "壬", "癸")

    private val PALACE_NAMES = listOf(
        "命宫", "兄弟", "夫妻", "子女", "财帛", "疾厄",
        "迁移", "交友", "官禄", "田宅", "福德", "父母"
    )
    private val MAIN_STARS = listOf(
        "紫微", "天机", "太阳", "武曲", "天同", "廉贞",
        "天府", "太阴", "贪狼", "巨门", "天相", "天梁", "七杀", "破军"
    )

    /** 纳音五行局：返回局数（2/3/4/5/6） */
    data class WuXingJu(val name: String, val number: Int)

    /** 六十甲子纳音（甲子序号0..59）：每2个一组，30组循环
     *  甲子乙丑海中金→金、丙寅丁卯炉中火→火…… */
    private val NA_YIN = arrayOf(
        "金","金","火","火","木","木","土","土","金","金",   // 甲子乙丑金 丙寅丁卯火 戊辰己巳木 庚午辛未土 壬申癸酉金
        "火","火","水","水","土","土","金","金","木","木",   // 甲戌乙亥火 丙子丁丑水 戊寅己卯土 庚辰辛巳金 壬午癸未木
        "水","水","土","土","火","火","木","木","水","水",   // 甲申乙酉水 丙戌丁亥土 戊子己丑火 庚寅辛卯木 壬辰癸巳水
        "金","金","火","火","木","木","土","土","金","金",   // 甲午乙未金 丙申丁酉火 戊戌己亥木 庚子辛丑土 壬寅癸卯金
        "火","火","水","水","土","土","金","金","木","木",   // 甲辰乙巳火 丙午丁未水 戊申己酉土 庚戌辛亥金 壬子癸丑木
        "水","水","土","土","火","火","木","木","水","水"    // 甲寅乙卯水 丙辰丁巳土 戊午己未火 庚申辛酉木 壬戌癸亥水
    )

    /** 纳音局数：水2 木3 金4 土5 火6 */
    private fun juOf(element: String) = when (element) {
        "水" -> WuXingJu("水二局", 2)
        "木" -> WuXingJu("木三局", 3)
        "金" -> WuXingJu("金四局", 4)
        "土" -> WuXingJu("土五局", 5)
        "火" -> WuXingJu("火六局", 6)
        else -> WuXingJu("木三局", 3)
    }

    /** 六十甲子序（0=甲子） */
    private fun sexagenaryIndex(stem: String, branch: String): Int {
        val s = STEMS.indexOf(stem); val b = BRANCHES.indexOf(branch)
        if (s < 0 || b < 0) return 0
        // 解同余：i%10=s, i%12=b → 遍历
        for (i in 0..59) if (i % 10 == s && i % 12 == b) return i
        return 0
    }

    /** 命宫天干：五虎遁（寅宫起，年干定正月干） */
    private fun mingGongStem(yearStem: String, mingBranch: String): String {
        val yiStemIdx = ((STEMS.indexOf(yearStem) % 5) * 2 + 2) % 10
        val order = BRANCHES.indexOf(mingBranch) - BRANCHES.indexOf("寅")
        return STEMS[floorMod(yiStemIdx + order, 10)]
    }

    data class Palace(
        val name: String,
        val branch: String,
        val stem: String,
        val stars: List<String>
    )

    data class ZiWeiChart(
        val palaces: List<Palace>,           // 按地支 子..亥 顺序
        val mingBranch: String,
        val shenBranch: String,
        val ju: WuXingJu,
        val ziWeiBranch: String,
        val tianFuBranch: String,
        val yearStem: String,
        val lunarText: String
    ) {
        fun palaceOf(branch: String) = palaces[BRANCHES.indexOf(branch)]
        fun mingStars() = palaceOf(mingBranch).stars
    }

    /** 排盘：yearStem=生年天干，lunarMonth/lunarDay，hourIdx=时辰序号 */
    fun cast(
        yearStem: String, lunarMonth: Int, lunarDay: Int, hourIdx: Int,
        lunarText: String = ""
    ): ZiWeiChart {
        // ①命宫：寅(索引2)起正月顺数，再逆数时辰
        val mingIdx = floorMod(2 + (lunarMonth - 1) - hourIdx, 12)
        // 身宫：寅起正月顺数，再顺数时辰
        val shenIdx = floorMod(2 + (lunarMonth - 1) + hourIdx, 12)
        val mingBranch = BRANCHES[mingIdx]

        // ②命宫天干 + 纳音局
        val mgStem = mingGongStem(yearStem, mingBranch)
        val naYin = NA_YIN[sexagenaryIndex(mgStem, mingBranch)]
        val ju = juOf(naYin)

        // ③紫微星：日数除局数，补数进退
        var x = 0
        while ((lunarDay + x) % ju.number != 0) x++
        val quotient = (lunarDay + x) / ju.number
        // 商从寅(索引2)顺数到第 quotient 宫：索引 = 2 + quotient - 1
        var ziWeiIdx = floorMod(2 + quotient - 1, 12)
        // 补数：奇数逆退、偶数顺进（起点不算）
        ziWeiIdx = if (x % 2 == 1) floorMod(ziWeiIdx - x, 12)
                   else floorMod(ziWeiIdx + x, 12)

        // ④天府星：寅申同宫；x<6(子..巳)和为6，x>=6(午..亥)和为18（子=1计数）
        val zwNum = ziWeiIdx + 1   // 子=1..亥=12
        val tfNum = if (ziWeiIdx == 2 || ziWeiIdx == 8) zwNum   // 寅(3)申(9)紫府同宫
                    else if (zwNum < 6) 6 - zwNum else 18 - zwNum
        val tianFuIdx = floorMod(tfNum - 1, 12)

        // ⑤安星
        val starAt: Array<MutableList<String>> = Array(12) { mutableListOf<String>() }
        fun put(idx: Int, star: String) { starAt[idx].add(star) }
        // 紫微系逆排：紫微(0)、天机(-1)、空(-2)、太阳(-3)、武曲(-4)、天同(-5)、空空、廉贞(-8)
        val ziWeiSeq = listOf(
            0 to "紫微", -1 to "天机", -3 to "太阳", -4 to "武曲", -5 to "天同", -8 to "廉贞"
        )
        ziWeiSeq.forEach { (off, star) -> put(floorMod(ziWeiIdx + off, 12), star) }
        // 天府系顺排：天府(0)、太阴(1)、贪狼(2)、巨门(3)、天相(4)、天梁(5)、七杀(6)、空空空、破军(10)
        val tianFuSeq = listOf(
            0 to "天府", 1 to "太阴", 2 to "贪狼", 3 to "巨门",
            4 to "天相", 5 to "天梁", 6 to "七杀", 10 to "破军"
        )
        tianFuSeq.forEach { (off, star) -> put(floorMod(tianFuIdx + off, 12), star) }

        // ⑥十二宫（地支序）：宫名按命宫起逆时针（地支索引递减）
        val palaces = (0..11).map { bi ->
            val back = floorMod(mingIdx - bi, 12)   // 该地支相对命宫的宫序
            Palace(PALACE_NAMES[back], BRANCHES[bi], mingGongStem(yearStem, BRANCHES[bi]),
                starAt[bi].sortedBy { MAIN_STARS.indexOf(it) })
        }
        return ZiWeiChart(
            palaces, mingBranch, BRANCHES[shenIdx], ju,
            BRANCHES[ziWeiIdx], BRANCHES[tianFuIdx], yearStem, lunarText
        )
    }

    /** 四化（生年天干 → 化禄/化权/化科/化忌 的星） */
    fun siHua(stem: String): Map<String, String> = when (stem) {
        "甲" -> mapOf("廉贞" to "化禄", "破军" to "化权", "武曲" to "化科", "太阳" to "化忌")
        "乙" -> mapOf("天机" to "化禄", "天梁" to "化权", "紫微" to "化科", "太阴" to "化忌")
        "丙" -> mapOf("天同" to "化禄", "天机" to "化权", "文昌" to "化科", "廉贞" to "化忌")
        "丁" -> mapOf("太阴" to "化禄", "天同" to "化权", "天机" to "化科", "巨门" to "化忌")
        "戊" -> mapOf("贪狼" to "化禄", "太阴" to "化权", "右弼" to "化科", "天机" to "化忌")
        "己" -> mapOf("武曲" to "化禄", "贪狼" to "化权", "天梁" to "化科", "文曲" to "化忌")
        "庚" -> mapOf("太阳" to "化禄", "武曲" to "化权", "太阴" to "化科", "天同" to "化忌")
        "辛" -> mapOf("巨门" to "化禄", "太阳" to "化权", "文曲" to "化科", "文昌" to "化忌")
        "壬" -> mapOf("天梁" to "化禄", "紫微" to "化权", "左辅" to "化科", "武曲" to "化忌")
        "癸" -> mapOf("破军" to "化禄", "巨门" to "化权", "太阴" to "化科", "贪狼" to "化忌")
        else -> emptyMap()
    }

    /** 大限：从命宫起，每宫10年；阳男阴女顺行 */
    fun daXian(chart: ZiWeiChart, gender: String, n: Int): Palace {
        val yang = floorMod(STEMS.indexOf(chart.yearStem), 2) == 0
        val forward = if (gender == "女") !yang else yang
        val step = if (forward) n else -n
        return chart.palaceOf(BRANCHES[floorMod(BRANCHES.indexOf(chart.mingBranch) + step, 12)])
    }
}
