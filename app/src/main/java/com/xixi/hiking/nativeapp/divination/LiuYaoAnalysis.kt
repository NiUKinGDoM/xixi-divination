package com.xixi.hiking.nativeapp.divination

/**
 * 六爻排盘解读 —— 逐爻分析 + 整体分析。
 *
 * 只做传统象理层面的提示（六亲类象、动静、世应、用神），
 * 不替用户下"吉凶断语"式的绝对结论，措辞保持"主/宜/防"的提示语气。
 */

/** 六亲类象：这一爻代表什么人/事 */
private val QIN_XIANG = mapOf(
    "父母" to "长辈、文书、房产、庇护、辛劳",
    "兄弟" to "同辈、朋友、竞争、劫财、助力",
    "子孙" to "子女、福气、技艺、享乐、克官",
    "妻财" to "钱财、妻室、货物、资源、可求之物",
    "官鬼" to "事业、官职、丈夫、病灾、官司、压力"
)

/** 逐爻解读：结合六亲 / 动静 / 世应 */
fun yaoAnalysis(y: Yao, index: Int): String {
    val pos = when (index) {
        0 -> "初爻"; 1 -> "二爻"; 2 -> "三爻"
        3 -> "四爻"; 4 -> "五爻"; 5 -> "上爻"
        else -> "第${index + 1}爻"
    }
    val xiang = QIN_XIANG[y.liuQin] ?: "所主之事"
    val parts = mutableListOf<String>()
    parts += when {
        y.isShi -> "$pos${y.liuQin}持世，主自身与当下处境（$xiang）"
        y.isYing -> "$pos${y.liuQin}为应爻，主对方与外部环境（$xiang）"
        else -> "$pos${y.liuQin}，类象：$xiang"
    }
    if (y.moving) {
        parts += when (y.liuQin) {
            "官鬼" -> "动而克世，防压力、官非或病扰；亦主事业有变动"
            "妻财" -> "财爻动，主财事有消息，可求但防反复"
            "子孙" -> "子孙动，福气来、忧患解，亦利求财"
            "父母" -> "父母动，文书契约、长辈之事有动静，主辛劳"
            "兄弟" -> "兄弟动，主竞争或分财，防破耗"
            else -> "动爻，此位之事有变化"
        }
    } else {
        parts += "静爻，主此位之事暂稳，无大变动"
    }
    return parts.joinToString("；")
}

/** 整体分析：卦象 + 动爻 + 用神提示 */
fun overallAnalysis(r: LiuYaoResult): List<String> {
    val out = mutableListOf<String>()
    out += "本卦「${r.benName}」${r.text}"

    val movingCount = r.yaos.count { it.moving }
    when (movingCount) {
        0 -> out += "六爻安静，无动爻：事态平稳，依卦辞守常即可，不宜妄动。"
        1 -> {
            val m = r.yaos.first { it.moving }
            out += "一爻独动（第${r.yaos.indexOf(m) + 1}爻·${m.liuQin}）：事有单一主线，重点看此爻的六亲类象与世应关系。"
        }
        in 2..3 -> out += "$movingCount 爻齐动：事多头绪、变化较多，宜分清主次，不可一概而论。"
        else -> out += "$movingCount 爻乱动：局势纷杂，传统以「乱动难断」看待，宜静观其变、勿轻举妄动。"
    }

    // 世应用神提示
    val shiYao = r.yaos[r.shi - 1]
    val yingYao = r.yaos[r.ying - 1]
    out += "世爻（第${r.shi}爻·${shiYao.liuQin}）代表自己，应爻（第${r.ying}爻·${yingYao.liuQin}）代表对方/环境：${shiYao.liuQin}与${yingYao.liuQin}的生克关系可判人情向背。"

    if (r.bianName != r.benName) {
        out += "变卦「${r.bianName}」为事态最终走向：${Hexagrams.info(r.bianLower, r.bianUpper).text}"
    } else {
        out += "变卦与本卦相同（六爻虽动而卦体未变）：事情反复后大体仍归原状。"
    }
    return out
}
