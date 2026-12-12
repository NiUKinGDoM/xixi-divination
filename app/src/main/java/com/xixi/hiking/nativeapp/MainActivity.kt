package com.xixi.hiking.nativeapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.xixi.hiking.nativeapp.divination.DivinationApp
import kotlinx.coroutines.launch
import com.xixi.hiking.nativeapp.ui.AppToastHost
import com.xixi.hiking.nativeapp.ui.AuroraLayer
import com.xixi.hiking.nativeapp.ui.liquid.LiquidBackdropHost
import com.xixi.hiking.nativeapp.ui.liquid.LiquidGlass
import com.xixi.hiking.nativeapp.ui.liquid.LocalContentBackdrop
import com.xixi.hiking.nativeapp.ui.liquid.LocalLiquidBackdrop
import com.xixi.hiking.nativeapp.ui.theme.HikingTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // ★设计语言地基：液态玻璃初始化（AGSL 能力探测 / 崩溃守卫）
        LiquidGlass.init(this)
        enableEdgeToEdge()
        setContent {
            // ★主题三档：跟随系统 / 浅色 / 深色（Prefs 持久化，重启保留）
            val ctx = androidx.compose.ui.platform.LocalContext.current
            var themeMode by remember {
                mutableStateOf(com.xixi.hiking.nativeapp.data.Prefs.getString(ctx,
                    com.xixi.hiking.nativeapp.data.Prefs.KEY_THEME, "auto"))
            }
            val dark = when (themeMode) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }
            HikingTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    AppRoot(
                        darkTheme = dark,
                        themeMode = themeMode,
                        onThemeChange = { m ->
                            com.xixi.hiking.nativeapp.data.Prefs.setString(ctx,
                                com.xixi.hiking.nativeapp.data.Prefs.KEY_THEME, m)
                            themeMode = m
                        }
                    )
                }
            }
        }
    }
}

/**
 * App 根容器 —— 完整保留徒步小记原生版的视觉地基：
 *   ① 三层 backdrop（bg 纯背景 / content 整页内容 / dialog 弹窗内部）
 *   ② LiquidBackdropHost 离屏录一张整页纹理供浮层折射
 *   ③ 会流动的三颗光斑 AuroraLayer + 纯背景 Canvas
 *   ④ 内容层 + 浮层（Toast）都是 backdrop 的兄弟节点，画在之后
 * 只把中间页面换成占卜模块。
 */
@Composable
private fun AppRoot(darkTheme: Boolean, themeMode: String, onThemeChange: (String) -> Unit) {
    // ① bg = 纯背景（渐变 + 静态光斑基准），页面内的玻璃卡片采样它
    val bgBackdrop = com.kyant.backdrop.backdrops.rememberCanvasBackdrop(
        onDraw = { drawAppBackground(darkTheme) }
    )
    // ② content = 整页内容，浮层采样它做真实折射
    val contentBackdrop = com.kyant.backdrop.backdrops.rememberLayerBackdrop()

    // ★更新检查（照抄徒步小记）：状态放这里，首页和设置页都能触发弹窗
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var updateRelease by remember {
        mutableStateOf<com.xixi.hiking.nativeapp.data.Updater.Release?>(null)
    }
    suspend fun checkUpdate(manual: Boolean) {
        val res = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try { com.xixi.hiking.nativeapp.data.Updater.check(ctx) }
            catch (t: Throwable) { com.xixi.hiking.nativeapp.data.Updater.Result.Failed }
        }
        when (res) {
            is com.xixi.hiking.nativeapp.data.Updater.Result.Update -> updateRelease = res.release
            else -> if (manual) {
                val msg = when (res) {
                    com.xixi.hiking.nativeapp.data.Updater.Result.UpToDate -> "已是最新版本"
                    com.xixi.hiking.nativeapp.data.Updater.Result.Offline -> "当前离线，无法检查更新"
                    else -> "检查更新失败，请稍后再试"
                }
                com.xixi.hiking.nativeapp.ui.AppToast.show(msg, "info")
            }
        }
    }
    // 启动自动检查：延迟 1.5s，只有真有新版才弹窗；离线/失败/最新一律静默
    androidx.compose.runtime.LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(1500)
        checkUpdate(manual = false)
    }

    CompositionLocalProvider(
        LocalLiquidBackdrop provides bgBackdrop,
        LocalContentBackdrop provides contentBackdrop
    ) {
        // ★★弹窗透底修复（照抄原生版）：弹窗打开时给整页内容层加真模糊，
        //   OverlayOpen.count 由 GlassOverlay 进出自动 +1/-1。弹窗自己是独立窗口，
        //   不在这层里，所以不会被糊掉 —— 背后只剩一团糊色，不再透出清晰内容。
        val overlayCount = com.xixi.hiking.nativeapp.ui.OverlayOpen.count.intValue
        val blurTarget = if (overlayCount > 0 && LiquidGlass.gpuEffectsUsable) 16f else 0f
        val bgBlur by androidx.compose.animation.core.animateFloatAsState(
            targetValue = blurTarget,
            animationSpec = androidx.compose.animation.core.tween(durationMillis = 200),
            label = "overlayBgBlur"
        )

        Box(modifier = Modifier.fillMaxSize()) {
            // ★背景采样源 + 屏幕背景（兄弟节点，浮层画在之后）
            LiquidBackdropHost(
                state = contentBackdrop,
                modifier = Modifier.fillMaxSize()
                    .let { m -> if (bgBlur > 0.05f) m.blur(bgBlur.dp) else m }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // 屏幕背景：渐变（光斑交给会流动的 AuroraLayer，避免叠两层）
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawAppBackground(darkTheme, spots = false)
                    }
                    AuroraLayer(Modifier.fillMaxSize())

                    // 内容层（占卜页面）
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                    ) {
                        DivinationApp(
                            themeMode = themeMode, onThemeChange = onThemeChange,
                            onCheckUpdate = { kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch { checkUpdate(manual = true) } }
                        )
                    }
                }
            }

            // 浮层：轻提示（画在 backdrop 之后，任何页面都能用）
            AppToastHost()

            // 更新弹窗（有新版才出现；应用内下载 → 校验签名 → 拉起安装器）
            updateRelease?.let { r ->
                com.xixi.hiking.nativeapp.ui.settings.UpdateAvailableDialog(
                    release = r,
                    onStart = { com.xixi.hiking.nativeapp.data.ApkDownloader.start(ctx, r) },
                    onDismiss = { updateRelease = null }
                )
            }
        }
    }
}

/** 与徒步小记完全同源的背景画法（渐变 + 三颗静态光斑基准，供 backdrop 采样） */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawAppBackground(
    dark: Boolean,
    spots: Boolean = true
) {
    if (dark) {
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF0B1120), Color(0xFF101A2E), Color(0xFF16203A))
            )
        )
    } else {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFF7F8FD), Color(0xFFF5F6FC), Color(0xFFF8F4FC)),
                start = Offset(0f, 0f),
                end = Offset(900f, 1600f)
            )
        )
    }
    if (!spots) return
    val w = size.width
    val h = size.height
    fun spot(c: Color, d: Float, left: Float, top: Float) {
        val center = Offset(left + d / 2f, top + d / 2f)
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(0f to c, 0.68f to Color.Transparent),
                center = center,
                radius = d / 2f
            ),
            radius = d / 2f,
            center = center
        )
    }
    val d1 = w * 0.70f
    spot(if (dark) Color(0xFF6366F1).copy(alpha = 0.26f) else Color(0xFF60A5FA).copy(alpha = 0.30f), d1, -0.14f * w, -0.16f * h)
    val d2 = w * 0.76f
    spot(if (dark) Color(0xFFBE185D).copy(alpha = 0.24f) else Color(0xFFF472B6).copy(alpha = 0.26f), d2, w - d2 + 0.16f * w, h - d2 + 0.14f * h)
    val d3 = w * 0.54f
    spot(if (dark) Color(0xFF0F766E).copy(alpha = 0.22f) else Color(0xFF2DD4BF).copy(alpha = 0.22f), d3, 0.32f * w, -0.20f * h)
}
