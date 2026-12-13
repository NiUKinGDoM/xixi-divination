package com.xixi.hiking.nativeapp.divination

/**
 * 六爻排盘解读 —— 逐爻分析 + 整体分析。
 *
 * 传统象理层面的提示：六亲类象、持世/应、动静、动爻化出六亲（变爻）、
 * 用神取向、世应生克。措辞保持"主/宜/防"提示语气，不作绝对吉凶断语。
 */

private val QIN_XIANG = mapOf(
    "父母" to "长辈、文书、房产、庇护、辛劳",
    "兄弟" to "同辈、朋友、竞争、劫财、助力",
    "子孙" to "子女、福气、技艺、享乐、克官",
    "妻财" to "钱财、妻室、货物、资源、可求之物",
    "官鬼" to "事业、官职、丈夫、病灾、官司、压力"
)

/** 我（宫五行）与某爻地支五行的关系 */
private fun relation(self: String, branch: String): String {
    val be = BRANCH_ELEMENT[branch] ?: return ""
    return when {
        SHENG_OF[be] == self -> "生我"
        be == self -> "同我"
        SHENG_OF[self] == be -> "我生"
        KE_OF[self] == be -> "我克"
        KE_OF[be] == self -> "克我"
        else -> ""
    }
}
// SHENG_OF / KE_OF 直接复用 LiuYaoData.kt 的定义（同包、单一真值）

/** 动爻化出某六亲的传统含义（用神得失的核心判断） */
private fun huaLiuQin(from: String, to: String): String = when {
    from == to -> "化同气，此事仍有反复，须看旺衰"
    from == "妻财" && to == "官鬼" -> "财化官，因财惹事或财转事业，防财生官之压"
    from == "妻财" && to == "子孙" -> "财化子孙，财源有生、求财较顺"
    from == "官鬼" && to == "妻财" -> "官化财，事业可转化收益，或压力因财而解"
    from == "官鬼" && to == "子孙" -> "官化子孙，制煞解忧（问病讼为吉）"
    from == "子孙" && to == "妻财" -> "子孙化财，技艺生财、福转财利"
    from == "子孙" && to == "官鬼" -> "子孙化官，福气受限，问病讼防反复"
    from == "父母" && to == "妻财" -> "父母化财，文书长辈之事转钱财，或财坏文书"
    from == "兄弟" && to == "妻财" -> "兄弟化财，同辈分利或竞中有得"
    else -> "化出${to}，${QIN_XIANG[to] ?: "其事"}之象转显"
}

/** 逐爻解读：六亲类象 + 持世/应 + 动静 + 化爻 */
fun yaoAnalysis(y: Yao, index: Int, palaceElement: String): String {
    val pos = listOf("初","二","三","四","五","上").getOrElse(index) { "第${index+1}" }
    val xiang = QIN_XIANG[y.liuQin] ?: "所主之事"
    val head = when {
        y.isShi -> "${pos}爻${y.liuQin}持世（$xiang），代表你自己与当前处境"
        y.isYing -> "${pos}爻${y.liuQin}为应（$xiang），代表对方与外部环境"
        else -> "${pos}爻${y.liuQin}（$xiang），${relation(palaceElement, y.branch)}于我"
    }
    return if (!y.moving) {
        "$head。此爻安静，暂无变化。"
    } else {
        val hua = if (y.bianLiuQin.isNotBlank())
            "动而化${y.bianLiuQin}（${y.bianBranch}）：${huaLiuQin(y.liuQin, y.bianLiuQin)}"
        else "动爻，此位之事有变"
        "$head。$hua。"
    }
}

/** 整体分析：卦象 + 世应生克 + 动爻化爻 + 用神取向 + 变卦走向 */
fun overallAnalysis(r: LiuYaoResult): List<String> {
    val out = mutableListOf<String>()
    out += "本卦「${r.benName}」（${r.palace}宫）${r.text}"

    val shiYao = r.yaos[r.shi - 1]
    val yingYao = r.yaos[r.ying - 1]
    val rel = relation(r.palace, yingYao.branch)
    out += "世爻${shiYao.liuQin}持身，应爻${yingYao.liuQin}应外；应爻于我「$rel」，" + when (rel) {
        "生我" -> "外部环境有助，事多得外力相扶。"
        "我克" -> "我可驾驭外境，主动权在我。"
        "克我" -> "外境有压，防对方或环境制约。"
        "我生" -> "我需付出，事多由我生养而成。"
        "同我" -> "内外同类，利弊与共，宜协商。"
        else -> "以旺衰动静论断。"
    }

    val moving = r.yaos.mapIndexed { i, y -> i to y }.filter { it.second.moving }
    if (moving.isEmpty()) {
        out += "六爻安静无动：事态平稳，依卦辞与世应守常即可。"
    } else {
        val lines = moving.map { (i, y) ->
            val hua = if (y.bianLiuQin.isNotBlank()) "化${y.bianLiuQin}" else "动"
            "第${i+1}爻${y.liuQin}$hua"
        }
        out += "动爻${moving.size}处：" + lines.joinToString("、") + "。世应动者事关切身，余爻动者看其六亲类象。"
    }

    out += "用神取向：问财看妻财、问事业官司看官鬼、问文书房产看父母、问子女病愈看子孙、问朋友竞争看兄弟。"

    if (r.bianName != r.benName) {
        out += "变卦「${r.bianName}」为结局走向：${Hexagrams.info(r.bianLower, r.bianUpper).text}。"
        val huaQin = moving.mapNotNull { it.second.bianLiuQin }.distinct()
        if (huaQin.isNotEmpty()) out += "动爻共化出${huaQin.joinToString("、")}，结局重心落在此类象。"
    } else {
        out += "变卦与本卦相同：事情反复后大体仍归原状。"
    }
    return out
}
