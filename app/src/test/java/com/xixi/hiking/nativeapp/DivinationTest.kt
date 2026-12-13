package com.xixi.hiking.nativeapp

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.xixi.hiking.nativeapp.divination.DivinationApp
import com.xixi.hiking.nativeapp.divination.DivChangelog
import com.xixi.hiking.nativeapp.divination.LiuRenData
import com.xixi.hiking.nativeapp.divination.LiuRenEngine
import com.xixi.hiking.nativeapp.divination.Hexagrams
import com.xixi.hiking.nativeapp.divination.BaGua
import com.xixi.hiking.nativeapp.divination.CoinToss
import com.xixi.hiking.nativeapp.divination.LiuYaoEngine
import com.xixi.hiking.nativeapp.divination.liuQin
import com.xixi.hiking.nativeapp.divination.LunarCalendar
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

    // ── 六爻算法 ───────────────────────────────────────────
    @Test
    fun liuyao_hasAll64Hexagrams() {
        assertEquals("64卦不全", 64, Hexagrams.size())
    }

    @Test
    fun liuyao_coinToss_yangYangRules() {
        // 三背(heads=0)=老阳9动、三字(3)=老阴6动、少阳(2)=7静、少阴(1)=8静
        assertTrue(CoinToss(0).yang); assertTrue(CoinToss(0).moving)
        assertEquals(9, CoinToss(0).number)
        assertTrue(!CoinToss(3).yang); assertTrue(CoinToss(3).moving)
        assertEquals(6, CoinToss(3).number)
        assertTrue(CoinToss(2).yang); assertTrue(!CoinToss(2).moving)
        assertTrue(!CoinToss(1).yang); assertTrue(!CoinToss(1).moving)
    }

    @Test
    fun liuyao_qianIntoAllYang_hasCorrectNaJia() {
        // 乾为天：六爻地支 子寅辰午申戌，世6应3，全阳无动
        val r = LiuYaoEngine.cast((0 until 6).map { CoinToss(0) }) // 全老阳
        assertEquals("乾为天", r.benName)
        assertEquals(listOf("子","寅","辰","午","申","戌"), r.yaos.map { it.branch })
        assertEquals(6, r.shi); assertEquals(3, r.ying)
        assertTrue(r.yaos[5].isShi); assertTrue(r.yaos[2].isYing)
        // 乾宫金：初爻子水=我克者? 子水金生水→子孙(我生者)
        assertEquals("子孙", r.yaos[0].liuQin)
    }

    @Test
    fun liuyao_allMoving_becomesChanged() {
        // 全老阳动 → 本卦乾为天，变卦坤为地
        val r = LiuYaoEngine.cast((0 until 6).map { CoinToss(0) })
        assertEquals("坤为地", r.bianName)
        assertTrue(r.yaos.all { it.moving })
    }

    @Test
    fun liuyao_liuQin_relationships() {
        // 以金为"我"：巳火克金=官鬼，卯木=妻财(金克木)，子水=子孙(金生水)，辰土=父母(土生金)，申金=兄弟
        assertEquals("官鬼", liuQin("金", "巳"))
        assertEquals("妻财", liuQin("金", "卯"))
        assertEquals("子孙", liuQin("金", "子"))
        assertEquals("父母", liuQin("金", "辰"))
        assertEquals("兄弟", liuQin("金", "申"))
    }

    @Test
    fun liuyao_hexFortune_labels() {
        assertEquals(com.xixi.hiking.nativeapp.divination.Fortune.GOOD,
            com.xixi.hiking.nativeapp.divination.Hexagrams.info("乾", "乾").fortune)
        assertEquals(com.xixi.hiking.nativeapp.divination.Fortune.BAD,
            com.xixi.hiking.nativeapp.divination.Hexagrams.info("坤", "乾").fortune)
    }

    @Test
    fun question_options_map_to_yongshen() {
        val d = com.xixi.hiking.nativeapp.divination.DivQuestions
        assertEquals(10, d.ALL.size)                       // 固定 10 项，不让手输
        assertEquals("妻财", d.of("求财投资")!!.yongShen)
        assertEquals("官鬼", d.of("事业工作")!!.yongShen)
        assertEquals("父母", d.of("学业考试")!!.yongShen)
        // 感情问事按性别区分用神
        assertEquals("妻财", d.yongShenFor("感情婚姻", "男"))
        assertEquals("官鬼", d.yongShenFor("感情婚姻", "女"))
    }

    @Test
    fun question_focuses_analysis() {
        // 乾为天：六亲含妻财，选「求财投资」后分析应聚焦妻财而非泛泛
        val tosses = List(6) { com.xixi.hiking.nativeapp.divination.CoinToss(2) }
        val r = com.xixi.hiking.nativeapp.divination.LiuYaoEngine.cast(
            tosses, "甲", "子", "甲子日", monthBranch = "寅")
        val general = com.xixi.hiking.nativeapp.divination.overallAnalysis(r)
        val focused = com.xixi.hiking.nativeapp.divination.overallAnalysis(r, "求财投资")
        assertTrue(focused.any { it.contains("所问") && it.contains("求财投资") })
        assertTrue(focused.any { it.contains("用神") })
        assertTrue(focused.any { it.contains("旺衰") && it.contains("月建寅") })
        assertTrue(general.none { it.contains("所问") })
    }

    @Test
    fun summary_isPlainAndMatchesQuestion() {
        val tosses = List(6) { com.xixi.hiking.nativeapp.divination.CoinToss(2) }
        val r = com.xixi.hiking.nativeapp.divination.LiuYaoEngine.cast(
            tosses, "甲", "子", "甲子日", monthBranch = "寅")
        val sum = com.xixi.hiking.nativeapp.divination.DivSummary.ofLiuYao(r, "求财投资")
        assertEquals(3, sum.size)   // 三句大白话
        assertEquals(listOf("这事怎么样", "关键看什么", "建议怎么做"), sum.map { it.title })
        assertTrue(sum[1].text.contains("妻财"))  // 问财 → 锁定妻财用神
        assertTrue(sum[0].text.length in 8..60)   // 结论简短
        // 小六壬总结
        val lr = com.xixi.hiking.nativeapp.divination.LiuRenEngine.cast(1, 1, 0)
        val ls = com.xixi.hiking.nativeapp.divination.DivSummary.ofLiuRen(lr, "感情")
        assertEquals(3, ls.size)
        assertTrue(ls[0].text.contains("落"))
    }

    @Test
    fun ganzhi_knownJiaziDays() {
        // 两个已知甲子日，差 18360=60×306，互证基准正确
        assertEquals("甲" to "子", LunarCalendar.ganzhiOfDay(1949, 10, 1))
        assertEquals("甲" to "子", LunarCalendar.ganzhiOfDay(2000, 1, 7))
        // 次日应为乙丑
        assertEquals("乙" to "丑", LunarCalendar.ganzhiOfDay(1949, 10, 2))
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
        composeRule.onNodeWithText("设置", substring = false).performScrollTo().performClick()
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
        composeRule.onNodeWithText("设置", substring = false).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("更新日志").performScrollTo().performClick()
        composeRule.waitForIdle()
        // 弹窗里有「最新」徽章（设置页也有版本号，用弹窗独有的文案区分）
        composeRule.onNodeWithText("最新").fetchSemanticsNode()
    }
}
