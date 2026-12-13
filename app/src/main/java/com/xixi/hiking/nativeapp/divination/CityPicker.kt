package com.xixi.hiking.nativeapp.divination

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xixi.hiking.nativeapp.ui.GlassOverlay
import com.xixi.hiking.nativeapp.ui.glassPanel
import com.xixi.hiking.nativeapp.ui.liquid.liquidGlassChip
import com.xixi.hiking.nativeapp.ui.safeClickable
import com.xixi.hiking.nativeapp.ui.theme.*

/**
 * 出生城市选择器：按地区分组的网格，点城市即选中返回。
 * 城市来自 CityData（有可靠经度数据的才收录），选中的城市用于真太阳时经度校正。
 */
@Composable
fun CityPicker(
    current: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    GlassOverlay(onDismiss = onDismiss, maxWidthFraction = 0.92f, corner = 22) {
        Column(Modifier.fillMaxWidth()) {
            Text("选择出生城市", fontSize = 16.sp, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(4.dp))
            Text("用于真太阳时经度校正；未收录的城市不猜测、不校正",
                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))

            Column(Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState())) {
                CityData.PROVINCES.forEach { (region, cities) ->
                    Text(region, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AccentIndigo)
                    Spacer(Modifier.height(6.dp))
                    // 每行4个城市芯片
                    cities.chunked(4).forEach { row ->
                        Row(Modifier.fillMaxWidth()) {
                            row.forEach { city ->
                                val on = city.name == current
                                Box(Modifier.weight(1f).height(34.dp).padding(2.dp)
                                    .clip(RoundedCornerShape(Radii.BUTTON.dp))
                                    .liquidGlassChip(corner = Radii.BUTTON, strong = on)
                                    .safeClickable { onConfirm(city.name); onDismiss() }
                                    .padding(horizontal = 2.dp), contentAlignment = Alignment.Center) {
                                    Text(city.name, fontSize = 11.sp,
                                        fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                                        color = if (on) AccentIndigo else InkSecondary)
                                }
                            }
                            // 补齐空位保持对齐
                            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                        Spacer(Modifier.height(2.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().glassPanel(corner = Radii.BUTTON)
                .safeClickable { onConfirm(""); onDismiss() }
                .padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                Text("清除（不校正真太阳时）", fontSize = 12.sp, color = InkSecondary)
            }
        }
    }
}
