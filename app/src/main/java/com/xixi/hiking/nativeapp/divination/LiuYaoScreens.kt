package com.xixi.hiking.nativeapp.divination

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xixi.hiking.nativeapp.ui.GlassButton
import com.xixi.hiking.nativeapp.ui.GlassSegmented
import com.xixi.hiking.nativeapp.ui.glassPanel
import com.xixi.hiking.nativeapp.ui.liquid.liquidGlassChip
import com.xixi.hiking.nativeapp.ui.safeClickable
import com.xixi.hiking.nativeapp.ui.theme.AccentIndigo
import com.xixi.hiking.nativeapp.ui.theme.Ink
import com.xixi.hiking.nativeapp.ui.theme.InkMuted
import com.xixi.hiking.nativeapp.ui.theme.InkSecondary
import com.xixi.hiking.nativeapp.ui.theme.Radii
import com.xixi.hiking.nativeapp.ui.theme.Type

/** 六爻排盘页：摇铜钱 / 时间起卦两法，排本卦变卦 + 纳甲六亲六神世应 */
@Composable
fun LiuYaoScreen(
    onBack: () -> Unit,
    onResult: (LiuYaoResult, String) -> Unit   // ★带上问事类型
) {
    var tab by remember { mutableStateOf(0) }   // 0=摇铜钱 1=时间起卦
    var tosses by remember { mutableStateOf<List<CoinToss>>(emptyList()) }
    var question by remember { mutableStateOf("") }   // ★问事类型（固定选项，不手输）
    // ★结果不再内嵌本页，而是跳独立结果页（与小六壬一致）

    // ★精确日干支（按公历日算 JDN，六神按日干起），不再写死甲子
    val today = remember { java.util.Calendar.getInstance() }
    val todayGanzhi = remember { LunarCalendar.todayGanzhi() }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp).padding(top = 92.dp, bottom = 40.dp)
    ) {
        // 返回键左对齐
        Box(
            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(Radii.BUTTON.dp))
                .liquidGlassChip(corner = Radii.BUTTON).safeClickable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Filled.ArrowBack, "返回", tint = Ink, modifier = Modifier.size(18.dp)) }
        Spacer(Modifier.height(12.dp))

        Text("六爻排盘", fontSize = Type.TITLE, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(4.dp))
        Text("纳甲筮法 · 本卦变卦与六亲六神", fontSize = Type.CAPTION, color = InkSecondary)
        Spacer(Modifier.height(16.dp))

        // ★问事类型：固定选项，不让手输（保证用神映射准确）
        QuestionPicker(selected = question, onSelect = { question = it })
        Spacer(Modifier.height(16.dp))

        GlassSegmented(listOf("摇铜钱", "时间起卦"), tab, { tab = it; tosses = emptyList() })
        Spacer(Modifier.height(18.dp))

        if (tab == 0) {
            CoinTossSection(
                tosses = tosses,
                onShake = {
                    if (tosses.size < 6) {
                        val next = tosses + LiuYaoEngine.shake()
                        tosses = next
                        if (next.size == 6) {
                            val lunar = LunarCalendar.fromCalendar(today)
                            val monthZhi = listOf("寅","卯","辰","巳","午","未","申","酉","戌","亥","子","丑")[
                                (lunar.month - 1).coerceIn(0, 11)]
                            onResult(LiuYaoEngine.cast(next, todayGanzhi.first, todayGanzhi.second,
                                "${todayGanzhi.first}${todayGanzhi.second}日", monthBranch = monthZhi), question)
                        }
                    }
                },
                onReset = { tosses = emptyList() }
            )
        } else {
            TimeCastSection(onCast = { y, m, d, h, text ->
                // 时间起卦也按所选公历日取精确干支起六神
                val gz = LunarCalendar.ganzhiOfDay(y, m, d)
                onResult(LiuYaoEngine.castByTime(y, m, d, h, gz.first, gz.second, text), question)
            })
        }
    }
}

/** 问事类型固定选项（每 2 个一行，点选高亮；再点已选项可取消） */
@Composable
private fun QuestionPicker(selected: String, onSelect: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().glassPanel(corner = Radii.CARD).padding(14.dp)) {
        Text("问什么事？", fontSize = Type.LABEL, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(4.dp))
        Text("选定后用神分析更精准（不选则按通用解读）", fontSize = Type.TINY, color = InkMuted)
        Spacer(Modifier.height(10.dp))
        val opts = DivQuestions.ALL
        // 前 9 项每 3 个一行、框大小一致；末项「其他杂事」单独占整行（框更大）
        for (i in 0 until 9 step 3) {
            Row(Modifier.fillMaxWidth()) {
                for (j in i until i + 3) {
                    val label = opts[j].label
                    val on = selected == label
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(Radii.BUTTON.dp))
                        .liquidGlassChip(corner = Radii.BUTTON, strong = on)
                        .safeClickable { onSelect(if (on) "" else label) }
                        .padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Text(label, fontSize = 11.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                            color = if (on) AccentIndigo else InkSecondary)
                    }
                    if (j < i + 2) Spacer(Modifier.width(6.dp))
                }
            }
            Spacer(Modifier.height(6.dp))
        }
        // ★「其他杂事」大框，占满整行
        val other = opts.last().label
        val otherOn = selected == other
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(Radii.BUTTON.dp))
            .liquidGlassChip(corner = Radii.BUTTON, strong = otherOn)
            .safeClickable { onSelect(if (otherOn) "" else other) }
            .padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
            Text(other, fontSize = 12.sp, fontWeight = if (otherOn) FontWeight.Bold else FontWeight.Normal,
                color = if (otherOn) AccentIndigo else InkSecondary)
        }
    }
}

@Composable
private fun CoinTossSection(tosses: List<CoinToss>, onShake: () -> Unit, onReset: () -> Unit) {
    Column(Modifier.fillMaxWidth().glassPanel(corner = Radii.CARD).padding(16.dp)) {
        Text("摇铜钱（自下而上六次）", fontSize = Type.LABEL, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(6.dp))
        Text("初爻在最下、上爻在最上，从下往上摇满六爻。三背老阳、三字老阴、两字一背少阳、两背一字少阴；老阴老阳为动爻。",
            fontSize = Type.TINY, color = InkMuted, lineHeight = 17.sp)
        Spacer(Modifier.height(14.dp))

        // ★六爻格：屏幕自上而下 = 上爻→初爻（第6爻在最上、初爻在最下）。
        //   引擎里 tosses[0]=初爻、tosses[5]=上爻，摇卦从第1爻(初爻)开始、自下而上依次填充，
        //   与排盘结果页 `(5 downTo 0)` 的方向一致 —— 不能再把初爻画在最上面。
        for (i in 5 downTo 0) {
            val t = tosses.getOrNull(i)
            val posName = listOf("初", "二", "三", "四", "五", "上")[i]
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()
                .padding(vertical = 3.dp)) {
                Text(posName, fontSize = 10.sp, color = InkMuted, modifier = Modifier.width(18.dp))
                Box(Modifier.size(30.dp).clip(RoundedCornerShape(8.dp))
                    .background(if (t?.yang == true) AccentIndigo.copy(alpha = 0.16f) else Color(0xFF94A3B8).copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center) {
                    if (t != null) {
                        Text(if (t.yang) "⚊" else "⚋", fontSize = 18.sp,
                            color = if (t.yang) AccentIndigo else InkSecondary)
                    }
                }
                Spacer(Modifier.width(8.dp))
                if (t != null) {
                    Text("${t.number}${if (t.moving) " · 动" else ""}", fontSize = 11.sp,
                        color = if (t.moving) Color(0xFFDC2626) else InkSecondary)
                } else {
                    Text("未摇", fontSize = 11.sp, color = InkMuted)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row {
            Box(Modifier.weight(1f)) {
                GlassButton(if (tosses.size < 6) "摇第 ${tosses.size + 1} 爻" else "已摇满六爻",
                    onClick = onShake, primary = true, enabled = tosses.size < 6)
            }
            if (tosses.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(0.5f)) {
                    GlassButton("重摇", onClick = onReset)
                }
            }
        }
    }
}

@Composable
private fun TimeCastSection(onCast: (Int, Int, Int, Int, String) -> Unit) {
    val now = remember { java.util.Calendar.getInstance() }
    var year by remember { mutableStateOf(now.get(java.util.Calendar.YEAR)) }
    var month by remember { mutableStateOf(now.get(java.util.Calendar.MONTH) + 1) }
    var day by remember { mutableStateOf(now.get(java.util.Calendar.DAY_OF_MONTH)) }
    var hour by remember { mutableStateOf(now.get(java.util.Calendar.HOUR_OF_DAY) / 2) }

    Column(Modifier.fillMaxWidth().glassPanel(corner = Radii.CARD).padding(16.dp)) {
        Text("时间起卦（梅花易数法）", fontSize = Type.LABEL, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(6.dp))
        Text("上卦=(年+月+日)%8，下卦=(年+月+日+时)%8，动爻=%6。仅作快速起卦参考。",
            fontSize = Type.TINY, color = InkMuted, lineHeight = 17.sp)
        Spacer(Modifier.height(14.dp))
        Row {
            NumField("年", year, { year = it }, Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            NumField("月", month, { month = it.coerceIn(1, 12) }, Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            NumField("日", day, { day = it.coerceIn(1, 30) }, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row {
            NumField("时辰", hour, { hour = it.coerceIn(0, 11) }, Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(2f)) {
                GlassButton("起卦", primary = true, onClick = {
                    onCast(year, month, day, hour, "$year-$month-$day ${zhishi(hour)}时")
                })
            }
        }
    }
}

@Composable
private fun NumField(label: String, value: Int, onChange: (Int) -> Unit, modifier: Modifier) {
    Column(modifier.glassPanel(corner = Radii.INPUT).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 10.sp, color = InkMuted)
        Text("$value", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
        Row {
            Text("−", fontSize = 14.sp, color = AccentIndigo,
                modifier = Modifier.safeClickable { onChange(value - 1) }.padding(horizontal = 10.dp))
            Text("＋", fontSize = 14.sp, color = AccentIndigo,
                modifier = Modifier.safeClickable { onChange(value + 1) }.padding(horizontal = 10.dp))
        }
    }
}

private fun zhishi(i: Int): String = listOf("子","丑","寅","卯","辰","巳","午","未","申","酉","戌","亥")[i.coerceIn(0, 11)]

/** 排盘结果：本卦 / 变卦六爻（自上而下），带六神、六亲、地支、世应、动爻 */
@Composable
fun LiuYaoResultView(r: LiuYaoResult, question: String = "") {
    Column(Modifier.fillMaxWidth().glassPanel(corner = Radii.CARD).padding(16.dp)) {
        // 卦名/吉凶已在结果页顶部主卦卡展示，这里只留「六爻排盘」小标题
        Text("六爻排盘", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(6.dp))
        Text("动爻变出「变卦」，静爻不变。下表右侧「变爻」列即变卦在该位的爻。",
            fontSize = 12.sp, color = InkMuted, lineHeight = 17.sp)
        Spacer(Modifier.height(10.dp))

        // 六爻：从上爻(6)到初爻(1)展示
        for (idx in (5 downTo 0)) {
            val y = r.yaos[idx]
            val bian = r.bianYaos[idx]
            val mark = when {
                y.isShi -> "世"
                y.isYing -> "应"
                else -> ""
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()
                .padding(vertical = 4.dp)) {
                Text("${idx + 1}", fontSize = 13.sp, color = InkMuted, modifier = Modifier.width(20.dp))
                Text(y.liuShen, fontSize = 13.sp, color = InkMuted, modifier = Modifier.width(42.dp))
                Text(y.liuQin, fontSize = 14.sp, color = InkSecondary, modifier = Modifier.width(44.dp))
                Text(y.branch, fontSize = 14.sp, color = InkSecondary, modifier = Modifier.width(22.dp))
                Text(if (y.yang) "⚊" else "⚋", fontSize = 22.sp,
                    color = if (y.moving) Color(0xFFDC2626) else Ink, modifier = Modifier.width(26.dp))
                Text("→", fontSize = 13.sp, color = if (y.moving) Color(0xFFDC2626) else InkMuted)
                // ★变爻列：只有动爻才变出爻，用红底胶囊醒目标注；静爻显示「—」表示不变
                if (y.moving) {
                    Box(Modifier.clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFDC2626).copy(alpha = 0.14f)).padding(horizontal = 6.dp, vertical = 1.dp)) {
                        Text(if (bian) "⚊" else "⚋", fontSize = 19.sp, fontWeight = FontWeight.Bold,
                            color = Color(0xFFDC2626))
                    }
                    Text("变", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
                } else {
                    Text("—", fontSize = 16.sp, color = InkMuted, modifier = Modifier.width(24.dp))
                    Text("静", fontSize = 12.sp, color = InkMuted)
                }
                Spacer(Modifier.weight(1f))
                if (mark.isNotBlank()) Text(mark, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AccentIndigo)
            }
            // ★每爻逐条解读（字号放大，独立成段便于阅读）
            Text(yaoAnalysis(y, idx, r.palace), fontSize = 14.sp, color = InkSecondary,
                lineHeight = 21.sp, modifier = Modifier.padding(start = 20.dp, bottom = 8.dp))
        }
        // ★变卦总结：动爻全部变完得到之卦，醒目标注
        if (r.yaos.any { it.moving }) {
            Spacer(Modifier.height(8.dp))
            Box(Modifier.clip(RoundedCornerShape(Radii.PILL.dp))
                .background(Color(0xFFDC2626).copy(alpha = 0.10f))
                .padding(horizontal = 12.dp, vertical = 6.dp)) {
                Text("变卦·${r.bianName}　${r.bianUpper}上${r.bianLower}下 · ${r.palace}宫",
                    fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
            }
        }
        Spacer(Modifier.height(14.dp))

        // ★整体分析（卦象 / 动爻 / 世应 / 变卦走向）
        Text("整体分析", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(8.dp))
        overallAnalysis(r, question).forEach { line ->
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                Text("· ", fontSize = 14.sp, color = AccentIndigo)
                Text(line, fontSize = 14.sp, color = InkSecondary, lineHeight = 21.sp,
                    modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("以上为传统象理提示，仅供娱乐参考，不构成决策依据。",
            fontSize = 12.sp, color = InkMuted, lineHeight = 18.sp)
    }
}
