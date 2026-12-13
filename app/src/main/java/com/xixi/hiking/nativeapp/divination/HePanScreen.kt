package com.xixi.hiking.nativeapp.divination

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xixi.hiking.nativeapp.ui.GlassButton
import com.xixi.hiking.nativeapp.ui.GlassSegmented
import com.xixi.hiking.nativeapp.ui.glassPanel
import com.xixi.hiking.nativeapp.ui.liquid.liquidGlassChip
import com.xixi.hiking.nativeapp.ui.safeClickable
import com.xixi.hiking.nativeapp.ui.theme.*

/** 两人合盘页：从档案选两人，八字+紫微双向互参 */
@Composable
fun HePanScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val profiles = remember { ProfileStore.load(ctx) }
    // ★只有公历生日+时辰+性别齐全的档案能合盘（不做农历反推）
    val eligible = profiles.filter { it.birthdayIsSolar && it.birthday.isNotBlank() && it.birthHour >= 0 && it.gender != "保密" }
    var firstId by remember { mutableStateOf("") }
    var secondId by remember { mutableStateOf("") }
    var tab by remember { mutableIntStateOf(0) }
    var resultReady by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp).padding(top = 92.dp, bottom = 40.dp)
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(Radii.BUTTON.dp))
            .liquidGlassChip(corner = Radii.BUTTON).safeClickable(onClick = onBack),
            contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.ArrowBack, "返回", tint = Ink, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text("档案合盘", fontSize = Type.TITLE, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(4.dp))
        Text("选两位档案完整的人 · 八字合婚 + 紫微宫位互参", fontSize = Type.CAPTION, color = InkSecondary)
        Spacer(Modifier.height(16.dp))

        if (eligible.size < 2) {
            Column(Modifier.fillMaxWidth().glassPanel(corner = Radii.CARD).padding(20.dp)) {
                Text("至少需要 2 个完整档案", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.height(8.dp))
                Text("合盘需要双方的公历生日、出生时辰、性别。当前完整档案 ${eligible.size} 个，请到「设置 → 用户档案」补全后再来。老档案存农历的需重选公历生日。",
                    fontSize = 12.sp, color = InkSecondary, lineHeight = 18.sp)
            }
            return@Column
        }

        Text("选择一方", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(6.dp))
        ProfileChips(eligible, firstId) { firstId = it; resultReady = false }
        Spacer(Modifier.height(12.dp))
        Text("选择另一方", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(6.dp))
        ProfileChips(eligible.filter { it.id != firstId }, secondId) { secondId = it; resultReady = false }
        Spacer(Modifier.height(16.dp))

        Box(Modifier.fillMaxWidth()) {
            GlassButton("开始合盘", primary = true, enabled = firstId.isNotBlank() && secondId.isNotBlank() && firstId != secondId,
                onClick = { resultReady = true })
        }
        Spacer(Modifier.height(14.dp))

        if (resultReady && firstId.isNotBlank() && secondId.isNotBlank()) {
            val a = eligible.first { it.id == firstId }
            val b = eligible.first { it.id == secondId }
            val charts = runCatching { buildCharts(ctx, a, b) }.getOrNull()
            if (charts == null) {
                Text("排盘失败，请核对档案生日。", fontSize = 13.sp, color = Color(0xFFDC2626))
            } else {
                GlassSegmented(listOf("八字合盘", "紫微配对"), tab, { tab = it })
                Spacer(Modifier.height(14.dp))
                val points = if (tab == 0) HePanEngine.ofBaZi(charts.first, charts.third)
                             else HePanEngine.ofZiWei(charts.second, charts.fourth)
                points.forEach { p ->
                    Column(Modifier.fillMaxWidth().glassPanel(corner = Radii.CARD).padding(14.dp)) {
                        Text(p.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AccentIndigo)
                        Spacer(Modifier.height(6.dp))
                        Text(p.text, fontSize = 13.sp, color = InkSecondary, lineHeight = 19.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(p.basis, fontSize = 10.sp, color = InkMuted, lineHeight = 14.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                }
                // 大白话总结
                val summary = HePanEngine.summary(
                    HePanEngine.ofBaZi(charts.first, charts.third),
                    HePanEngine.ofZiWei(charts.second, charts.fourth)
                )
                Column(Modifier.fillMaxWidth().glassPanel(corner = Radii.CARD).padding(14.dp)) {
                    Text("一句话总结", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(Modifier.height(8.dp))
                    summary.forEachIndexed { i, s ->
                        Text("${i+1}. $s", fontSize = 13.sp, color = InkSecondary, lineHeight = 19.sp)
                        Spacer(Modifier.height(6.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("传统术数娱乐参考，不构成婚恋决策依据。", fontSize = 10.sp, color = InkMuted)
                }
            }
        }
    }
}

@Composable
private fun ProfileChips(list: List<DivProfile>, selected: String, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth()) {
        list.forEach { p ->
            val on = selected == p.id
            Box(Modifier.weight(1f).clip(RoundedCornerShape(Radii.BUTTON.dp))
                .liquidGlassChip(corner = Radii.BUTTON, strong = on)
                .safeClickable { onSelect(p.id) }
                .padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                Text(p.nickname.ifBlank { "我" }, fontSize = 12.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                    color = if (on) AccentIndigo else InkSecondary)
            }
            Spacer(Modifier.width(6.dp))
        }
    }
}

/** 排两人四柱+紫微盘：Quad(aBaZi, aZiwei, bBaZi, bZiwei) */
private fun buildCharts(ctx: android.content.Context, a: DivProfile, b: DivProfile):
    Quartet<BaZiEngine.BaZi, ZiWeiEngine.ZiWeiChart, BaZiEngine.BaZi, ZiWeiEngine.ZiWeiChart> {
    fun build(p: DivProfile): Pair<BaZiEngine.BaZi, ZiWeiEngine.ZiWeiChart> {
        val s = p.birthday.split("-")
        val y = s[0].toInt(); val m = s[1].toInt(); val d = s[2].toInt()
        val bz = BaZiEngine.cast(y, m, d, p.birthHour, p.gender)
        val lunar = LunarCalendar.fromSolar(y, m, d, 12)
        val zw = ZiWeiEngine.cast(bz.year.stem, lunar.month, lunar.day, p.birthHour,
            formatLunarBirthday("%04d-%02d-%02d".format(lunar.year, lunar.month, lunar.day)))
        return bz to zw
    }
    val (az, aw) = build(a)
    val (bz, bw) = build(b)
    return Quartet(az, aw, bz, bw)
}

private data class Quartet<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
