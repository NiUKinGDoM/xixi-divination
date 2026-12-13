package com.xixi.hiking.nativeapp.divination

import java.lang.Math.floorMod
import java.util.Calendar
// BRANCH_ELEMENT / SHENG_OF 同包顶层定义，直接使用

/**
 * 八字 / 紫微运势解读（大白话）。
 * 纯规则推演 + 固定文案库，不联网、不伪装精确，末尾统一标注娱乐参考。
 */
object DestinySummary {

    data class Line(val title: String, val text: String)

    /** 八字：命局底色 + 当前大运 + 流年 */
    fun ofBaZi(b: BaZiEngine.BaZi, age: Int): List<Line> {
        val out = mutableListOf<Line>()
        // ①命局底色：日主五行 + 月令得失（简化的强弱判断）
        val dayEl = com.xixi.hiking.nativeapp.divination.BRANCH_ELEMENT[b.day.branch] ?: "木"
        val monthEl = com.xixi.hiking.nativeapp.divination.BRANCH_ELEMENT[b.month.branch] ?: "木"
        val strong = SHENG_OF[monthEl] == dayEl || monthEl == dayEl
        out += Line("你的底色",
            "日主「${b.day.stem}${dayEl}」，生于${b.month.branch}月（${monthEl}）。" +
            if (strong) "得月令之气，底子偏旺——主见强、扛得住事，宜稳扎稳打别冒进。"
            else "不得月令，底子偏弱——宜借势借力，找贵人、靠团队，别单打独斗。")

        // ②当前大运
        val step = if (age >= b.startAge) (age - b.startAge) / 10 + 1 else 0
        if (step >= 1) {
            val dy = BaZiEngine.daYun(b, step)
            val god = BaZiEngine.tenGod(b.day.stem, dy.stem)
            out += Line("当前大运（${dy}·${b.startAge + (step-1)*10}岁起）",
                "大运走「$dy」，十神是$god。" + when (god) {
                    "正财", "偏财" -> "这十年跟钱、资源、经营打交道多，适合踏实积累、把握变现机会。"
                    "正官", "七杀" -> "这十年压力与责任并存，事业上有上位或担责的机会，守规矩反而顺。"
                    "正印", "偏印" -> "这十年利学习、贵人、名声，适合考证进修、找靠山。"
                    "食神", "伤官" -> "这十年表达和创造力旺，适合做内容、技术、展现才华，但别口无遮拦。"
                    "比肩", "劫财" -> "这十年竞争强、人际往来多，合作与分利要分清，防破财。"
                    else -> "这十年以稳为主，看流年引动。"
                })
        } else {
            out += Line("当前大运", "未起大运（约${b.startAge}岁起运），早年看流年与家庭环境为主。")
        }

        // ③流年
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val ln = BaZiEngine.liuNian(year)
        val lnGod = BaZiEngine.tenGod(b.day.stem, ln.stem)
        out += Line("$year 流年（$ln）",
            "流年天干十神为$lnGod。" + when (lnGod) {
                "正财", "偏财" -> "今年财运有机会，适合主动争取收益，但别贪。"
                "正官", "七杀" -> "今年事业有压力也有机会，升职考核、责任加身都有可能，稳字当头。"
                "正印", "偏印" -> "今年利学习考试、贵人相助，适合充电、求人办事。"
                "食神", "伤官" -> "今年想法多、表达旺，适合布局和创作，注意言行分寸。"
                "比肩", "劫财" -> "今年竞争与人际支出多，合作谨慎、防破财。"
                else -> "今年平顺，随大势走。"
            })
        return out
    }

    /** 紫微：命宫主星 + 当前大限 + 流年宫位 */
    fun ofZiWei(c: ZiWeiEngine.ZiWeiChart, gender: String, age: Int): List<Line> {
        val out = mutableListOf<Line>()
        // ①命宫主星
        val ming = c.mingStars()
        out += Line("你的底色",
            if (ming.isEmpty()) "命宫无主星，借对宫迁移宫看：格局重在环境与时势，适应力强。"
            else "命宫主星「${ming.joinToString("、")}」，${starPersonality(ming.first())}")

        // ②大限
        val step = if (age >= c.ju.number) (age - c.ju.number) / 10 else 0
        if (step >= 1) {
            val dx = ZiWeiEngine.daXian(c, gender, step)
            out += Line("当前大限（第${step+1}大限·${dx.name}）",
                "这十年走「${dx.name}」，" + when (dx.name) {
                    "命宫" -> "回到自身，重塑造自我与形象，是重新定位的十年。"
                    "财帛" -> "重心在钱与资源，理财、赚钱机会多，也防财务起伏。"
                    "官禄" -> "事业主导，适合立业、上进、扛责任。"
                    "夫妻" -> "感情与合作关系是这十年主题，单身者易有姻缘。"
                    "迁移" -> "外出、变动、环境转换多，利于走出去。"
                    else -> "以「${dx.name}」所主之事为这十年重心。"
                })
        } else {
            out += Line("当前大限", "未上大限（约${c.ju.number}岁起），早年看命宫与家庭。")
        }

        // ③流年宫位
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val lnStem = BaZiEngine.STEMS[floorMod(year - 1984, 10)]
        val lnBranch = BaZiEngine.BRANCHES[floorMod(year - 4, 12)]
        val liuPalace = c.palaceOf(lnBranch)
        val hua = ZiWeiEngine.siHua(lnStem)
        val huaText = hua.entries.joinToString("、") { "${it.key}${it.value}" }
        out += Line("$year 流年（$lnStem$lnBranch·${liuPalace.name}）",
            "流年落到「${liuPalace.name}」，" +
            "今年四化：$huaText。" +
            "重点看${liuPalace.name}所主之事，被化忌的星相关领域多留心。")
        return out
    }

    private fun starPersonality(star: String): String = when (star) {
        "紫微" -> "有领导气质、重尊严，适合挑大梁，忌傲慢。"
        "天机" -> "脑子快、爱谋划，适合策划与思考型工作，忌想太多。"
        "太阳" -> "光明磊落、乐于付出，适合公众或服务型角色，忌过度消耗。"
        "武曲" -> "果断务实、执行力强，适合金融工程等硬核领域，忌太直。"
        "天同" -> "心宽乐观、有福气，但奋斗动力偏弱，宜给自己设目标。"
        "廉贞" -> "原则性强、做事严谨，适合管理监察类，忌执拗。"
        "天府" -> "稳重包容、善守成，适合管理与资源运作。"
        "太阴" -> "细腻内敛、重积累，适合幕后与理财，忌多虑。"
        "贪狼" -> "多才多艺、善交际，欲望与活力强，宜节制。"
        "巨门" -> "口才好、善分析，适合靠表达吃饭，忌口舌是非。"
        "天相" -> "忠厚稳重、重责任，适合辅佐与协调。"
        "天梁" -> "有长辈缘、喜助人，适合顾问医教，忌过于操心。"
        "七杀" -> "果断独立、敢冲敢闯，适合开创局面，忌蛮干。"
        "破军" -> "破旧立新、行动力强，适合改革创业，忌反复。"
        else -> "性格鲜明，详见星曜说明。"
    }
}
