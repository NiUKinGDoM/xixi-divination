package com.xixi.hiking.nativeapp.divination

/**
 * 浅显结论总结（「总结」按钮弹窗用）。
 *
 * 不堆术语，把排盘/落宫翻译成普通人看得懂的 3 句话：
 *   ①这事总体偏向  ②关键看什么  ③建议怎么做
 * 结论只作传统文化娱乐参考，措辞避免绝对化（"多半""倾向""宜"）。
 */

data class SummaryLine(val title: String, val text: String)

object DivSummary {

    /** 六爻：按问事类型 + 用神旺衰 + 世应 + 动爻，给出大白话结论 */
    fun ofLiuYao(r: LiuYaoResult, question: String): List<SummaryLine> {
        val out = mutableListOf<SummaryLine>()
        val q = DivQuestions.of(question)

        // ①总体偏向：卦吉凶 + 变卦走向
        val tone = when {
            r.fortune == Fortune.GOOD && r.bianName != r.benName -> "整体偏向顺利，结局多半向好"
            r.fortune == Fortune.GOOD -> "整体偏顺，按部就班多有收获"
            r.fortune == Fortune.BAD && r.bianName != r.benName -> "开局比较费力，过程中有变数，需多留心"
            r.fortune == Fortune.BAD -> "整体偏阻滞，急进容易碰壁，宜稳"
            else -> "整体平平，成败看后续如何应对"
        }
        out += SummaryLine("这事怎么样", tone)

        // ②关键看什么：锁定用神 + 旺衰
        val yongShen = q?.yongShen?.ifBlank { "" } ?: ""
        val focus = if (yongShen.isNotBlank())
            r.yaos.firstOrNull { it.liuQin == yongShen } else null
        if (q != null && yongShen.isNotBlank()) {
            val w = if (focus != null) wangShuaiText(focus.branch, r.monthBranch, r.dayBranch)
                    else "不上卦"
            val key = when {
                focus == null -> "你所问的「${q.label}」在卦里没有对应爻（用神不上卦），这事多半不靠自己能定，等时机或借外力"
                w.startsWith("旺") -> "关键在${yongShen}——它得月建日辰生扶、力量足，你这边条件有利"
                w.startsWith("衰") || w.startsWith("偏衰") -> "关键在${yongShen}——它偏弱受克，你这边底气不足，别硬撑"
                else -> "关键在${yongShen}，力量平平，成败看你怎么推动"
            }
            out += SummaryLine("关键看什么", key)
        } else {
            val shi = r.yaos[r.shi - 1]
            out += SummaryLine("关键看什么",
                "没选具体问事，先以世爻（代表你自己）为主：${shi.liuQin}持世，${wangShuaiText(shi.branch, r.monthBranch, r.dayBranch)}，自身状态是关键")
        }

        // ③建议怎么做：动爻 + 世应
        val moving = r.yaos.count { it.moving }
        val advice = when {
            moving >= 2 -> "卦里动爻多（$moving 处），事态变化快，别一条道走到黑，留后手、随时调整"
            moving == 1 -> "有一处动爻，事情会有个转折点，盯住变化再出手"
            r.yaos[r.shi - 1].moving -> "世爻动，你自己是变数——主动一点反而有利"
            else -> "六爻安静，事态平稳，按节制、稳中求进即可"
        }
        out += SummaryLine("建议怎么做", advice)

        return out
    }

    /** 小六壬：落宫吉凶 + 白话 + 按所选问事取对应断语 */
    fun ofLiuRen(r: LiuRenResult, question: String): List<SummaryLine> {
        val out = mutableListOf<SummaryLine>()
        val p = r.result
        out += SummaryLine("这事怎么样",
            "落在「${p.name}」——${p.fortune.label}。${p.plain}")
        out += SummaryLine("关键看什么",
            "落宫以时辰为主：${r.shichenName}时落${p.name}，${p.god}主事，${p.direction}方位、${p.element}行相关的线索值得留意")
        // 匹配用户所选问事，取对应那条断语；未选则用白话总论
        val matter = p.matters.firstOrNull { line ->
            val key = question.take(2)
            key.isNotBlank() && line.startsWith(key)
        }
        out += SummaryLine("建议怎么做",
            if (question.isNotBlank() && matter != null) "关于「$question」：${matter}"
            else "宜：${p.yi}；忌：${p.ji}。应期：${p.timing}")
        return out
    }

    /** 旺衰简述（复用分析口径，这里只取关键词） */
    private fun wangShuaiText(branch: String, monthZhi: String, dayZhi: String): String {
        val be = BRANCH_ELEMENT[branch] ?: return "平"
        val mEl = BRANCH_ELEMENT[monthZhi] ?: return "平"
        val dEl = BRANCH_ELEMENT[dayZhi] ?: return "平"
        val score = (if (SHENG_OF[mEl] == be || mEl == be) 2 else if (KE_OF[mEl] == be) -2 else 0) +
                    (if (SHENG_OF[dEl] == be || dEl == be) 1 else if (KE_OF[dEl] == be) -1 else 0)
        return when {
            score >= 2 -> "旺（得月建日辰生扶）"
            score == 1 -> "偏旺"
            score == 0 -> "平"
            score == -1 -> "偏衰"
            else -> "衰（受克无力）"
        }
    }
}
