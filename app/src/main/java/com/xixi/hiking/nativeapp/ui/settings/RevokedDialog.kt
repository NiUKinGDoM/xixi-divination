package com.xixi.hiking.nativeapp.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xixi.hiking.nativeapp.data.Premium
import com.xixi.hiking.nativeapp.ui.GlassButton
import com.xixi.hiking.nativeapp.ui.GlassOverlay

/** ★2026-12-08：复验发现兑换码失效时告知用户，避免静默清解锁 */
@Composable
fun RevokedDialog() {
    val notice = Premium.revokedNotice
    if (notice.isBlank()) return
    GlassOverlay(onDismiss = { Premium.revokedNotice = "" }, bottomClose = false) {
        Column(Modifier.fillMaxWidth()) {
            Text("兑换码已失效", fontSize = 16.sp, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(8.dp))
            Text(notice, fontSize = 13.sp, lineHeight = 20.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(14.dp))
            GlassButton("知道了", primary = true, onClick = { Premium.revokedNotice = "" })
        }
    }
}
