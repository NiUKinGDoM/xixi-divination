package com.xixi.hiking.nativeapp.divination

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import com.xixi.hiking.nativeapp.ui.glassPanel
import com.xixi.hiking.nativeapp.ui.liquid.liquidGlassChip
import com.xixi.hiking.nativeapp.ui.safeClickable
import com.xixi.hiking.nativeapp.ui.theme.*

/** 卦例存档：本地保存的排盘记录，可展开详情、标应验、删除 */
@Composable
fun DivRecordsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var records by remember { mutableStateOf(DivRecordStore.load(ctx)) }
    var expanded by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf<String?>(null) }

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
        Text("卦例存档", fontSize = Type.TITLE, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(4.dp))
        Text("共 ${records.size} 条 · 仅存本机，卸载即清除", fontSize = Type.CAPTION, color = InkMuted)
        Spacer(Modifier.height(16.dp))

        if (records.isEmpty()) {
            Column(Modifier.fillMaxWidth().glassPanel(corner = Radii.CARD).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text("还没有卦例", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.height(8.dp))
                Text("排盘结果页点「保存卦例」，就会存到这里", fontSize = 12.sp, color = InkMuted)
            }
        } else {
            records.forEach { rec ->
                val isOpen = expanded == rec.id
                Column(Modifier.fillMaxWidth().glassPanel(corner = Radii.CARD).padding(14.dp)
                    .safeClickable { expanded = if (isOpen) null else rec.id }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(rec.summary, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                            Spacer(Modifier.height(4.dp))
                            Text("${rec.module} · ${rec.question} · ${rec.date}",
                                fontSize = 11.sp, color = InkMuted)
                        }
                        Box(Modifier.clip(RoundedCornerShape(Radii.PILL.dp))
                            .background(when (rec.verdict) {
                                "应验" -> Color(0xFF16A34A).copy(alpha = 0.16f)
                                "未验" -> Color(0xFFDC2626).copy(alpha = 0.14f)
                                else -> Color(0xFF94A3B8).copy(alpha = 0.16f)
                            }).padding(horizontal = 8.dp, vertical = 3.dp)) {
                            Text(rec.verdict, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                color = when (rec.verdict) {
                                    "应验" -> Color(0xFF16A34A)
                                    "未验" -> Color(0xFFDC2626)
                                    else -> InkMuted
                                })
                        }
                    }
                    if (isOpen) {
                        Spacer(Modifier.height(12.dp))
                        Text(rec.detail, fontSize = 12.sp, color = InkSecondary, lineHeight = 18.sp)
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth()) {
                            Box(Modifier.weight(1f)) {
                                GlassButton("标应验", onClick = {
                                    DivRecordStore.updateVerdict(ctx, rec.id, "应验")
                                    records = DivRecordStore.load(ctx)
                                })
                            }
                            Spacer(Modifier.width(6.dp))
                            Box(Modifier.weight(1f)) {
                                GlassButton("标未验", onClick = {
                                    DivRecordStore.updateVerdict(ctx, rec.id, "未验")
                                    records = DivRecordStore.load(ctx)
                                })
                            }
                            Spacer(Modifier.width(6.dp))
                            Box(Modifier.weight(0.7f)) {
                                GlassButton("删除", onClick = { confirmDelete = rec.id })
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    // ★二次确认弹窗（替换原来的内联确认文字，避免误触）
    confirmDelete?.let { delId ->
        com.xixi.hiking.nativeapp.ui.GlassOverlay(onDismiss = { confirmDelete = null }, maxWidthFraction = 0.86f, corner = 20) {
            Column {
                Text("删除卦例", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.height(10.dp))
                Text("确定删除这条卦例吗？删除后无法恢复。", fontSize = 13.sp, color = InkSecondary, lineHeight = 19.sp)
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth()) {
                    Box(Modifier.weight(1f)) {
                        GlassButton("取消", onClick = { confirmDelete = null })
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.weight(1f)) {
                        GlassButton("确认删除", primary = true, onClick = {
                            DivRecordStore.delete(ctx, delId)
                            records = DivRecordStore.load(ctx); confirmDelete = null; expanded = null
                        })
                    }
                }
            }
        }
    }
}
