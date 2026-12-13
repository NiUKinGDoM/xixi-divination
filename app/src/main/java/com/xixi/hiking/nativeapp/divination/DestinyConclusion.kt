package com.xixi.hiking.nativeapp.divination

import java.util.Calendar

/**
 * 八字 / 紫微综总结论 + 近七天运势。
 *
 * 每条都基于已算出的结构（旺衰/喜用/大运/流年；命宫/大限/流年四化），
 * 只写"倾向、重点、留意"，不预测具体事件，末尾标【依据】。
 */
object DestinyConclusion {

    data class Line(val title: String, val text: String, val basis: String)

    /** 八字综合总结（5条） */
    fun ofBaZi(b: BaZiEngine.BaZi, ys: BaZiYongShen.Result, age: Int): List<Line> {
        val out = mutableListOf<Line>()
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val dyStep = if (age >= b.startAge) (age - b.startAge) / 10 + 1 else 0
        val dy = if (dyStep >= 1) BaZiEngine.daYun(b, dyStep) else null
        val ln = BaZiEngine.liuNian(year)
        val lnGod = BaZiEngine.tenGod(b.day.stem, ln.stem)

        out += Line("① 命局一句话",
            "${b.day.stem}日主属${BaZiEngine.STEM_ELEMENT[b.day.stem]}，判为「${ys.strength}」；" +
            "用神【${ys.yongShen}】、喜神【${ys.xiShen}】、忌神【${ys.jiShen}】。" +
            "这是全盘的定盘星——后面大运流年的好坏，主要看它们是在帮你（喜用）还是耗你（忌神）。",
            "【依据】何建忠旺衰公式 + 扶抑/调候/通关/病药四法")

        out += Line("② 格局与用神取向",
            "身${if (ys.strength.contains("旺")) "旺宜克泄耗" else if (ys.strength.contains("弱")) "弱宜生扶" else "中和宜流通"}，" +
            "取【${ys.yongShen}】为用——落到生活里：${elementLife(ys.yongShen)}。" +
            "调候列出的是${ys.points.firstOrNull { it.title.startsWith("4") }?.text?.take(40) ?: "寒暖平衡"}，寒暖极端时它优先。",
            "【依据】扶抑法 + 《穷通宝鉴》调候；用神五行对应生活领域为通俗映射")

        if (dy != null) {
            val dyGod = BaZiEngine.tenGod(b.day.stem, dy.stem)
            out += Line("③ 十年大运（$dy）",
                "当前第${dyStep}步大运「$dy」，十神${dyGod}——${dynastyHint(dyGod)}。" +
                "大运是十年主线：${if (ys.yongShen == BaZiEngine.STEM_ELEMENT[dy.stem]) "大运天干正是你的用神，这十年相对顺。"
                                    else if (ys.jiShen == BaZiEngine.STEM_ELEMENT[dy.stem]) "大运天干是你的忌神，这十年需多费力。"
                                    else "大运五行非直接喜忌，看流年引动。"}",
                "【依据】大运干支十神 + 与用神/忌神五行比对")
        } else {
            out += Line("③ 十年大运", "约${b.startAge}岁起运，当前早年阶段以流年与家庭环境为主。",
                "【依据】起运按生日至节交接天数折算")
        }

        out += Line("④ $year 流年（$ln）",
            "流年「$ln」，天干对你为${lnGod}。${dynastyHint(lnGod)}" +
            "\n与用神的关系：${if (ys.yongShen == BaZiEngine.STEM_ELEMENT[ln.stem]) "流年天干为用神，今年是相对发力的一年。"
                              else if (ys.jiShen == BaZiEngine.STEM_ELEMENT[ln.stem]) "流年天干为忌神，今年宜守、别硬冲。"
                              else "流年非直接喜忌，随大运走。"}。具体应事看全局，不单断。",
            "【依据】流年干支十神 + 与用神/忌神五行比对")

        out += Line("⑤ 给你的三句话",
            "1）认清用神【${ys.yongShen}】：顺势的领域更容易出结果。\n" +
            "2）${if (dy != null) "大运${dy}定十年基调，" else ""}流年只是当年的触发，别被单年情绪带跑。\n" +
            "3）术数是传统文化参考，重大决定靠现实条件与专业意见。",
            "【依据】以上四条的归纳；不构成投资、婚恋、医疗决策依据")
        return out
    }

    /** 紫微综合总结（5条） */
    fun ofZiWei(c: ZiWeiEngine.ZiWeiChart, gender: String, age: Int): List<Line> {
        val out = mutableListOf<Line>()
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val ming = c.mingStars()
        val step = if (age >= c.ju.number) (age - c.ju.number) / 10 else 0
        val dx = if (step >= 1) ZiWeiEngine.daXian(c, gender, step) else null
        val lnStem = BaZiEngine.STEMS[Math.floorMod(year - 1984, 10)]
        val lnBranch = BaZiEngine.BRANCHES[Math.floorMod(year - 4, 12)]
        val liu = c.palaceOf(lnBranch)
        val hua = ZiWeiEngine.siHua(lnStem)

        out += Line("① 命格一句话",
            "${c.ju.name}，命宫在${c.mingBranch}" +
            (if (ming.isEmpty()) "（空宫借对宫看）" else "坐${ming.joinToString("、")}") +
            "，身宫落${c.shenBranch}。命宫定你是谁、身宫定你后天往哪使劲，两宫合看才是完整底色。",
            "【依据】命宫/身宫定位 + 五行局 + 主星星性")

        out += Line("② 命宫主星的性格提示",
            if (ming.isEmpty()) "命宫无主星，重点看迁移宫与三方四正——这类盘重环境与后天舞台。"
            else ming.joinToString("\n") { "· $it：${starBrief(it)}" },
            "【依据】十四主星传统星性")

        if (dx != null) {
            out += Line("③ 十年大限（${dx.name}宫）",
                "第${step + 1}大限走「${dx.name}」（${palaceRole(dx.name)}），约${c.ju.number + (step-1)*10}岁起。" +
                (if (dx.stars.isNotEmpty()) "宫内有${dx.stars.joinToString("、")}，这十年主题带${starBrief(dx.stars.first())}的色彩。"
                 else "宫内无主星，看对宫与三方四正。") +
                "大限是阶段主题，不是吉凶判决。",
                "【依据】大限自命宫起每宫十年，阳男阴女顺行")
        } else {
            out += Line("③ 十年大限", "约${c.ju.number}岁上大限，早年看命宫与家庭。",
                "【依据】五行局数定起大限年龄")
        }

        out += Line("④ $year 流年（$lnStem$lnBranch · ${liu.name}宫）",
            "流年落「${liu.name}」，主题偏${palaceRole(liu.name)}。四化：" +
            hua.entries.joinToString("；") { (star, hn) ->
                val at = c.palaces.firstOrNull { it.stars.contains(star) }
                "$star$hn" + (if (at != null) "→${at.name}宫" else "")
            } + "。化禄助益、化权主导、化科名声、化忌留心——重点看化忌飞进哪个宫。",
            "【依据】流年地支定宫、天干起四化")

        out += Line("⑤ 给你的三句话",
            "1）先看命宫${if (ming.isNotEmpty()) ming.first() else "对宫"}，那是你最稳定的行为底色。\n" +
            "2）${if (dx != null) "大限${dx.name}是十年场景，" else ""}流年四化是当年的触发点。\n" +
            "3）宫位互参与四化提示关系动态，不替代现实沟通与努力。",
            "【依据】以上四条归纳；传统文化娱乐参考")
        return out
    }

    // ── 近七天运势 ──
    data class Day(val date: String, val weekday: String, val ganzhi: String, val text: String, val level: String)

    private val WEEK = listOf("周日", "周一", "周二", "周三", "周四", "周五", "周六")

    /** 近七天（含今天）流日：日干支十神 + 日支五行与日主关系 */
    fun sevenDays(b: BaZiEngine.BaZi): List<Day> {
        val out = mutableListOf<Day>()
        val cal = Calendar.getInstance()
        val dayStem = b.day.stem
                for (i in 0 until 7) {
            val c = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 12); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
                add(Calendar.DAY_OF_MONTH, i)
            }
            val g = LunarCalendar.ganzhiOfDay(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
            val god = BaZiEngine.tenGod(dayStem, g.first)
            val meEl = BaZiEngine.STEM_ELEMENT[dayStem] ?: "木"
            val itEl = com.xixi.hiking.nativeapp.divination.BRANCH_ELEMENT[g.second] ?: "土"
            val rel = when {
                SHENG_OF[itEl] == meEl -> "生你，偏助力"
                SHENG_OF[meEl] == itEl -> "你生它，偏付出"
                KE_OF[itEl] == meEl -> "克你，偏压力"
                KE_OF[meEl] == itEl -> "你克它，偏掌控"
                else -> "同气，偏平稳"
            }
            val text = "流日${g.first}${g.second}，天干十神${god}；日支${g.second}属$itEl，对你$rel。"
            val level = when (god) {
                "正财", "偏财", "正官", "正印" -> "顺"
                "七杀", "劫财", "伤官" -> "紧"
                else -> "平"
            }
            out += Day(
                "%02d-%02d".format(c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH)),
                if (i == 0) "今天" else WEEK[c.get(Calendar.DAY_OF_WEEK) - 1],
                "${g.first}${g.second}", text, level
            )
        }
        return out
    }

    private fun elementLife(el: String) = when (el) {
        "木" -> "学习成长、策划、与木相关的行业（教育/文化/农林）"
        "火" -> "表达展示、社交、与火相关的行业（能源/传媒/餐饮）"
        "土" -> "稳健经营、地产基建、信用与责任"
        "金" -> "规则执行、金融机械、决断与效率"
        "水" -> "流通智慧、贸易物流、灵活应变"
        else -> "日常事务"
    }
    private fun dynastyHint(god: String) = when (god) {
        "正财", "偏财" -> "重心偏钱、资源与经营，适合务实积累。 "
        "正官", "七杀" -> "重心偏责任、规则与事业，守规矩反而顺。 "
        "正印", "偏印" -> "重心偏学习、贵人与名声，适合进修充电。 "
        "食神", "伤官" -> "重心偏表达、才华与产出，注意言行分寸。 "
        "比肩", "劫财" -> "重心偏竞争与合作，分利要清楚。 "
        else -> "重心平稳，随大势走。 "
    }
    private fun starBrief(s: String) = when (s) {
        "紫微" -> "重主导与尊严"; "天机" -> "思虑多、善谋划"; "太阳" -> "光明付出、重名分"
        "武曲" -> "果断务实、重执行"; "天同" -> "随和、重情绪舒适"; "廉贞" -> "重原则、易执拗"
        "天府" -> "稳重包容、善守成"; "太阴" -> "细腻积累、重安全感"; "贪狼" -> "多才善交、欲望强"
        "巨门" -> "重表达、防口舌"; "天相" -> "忠厚协调、重责任"; "天梁" -> "长辈缘、爱照顾人"
        "七杀" -> "独立果断、开创局"; "破军" -> "破旧立新、变动大"; else -> "性格鲜明"
    }
    private fun palaceRole(n: String) = when (n) {
        "命宫" -> "自我"; "夫妻" -> "感情"; "财帛" -> "金钱"; "官禄" -> "事业"
        "迁移" -> "外出环境"; "田宅" -> "家庭"; "子女" -> "子女下属"; "交友" -> "人际"
        "疾厄" -> "健康情绪"; "福德" -> "精神"; "父母" -> "长辈"; else -> n
    }
}
