package com.xixi.hiking.nativeapp.divination

/**
 * 六爻排盘解读 —— 逐爻分析 + 整体分析。
 *
 * 传统象理层面的提示：六亲类象、持世/应、动静、动爻化出六亲（变爻）、
 * 用神取向、世应生克。措辞保持"主/宜/防"提示语气，不作绝对吉凶断语。
 */

private val QIN_XIANG = mapOf(
    "父母" to "长辈文书、房产、庇护",
    "兄弟" to "同辈朋友、竞争分利",
    "子孙" to "子女福气、技艺解忧",
    "妻财" to "钱财资源、男命妻室",
    "官鬼" to "事业压力、女命丈夫、病讼"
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

/**
 * 问事类型固定选项（不让用户手输，保证用神映射准确）。
 * 每项 = 显示名 → 用神六亲 + 提示。
 * 「用神」是六爻断卦里代表所问之事的爻：问财看妻财、问事业看官鬼……
 */
object DivQuestions {
    data class Question(val label: String, val yongShen: String, val hint: String)

    val ALL = listOf(
        Question("感情婚姻", "妻财", "男问感情以妻财为用神，女问以官鬼为用神；兼看世应"),
        Question("事业工作", "官鬼", "问职位、事业、官司以官鬼为用神"),
        Question("求财投资", "妻财", "问钱财、投资、货款以妻财为用神"),
        Question("疾病健康", "子孙", "问病以子孙为用神（子孙克官鬼，为福神），官鬼为病"),
        Question("官司诉讼", "官鬼", "问官司以官鬼为用神，子孙为解神"),
        Question("寻物失物", "妻财", "问失物以妻财为用神，兼看子孙（财物根源）"),
        Question("行人归期", "父母", "问行人、亲人归期以父母为用神"),
        Question("学业考试", "父母", "问学业、文书、考试以父母为用神"),
        Question("出行平安", "世爻", "问出行以世爻为自身，兼看子孙（福神）"),
        Question("其他杂事", "", "无特定用神，以世应和动爻为主")
    )

    fun of(label: String): Question? = ALL.firstOrNull { it.label == label }

    /** 根据性别微调用神（感情问事：男看妻财、女看官鬼） */
    fun yongShenFor(label: String, gender: String = ""): String {
        val q = of(label) ?: return ""
        return if (label == "感情婚姻" && gender == "女") "官鬼" else q.yongShen
    }
}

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
/**
 * 某爻的旺衰：月建、日辰对该爻地支五行的生克。
 * 传统口径：月建力量最大，日辰次之；得生扶为旺，被克为衰。
 */
private fun wangShuai(branch: String, monthZhi: String, dayZhi: String): String {
    val be = BRANCH_ELEMENT[branch] ?: return "平"
    val mEl = BRANCH_ELEMENT[monthZhi] ?: return "平"
    val dEl = BRANCH_ELEMENT[dayZhi] ?: return "平"
    val score = (if (SHENG_OF[mEl] == be || mEl == be) 2 else if (KE_OF[mEl] == be) -2 else 0) +
                (if (SHENG_OF[dEl] == be || dEl == be) 1 else if (KE_OF[dEl] == be) -1 else 0)
    return when {
        score >= 2 -> "旺（得月建/日辰生扶）"
        score == 1 -> "偏旺（得日辰生扶）"
        score == 0 -> "平"
        score == -1 -> "偏衰（日辰克）"
        else -> "衰（月建克，休囚无力）"
    }
}

fun overallAnalysis(r: LiuYaoResult, question: String = ""): List<String> {
    val out = mutableListOf<String>()
    out += "本卦「${r.benName}」（${r.palace}宫）${r.text}"

    // ★问事聚焦：按用户所选类型锁定用神六亲，不再泛泛而谈
    val qs = DivQuestions.of(question)
    // 感情问事男女用神不同，程序未读性别，两个都列出来，用户自己对号
    val yongShens = if (question == "感情婚姻") listOf("妻财", "官鬼") else listOfNotNull(qs?.yongShen?.takeIf { it.isNotBlank() })
    if (qs != null && yongShens.isNotEmpty()) {
        val detail = yongShens.joinToString("；") { ys ->
            val m = r.yaos.mapIndexed { i, y -> i to y }.filter { it.second.liuQin == ys }
            if (m.isEmpty()) "$ys 不上卦（此事需待时或另寻突破口）"
            else "$ys 在${m.joinToString("、") { "第${it.first+1}爻" }}"
        }
        out += "所问「${qs.label}」用神：${detail}。" +
               (if (question == "感情婚姻") "男问看妻财、女问看官鬼，按自己性别取。" else "")
    } else if (qs != null) {
        out += "所问「${qs.label}」：${qs.hint}。"
    }
    // 后续旺衰判断用第一用神
    val yongShen = yongShens.firstOrNull() ?: ""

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

    // ★旺衰：月建（农历月支）与日辰对用神爻 / 世爻的生克
    if (r.monthBranch.isNotBlank()) {
        val focus = if (yongShen.isNotBlank())
            r.yaos.firstOrNull { it.liuQin == yongShen } ?: shiYao
        else shiYao
        out += "旺衰（月建${r.monthBranch}、日辰${r.dayBranch}）：${focus.liuQin}爻（${focus.branch}）${wangShuai(focus.branch, r.monthBranch, r.dayBranch)}；世爻${shiYao.branch}${wangShuai(shiYao.branch, r.monthBranch, r.dayBranch)}。"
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

    if (qs == null) out += "用神取向：问财看妻财、问事业官司看官鬼、问文书房产看父母、问子女病愈看子孙、问朋友竞争看兄弟。"

    if (r.bianName != r.benName) {
        out += "变卦「${r.bianName}」为结局走向：${Hexagrams.info(r.bianLower, r.bianUpper).text}。"
        val huaQin = moving.mapNotNull { it.second.bianLiuQin }.distinct()
        if (huaQin.isNotEmpty()) out += "动爻共化出${huaQin.joinToString("、")}，结局重心落在此类象。"
    } else {
        out += "变卦与本卦相同：事情反复后大体仍归原状。"
    }
    return out
}
