package com.xixi.hiking.nativeapp.divination

/**
 * 六爻（纳甲筮法）核心引擎。
 *
 * 起卦两法：
 *   ① 摇铜钱：6 次，每次 3 枚铜钱。三背=老阳(9,动)、三字=老阴(6,动)、
 *      两背一字=少阴(8,静)、两字一背=少阳(7,静)。自下而上成卦。
 *   ② 时间起卦（梅花易数法，供对比/快速起卦）：
 *      上卦=(年+月+日)%8，下卦=(年+月+日+时)%8，动爻=(年+月+日+时)%6。
 *
 * 装卦：本卦 + 变卦（动爻取反）、纳甲地支、六亲、六神、世应。
 */

/** 一次摇卦结果 */
data class CoinToss(val heads: Int) {  // heads=字面数(0..3)，backs=3-heads
    // 以背为阳，heads=字面数：
    //   三背(heads=0)=老阳9 阳动 | 两背一字(1)=少阴8 阴静
    //   两字一背(2)=少阳7 阳静 | 三字(3)=老阴6 阴动
    val yang: Boolean get() = heads == 0 || heads == 2
    val moving: Boolean get() = heads == 0 || heads == 3
    val number: Int get() = when (heads) { 0 -> 9; 1 -> 8; 2 -> 7; 3 -> 6; else -> 8 }
}

/** 一爻的完整装卦信息（初爻在 index 0） */
data class Yao(
    val yang: Boolean,
    val moving: Boolean,
    val number: Int,
    val branch: String,
    val liuQin: String,
    val liuShen: String,
    val isShi: Boolean,
    val isYing: Boolean,
    val bianBranch: String = "",     // 动爻变后地支（变卦纳甲），静爻为空
    val bianLiuQin: String = ""      // 动爻变后六亲（如妻财化官鬼），静爻为空
)

/** 排盘结果 */
data class LiuYaoResult(
    val method: String,              // "摇铜钱" / "时间起卦"
    val tosses: List<CoinToss>,      // 六次摇卦（时间起卦时为生成的等效爻）
    val benName: String,             // 本卦名
    val bianName: String,            // 变卦名
    val benUpper: String, val benLower: String,
    val bianUpper: String, val bianLower: String,
    val palace: String,
    val shi: Int, val ying: Int,
    val yaos: List<Yao>,             // 本卦六爻（含六亲六神世应，自上而下展示时 UI 反转）
    val bianYaos: List<Boolean>,     // 变卦阴阳（初→上）
    val text: String,                // 卦辞
    val fortune: Fortune,            // 本卦吉凶（供结果页大字标识）
    val dayStem: String, val dayBranch: String,
    val monthBranch: String,         // 月建地支（旺衰判断用，农历月：正寅二卯…十二丑）
    val lunarText: String
)

object LiuYaoEngine {

    /** 由 6 个 0/1（初→上）拆出上下卦名 */
    private fun split(lines: List<Int>): Pair<String, String> {
        val (lower, upper) = BaGua.fromLines(lines.take(3), lines.drop(3))
        return lower.name to upper.name
    }

    private fun linesOf(tosses: List<CoinToss>) = tosses.map { if (it.yang) 1 else 0 }

    /**
     * 排盘主入口。
     * @param tosses 六次摇卦（初→上），每次 heads 为字面数
     * @param dayStem/dayBranch 当日干支（六神按日干起）
     */
    fun cast(
        tosses: List<CoinToss>,
        dayStem: String = "甲", dayBranch: String = "子",
        lunarText: String = "", method: String = "摇铜钱",
        monthBranch: String = "寅"
    ): LiuYaoResult {
        require(tosses.size == 6)
        val lines = linesOf(tosses)
        val (lowName, upName) = split(lines)
        val lowerTrig = BaGua.all.first { it.name == lowName }
        val upperTrig = BaGua.all.first { it.name == upName }
        val info = Hexagrams.info(lowName, upName)

        // 变卦：动爻取反
        val bianLines = lines.mapIndexed { i, v -> if (tosses[i].moving) 1 - v else v }
        val (bLow, bUp) = split(bianLines)

        // 纳甲地支（本卦 / 变卦）
        val branches = BaGua.branches(lowerTrig, upperTrig)
        val bianLowerTrig = BaGua.all.first { it.name == bLow }
        val bianUpperTrig = BaGua.all.first { it.name == bUp }
        val bianBranches = BaGua.branches(bianLowerTrig, bianUpperTrig)
        val shen = liuShen(dayStem)
        val myElement = info.palace

        val yaos = tosses.mapIndexed { i, t ->
            Yao(
                yang = t.yang, moving = t.moving, number = t.number,
                branch = branches[i],
                liuQin = liuQin(myElement, branches[i]),
                liuShen = shen[i],
                isShi = (i + 1) == info.shi,
                isYing = (i + 1) == info.ying,
                // 只有动爻的变卦爻支才有意义（静爻变卦与本卦同位同支）
                bianBranch = if (t.moving) bianBranches[i] else "",
                bianLiuQin = if (t.moving) liuQin(myElement, bianBranches[i]) else ""
            )
        }

        return LiuYaoResult(
            method = method, tosses = tosses,
            benName = info.name, bianName = Hexagrams.info(bLow, bUp).name,
            benUpper = upName, benLower = lowName,
            bianUpper = bUp, bianLower = bLow,
            palace = info.palace, shi = info.shi, ying = info.ying,
            yaos = yaos, bianYaos = bianLines.map { it == 1 },
            text = info.text, fortune = info.fortune,
            dayStem = dayStem, dayBranch = dayBranch,
            monthBranch = monthBranch,
            lunarText = lunarText
        )
    }

    /** 时间起卦（梅花易数）：农历年月日时 → 上/下卦 + 动爻，转成等效六爻 */
    fun castByTime(yearNum: Int, month: Int, day: Int, hourIndex: Int,
                   dayStem: String = "甲", dayBranch: String = "子",
                   lunarText: String = ""): LiuYaoResult {
        // 年数用地支序（子=1…亥=12），这里用传入的年份数对 12 取模近似
        val y = ((yearNum - 4) % 12 + 12) % 12 + 1   // 4 年为子年
        val t = hourIndex + 1                        // 子=1
        val sum = y + month + day
        val upperIdx = (sum % 8)
        val lowerIdx = ((sum + t) % 8)
        // 梅花易数动爻：余1动初爻…余5动五爻、余0当6动上爻。
        // lines[0]=初爻（0-based），故减1；余0时 (0-1+6)%6=5 正好是上爻。
        val movingIdx = ((sum + t - 1) % 6 + 6) % 6

        // 八卦按先天序：乾1兑2离3震4巽5坎6艮7坤8（余0当8）
        val order = listOf("乾", "兑", "离", "震", "巽", "坎", "艮", "坤")
        val upName = order[(upperIdx + 7) % 8]
        val lowName = order[(lowerIdx + 7) % 8]
        val lowerLines = BaGua.all.first { it.name == lowName }.lines
        val upperLines = BaGua.all.first { it.name == upName }.lines
        val lines = lowerLines + upperLines

        // 时间起卦只有一爻动：把该爻当作"老阴/老阳"（动），其余按阴阳定少阴少阳
        val tosses = lines.mapIndexed { i, v ->
            val moving = i == movingIdx
            val heads = when {
                moving && v == 1 -> 0   // 老阳（三背）
                moving && v == 0 -> 3   // 老阴（三字）
                v == 1 -> 2             // 少阳（两字一背）
                else -> 1               // 少阴（两背一字）
            }
            CoinToss(heads)
        }
        val monthZhi = listOf("寅","卯","辰","巳","午","未","申","酉","戌","亥","子","丑")[
            (month - 1).coerceIn(0, 11)]
        return cast(tosses, dayStem, dayBranch, lunarText, method = "时间起卦", monthBranch = monthZhi)
    }

    /** 随机摇一次铜钱（3 枚，返回字面数 0..3） */
    fun shake(): CoinToss = CoinToss((0 until 3).count { (0..1).random() == 1 })
}
