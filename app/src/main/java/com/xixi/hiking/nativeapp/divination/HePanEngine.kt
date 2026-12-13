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
        out += Point("十神角色",
            "在${a.day.stem}日主眼里，对方是「$aSeesB」；反过来在${b.day.stem}日主眼里，你是「$bSeesA」。十神定相处底色：官杀带约束感、财星带经营感、印星像靠山、食伤多表达、比劫是平辈式相处。",
            "【依据】十神以日干为我、按五行生克与阴阳定，合盘看对方日主在我盘的十神")

        // ③五行互补：看双方日主五行生克（简化版，不编喜用神——喜用需精确身强弱判定，不做）
        val ea = BaZiEngine.STEM_ELEMENT[a.day.stem] ?: "木"
        val eb = BaZiEngine.STEM_ELEMENT[b.day.stem] ?: "木"
        val mutual = (SHENG_OF[ea] == eb && SHENG_OF[eb] == ea)
        out += Point("五行互动",
            when {
                mutual -> "两人日主五行相生循环（$ea↔$eb），彼此滋养的象。"
                SHENG_OF[ea] == eb -> "$ea 生 $eb，一方主导付出、一方接受。"
                SHENG_OF[eb] == ea -> "$eb 生 $ea，一方主导付出、一方接受。"
                KE_OF[ea] == eb || KE_OF[eb] == ea -> "两五行相克（$ea/$eb），有张力也有牵引，需看全局有无化解。"
                else -> "同为$ea 气，同频但缺少互补。"
            },
            "【依据】五行生克为命理通例；不妄断「喜用神」（需精确身强弱与大运，本程序不做）")

        // ④配偶星：男看财、女看官（同性伴侣不适用，明确说明）
        val spouseLine = if ((a.gender == "男" && b.gender == "女") || (a.gender == "女" && b.gender == "男")) {
            val male = if (a.gender == "男") a else b
            val female = if (a.gender == "女") a else b
            val maleSees = BaZiEngine.tenGod(male.day.stem, female.day.stem)
            "传统以男命财星为妻、女命官杀为夫。此处男方看女方日主为「$maleSees」。"
        } else "同性伴侣不适用「男看财、女看官」的分法，以上面日柱、十神、五行三层为准。"
        out += Point("配偶星", spouseLine,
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
        out += Point("宫位互参",
            "对方命宫主星（${bMing.joinToString("、").ifBlank { "无主星" }}）落入你的夫妻宫的情况：" +
            (if (overlapA.isEmpty()) "无重合主星，说明对方命宫主星不在你夫妻宫。" else "有 ${overlapA.joinToString("、")} 重合，对方气质与你夫妻宫描绘的对象相合。") +
            " 反向：${if (overlapB.isEmpty()) "你的命宫主星未落对方夫妻宫。" else "有 ${overlapB.joinToString("、")} 重合。"}",
            "【依据】紫微合盘「我的夫妻宫是否像对方命宫」的宫位互参法")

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
        out += Point("四化互飞",
            "你的生年四化飞入对方盘：${flyText(aHua, b)}。对方生年四化飞入你盘：${flyText(bHua, a)}。化禄多主助益、化忌多主该宫领域需留心。",
            "【依据】紫微四化按生年天干飞星，合盘看双方四化落入对方盘宫位")
        return out
    }

    /** 大白话总结：三句话（依据上面各层，不新增断语） */
    fun summary(baziPoints: List<Point>, ziweiPoints: List<Point>): List<String> {
        val dayText = baziPoints.firstOrNull()?.text ?: ""
        val good = dayText.contains("合") && !dayText.contains("六冲")
        val bad = dayText.contains("六冲") && !dayText.contains("合")
        return listOf(
            if (good) "日柱层面相合度高，两人底子容易互相吸引。" else if (bad) "日柱有冲，相处中容易有摩擦，但合盘看全局、冲不等于不合。" else "日柱合冲不明显，属于平稳型组合。",
            "十神与五行层看相处模式：谁付出多、谁主导、哪种沟通方式更顺，具体看上面十神角色与五行互动两条。",
            "紫微宫位互参与四化互飞提示：留意四化化忌飞入的宫位领域，那是关系里需要多花心的地方。"
        )
    }
}
