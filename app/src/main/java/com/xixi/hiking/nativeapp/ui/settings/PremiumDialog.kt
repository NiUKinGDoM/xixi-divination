package com.xixi.hiking.nativeapp.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xixi.hiking.nativeapp.data.Premium
import com.xixi.hiking.nativeapp.ui.GlassButton
import com.xixi.hiking.nativeapp.ui.GlassConfirm
import com.xixi.hiking.nativeapp.ui.GlassOverlay
import com.xixi.hiking.nativeapp.ui.GlassTextField
import com.xixi.hiking.nativeapp.ui.theme.AccentIndigo
import com.xixi.hiking.nativeapp.ui.theme.Ink

/**
 * ★★2026-12-08 买断兑换码弹窗
 *
 * 12 位连续乱码：`H6WBZCEWB66R`
 *   前 4 位反解出生成日期，后 8 位是签名。不追买家编号。
 */
@Composable
fun PremiumDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    // ★2026-12-08 取消解锁二次确认（误触就清凭据，必须挡一下）
    var confirmCancel by remember { mutableStateOf(false) }
    // ★2026-12-08：弹窗打开就主动请求焦点，输入法才会弹（光 Popup focusable 不够）
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(120)  // 等 Popup 窗口真正可见再请求焦点
        runCatching { focusRequester.requestFocus() }
    }

    GlassOverlay(onDismiss = onDismiss, maxWidthFraction = 0.92f, corner = 20, needFocus = true) {
        Column(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Lock, null,
                    tint = AccentIndigo, modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "买断解锁", fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "买断价 ¥9.90 · 一次付款永久解锁",
                fontSize = 13.sp, color = AccentIndigo, fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))

            if (Premium.unlocked) {
                Text("已解锁", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.height(4.dp))
                Text(
                    "码生成于：20${Premium.codeDay.take(2)}-${Premium.codeDay.substring(2, 4)}-${Premium.codeDay.substring(4, 6)}\n激活时间：${Premium.unlockedAt}", // crashscan:ok codeDay 由 Premium 校验为 6 位数字
                    fontSize = 13.sp, lineHeight = 20.sp, color = Ink
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "已解锁全部功能：\n" +
                        "· 记录 / 计划不限 5 条\n" +
                        "· 分享卡存相册\n" +
                        "· 里程碑一览\n" +
                        "· 每页条数自由设置\n" +
                        "· 年度回顾、时光机\n" +
                        "· 山册、日历视图\n" +
                        "· 计划转记录\n" +
                        "· 云同步（WebDAV）",
                    fontSize = 12.sp, lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                // ★2026-12-08：误触会清掉买断凭据，必须二次确认
                GlassButton("取消解锁", primary = true, onClick = { confirmCancel = true })
            } else {
                Text(
                    "输入 12 位兑换码激活（字母数字，不区分大小写）。",
                    fontSize = 13.sp, lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                GlassTextField(
                    value = code,
                    onValueChange = { code = it; msg = "" },
                    placeholder = "在这里输入兑换码",
                    modifier = Modifier.focusRequester(focusRequester)
                )
                if (msg.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(msg, fontSize = 13.sp, color = AccentIndigo)
                }
                Spacer(Modifier.height(12.dp))
                GlassButton(
                    if (busy) "验证中…" else "激活",
                    primary = true,
                    enabled = !busy,
                    onClick = {
                        busy = true
                        msg = ""
                        scope.launch {
                            val day = Premium.unlock(ctx, code)
                            busy = false
                            if (day != null) { Premium.celebrate(); onDismiss() }
                            else msg = "兑换码不正确或网络不可用，请检查后重试"
                        }
                    }
                )
            }
        }
    }

    // ★2026-12-08：取消解锁二次确认，套在主弹窗外面（独立窗口，跟 PlanDetailDialog 同款）
    if (confirmCancel) {
        GlassConfirm(
            title = "取消解锁？",
            message = "本机的买断解锁会被清除，功能重新锁定。兑换码本身不会被消耗，重新输入还能再解锁。",
            confirmText = "确认取消",
            cancelText = "先不取消",
            danger = true,
            onConfirm = { confirmCancel = false; Premium.clear(ctx); onDismiss() },
            onCancel = { confirmCancel = false }
        )
    }
}
