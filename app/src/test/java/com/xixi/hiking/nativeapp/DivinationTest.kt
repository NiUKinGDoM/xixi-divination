package com.xixi.hiking.nativeapp

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.xixi.hiking.nativeapp.divination.DivinationApp
import com.xixi.hiking.nativeapp.divination.DivChangelog
import com.xixi.hiking.nativeapp.divination.LiuRenData
import com.xixi.hiking.nativeapp.divination.LiuRenEngine
import com.xixi.hiking.nativeapp.ui.theme.HikingTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 六爻小六壬自测：
 *  ① 起卦算法正确性（纯逻辑）
 *  ② 页面拆分与流程：首页 → 起卦 → 结果、首页 → 设置
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DivinationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setup() {
        composeRule.setContent {
            HikingTheme(darkTheme = false) {
                DivinationApp(themeMode = "light", onThemeChange = {})
            }
        }
        composeRule.waitForIdle()
    }

    // ── 算法 ────────────────────────────────────────────────
    @Test
    fun cast_monthStartsAtDaAn() {
        for (m in 1..7) {
            val r = LiuRenEngine.cast(m, 1, 0)
            assertEquals(LiuRenData.palaces[(m - 1) % 6].name, r.monthPalaceName)
        }
    }

    @Test
    fun cast_firstDayFirstHour_isDaAn() {
        assertEquals("大安", LiuRenEngine.cast(1, 1, 0).result.name)
    }

    @Test
    fun cast_shichenAdvances() {
        assertEquals("大安", LiuRenEngine.cast(1, 1, 0).result.name)
        assertEquals("留连", LiuRenEngine.cast(1, 1, 1).result.name)
        assertEquals("速喜", LiuRenEngine.cast(1, 1, 2).result.name)
    }

    @Test
    fun cast_fullCycle_wrapsCorrectly() {
        val r = LiuRenEngine.cast(1, 15, 6)
        assertEquals("大安", r.monthPalaceName)
        assertEquals("速喜", r.dayPalaceName)
        assertEquals("速喜", r.result.name)
    }

    @Test
    fun palace_hasRichContent() {
        // 文案增强：每宫都有宜/忌/应期/类象/分问事
        LiuRenData.palaces.forEach { p ->
            assertTrue(p.yi.isNotBlank())
            assertTrue(p.ji.isNotBlank())
            assertTrue(p.timing.isNotBlank())
            assertTrue(p.image.isNotBlank())
            assertTrue(p.matters.size >= 5)
        }
    }

    @Test
    fun changelog_isStructuredAndNoDuplicate() {
        // 结构化：版本号唯一；每版内同类条目不重复
        val versions = DivChangelog.versions.map { it.version }
        assertEquals("版本号重复", versions.size, versions.distinct().size)
        DivChangelog.versions.forEach { v ->
            val items = v.added + v.fixed + v.optimized
            assertEquals("${v.version} 有重复条目", items.size, items.distinct().size)
        }
        // 最新版本有内容（不要求每类都有）
        val latest = DivChangelog.versions.first()
        assertTrue(latest.added.isNotEmpty() || latest.fixed.isNotEmpty() || latest.optimized.isNotEmpty())
    }

    // ── UI 流程（拆页） ─────────────────────────────────────
    @Test
    fun ui_homeHasThreeEntries() {
        setup()
        composeRule.onNodeWithText("小六壬").fetchSemanticsNode()
        composeRule.onNodeWithText("六爻").fetchSemanticsNode()
        composeRule.onNodeWithText("设置").fetchSemanticsNode()
    }

    @Test
    fun ui_navigateToCastPage() {
        setup()
        composeRule.onNodeWithText("小六壬").performClick()
        composeRule.waitForIdle()
        // 起卦页：有"现在"和"起 卦"，结果页的"断语"此时不该在
        composeRule.onNodeWithText("现在").fetchSemanticsNode()
        composeRule.onNodeWithText("起 卦").fetchSemanticsNode()
    }

    @Test
    fun ui_castNavigatesToResultPage() {
        setup()
        composeRule.onNodeWithText("小六壬").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("起 卦").performScrollTo().performClick()
        composeRule.waitForIdle()
        // 结果页有结构化文案
        composeRule.onNodeWithText("应期").fetchSemanticsNode()
        composeRule.onNodeWithText("分问事").fetchSemanticsNode()
        composeRule.onNodeWithText("再起一卦").fetchSemanticsNode()
    }

    @Test
    fun ui_settingsPageHasThemeAndProfiles() {
        setup()
        composeRule.onNodeWithText("设置").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("跟随系统外观模式").fetchSemanticsNode()
        composeRule.onNodeWithText("用户档案").fetchSemanticsNode()
        composeRule.onNodeWithText("添加用户").fetchSemanticsNode()
        composeRule.onNodeWithText("更新日志").fetchSemanticsNode()
        composeRule.onNodeWithText("检测更新").fetchSemanticsNode()
    }

    @Test
    fun ui_changelogDialogOpens() {
        setup()
        composeRule.onNodeWithText("设置").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("更新日志").performScrollTo().performClick()
        composeRule.waitForIdle()
        // 弹窗里有「最新」徽章（设置页也有版本号，用弹窗独有的文案区分）
        composeRule.onNodeWithText("最新").fetchSemanticsNode()
    }
}
