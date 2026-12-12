package com.xixi.hiking.nativeapp.divination

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xixi.hiking.nativeapp.ui.DialogTitle
import com.xixi.hiking.nativeapp.ui.GlassButton
import com.xixi.hiking.nativeapp.ui.GlassOverlay
import com.xixi.hiking.nativeapp.ui.safeClickable
import com.xixi.hiking.nativeapp.ui.theme.AccentIndigo
import com.xixi.hiking.nativeapp.ui.theme.Ink
import com.xixi.hiking.nativeapp.ui.theme.InkMuted
import com.xixi.hiking.nativeapp.ui.theme.InkSecondary
import com.xixi.hiking.nativeapp.ui.theme.LocalIsDark

/**
 * 占卜屋更新日志弹窗 —— 完整照抄待办 app 的 ChangelogDialog：
 * 结构化数据按「新增 / 修复 / 优化」三类分组，同类条目组在一起；
 * 默认只展开最新一版，历史折叠点开看，底部关闭按钮。
 */
@Composable
fun DivChangelogDialog(onDismiss: () -> Unit) {
    var expanded by remember { mutableStateOf(setOf(0)) }
    val dark = LocalIsDark.current
    GlassOverlay(onDismiss = onDismiss, maxWidthFraction = 0.92f, corner = 22) {
        Column(Modifier.fillMaxWidth()) {
            DialogTitle("更新日志", icon = Icons.Filled.HistoryEdu)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("XiXiの占卜屋 · Android", color = InkMuted, fontSize = 11.sp)
                Spacer(Modifier.weight(1f))
                Text("${DivChangelog.versions.size} 个版本", color = InkMuted, fontSize = 11.sp)
            }
            Spacer(Modifier.height(12.dp))

            Column(
                Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState())
            ) {
                DivChangelog.versions.forEachIndexed { vi, v ->
                    val open = vi in expanded
                    val nItems = v.added.size + v.fixed.size + v.optimized.size
                    Column(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (dark) Color.White.copy(alpha = 0.06f) else Color(0xFFF1F4FB))
                            .safeClickable { expanded = if (open) expanded - vi else expanded + vi }
                            .padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(v.version, color = AccentIndigo, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            if (vi == 0) {
                                Spacer(Modifier.width(6.dp))
                                Text("最新", color = AccentIndigo, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clip(RoundedCornerShape(6.dp))
                                        .background(AccentIndigo.copy(alpha = 0.12f))
                                        .padding(horizontal = 5.dp, vertical = 1.dp))
                            }
                            Spacer(Modifier.weight(1f))
                            if (!open) Text("$nItems 项", color = InkMuted, fontSize = 10.sp)
                            Spacer(Modifier.width(4.dp))
                            Text(v.date, color = InkMuted, fontSize = 10.sp)
                        }
                        if (open) {
                            Spacer(Modifier.height(8.dp))
                            if (v.added.isNotEmpty()) {
                                GroupLabel("新增")
                                v.added.forEach { Line(it, Ink) }
                            }
                            if (v.fixed.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                GroupLabel("修复")
                                v.fixed.forEach { Line(it, InkSecondary) }
                            }
                            if (v.optimized.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                GroupLabel("优化")
                                v.optimized.forEach { Line(it, InkSecondary) }
                            }
                        }
                    }
                    if (vi != DivChangelog.versions.lastIndex) Spacer(Modifier.height(10.dp))
                }
            }
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth()) { GlassButton("关闭", primary = true, onClick = onDismiss) }
        }
    }
}

@Composable
private fun GroupLabel(text: String) {
    Text(text, color = AccentIndigo, fontSize = 11.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun Line(text: String, color: Color) {
    Text("＋ $text", color = color, fontSize = 11.sp, lineHeight = 17.sp)
}
