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
    // ★必须公历生日（老农历档案不硬转，避免排错盘）；时辰、性别齐全
    val ready = profile.birthday.isNotBlank() && profile.birthdayIsSolar &&
                profile.birthHour >= 0 && profile.gender != "保密"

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
        Text("按档案生辰排盘 · ${profile.nickname}${if (ready) " · ${profile.birthday} ${profile.hourName}时" else ""}",
            fontSize = Type.CAPTION, color = InkSecondary)
        Spacer(Modifier.height(16.dp))

        if (!ready) {
            Column(Modifier.fillMaxWidth().glassPanel(corner = Radii.CARD).padding(20.dp)) {
                Text("还缺排盘信息", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.height(8.dp))
                val missing = mutableListOf<String>()
                if (profile.birthday.isBlank()) missing += "公历生日"
                else if (!profile.birthdayIsSolar) missing += "公历生日（当前存的是农历，需重选）"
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
    // ★档案已存公历，直接用（八字排盘基准就是公历，不做任何农历反向转换）
    val parts = p.birthday.split("-")
    val sy = parts.getOrNull(0)?.toIntOrNull() ?: 1990
    val sm = parts.getOrNull(1)?.toIntOrNull() ?: 1
    val sd = parts.getOrNull(2)?.toIntOrNull() ?: 1
    // ICU 正向换算农历仅用于展示核对（可靠方向）
    val lunarText = runCatching {
        val l = LunarCalendar.fromSolar(sy, sm, sd, 12)
        formatLunarBirthday("%04d-%02d-%02d".format(l.year, l.month, l.day))
    }.getOrDefault("农历换算失败")
    val b = BaZiEngine.cast(sy, sm, sd, p.birthHour, p.gender, lunarText)
    val age = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) - sy

    Column(Modifier.fillMaxWidth().glassPanel(corner = Radii.CARD).padding(16.dp)) {
        Text("四柱（节气口径）", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(4.dp))
        Text("公历 ${b.solar}（农历$lunarText）· 八字年以立春为界", fontSize = 11.sp, color = InkMuted)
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
    // ★档案存公历 → 系统 ICU 正向转农历（唯一可靠方向），紫微用农历月日
    val parts = p.birthday.split("-")
    val sy = parts.getOrNull(0)?.toIntOrNull() ?: 1990
    val sm = parts.getOrNull(1)?.toIntOrNull() ?: 1
    val sd = parts.getOrNull(2)?.toIntOrNull() ?: 1
    val lunar = LunarCalendar.fromSolar(sy, sm, sd, 12)
    // 生年天干按立春分界取八字年柱（与紫微生年一致，不用公历年直接算）
    val baziYear = BaZiEngine.cast(sy, sm, sd, p.birthHour, p.gender)
    val yearStem = baziYear.year.stem
    val lunarText = formatLunarBirthday("%04d-%02d-%02d".format(lunar.year, lunar.month, lunar.day))
    val c = ZiWeiEngine.cast(yearStem, lunar.month, lunar.day, p.birthHour, lunarText)
    val age = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) - sy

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
                    // ★原来是 Box：多个 Text 默认重叠堆在左上角，宫位名和星曜名互相盖住！
                    //   改 Column 竖排；heightIn(min) 让多星宫自动撑开，不被固定高度裁掉。
                    Column(Modifier.weight(1f).heightIn(min = 76.dp).padding(3.dp)
                        .clip(RoundedCornerShape(Radii.INPUT.dp)).glassPanel(corner = Radii.INPUT)
                        .padding(horizontal = 6.dp, vertical = 7.dp)) {
                        Text("${palace.branch}·${palace.name}", fontSize = 9.sp, color = InkMuted,
                            maxLines = 1)
                        Spacer(Modifier.height(4.dp))
                        if (palace.stars.isEmpty()) {
                            Text("（空宫）", fontSize = 9.sp, color = InkMuted, lineHeight = 12.sp)
                        } else {
                            palace.stars.take(4).forEach { star ->
                                Text(star, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                    color = AccentIndigo, lineHeight = 13.sp, maxLines = 1)
                            }
                        }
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
            Text(line.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AccentIndigo)
            Spacer(Modifier.height(5.dp))
            Text(line.text, fontSize = 13.sp, color = InkSecondary, lineHeight = 20.sp)
            if (line.basis.isNotBlank()) {
                Spacer(Modifier.height(5.dp))
                Text(line.basis, fontSize = 10.sp, color = InkMuted, lineHeight = 14.sp)
            }
            Spacer(Modifier.height(14.dp))
        }
        Text("传统术数娱乐参考，不构成决策依据。", fontSize = 10.sp, color = InkMuted)
    }
}
