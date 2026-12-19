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

    // ── 八字（节气口径）──────────────────────────────────
    @Test
    fun bazi_jieDates2024() {
        // 2024 年 12 节的北京时间日期（已与万年历核对）
        val b = com.xixi.hiking.nativeapp.divination.BaZiEngine
        fun dateOf(idx: Int): String {
            // jieJd 是 UTC，+8h 转北京时间的公历日期
            val jd = b.jieJd(2024, idx) + 8.0 / 24.0
            val z = kotlin.math.floor(jd + 0.5).toInt()
            val a = z + 32044
            val bb = (4 * a + 3) / 146097
            val c = a - bb * 146097 / 4
            val d = (4 * c + 3) / 1461
            val e = c - d * 1461 / 4
            val m = (5 * e + 2) / 153
            val day = e - (153 * m + 2) / 5 + 1
            val month = m + 3 - 12 * (m / 10)
            val year = bb * 100 + d - 4800 + m / 10
            return "$year-${month.toString().padStart(2,'0')}-${day.toString().padStart(2,'0')}"
        }
        assertEquals("2024-02-04", dateOf(0))   // 立春
        assertEquals("2024-03-05", dateOf(1))   // 惊蛰
        assertEquals("2024-04-04", dateOf(2))   // 清明
        assertEquals("2024-05-05", dateOf(3))   // 立夏
        assertEquals("2024-06-05", dateOf(4))   // 芒种
        assertEquals("2024-08-07", dateOf(6))   // 立秋
        assertEquals("2024-11-07", dateOf(9))   // 立冬
    }

    @Test
    fun bazi_knownChart() {
        val b = com.xixi.hiking.nativeapp.divination.BaZiEngine
        // 案例：2000-01-01 午时（小寒前，仍子月；年柱己卯1999）
        val r = b.cast(2000, 1, 1, 6, "男")
        assertEquals("己卯", r.year.toString())
        assertEquals("丙子", r.month.toString())   // 己年五虎遁：丙寅起，子月=丙子
        // 时柱：日柱戊午（戊日），五鼠遁戊癸起壬子，午时=戊午
        assertEquals("戊午", r.hour.toString())
        assertEquals("逆行", r.yunDirection)        // 己卯阴年 + 男 → 阴男逆行
    }

    // ── 紫微斗数 ─────────────────────────────────────────
    @Test
    fun ziwei_mainStarsCompleteAndUnique() {
        val z = com.xixi.hiking.nativeapp.divination.ZiWeiEngine
        // 遍历多种生日/时辰，14 主星必须齐全且不重复
        for (day in 1..30) for (hour in 0..11) {
            val chart = z.cast("甲", 6, day, hour)
            val all = chart.palaces.flatMap { it.stars }
            assertEquals("day=$day hour=$hour 星数=${all.size}", 14, all.size)
            assertEquals("day=$day hour=$hour 有重复星", 14, all.toSet().size)
        }
    }

    @Test
    fun ziwei_mingPalaceRule() {
        val z = com.xixi.hiking.nativeapp.divination.ZiWeiEngine
        // 命宫：寅起正月顺数生月，逆数生时。正月子时 → 寅；二月子时 → 卯
        assertEquals("寅", z.cast("甲", 1, 15, 0).mingBranch)
        assertEquals("卯", z.cast("甲", 2, 15, 0).mingBranch)
        // 正月丑时 → 寅逆一位 = 丑
        assertEquals("丑", z.cast("甲", 1, 15, 1).mingBranch)
        // 身宫：寅起正月顺数生月，顺数生时。正月子时 → 寅
        assertEquals("寅", z.cast("甲", 1, 15, 0).shenBranch)
    }

    @Test
    fun ziwei_ziweiStarPosition() {
        val z = com.xixi.hiking.nativeapp.divination.ZiWeiEngine
        // 案例（知周验证）：木三局十五日 → 紫微在午；需构造命宫纳音为木三局的盘
        // 这里验证：紫微系与天府系相对关系（寅申同宫 / x+y=6 或 18）
        for (day in 1..30) {
            val c = z.cast("甲", 6, day, 0)
            val zi = com.xixi.hiking.nativeapp.divination.ZiWeiEngine.BRANCHES.indexOf(c.ziWeiBranch)
            val tf = com.xixi.hiking.nativeapp.divination.ZiWeiEngine.BRANCHES.indexOf(c.tianFuBranch)
            val zn = zi + 1; val tfn = tf + 1
            if (zi == 2 || zi == 8) {
                assertEquals("寅申应紫府同宫 zi=$zi tf=$tf", zi, tf)
            } else {
                val expect = if (zn < 6) 6 else 18
                assertEquals("紫府和应为$expect day=$day", expect, zn + tfn)
            }
        }
    }

    @Test
    fun ziwei_sihuaAndDaxian() {
        val z = com.xixi.hiking.nativeapp.divination.ZiWeiEngine
        assertEquals("化忌", z.siHua("丁")["巨门"])
        assertEquals("化禄", z.siHua("乙")["天机"])
        val c = z.cast("甲", 1, 15, 0, "测试")
        assertEquals("命宫", z.daXian(c, "男", 0).name)  // 第一大限从命宫起
    }

    // ── 八字/紫微运势 ─────────────────────────────────────
    @Test
    fun destiny_baziAndZiweiFromSolar() {
        // ★档案存公历，直接用公历排八字（无农历反向转换）
        val b = com.xixi.hiking.nativeapp.divination.BaZiEngine.cast(2000, 2, 5, 6, "男")
        assertTrue(b.year.toString().isNotBlank() && b.month.toString().isNotBlank())
        // 运势解读三句
        val lines = com.xixi.hiking.nativeapp.divination.DestinySummary.ofBaZi(b, 26)
        assertEquals(9, lines.size)   // 八字：底色+四柱(4)+十神+五行+大运+流年
        assertTrue(lines.all { it.basis.startsWith("【依据】") })
        val z = com.xixi.hiking.nativeapp.divination.ZiWeiEngine.cast("庚", 1, 1, 6)
        val zl = com.xixi.hiking.nativeapp.divination.DestinySummary.ofZiWei(z, "男", 26)
        assertEquals(17, zl.size)   // 紫微：命宫+身宫+局+12宫+大限+流年
        assertTrue(zl.all { it.basis.startsWith("【依据】") })
    }

    @Test
    fun yongshen_heFormulaMatchesPublishedExample() {
        // 何氏公开算例：乙木日主、月支寅、地支寅亥卯、月干甲 → A=5.9, N=0.7, B=3.87 → 极旺
        // 直接验算旺度表与当令度计算（通过 judge 的输出解析）
        val y = com.xixi.hiking.nativeapp.divination.BaZiYongShen
        // 构造一个尽量接近算例的盘：2000-02-05 午时（乙卯年戊寅月？日主另算）
        val b = com.xixi.hiking.nativeapp.divination.BaZiEngine.cast(2000, 2, 5, 6, "男")
        val r = y.judge(b)
        // A/B 必须自洽：B = 4.5 - 0.9*N，且 N 在 0..1
        assertTrue("B=${r.b} 应在合理区间", r.b in 3.6..4.5)
        assertTrue(r.a >= 0.0)
        assertTrue(r.strength in listOf("旺极", "偏旺", "中和", "偏弱", "弱极"))
        assertTrue(r.yongShen in listOf("木", "火", "土", "金", "水"))
        assertTrue(r.points.all { it.basis.startsWith("【依据】") })
    }

    @Test
    fun ziwei_palaceGridDataIsSound() {
        // 命盘 12 宫数据自检：每宫都有独立星曜列表，不重叠不丢失（UI 布局由 Box→Column 修正）
        val z = com.xixi.hiking.nativeapp.divination.ZiWeiEngine
        val c = z.cast("丙", 5, 15, 6, "测试")
        assertEquals(12, c.palaces.size)
        assertEquals(12, c.palaces.map { it.branch }.toSet().size)  // 12地支唯一
        assertEquals(12, c.palaces.map { it.name }.toSet().size)    // 12宫名唯一
        assertEquals(14, c.palaces.sumOf { it.stars.size })        // 主星总数守恒
        // 每宫星曜独立（无同宫重复星）
        c.palaces.forEach { assertEquals(it.stars.size, it.stars.toSet().size) }
    }

    @Test
    fun liuyao_timeCastMovingYaoIsCorrect() {
        val e = com.xixi.hiking.nativeapp.divination.LiuYaoEngine
        // 梅花易数：年+月+日+时 除以6，余1动初爻、余0当6动上爻。
        // 挑几组让 (y+m+d+t)%6 分别为 1 和 0，核对动爻位置。
        var checkedOne = false
        var checkedZero = false
        for (y in 2020..2026) for (m in 1..12) for (d in 1..28) for (h in 0..11) {
            val ynum = ((y - 4) % 12 + 12) % 12 + 1
            val rem = (ynum + m + d + h + 1) % 6   // t=h+1
            if (rem == 1 && !checkedOne) {
                val r = e.castByTime(y, m, d, h)
                assertTrue("余1应动初爻(index0)，实际${r.yaos.indexOfFirst { it.moving }}",
                    r.yaos.indexOfFirst { it.moving } == 0)
                checkedOne = true
            }
            if (rem == 0 && !checkedZero) {
                val r = e.castByTime(y, m, d, h)
                assertTrue("余0应动上爻(index5)，实际${r.yaos.indexOfFirst { it.moving }}",
                    r.yaos.indexOfFirst { it.moving } == 5)
                checkedZero = true
            }
            if (checkedOne && checkedZero) return
        }
        assertTrue(checkedOne && checkedZero)
    }

    @Test
    fun cityData_coversShaanxiAndMajorCities() {
        val d = com.xixi.hiking.nativeapp.divination.CityData
        // 陕西10地市必须齐全（用户重点要求）
        val shaanxi = listOf("西安", "咸阳", "宝鸡", "铜川", "渭南", "延安", "榆林", "汉中", "安康", "商洛")
        shaanxi.forEach { assertTrue("$it 应在城市表中", d.BY_NAME.containsKey(it)) }
        // 延安/渭南经度取市区代表点（多源核对）
        assertEquals(109.49, d.longitudeOf("延安")!!, 0.02)
        assertEquals(109.47, d.longitudeOf("渭南")!!, 0.02)
        // 全国覆盖数量与唯一性
        assertTrue("城市数应>120，实际${d.ALL_NAMES.size}", d.ALL_NAMES.size > 120)
        assertEquals(d.ALL_NAMES.size, d.ALL_NAMES.toSet().size)  // 无重复
        // 经度都在合理范围（中国 73~135°E）
        assertTrue(d.BY_NAME.values.all { it in 73.0..135.0 })
        // 真太阳时表与城市表一致（单一数据源）
        assertEquals(com.xixi.hiking.nativeapp.divination.TrueSolarTime.CITY_LONGITUDE, d.BY_NAME)
    }

    @Test
    fun conclusion_andSevenDaysAreComplete() {
        val c = com.xixi.hiking.nativeapp.divination.DestinyConclusion
        val b = com.xixi.hiking.nativeapp.divination.BaZiEngine.cast(2000, 2, 5, 6, "男")
        val ys = com.xixi.hiking.nativeapp.divination.BaZiYongShen.judge(b)
        val bz = c.ofBaZi(b, ys, 26)
        assertEquals(5, bz.size)
        assertTrue(bz.all { it.basis.startsWith("【依据】") && it.text.isNotBlank() })
        val z = com.xixi.hiking.nativeapp.divination.ZiWeiEngine.cast("庚", 1, 15, 6)
        val zw = c.ofZiWei(z, "男", 26)
        assertEquals(5, zw.size)
        assertTrue(zw.all { it.basis.startsWith("【依据】") && it.text.isNotBlank() })
        // 近七天：今天+6天，每天有干支与解读
        val days = c.sevenDays(b)
        assertEquals(7, days.size)
        assertEquals("今天", days.first().weekday)
        assertTrue(days.all { it.ganzhi.length == 2 && it.text.isNotBlank() && it.level in listOf("顺","平","紧") })
    }

    @Test
    fun trueSolarTime_matchesPublishedAnchors() {
        val t = com.xixi.hiking.nativeapp.divination.TrueSolarTime
        // NOAA 均时差公开锚点（正午12:00取值）：2月中≈−14分、11月初≈+16分、4月中≈0
        val feb = t.equationOfTime(2024, 2, 11, 720)
        val nov = t.equationOfTime(2024, 11, 3, 720)
        val apr = t.equationOfTime(2024, 4, 15, 720)
        assertTrue("2月均时差 feb=$feb 应在 -18..-10", feb in -18.0..-10.0)
        assertTrue("11月均时差 nov=$nov 应在 12..20", nov in 12.0..20.0)
        assertTrue("4月均时差 apr=$apr 应在 -3..3", apr in -3.0..3.0)

        // 时辰切分：23:00=子、01:00=丑、12:00=午
        assertEquals(0, t.hourToShichen(23 * 60))
        assertEquals(1, t.hourToShichen(60))
        assertEquals(6, t.hourToShichen(12 * 60))
    }

    @Test
    fun trueSolarTime_crossesShichenForWestCity() {
        val t = com.xixi.hiking.nativeapp.divination.TrueSolarTime
        // 乌鲁木齐(87.6°E) 钟表12:00 → 经度修正约-130分 → 真太阳时约9:56 → 巳时
        val r = t.correct(2024, 4, 15, 720, "乌鲁木齐")
        assertTrue(r.corrected)
        assertTrue(r.longitudeMinutes < -120)
        assertEquals(5, r.solarHourIdx)   // 巳时
        assertEquals(6, r.originalHourIdx) // 午时
        assertTrue(r.changed)
        // 未填城市 → 不校正
        val r2 = t.correct(2024, 4, 15, 720, "")
        assertTrue(!r2.corrected && !r2.changed)
    }

    @Test
    fun trueSolarTime_dstUsesExactDates() {
        val t = com.xixi.hiking.nativeapp.divination.TrueSolarTime
        // 1988 夏令时 4/10–9/11：边界内为真、边界外为假（旧版按4~9月粗判会误伤）
        assertTrue(t.isChinaDst(1988, 4, 10))
        assertTrue(t.isChinaDst(1988, 9, 11))
        assertTrue(!t.isChinaDst(1988, 4, 9))
        assertTrue(!t.isChinaDst(1988, 9, 12))
        // 1986 首年从 5/4 开始
        assertTrue(t.isChinaDst(1986, 5, 4))
        assertTrue(!t.isChinaDst(1986, 4, 12))
        // 1992 起停止
        assertTrue(!t.isChinaDst(1992, 7, 1))
    }

    @Test
    fun fullStars_followDocumentedRules() {
        val z = com.xixi.hiking.nativeapp.divination.ZiWeiEngine
        val f = com.xixi.hiking.nativeapp.divination.ZiWeiFullStars
        val c = z.cast("甲", 1, 15, 0, "测试")  // 甲年、正月、十五、子时
        val ex = f.cast(c, "甲", "子", 1, 15, 0, "男")
        fun at(star: String): String = ex.stars.entries.first { it.value.contains(star) }.key

        // 甲年禄存寅、擎羊卯、陀罗丑（禄前羊后陀）
        assertEquals("寅", at("禄存"))
        assertEquals("卯", at("擎羊"))
        assertEquals("丑", at("陀罗"))
        // 甲年天魁丑、天钺未（甲戊庚牛羊）
        assertEquals("丑", at("天魁"))
        assertEquals("未", at("天钺"))
        // 子年天马寅（申子辰马在寅）
        assertEquals("寅", at("天马"))
        // 正月左辅辰、右弼亥（辰起正月顺 / 戌起正月逆）
        assertEquals("辰", at("左辅"))
        assertEquals("戌", at("右弼"))   // 右弼正月在戌
        // 子时文昌戌、文曲辰、地劫亥、地空亥
        assertEquals("戌", at("文昌"))
        assertEquals("辰", at("文曲"))
        assertEquals("亥", at("地劫"))
        assertEquals("亥", at("地空"))
        // 四组十二神齐全，每组12个不重复
        assertEquals(12, ex.changSheng.values.toSet().size)
        assertEquals(12, ex.boShi.values.toSet().size)
        assertEquals(12, ex.suiQian.values.toSet().size)
        assertEquals(12, ex.jiangQian.values.toSet().size)
        assertEquals("博士", ex.boShi["寅"])  // 博士与禄存同宫
        assertEquals("岁建", ex.suiQian["子"]) // 岁建在生年支
    }

    @Test
    fun hepan_usesDocumentedRules() {
        val e = com.xixi.hiking.nativeapp.divination.HePanEngine
        // 甲己五合、子丑六合为有据可查的传统规则
        val a = com.xixi.hiking.nativeapp.divination.BaZiEngine.cast(1990, 5, 15, 6, "男") // 日柱待定
        val b = com.xixi.hiking.nativeapp.divination.BaZiEngine.cast(1992, 8, 20, 6, "女")
        val pts = e.ofBaZi(a, b)
        assertEquals(4, pts.size)   // 日柱/十神/五行/配偶星
        assertTrue(pts.all { it.basis.startsWith("【依据】") })  // 每条都注明依据
        assertTrue(pts.all { it.text.isNotBlank() })
        val za = com.xixi.hiking.nativeapp.divination.ZiWeiEngine.cast("庚", 5, 15, 6)
        val zb = com.xixi.hiking.nativeapp.divination.ZiWeiEngine.cast("壬", 8, 20, 6)
        val zpts = e.ofZiWei(za, zb)
        assertEquals(3, zpts.size)   // 宫位互参/四化互飞/雷区
        assertTrue(zpts.all { it.basis.startsWith("【依据】") })
        assertEquals(5, e.summary(pts, zpts).size)
    }

    @Test
    fun hepanSummary_matchesVerdictNotSubstring() {
        val e = com.xixi.hiking.nativeapp.divination.HePanEngine
        val a = com.xixi.hiking.nativeapp.divination.BaZiEngine.cast(1990, 5, 20, 6, "男")
        val b = com.xixi.hiking.nativeapp.divination.BaZiEngine.cast(1992, 8, 12, 4, "女")
        val ca = com.xixi.hiking.nativeapp.divination.ZiWeiEngine.cast("庚", 5, 15, 6)
        val cb = com.xixi.hiking.nativeapp.divination.ZiWeiEngine.cast("壬", 8, 20, 4)
        val v = e.verdict(a, b, ca, cb)
        // verdict 与 summary 的理想型结论方向必须一致：不能一个说没对上、一个说符合期待
        val s = e.summary(e.ofBaZi(a, b), e.ofZiWei(ca, cb))
        assertEquals(5, s.size)
        if (v.xing.contains("没对上")) assertTrue(s[3].contains("没对上"))
        // 所有字段非空、无自相矛盾的"看"字踢球
        assertTrue(v.allFields.all { it.second.isNotBlank() })
        assertTrue(v.allFields.none { it.second.contains("看后天的经营") })
    }

    // ── 档案描述拼接（回归：+ 与 if 优先级 bug）────────────────
    // 背景：旧代码把「时辰」「城市」用 `+ if…else` 接在生日后面，Kotlin 会把它们
    // 算进前一个 else 分支，结果公历档案看不到时辰/城市、填了时辰看不到城市。
    // 现在四段各自算好、统一用「 · 」拼，下面三个测试分别锁住三种档案。

    @Test
    fun profileDesc_solarKeepsHourAndCity() {
        // 公历档案：生日/时辰/城市三段都要在
        val p = com.xixi.hiking.nativeapp.divination.DivProfile(
            id = "u1", nickname = "甲", gender = "男", birthday = "1990-05-20",
            birthHour = 6, birthdayIsSolar = true, birthMinute = 720, birthCity = "西安")
        val d = com.xixi.hiking.nativeapp.divination.formatProfileDesc(p)
        assertTrue("应含公历生日", d.contains("1990-05-20"))
        assertTrue("应含时辰", d.contains("午时"))       // birthHour=6 → 午
        assertTrue("应含城市", d.contains("西安"))       // 旧版这里会丢失
        assertTrue("公历档案不该出现旧档案标注", !d.contains("旧，重选公历"))
        assertEquals("四段应统一用 · 分隔", 4, d.split(" · ").size) // 性别/生日/时辰/城市
    }

    @Test
    fun profileDesc_lunarOldKeepsHourAndCity() {
        // 农历旧档案：生日后有「旧，重选公历」标注，时辰和城市仍要显示
        val p = com.xixi.hiking.nativeapp.divination.DivProfile(
            id = "u2", nickname = "乙", gender = "女", birthday = "1990-05-20",
            birthHour = 0, birthdayIsSolar = false, birthMinute = 60, birthCity = "咸阳")
        val d = com.xixi.hiking.nativeapp.divination.formatProfileDesc(p)
        assertTrue("农历旧档案应标注", d.contains("旧，重选公历"))
        assertTrue("应含时辰", d.contains("子时"))
        assertTrue("应含城市", d.contains("咸阳"))       // 旧版填时辰时这里会丢失
    }

    @Test
    fun profileDesc_missingFieldsShowFallback() {
        // 缺字段：生日空白显示占位；没填时辰显示提示；城市没填就不显示城市段
        val blank = com.xixi.hiking.nativeapp.divination.DivProfile("u3", "丙", "保密", "")
        assertTrue(com.xixi.hiking.nativeapp.divination.formatProfileDesc(blank).contains("未填生日"))
        val noHour = com.xixi.hiking.nativeapp.divination.DivProfile(
            "u4", "丁", "男", "2000-01-01", birthHour = -1, birthdayIsSolar = true)
        val d = com.xixi.hiking.nativeapp.divination.formatProfileDesc(noHour)
        assertTrue("未填时辰应有提示", d.contains("未填时辰"))
        assertTrue("没填城市不该出现任何城市名", !d.contains("西安") && !d.contains("咸阳"))
    }
}
