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
    // ★真太阳时：填了城市+钟点才校正，用校正后时辰排盘；未填按档案时辰，页面标注未校正
    val solarTime = TrueSolarTime.correct(sy, sm, sd, p.birthMinute, p.birthCity)
    val effectiveHour = if (solarTime.corrected) solarTime.solarHourIdx else p.birthHour
    val b = BaZiEngine.cast(sy, sm, sd, effectiveHour, p.gender, lunarText)
    val age = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) - sy

    Column(Modifier.fillMaxWidth().glassPanel(corner = Radii.CARD).padding(16.dp)) {
        Text("四柱（节气口径）", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(4.dp))
        Text("公历 ${b.solar}（农历$lunarText）· 八字年以立春为界", fontSize = 11.sp, color = InkMuted)
        Spacer(Modifier.height(3.dp))
        Text(TrueSolarTime.describe(solarTime, p.birthCity), fontSize = 10.sp,
            color = if (solarTime.corrected) AccentIndigo else InkMuted, lineHeight = 13.sp)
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
    // ★喜用神精确判定（何氏公式 + 扶抑/调候/通关/病药四法）
    val ys = runCatching { BaZiYongShen.judge(b) }.getOrNull()
    if (ys != null) {
        Column(Modifier.fillMaxWidth().glassPanel(corner = Radii.CARD).padding(16.dp)) {
            Text("喜用神（${ys.strength}）", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.height(4.dp))
            Text("用神【${ys.yongShen}】 · 喜神【${ys.xiShen}】 · 忌神【${ys.jiShen}】",
                fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AccentIndigo)
            Spacer(Modifier.height(10.dp))
            ys.points.forEach { pt ->
                Text(pt.title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.height(3.dp))
                Text(pt.text, fontSize = 12.sp, color = InkSecondary, lineHeight = 18.sp)
                Spacer(Modifier.height(2.dp))
                Text(pt.basis, fontSize = 9.sp, color = InkMuted, lineHeight = 12.sp)
                Spacer(Modifier.height(9.dp))
            }
            Text("量化为流派模型（《子平真诠》《穷通宝鉴》等），传统术数娱乐参考。",
                fontSize = 9.sp, color = InkMuted, lineHeight = 12.sp)
        }
        Spacer(Modifier.height(14.dp))
    }
    DestinyLines(DestinySummary.ofBaZi(b, age).map { Triple(it.title, it.text, it.basis) })
    Spacer(Modifier.height(14.dp))
    // ★综总结论 + 近七天流日运势
    val ysForSummary = runCatching { BaZiYongShen.judge(b) }.getOrNull()
    if (ysForSummary != null) {
        DestinyLines(DestinyConclusion.ofBaZi(b, ysForSummary, age).map { Triple(it.title, it.text, it.basis) }, title = "八字 · 综合总结")
        Spacer(Modifier.height(14.dp))
    }
    SevenDayPanel(DestinyConclusion.sevenDays(b), b)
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
    val solarTime = TrueSolarTime.correct(sy, sm, sd, p.birthMinute, p.birthCity)
    val effectiveHour = if (solarTime.corrected) solarTime.solarHourIdx else p.birthHour
    val baziYear = BaZiEngine.cast(sy, sm, sd, effectiveHour, p.gender)
    val yearStem = baziYear.year.stem
    val lunarText = formatLunarBirthday("%04d-%02d-%02d".format(lunar.year, lunar.month, lunar.day))
    val c = ZiWeiEngine.cast(yearStem, lunar.month, lunar.day, effectiveHour, lunarText)
    val age = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) - sy
    // ★完整星曜：辅星杂曜 + 四组十二神（按《全书》安星诀，已用公开口诀逐项验证）
    val full = runCatching {
        ZiWeiFullStars.cast(c, yearStem, baziYear.year.branch, lunar.month, lunar.day, effectiveHour, p.gender)
    }.getOrNull()
    val hua = ZiWeiEngine.siHua(c.yearStem)

    Column(Modifier.fillMaxWidth().glassPanel(corner = Radii.CARD).padding(16.dp)) {
        Text("命盘（${c.ju.name}）", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(4.dp))
        Text("命宫 ${c.mingBranch} · 身宫 ${c.shenBranch} · 命主${full?.mingZhu ?: "—"} · 身主${full?.shenZhu ?: "—"}",
            fontSize = 11.sp, color = InkMuted)
        Spacer(Modifier.height(3.dp))
        Text(TrueSolarTime.describe(solarTime, p.birthCity), fontSize = 10.sp,
            color = if (solarTime.corrected) AccentIndigo else InkMuted, lineHeight = 13.sp)
        Spacer(Modifier.height(12.dp))
        // 十二宫格（3列×4行，子..亥顺序）；主星/辅星杂曜/十二神分层显示
        for (row in 0..3) {
            Row(Modifier.fillMaxWidth()) {
                for (col in 0..2) {
                    val palace = c.palaces[row * 3 + col]
                    val minor = full?.stars?.get(palace.branch).orEmpty()
                    Column(Modifier.weight(1f).heightIn(min = 96.dp).padding(3.dp)
                        .clip(RoundedCornerShape(Radii.INPUT.dp)).glassPanel(corner = Radii.INPUT)
                        .padding(horizontal = 5.dp, vertical = 6.dp)) {
                        Text("${palace.branch}·${palace.name}", fontSize = 9.sp, color = InkMuted, maxLines = 1)
                        Spacer(Modifier.height(3.dp))
                        // 主星（蓝）
                        palace.stars.forEach { star ->
                            val h = hua[star]
                            Text(star + if (h != null) " $h" else "", fontSize = 10.sp,
                                fontWeight = FontWeight.Bold, color = AccentIndigo,
                                lineHeight = 12.sp, maxLines = 1)
                        }
                        // 辅星杂曜（灰，逗号连排可换行）
                        if (minor.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            Text(minor.joinToString(" "), fontSize = 8.sp, color = InkSecondary,
                                lineHeight = 10.sp)
                        }
                        // 十二神（浅灰，四组缩写）
                        if (full != null) {
                            Spacer(Modifier.height(2.dp))
                            val gods = listOf(
                                full.changSheng[palace.branch], full.boShi[palace.branch],
                                full.jiangQian[palace.branch], full.suiQian[palace.branch]
                            ).joinToString("/")
                            Text(gods, fontSize = 7.sp, color = InkMuted, lineHeight = 9.sp, maxLines = 2)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("四化：${hua.entries.joinToString("、") { "${it.key}${it.value}" }}", fontSize = 11.sp, color = InkSecondary)
        Spacer(Modifier.height(4.dp))
        Text("含十四主星 + 辅星杂曜 + 长生/博士/将前/岁前四组十二神（依《紫微斗数全书》安星诀）",
            fontSize = 9.sp, color = InkMuted, lineHeight = 12.sp)
    }
    Spacer(Modifier.height(14.dp))
    DestinyLines(DestinySummary.ofZiWei(c, p.gender, age).map { Triple(it.title, it.text, it.basis) })
    Spacer(Modifier.height(14.dp))
    DestinyLines(DestinyConclusion.ofZiWei(c, p.gender, age).map { Triple(it.title, it.text, it.basis) },
        title = "紫微 · 综合总结")
}

@Composable
private fun SevenDayPanel(days: List<DestinyConclusion.Day>, b: BaZiEngine.BaZi) {
    Column(Modifier.fillMaxWidth().glassPanel(corner = Radii.CARD).padding(16.dp)) {
        Text("近七天运势（流日干支）", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(3.dp))
        Text("以你的日主「${b.day.stem}」看每日干支十神与日支生克，只给倾向、不预测事件。",
            fontSize = 10.sp, color = InkMuted, lineHeight = 13.sp)
        Spacer(Modifier.height(10.dp))
        days.forEach { d ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(d.date + "\n" + d.weekday, fontSize = 10.sp, color = InkMuted,
                    lineHeight = 13.sp, modifier = Modifier.width(44.dp))
                Column(Modifier.weight(1f)) {
                    Text("${d.ganzhi} · ${d.level}", fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        color = when (d.level) { "顺" -> AccentIndigo; "紧" -> Color(0xFFDC2626); else -> InkSecondary })
                    Text(d.text, fontSize = 10.sp, color = InkSecondary, lineHeight = 14.sp)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text("【依据】流日按日干支十神与地支五行生克推演；传统文化娱乐参考。",
            fontSize = 9.sp, color = InkMuted, lineHeight = 12.sp)
    }
}

@Composable
private fun DestinyLines(lines: List<Triple<String, String, String>>, title: String = "运势解读") {
    Column(Modifier.fillMaxWidth().glassPanel(corner = Radii.CARD).padding(16.dp)) {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(10.dp))
        lines.forEach { (heading, body, basis) ->
            Text(heading, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AccentIndigo)
            Spacer(Modifier.height(5.dp))
            Text(body, fontSize = 13.sp, color = InkSecondary, lineHeight = 20.sp)
            if (basis.isNotBlank()) {
                Spacer(Modifier.height(5.dp))
                Text(basis, fontSize = 10.sp, color = InkMuted, lineHeight = 14.sp)
            }
            Spacer(Modifier.height(14.dp))
        }
        Text("传统术数娱乐参考，不构成决策依据。", fontSize = 10.sp, color = InkMuted)
    }
}
