package com.xixi.hiking.nativeapp.divination

/**
 * 小六壬（诸葛马前课）核心引擎。
 *
 * 六宫顺序固定：大安 → 留连 → 速喜 → 赤口 → 小吉 → 空亡
 * 起卦三步：
 *   ① 从大安起正月，顺数到问事月 → 月宫
 *   ② 从月宫起初一，顺数到问事日 → 日宫
 *   ③ 从日宫起子时，顺数到问事时辰 → 结果宫
 * 结果宫即所问之事的落宫。
 */

/** 吉凶语义 —— 对应设计语言的语义色（不直接存 Color，交由 UI 取 Palette） */
enum class Fortune(val label: String) {
    GOOD("吉"), BAD("凶"), NEUTRAL("平")
}

/**
 * 一宫的完整断语资料。
 * 文案格式统一：原文 → 白话 → 宜/忌 → 应期 → 类象 → 分问事。
 */
data class Palace(
    val name: String,
    val fortune: Fortune,
    val element: String,       // 五行
    val direction: String,     // 方位
    val god: String,           // 神煞
    val verse: String,         // 传统断语原文
    val plain: String,         // 白话总论
    val yi: String,            // 宜
    val ji: String,            // 忌
    val timing: String,        // 应期
    val image: String,         // 类象
    val matters: List<String>  // 分问事
)

object LiuRenData {
    val palaces = listOf(
        Palace(
            name = "大安", fortune = Fortune.GOOD, element = "木", direction = "东方", god = "青龙",
            verse = "身不动时，青龙吉神。凡事皆吉，宜静不宜动；所求皆遂，失物在原处。",
            plain = "六宫之首，最稳的一宫。事情按部就班、没有波折，主「慢慢来就有好结果」。不宜冒进，守着现状最安全。",
            yi = "守成、等待、求稳、谈判、置产",
            ji = "冒进、远行、冒险、仓促变动",
            timing = "应验较慢，主一、五、七日；事缓则圆",
            image = "青龙、木、长者、文静之人；房屋、树木、契约",
            matters = listOf(
                "感情：关系稳定，宜慢慢经营，忌操之过急。",
                "事业：守职为宜，按规矩办自有结果。",
                "财运：财在眼前，稳步可得，不宜投机。",
                "失物：未远去，在原处或东方寻。",
                "行人：身未动，短期内不归。"
            )
        ),
        Palace(
            name = "留连", fortune = Fortune.NEUTRAL, element = "水", direction = "北方", god = "玄武",
            verse = "卒未归时，玄武之神。事多迟滞，久拖不决，反复缠绕。",
            plain = "事情卡住了。不是坏，是慢——反复、拖延、悬而未决。主「再等等，急不来」，越催越拖。",
            yi = "等待、暂缓、积累、暗中观察",
            ji = "强求、速决、开业、远行、打官司",
            timing = "应验最迟，主二、八、十日；久病、久讼",
            image = "玄武、水、阴柔之人、旧识；酒、暗流、拖沓之事",
            matters = listOf(
                "感情：藕断丝连，一方犹豫，一时难定。",
                "事业：进展迟缓，有始无终，需耐心。",
                "财运：财来财去，暂时难到手。",
                "失物：沉滞难寻，多在水边或北方。",
                "行人：在外逗留，归期一拖再拖。"
            )
        ),
        Palace(
            name = "速喜", fortune = Fortune.GOOD, element = "火", direction = "南方", god = "朱雀",
            verse = "人即至时，朱雀吉神。喜信临门，凡事主速，所求即应。",
            plain = "好消息来得快。主「马上有喜」，适合立刻行动。失物很快能找到，人要来了，消息马上到。",
            yi = "求财、赴约、行动、报喜、快速决断",
            ji = "迟疑、拖延、错失时机",
            timing = "应验最快，主三、六、九日或当日即应",
            image = "朱雀、火、喜讯、口信；文书、消息、南方",
            matters = listOf(
                "感情：喜事临门，宜主动表白、推进关系。",
                "事业：机会来得快，宜立刻抓住。",
                "财运：喜财速至，可及时入手。",
                "失物：很快寻回，多在南方或明处。",
                "行人：即至，消息马上到。"
            )
        ),
        Palace(
            name = "赤口", fortune = Fortune.BAD, element = "金", direction = "西方", god = "白虎",
            verse = "官事凶时，白虎凶神。主口舌是非、惊恐官非，诸事不利。",
            plain = "提防口舌争端。主「小心说话、别与人争」，容易有误会、争执或文书上的麻烦。",
            yi = "静守、沉默、避争、忍耐",
            ji = "争执、诉讼、签约、出行、口舌",
            timing = "应验较快，主四、七、十日；防突发",
            image = "白虎、金、刚猛之人、官非；刀兵、契约纠纷、西方",
            matters = listOf(
                "感情：易生口角，宜冷处理，忌争辩。",
                "事业：防小人、防合同纠纷，谨言慎行。",
                "财运：因口舌破财，不宜借贷担保。",
                "失物：难寻，恐被人拿走。",
                "行人：途中受惊或有阻。"
            )
        ),
        Palace(
            name = "小吉", fortune = Fortune.GOOD, element = "木", direction = "西南", god = "六合",
            verse = "人来喜时，六合吉神。和合吉利，婚姻大成，所求多得。",
            plain = "和顺的一宫。主「有人帮忙、事情能成」，适合谈合作、说合、求人办事。",
            yi = "求人、说合、合作、婚嫁、和解",
            ji = "独断、猜疑、翻脸",
            timing = "应验中等，主一、五、七日；多得贵人助",
            image = "六合、木、和善之人、媒人；酒食、契约、西南",
            matters = listOf(
                "感情：和合之象，宜说合、定亲，关系有进展。",
                "事业：有人相助，合作可成。",
                "财运：财可得，宜合伙经营。",
                "失物：可寻，托人问讯即得。",
                "行人：将至，有人同行。"
            )
        ),
        Palace(
            name = "空亡", fortune = Fortune.BAD, element = "土", direction = "中央", god = "勾陈",
            verse = "音信稀时，勾陈凶神。诸事落空，不成之象，谋事无果。",
            plain = "落空的一宫。主「这事多半成不了、消息渺茫」，不宜投入，问财问事皆虚。",
            yi = "放弃、止损、另谋、静观",
            ji = "投资、出发、签约、寄望",
            timing = "应验无期，主落空；久无音信",
            image = "勾陈、土、迟钝之人；空虚、文书落空、中央",
            matters = listOf(
                "感情：难有成，或无结果之恋，宜放下。",
                "事业：事了无成，宜另寻出路。",
                "财运：财落空，不可投入。",
                "失物：寻不回，不必再找。",
                "行人：无音信，归期渺茫。"
            )
        )
    )

    val shichenNames = listOf("子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥")
}

data class LiuRenResult(
    val lunarMonth: Int,
    val lunarDay: Int,
    val shichenIndex: Int,
    val monthPalace: Int,
    val dayPalace: Int,
    val hourPalace: Int,
    val result: Palace,
    val solarText: String
) {
    val monthPalaceName get() = LiuRenData.palaces[monthPalace].name
    val dayPalaceName get() = LiuRenData.palaces[dayPalace].name
    val hourPalaceName get() = LiuRenData.palaces[hourPalace].name
    val shichenName get() = LiuRenData.shichenNames[shichenIndex]
}

object LiuRenEngine {
    /** 起卦。month/day 为农历月日（1-based），shichenIndex 为时辰序号（子=0）。 */
    fun cast(month: Int, day: Int, shichenIndex: Int, solarText: String = ""): LiuRenResult {
        val monthPalace = (month - 1) % 6
        val dayPalace = (monthPalace + day - 1) % 6
        val hourPalace = (dayPalace + shichenIndex) % 6
        return LiuRenResult(
            lunarMonth = month, lunarDay = day, shichenIndex = shichenIndex,
            monthPalace = monthPalace, dayPalace = dayPalace, hourPalace = hourPalace,
            result = LiuRenData.palaces[hourPalace], solarText = solarText
        )
    }
}
