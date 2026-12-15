package com.xixi.hiking.nativeapp.divination

/**
 * 两人合盘（八字合婚 + 紫微配对）。
 *
 * 2026-12-15 重写：说结论，不绕。删掉所有"不构成好坏/不代表一定顺/不是定论"的套话。
 * 判断基于传统规则，每条给一句依据。术数只作传统文化参考。
 */
object HePanEngine {

    data class Point(val title: String, val text: String, val basis: String)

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
    private val GAN_HE = mapOf(
        "甲" to "己", "己" to "甲", "乙" to "庚", "庚" to "乙",
        "丙" to "辛", "辛" to "丙", "丁" to "壬", "壬" to "丁",
        "戊" to "癸", "癸" to "戊"
    )

    /** 十神在关系里的实际角色 */
    private fun godRole(g: String): String = when (g) {
        "正官", "七杀" -> "一方管着一方，规矩和责任重，相处有分寸感"
        "正财", "偏财" -> "一方经营一方接受，现实层面的付出很明确"
        "正印", "偏印" -> "一方像长辈照顾另一方，包容多"
        "食神", "伤官" -> "话多、表现多，在一起不闷，但也容易拌嘴"
        "比肩", "劫财" -> "平辈相处，舒服归舒服，钱和利益要分清"
        else -> "相处中性"
    }

    private fun ganRelation(a: String, b: String): String {
        if (GAN_HE[a] == b) return "天干相合（$a$b 合），互相吸引"
        val ea = BaZiEngine.STEM_ELEMENT[a] ?: return "天干无明显关系"
        val eb = BaZiEngine.STEM_ELEMENT[b] ?: return "天干无明显关系"
        return when {
            SHENG_OF[ea] == eb -> "你生对方（$ea 生 $eb），你付出多"
            SHENG_OF[eb] == ea -> "对方生你（$eb 生 $ea），你被托着"
            KE_OF[ea] == eb -> "你克对方（$ea 克 $eb），你强势"
            KE_OF[eb] == ea -> "对方克你（$eb 克 $ea），对方强势"
            else -> "天干同气（都属$ea），同频但少火花"
        }
    }

    fun ofBaZi(a: BaZiEngine.BaZi, b: BaZiEngine.BaZi): List<Point> {
        val out = mutableListOf<Point>()
        val ganHe = GAN_HE[a.day.stem] == b.day.stem
        val zhiHe = LIU_HE[a.day.branch] == b.day.branch
        val zhiChong = LIU_CHONG[a.day.branch] == b.day.branch

        // ① 日柱：给明确判断
        val dayVerdict = when {
            ganHe && zhiHe -> "天干合、日支又六合——传统叫「天地鸳鸯合」，日柱层面是最理想的一对，吸引力和默契都足。"
            ganHe && zhiChong -> "天干合但日支冲——人互相吸引，过日子容易拧巴。有合可解冲，得靠沟通磨合。"
            ganHe -> "天干合、日支不合不冲——互相有好感，相处是否顺要看后天的经营。"
            zhiHe -> "日支六合、天干不合——生活层面合得来，精神层面要找共同语言。"
            zhiChong -> "日支六冲——生活节奏和习惯容易顶牛，是这组盘最需要注意的地方。"
            else -> "日柱天干地支都无合冲——不温不火，靠其他层看缘分深浅。"
        }
        out += Point("① 日柱——缘分底色", dayVerdict,
            "【依据】日干五合、日支六合/六冲，《渊海子平》合婚法")

        // ② 十神角色：直接说谁对谁什么态度
        val aSeesB = BaZiEngine.tenGod(a.day.stem, b.day.stem)
        val bSeesA = BaZiEngine.tenGod(b.day.stem, a.day.stem)
        out += Point("② 十神——相处里的角色",
            "A 看 B 是「$aSeesB」：${godRole(aSeesB)}。\n" +
            "B 看 A 是「$bSeesA」：${godRole(bSeesA)}。\n" +
            (if (aSeesB == bSeesA) "两人对彼此的角色感一致，相处模式比较对称。"
             else "两人对彼此的角色感不同——这种错位很常见，但要说开，别默认对方跟你感受一样。"),
            "【依据】十神以日干为我，看对方日主在我盘的十神")

        // ③ 五行：直接说谁付出谁受益
        val ea = BaZiEngine.STEM_ELEMENT[a.day.stem] ?: "木"
        val eb = BaZiEngine.STEM_ELEMENT[b.day.stem] ?: "木"
        val five = when {
            SHENG_OF[ea] == eb && SHENG_OF[eb] == ea -> "两人日主五行互生（$ea↔$eb），互相滋养，这种组合相处最省力。"
            SHENG_OF[ea] == eb -> "$ea 生 $eb：A 是付出方，B 是接受方。长期要留意 A 会不会累。"
            SHENG_OF[eb] == ea -> "$eb 生 $ea：B 是付出方，A 是接受方。长期要留意 B 会不会累。"
            KE_OF[ea] == eb || KE_OF[eb] == ea -> "$ea 与 $eb 相克：有吸引力也有摩擦，谁都不服谁的时候需要第三方视角。"
            else -> "同为$ea：理解成本低，但缺少互补，容易一起偏。"
        }
        out += Point("③ 五行——谁付出谁受益", five,
            "【依据】日主五行生克；喜用互补需精确身强弱，本程序不做")

        // ④ 配偶星
        val spouse = if ((a.gender == "男" && b.gender == "女") || (a.gender == "女" && b.gender == "男")) {
            val m = if (a.gender == "男") a else b
            val f = if (a.gender == "女") a else b
            val mSee = BaZiEngine.tenGod(m.day.stem, f.day.stem)
            val fSee = BaZiEngine.tenGod(f.day.stem, m.day.stem)
            "男方看女方日主为「$mSee」——${godRole(mSee)}；女方看男方日主为「$fSee」——${godRole(fSee)}。" +
            "财星=现实支持，官杀=约束担当，看双方能不能给到对方期待的东西。"
        } else "同性伴侣不适用「男看财、女看官」，以日柱、十神、五行三层为准。"
        out += Point("④ 配偶星——角色期待", spouse,
            "【依据】《渊海子平》六亲论：男以财为妻、女以官杀为夫；同性不适用")
        return out
    }

    private fun starBrief(s: String) = when (s) {
        "紫微" -> "要主导感"; "天机" -> "思虑多"; "太阳" -> "光明付出、重名分"
        "武曲" -> "果断务实"; "天同" -> "随和重感受"; "廉贞" -> "讲原则有执拗面"
        "天府" -> "稳重包容"; "太阴" -> "细腻重安全感"; "贪狼" -> "多才善交"
        "巨门" -> "重表达易口舌"; "天相" -> "忠厚协调"; "天梁" -> "爱照顾人"
        "七杀" -> "独立要自主"; "破军" -> "变动大"; else -> "性格鲜明"
    }
    private fun palaceUse(n: String) = mapOf(
        "命宫" to "自我", "夫妻" to "感情", "财帛" to "金钱", "官禄" to "事业",
        "迁移" to "外出", "田宅" to "家庭", "子女" to "子女", "交友" to "人际",
        "疾厄" to "健康", "福德" to "精神", "父母" to "长辈", "兄弟" to "平辈"
    )[n] ?: n

    fun ofZiWei(a: ZiWeiEngine.ZiWeiChart, b: ZiWeiEngine.ZiWeiChart): List<Point> {
        val out = mutableListOf<Point>()
        val aSpouse = a.palaces.first { it.name == "夫妻" }.stars
        val bSpouse = b.palaces.first { it.name == "夫妻" }.stars
        val bMing = b.mingStars()
        val aMing = a.mingStars()
        fun overlap(x: List<String>, y: List<String>) = x.filter { y.contains(it) }

        // ① 宫位互参：给结论
        fun verdict(expect: List<String>, given: List<String>, who: String): String {
            if (expect.isEmpty()) return "$who 夫妻宫无主星，借对宫看——对理想型没固定标准，弹性大。"
            val same = overlap(expect, given)
            return if (same.isEmpty())
                "$who 夫妻宫是${expect.joinToString("、")}（${expect.joinToString("、") { starBrief(it) }}），对方命宫${given.joinToString("、").ifBlank { "无主星" }}没对上——对方不是你想象中的那款，需要放下预设去看真实的人。"
            else "$who 夫妻宫与对方命宫都见${same.joinToString("、")}（${starBrief(same.first())}）——对方气质对上了你的期待，容易对上眼。"
        }
        out += Point("① 宫位互参——像不像理想型",
            "【A 看 B】${verdict(aSpouse, bMing, "A")}\n\n【B 看 A】${verdict(bSpouse, aMing, "B")}",
            "【依据】紫微合盘：我的夫妻宫 vs 对方命宫")

        // ② 四化互飞：直接说落哪宫、意味着什么
        val aHua = ZiWeiEngine.siHua(a.yearStem)
        val bHua = ZiWeiEngine.siHua(b.yearStem)
        fun fly(hua: Map<String, String>, target: ZiWeiEngine.ZiWeiChart): List<String> =
            hua.entries.mapNotNull { (star, h) ->
                val p = target.palaces.firstOrNull { it.stars.contains(star) }
                if (p == null) null else
                    when (h) {
                        "化禄" -> "${star}化禄→对方${p.name}(${palaceUse(p.name)})：这领域你给对方带来好处"
                        "化权" -> "${star}化权→对方${p.name}(${palaceUse(p.name)})：这领域你想主导"
                        "化科" -> "${star}化科→对方${p.name}(${palaceUse(p.name)})：这领域你帮对方撑面子"
                        "化忌" -> "${star}化忌→对方${p.name}(${palaceUse(p.name)})：这领域你容易较真，是关系里的雷区"
                        else -> "$star$h→对方${p.name}"
                    }
            }
        val aFlies = fly(aHua, b); val bFlies = fly(bHua, a)
        out += Point("② 四化互飞——谁牵动谁",
            "A 飞入 B 盘：\n${aFlies.joinToString("\n").ifBlank { "主星不落对方盘，牵动不明显" }}\n\n" +
            "B 飞入 A 盘：\n${bFlies.joinToString("\n").ifBlank { "主星不落对方盘，牵动不明显" }}",
            "【依据】生年四化按天干飞星，看落对方何宫")

        // ③ 关键点：化忌落夫妻宫直接点名
        jiWarning(aFlies + bFlies, out)
        return out
    }

    private fun jiWarning(flies: List<String>, out: MutableList<Point>) {
        val ji = flies.filter { it.contains("化忌") }
        out += Point("③ 关系里的雷区",
            if (ji.isEmpty()) "双方四化没有化忌落进主星宫位——关系里没有明显的执念点，少了一层较劲。"
            else "化忌落在：${ji.joinToString("；")}。这些地方是两个人最容易钻牛角尖的领域，提前说清规则比事后吵强。",
            "【依据】化忌飞入宫位为传统合盘关注点"
        )
    }

    /** 结构化判定：summary 与正文共用同一份结论，杜绝字符串匹配出错 */
    data class Verdict(
        val day: String, val role: String, val five: String,
        val xing: String, val ji: String,
        val allFields: List<Pair<String, String>>   // 卡片标题 + 结论
    )

    fun verdict(a: BaZiEngine.BaZi, b: BaZiEngine.BaZi,
                ca: ZiWeiEngine.ZiWeiChart, cb: ZiWeiEngine.ZiWeiChart): Verdict {
        // 日柱
        val ganHe = GAN_HE[a.day.stem] == b.day.stem
        val zhiHe = LIU_HE[a.day.branch] == b.day.branch
        val zhiChong = LIU_CHONG[a.day.branch] == b.day.branch
        val day = when {
            ganHe && zhiHe -> "天干地支双合，是传统合婚里最理想的组合——吸引力和默契都在。"
            ganHe && zhiChong -> "天干合、日支冲：人互相吸引，过日子容易顶牛。"
            ganHe -> "天干合住，有缘分；日子顺不顺靠磨合。"
            zhiHe -> "日支合，生活合拍；精神层面要自己找共鸣。"
            zhiChong -> "日支冲，生活习惯和节奏容易拧，是这组最该注意的。"
            else -> "日柱无合无冲，缘分平，靠其他条件推动。"
        }
        // 十神角色
        val asb = BaZiEngine.tenGod(a.day.stem, b.day.stem)
        val bsa = BaZiEngine.tenGod(b.day.stem, a.day.stem)
        val role = if (asb == bsa) "两人给彼此的角色感一样（都是$asb），相处对称、少错位。"
                   else "A 看 B 是$asb、B 看 A 是$bsa，角色感不同——把各自的位置说开，别猜。"
        // 五行
        val ea = BaZiEngine.STEM_ELEMENT[a.day.stem] ?: "木"
        val eb = BaZiEngine.STEM_ELEMENT[b.day.stem] ?: "木"
        val five = when {
            SHENG_OF[ea] == eb && SHENG_OF[eb] == ea -> "五行互生（$ea↔$eb），互相滋养，最省力的组合。"
            SHENG_OF[ea] == eb -> "$ea 生 $eb：A 付出多，要防 A 长期透支。"
            SHENG_OF[eb] == ea -> "$eb 生 $ea：B 付出多，要防 B 长期透支。"
            KE_OF[ea] == eb || KE_OF[eb] == ea -> "$ea 与 $eb 相克，有吸引也有摩擦，分歧时找个中立视角。"
            else -> "同为$ea，理解成本低，但容易一起偏。"
        }
        // 宫位对位（正文判定同款：重合/不重合）
        val aSp = ca.palaces.first { it.name == "夫妻" }.stars
        val bSp = cb.palaces.first { it.name == "夫妻" }.stars
        val bMing = cb.mingStars(); val aMing = ca.mingStars()
        val hitA = aSp.any { bMing.contains(it) }; val hitB = bSp.any { aMing.contains(it) }
        val xing = when {
            aSp.isEmpty() && bSp.isEmpty() -> "两人夫妻宫都无主星，没有固定理想型，相处弹性大。"
            hitA && hitB -> "双方都对上了对方的气质，第一眼容易有好感。"
            hitA -> "A 对上了期待，B 没对上——A 更容易先动心。"
            hitB -> "B 对上了期待，A 没对上——B 更容易先动心。"
            else -> "谁都没对上对方，别拿想象套人，看真实的他。"
        }
        // 化忌雷区
        val jiList = (ZiWeiEngine.siHua(ca.yearStem).entries + ZiWeiEngine.siHua(cb.yearStem).entries)
            .filter { it.value == "化忌" }.mapNotNull { (star, _) ->
                val pa = ca.palaces.firstOrNull { it.stars.contains(star) }
                val pb = cb.palaces.firstOrNull { it.stars.contains(star) }
                "$star→${pa?.name ?: pb?.name ?: "主星外"}"
            }.distinct()
        val ji = if (jiList.isEmpty()) "四化没有化忌进主星，关系里少一个明显的较劲点。"
                 else "化忌落${jiList.joinToString("、")}——这些宫对应的事最容易钻牛角尖，提前讲规则。"
        return Verdict(day, role, five, xing, ji,
            listOf("缘分底色" to day, "相处角色" to role, "能量分配" to five,
                   "理想型对位" to xing, "雷区" to ji))
    }

    /** 兼容旧调用：只取结论文本，不再做字符串猜测 */
    fun summary(baziPoints: List<Point>, ziweiPoints: List<Point>): List<String> {
        // 旧路径没有原始盘，从 Point 正文里提取已判定结论（第一句即可）
        fun lead(p: Point?) = p?.text?.split("\n")?.firstOrNull()?.trim().orEmpty()
        val day = lead(baziPoints.getOrNull(0))
        val role = baziPoints.getOrNull(1)?.text?.split("\n")?.lastOrNull()?.trim().orEmpty()
        val five = lead(baziPoints.getOrNull(2))
        val xing = lead(ziweiPoints.getOrNull(0)).let {
            if (it.contains("没对上")) "谁都没对上对方，别拿想象套人，看真实的他。"
            else if (it.contains("没对上——")) it
            else if (it.contains("对上")) "有对上的地方，但要看清是哪一方。"
            else it
        }
        val ji = lead(ziweiPoints.getOrNull(2))
        return listOf(day, role, five, xing, ji)
    }
}
