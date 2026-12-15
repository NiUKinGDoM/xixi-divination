package com.xixi.hiking.nativeapp.divination

import java.lang.Math.floorMod
import java.util.Calendar

/**
 * 八字/紫微分项解读。
 *
 * 写法规矩（2026-12-15 重写）：
 *  - 先说结论再说理由，每条给出「这个盘具体怎样」，不复述规则定义。
 *  - 能判就判，判不了明说缺什么，不拿"倾向/留意"糊弄。
 *  - 依据压到行尾一小句。不编具体事件，术数只作传统文化参考。
 */
object DestinySummary {

    data class Line(val title: String, val text: String, val basis: String = "")

    private val STEM get() = BaZiEngine.STEM_ELEMENT
    private val BRANCH get() = com.xixi.hiking.nativeapp.divination.BRANCH_ELEMENT
    private val BR = listOf("子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥")

    /** 十神在人生里干什么（用途，不是定义） */
    private fun godUse(g: String): String = when (g) {
        "比肩" -> "靠自己和同辈，也主分利竞争"
        "劫财" -> "冲劲强敢争，但财来财去"
        "食神" -> "靠手艺输出吃饭，越表达越有"
        "伤官" -> "脑子快不服管，靠才华出头也易得罪人"
        "正财" -> "靠稳定收入和经营积累，重现实"
        "偏财" -> "机会财、人脉财，来得快去得快"
        "正官" -> "靠规则、资历、名分立身"
        "七杀" -> "压力即动力，适合高压行业"
        "正印" -> "靠学历、贵人、口碑，最适合读书考证"
        "偏印" -> "靠偏门专业、悟性，易孤僻也易出绝活"
        else -> "中性"
    }

    fun ofBaZi(b: BaZiEngine.BaZi, age: Int): List<Line> {
        val out = mutableListOf<Line>()
        val dayEl = STEM[b.day.stem] ?: "木"
        val monEl = BRANCH[b.month.branch] ?: "木"
        val yuanwang = SHENG_OF[monEl] == dayEl || monEl == dayEl
        val ps = listOf("年" to b.year, "月" to b.month, "日" to b.day, "时" to b.hour)
        val year = Calendar.getInstance().get(Calendar.YEAR)

        // 1 定盘：直接给判断
        val rootCount = ps.count { (_, p) -> run {
            val e = BRANCH[p.branch] ?: "木"; e == dayEl || SHENG_OF[e] == dayEl
        } }
        out += Line("1. 你这个人的底子",
            if (yuanwang && rootCount >= 3) "日主${b.day.stem}($dayEl)既得月令又多通根——身旺。自我驱动强、扛得住压力，毛病是容易一意孤行、听不进话。用财(耗)、食伤(泄)疏导最有效。"
            else if (yuanwang) "日主${b.day.stem}($dayEl)得月令但根不够深——偏旺。底子不差，靠山在但资源得自己攒，比纯旺的人灵活，缺点是容易高估自己。"
            else if (rootCount >= 3) "日主${b.day.stem}($dayEl)不得月令但地支根多——有底气不得势。能力在，时机平台没到，靠技术和熬站稳，别急着争位置。"
            else "日主${b.day.stem}($dayEl)既不得令又少根——身弱。别硬扛，找平台找人是正解，适合借势做事、专业深耕，单打独斗最累。",
            "【依据】月令定旺衰 + 通根数辅助，十神扶抑法")

        // 2 四柱：每柱一句具体结论
        val role = listOf("早年家境祖上", "父母与青年事业", "你本人与婚姻", "子女与晚年")
        ps.forEachIndexed { i, pair ->
            val p = pair.second
            val g = if (i == 2) "日主" else BaZiEngine.tenGod(b.day.stem, p.stem)
            val txt = if (i == 2)
                "日支${p.branch}是夫妻宫，坐${BRANCH[p.branch]}——另一半给你的感觉偏${elementTrait(BRANCH[p.branch] ?: "木")}。另一半偏这种类型；同一宫若逢冲合，婚恋容易有波折，要看全盘。"
            else when (g) {
                "正财", "偏财" -> "${role[i]}偏务实：${godUse(g)}，钱和现实感在这柱很重。"
                "正官", "七杀" -> "${role[i]}讲规则责任：${godUse(g)}，压力与名分在这一步。"
                "正印", "偏印" -> "${role[i]}靠学历长辈：${godUse(g)}，这柱有靠山。"
                "食神", "伤官" -> "${role[i]}重才华表达：${godUse(g)}，脑子活是优势。"
                "比肩", "劫财" -> "${role[i]}同辈气重：${godUse(g)}，合作分利要分清。"
                else -> "${role[i]}中性，重点看地支。"
            }
            out += Line("2.${i+1} ${listOf("年","月","日","时")[i]}柱 $p", txt,
                "【依据】四柱六亲分野 + 十神以日干为我")
        }

        // 3 主导能量
        val gs = ps.mapIndexed { idx, pair ->
            if (idx == 2) null else BaZiEngine.tenGod(b.day.stem, pair.second.stem)
        }.filterNotNull()
        val top = gs.groupingBy { it }.eachCount().maxByOrNull { it.value }
        out += Line("3. 你命里最强的那股劲",
            if (top == null) "天干没有明显主导十神，能量分散——好处是什么都能干，坏处是不精，得靠大运流年聚焦。"
            else "「${top.key}」出现${top.value}次最多：${godUse(top.key)}。这是你反复被推着做的事，也是最容易做出成绩的方向。",
            "【依据】十神以日干为中心，生克阴阳定名")

        // 4 五行偏枯
        val cnt = mutableMapOf("木" to 0, "火" to 0, "土" to 0, "金" to 0, "水" to 0)
        ps.forEach { (_, p) ->
            val a = STEM[p.stem] ?: "木"; val bb = BRANCH[p.branch] ?: "木"
            cnt[a] = (cnt[a] ?: 0) + 1; cnt[bb] = (cnt[bb] ?: 0) + 1
        }
        val hi = cnt.maxByOrNull { it.value }!!; val lo = cnt.minByOrNull { it.value }!!
        out += Line("4. 五行偏枯（多什么、缺什么）",
            "木${cnt["木"]} 火${cnt["火"]} 土${cnt["土"]} 金${cnt["金"]} 水${cnt["水"]}。" +
            "${hi.key}最多(${hi.value})、${lo.key}最少(${lo.value})。多的那行是你的默认反应模式（${elementTrait(hi.key)}），少的是要刻意补的功课。" +
            "这行缺得到底要不要补，看「喜用神」那一栏的判定。",
            "【依据】八字五行计数；喜用需精确判定")

        // 5 大运
        val step = if (age >= b.startAge) (age - b.startAge) / 10 + 1 else 0
        if (step >= 1) {
            val dy = BaZiEngine.daYun(b, step)
            val g = BaZiEngine.tenGod(b.day.stem, dy.stem)
            val dyEl = STEM[dy.stem] ?: "土"
            out += Line("5. 当前这十年（第${step}运 $dy）",
                "大运$dy，天干是${g}——${godUse(g)}。$dyEl 与日主$dayEl：" + when {
                    SHENG_OF[dyEl] == dayEl -> "生你，这十年有人帮、有平台靠，顺势做别硬拼。"
                    KE_OF[dyEl] == dayEl -> "克你，规矩压力多，守规矩反而不吃亏。"
                    dyEl == dayEl -> "同气，竞争与伙伴并存，合作分利要清楚。"
                    else -> "被你克/泄，靠输出和经营出成绩，别贪多。"
                },
                "【依据】大运十神 + 天干与日主生克")
        } else out += Line("5. 当前大运",
            "约${b.startAge}岁起运。没上运前看流年和家庭环境，别急着定格局。",
            "【依据】起运按生日至节交接折算")

        // 6 流年
        val ln = BaZiEngine.liuNian(year)
        val g = BaZiEngine.tenGod(b.day.stem, ln.stem)
        out += Line("6. $year 年（$ln）对你",
            "流年天干${g}：${godUse(g)}。地支${ln.branch}与夫妻宫${b.day.branch}：" +
            relation(BRANCH[ln.branch] ?: "土", BRANCH[b.day.branch] ?: "土") +
            "。今年重点在「$g」代表的事上，流年只管这一年，十年基调看大运那条。",
            "【依据】流年干支十神 + 地支生克")
        return out
    }

    private fun elementTrait(e: String) = when (e) {
        "木" -> "上进、有条理、讲成长"
        "火" -> "外放、热情、要面子"
        "土" -> "稳、实在、讲信用"
        "金" -> "果断、要规则、讲效率"
        "水" -> "灵活、会变通、想得多"
        else -> "中性"
    }
    private fun relation(a: String, b: String) = when {
        SHENG_OF[a] == b -> "$a 生 $b，对感情合作是滋养"
        SHENG_OF[b] == a -> "$b 生 $a，另一半合作方在托着你"
        KE_OF[a] == b -> "$a 克 $b，关系带压力，要讲清边界"
        KE_OF[b] == a -> "$b 克 $a，容易被对方牵着走"
        else -> "同气，容易互相理解但少互补"
    }

    // ── 紫微 ───────────────────────────────────────────────
    private fun palaceUse(n: String) = when (n) {
        "命宫" -> "你是谁"
        "兄弟" -> "同辈关系"
        "夫妻" -> "婚姻与亲密关系"
        "子女" -> "孩子下属作品"
        "财帛" -> "钱怎么来怎么花"
        "疾厄" -> "身体情绪的弱点"
        "迁移" -> "外出与社会舞台"
        "交友" -> "朋友圈与人际"
        "官禄" -> "事业方向"
        "田宅" -> "家与不动产"
        "福德" -> "精神享受"
        "父母" -> "长辈与上级"
        else -> n
    }

    private fun starTrait(s: String) = when (s) {
        "紫微" -> "要主导、重尊严，适合拍板；毛病是好面子"
        "天机" -> "脑子快、爱谋划；毛病是想太多反复改"
        "太阳" -> "外放热情、愿意付出、重名声；毛病是消耗过度"
        "武曲" -> "果断务实、执行力强，对钱数字敏感；毛病是太直"
        "天同" -> "随和乐观、情绪舒服；毛病是冲劲不足"
        "廉贞" -> "讲原则、做事严谨；毛病是执拗、情绪憋着"
        "天府" -> "稳重包容、会守成管资源，天生的管理者"
        "太阴" -> "细腻重积累、适合幕后理财；毛病是多虑"
        "贪狼" -> "多才多艺、会来事、欲望强；宜节制"
        "巨门" -> "口才好、善分析，靠嘴吃饭；毛病是口舌是非"
        "天相" -> "忠厚协调、重责任，天生的二把手"
        "天梁" -> "长辈缘、爱帮人，适合顾问医教"
        "七杀" -> "独立果断、敢开新局；毛病是蛮干"
        "破军" -> "破旧立新、行动力猛；毛病是反复折腾"
        else -> "性格鲜明"
    }

    fun ofZiWei(c: ZiWeiEngine.ZiWeiChart, gender: String, age: Int): List<Line> {
        val out = mutableListOf<Line>()
        val ming = c.mingStars()
        val step = if (age >= c.ju.number) (age - c.ju.number) / 10 else 0
        val year = Calendar.getInstance().get(Calendar.YEAR)

        out += Line("1. 命宫——你的核心驱动",
            if (ming.isEmpty()) {
                val dui = c.palaceOf(BR[floorMod(BR.indexOf(c.mingBranch)+6,12)])
                "命宫无主星：你不是靠一种固定性格吃饭的人，环境影响特别大。看对宫迁移宫「${dui.stars.joinToString("、").ifBlank { "也无主星" }}」定底色——这类人走出去、换环境才出状态。"
            } else "命宫坐${ming.joinToString("、")}：${ming.joinToString("；") { "$it：${starTrait(it)}" }}。" +
                    if (ming.size > 1) "两星同宫是混合性格，别只认一颗。" else "",
            "【依据】命宫主星星性；空宫借对宫")

        val shen = c.palaceOf(c.shenBranch)
        out += Line("2. 身宫——后天该往哪使劲",
            "身宫在${shen.name}（${palaceUse(shen.name)}）：" +
            if (shen.stars.isNotEmpty()) "${shen.stars.joinToString("、")}在这里，后天发力点明确——${starTrait(shen.stars.first()).substringBefore("；")}。命宫是天生底色，身宫是你练出来的本事。"
            else "无主星，后天方向看对宫与三方，职业方向多变，得自己找定位。",
            "【依据】身宫由生月生时顺数")

        out += Line("3. 起运节奏（${c.ju.name}）",
            "五行局${c.ju.name}，局数${c.ju.number}——约${c.ju.number}岁上第一个大限，每宫管十年。局数只定起运早晚，不代表命好命坏。",
            "【依据】命宫纳音定局，水二木三金四土五火六")

        c.palaces.forEach { p ->
            val opp = c.palaceOf(BR[floorMod(BR.indexOf(p.branch)+6,12)])
            val body = if (p.stars.isEmpty())
                "无主星，借对宫${opp.branch}(${opp.stars.joinToString("、").ifBlank { "空" }})看。这一宫的事不是一成不变，得靠后天经营。"
            else p.stars.joinToString("；") { "$it：${starTrait(it)}" }
            out += Line("4. ${p.name}宫（${p.branch}）· ${palaceUse(p.name)}", body,
                "【依据】十二宫职能 + 主星星性")
        }

        if (step >= 1) {
            val dx = ZiWeiEngine.daXian(c, gender, step)
            out += Line("5. 这十年走哪宫（第${step+1}大限·${dx.name}）",
                "大限在${dx.name}（${palaceUse(dx.name)}），${c.ju.number+(step-1)*10}岁起。" +
                (if (dx.stars.isNotEmpty()) "宫里${dx.stars.joinToString("、")}——${starTrait(dx.stars.first()).substringBefore("；")}，这十年的事绕着这宫转。"
                 else "宫内无主星，主题看对宫与三方，变动感强。") + " 这十年讲的主题就在这一宫。",
                "【依据】大限自命宫起每宫十年，阳男阴女顺行")
        } else out += Line("5. 当前大限", "约${c.ju.number}岁上大限，早年看命宫。", "【依据】五行局数定起大限")

        val ls = BaZiEngine.STEMS[floorMod(year-1984,10)]
        val lb = BaZiEngine.BRANCHES[floorMod(year-4,12)]
        val liu = c.palaceOf(lb)
        val hua = ZiWeiEngine.siHua(ls)
        out += Line("6. $year 年（$ls$lb）落哪",
            "流年进${liu.name}宫，主题在${palaceUse(liu.name)}。四化：" +
            hua.entries.joinToString("；") { (star, h) ->
                val at = c.palaces.firstOrNull { it.stars.contains(star) }
                "$star$h" + (if (at != null) "→${at.name}" else "（不在主星内）")
            } + "。化忌落的那宫是今年最容易较真的地方，重点盯它。",
            "【依据】流年地支定宫、天干起四化")
        return out
    }
}
