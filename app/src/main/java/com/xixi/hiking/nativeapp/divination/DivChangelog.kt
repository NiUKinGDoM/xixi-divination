package com.xixi.hiking.nativeapp.divination

/**
 * 「XiXiの六壬阁」更新日志 —— 独立产品线，从 v1.0.0.0 起算。
 *
 * ★格式对齐待办 app：结构化数据（added / fixed / optimized 三个独立列表），
 *   渲染时按「新增 / 修复 / 优化」三类分组，同类条目组在一起。
 *   不再用【】文本拼接（那是徒步老版的写法，分类挤在一起不好读）。
 */
data class DivVersionNote(
    val version: String,
    val date: String,
    val added: List<String> = emptyList(),
    val fixed: List<String> = emptyList(),
    val optimized: List<String> = emptyList()
)

object DivChangelog {
    val versions = listOf(
        DivVersionNote("v1.0.1.2", "2026-12-13",
            optimized = listOf("启用 R8 混淆发版：安装包从 27MB 瘦身到 5.6MB，功能不变")),

        DivVersionNote("v1.0.1.1", "2026-12-13",
            fixed = listOf("修复更新弹窗显示成徒步小记日志的问题（撞版本号误读内置日志），现显示本产品更新内容")),

        DivVersionNote("v1.0.1.0", "2026-12-13",
            added = listOf(
                "设置→关于新增「占卜方法说明」：两法怎么测、准不准、有何用",
                "变卦在排盘中醒目标注：动爻变爻红底高亮 + 变卦总结行"
            ),
            fixed = listOf("补齐 15 个卦的吉凶标签（坎为水、坤为地等原误显示为平）"),
            optimized = listOf(
                "逐爻分析加入「动爻化六亲」，整体分析加入世应生克与用神取向",
                "新增卦象校验工具，64卦组合/世应/纳甲/变卦穷举核验无误"
            )),

        DivVersionNote("v1.0.0.10", "2026-12-13",
            added = listOf("六爻排盘结果改为独立结果页，顶部加翻牌动画、大字卦名与吉凶标识（与小六壬结果页一致）"),
            fixed = listOf("六爻摇铜钱的爻位展示改为自下而上（初爻在下、上爻在上），与排盘一致"),
            optimized = listOf("六爻排盘结果字号放大，逐爻与整体分析更易读")),

        DivVersionNote("v1.0.0.9", "2026-12-13",
            added = listOf("六爻排盘新增逐爻解读与整体分析"),
            optimized = listOf(
                "应用更名「XiXiの六壬阁」，更贴合东方术数",
                "六神改用精确日干支（按公历日算，时间起卦按所选日期）",
                "首页六爻入口说明更新",
                "「关于」旁版本号加粗放大并标注 vc"
            ),
            fixed = listOf("修复用户档案编辑弹窗「取消」按钮无效")),
        DivVersionNote("v1.0.0.8", "2026-12-13",
            added = listOf(
                "六爻排盘上线：摇铜钱与时间起卦两种起卦法",
                "排盘含本卦/变卦、纳甲地支、六亲、六神、世应、动爻标记与卦辞"
            ),
            optimized = listOf(
                "用户档案移到设置页最上面",
                "当前版本号改到「关于」标题旁，不再单占一行",
                "首页设置入口说明精简"
            )),
        DivVersionNote("v1.0.0.7", "2026-12-13",
            added = listOf("设置页「关于」区显示当前版本号"),
            optimized = listOf(
                "更新日志改成与待办 app 同款：按新增/修复/优化三类分组，同类条目组在一起",
                "页面转场动画按前进/返回区分方向，侧拉返回不再像反的",
                "六爻页返回键位置左对齐，与其他页一致",
                "首页设置入口说明补全"
            )),
        DivVersionNote("v1.0.0.6", "2026-12-13",
            fixed = listOf(
                "用户档案编辑弹窗的黑色边框、取消与保存按钮大小不一",
                "更新日志条目重复、分类混乱",
                "起卦结果页侧拉返回直接回首页的问题"
            )),
        DivVersionNote("v1.0.0.5", "2026-12-13",
            optimized = listOf("换新图标：墨青底 + 白色兑卦，与待办 app 风格一致但底色区分")),
        DivVersionNote("v1.0.0.4", "2026-12-13",
            added = listOf(
                "检测更新：启动自动查、可手动查、应用内下载安装",
                "首页返回双击确认退出"
            ),
            fixed = listOf(
                "农历生辰选完不保存的问题",
                "弹窗透出下层内容",
                "适配安卓侧拉返回手势"
            ),
            optimized = listOf("返回键改成玻璃图标按钮，符合设计语言")),
        DivVersionNote("v1.0.0.3", "2026-12-13",
            added = listOf("起卦结果标注问卦人，多用户档案真正用起来"),
            optimized = listOf(
                "设置页改用原生同款分组/开关，主题切换更好点",
                "卡片样式统一为原生玻璃面板"
            ),
            fixed = listOf(
                "档案弹窗可正常输入，生辰改农历选择",
                "弹窗透出下层内容"
            )),
        DivVersionNote("v1.0.0.2", "2026-12-12",
            added = listOf("设置页新增「更新日志」，可查看各版本更新内容")),
        DivVersionNote("v1.0.0.1", "2026-12-12",
            added = listOf(
                "起卦和结果拆成两个页面，切页带滑动动画",
                "新增设置页：主题三档（跟随系统/浅色/深色）+ 多用户档案（昵称/性别/生辰）",
                "换上新图标：铜钱藏兑卦"
            ),
            optimized = listOf(
                "结果页加翻牌动画，断语排版更清楚",
                "断语扩充：原文、白话、宜/忌、应期、类象、分问事（感情/事业/财运/失物/行人）"
            )),
        DivVersionNote("v1.0.0.0", "2026-12-12",
            added = listOf(
                "小六壬起卦：选农历月日时，一键「现在」填入当前时间",
                "六宫落位（大安/留连/速喜/赤口/小吉/空亡）+ 断语解读",
                "六爻模块开发中，敬请期待"
            ))
    )
}
