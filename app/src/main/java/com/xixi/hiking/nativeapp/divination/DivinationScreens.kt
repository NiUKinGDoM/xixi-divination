package com.xixi.hiking.nativeapp.divination

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xixi.hiking.nativeapp.ui.GlassButton
import com.xixi.hiking.nativeapp.ui.GlassConfirm
import com.xixi.hiking.nativeapp.ui.settings.SettingsGroup
import com.xixi.hiking.nativeapp.ui.settings.SettingsItem
import com.xixi.hiking.nativeapp.ui.settings.GlassSwitch
import com.xixi.hiking.nativeapp.ui.GlassOverlay
import com.xixi.hiking.nativeapp.ui.DialogTitle
import com.xixi.hiking.nativeapp.ui.GlassSegmented
import com.xixi.hiking.nativeapp.ui.GlassTextField
import com.xixi.hiking.nativeapp.ui.LocalOverlayClose
import com.xixi.hiking.nativeapp.ui.glassPanel
import com.xixi.hiking.nativeapp.ui.safeClickable
import com.xixi.hiking.nativeapp.ui.liquid.liquidGlassChip
import com.xixi.hiking.nativeapp.ui.liquid.liquidGlassSurface
import com.xixi.hiking.nativeapp.ui.theme.AccentIndigo
import com.xixi.hiking.nativeapp.ui.theme.Ink
import com.xixi.hiking.nativeapp.ui.theme.InkMuted
import com.xixi.hiking.nativeapp.ui.theme.InkSecondary
import com.xixi.hiking.nativeapp.ui.theme.LocalIsDark
import com.xixi.hiking.nativeapp.ui.theme.Palette
import com.xixi.hiking.nativeapp.ui.theme.Radii
import com.xixi.hiking.nativeapp.ui.theme.Type
import java.util.Calendar

/** 农历生日格式化："1990-05-20" → "1990年五月初五" */
fun formatLunarBirthday(raw: String): String {
    val p = raw.split("-")
    val y = p.getOrNull(0) ?: return raw
    val m = p.getOrNull(1)?.toIntOrNull() ?: return raw
    val d = p.getOrNull(2)?.toIntOrNull() ?: return raw
    val months = listOf("正", "二", "三", "四", "五", "六", "七", "八", "九", "十", "冬", "腊")
    val days = listOf("初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
        "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
        "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十")
    return if (m in 1..12 && d in 1..30) "${y}年${months[m - 1]}月${days[d - 1]}" else raw
}

/**
 * 设置页档案条目的描述，格式固定为「性别 · 生日 · 时辰 · 城市」。
 * 四段各自算好，用同一个分隔符拼起来；城市没填就整段省略，不显示"未填城市"。
 *
 * 2026-12-19 修复：原来写在 UI 里，用 `+ if…else + if…else` 串起来，
 * Kotlin 会把后半个 `if` 算进前一个 else 分支，导致时辰/城市丢失。
 * 现在每段独立算、统一 join，下面 3 个测试锁住。
 */
fun formatProfileDesc(p: DivProfile): String {
    // 生日：公历显示「公历日期（农历）」，农历旧档案提示要重选
    val birthday = if (p.birthday.isBlank()) "未填生日"
        else if (p.birthdayIsSolar) {
            val bp = p.birthday.split("-")
            val lunar = runCatching {
                val l = LunarCalendar.fromSolar(bp[0].toInt(), bp[1].toInt(), bp[2].toInt(), 12)
                formatLunarBirthday("%04d-%02d-%02d".format(l.year, l.month, l.day))
            }.getOrDefault(p.birthday)
            "${p.birthday}（农历$lunar）"
        } else "农历${formatLunarBirthday(p.birthday)}（旧，重选公历）"

    // 时辰：没填也写出来，排盘前得知道要补
    val hour = if (p.birthHour >= 0) "${p.hourName}时" else "未填时辰"

    // 城市：钟点和城市都填了才算有效，否则省略
    val parts = mutableListOf(p.gender, birthday, hour)
    if (p.birthCity.isNotBlank() && p.birthMinute >= 0) parts += p.birthCity
    return parts.joinToString(" · ")
}

/** 页面路由：一个东西一个页面 */
sealed class DivPage {
    object Home : DivPage()
    object Cast : DivPage()                       // 小六壬·起卦页
    data class Result(val r: LiuRenResult, val who: String, val question: String = "") : DivPage()  // 小六壬·结果页
    object LiuYao : DivPage()
    data class LiuYaoResultPage(
        val r: com.xixi.hiking.nativeapp.divination.LiuYaoResult,
        val question: String = ""
    ) : DivPage()  // 六爻·结果页
    object Settings : DivPage()
    object Records : DivPage()                   // 卦例存档
    object Destiny : DivPage()                   // 八字紫微运势
    object HePan : DivPage()                     // 档案合盘
}

/** 根：页面栈 + 转场动画。themeMode 由 MainActivity 持有，设置页可改。 */
@Composable
fun DivinationApp(
    themeMode: String,
    onThemeChange: (String) -> Unit,
    onCheckUpdate: () -> Unit = {}
) {
    var page by remember { mutableStateOf<DivPage>(DivPage.Home) }
    // ★页面转场方向：前进=true（新页从右进），返回=false（新页从左进）——否则侧拉返回像反的
    var forward by remember { mutableStateOf(true) }
    fun go(next: DivPage) { forward = true; page = next }
    fun back(next: DivPage) { forward = false; page = next }
    val ctx = LocalContext.current
    val lastBackAt = remember { mutableLongStateOf(0L) }

    // ★侧拉/系统返回键：非首页退回上一页；首页双击退出（照抄原生版逻辑）
    // 弹窗打开时禁用（GlassOverlay 自己有 BackHandler 关弹窗）
    val overlayCount = com.xixi.hiking.nativeapp.ui.OverlayOpen.count.intValue
    BackHandler(enabled = overlayCount == 0) {
        // 按页面栈逐级回退：结果页 → 起卦页 → 首页（其他页直接回首页）
        when (page) {
            is DivPage.Result -> back(DivPage.Cast)
            is DivPage.LiuYaoResultPage -> back(DivPage.LiuYao)   // 六爻结果 → 起卦页
            DivPage.Records -> back(DivPage.Home)                // 卦例存档 → 首页
            DivPage.Destiny -> back(DivPage.Home)               // 八字紫微 → 首页
            DivPage.HePan -> back(DivPage.Home)                 // 合盘 → 首页
            DivPage.Home -> {
                val now = System.currentTimeMillis()
                if (now - lastBackAt.longValue < 2000L) {
                    (ctx as? android.app.Activity)?.finish()
                } else {
                    lastBackAt.longValue = now
                    com.xixi.hiking.nativeapp.ui.AppToast.show("再按一次退出", "info")
                }
            }
            else -> back(DivPage.Home)
        }
    }

    AnimatedContent(
        targetState = page,
        transitionSpec = {
            // ★按导航方向决定滑动：前进=新页从右进、旧页往左出；返回=新页从左进、旧页往右出
            val enter = if (forward) slideInHorizontally { w -> (w * 0.14f).toInt() }
                        else slideInHorizontally { w -> -(w * 0.14f).toInt() }
            val exit = if (forward) slideOutHorizontally { w -> -(w * 0.10f).toInt() }
                       else slideOutHorizontally { w -> (w * 0.10f).toInt() }
            (enter + fadeIn(tween(240))) togetherWith (exit + fadeOut(tween(180)))
        },
        label = "divPage"
    ) { target ->
        when (target) {
            DivPage.Home -> HomeScreen(
                onSmallLiuRen = { go(DivPage.Cast) },
                onLiuYao = { go(DivPage.LiuYao) },
                onRecords = { go(DivPage.Records) },
                onDestiny = { go(DivPage.Destiny) },
                onHePan = { go(DivPage.HePan) },
                onSettings = { go(DivPage.Settings) }
            )
            DivPage.Cast -> CastScreen(
                onBack = { back(DivPage.Home) },
                onResult = { r, who, q -> go(DivPage.Result(r, who, q)) }
            )
            is DivPage.Result -> ResultScreen(
                r = target.r, who = target.who, question = target.question,
                onBack = { back(DivPage.Cast) },   // ★结果页返回键也退回起卦页（与侧拉一致）
                onAgain = { go(DivPage.Cast) }
            )
            DivPage.LiuYao -> LiuYaoScreen(
                onBack = { back(DivPage.Home) },
                onResult = { r, q -> go(DivPage.LiuYaoResultPage(r, q)) }
            )
            is DivPage.LiuYaoResultPage -> LiuYaoResultScreen(
                r = target.r, question = target.question,
                onBack = { back(DivPage.LiuYao) },
                onAgain = { go(DivPage.LiuYao) }
            )
            DivPage.Records -> DivRecordsScreen(onBack = { back(DivPage.Home) })
            DivPage.Destiny -> DestinyScreen(onBack = { back(DivPage.Home) })
            DivPage.HePan -> HePanScreen(onBack = { back(DivPage.Home) })
            DivPage.Settings -> SettingsScreen(
                themeMode = themeMode, onThemeChange = onThemeChange,
                onCheckUpdate = onCheckUpdate,
                onBack = { back(DivPage.Home) }
            )
        }
    }
}

// ═══ 通用 ═══
@Composable
private fun PageHeader(
    title: String, subtitle: String, onBack: () -> Unit,
    actionLabel: String? = null, onAction: (() -> Unit)? = null
) {
    Column {
        // ★返回键：圆形玻璃按钮 + 实心箭头图标，符合 Liquid 设计语言
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(Radii.BUTTON.dp))
                .liquidGlassChip(corner = Radii.BUTTON)
                .safeClickable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.ArrowBack, "返回", tint = Ink, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(12.dp))
        // ★标题行：标题左、可选动作按钮（如「总结」）右
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontSize = Type.TITLE, fontWeight = FontWeight.Bold,
                color = Ink, modifier = Modifier.weight(1f))
            if (actionLabel != null && onAction != null) {
                Box(Modifier.clip(RoundedCornerShape(Radii.PILL.dp)).liquidGlassChip(corner = Radii.PILL)
                    .safeClickable(onClick = onAction).padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Text(actionLabel, fontSize = Type.TINY, fontWeight = FontWeight.Bold, color = AccentIndigo)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(subtitle, fontSize = Type.CAPTION, color = InkSecondary)
    }
}

@Composable
private fun PageScaffold(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp).padding(top = 92.dp, bottom = 40.dp),
        content = content
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, fontSize = Type.H3, fontWeight = FontWeight.Bold, color = Ink)
}

// ═══ 首页 ═══
@Composable
private fun HomeScreen(
    onSmallLiuRen: () -> Unit, onLiuYao: () -> Unit,
    onRecords: () -> Unit, onDestiny: () -> Unit, onHePan: () -> Unit,
    onSettings: () -> Unit
) {
    val ctx = LocalContext.current
    var profile by remember { mutableStateOf(ProfileStore.current(ctx)) }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp).padding(top = 92.dp, bottom = 40.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text("XiXiの六壬阁", fontSize = Type.TITLE, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.height(4.dp))
                Text("想测哪个，就点哪个", fontSize = Type.CAPTION, color = InkSecondary)
            }
            Box(
                modifier = Modifier.clip(RoundedCornerShape(Radii.PILL.dp))
                    .liquidGlassChip(corner = Radii.PILL)
                    .safeClickable(onClick = onSettings).padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Person, null, tint = InkSecondary, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(profile.nickname.ifBlank { "我" }, fontSize = Type.TINY, color = Ink)
                }
            }
        }
        Spacer(Modifier.height(28.dp))
        EntryCard(Icons.Filled.AutoStories, "小六壬", "马前课 · 月日时三宫落位，一卦速断",
            if (LocalIsDark.current) Color(0xFF93C5FD) else Color(0xFF2563EB), onSmallLiuRen)
        Spacer(Modifier.height(16.dp))
        EntryCard(Icons.Filled.Casino, "六爻", "摇铜钱 / 时间起卦 · 纳甲排盘",
            if (LocalIsDark.current) Color(0xFFA5B4FC) else Color(0xFF4F46E5), onLiuYao)
        Spacer(Modifier.height(16.dp))
        EntryCard(Icons.Filled.Public, "八字 · 紫微运势", "完整命盘 · 喜用神 · 真太阳时 · 近七天运势",
            if (LocalIsDark.current) Color(0xFFC4B5FD) else Color(0xFF7C3AED), onDestiny)
        Spacer(Modifier.height(16.dp))
        EntryCard(Icons.Filled.Favorite, "档案合盘", "两人八字合婚 + 紫微宫位互参",
            if (LocalIsDark.current) Color(0xFFFDA4AF) else Color(0xFFE11D48), onHePan)
        Spacer(Modifier.height(16.dp))
        EntryCard(Icons.Filled.HistoryEdu, "卦例存档", "保存的卦例 · 应验标记 · 仅存本机",
            if (LocalIsDark.current) Color(0xFFFCD34D) else Color(0xFFB45309), onRecords)
        Spacer(Modifier.height(16.dp))
        EntryCard(Icons.Filled.Settings, "设置", "用户档案 · 深浅色 · 更新日志",
            if (LocalIsDark.current) Color(0xFF9CA3AF) else Color(0xFF64748B), onSettings)
        Spacer(Modifier.height(24.dp))
        Text("占卜为传统文化娱乐参考，不构成任何决策依据。",
            fontSize = Type.TINY, color = InkMuted, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun EntryCard(icon: ImageVector, title: String, subtitle: String, tint: Color, onClick: () -> Unit) {
    val dark = LocalIsDark.current
    Column(
        modifier = Modifier.fillMaxWidth()
            .glassPanel(corner = Radii.CARD)
            .safeClickable(onClick = onClick).padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(Radii.SUB.dp))
                .background(tint.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = Type.H2, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, fontSize = Type.CAPTION, color = InkSecondary)
            }
        }
    }
}

// ═══ 起卦页 ═══
@Composable
private fun CastScreen(onBack: () -> Unit, onResult: (LiuRenResult, String, String) -> Unit) {
    val dark = LocalIsDark.current
    val ctx = LocalContext.current
    val who = remember { ProfileStore.current(ctx).nickname.ifBlank { "我" } }
    val nowLunar = remember { LunarCalendar.fromCalendar(Calendar.getInstance()) }
    var month by remember { mutableStateOf(nowLunar.month) }
    var day by remember { mutableStateOf(nowLunar.day) }
    var shichen by remember { mutableStateOf(nowLunar.hourIndex) }
    var question by remember { mutableStateOf("") }   // ★问事类型（固定选项）

    fun doCast() {
        val solar = with(Calendar.getInstance()) {
            "${get(Calendar.YEAR)}-${get(Calendar.MONTH) + 1}-${get(Calendar.DAY_OF_MONTH)}"
        }
        onResult(LiuRenEngine.cast(month, day, shichen, solar), who, question)
    }

    PageScaffold {
        PageHeader("小六壬 · 起卦", "问卦人：$who · 月起大安，日顺数，时落宫", onBack)
        Spacer(Modifier.height(18.dp))
        // ★问事类型固定选项（与六爻一致；断语本身分问事，这里主要用于卦例存档标注）
        QuestionPickerCompact(selected = question, onSelect = { question = it })
        Spacer(Modifier.height(16.dp))
        Column(
            modifier = Modifier.fillMaxWidth()
                .glassPanel(corner = Radii.CARD).padding(16.dp)
        ) {
            // ★「现在」按钮放在日期区右上角，与起卦按钮分开
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("起卦时间", fontSize = Type.LABEL, fontWeight = FontWeight.Bold,
                    color = Ink, modifier = Modifier.weight(1f))
                Box(Modifier.clip(RoundedCornerShape(Radii.PILL.dp)).liquidGlassChip(corner = Radii.PILL)
                    .safeClickable {
                        val l = LunarCalendar.fromCalendar(Calendar.getInstance())
                        month = l.month; day = l.day; shichen = l.hourIndex
                    }.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Refresh, null, tint = AccentIndigo, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("现在", fontSize = Type.TINY, fontWeight = FontWeight.Bold, color = AccentIndigo)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            PickerRow("农历月", "$month 月", { month = if (month <= 1) 12 else month - 1 }, { month = if (month >= 12) 1 else month + 1 })
            Spacer(Modifier.height(10.dp))
            PickerRow("农历日", "$day 日", { day = if (day <= 1) 30 else day - 1 }, { day = if (day >= 30) 1 else day + 1 })
            Spacer(Modifier.height(10.dp))
            PickerRow("时辰", LiuRenData.shichenNames[shichen] + "时", { shichen = (shichen + 11) % 12 }, { shichen = (shichen + 1) % 12 })
        }
        Spacer(Modifier.height(18.dp))
        Box(Modifier.fillMaxWidth()) { GlassButton("起 卦", onClick = { doCast() }, primary = true) }
        Spacer(Modifier.height(10.dp))
        Text("起卦后跳转到结果页", fontSize = Type.TINY, color = InkMuted,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun PickerRow(label: String, value: String, onPrev: () -> Unit, onNext: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = Type.LABEL, color = InkSecondary, modifier = Modifier.width(56.dp))
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(Radii.INPUT.dp)).liquidGlassChip(corner = Radii.INPUT)
            .safeClickable(onClick = onPrev), contentAlignment = Alignment.Center) {
            Text("−", fontSize = 20.sp, color = Ink)
        }
        Spacer(Modifier.width(12.dp))
        Text(value, fontSize = Type.H2, fontWeight = FontWeight.Bold, color = Ink,
            modifier = Modifier.width(64.dp), textAlign = TextAlign.Center)
        Spacer(Modifier.width(12.dp))
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(Radii.INPUT.dp)).liquidGlassChip(corner = Radii.INPUT)
            .safeClickable(onClick = onNext), contentAlignment = Alignment.Center) {
            Text("＋", fontSize = 18.sp, color = Ink)
        }
    }
}

// ═══ 六爻结果页：与小六壬结果页同骨架（PageScaffold + PageHeader）═══
@Composable
private fun LiuYaoResultScreen(
    r: com.xixi.hiking.nativeapp.divination.LiuYaoResult,
    question: String = "",
    onBack: () -> Unit,
    onAgain: () -> Unit
) {
    val ctx = LocalContext.current
    var saved by remember { mutableStateOf(false) }
    var showSummary by remember { mutableStateOf(false) }
    val dark = LocalIsDark.current
    val fc = when (r.fortune) {
        Fortune.GOOD -> if (dark) Palette.successOnDark else Palette.success
        Fortune.BAD -> if (dark) Palette.dangerOnDark else Palette.danger
        Fortune.NEUTRAL -> if (dark) Color(0xFFFCD34D) else Palette.warnDeep
    }
    // ★与小六壬结果页同款翻牌动画
    val flip = remember { Animatable(0.80f) }
    LaunchedEffect(Unit) { flip.animateTo(1f, animationSpec = tween(420)) }

    PageScaffold {
        PageHeader("排盘结果", "${r.method} · ${r.lunarText}", onBack,
            actionLabel = "总结", onAction = { showSummary = true })
        Spacer(Modifier.height(18.dp))

        // 主卦卡（翻牌动画 + 40sp 大字卦名 + 吉凶胶囊）—— 与小六壬结果页一致
        Column(
            modifier = Modifier.fillMaxWidth()
                .glassPanel(corner = Radii.CARD).padding(20.dp)
                .graphicsLayer {
                    scaleX = flip.value; scaleY = flip.value
                    rotationX = (1f - flip.value) * 24f
                }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(r.benName, fontSize = 40.sp, fontWeight = FontWeight.Black, color = fc)
                Spacer(Modifier.width(12.dp))
                Box(Modifier.clip(RoundedCornerShape(Radii.PILL.dp))
                    .background(fc.copy(alpha = 0.16f)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                    Text(r.fortune.label, fontSize = Type.LABEL, fontWeight = FontWeight.Bold, color = fc)
                }
            }
            Spacer(Modifier.height(6.dp))
            // ★去掉与红底胶囊重复的「变卦 XXX」文字行，只保留红底标注
            // ★变卦醒目标注（从排盘表底部移到结果行下面）
            if (r.yaos.any { it.moving }) {
                Spacer(Modifier.height(8.dp))
                Box(Modifier.clip(RoundedCornerShape(Radii.PILL.dp))
                    .background(Color(0xFFDC2626).copy(alpha = 0.10f))
                    .padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Text("变卦·${r.bianName}　${r.bianUpper}上${r.bianLower}下 · ${r.palace}宫",
                        fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("世爻 ${r.shi} · 应爻 ${r.ying} · ${r.dayStem}${r.dayBranch}日",
                fontSize = Type.TINY, color = InkMuted)
            if (question.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Box(Modifier.clip(RoundedCornerShape(Radii.PILL.dp))
                    .background(AccentIndigo.copy(alpha = 0.14f)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                    Text("所问：$question", fontSize = Type.TINY, fontWeight = FontWeight.Bold, color = AccentIndigo)
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        LiuYaoResultView(r, question)

        Spacer(Modifier.height(14.dp))
        // ★保存卦例 + 再起一卦（对齐小六壬结果页的操作区）
        Row(Modifier.fillMaxWidth()) {
            Box(Modifier.weight(1f)) {
                GlassButton(if (saved) "已保存 ✓" else "保存卦例", primary = !saved,
                    enabled = !saved, onClick = {
                        val detail = buildString {
                            append("${r.method} · ${r.lunarText} · ${r.dayStem}${r.dayBranch}日（月建${r.monthBranch}）\n")
                            append("本卦 ${r.benName} → 变卦 ${r.bianName} · ${r.palace}宫 · 世${r.shi}应${r.ying}\n")
                            r.yaos.forEachIndexed { i, y ->
                                append("${listOf("初","二","三","四","五","上")[i]}爻 ${y.liuShen} ${y.liuQin}${y.branch} " +
                                    "${if (y.yang) "阳" else "阴"}${if (y.moving) "动化${y.bianLiuQin}${y.bianBranch}" else ""} " +
                                    "${if (y.isShi) "世" else if (y.isYing) "应" else ""}\n")
                            }
                            append("\n【整体分析】\n")
                            overallAnalysis(r, question).forEach { append("· $it\n") }
                        }
                        DivRecordStore.add(ctx, DivRecord(
                            id = DivRecordStore.newId(), module = "六爻",
                            question = question.ifBlank { "未分类" }, date = r.lunarText,
                            summary = "${r.benName} → ${r.bianName} · ${r.fortune.label}",
                            detail = detail, verdict = "待验证", createdAt = System.currentTimeMillis()
                        ))
                        saved = true
                    })
            }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) { GlassButton("再起一卦", onClick = onAgain) }
        }
    }
    if (showSummary) {
        SummaryDialog(com.xixi.hiking.nativeapp.divination.DivSummary.ofLiuYao(r, question),
            onDismiss = { showSummary = false })
    }
}

// ═══ 结果页：翻牌动画 + 结构化文案 ═══
@Composable
private fun ResultScreen(r: LiuRenResult, who: String, question: String = "", onBack: () -> Unit, onAgain: () -> Unit) {
    val ctx = LocalContext.current
    var showSummary by remember { mutableStateOf(false) }
    val dark = LocalIsDark.current
    val fc = when (r.result.fortune) {
        Fortune.GOOD -> if (dark) Palette.successOnDark else Palette.success
        Fortune.BAD -> if (dark) Palette.dangerOnDark else Palette.danger
        Fortune.NEUTRAL -> if (dark) Color(0xFFFCD34D) else Palette.warnDeep
    }
    val flip = remember { Animatable(0.80f) }
    LaunchedEffect(Unit) { flip.animateTo(1f, animationSpec = tween(420)) }

    PageScaffold {
        PageHeader("起卦结果", "问卦人：$who · 农历${r.lunarMonth}月${r.lunarDay}日 ${r.shichenName}时", onBack,
            actionLabel = "总结", onAction = { showSummary = true })
        Spacer(Modifier.height(18.dp))

        // 主卦卡（带翻牌动画）
        Column(
            modifier = Modifier.fillMaxWidth()
                .glassPanel(corner = Radii.CARD).padding(20.dp)
                .graphicsLayer {
                    scaleX = flip.value; scaleY = flip.value
                    rotationX = (1f - flip.value) * 24f
                }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(r.result.name, fontSize = 40.sp, fontWeight = FontWeight.Black, color = fc)
                Spacer(Modifier.width(12.dp))
                Box(Modifier.clip(RoundedCornerShape(Radii.PILL.dp))
                    .background(fc.copy(alpha = 0.16f)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                    Text(r.result.fortune.label, fontSize = Type.LABEL, fontWeight = FontWeight.Bold, color = fc)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("${r.result.element} · ${r.result.direction} · ${r.result.god}", fontSize = Type.CAPTION, color = InkSecondary)
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically) {
                PalaceChip("月宫", r.monthPalaceName)
                Text("›", fontSize = 22.sp, color = InkMuted)
                PalaceChip("日宫", r.dayPalaceName)
                Text("›", fontSize = 22.sp, color = InkMuted)
                PalaceChip("时宫", r.hourPalaceName, highlight = true)
            }
            Spacer(Modifier.height(10.dp))
            Text("时宫为主，月日为辅", fontSize = Type.TINY, color = InkMuted, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth())
            if (question.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Box(Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(Radii.PILL.dp))
                    .background(AccentIndigo.copy(alpha = 0.14f)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                    Text("所问：$question", fontSize = Type.TINY, fontWeight = FontWeight.Bold, color = AccentIndigo)
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        TextCard("断语 · 原文", r.result.verse)
        Spacer(Modifier.height(10.dp))
        TextCard("白话 · 总论", r.result.plain)

        Spacer(Modifier.height(14.dp))
        YijiCard(yi = r.result.yi, ji = r.result.ji)

        Spacer(Modifier.height(10.dp))
        TextCard("应期", r.result.timing)
        Spacer(Modifier.height(10.dp))
        TextCard("类象", r.result.image)

        Spacer(Modifier.height(14.dp))
        // 分问事：合并成一张卡，每条带彩色圆点，不再一条一个卡刷屏
        Column(Modifier.fillMaxWidth().glassPanel(corner = Radii.CARD).padding(16.dp)) {
            Text("分问事", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.height(10.dp))
            r.result.matters.forEach { m ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Box(Modifier.size(6.dp).clip(RoundedCornerShape(3.dp))
                        .background(AccentIndigo.copy(alpha = 0.7f))
                        .align(Alignment.Top))
                    Spacer(Modifier.width(10.dp))
                    Text(m, fontSize = 13.sp, color = InkSecondary, lineHeight = 19.sp,
                        modifier = Modifier.weight(1f))
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        // ★保存卦例（小六壬也存，与六爻同一存档）
        var saved by remember { mutableStateOf(false) }
        Box(Modifier.fillMaxWidth()) {
            GlassButton(if (saved) "已保存 ✓" else "保存卦例", primary = !saved, enabled = !saved, onClick = {
                val detail = buildString {
                    append("农历${r.lunarMonth}月${r.lunarDay}日 ${r.shichenName}时 · 问卦人：$who\n")
                    append("月宫 ${r.monthPalaceName} → 日宫 ${r.dayPalaceName} → 时宫 ${r.hourPalaceName}\n")
                    append("落宫【${r.result.name}】${r.result.fortune.label}\n")
                    append("原文：${r.result.verse}\n白话：${r.result.plain}\n")
                    append("宜：${r.result.yi}\n忌：${r.result.ji}\n")
                    append("应期：${r.result.timing}\n类象：${r.result.image}\n")
                    r.result.matters.forEach { append("$it\n") }
                }
                DivRecordStore.add(ctx, DivRecord(
                    id = DivRecordStore.newId(), module = "小六壬",
                    question = question.ifBlank { "未分类" }, date = "农历${r.lunarMonth}月${r.lunarDay}日 ${r.shichenName}时",
                    summary = "${r.result.name} · ${r.result.fortune.label}",
                    detail = detail, verdict = "待验证", createdAt = System.currentTimeMillis()
                ))
                saved = true
            })
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth()) { GlassButton("再起一卦", onClick = onAgain, primary = true) }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth()) { GlassButton("返回首页", onClick = onBack) }
    }
    if (showSummary) {
        SummaryDialog(com.xixi.hiking.nativeapp.divination.DivSummary.ofLiuRen(r, question),
            onDismiss = { showSummary = false })
    }
}

@Composable
private fun TextCard(title: String? = null, text: String) {
    val dark = LocalIsDark.current
    Column(
        modifier = Modifier.fillMaxWidth()
            .glassPanel(corner = Radii.SUB).padding(16.dp)
    ) {
        if (title != null) {
            Text(title, fontSize = Type.LABEL, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.height(8.dp))
        }
        Text(text, fontSize = Type.BODY, color = InkSecondary, lineHeight = 22.sp)
    }
}

@Composable
private fun YijiCard(yi: String, ji: String) {
    val dark = LocalIsDark.current
    val yiColor = if (dark) Palette.successOnDark else Palette.success
    val jiColor = if (dark) Palette.dangerOnDark else Palette.danger
    Column(
        modifier = Modifier.fillMaxWidth()
            .glassPanel(corner = Radii.SUB).padding(16.dp)
    ) {
        Row {
            Text("宜", fontSize = Type.LABEL, fontWeight = FontWeight.Bold, color = yiColor,
                modifier = Modifier.width(34.dp))
            Text(yi, fontSize = Type.BODY, color = Ink, modifier = Modifier.weight(1f), lineHeight = 22.sp)
        }
        Spacer(Modifier.height(10.dp))
        Row {
            Text("忌", fontSize = Type.LABEL, fontWeight = FontWeight.Bold, color = jiColor,
                modifier = Modifier.width(34.dp))
            Text(ji, fontSize = Type.BODY, color = Ink, modifier = Modifier.weight(1f), lineHeight = 22.sp)
        }
    }
}

@Composable
private fun PalaceChip(label: String, name: String, highlight: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = Type.TINY, color = InkMuted)
        Spacer(Modifier.height(4.dp))
        Box(Modifier.clip(RoundedCornerShape(Radii.INPUT.dp))
            .liquidGlassChip(corner = Radii.INPUT, strong = highlight)
            .padding(horizontal = 14.dp, vertical = 8.dp)) {
            Text(name, fontSize = Type.BODY, fontWeight = FontWeight.SemiBold, color = Ink)
        }
    }
}

// ═══ 设置页：完全复用原生版 SettingsGroup / SettingsItem / GlassSwitch ═══
@Composable
private fun SettingsScreen(
    themeMode: String, onThemeChange: (String) -> Unit,
    onCheckUpdate: () -> Unit, onBack: () -> Unit
) {
    val ctx = LocalContext.current
    val dark = LocalIsDark.current
    var profiles by remember { mutableStateOf(ProfileStore.load(ctx)) }
    var currentId by remember { mutableStateOf(ProfileStore.currentId(ctx)) }
    var editing by remember { mutableStateOf<DivProfile?>(null) }
    var confirmingDelete by remember { mutableStateOf<DivProfile?>(null) }
    var showChangelog by remember { mutableStateOf(false) }
    var showMethodInfo by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var showDisclaimer by remember { mutableStateOf(false) }
    var showSupport by remember { mutableStateOf(false) }

    fun persist(list: List<DivProfile>) {
        profiles = list
        ProfileStore.save(ctx, list)
    }

    // 主题两颗开关（照抄原生 AppearanceSection）
    val followSystem = themeMode == "auto"
    val darkOn = if (followSystem) dark else themeMode == "dark"

    PageScaffold {
        PageHeader("设置", "用户档案与外观", onBack)
        Spacer(Modifier.height(16.dp))

        // ★用户档案放最上面（用户要求：先管人，再管外观）
        SettingsGroup(title = "用户档案", icon = Icons.Filled.Person) {
            Text("档案生辰供八字/紫微排盘与合盘使用；小六壬、六爻按问事当时起卦，与生辰无关。",
                fontSize = Type.TINY, color = InkMuted, lineHeight = 18.sp)
            Spacer(Modifier.height(8.dp))
            profiles.forEach { p ->
                SettingsItem(
                    icon = Icons.Filled.Person,
                    title = p.nickname.ifBlank { "（未命名）" },
                    desc = formatProfileDesc(p),
                    titleSuffix = if (p.id == currentId) "当前" else null,
                    topGap = 8,
                    onClick = { currentId = p.id; ProfileStore.setCurrent(ctx, p.id) },
                    trailing = {
                        Text("编辑", fontSize = Type.CAPTION, color = AccentIndigo,
                            modifier = Modifier.safeClickable(onClick = { editing = p })
                                .padding(horizontal = 6.dp, vertical = 6.dp))
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth()) {
                GlassButton("添加用户", onClick = {
                    editing = DivProfile(ProfileStore.newId(), "", "保密", "")
                })
            }
        }

        SettingsGroup(title = "外观", icon = Icons.Filled.Palette) {
            SettingsItem(
                icon = Icons.Filled.BrightnessAuto,
                title = "跟随系统外观模式", desc = "跟随系统深浅色", topGap = 0,
                trailing = {
                    GlassSwitch(checked = followSystem, tag = "sw_follow") { on ->
                        onThemeChange(if (on) "auto" else if (dark) "dark" else "light")
                    }
                }
            )
            SettingsItem(
                icon = Icons.Filled.DarkMode,
                title = "外观模式",
                desc = if (followSystem) "跟随系统时由系统决定" else "手动切换深色 / 浅色",
                topGap = 10,
                trailing = {
                    GlassSwitch(checked = darkOn, tag = "sw_dark", enabled = !followSystem) { d ->
                        onThemeChange(if (d) "dark" else "light")
                    }
                }
            )
        }

        SettingsGroup(
            title = "关于", icon = Icons.Filled.HistoryEdu,
            trailing = {
                // ★版本号是「关于」小标题的一部分：与标题同字号(13sp)、加粗、留出间距、带 vc
                Spacer(Modifier.width(8.dp))
                Text("v${com.xixi.hiking.nativeapp.BuildConfig.VERSION_NAME}（vc ${com.xixi.hiking.nativeapp.BuildConfig.VERSION_CODE}）",
                    fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
            }
        ) {
            SettingsItem(
                icon = Icons.Filled.Info,
                title = "方法说明", desc = "四种方法怎么排、准不准、有何用", topGap = 0,
                onClick = { showMethodInfo = true }
            )
            SettingsItem(
                icon = Icons.Filled.HistoryEdu,
                title = "更新日志", desc = "查看各版本更新内容", topGap = 10,
                onClick = { showChangelog = true }
            )
            SettingsItem(
                icon = Icons.Filled.Refresh,
                title = "检测更新", desc = "检查新版本并在线更新", topGap = 10,
                onClick = onCheckUpdate
            )
            SettingsItem(
                icon = Icons.Filled.Security,
                title = "隐私政策", desc = "数据存在哪、是否联网、你的权利", topGap = 10,
                onClick = { showPrivacy = true }
            )
            SettingsItem(
                icon = Icons.Filled.Gavel,
                title = "免责声明", desc = "术数娱乐定位、不承诺准确、责任边界", topGap = 10,
                onClick = { showDisclaimer = true }
            )
            SettingsItem(
                icon = Icons.Filled.Favorite,
                title = "支持作者", desc = "功能全免费，自愿打赏", topGap = 10,
                onClick = { showSupport = true }
            )
        }
    }

    if (showChangelog) DivChangelogDialog(onDismiss = { showChangelog = false })
    if (showMethodInfo) MethodInfoDialog(onDismiss = { showMethodInfo = false })
    if (showPrivacy) com.xixi.hiking.nativeapp.ui.settings.PrivacyPolicyDialog(onDismiss = { showPrivacy = false })
    if (showDisclaimer) com.xixi.hiking.nativeapp.ui.settings.DisclaimerDialog(onDismiss = { showDisclaimer = false })
    if (showSupport) com.xixi.hiking.nativeapp.ui.settings.SupportDialog(onDismiss = { showSupport = false })

    editing?.let { p ->
        ProfileEditDialog(
            profile = p, onDismiss = { editing = null },
            onSave = { saved ->
                val exists = profiles.any { it.id == saved.id }
                persist(if (exists) profiles.map { if (it.id == saved.id) saved else it } else profiles + saved)
                if (saved.id == currentId) ProfileStore.setCurrent(ctx, saved.id)
                editing = null
            },
            onDelete = if (profiles.size > 1 && profiles.any { it.id == p.id }) {
                { confirmingDelete = p; editing = null }
            } else null
        )
    }

    confirmingDelete?.let { p ->
        GlassConfirm(
            title = "删除用户", message = "确定删除「${p.nickname}」的档案？",
            confirmText = "删除", danger = true, singleButton = true,
            onConfirm = {
                val next = profiles.filter { it.id != p.id }
                persist(next)
                if (currentId == p.id) {
                    currentId = next.firstOrNull()?.id ?: ""
                    ProfileStore.setCurrent(ctx, currentId)
                }
                confirmingDelete = null
            },
            onCancel = { confirmingDelete = null }
        )
    }
}

@Composable
private fun ProfileEditDialog(
    profile: DivProfile,
    onDismiss: () -> Unit,
    onSave: (DivProfile) -> Unit,
    onDelete: (() -> Unit)?
) {
    var nickname by remember { mutableStateOf(profile.nickname) }
    var gender by remember { mutableStateOf(profile.gender) }
    // ★修 bug：birthday 必须是 var，选完农历日期要写回这里才能回显+保存
    var birthday by remember { mutableStateOf(profile.birthday) }
    var birthHour by remember { mutableStateOf(profile.birthHour) }  // ★时辰
    // ★真太阳时：出生钟点 HH:MM + 城市（经度表匹配）
    var clockText by remember {
        mutableStateOf(if (profile.birthMinute >= 0) "%02d:%02d".format(profile.birthMinute/60, profile.birthMinute%60) else "")
    }
    var birthCity by remember { mutableStateOf(profile.birthCity) }
    var showPicker by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }
    val close = LocalOverlayClose.current

    // ★needFocus=true：否则 Popup(focusable=false) 里输入框拿不到键盘焦点，字打不进去
    // ★bottomClose=false：照抄原生 RecordEditDialog，关掉系统底部关闭条，
    //   自己在底部放「取消/保存」等宽按钮 —— 否则底色跟系统关闭条之间会出现黑框，且按钮大小不一。
    //   背景透底由 MainActivity 的原生 blur 解决，不再自己铺底色。
    GlassOverlay(onDismiss = onDismiss, needFocus = true, maxWidthFraction = 0.92f, corner = 22,
        bottomClose = false) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(18.dp)
        ) {
            Text("用户档案", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.height(16.dp))

            Text("昵称", fontSize = Type.LABEL, color = InkSecondary)
            Spacer(Modifier.height(6.dp))
            GlassTextField(nickname, { nickname = it }, "输入昵称", singleLine = true)
            Spacer(Modifier.height(16.dp))

            Text("性别", fontSize = Type.LABEL, color = InkSecondary)
            Spacer(Modifier.height(6.dp))
            GlassSegmented(
                listOf("保密", "男", "女"),
                when (gender) { "男" -> 1; "女" -> 2; else -> 0 },
                { gender = listOf("保密", "男", "女")[it] }
            )
            Spacer(Modifier.height(16.dp))

            Text("公历生日（八字排盘基准，紫微自动换算农历）", fontSize = Type.LABEL, color = InkSecondary)
            Spacer(Modifier.height(6.dp))
            // ★公历选择器：档案存公历，八字直接用、紫微由系统 ICU 正向转农历（唯一可靠方向）
            Box(
                modifier = Modifier.fillMaxWidth().liquidGlassChip(corner = Radii.INPUT)
                    .safeClickable(onClick = { showPicker = true }).padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Text(
                    if (birthday.isBlank()) "选择公历生日（选填）" else birthday +
                        if (profile.birthdayIsSolar || birthday != profile.birthday) "（公历）" else "（旧农历，请重选）",
                    fontSize = Type.BODY, color = if (birthday.isBlank()) InkMuted else Ink
                )
            }
            Spacer(Modifier.height(4.dp))
            // ★公历 → 农历回显（系统 ICU 正向转换，已验证可靠）
            if (birthday.isNotBlank()) {
                val bp = birthday.split("-")
                val lunarHint = runCatching {
                    val y = bp[0].toInt(); val m = bp[1].toInt(); val d = bp[2].toInt()
                    val l = LunarCalendar.fromSolar(y, m, d, 12)
                    "农历 ${formatLunarBirthday("%04d-%02d-%02d".format(l.year, l.month, l.day))}"
                }.getOrNull()
                if (lunarHint != null) Text(lunarHint, fontSize = 11.sp, color = AccentIndigo)
            }
            Text("提示：选公历生日，农历由系统换算供核对。老档案存的是农历，请重选一次。",
                fontSize = 10.sp, color = InkMuted, lineHeight = 14.sp)
            Spacer(Modifier.height(12.dp))
            // ★时辰选择（八字时柱 / 紫微命宫必需）
            Text("出生时辰", fontSize = Type.TINY, color = InkMuted)
            Spacer(Modifier.height(6.dp))
            val hours = listOf("子","丑","寅","卯","辰","巳","午","未","申","酉","戌","亥")
            for (row in 0..1) {
                Row(Modifier.fillMaxWidth()) {
                    for (col in 0..5) {
                        val hi = row * 6 + col
                        val on = birthHour == hi
                        Box(Modifier.weight(1f).clip(RoundedCornerShape(Radii.BUTTON.dp))
                            .liquidGlassChip(corner = Radii.BUTTON, strong = on)
                            .safeClickable { birthHour = hi }
                            .padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text(hours[hi], fontSize = 12.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                                color = if (on) AccentIndigo else InkSecondary)
                        }
                        if (col < 5) Spacer(Modifier.width(4.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
            Spacer(Modifier.height(12.dp))

            // ★真太阳时（可选）：填出生钟点+选城市才做经度/均时差校正；不填则按选定时辰排
            Text("真太阳时校正（选填，钟点+城市都填才生效）", fontSize = Type.TINY, color = InkMuted)
            Spacer(Modifier.height(6.dp))
            Text("出生钟点（24小时制，如 11:35；不知道可不填）", fontSize = Type.LABEL, color = InkSecondary)
            Spacer(Modifier.height(5.dp))
            GlassTextField(clockText, { clockText = it }, "如 11:35", singleLine = true)
            Spacer(Modifier.height(8.dp))
            Text("出生城市（点击选择，可不清空）", fontSize = Type.LABEL, color = InkSecondary)
            Spacer(Modifier.height(5.dp))
            Box(Modifier.fillMaxWidth().liquidGlassChip(corner = Radii.INPUT)
                .safeClickable(onClick = { showCityPicker = true })
                .padding(horizontal = 12.dp, vertical = 12.dp)) {
                Text(if (birthCity.isBlank()) "点击选择城市（陕西各地市齐全）" else birthCity,
                    fontSize = Type.BODY, color = if (birthCity.isBlank()) InkMuted else Ink)
            }
            Spacer(Modifier.height(14.dp))

            // ★去掉「取消」：与弹窗底部关闭键功能重复，关闭键二选一即可
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Box(Modifier.fillMaxWidth()) {
                    GlassButton("保存", onClick = {
                        // 解析钟点 HH:MM → 分钟；格式不对则视为未填
                        val cp = clockText.trim().split(":")
                        val minute = if (cp.size == 2) {
                            val h0 = cp[0].toIntOrNull(); val m0 = cp[1].toIntOrNull()
                            if (h0 != null && m0 != null && h0 in 0..23 && m0 in 0..59) h0 * 60 + m0 else -1
                        } else -1
                        onSave(profile.copy(nickname = nickname.trim(), gender = gender,
                            birthday = birthday, birthHour = birthHour, birthdayIsSolar = true,
                            birthMinute = minute, birthCity = birthCity.trim()))
                        close()
                    }, primary = true)
                }
            }
            if (onDelete != null) {
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth()) { GlassButton("删除此用户", onClick = onDelete) }
            }
        }
    }

    // ★公历日历选择器（嵌套弹窗）：档案存公历，不用反向转换
    if (showPicker) {
        com.xixi.hiking.nativeapp.ui.GlassDateTimePicker(
            initial = birthday.ifBlank { "1990-01-01" },
            withTime = false,
            onDismiss = { showPicker = false },
            onConfirm = { date -> birthday = date; showPicker = false }
        )
    }
    // ★城市选择器（嵌套弹窗）：按地区分组点选，经度来自 CityData
    if (showCityPicker) {
        CityPicker(
            current = birthCity,
            onDismiss = { showCityPicker = false },
            onConfirm = { city -> birthCity = city }
        )
    }
}

/** 小六壬起卦页的问事选项（与六爻同款，紧凑版） */
@Composable
private fun QuestionPickerCompact(selected: String, onSelect: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().glassPanel(corner = Radii.CARD).padding(12.dp)) {
        Text("问什么事？", fontSize = Type.LABEL, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(8.dp))
        val opts = com.xixi.hiking.nativeapp.divination.DivQuestions.ALL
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

/** 总结弹窗：把排盘翻译成大白话三句话（这事怎么样 / 关键看什么 / 建议怎么做） */
@Composable
private fun SummaryDialog(lines: List<com.xixi.hiking.nativeapp.divination.SummaryLine>, onDismiss: () -> Unit) {
    com.xixi.hiking.nativeapp.ui.GlassOverlay(onDismiss = onDismiss, maxWidthFraction = 0.90f, corner = 20) {
        Column {
            Text("一句话总结", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.height(4.dp))
            Text("按你所问的事，把结果翻译成大白话", fontSize = 11.sp, color = InkMuted)
            Spacer(Modifier.height(14.dp))
            lines.forEach { line ->
                Column(Modifier.fillMaxWidth().glassPanel(corner = Radii.CARD).padding(12.dp)) {
                    Text(line.title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AccentIndigo)
                    Spacer(Modifier.height(6.dp))
                    Text(line.text, fontSize = 13.sp, color = InkSecondary, lineHeight = 19.sp)
                }
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(4.dp))
            Text("传统术数娱乐参考，不构成决策依据。", fontSize = 10.sp, color = InkMuted)
        }
    }
}

// ═══ 占卜方法说明弹窗：两法的测试方法 / 准确性定位 / 作用 ═══
@Composable
private fun MethodInfoDialog(onDismiss: () -> Unit) {
    GlassOverlay(onDismiss = onDismiss, maxWidthFraction = 0.92f, corner = 22) {
        Column {
            DialogTitle("方法说明", icon = Icons.Filled.Info)
            Spacer(Modifier.height(6.dp))
            Text("传统术数 · 娱乐参考，不构成科学结论", fontSize = 11.sp, color = InkMuted)
            Spacer(Modifier.height(12.dp))
            Column(Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                MethodInfoBlock("小六壬 · 马前课",
                    "测试方法：按问事当时的农历月、日、时辰起卦。月宫起大安顺数到问事月，日宫从月宫起初一顺数到日，时宫从日宫起子时顺数到时辰，时宫即结果宫。",
                    "准确性：算法严格遵循传统「月日时」三步顺数法，六宫断语（原文、宜忌、应期、类象）按古籍整理，程序化校验无误。但术数本身未经科学实证，结果不对现实事件作保证。",
                    "作用：帮你把「当下这一刻」的事放进传统框架里看一眼，宜忌提示可作决策时的心理参考，更像一次 structured 的静心梳理。")
                Spacer(Modifier.height(10.dp))
                MethodInfoBlock("六爻 · 纳甲筮法",
                    "测试方法：摇铜钱六次（自下而上，三背老阳/三字老阴为动爻）或按时间起卦，排本卦变卦、纳甲地支、六亲六神与世应，再看动爻化卦。",
                    "准确性：64卦按京房八宫编排，纳甲、六亲生克、世应、变卦均按传统规则，已用程序穷举校验（64卦×63种动爻组合全部自洽）。六神按真实日干支起。术数本身不作科学断言。",
                    "作用：比小六壬更细，能分「用神」看财、官、文书、病讼等不同问题，逐爻追到变化环节，适合把复杂局面拆成要素逐一审视——仍是传统文化娱乐，不当决策依据。")
                Spacer(Modifier.height(10.dp))
                MethodInfoBlock("八字 · 四柱命理 + 喜用神",
                    "排盘依据：按档案【公历生日 + 出生时辰】排四柱。年柱以立春为界、月柱按二十四节气交接（非农历月），日柱按干支纪日，时柱按五鼠遁。大运阳男阴女顺行、阴男阳女逆行。喜用神按何建忠强弱鉴定法（生助旺度 A 与平衡值 B=4.5−0.9×当令度）判旺衰，再以扶抑、调候（《穷通宝鉴》十干十二月表）、通关、病药四法取用，每条注明依据。",
                    "准确性：节气用太阳视黄经算法（2024年12节与万年历核对，误差20分钟内）；四柱用已知日期案例校验；喜用用何氏公式公开算例与藏干旺度表核对。★注意：量化打分是命理教学流派的模型、不是公认定理，本程序只用何氏一种口径；寒暖极端时调候优先于扶抑，冲突处已在解读中说明。术数未经科学实证，不作断言。",
                    "作用：看命局底色、旺衰、用神忌神与大运流年倾向，适合长期规划时的传统文化参考——不当投资、婚恋等重大决定的依据。")
                Spacer(Modifier.height(10.dp))
                MethodInfoBlock("紫微斗数 · 完整命盘",
                    "排盘依据：公历生日经系统日历换算农历，取农历月日时。命宫「寅起正月顺数生月、逆数生时」，身宫顺数；命宫纳音定五行局，农历日除局数补数定紫微，安十四主星；再按《紫微斗数全书》安星诀排辅星杂曜（左辅右弼、魁钺、昌曲、禄存羊陀、火铃空劫、天马红鸾等）与长生/博士/将前/岁前四组十二神，加生年四化、命主身主。",
                    "准确性：命宫定位、紫微落宫已用公开案例逐项验证（正月子时命宫在寅、紫微7组补数案例）；辅星杂曜按口诀实现并用禄存/羊陀/魁钺/昌曲/左辅右弼等公开口诀逐项校验；十二神每组12宫不重复。★流派差异：长生十二神采「阳男阴女顺、阴男阳女逆」现代通行口径，四化采南派口诀，与个别软件可能有出入。术数不作科学断言。",
                    "作用：看命宫主星性格、辅星杂曜与十二神的补充、大限重心与流年四化，适合自我认知与阶段性复盘——仍是传统文化娱乐参考。")
                Spacer(Modifier.height(12.dp))
                Text("共同说明：小六壬按问事当时起卦、六爻按摇卦时空装卦（不依赖生辰）；八字与紫微用档案公历生日+时辰排盘，性别用于定大运顺逆与大限方向。★真太阳时：档案填了出生钟点并从列表选了城市后，按「钟表时间+(经度−120°)×4分+均时差(±16分)」校正时辰再排盘；1986-1991夏令时出生者先减1小时；未填则标注「未校正真太阳时」，不静默处理。城市表含全国主要城市与陕西全部10地市（延安/渭南/铜川/榆林/汉中/安康/商洛等），陕西各地市经度取市区代表点（《陕西基本地理省情》与地图POI交叉核对）；未收录城市不猜测、不校正。术数界对是否必须用真太阳时有流派分歧，本程序把选择权给你。近七天运势按流日干支十神与日支生克推演，只给倾向。所有结果仅供传统文化娱乐参考，请勿用于医疗、投资、法律、婚恋等重大决定。",
                    fontSize = 12.sp, color = InkMuted, lineHeight = 18.sp)
            }
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth()) { GlassButton("知道了", primary = true, onClick = onDismiss) }
        }
    }
}

@Composable
private fun MethodInfoBlock(title: String, test: String, accuracy: String, use: String) {
    Column(Modifier.fillMaxWidth().glassPanel(corner = Radii.SUB).padding(14.dp)) {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AccentIndigo)
        Spacer(Modifier.height(8.dp))
        Text("测试方法", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text(test, fontSize = 12.sp, color = InkSecondary, lineHeight = 18.sp)
        Spacer(Modifier.height(6.dp))
        Text("准确性", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text(accuracy, fontSize = 12.sp, color = InkSecondary, lineHeight = 18.sp)
        Spacer(Modifier.height(6.dp))
        Text("作用", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text(use, fontSize = 12.sp, color = InkSecondary, lineHeight = 18.sp)
    }
}
