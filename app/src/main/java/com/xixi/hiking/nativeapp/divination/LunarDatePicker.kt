package com.xixi.hiking.nativeapp.divination

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xixi.hiking.nativeapp.ui.GlassButton
import com.xixi.hiking.nativeapp.ui.GlassOverlay
import com.xixi.hiking.nativeapp.ui.liquid.glassStatic
import com.xixi.hiking.nativeapp.ui.theme.Ink
import com.xixi.hiking.nativeapp.ui.theme.Radii
import kotlinx.coroutines.delay

private val LUNAR_MONTHS = listOf("正月", "二月", "三月", "四月", "五月", "六月", "七月", "八月", "九月", "十月", "冬月", "腊月")
private val LUNAR_DAYS = listOf("初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
    "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
    "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十")

/**
 * 农历生日选择器 —— 年/农历月/农历日三行步进，长按连翻（对齐原生 GlassDateTimePicker 的 StepArrow）。
 *
 * 回传字符串形如 "1990-05-20"（月日按农历数字，仅作档案展示，不参与起卦算法）。
 */
@Composable
fun LunarDatePicker(
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val parts = initial.split("-")
    var year by remember { mutableStateOf(parts.getOrNull(0)?.toIntOrNull() ?: 1990) }
    var month by remember { mutableStateOf((parts.getOrNull(1)?.toIntOrNull() ?: 1).coerceIn(1, 12)) }
    var day by remember { mutableStateOf((parts.getOrNull(2)?.toIntOrNull() ?: 1).coerceIn(1, 30)) }

    GlassOverlay(onDismiss = onDismiss, maxWidthFraction = 0.92f, corner = 22) {
        Column(Modifier.fillMaxWidth()) {
            Text("选择农历生日", fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(4.dp))
            Text("小六壬、六爻不依赖生辰；八字紫微请用公历生日+时辰", fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))

            StepRow("年份", "$year 年", { year = (year - 1).coerceIn(1900, 2100) }, { year = (year + 1).coerceIn(1900, 2100) })
            Spacer(Modifier.height(10.dp))
            StepRow("农历月", LUNAR_MONTHS[month - 1],
                { month = if (month == 1) 12 else month - 1 },
                { month = if (month == 12) 1 else month + 1 })
            Spacer(Modifier.height(10.dp))
            StepRow("农历日", LUNAR_DAYS[day - 1],
                { day = if (day == 1) 30 else day - 1 },
                { day = if (day == 30) 1 else day + 1 })

            Spacer(Modifier.height(20.dp))
            Box(Modifier.fillMaxWidth()) {
                GlassButton("确定", onClick = {
                    onConfirm("%04d-%02d-%02d".format(year, month, day))
                }, primary = true)
            }
        }
    }
}

@Composable
private fun StepRow(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()
        .glassStatic(corner = Radii.INPUT, flat = true, veil = 0.22f)
        .padding(horizontal = 6.dp, vertical = 4.dp)) {
        ArrowBtn(Icons.Filled.ChevronLeft, label + "减", onMinus)
        Spacer(Modifier.width(6.dp))
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, fontSize = 15.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = Ink)
        }
        Spacer(Modifier.width(6.dp))
        ArrowBtn(Icons.Filled.ChevronRight, label + "加", onPlus)
    }
}

@Composable
private fun ArrowBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    LaunchedEffect(pressed) {
        if (!pressed) return@LaunchedEffect
        delay(400L)
        while (true) { onClick(); delay(110L) }
    }
    Box(Modifier.glassStatic(corner = 8, flat = true, veil = 0.22f)
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
        Icon(icon, label, tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(16.dp))
    }
}
