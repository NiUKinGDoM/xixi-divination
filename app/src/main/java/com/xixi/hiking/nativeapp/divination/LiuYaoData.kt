package com.xixi.hiking.nativeapp.divination

/**
 * 六爻（纳甲筮法）基础数据 —— 京房八宫体系。
 *
 * 八卦爻序均从**初爻到三爻**（下往上）：1=阳，0=阴。
 * 乾111 兑110 离101 震100 巽011 坎010 艮001 坤000
 * 64卦索引 key = 下卦名 + 上卦名（如「天风姤」= 巽下乾上 → key「巽乾」）。
 */

/** 八卦：name / symbol / 五行 / 纳甲内卦三支 / 纳甲外卦三支（从初到上） */
data class Trigram(
    val name: String,
    val symbol: String,
    val lines: List<Int>,
    val element: String,
    val innerBranches: List<String>,  // 下卦纳支（初二三）
    val outerBranches: List<String>   // 上卦纳支（四五上）
)

object BaGua {
    val qian = Trigram("乾", "☰", listOf(1, 1, 1), "金",
        listOf("子", "寅", "辰"), listOf("午", "申", "戌"))
    val dui  = Trigram("兑", "☱", listOf(1, 1, 0), "金",
        listOf("巳", "卯", "丑"), listOf("亥", "酉", "未"))
    val li   = Trigram("离", "☲", listOf(1, 0, 1), "火",
        listOf("亥", "酉", "未"), listOf("巳", "卯", "丑"))
    val zhen = Trigram("震", "☳", listOf(1, 0, 0), "木",
        listOf("子", "寅", "辰"), listOf("午", "申", "戌"))
    val xun  = Trigram("巽", "☴", listOf(0, 1, 1), "木",
        listOf("丑", "亥", "酉"), listOf("未", "巳", "卯"))
    val kan  = Trigram("坎", "☵", listOf(0, 1, 0), "水",
        listOf("寅", "辰", "午"), listOf("申", "戌", "子"))
    val gen  = Trigram("艮", "☶", listOf(0, 0, 1), "土",
        listOf("辰", "午", "申"), listOf("戌", "子", "寅"))
    val kun  = Trigram("坤", "☷", listOf(0, 0, 0), "土",
        listOf("未", "巳", "卯"), listOf("丑", "亥", "酉"))

    val all = listOf(qian, dui, li, zhen, xun, kan, gen, kun)

    fun fromLines(lower: List<Int>, upper: List<Int>): Pair<Trigram, Trigram> =
        all.first { it.lines == lower } to all.first { it.lines == upper }

    /** 六爻地支（初→上）= 下卦内支 + 上卦外支 */
    fun branches(lower: Trigram, upper: Trigram): List<String> =
        lower.innerBranches + upper.outerBranches
}

val BRANCH_ELEMENT = mapOf(
    "子" to "水", "丑" to "土", "寅" to "木", "卯" to "木", "辰" to "土", "巳" to "火",
    "午" to "火", "未" to "土", "申" to "金", "酉" to "金", "戌" to "土", "亥" to "水"
)

val SHENG_OF = mapOf("木" to "火", "火" to "土", "土" to "金", "金" to "水", "水" to "木")
val KE_OF = mapOf("木" to "土", "土" to "水", "水" to "火", "火" to "金", "金" to "木")
// 兼容旧名（引擎与校验脚本按 SHENG/KE 引用）
val SHENG get() = SHENG_OF
val KE get() = KE_OF

/** 以"我"（卦宫五行）为准，求某爻地支对应的六亲 */
fun liuQin(selfElement: String, branch: String): String {
    val be = BRANCH_ELEMENT[branch] ?: return "?"
    return when {
        SHENG[be] == selfElement -> "父母"      // 生我者
        be == selfElement -> "兄弟"             // 同我者
        SHENG[selfElement] == be -> "子孙"      // 我生者
        KE[selfElement] == be -> "妻财"         // 我克者
        KE[be] == selfElement -> "官鬼"         // 克我者
        else -> "?"
    }
}

/** 六神：按日干从初爻起，依次上排 */
fun liuShen(dayStem: String): List<String> {
    val start = when (dayStem) {
        "甲", "乙" -> "青龙"; "丙", "丁" -> "朱雀"; "戊" -> "勾陈"
        "己" -> "螣蛇"; "庚", "辛" -> "白虎"; "壬", "癸" -> "玄武"; else -> "青龙"
    }
    val order = listOf("青龙", "朱雀", "勾陈", "螣蛇", "白虎", "玄武")
    val i = order.indexOf(start)
    return (0 until 6).map { order[(i + it) % 6] }
}

/** 一卦的定位信息：卦名、宫（=我五行）、世爻、应爻（1-based 初=1）、卦辞 */
data class HexInfo(
    val name: String,
    val palace: String,
    val shi: Int,
    val ying: Int,
    val text: String
) {
    /** 卦象吉凶（传统卦义通行判断，供结果页大字标识；仅提示，不作绝对断语） */
    val fortune: Fortune get() = HEX_FORTUNE[name] ?: Fortune.NEUTRAL
}

/** 64 卦吉凶：吉 / 凶 / 平（按《周易》卦义与《京房易传》通行的卦德判断） */
val HEX_FORTUNE: Map<String, Fortune> = mapOf(
    // ── 吉 ──
    "乾为天" to Fortune.GOOD, "地天泰" to Fortune.GOOD, "火天大有" to Fortune.GOOD,
    "地山谦" to Fortune.GOOD, "雷地豫" to Fortune.GOOD, "泽雷随" to Fortune.GOOD,
    "地泽临" to Fortune.GOOD, "山火贲" to Fortune.GOOD, "地雷复" to Fortune.GOOD,
    "天雷无妄" to Fortune.GOOD, "山天大畜" to Fortune.GOOD, "泽山咸" to Fortune.GOOD,
    "雷风恒" to Fortune.GOOD, "天山遁" to Fortune.GOOD, "雷天大壮" to Fortune.GOOD,
    "火地晋" to Fortune.GOOD, "风火家人" to Fortune.GOOD, "雷水解" to Fortune.GOOD,
    "风雷益" to Fortune.GOOD, "泽天夬" to Fortune.GOOD, "泽地萃" to Fortune.GOOD,
    "地风升" to Fortune.GOOD, "泽火革" to Fortune.GOOD, "火风鼎" to Fortune.GOOD,
    "震为雷" to Fortune.GOOD, "艮为山" to Fortune.GOOD, "风山渐" to Fortune.GOOD,
    "雷火丰" to Fortune.GOOD, "巽为风" to Fortune.GOOD, "兑为泽" to Fortune.GOOD,
    "风水涣" to Fortune.GOOD, "水泽节" to Fortune.GOOD, "风泽中孚" to Fortune.GOOD,
    "水火既济" to Fortune.GOOD, "天火同人" to Fortune.GOOD, "水地比" to Fortune.GOOD,
    // ── 凶 ──
    "天地否" to Fortune.BAD, "山地剥" to Fortune.BAD, "泽水困" to Fortune.BAD,
    "水山蹇" to Fortune.BAD, "火山旅" to Fortune.BAD, "天水讼" to Fortune.BAD,
    "火水未济" to Fortune.BAD,
    "地火明夷" to Fortune.BAD, "火泽睽" to Fortune.BAD, "水雷屯" to Fortune.BAD,
    "山水蒙" to Fortune.BAD, "雷泽归妹" to Fortune.BAD, "泽风大过" to Fortune.BAD,
    "山风蛊" to Fortune.BAD, "雷山小过" to Fortune.BAD, "坎为水" to Fortune.BAD,
    // ── 平（中性卦，需结合动爻与用神判断）──
    "天风姤" to Fortune.NEUTRAL, "风地观" to Fortune.NEUTRAL, "地水师" to Fortune.NEUTRAL,
    "山泽损" to Fortune.NEUTRAL, "天泽履" to Fortune.NEUTRAL, "水风井" to Fortune.NEUTRAL,
    "风天小畜" to Fortune.NEUTRAL, "火雷噬嗑" to Fortune.NEUTRAL, "山雷颐" to Fortune.NEUTRAL,
    "离为火" to Fortune.NEUTRAL, "坤为地" to Fortune.NEUTRAL, "水天需" to Fortune.NEUTRAL,
)

object Hexagrams {
    private val map = mutableMapOf<String, HexInfo>()
    // name, lower, upper, palace(my element), shi, ying, text
    private fun add(n: String, l: String, u: String, p: String, s: Int, y: Int, t: String) {
        map[l + u] = HexInfo(n, p, s, y, t)
    }

    init {
        // ══ 乾宫（金）══
        add("乾为天","乾","乾","金",6,3,"刚健中正，万事亨通。宜守正道，忌骄躁。")
        add("天风姤","巽","乾","金",1,4,"不期而遇，女壮勿取。宜谨慎，忌贪进。")
        add("天山遁","艮","乾","金",2,5,"退避藏锋，小人勿用。宜隐忍，忌冒进。")
        add("天地否","坤","乾","金",3,6,"天地不通，否闭不通。宜守静，忌妄动。")
        add("风地观","坤","巽","金",4,1,"风行地上，观民设教。宜观察，忌盲从。")
        add("山地剥","坤","艮","金",5,2,"山附于地，剥落将尽。宜止守，忌进取。")
        add("火地晋","坤","离","金",4,1,"明出地上，晋级向上。宜进见，忌怠惰。")   // 游魂
        add("火天大有","乾","离","金",3,6,"火在天上，大有收获。宜包容，忌自满。")   // 归魂
        // ══ 坎宫（水）══
        add("坎为水","坎","坎","水",6,3,"重险相叠，险中有险。宜守信，忌冒险。")
        add("水泽节","兑","坎","水",1,4,"泽上有水，节制有度。宜立规矩，忌过度。")
        add("水雷屯","震","坎","水",2,5,"云雷屯难，初生艰难。宜立基，忌急进。")
        add("水火既济","离","坎","水",3,6,"水在火上，既济有成。宜守成，忌松懈。")
        add("泽火革","离","兑","水",4,1,"泽中有火，变革除旧。宜更新，忌守旧。")
        add("雷火丰","离","震","水",5,2,"雷出地上，丰盛壮大。宜把握，忌过盈。")
        add("地火明夷","离","坤","水",4,1,"明入地中，内明外暗。宜守晦，忌张扬。") // 游魂
        add("地水师","坎","坤","水",3,6,"地中有水，师众有序。宜纪律，忌乱动。")   // 归魂
        // ══ 艮宫（土）══
        add("艮为山","艮","艮","土",6,3,"两山相重，静止不动。宜止静，忌妄进。")
        add("山火贲","离","艮","土",1,4,"山下有火，文明以止。宜修饰，忌虚华。")
        add("山天大畜","乾","艮","土",2,5,"山下有天，大蓄待发。宜积累，忌浮躁。")
        add("山泽损","兑","艮","土",3,6,"山下有泽，损下益上。宜节制，忌贪求。")
        add("火泽睽","兑","离","土",4,1,"上火下泽，乖离相背。宜求同，忌对立。")
        add("天泽履","兑","乾","土",5,2,"上天下泽，履礼而行。宜谨慎，忌越礼。")
        add("风泽中孚","兑","巽","土",4,1,"泽上有风，中孚信实。宜诚信，忌猜疑。") // 游魂
        add("风山渐","艮","巽","土",3,6,"山上有木，渐次而长。宜渐进，忌骤进。")   // 归魂
        // ══ 震宫（木）══
        add("震为雷","震","震","木",6,3,"雷声相续，震动恐惶。宜镇定，忌惊慌。")
        add("雷地豫","坤","震","木",1,4,"雷出地上，安逸豫乐。宜备豫，忌懈怠。")
        add("雷水解","坎","震","木",2,5,"雷雨交作，解除患难。宜和解，忌纠缠。")
        add("雷风恒","巽","震","木",3,6,"雷风相与，恒久不息。宜守常，忌多变。")
        add("地风升","巽","坤","木",4,1,"地中生木，升长有序。宜上进，忌躁进。")
        add("水风井","巽","坎","木",5,2,"木上有水，井养不穷。宜养德，忌枯竭。")
        add("泽风大过","巽","兑","木",4,1,"泽灭木，大过非常。宜担纲，忌轻忽。")   // 游魂
        add("泽雷随","震","兑","木",3,6,"泽中有雷，随时而动。宜随顺，忌固执。")   // 归魂
        // ══ 巽宫（木）══
        add("巽为风","巽","巽","木",6,3,"风风相随，逊顺入微。宜柔进，忌犹豫。")
        add("风天小畜","乾","巽","木",1,4,"风行天上，小畜未足。宜蓄力，忌大举。")
        add("风火家人","离","巽","木",2,5,"风自火出，家人和顺。宜守家，忌外扰。")
        add("风雷益","震","巽","木",3,6,"风雷相益，增益有方。宜利他，忌自满。")
        add("天雷无妄","震","乾","木",4,1,"天下有雷，无妄存诚。宜守正，忌妄为。")
        add("火雷噬嗑","震","离","木",5,2,"雷电噬嗑，明罚敕法。宜果决，忌姑息。")
        add("山雷颐","震","艮","木",4,1,"山下有雷，颐养有节。宜养正，忌贪养。")   // 游魂
        add("山风蛊","巽","艮","木",3,6,"山下有风，蛊坏待治。宜整治，忌因循。")   // 归魂
        // ══ 离宫（火）══
        add("离为火","离","离","火",6,3,"明两作离，附丽正道。宜依附，忌孤立。")
        add("火山旅","艮","离","火",1,4,"山下有火，旅居在外。宜谨慎，忌张扬。")
        add("火风鼎","巽","离","火",2,5,"木上有火，烹饪成鼎。宜调和，忌偏颇。")
        add("火水未济","坎","离","火",3,6,"火水未济，事未竟成。宜慎终，忌松懈。")
        add("山水蒙","坎","艮","火",4,1,"山下出泉，蒙昧待启。宜求教，忌自是。")
        add("风水涣","坎","巽","火",5,2,"风行水上，涣散将收。宜聚合，忌离散。")
        add("天水讼","坎","乾","火",4,1,"天水违行，讼事难成。宜和解，忌争讼。")   // 游魂
        add("天火同人","离","乾","火",3,6,"火在天下，同人于野。宜合众，忌偏私。") // 归魂
        // ══ 坤宫（土）══
        add("坤为地","坤","坤","土",6,3,"地势相承，厚德载物。宜包容，忌争先。")
        add("地雷复","震","坤","土",1,4,"雷藏地中，复其本心。宜休养，忌妄动。")
        add("地泽临","兑","坤","土",2,5,"泽临于地，逼近于事。宜临事，忌迟疑。")
        add("地天泰","乾","坤","土",3,6,"天地交通，泰然安泰。宜进取，忌懈怠。")
        add("雷天大壮","乾","震","土",4,1,"雷在天上，大壮于外。宜守正，忌恃强。")
        add("泽天夬","乾","兑","土",5,2,"泽上于天，夬决小人。宜决断，忌姑息。")
        add("水天需","乾","坎","土",4,1,"云上于天，需待有时。宜等待，忌躁进。")   // 游魂
        add("水地比","坤","坎","土",3,6,"地上有水，比附相亲。宜亲比，忌背离。")   // 归魂
        // ══ 兑宫（金）══
        add("兑为泽","兑","兑","金",6,3,"泽泽相悦，喜悦相和。宜和悦，忌谄媚。")
        add("泽水困","坎","兑","金",1,4,"泽无水，困穷守志。宜坚守，忌妄求。")
        add("泽地萃","坤","兑","金",2,5,"泽上于地，萃聚有方。宜聚合，忌涣散。")
        add("泽山咸","艮","兑","金",3,6,"山上有泽，咸感相通。宜感应，忌冷漠。")
        add("水山蹇","艮","坎","金",4,1,"山上有水，蹇难前行。宜止守，忌冒进。")
        add("地山谦","艮","坤","金",5,2,"山在地下，谦逊自守。宜谦和，忌骄矜。")
        add("雷山小过","艮","震","金",4,1,"山下有雷，小过宜下。宜守分，忌过分。") // 游魂
        add("雷泽归妹","兑","震","金",3,6,"雷泽相归，归妹有终。宜守礼，忌逾矩。") // 归魂
    }

    fun info(lower: String, upper: String): HexInfo =
        map[lower + upper] ?: HexInfo(lower + upper, "木", 6, 3, "卦辞待考。")

    fun size() = map.size
}
