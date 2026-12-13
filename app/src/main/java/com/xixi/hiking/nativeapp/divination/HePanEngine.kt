package com.xixi.hiking.nativeapp.divination

import java.lang.Math.floorMod

/**
 * 两人合盘（八字合婚 + 紫微配对）—— 只用有明确传统依据的规则。
 *
 * 依据：
 *  - 八字：日干五合/五行生克（十神）、日支六合·三合·六冲（夫妻宫）、
 *          五行互补（喜用互济）、配偶星（男财女官）。
 *  - 紫微：我方夫妻宫主星 vs 对方命宫主星（宫位互参）、
 *          双方生年四化飞入对方盘宫位。
 * 每条结论都带【依据】标注，不编断语；结局措辞留余地，末尾统一娱乐参考。
 */
object HePanEngine {

    data class Point(val title: String, val text: String, val basis: String)

    // ── 地支关系（传统固定表）──────────────────────────────
    private val LIU_HE = mapOf(
        "子" to "丑", "丑" to "子", "寅" to "亥", "亥" to "寅",
        "卯" to "戌", "戌" to "卯", "辰" to "酉", "酉" to "辰",
        "巳" to "申", "申" to "巳", "午" to "未", "未" to "午"
    )
    private val LIU_CHONG = mapOf(
        "子" to "午", "午" to "子", "丑" to "未", "未" to "丑",
        "寅" to "申", "申" to "寅", "卯" to "酉", "酉" to "卯",
        "辰" to "戌", "戌" to "辰", "巳" to "亥", "亥" to "巳"
    )
    private val SAN_HE_GROUPS = listOf(
        setOf("申", "子", "辰") to "水局", setOf("亥", "卯", "未") to "木局",
        setOf("寅", "午", "戌") to "火局", setOf("巳", "酉", "丑") to "金局"
    )
    private val GAN_HE = mapOf(
        "甲" to "己", "己" to "甲", "乙" to "庚", "庚" to "乙",
        "丙" to "辛", "辛" to "丙", "丁" to "壬", "壬" to "丁",
        "戊" to "癸", "癸" to "戊"
    )

    /** 十神在亲密关系里的角色感（白话，不作吉凶断言） */
    private fun godRole(god: String): String = when (god) {
        "正官", "七杀" -> "带管束、规则与责任感，像需要守分寸的对象"
        "正财", "偏财" -> "带经营与务实感，像可掌控、可经营的一方"
        "正印", "偏印" -> "像靠山或照顾者，容易得到包容与支持"
        "食神", "伤官" -> "多表达与才华，在一起时话多、想表现"
        "比肩", "劫财" -> "平辈式相处，舒服但有竞争与分利感"
        else -> "中性相处"
    }

    /** 天干关系：五合 / 相生 / 相克（以 A 为主体描述） */
    private fun ganRelation(a: String, b: String): String {
        if (GAN_HE[a] == b) return "天干相合（$a$b 合）"
        val ea = BaZiEngine.STEM_ELEMENT[a] ?: return "天干关系平平"
        val eb = BaZiEngine.STEM_ELEMENT[b] ?: return "天干关系平平"
        return when {
            SHENG_OF[ea] == eb -> "你生对方（$ea 生 $eb），付出与滋养"
            SHENG_OF[eb] == ea -> "对方生你（$eb 生 $ea），得支持"
            KE_OF[ea] == eb -> "你克对方（$ea 克 $eb）"
            KE_OF[eb] == ea -> "对方克你（$eb 克 $ea）"
            else -> "天干同气（皆$ea）"
        }
    }

    /** 地支关系：六合 / 六冲 / 三合 / 无 */
    private fun zhiRelation(a: String, b: String, aChart: BaZiEngine.BaZi, bChart: BaZiEngine.BaZi): String {
        if (LIU_HE[a] == b) return "日支六合（$a$b 合）"
        if (LIU_CHONG[a] == b) return "日支六冲（$a$b 冲）"
        // 三合：两人日支 + 各自盘中任一支能否凑成三合局
        val aBranches = listOf(aChart.month.branch, aChart.hour.branch)
        val bBranches = listOf(bChart.month.branch, bChart.hour.branch)
        for ((group, name) in SAN_HE_GROUPS) {
            if (group.contains(a) && group.contains(b)) {
                val third = (group - setOf(a, b)).first()
                if (aBranches.contains(third) || bBranches.contains(third)) return "日支半合$name（缺$third，盘中可见）"
            }
        }
        return "日支无合冲（$a / $b）"
    }

    /** 八字合盘 */
    fun ofBaZi(a: BaZiEngine.BaZi, b: BaZiEngine.BaZi): List<Point> {
        val out = mutableListOf<Point>()

        // ①日柱：天干 + 日支（夫妻宫）
        val gan = ganRelation(a.day.stem, b.day.stem)
        val zhi = zhiRelation(a.day.branch, b.day.branch, a, b)
        val bothHe = GAN_HE[a.day.stem] == b.day.stem && LIU_HE[a.day.branch] == b.day.branch
        out += Point("日柱（核心）",
            if (bothHe) "两人日干相合、日支又六合，传统称「天地鸳鸯合」，是最理想的日柱组合。"
            else "$gan；$zhi。",
            "【依据】日干五合、日支六合/三合/六冲，见《渊海子平》及传统合婚法")

        // ②十神角色：对方日主在我盘是什么十神（双向）
        val aSeesB = BaZiEngine.tenGod(a.day.stem, b.day.stem)
        val bSeesA = BaZiEngine.tenGod(b.day.stem, a.day.stem)
        out += Point("十神角色（相处底色）",
            "在${a.day.stem}日主眼里，对方是「$aSeesB」——${godRole(aSeesB)}；\n" +
            "反过来在${b.day.stem}日主眼里，你是「$bSeesA」——${godRole(bSeesA)}。\n" +
            "\n双向十神不同很常见，说明两人在关系里的角色感不一样（例如一方像被管束、一方像在经营），这本身不构成好坏，关键是彼此是否接受各自的位置。",
            "【依据】十神以日干为我、按五行生克与阴阳定；合盘看对方日主在我盘的十神")

        // ③五行互补：看双方日主五行生克（简化版，不编喜用神——喜用需精确身强弱判定，不做）
        val ea = BaZiEngine.STEM_ELEMENT[a.day.stem] ?: "木"
        val eb = BaZiEngine.STEM_ELEMENT[b.day.stem] ?: "木"
        val mutual = (SHENG_OF[ea] == eb && SHENG_OF[eb] == ea)
        val fiveLine = when {
            mutual -> "两人日主五行相生循环（$ea↔$eb），彼此滋养的象，相处较易舒服。"
            SHENG_OF[ea] == eb -> "$ea 生 $eb：A 更像付出方、B 更像接受方，付出与接受并不对等，长久需要平衡感。"
            SHENG_OF[eb] == ea -> "$eb 生 $ea：B 更像付出方、A 更像接受方，注意别让一方长期透支。"
            KE_OF[ea] == eb || KE_OF[eb] == ea -> "$ea 与 $eb 相克：有张力也有牵引；传统认为有合可解冲，需看日柱天干是否相合。"
            else -> "同为$ea 气：同频、容易理解彼此，但五行缺少互补。"
        }
        out += Point("五行互动（能量互补）",
            fiveLine + "\n补充：这里用的是两人日主五行的生克，是最保守的互补判断。" +
            "更细的「喜用神互补」（一方所缺正是另一方所旺）需要精确身强弱与大运，本程序不做，避免误判。",
            "【依据】五行生克为命理通例；不妄断喜用神（需精确身强弱与大运）")

        // ④配偶星：男看财、女看官（同性伴侣不适用，明确说明）
        val spouseLine = if ((a.gender == "男" && b.gender == "女") || (a.gender == "女" && b.gender == "男")) {
            val male = if (a.gender == "男") a else b
            val female = if (a.gender == "女") a else b
            val maleSees = BaZiEngine.tenGod(male.day.stem, female.day.stem)
            val femaleSees = BaZiEngine.tenGod(female.day.stem, male.day.stem)
            "传统以男命财星为妻星、女命官杀为夫星。\n" +
            "男方看女方日主为「$maleSees」——${godRole(maleSees)}；\n" +
            "女方看男方日主为「$femaleSees」——${godRole(femaleSees)}。\n" +
            "传统合婚会看双方是否「给得起」对方配偶星所代表的东西（财=经营与现实支持，官=约束与担当），这是一种角色期待的对照，非绝对指标。"
        } else "同性伴侣不适用「男看财、女看官」的分法，以上面日柱、十神、五行三层为准。"
        out += Point("配偶星（角色期待）", spouseLine,
            "【依据】《渊海子平》六亲论：男以财为妻、女以官杀为夫；同性伴侣不适用此分法")
        return out
    }

    /** 紫微合盘：我方夫妻宫 vs 对方命宫 + 四化互飞 */
    fun ofZiWei(a: ZiWeiEngine.ZiWeiChart, b: ZiWeiEngine.ZiWeiChart): List<Point> {
        val out = mutableListOf<Point>()
        val aSpouse = a.palaces.first { it.name == "夫妻" }.stars
        val bMing = b.mingStars()
        val bSpouse = b.palaces.first { it.name == "夫妻" }.stars
        val aMing = a.mingStars()

        val overlapA = aSpouse.filter { bMing.contains(it) }
        val overlapB = bSpouse.filter { aMing.contains(it) }
        // 星性白话（与 DestinySummary 同口径，避免编造）
        fun starBrief(s: String) = when (s) {
            "紫微" -> "重尊严、要主导感"; "天机" -> "思虑多、要空间"
            "太阳" -> "光明付出、重名分"; "武曲" -> "果断务实、重实际"
            "天同" -> "随和、重情绪舒适"; "廉贞" -> "重原则、有执拗面"
            "天府" -> "稳重包容、善守成"; "太阴" -> "细腻积累、重安全感"
            "贪狼" -> "多才善交、有欲望"; "巨门" -> "重表达、易口舌"
            "天相" -> "忠厚协调、重责任"; "天梁" -> "长辈缘、爱照顾人"
            "七杀" -> "独立果断、要自主"; "破军" -> "破旧立新、变动大"
            else -> "性格鲜明"
        }
        fun overlap(x: List<String>, y: List<String>) = x.filter { y.contains(it) }
        fun matchText(expect: List<String>, given: List<String>, who: String): String =
            if (expect.isEmpty()) "$who 的夫妻宫无主星，借对宫看，对「对方是否像理想型」不作强判断。"
            else "对方命宫主星（${given.joinToString("、").ifBlank { "无主星" }}）与 $who 夫妻宫主星（${expect.joinToString("、")}）：" +
                 (if (overlap(expect, given).isEmpty())
                      "无重合主星，说明对方气质不直接对应你夫妻宫描绘的形象。"
                      else "重合 ${overlap(expect, given).joinToString("、")}，对方气质与你夫妻宫期待较接近。") +
                 "\n${expect.joinToString("；") { "· $it：${starBrief(it)}" }}"
        out += Point("宫位互参（理想型 vs 真实对方）",
            "【A 看 B】${matchText(aSpouse, bMing, "A")}\n\n【B 看 A】${matchText(bSpouse, aMing, "B")}" +
            "\n说明：宫位互参看的是「对方像不像我夫妻宫描绘的那个人」，重合度高代表容易对上眼，不代表关系一定顺。",
            "【依据】紫微合盘「我的夫妻宫是否像对方命宫」的宫位互参法；星性依传统")

        // 四化互飞：A 的生年四化飞入 B 盘哪些宫
        val aHua = ZiWeiEngine.siHua(a.yearStem)
        val bHua = ZiWeiEngine.siHua(b.yearStem)
        fun flyText(hua: Map<String, String>, target: ZiWeiEngine.ZiWeiChart): String {
            val parts = mutableListOf<String>()
            for ((star, huaName) in hua) {
                val palace = target.palaces.firstOrNull { it.stars.contains(star) }
                if (palace != null) parts.add("$star$huaName → 对方${palace.name}")
            }
            return parts.joinToString("；").ifBlank { "四化主星未落对方盘中主星位" }
        }
        val palaceRoleBrief = mapOf(
            "命宫" to "自我", "夫妻" to "感情", "财帛" to "金钱", "官禄" to "事业",
            "迁移" to "外出环境", "家庭" to "家庭", "田宅" to "家庭", "子女" to "子女",
            "交友" to "人际", "疾厄" to "健康", "福德" to "精神", "父母" to "长辈", "兄弟" to "平辈"
        )
        out += Point("四化互飞（谁牵动谁）",
            "你的生年四化飞入对方盘：${flyText(aHua, b)}。\n" +
            "对方生年四化飞入你盘：${flyText(bHua, a)}。\n" +
            "\n解读：化禄主助益与缘分、化权主主导与要求、化科主名声与体面、化忌主执念与需留心。" +
            "例如「化忌入夫妻」，传统上提示感情宫是这层关系里容易较真、需要多沟通的地方；" +
            "具体落在哪一宫，就把注意力放在对应的生活领域（${palaceRoleBrief.values.distinct().take(6).joinToString("、")}等）。" +
            "四化是引动线索，不是定论。",
            "【依据】紫微四化按生年天干飞星；合盘看双方四化落入对方盘宫位")
        return out
    }

    /** 大白话总结：五条分项（依据上面各层，不新增断语） */
    fun summary(baziPoints: List<Point>, ziweiPoints: List<Point>): List<String> {
        val dayText = baziPoints.firstOrNull()?.text ?: ""
        val godText = baziPoints.getOrNull(1)?.text ?: ""
        val fiveText = baziPoints.getOrNull(2)?.text ?: ""
        val huaText = ziweiPoints.getOrNull(1)?.text ?: ""
        val good = dayText.contains("合") && !dayText.contains("六冲")
        val bad = dayText.contains("六冲") && !dayText.contains("合")
        return listOf(
            "① 底子：${if (good) "日柱层面相合度高，两人容易互相吸引。" else if (bad) "日柱有冲，相处易有摩擦；但合盘看全局，冲不等于不合。" else "日柱合冲不明显，属平稳型组合。"}",
            "② 相处角色：${if (godText.contains("官杀") || godText.contains("财星")) "一方偏主导/经营、一方偏接受，角色感不同很常见，关键是彼此是否舒服。" else "两人十神角色偏平辈式，相处较对等，也容易有竞争心。"}",
            "③ 能量互补：${if (fiveText.contains("相生") || fiveText.contains("滋养")) "五行偏相生，容易互相滋养。" else if (fiveText.contains("相克")) "五行有相克，有张力也有牵引，遇到分歧需多沟通。" else "五行同气或平衡，同频但互补性一般。"}",
            "④ 宫位对位：紫微看「对方像不像我夫妻宫的理想型」，重合度高是加分项，不重合也不代表不合，只是需要多了解彼此差异。",
            "⑤ 需留心的领域：${if (huaText.contains("化忌")) "四化里有化忌，留意它飞入的宫位所对应的生活领域，那里容易较真、需要多花心思。" else "四化无化忌落主星，关系里较少明显的执念点，保持沟通即可。"}"
        )
    }
}
