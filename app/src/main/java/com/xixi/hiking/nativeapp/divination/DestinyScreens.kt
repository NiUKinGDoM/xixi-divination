package com.xixi.hiking.nativeapp.divination

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xixi.hiking.nativeapp.ui.GlassButton
import com.xixi.hiking.nativeapp.ui.glassPanel
import com.xixi.hiking.nativeapp.ui.liquid.liquidGlassChip
import com.xixi.hiking.nativeapp.ui.safeClickable
import com.xixi.hiking.nativeapp.ui.theme.*

/** 八字 / 紫微运势页（两模块共用一页，顶部切换） */
@Composable
fun DestinyScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val profile = ProfileStore.current(ctx)
    var tab by remember { mutableIntStateOf(0) } // 0八字 1紫微
    val ready = profile.birthday.isNotBlank() && profile.birthHour >= 0 && profile.gender != "保密"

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
        Text("八字 · 紫微运势", fontSize = Type.TITLE, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(4.dp))
        Text("按档案生辰排盘 · ${profile.nickname}${if (ready) " · ${formatLunarBirthday(profile.birthday)} ${profile.hourName}时" else ""}",
            fontSize = Type.CAPTION, color = InkSecondary)
        Spacer(Modifier.height(16.dp))

        if (!ready) {
            Column(Modifier.fillMaxWidth().glassPanel(corner = Radii.CARD).padding(20.dp)) {
                Text("还缺排盘信息", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.height(8.dp))
                val missing = mutableListOf<String>()
                if (profile.birthday.isBlank()) missing += "农历生日"
                if (profile.birthHour < 0) missing += "出生时辰"
                if (profile.gender == "保密") missing += "性别（定大运顺逆/紫微大限）"
                Text("当前档案缺：${missing.joinToString("、")}。请到「设置 → 用户档案 → 编辑」补全后再排盘；没填时辰不会硬排，避免结果出错。",
                    fontSize = 13.sp, color = InkSecondary, lineHeight = 20.sp)
            }
            return@Column
        }

        com.xixi.hiking.nativeapp.ui.GlassSegmented(listOf("八字", "紫微"), tab, { tab = it })
        Spacer(Modifier.height(16.dp))
        if (tab == 0) BaZiPanel(profile) else ZiWeiPanel(profile)
    }
}

@Composable
private fun BaZiPanel(p: DivProfile) {
    // 农历生日 → 公历（算节气/日干支）
    val parts = p.birthday.split("-")
    val lunarY = parts.getOrNull(0)?.toIntOrNull() ?: 1990
    val lunarM = parts.getOrNull(1)?.toIntOrNull() ?: 1
    val lunarD = parts.getOrNull(2)?.toIntOrNull() ?: 1
    val solar = LunarCalendar.lunarToSolar(lunarY, lunarM, lunarD)
    if (solar == null) {
        Text("农历生日转换失败，请检查档案日期。", fontSize = 13.sp, color = Color(0xFFDC2626))
        return
    }
    val b = BaZiEngine.cast(solar.first, solar.second, solar.third, p.birthHour, p.gender, p.birthday)
    val age = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) - lunarY

    Column(Modifier.fillMaxWidth().glassPanel(corner = Radii.CARD).padding(16.dp)) {
        Text("四柱（节气口径）", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(4.dp))
        Text("公历 ${b.solar} · 八字年以立春为界", fontSize = 11.sp, color = InkMuted)
        Spacer(Modifier.height(12.dp))
        listOf("年柱" to b.year, "月柱" to b.month, "日柱" to b.day, "时柱" to b.hour).forEach { (label, pillar) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label, fontSize = 12.sp, color = InkMuted, modifier = Modifier.width(44.dp))
                Text(pillar.toString(), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.weight(1f))
                Text(BaZiEngine.tenGod(b.day.stem, pillar.stem), fontSize = 11.sp, color = AccentIndigo)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("大运 ${b.yunDirection} · 约 ${b.startAge} 岁起运", fontSize = 12.sp, color = InkSecondary)
    }
    Spacer(Modifier.height(14.dp))
    DestinyLines(DestinySummary.ofBaZi(b, age))
}

@Composable
private fun ZiWeiPanel(p: DivProfile) {
    val parts = p.birthday.split("-")
    val lunarY = parts.getOrNull(0)?.toIntOrNull() ?: 1990
    val lunarM = parts.getOrNull(1)?.toIntOrNull() ?: 1
    val lunarD = parts.getOrNull(2)?.toIntOrNull() ?: 1
    // ★生年天干按立春分界取（不是简单公历年）：用同一天八字年柱，与紫微生年一致
    val solarForYear = LunarCalendar.lunarToSolar(lunarY, lunarM, lunarD)
    val yearStem = if (solarForYear != null)
        BaZiEngine.cast(solarForYear.first, solarForYear.second, solarForYear.third,
            p.birthHour, p.gender).year.stem
    else BaZiEngine.liuNian(lunarY).stem
    val c = ZiWeiEngine.cast(yearStem, lunarM, lunarD, p.birthHour, p.birthday)
    val age = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) - lunarY

    Column(Modifier.fillMaxWidth().glassPanel(corner = Radii.CARD).padding(16.dp)) {
        Text("命盘（${c.ju.name}）", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(4.dp))
        Text("命宫 ${c.mingBranch} · 身宫 ${c.shenBranch} · 紫微 ${c.ziWeiBranch} · 天府 ${c.tianFuBranch}",
            fontSize = 11.sp, color = InkMuted)
        Spacer(Modifier.height(12.dp))
        // 十二宫格（3列×4行）
        for (row in 0..3) {
            Row(Modifier.fillMaxWidth()) {
                for (col in 0..2) {
                    val palace = c.palaces[row * 3 + col]  // 子..亥 顺序
                    Box(Modifier.weight(1f).height(76.dp).padding(3.dp)
                        .clip(RoundedCornerShape(Radii.INPUT.dp)).glassPanel(corner = Radii.INPUT)
                        .padding(6.dp)) {
                        Text("${palace.branch}·${palace.name}", fontSize = 9.sp, color = InkMuted)
                        Spacer(Modifier.height(3.dp))
                        Text(palace.stars.take(3).joinToString(" "), fontSize = 10.sp,
                            fontWeight = FontWeight.Bold, color = AccentIndigo, lineHeight = 13.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        val hua = ZiWeiEngine.siHua(c.yearStem)
        Text("四化：${hua.entries.joinToString("、") { "${it.key}${it.value}" }}", fontSize = 11.sp, color = InkSecondary)
    }
    Spacer(Modifier.height(14.dp))
    DestinyLines(DestinySummary.ofZiWei(c, p.gender, age))
}

@Composable
private fun DestinyLines(lines: List<DestinySummary.Line>) {
    Column(Modifier.fillMaxWidth().glassPanel(corner = Radii.CARD).padding(16.dp)) {
        Text("运势解读", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(10.dp))
        lines.forEach { line ->
            Text(line.title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AccentIndigo)
            Spacer(Modifier.height(4.dp))
            Text(line.text, fontSize = 13.sp, color = InkSecondary, lineHeight = 20.sp)
            Spacer(Modifier.height(12.dp))
        }
        Text("传统术数娱乐参考，不构成决策依据。", fontSize = 10.sp, color = InkMuted)
    }
}
