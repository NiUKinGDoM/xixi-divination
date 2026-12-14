package com.xixi.hiking.nativeapp.divination

/**
 * 八字喜用神判定（何建忠强弱鉴定法 + 扶抑/调候/通关/格局四法）。
 *
 * ★方法学声明（重要）：
 *  1. 旺衰用「何建忠公式」：A=生助日干的干支旺度之和，B=4.5−0.9×当令度，A>B 为强。
 *     此法有完整藏干旺度表与公开算例、多来源公式一致，是本程序可验证的量化口径。
 *  2. 所有量化打分都是命理教学流派的模型，不是命理学公认定理；本程序只用何氏公式这一种，
 *     不混用其它分值体系，避免自相矛盾。
 *  3. 喜用神按扶抑/调候/通关/格局四法给出，每条注明依据；冲突时说明取舍理由。
 *  4. 不预测具体事件，只给五行/十神层面的倾向。命理属传统文化参考。
 */

object BaZiYongShen {

    val STEMS = listOf("甲", "乙", "丙", "丁", "戊", "己", "庚", "辛", "壬", "癸")
    val BRANCHES = listOf("子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥")
    private val ELEMENT = BaZiEngine.STEM_ELEMENT

    /** 地支藏干及旺度比（何氏表，多来源一致） */
    private val CANG_GAN: Map<String, List<Pair<String, Double>>> = mapOf(
        "子" to listOf("癸" to 1.0),
        "丑" to listOf("己" to 0.7, "癸" to 0.2, "辛" to 0.1),
        "寅" to listOf("甲" to 0.7, "丙" to 0.2, "戊" to 0.1),
        "卯" to listOf("乙" to 1.0),
        "辰" to listOf("戊" to 0.7, "乙" to 0.2, "癸" to 0.1),
        "巳" to listOf("丙" to 0.7, "戊" to 0.2, "庚" to 0.1),
        "午" to listOf("丁" to 0.7, "己" to 0.3),
        "未" to listOf("己" to 0.7, "丁" to 0.2, "乙" to 0.1),
        "申" to listOf("庚" to 0.7, "壬" to 0.2, "戊" to 0.1),
        "酉" to listOf("辛" to 1.0),
        "戌" to listOf("戊" to 0.7, "辛" to 0.2, "丁" to 0.1),
        "亥" to listOf("壬" to 0.7, "甲" to 0.3)
    )

    /** 生助某天干的五行：同五行(比劫) + 生我之五行(印) */
    private fun helps(dayStem: String, other: String): Boolean {
        val me = ELEMENT[dayStem] ?: return false
        val it = ELEMENT[other] ?: return false
        return it == me || SHENG_OF[it] == me
    }

    data class Point(val title: String, val text: String, val basis: String)

    data class Result(
        val strength: String,      // 旺极/偏旺/中和/偏弱/弱极
        val a: Double, val b: Double,
        val yongShen: String,      // 用神五行
        val xiShen: String,        // 喜神五行
        val jiShen: String,        // 忌神五行
        val points: List<Point>
    )

    /** 用何氏公式算旺衰。bazi 四柱已含干支 */
    fun judge(b: BaZiEngine.BaZi): Result {
        val dayStem = b.day.stem
        val dayEl = ELEMENT[dayStem] ?: "木"

        // ── A：生助日干的旺度之和 ──
        // 天干：每个生助日干的天干记 1（日主本身不计入 A，何氏算例只算「生助我的」其他字）
        var a = 0.0
        val stems = listOf(b.year.stem, b.month.stem, b.hour.stem)  // 他干
        stems.forEach { if (helps(dayStem, it)) a += 1.0 }
        // 地支：按藏干旺度，生助日干的藏干累加
        val branches = listOf(b.year.branch, b.month.branch, b.day.branch, b.hour.branch)
        branches.forEach { br ->
            CANG_GAN[br]?.forEach { (gan, weight) ->
                if (helps(dayStem, gan)) a += weight
            }
        }

        // ── N：当令度 = 月支藏干中与日干同五行者的旺度 ──
        var n = 0.0
        CANG_GAN[b.month.branch]?.forEach { (gan, weight) ->
            if (ELEMENT[gan] == dayEl) n += weight
        }
        val bb = 4.5 - 0.9 * n   // 平衡标准值

        // ── 五档判定 ──
        val diff = a - bb
        val strength = when {
            diff > 1.5 -> "旺极"
            diff > 0.3 -> "偏旺"
            diff >= -0.3 -> "中和"
            diff >= -1.5 -> "偏弱"
            else -> "弱极"
        }

        // ── 扶抑取用 ──
        val shengMe = SHENG_OF.entries.firstOrNull { it.value == dayEl }?.key ?: "水"  // 生我=印
        val woSheng = SHENG_OF[dayEl] ?: "火"    // 我生=食伤
        val woKe = KE_OF[dayEl] ?: "金"          // 我克=财
        val keWo = KE_OF.entries.firstOrNull { it.value == dayEl }?.key ?: "土"  // 克我=官杀
        val (yong, xi, ji) = when (strength) {
            "旺极", "偏旺" -> Triple(woKe, woSheng, shengMe)  // 身旺：取财(耗)、食伤(泄)；忌印比
            "中和" -> Triple(woSheng, woKe, keWo)             // 中和：取食伤泄秀、财；忌官杀过度
            else -> Triple(shengMe, dayEl, woKe)              // 身弱：取印(生)、比劫(扶)；忌财
        }

        val out = mutableListOf<Point>()

        // 1 旺衰量化
        out += Point("日主旺衰（何氏公式）",
            "生助日主${dayStem}的干支旺度 A=$a；月令当令度 N=$n，平衡值 B=4.5−0.9×$n=$bb。" +
            "A${if (a > bb) ">" else if (a < bb) "<" else "="}B，差值 ${String.format("%.2f", diff)} → 判为「$strength」。" +
            "\n说明：这是何建忠强弱鉴定法的量化结果，只按生助力量与当令度算，不含刑冲合化；" +
            "量化是流派模型、非命理公认定理，请结合下面四法交叉看。",
            "【依据】何建忠《八字强弱鉴定法》：天干记1、地支按藏干旺度，A=生助之和，B=4.5−0.9×当令度")

        // 2 藏干与通根
        val rootInfo = branches.mapIndexed { i, br ->
            val cang = CANG_GAN[br]?.joinToString("、") { "${it.first}${it.second}" } ?: ""
            "${BRANCHES[i]}支藏：$cang"
        }.joinToString("\n")
        out += Point("地支藏干与通根（得地）",
            rootInfo + "\n日主$dayStem 属$dayEl；上表标注了每支藏干及旺度（本气0.7~1.0、中气0.2、余气0.1）。" +
            "「透干」看天干是否露出，「通根」看地支藏干是否有同五行——本气根最深、余气最浅。",
            "【依据】地支藏干旺度表（何氏）；本气>中气>余气，通根重于虚透")

        // 3 扶抑
        out += Point("扶抑取用（核心）",
            "日主$strength → " + when (strength) {
                "旺极", "偏旺" -> "身旺宜克泄耗：用神取【$yong】（我克者为财，耗身），喜神【$xi】（我生者食伤，泄秀），忌【$ji】（生我者印，再助身）。"
                "中和" -> "中和宜顺势流通：用神取【$yong】（食伤泄秀），喜神【$xi】（财），忌【$ji】（官杀过度克身）。"
                else -> "身弱宜生扶：用神取【$yong】（生我者印），喜神【$xi】（同我者比劫），忌【$ji】（我克者财，耗身）。"
            } + "\n「扶抑是补偏不是补缺」——五行缺不等于要用，缺而未失衡就不必补。",
            "【依据】扶抑法：身旺取克泄耗、身弱取生扶，《滴天髓》《子平真诠》通例")

        // 4 调候（《穷通宝鉴》十干十二月表，第一优先）
        val monthBranch = b.month.branch
        val tiaoHou = TIAO_HOU[dayStem]?.get(monthBranch) ?: "—"
        val seasonNote = when (monthBranch) {
            "亥", "子", "丑" -> "冬生寒，调候以火（丙为太阳、丁为灯烛）暖局为先"
            "巳", "午", "未" -> "夏生燥，调候以水（壬癸）润局为先"
            else -> "春秋温和，调候与扶抑多不冲突"
        }
        out += Point("调候（《穷通宝鉴》）",
            "日主$dayStem 生于${monthBranch}月，调候用神为【$tiaoHou】（首字为主、其后为佐）。$seasonNote。" +
            "\n调候用神成立需三条件：透干有根、不受克破、不被合去——其中「有根」最重要；" +
            "若冬火透干而地支无根，叫「调候虚浮」，有名无实。" +
            "\n取舍：寒暖极端时调候优先于扶抑；若调候与扶抑一致则力量加倍。",
            "【依据】《穷通宝鉴》十干生十二月调候用神表；冬取火、夏取水")

        // 5 通关（五行相战）
        val elementCounts = mutableMapOf("木" to 0, "火" to 0, "土" to 0, "金" to 0, "水" to 0)
        stems.forEach { val el = ELEMENT[it] ?: "木"; elementCounts[el] = (elementCounts[el] ?: 0) + 1 }
        branches.forEach { br ->
            CANG_GAN[br]?.firstOrNull()?.let { (gan, _) ->
                val el = ELEMENT[gan] ?: "木"
                elementCounts[el] = (elementCounts[el] ?: 0) + 1
            }
        }
        val top2 = elementCounts.toList().sortedByDescending { it.second }.take(2)
        val tongGuan = if (top2.size >= 2) TONG_GUAN[setOf(top2[0].first, top2[1].first)] else null
        out += Point("通关（五行相战）",
            if (tongGuan != null && top2[0].second - top2[1].second <= 2)
                "五行偏旺者：${top2[0].first}(${top2[0].second})、${top2[1].first}(${top2[1].second})，两行力量接近、可能相战。" +
                "按通关法，取【$tongGuan】为通关之神（$top2 相战，中间隔一位可化克为生）。" +
                "\n注意：须两行势均才需通关；一方独大属「病药」范畴，不合用通关。本程序只做提示，实际是否取用需核其是否得力。"
            else "命局未见明显两行势均相战（偏旺：${top2[0].first}${top2[0].second}，次：${top2.getOrNull(1)?.first}${top2.getOrNull(1)?.second}），通关神不取。"
            ,
            "【依据】通关法：A克B取「A所生又能生B」的五行；金木战取水、木土战取火等")

        // 6 病药与结论
        out += Point("病药定案（综合结论）",
            "本局最大之「病」：${if (strength == "偏旺" || strength == "旺极") "日主$strength，生助太过" else if (strength == "偏弱" || strength == "弱极") "日主$strength，生助不足" else "五行相对流通，无明显偏枯"}。" +
            "\n药（用神）：【$yong】，喜神：【$xi】，忌神：【$ji】。" +
            (if (tiaoHou != "—") " 调候【$tiaoHou】优先度最高，若与扶抑用神不同，寒暖极端时从调候。" else "") +
            "\n四法优先级：调候（寒暖极端）> 通关（两行相战）> 扶抑（常规）；多法一致时最可靠，冲突时取更紧迫的失衡。",
            "【依据】《神峰通考》病药说 + 四法优先级通例；冲突取舍已注明")

        return Result(strength, a, bb, yong, xi, ji, out)
    }

    /**
     * 《穷通宝鉴》十干十二月调候用神（2026-12-15 按公开权威表重抄，多源交叉核对）。
     * 存「主用+佐用」全串，如甲寅="丙癸"（丙为主、癸为佐），比旧版只取第一字准。
     * 来源：玄门命理调候总表、易德轩《十天干生十二月调候用神诀》、周新春用神提纲，三处一致者为准。
     */
    private val TIAO_HOU: Map<String, Map<String, String>> = mapOf(
        "甲" to mapOf("寅" to "丙癸", "卯" to "庚丙丁", "辰" to "庚丁壬", "巳" to "癸丁庚", "午" to "癸丁庚", "未" to "癸丁庚", "申" to "庚丁壬", "酉" to "庚丁丙", "戌" to "庚甲丁壬癸", "亥" to "庚丁丙戊", "子" to "丙丁庚戊", "丑" to "丙丁庚"),
        "乙" to mapOf("寅" to "丙癸", "卯" to "丙癸", "辰" to "癸丙戊", "巳" to "癸", "午" to "癸丙", "未" to "癸丙", "申" to "癸丙己", "酉" to "癸丙丁己", "戌" to "癸辛己", "亥" to "丙戊", "子" to "丙", "丑" to "丙"),
        "丙" to mapOf("寅" to "壬甲", "卯" to "壬甲", "辰" to "壬甲", "巳" to "壬癸甲", "午" to "壬庚", "未" to "壬庚", "申" to "壬戊", "酉" to "壬癸", "戌" to "甲壬", "亥" to "甲戊壬", "子" to "壬戊", "丑" to "壬甲"),
        "丁" to mapOf("寅" to "甲庚", "卯" to "甲庚", "辰" to "甲庚", "巳" to "甲庚", "午" to "壬庚癸", "未" to "甲壬庚", "申" to "甲庚丙", "酉" to "甲庚丙戊", "戌" to "甲庚戊", "亥" to "甲庚", "子" to "甲庚", "丑" to "甲庚"),
        "戊" to mapOf("寅" to "丙甲癸", "卯" to "丙甲癸", "辰" to "甲丙癸", "巳" to "甲丙癸", "午" to "壬甲丙", "未" to "癸丙甲", "申" to "丙癸", "酉" to "丙癸", "戌" to "甲丙癸", "亥" to "甲丙", "子" to "丙甲", "丑" to "丙甲"),
        "己" to mapOf("寅" to "丙庚甲", "卯" to "甲癸丙", "辰" to "甲癸丙", "巳" to "甲癸丙", "午" to "癸丙", "未" to "癸丙", "申" to "癸丙", "酉" to "丙癸", "戌" to "甲丙戊", "亥" to "丙甲戊", "子" to "丙甲戊", "丑" to "丙甲"),
        "庚" to mapOf("寅" to "丙甲戊丁", "卯" to "丁甲丙戊", "辰" to "甲丁", "巳" to "戊丙丁", "午" to "壬癸", "未" to "丁甲", "申" to "丁甲", "酉" to "丁甲丙", "戌" to "甲壬", "亥" to "丁丙", "子" to "丁甲丙", "丑" to "丙丁甲"),
        "辛" to mapOf("寅" to "丙戊壬甲", "卯" to "壬甲", "辰" to "壬甲", "巳" to "壬甲", "午" to "壬庚癸", "未" to "壬庚甲", "申" to "壬甲戊", "酉" to "壬甲", "戌" to "壬甲", "亥" to "壬甲", "子" to "丙壬", "丑" to "丙壬"),
        "壬" to mapOf("寅" to "庚丙戊", "卯" to "戊庚", "辰" to "甲庚", "巳" to "壬甲", "午" to "壬庚", "未" to "辛甲", "申" to "戊丁", "酉" to "甲庚", "戌" to "甲丙", "亥" to "戊丙", "子" to "戊丙", "丑" to "丙甲"),
        "癸" to mapOf("寅" to "辛丙", "卯" to "辛丙", "辰" to "辛", "巳" to "辛", "午" to "庚辛壬", "未" to "庚辛", "申" to "辛壬", "酉" to "辛甲", "戌" to "辛甲", "亥" to "庚", "子" to "丙", "丑" to "丙丁")
    )

    /** 五行相战 → 通关神 */
    private val TONG_GUAN: Map<Set<String>, String> = mapOf(
        setOf("金", "木") to "水", setOf("木", "土") to "火",
        setOf("土", "水") to "金", setOf("水", "火") to "木",
        setOf("火", "金") to "土"
    )
}
