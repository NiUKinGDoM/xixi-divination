package com.xixi.hiking.nativeapp.divination

import java.lang.Math.floorMod

/**
 * 紫微斗数完整星曜（辅星、杂曜、四组十二神）。
 *
 * 依据：《紫微斗数全书》〈安身命例〉安星诀 + iztro/明福排盘引擎交叉核对。
 * 所有星曜都有明确口诀/公式，不凭记忆编造。流派分歧处固定采用「全书/现代通行」口径并注明。
 *
 * 固定口径：
 *  - 换年：农历正月初一；闰月按十五日分界（此处档案存公历，农历月由 ICU 给出，不单独处理闰月）
 *  - 长生十二神：阳男阴女顺、阴男阳女逆（现代通行）
 *  - 博士十二神：禄存起，阳男阴女顺、阴男阳女逆
 *  - 岁前十二神：生年支起岁建顺行
 *  - 将前十二神：年支三合局定将星顺行
 */
object ZiWeiFullStars {

    private val B = listOf("子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥")
    private val S = listOf("甲", "乙", "丙", "丁", "戊", "己", "庚", "辛", "壬", "癸")
    private fun bi(name: String) = B.indexOf(name)
    private fun mod(i: Int) = floorMod(i, 12)

    /** 从起点的第 offset 步（顺为+、逆为-），起点本身算第0步 */
    private fun from(start: String, step: Int) = B[mod(bi(start) + step)]

    data class ChartEx(
        val stars: Map<String, List<String>>,        // 地支 → 星曜名（含主星之外全部）
        val changSheng: Map<String, String>,          // 地支 → 长生十二神
        val boShi: Map<String, String>,               // 地支 → 博士十二神
        val suiQian: Map<String, String>,             // 地支 → 岁前十二神
        val jiangQian: Map<String, String>,           // 地支 → 将前十二神
        val mingZhu: String, val shenZhu: String      // 命主/身主
    )

    /** 排全部辅星杂曜与十二神。参数取自已算好的 ZiWeiChart + 农历信息 */
    fun cast(
        c: ZiWeiEngine.ZiWeiChart,
        yearStem: String, yearBranch: String,
        lunarMonth: Int, lunarDay: Int, hourIdx: Int,
        gender: String
    ): ChartEx {
        val map = B.associateWith { mutableListOf<String>() }
        fun put(star: String, at: String) { map[at]!!.add(star) }

        val yangYear = S.indexOf(yearStem) % 2 == 0    // 甲丙戊庚壬阳
        val male = gender == "男"
        val forward = if (male) yangYear else !yangYear   // 阳男阴女顺

        // ── 时系星 ──
        // 文昌：戌起子时逆数；文曲：辰起子时顺数；地劫：亥起子顺；地空：亥起子逆
        put("文昌", from("戌", -hourIdx))
        put("文曲", from("辰", hourIdx))
        put("地劫", from("亥", hourIdx))
        put("地空", from("亥", -hourIdx))
        // 台辅：午起子顺；封诰：寅起子顺（现代通行；另有异说）
        put("台辅", from("午", hourIdx))
        put("封诰", from("寅", hourIdx))

        // ── 月系星 ──
        put("左辅", from("辰", lunarMonth - 1))          // 辰起正月顺
        put("右弼", from("戌", -(lunarMonth - 1)))       // 戌起正月逆
        put("天刑", from("酉", lunarMonth - 1))          // 酉起正月顺
        put("天姚", from("丑", lunarMonth - 1))          // 丑起正月顺
        // 解神：正二申、三四戌、五六子、七八寅、九十辰、十一十二午
        val jieShen = listOf("申","申","戌","戌","子","子","寅","寅","辰","辰","午","午")
        put("解神", jieShen[lunarMonth - 1])
        // 天巫：正五九巳、二六十申、三七十一寅、四八十二亥
        val tianWu = when (lunarMonth % 4) { 1 -> "巳"; 2 -> "申"; 3 -> "寅"; 0 -> "亥"; else -> "巳" }
        put("天巫", tianWu)
        // 天月：一戌二巳三辰四寅五未六卯七亥八未九寅十午十一戌十二寅
        val tianYue = listOf("戌","巳","辰","寅","未","卯","亥","未","寅","午","戌","寅")
        put("天月", tianYue[lunarMonth - 1])
        // 阴煞：正七寅、二八子、三九戌、四十申、五十一午、六十二辰
        val yinSha = listOf("寅","子","戌","申","午","辰")
        put("阴煞", yinSha[(lunarMonth - 1) % 6])

        // ── 年干系星 ──
        val luCun = mapOf("甲" to "寅", "乙" to "卯", "丙" to "巳", "丁" to "午",
            "戊" to "巳", "己" to "午", "庚" to "申", "辛" to "酉", "壬" to "亥", "癸" to "子")[yearStem]!!
        put("禄存", luCun)
        put("擎羊", from(luCun, 1))    // 禄前擎羊
        put("陀罗", from(luCun, -1))   // 禄后陀罗
        // 天魁天钺：甲戊庚牛羊、乙己鼠猴、丙丁猪鸡、辛马虎、壬癸兔蛇
        val (kui, yue) = when (yearStem) {
            "甲", "戊", "庚" -> "丑" to "未"
            "乙", "己" -> "子" to "申"
            "丙", "丁" -> "亥" to "酉"
            "辛" -> "午" to "寅"
            "壬", "癸" -> "卯" to "巳"
            else -> "丑" to "未"
        }
        put("天魁", kui); put("天钺", yue)
        // 天厨：甲丁蛇、乙戊辛马、丙鼠、己猴、庚虎、壬鸡、癸猪
        val tianChu = when (yearStem) {
            "甲", "丁" -> "巳"
            "乙", "戊", "辛" -> "午"
            "丙" -> "子"
            "己" -> "申"
            "庚" -> "寅"
            "壬" -> "酉"
            "癸" -> "亥"
            else -> "巳"
        }
        put("天厨", tianChu)
        // 截路空亡：甲己申酉、乙庚午未、丙辛辰巳、丁壬寅卯、戊癸子丑
        val jieLu = when (yearStem) {
            "甲", "己" -> "申"; "乙", "庚" -> "午"; "丙", "辛" -> "辰"
            "丁", "壬" -> "寅"; "戊", "癸" -> "子"; else -> "申"
        }
        put("截路", jieLu); put("空亡", from(jieLu, 1))

        // ── 年支系星 ──
        val tianMa = when (yearBranch) {
            in listOf("寅", "午", "戌") -> "申"
            in listOf("申", "子", "辰") -> "寅"
            in listOf("巳", "酉", "丑") -> "亥"
            else -> "巳"
        }
        put("天马", tianMa)
        // 天哭天虚：午起子，哭逆虚顺，数至生年支
        val yearIdx = bi(yearBranch)
        put("天哭", from("午", -yearIdx))
        put("天虚", from("午", yearIdx))
        // 龙池辰起子顺至生年支；凤阁戌起子逆至生年支
        put("龙池", from("辰", yearIdx))
        put("凤阁", from("戌", -yearIdx))
        // 红鸾：卯起子逆至生年支；天喜对宫
        val hongLuan = from("卯", -yearIdx)
        put("红鸾", hongLuan); put("天喜", from(hongLuan, 6))
        // 孤辰寡宿
        val (gu, gua) = when (yearBranch) {
            in listOf("寅","卯","辰") -> "巳" to "丑"
            in listOf("巳","午","未") -> "申" to "辰"
            in listOf("申","酉","戌") -> "亥" to "未"
            else -> "寅" to "戌"
        }
        put("孤辰", gu); put("寡宿", gua)
        // 蜚廉：子丑寅年在申酉戌、卯辰巳年在巳午未、午未申年在寅卯辰、酉戌亥年在亥子丑
        val feiLian = when (yearBranch) {
            "子" -> "申"; "丑" -> "酉"; "寅" -> "戌"
            "卯" -> "巳"; "辰" -> "午"; "巳" -> "未"
            "午" -> "寅"; "未" -> "卯"; "申" -> "辰"
            "酉" -> "亥"; "戌" -> "子"; else -> "丑"
        }
        put("蜚廉", feiLian)
        val poSui = when (yearBranch) {
            in listOf("子","午","卯","酉") -> "巳"
            in listOf("寅","申","巳","亥") -> "酉"
            else -> "丑"
        }
        put("破碎", poSui)
        val huaGai = when (yearBranch) {
            in listOf("子","辰","申") -> "辰"
            in listOf("丑","巳","酉") -> "丑"
            in listOf("寅","午","戌") -> "戌"
            else -> "未"
        }
        put("华盖", huaGai)
        val xianChi = when (yearBranch) {
            in listOf("子","辰","申") -> "酉"
            in listOf("丑","巳","酉") -> "午"
            in listOf("寅","午","戌") -> "卯"
            else -> "子"
        }
        put("咸池", xianChi)
        put("天空", from(yearBranch, 1))   // 驾前一位

        // ── 年支+时辰：火星铃星 ──
        val huoLingStarts = when (yearBranch) {
            in listOf("寅","午","戌") -> "丑" to "卯"
            in listOf("申","子","辰") -> "寅" to "戌"
            in listOf("亥","卯","未") -> "酉" to "戌"
            else -> "卯" to "戌"
        }
        put("火星", from(huoLingStarts.first, hourIdx))
        put("铃星", from(huoLingStarts.second, hourIdx))

        // ── 日系组合星 ──
        fun where(star: String): String = map.entries.firstOrNull { it.value.contains(star) }?.key
            ?: when (star) { "左辅" -> "辰"; "右弼" -> "戌"; "文昌" -> "戌"; else -> "辰" }
        val zuoFu = where("左辅")
        val youBi = where("右弼")
        val wenChang = where("文昌")
        val wenQu = where("文曲")
        put("三台", from(zuoFu, lunarDay - 1))
        put("八座", from(youBi, -(lunarDay - 1)))
        put("恩光", from(wenChang, lunarDay - 2))
        put("天贵", from(wenQu, lunarDay - 2))
        put("天才", from(c.mingBranch, yearIdx))
        put("天寿", from(c.shenBranch, yearIdx))
        put("天伤", c.palaces.first { it.name == "交友" }.branch)
        put("天使", c.palaces.first { it.name == "疾厄" }.branch)

        // ── 命主身主（依命宫支 / 生年支）──
        val mingZhu = when (c.mingBranch) {
            "子" -> "贪狼"; "丑", "亥" -> "巨门"; "寅", "戌" -> "禄存"
            "卯", "酉" -> "文曲"; "辰", "申" -> "廉贞"; "巳", "未" -> "武曲"; "午" -> "破军"; else -> "—"
        }
        val shenZhu = when (yearBranch) {
            "子", "午" -> "铃星"; "丑", "未" -> "天相"; "寅", "申" -> "天梁"
            "卯", "酉" -> "天同"; "辰", "戌" -> "文昌"; "巳", "亥" -> "天机"; else -> "—"
        }

        // ── 四组十二神 ──
        val csStart = when (c.ju.number) { 2 -> "申"; 3 -> "亥"; 4 -> "巳"; 5 -> "申"; 6 -> "寅"; else -> "寅" }
        val changShengSeq = listOf("长生","沐浴","冠带","临官","帝旺","衰","病","死","墓","绝","胎","养")
        val changSheng = B.associateWith { br ->
            val off = if (forward) (bi(br) - bi(csStart) + 12) % 12 else (bi(csStart) - bi(br) + 12) % 12
            changShengSeq[off]
        }
        val boShiSeq = listOf("博士","力士","青龙","小耗","将军","奏书","飞廉","喜神","病符","大耗","伏兵","官府")
        val boShi = B.associateWith { br ->
            val off = if (forward) (bi(br) - bi(luCun) + 12) % 12 else (bi(luCun) - bi(br) + 12) % 12
            boShiSeq[off]
        }
        val suiSeq = listOf("岁建","晦气","丧门","贯索","官符","小耗","大耗","龙德","白虎","天德","吊客","病符")
        val suiQian = B.associateWith { br -> suiSeq[(bi(br) - bi(yearBranch) + 12) % 12] }
        val jiangStar = when (yearBranch) {
            in listOf("寅","午","戌") -> "午"
            in listOf("申","子","辰") -> "子"
            in listOf("巳","酉","丑") -> "酉"
            else -> "卯"
        }
        val jiangSeq = listOf("将星","攀鞍","岁驿","息神","华盖","劫煞","灾煞","天煞","指背","咸池","月煞","亡神")
        val jiangQian = B.associateWith { br -> jiangSeq[(bi(br) - bi(jiangStar) + 12) % 12] }

        return ChartEx(map.mapValues { it.value.toList() }, changSheng, boShi, suiQian, jiangQian, mingZhu, shenZhu)
    }
}
