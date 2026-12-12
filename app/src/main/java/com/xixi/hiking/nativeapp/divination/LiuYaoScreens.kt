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
fun LiuYaoScreen(onBack: () -> Unit) {
    var tab by remember { mutableStateOf(0) }   // 0=摇铜钱 1=时间起卦
    var tosses by remember { mutableStateOf<List<CoinToss>>(emptyList()) }
    var result by remember { mutableStateOf<LiuYaoResult?>(null) }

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
        Spacer(Modifier.height(18.dp))

        GlassSegmented(listOf("摇铜钱", "时间起卦"), tab, { tab = it; result = null; tosses = emptyList() })
        Spacer(Modifier.height(18.dp))

        if (tab == 0) {
            CoinTossSection(
                tosses = tosses,
                onShake = {
                    if (tosses.size < 6) {
                        val next = tosses + LiuYaoEngine.shake()
                        tosses = next
                        if (next.size == 6) {
                            result = LiuYaoEngine.cast(next, todayGanzhi.first, todayGanzhi.second,
                                "${todayGanzhi.first}${todayGanzhi.second}日")
                        }
                    }
                },
                onReset = { tosses = emptyList(); result = null }
            )
        } else {
            TimeCastSection(onCast = { y, m, d, h, text ->
                // 时间起卦也按所选公历日取精确干支起六神
                val gz = LunarCalendar.ganzhiOfDay(y, m, d)
                result = LiuYaoEngine.castByTime(y, m, d, h, gz.first, gz.second, text)
            })
        }

        Spacer(Modifier.height(20.dp))
        AnimatedVisibility(visible = result != null, enter = fadeIn()) {
            result?.let { LiuYaoResultView(it) }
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
private fun LiuYaoResultView(r: LiuYaoResult) {
    Column(Modifier.fillMaxWidth().glassPanel(corner = Radii.CARD).padding(16.dp)) {
        Text("排盘结果", fontSize = Type.H3, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(4.dp))
        Text("${r.method} · ${r.lunarText}", fontSize = Type.TINY, color = InkMuted)
        Spacer(Modifier.height(12.dp))

        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text("本卦", fontSize = Type.CAPTION, color = InkMuted)
                Text(r.benName, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = AccentIndigo)
            }
            Icon(Icons.Filled.Refresh, null, tint = InkMuted, modifier = Modifier.size(16.dp))
            Column(Modifier.weight(1f)) {
                Text("变卦", fontSize = Type.CAPTION, color = InkMuted)
                Text(r.bianName, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = AccentIndigo)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("${r.benUpper}上 ${r.benLower}下 · ${r.palace}宫 · 世${r.shi}应${r.ying}",
            fontSize = Type.TINY, color = InkSecondary)
        Spacer(Modifier.height(12.dp))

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
                .padding(vertical = 2.dp)) {
                Text("${idx + 1}", fontSize = 10.sp, color = InkMuted, modifier = Modifier.width(16.dp))
                Text(y.liuShen, fontSize = 10.sp, color = InkMuted, modifier = Modifier.width(34.dp))
                Text(y.liuQin, fontSize = 11.sp, color = InkSecondary, modifier = Modifier.width(34.dp))
                Text(y.branch, fontSize = 11.sp, color = InkSecondary, modifier = Modifier.width(18.dp))
                Text(if (y.yang) "⚊" else "⚋", fontSize = 17.sp,
                    color = if (y.moving) Color(0xFFDC2626) else Ink, modifier = Modifier.width(22.dp))
                Text("→", fontSize = 11.sp, color = InkMuted)
                Text(if (bian) "⚊" else "⚋", fontSize = 15.sp, color = InkSecondary, modifier = Modifier.width(20.dp))
                if (y.moving) Text("动", fontSize = 10.sp, color = Color(0xFFDC2626))
                Spacer(Modifier.weight(1f))
                if (mark.isNotBlank()) Text(mark, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AccentIndigo)
            }
            // ★每爻逐条解读
            Text(yaoAnalysis(y, idx), fontSize = Type.TINY, color = InkSecondary,
                lineHeight = 16.sp, modifier = Modifier.padding(start = 16.dp, bottom = 4.dp))
        }
        Spacer(Modifier.height(14.dp))

        // ★整体分析（卦象 / 动爻 / 世应 / 变卦走向）
        Text("整体分析", fontSize = Type.CAPTION, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(6.dp))
        overallAnalysis(r).forEach { line ->
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                Text("· ", fontSize = Type.TINY, color = AccentIndigo)
                Text(line, fontSize = Type.TINY, color = InkSecondary, lineHeight = 17.sp,
                    modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("以上为传统象理提示，仅供娱乐参考，不构成决策依据。",
            fontSize = 10.sp, color = InkMuted, lineHeight = 15.sp)
    }
}
