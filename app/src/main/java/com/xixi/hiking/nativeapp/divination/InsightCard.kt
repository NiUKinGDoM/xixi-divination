package com.xixi.hiking.nativeapp.divination

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xixi.hiking.nativeapp.ui.glassPanel
import com.xixi.hiking.nativeapp.ui.theme.*

/**
 * 统一解读卡片（2026-12-15）。
 *
 * 之前所有解读都是「标题+正文+依据」三个 Text 裸堆，十几条连成一片，
 * 用户看不出有几条、重点在哪。改成每条一个独立玻璃卡：
 *   左：彩色编号徽章　右：加粗标题 + 正文 + 底部依据小字
 * 颜色按序号循环，扫一眼就能分辨层次。
 */
@Composable
fun InsightCard(
    index: Int,
    title: String,
    body: String,
    basis: String = "",
    tone: InsightTone = InsightTone.entries[index % InsightTone.entries.size]
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(tone.color.copy(alpha = 0.07f))   // 整卡淡色底，明显区别于页面
    ) {
        // 左侧 4dp 竖色条：一眼识别分类
        Box(Modifier.width(4.dp).fillMaxHeight().background(tone.color))
        Row(Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 12.dp)) {
            // 编号徽章：实心色底白字，对比强
            Box(
                modifier = Modifier.size(26.dp).clip(RoundedCornerShape(8.dp))
                    .background(tone.color),
                contentAlignment = Alignment.Center
            ) {
                Text("$index", fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    color = androidx.compose.ui.graphics.Color.White)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                // 标题带淡色胶囊底，像小标签
                Box(Modifier.clip(RoundedCornerShape(6.dp))
                    .background(tone.color.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)) {
                    Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = tone.color)
                }
                Spacer(Modifier.height(8.dp))
                Text(body, fontSize = 13.sp, color = Ink, lineHeight = 20.sp)
                if (basis.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(basis, fontSize = 10.sp, color = InkMuted, lineHeight = 14.sp)
                }
            }
        }
    }
}

/** 分类色调：蓝/青/紫/橙/绿循环，给相邻卡片视觉区分 */
enum class InsightTone(val color: androidx.compose.ui.graphics.Color) {
    INDIGO(androidx.compose.ui.graphics.Color(0xFF4F46E5)),
    TEAL(androidx.compose.ui.graphics.Color(0xFF0D9488)),
    PURPLE(androidx.compose.ui.graphics.Color(0xFF7C3AED)),
    AMBER(androidx.compose.ui.graphics.Color(0xFFD97706)),
    ROSE(androidx.compose.ui.graphics.Color(0xFFE11D48))
}

/** 把 Line/Point/Triple 统一渲染成卡片列表 */
@Composable
fun InsightList(
    items: List<Triple<String, String, String>>,
    title: String? = null,
    startIndex: Int = 1
) {
    Column(Modifier.fillMaxWidth()) {
        if (title != null) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.height(10.dp))
        }
        items.forEachIndexed { i, (h, t, b) ->
            InsightCard(index = startIndex + i, title = h, body = t, basis = b)
            Spacer(Modifier.height(9.dp))
        }
    }
}
