package com.xixi.hiking.nativeapp.divination

import java.lang.Math.floorMod
import java.util.Calendar

/**
 * 八字 / 紫微运势分项解读。
 *
 * 原则：
 *  - 每一条都基于明确的传统规则（十神定位、六亲宫位、主星性情、四化飞星），
 *    用【依据】注明出处类型，方便用户核对。
 *  - 只写"倾向、适合、需留意"，不编造具体事件（"明年必发财"这类绝不写）。
 *  - 不做身强弱精确判定、不妄断喜用神——那需要完整通根透干分析，本程序没有。
 */
object DestinySummary {

    data class Line(val title: String, val text: String, val basis: String = "")

    private val STEM_ELEMENT get() = BaZiEngine.STEM_ELEMENT
    private val BRANCH_ELEMENT get() = com.xixi.hiking.nativeapp.divination.BRANCH_ELEMENT
    private val BRANCH_LIST = listOf("子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥")

    private fun godMeaning(god: String): String = when (god) {
        "比肩", "劫财" -> "同类之星，主自我、同伴与竞争；多则独立，也易分利"
        "食神", "伤官" -> "我生之星，主才华、表达与产出；旺则爱表现、点子多"
        "正财", "偏财" -> "我克之星，主钱财、经营与务实；男命也代表妻星"
        "正官", "七杀" -> "克我之星，主规则、责任与约束；女命也代表夫星"
        "正印", "偏印" -> "生我之星，主学习、贵人与包容；也代表长辈庇护"
        else -> "中性之星"
    }

    /** 四柱六亲分段（传统：年=祖上早年、月=父母青年、日=自己配偶、时=子女晚年） */
    private fun pillarPosition(label: String, godText: String): String = when (label) {
        "年柱" -> "管祖上与早年环境（约1-16岁），此柱为$godText，早年底色受其影响。"
        "月柱" -> "管父母与青年运（约17-32岁），也是事业宫，立业阶段受其影响。"
        "日柱" -> "日干即日主（你自己），日支为夫妻宫，描述自我与亲密关系的基本色调。"
        "时柱" -> "管子女与晚年（约49岁后），后半段人生与下属、子女的缘分偏此象。"
        else -> ""
    }

    // ── 八字 ───────────────────────────────────────────────

    fun ofBaZi(b: BaZiEngine.BaZi, age: Int): List<Line> {
        val out = mutableListOf<Line>()
        val dayEl = BRANCH_ELEMENT[b.day.branch] ?: "木"
        val stemEl = STEM_ELEMENT[b.day.stem] ?: dayEl
        val monthEl = BRANCH_ELEMENT[b.month.branch] ?: "木"
        val strong = SHENG_OF[monthEl] == stemEl || monthEl == stemEl
        val pillars = listOf("年柱" to b.year, "月柱" to b.month, "日柱" to b.day, "时柱" to b.hour)
        val basisLiuQin = "【依据】四柱六亲分段（年月日时）与十神以日干为我，传统命理通例"

        // 1 命局底色
        out += Line("1. 命局底色 · 日主与月令",
            "日主「${b.day.stem}」属${stemEl}，生于${b.month.branch}月（${monthEl}）。" +
            (if (strong) "日主得月令之气，传统称「得令」，底色偏旺——主见较强、能扛事，宜稳扎稳打。"
             else "日主不得月令，底色偏弱——传统宜借势，重团队与贵人，少单打独斗。") +
            "\n说明：只按「得令与否」做最保守判断，不做完整身强弱与喜用神推断。",
            "【依据】月令定旺衰、以月令为提纲，《渊海子平》")

        // 2 四柱逐柱
        pillars.forEach { (label, p) ->
            val god = if (label == "日柱") "日主本人" else BaZiEngine.tenGod(b.day.stem, p.stem)
            val godText = if (label == "日柱") "日主坐本命" else "$god（${godMeaning(god).split("，").first()}）"
            out += Line("2. 四柱 · $label（$p）",
                pillarPosition(label, godText) +
                "\n天干「${p.stem}」属${STEM_ELEMENT[p.stem]}，地支「${p.branch}」属${BRANCH_ELEMENT[p.branch]}。" +
                (if (label == "日柱") " 日支${p.branch}为夫妻宫，是合盘看相处模式的关键位。"
                 else " 此天干对你为${god}：${godMeaning(god)}。"),
                basisLiuQin)
        }

        // 3 十神结构
        val gods = pillars.map { (label, p) ->
            if (label == "日柱") "日主" else BaZiEngine.tenGod(b.day.stem, p.stem)
        }
        val counted = gods.filter { it != "日主" }.groupingBy { it }.eachCount()
        val top = counted.maxByOrNull { it.value }
        out += Line("3. 十神结构 · 主导能量",
            "四柱天干：${gods.joinToString("、")}。" +
            (if (top != null) "其中「${top.key}」出现${top.value}次最突出——${godMeaning(top.key)}。"
             else "无突出十神，能量较均衡。") +
            "\n十神无绝对好坏：旺者宜疏导，弱者宜补；这里只描述倾向，不断吉凶。",
            "【依据】十神以日干为中心，按五行生克与阴阳配合定名")

        // 4 五行分布
        val counts: MutableMap<String, Int> = mutableMapOf("木" to 0, "火" to 0, "土" to 0, "金" to 0, "水" to 0)
        pillars.forEach { (_, p) ->
            val se = STEM_ELEMENT[p.stem] ?: "木"
            val be = BRANCH_ELEMENT[p.branch] ?: "木"
            counts[se] = (counts[se] ?: 0) + 1
            counts[be] = (counts[be] ?: 0) + 1
        }
        val sorted = counts.toList().sortedByDescending { it.second }
        out += Line("4. 五行分布 · 八个字的偏枯",
            "木${counts["木"]} · 火${counts["火"]} · 土${counts["土"]} · 金${counts["金"]} · 水${counts["水"]}。" +
            "偏多：${sorted[0].first}（${sorted[0].second}）；偏少：${sorted.last().first}（${sorted.last().second}）。" +
            "合盘看「你缺的对方能否补上」，此处先给你自己的偏枯倾向；具体喜用需专业判定，本程序不下结论。",
            "【依据】八字五行计数为合盘五行互补的基础，不妄断喜用神")

        // 5 大运
        val step = if (age >= b.startAge) (age - b.startAge) / 10 + 1 else 0
        if (step >= 1) {
            val dy = BaZiEngine.daYun(b, step)
            val god = BaZiEngine.tenGod(b.day.stem, dy.stem)
            out += Line("5. 当前大运 · 第${step}步（$dy，${b.startAge + (step-1)*10}岁起）",
                "大运干支「$dy」，天干十神为${god}——${godMeaning(god)}。大运管十年大方向。" +
                "\n${dy.stem}属${STEM_ELEMENT[dy.stem]}、${dy.branch}属${BRANCH_ELEMENT[dy.branch]}，" +
                "与日主${stemEl}的生克：${zhiPlain(STEM_ELEMENT[dy.stem] ?: "土", stemEl)}。" +
                "传统认为大运十神与五行倾向主导这阶段重心，是助力还是需适应，看生克关系。",
                "【依据】大运以月柱顺/逆排，阳男阴女顺行；十神定大运性质")
        } else {
            out += Line("5. 当前大运", "约${b.startAge}岁起运，当前未上大运；传统早年多看流年与家庭环境。",
                "【依据】起运按生日至节交接天数折算")
        }

        // 6 流年
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val ln = BaZiEngine.liuNian(year)
        val lnGod = BaZiEngine.tenGod(b.day.stem, ln.stem)
        out += Line("6. $year 流年（$ln）",
            "流年干支「$ln」，天干对你为${lnGod}：${godMeaning(lnGod)}。" +
            "流年支「${ln.branch}」属${BRANCH_ELEMENT[ln.branch]}，与夫妻宫日支（${b.day.branch}）关系：" +
            zhiPlain(BRANCH_ELEMENT[ln.branch] ?: "土", BRANCH_ELEMENT[b.day.branch] ?: "土") +
            "。流年是当年触发因素，具体应事看全局，不单下断语。",
            "【依据】流年按年干支，十神与地支生克为传统流年看法")
        return out
    }

    private fun zhiPlain(a: String, b: String): String = when {
        SHENG_OF[a] == b -> "${a}生${b}，偏滋养"
        SHENG_OF[b] == a -> "${b}生${a}，偏被助"
        KE_OF[a] == b -> "${a}克${b}，有张力"
        KE_OF[b] == a -> "${b}克${a}，需磨合"
        else -> "同气，较同频"
    }

    // ── 紫微 ───────────────────────────────────────────────

    private fun palaceRole(name: String): String = when (name) {
        "命宫" -> "自我、性格底色"
        "兄弟" -> "平辈、手足、同侪关系"
        "夫妻" -> "婚姻与亲密关系（合盘关键宫）"
        "子女" -> "子女、下属、创作"
        "财帛" -> "钱财与用钱方式"
        "疾厄" -> "身体与情绪倾向"
        "迁移" -> "外出、环境、社会舞台"
        "交友" -> "朋友与人际圈"
        "官禄" -> "事业与工作方向"
        "田宅" -> "家庭、不动产"
        "福德" -> "精神生活与兴趣"
        "父母" -> "长辈、上级、照顾者"
        else -> name
    }

    private fun starPersonality(star: String): String = when (star) {
        "紫微" -> "帝星，主领导与尊严，重自我价值；忌傲慢好面子"
        "天机" -> "智慧星，主思虑谋划、反应快；忌想太多反复"
        "太阳" -> "贵星，主光明付出、重名声服务；忌过度消耗"
        "武曲" -> "财星，主果断执行、务实直接；忌过于刚硬"
        "天同" -> "福星，主情绪轻松随和；忌动力不足"
        "廉贞" -> "官星，主原则严谨；忌执拗、情绪压抑"
        "天府" -> "库星，主稳重包容，善守成与资源运作"
        "太阴" -> "月星，主细腻积累，宜幕后理财；忌多虑"
        "贪狼" -> "欲望星，多才多艺善交际；宜节制"
        "巨门" -> "暗星，主口才分析，宜靠表达吃饭；忌口舌"
        "天相" -> "印星，主忠厚协调，适合辅佐"
        "天梁" -> "荫星，主长辈缘与助人，宜顾问医教"
        "七杀" -> "将星，主独立果断、开创局面；忌蛮干"
        "破军" -> "破耗星，主破旧立新、行动力强；忌反复"
        else -> "性格鲜明，详见传统星性"
    }

    fun ofZiWei(c: ZiWeiEngine.ZiWeiChart, gender: String, age: Int): List<Line> {
        val out = mutableListOf<Line>()

        // 1 命宫
        val ming = c.mingStars()
        out += Line("1. 命宫（${c.mingBranch}）· 性格底色",
            if (ming.isEmpty()) "命宫无十四主星，传统「借对宫迁移宫看」：重环境与后天舞台，适应力是关键。"
            else "命宫主星：${ming.joinToString("、")}。\n" +
                 ming.joinToString("\n") { "· $it：${starPersonality(it)}" } +
                 "\n多星同宫时性格是几颗星的混合，不宜只看一颗。",
            "【依据】命宫为紫微核心；星性依传统；空宫借对宫")

        // 2 身宫
        val shen = c.palaceOf(c.shenBranch)
        out += Line("2. 身宫（${c.shenBranch}·${shen.name}）· 后天方向",
            "身宫管后天作为与行动落点，落「${shen.name}」（${palaceRole(shen.name)}）。" +
            (if (shen.stars.isNotEmpty()) "宫内${shen.stars.joinToString("、")}，这领域是你后天发力重点。 "
             else "宫内无主星，重点看对宫与三方四正。"),
            "【依据】身宫由生月生时顺数定；命主先天、身主后天")

        // 3 五行局
        out += Line("3. 五行局（${c.ju.name}）· 起运节奏",
            "命宫干支纳音为${c.ju.name}，局数${c.ju.number}。五行局定起大限年龄——约${c.ju.number}岁上大限，每宫管十年。局数只影响节奏，不代表好坏。",
            "【依据】命宫纳音定局：水二木三金四土五火六")

        // 4 十二宫逐宫
        c.palaces.forEach { palace ->
            val bi = BRANCH_LIST.indexOf(palace.branch)
            val opposite = c.palaceOf(BRANCH_LIST[floorMod(bi + 6, 12)])
            val body = if (palace.stars.isEmpty())
                "宫内无十四主星。传统看对宫「${opposite.branch}·${opposite.name}」借星：" +
                (if (opposite.stars.isNotEmpty()) opposite.stars.joinToString("、") else "对宫也无主星") +
                "，再参三方四正组合。"
            else palace.stars.joinToString("\n") { "· $it：${starPersonality(it)}" }
            out += Line("4. ${palace.name}宫（${palace.branch}·${palace.stem}）· ${palaceRole(palace.name)}",
                "$body\n提示：此宫描述「${palaceRole(palace.name)}」方面的倾向，主星给性情底色，具体应事需结合全盘。",
                "【依据】十二宫职能为紫微定宫通例；星性依传统；空宫借对宫")
        }

        // 5 大限
        val step = if (age >= c.ju.number) (age - c.ju.number) / 10 else 0
        if (step >= 1) {
            val dx = ZiWeiEngine.daXian(c, gender, step)
            out += Line("5. 当前大限 · 第${step+1}大限（${dx.name}宫）",
                "大限走「${dx.name}」宫（${palaceRole(dx.name)}），约${c.ju.number + (step-1)*10}岁起、管十年。" +
                (if (dx.stars.isNotEmpty()) "宫内${dx.stars.joinToString("、")}，这十年重心与${dx.stars.first()}特质相关：${starPersonality(dx.stars.first())}。"
                 else "宫内无主星，重心看对宫与三方四正。") +
                "\n大限是阶段主题，不是吉凶判决。",
                "【依据】大限自命宫起每宫十年，阳男阴女顺行")
        } else {
            out += Line("5. 当前大限", "约${c.ju.number}岁上大限，当前早年阶段看命宫与家庭。",
                "【依据】五行局数定起大限年龄")
        }

        // 6 流年四化
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val lnStem = BaZiEngine.STEMS[floorMod(year - 1984, 10)]
        val lnBranch = BaZiEngine.BRANCHES[floorMod(year - 4, 12)]
        val liu = c.palaceOf(lnBranch)
        val hua = ZiWeiEngine.siHua(lnStem)
        out += Line("6. $year 流年（$lnStem$lnBranch · ${liu.name}宫）",
            "流年支落「${liu.name}」宫，主题偏${palaceRole(liu.name)}。流年干$lnStem 四化：" +
            hua.entries.joinToString("；") { (star, huaName) ->
                val at = c.palaces.firstOrNull { it.stars.contains(star) }
                "$star$huaName" + (if (at != null) "（在${at.name}宫）" else "（本盘主星中无此星）")
            } + "。\n化禄主助益、化权主主导、化科主名声、化忌主该宫需留心；四化是引动线索，不是定论。",
            "【依据】流年地支定宫、流年天干起四化，紫微流年通例")
        return out
    }
}
