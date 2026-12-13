package com.xixi.hiking.nativeapp.ui.settings

import com.xixi.hiking.nativeapp.R
import com.xixi.hiking.nativeapp.ui.safeClickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Copyright
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Hiking
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Signpost
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xixi.hiking.nativeapp.BuildConfig
import com.xixi.hiking.nativeapp.data.GallerySaver
import com.xixi.hiking.nativeapp.data.Prefs
import com.xixi.hiking.nativeapp.data.Updater
import com.xixi.hiking.nativeapp.ui.GlassButton
import com.xixi.hiking.nativeapp.ui.GlassOverlay
import com.xixi.hiking.nativeapp.ui.theme.Ink
import com.xixi.hiking.nativeapp.ui.theme.LocalIsDark
import com.xixi.hiking.nativeapp.ui.theme.Radii
import com.xixi.hiking.nativeapp.ui.theme.DangerRed

/**
 * 关于页的四个弹窗：更新日志 / 隐私政策 / 免责声明 / 支持作者。
 *
 * ★★★2026-11-03 用户：「支持作者、免责声明、隐私政策、更新日志的内容和格式，
 *   对齐 web 版本，缺少的内容给我补全。」
 *
 * 之前这一版是我自己捏的：把 Web 的十几条条款压成了几段短句，
 * 格式也是「粗标题 + 一段黑字」，越权、越简洁，法务信息反而丢了。
 * 更糟的是「支持作者」里写了个占位邮箱 `niuxc@example.com（换成你自己的邮箱）`，
 * 还写着"赞赏码可放在官网" —— 等于什么都没给。
 *
 * 现按 Web 版逐条对齐：
 *   · 格式 → Web `.dmi-group`：每条一块淡灰圆角卡，左侧 15dp 靛蓝图标，
 *            标题 13sp/600，正文 12sp/1.6 行高。不再是"裸标题 + 裸正文"。
 *   · 隐私 → 11 条（补上「个人信息安全事件的通知」「未成年人保护」
 *            以及完整的联系方式/适用法律两段）
 *   · 免责 → 11 条（补上「请走正规路线」「官方渠道与内容来源」
 *            「知识产权」「条款变更与适用法律」）
 *   · 支持 → 恢复 Web 的两步流程：渠道（微信/支付宝）→ 收款码大图 + 保存到相册
 *   · 更新日志 → Web 的排版：只展示最近 3 个版本、首个带「本次更新」徽章、
 *           底部一行 Made by XiXi（原来是把 36 个版本全堆进可折叠列表）
 */

// ═══════════════════════════════════════════════════════════════
//  通用：条文卡（1:1 复刻 Web .dmi-group）
// ═══════════════════════════════════════════════════════════════

@Composable
private fun Clause(icon: ImageVector, title: String, body: String) {
    LegalClauseCard(icon, title) {
        Text(
            body,
            // Web: .dmi-body 12px / line-height 1.6 / #1e293b（深 #a3b1c6）
            fontSize = 12.sp,
            lineHeight = 19.sp,
            color = if (LocalIsDark.current) Color(0xFFA3B1C6) else Color(0xFF1E293B)
        )
    }
}

/**
 * 条文卡（Web `.dmi-group`）——正文是可组合插槽，给「法务同意页」用
 * （那一页要在条款正文里塞两个可点击的《隐私政策》《免责声明》链接）。
 */
@Composable
fun LegalClauseCard(
    icon: ImageVector,
    title: String,
    body: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val isDark = LocalIsDark.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(10.dp))
            // Web: rgba(148,163,184,0.10) / 深色 white 0.06
            .background(
                if (isDark) Color.White.copy(alpha = 0.06f)
                else Color(0xFF94A3B8).copy(alpha = 0.10f)
            )
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Icon(
            icon, null,
            // Web: .dmi-ic 15px #4f46e5 / 深色 #818cf8
            tint = if (isDark) Color(0xFF818CF8) else Color(0xFF4F46E5),
            modifier = Modifier.padding(top = 1.dp).size(15.dp)
        )
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                // Web: .dmi-title 13px / 600 / #0f172a（深 #e5e7eb）
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isDark) Color(0xFFE5E7EB) else Color(0xFF0F172A),
                modifier = Modifier.padding(bottom = 2.dp)
            )
            body()
        }
    }
}

@Composable
private fun DocDialog(
    title: String,
    icon: ImageVector,
    onDismiss: () -> Unit,
    maxHeightFraction: Float = 0.80f,
    content: @Composable () -> Unit
) {
    val isDark = LocalIsDark.current
    GlassOverlay(
        onDismiss = onDismiss,
        maxWidthFraction = 0.92f,
        corner = 20,
        maxHeightFraction = maxHeightFraction
    ) {
        Column(Modifier.fillMaxWidth()) {
            // Web .confirm-modal-title：图标 #4f46e5 + 标题
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    icon, null,
                    tint = if (isDark) Color(0xFF818CF8) else Color(0xFF4F46E5),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    title, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                content()
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════
//  隐私政策（11 条 · 对齐 Web showPrivacyPolicyModal）
// ═══════════════════════════════════════════════════════════════

@Composable
fun PrivacyPolicyDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val agreedVersion = remember {
        runCatching { Prefs.getString(ctx, Prefs.KEY_LEGAL_AGREED, "") }.getOrDefault("")
    }
    val agreedAt = remember {
        runCatching { Prefs.getString(ctx, Prefs.KEY_LEGAL_AGREED_AT, "") }.getOrDefault("")
    }

    DocDialog("隐私政策", Icons.Filled.Security, onDismiss, maxHeightFraction = 0.86f) {
        Clause(
            Icons.Filled.Info, "适用范围与生效",
            "本政策适用于「XiXiの六壬阁」应用（Android 版，以下统称本应用）——一款传统术数文化娱乐工具。" +
                "本应用由 xixi 独立开发与维护（下称「开发者」或「我们」）。生效日期：2026-12-13；" +
                "本政策随版本迭代更新；若变更涉及你的权利或个人信息处理方式的重大变化，" +
                "我们会更新条款版本号并在应用内重新征求你的同意。"
        )
        Clause(
            Icons.Filled.Storage, "一、数据存储位置与期限",
            "本应用是纯本地工具：用户档案（昵称、性别、公历生日、出生时辰、出生城市）、卦例、主题偏好全部保存在你的设备上。" +
                "本应用不设账号体系，不收集、不上传你的个人身份信息、行为数据、设备标识与位置信息，" +
                "也未接入任何统计、广告或推送 SDK。存储期限由你决定 —— 卸载应用即可清除本机全部数据。"
        )
        Clause(
            Icons.Filled.Storage, "二、无云备份、无账号",
            "本应用不提供云备份功能，数据不会同步到任何云端或第三方服务器，也不存在账号注册与登录。" +
                "你的档案与卦例只存在于本机，请自行留意设备安全。"
        )
        Clause(
            Icons.Filled.Share, "三、信息共享、转让与公开披露",
            "本应用不会向任何第三方出售、出租、共享、转让或公开披露你的数据，也不存在与合作方共享数据的情形。" +
                "开发者不持有你的数据，任何第三方均无法通过本应用获取你的档案、生辰或卦例。"
        )
        Clause(
            Icons.Filled.Wifi, "四、联网行为与第三方服务",
            "本应用唯一的联网行为是「检查更新」：请求 GitHub Releases 接口查询最新版本号，仅产生常规网络请求信息" +
                "（IP、User-Agent），不含你的档案、生辰、卦例或身份信息；GitHub 服务器位于中国境外，" +
                "可能构成个人信息的跨境传输 —— 若你不希望发生该传输，可在完全离线（如飞行模式）下使用本应用，" +
                "离线不影响排盘、查看与存档等全部核心功能，仅无法获知是否有新版本。除此之外，本应用不请求任何网络权限、" +
                "不接入任何第三方服务。"
        )
        Clause(
            Icons.Filled.Security, "五、数据安全措施",
            "本地数据随应用沙箱隔离；不申请通讯录、短信、通话记录、精确位置等与功能无关的权限。" +
                "同时请理解：任何存储方式都无法保证绝对安全，卸载应用会清除数据且无法找回。"
        )
        Clause(
            Icons.Filled.ReportProblem, "六、个人信息安全事件的通知",
            "本应用的数据默认只存在于你自己的设备上，开发者并不持有你的数据，因此不存在「服务端数据被批量获取」的情形。" +
                "即便如此，一旦发现你的个人信息发生或可能发生泄露、篡改或丢失，我们会立即采取补救措施" +
                "（如暂停相关功能、尽快发布修复版本），并通过应用内弹窗与更新日志如实告知事件基本情况、" +
                "可能造成的影响、已采取的措施及你可以采取的应对建议；同时依法向履行个人信息保护职责的部门报告。"
        )
        Clause(
            Icons.Filled.Rule, "七、你的权利",
            "查阅与更正：全部档案与卦例在应用内可见、可改；删除：可在应用内删除档案与卦例；" +
                "撤回同意：可停止使用并卸载本应用，本机数据随之清除。上述权利均无需向开发者申请，" +
                "你在应用内即可直接行使。"
        )
        Clause(
            Icons.Filled.ChildCare, "八、未成年人保护",
            "本应用不面向 14 周岁以下儿童单独提供服务。未成年人应在监护人指导下使用。"
        )
        Clause(
            Icons.Filled.VpnKey, "九、权限清单与用途",
            "本应用只申请网络访问权限，用于检查更新；另有「存储写入」仅针对 Android 9 及以下，" +
                "用于把收款码保存到相册。以上均可在系统设置中拒绝，拒绝不影响排盘、查看与存档等核心功能。" +
                "以下能力不需要任何授权：点按震动由系统触感接口提供。"
        )
        Clause(
            Icons.Filled.Update, "十、政策更新",
            "本政策随功能迭代更新，最新内容始终在本页展示。若更新涉及你的权利或个人信息处理方式的重大变化，" +
                "我们会更新条款版本号，并在应用内重新征求你的同意 —— 你需再次阅读并勾选同意后方可继续使用；" +
                "不同意时可停止使用并卸载本应用。"
        )
        Clause(
            Icons.Filled.Gavel, "十一、适用法律",
            "本应用的运营者为 xixi（GitHub：NiUKinGDoM）。本政策的订立、效力、解释与争议解决均适用中华人民共和国法律；" +
                "因本政策发生争议的，双方应友好协商解决，协商不成的，可依法向有管辖权的人民法院提起诉讼。"
        )

        if (agreedVersion.isNotBlank()) {
            Text(
                if (agreedAt.isNotBlank()) "你已于 ${fmtStamp(agreedAt)} 同意本政策（条款版本 $agreedVersion）"
                else "你已同意本政策（条款版本 $agreedVersion）",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════════
//  免责声明（11 条 · 传统术数娱乐工具）
// ═══════════════════════════════════════════════════════════════

@Composable
fun DisclaimerDialog(onDismiss: () -> Unit) {
    DocDialog("免责声明", Icons.Filled.Info, onDismiss, maxHeightFraction = 0.86f) {
        Clause(
            Icons.Filled.Info, "一、服务性质：文化娱乐工具，不是科学预测",
            "本应用是一款传统术数文化娱乐工具，提供小六壬、六爻、八字、紫微斗数等传统方法的程序化排盘与解读。" +
                "它不构成科学预测，不提供医疗、投资、法律、婚恋等重大决策依据，不能替代专业人士的意见。"
        )
        Clause(
            Icons.Filled.FactCheck, "二、结果仅供参考",
            "排盘结果基于传统规则与固定文案库推演，未经科学实证。其中量化模型（如喜用神旺衰打分）属命理教学流派模型、" +
                "非命理公认定理；不同流派对长生十二神顺逆、四化口诀、是否使用真太阳时等存在分歧，本应用的取舍口径已在" +
                "「方法说明」中注明。结果仅供自我认知与传统文化娱乐参考。"
        )
        Clause(
            Icons.Filled.Rule, "三、不承诺准确",
            "本应用不承诺任何解读结果必然应验，不对依据结果作出的决定承担责任。请把现实条件、专业意见与自己的判断放在第一位。"
        )
        Clause(
            Icons.Filled.Info, "四、无付费解锁",
            "本应用所有功能完全免费，没有买断、没有解锁码、没有付费门槛。应用内「支持作者」为自愿打赏，" +
                "打赏与否不影响任何功能。"
        )
        Clause(
            Icons.Filled.Warning, "五、风险自担",
            "因使用或依据本应用结果所产生的任何后果，由使用者自行承担。涉及健康、财务、法律、人身安全等事项，" +
                "请务必咨询具备资质的专业人士。"
        )
        Clause(
            Icons.Filled.Backup, "六、数据安全与备份责任",
            "你的数据默认仅存于本机。卸载应用、清除数据、设备损坏或丢失均可能导致数据丢失；" +
                "本应用不提供云备份，开发者无法找回你本机丢失的数据。"
        )
        Clause(
            Icons.Filled.CloudOff, "七、第三方服务",
            "应用内「检查更新」依赖 GitHub Releases；「支持作者」的收款码由你自行通过微信或支付宝完成，" +
                "相关支付行为适用对应平台的条款。上述服务的可用性、内容变更或数据处理行为不由开发者控制，" +
                "开发者不就此承担赔偿责任。"
        )
        Clause(
            Icons.Filled.Public, "八、渠道与内容来源",
            "本应用的源码仓库为 GitHub 上的 xixi-divination 项目。功能、界面与更新内容一律以你设备上实际运行的版本为准。" +
                "请从官方渠道获取安装包；从非官方渠道下载或他人二次打包的版本，开发者无法保证其安全性与完整性，" +
                "由此产生的后果由获取者自行承担。"
        )
        Clause(
            Icons.Filled.Balance, "九、责任限制",
            "在适用法律允许的最大范围内，开发者不对因使用或无法使用本应用所致的间接、附带或衍生损失" +
                "（包括但不限于数据丢失、决策失误）承担赔偿责任。本条不排除或限制依法不得排除、限制的责任；" +
                "如相关法律另有强制性规定，以该法律规定为准。"
        )
        Clause(
            Icons.Filled.Copyright, "十、知识产权",
            "本应用的界面设计、图标与程序代码归开发者所有；传统术数规则与文案属传统文化公共知识。" +
                "请勿对本应用进行反向工程、二次打包或用于商业用途。"
        )
        Clause(
            Icons.Filled.Gavel, "十一、条款变更与适用法律",
            "本声明可能随版本更新调整，更新后在本页展示；若调整涉及你的重要权益，我们会在应用内重新征求你的同意。" +
                "你继续使用本应用即视为接受更新后的条款，如不同意请停止使用并卸载。本声明适用中华人民共和国法律；" +
                "因本声明或使用本应用发生争议的，双方应友好协商解决，协商不成的，可依法向有管辖权的人民法院提起诉讼。" +
                "生效日期：2026-12-13；最近更新：2026-12-13。"
        )
    }
}

// ═══════════════════════════════════════════════════════════════
//  更新日志（★2026-11-04 回到「可展开的全部版本」那一版）
// ═══════════════════════════════════════════════════════════════

/**
 * 更新日志。
 *
 * ★★2026-11-04 用户：「更新日志没有关闭按钮，其实我更喜欢你之前做的那个，改回去吧」
 *
 *   上一版我按 Web 的排版只显示最近 3 个版本 —— 看起来是"对齐了 Web"，
 *   但代价是：老版本再也翻不到，而且我把底部的「关闭」条一起去掉了
 *   （为了不让三个按钮挤在一起），结果只能点空白或返回键退出，很难用。
 *
 *   现在回到之前那版：**全部版本都在、默认只展开最新一版、历史版本点一下展开**，
 *   底部保留「关闭」。它比 Web 多的是"能翻历史"，少的是"必须滚很久"。
 */
// ═══════════════════════════════════════════════════════════════
//  支持作者（Web 两步：渠道 → 收款码 + 保存到相册）
// ═══════════════════════════════════════════════════════════════

@Composable
fun SupportDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var step by remember { mutableStateOf(0) }        // 0 = 选渠道，1 = 微信码，2 = 支付宝码
    var toast by remember { mutableStateOf<String?>(null) }

    GlassOverlay(
        onDismiss = onDismiss,
        maxWidthFraction = 0.88f,
        corner = 20,
        maxHeightFraction = 0.82f,
        bottomClose = false
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Favorite, null, tint = Color(0xFFE11D48), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (step == 0) "支持作者" else if (step == 1) "微信收款" else "支付宝收款",
                    fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(10.dp))

            if (step == 0) {
                // ★用户定：全部功能免费、无买断无解锁；这里只是自愿打赏
                Text(
                    "XiXiの六壬阁所有功能完全免费，没有买断、没有解锁码。\n" +
                    "如果这个工具帮到了你，欢迎自愿打赏支持，谢谢你的鼓励！",
                    fontSize = 13.sp, lineHeight = 21.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    // 微信 / 支付宝：Web 是两个语义色描边按钮（绿 #047857 / 蓝 #0057b8）
                    PayButton("微信", Color(0xFF07C160), Modifier.weight(1f)) { step = 1 }
                    PayButton("支付宝", Color(0xFF1677FF), Modifier.weight(1f)) { step = 2 }
                }
                Spacer(Modifier.height(9.dp))
                GlassButton("关闭", onClick = com.xixi.hiking.nativeapp.ui.LocalOverlayClose.current)
            } else {
                val isWx = step == 1
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = androidx.compose.ui.res.painterResource(
                            if (isWx) R.drawable.support_qr_wechat else R.drawable.support_qr_alipay
                        ),
                        contentDescription = if (isWx) "微信收款码" else "支付宝收款码",
                        contentScale = ContentScale.Fit,
                        // 微信码 800×1089、支付宝 800×1200 ⇒ 按 300dp 高度 Fit 出来约 220dp 宽
                        // （Web 是 min(70vw,254px)，这里取同一观感）
                        modifier = Modifier.fillMaxWidth().height(300.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "保存二维码到相册后，打开${if (isWx) "微信" else "支付宝"}「扫一扫」，" +
                        "点相册选图付款",
                    fontSize = 12.sp, lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (toast != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(toast!!, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Box(Modifier.weight(1f)) {
                        GlassButton("返回", onClick = { step = 0; toast = null })
                    }
                    Box(Modifier.weight(1f)) {
                        GlassButton(
                            "保存二维码",
                            primary = true,
                            onClick = {
                                val ok = GallerySaver.saveDrawable(
                                    ctx,
                                    if (isWx) R.drawable.support_qr_wechat else R.drawable.support_qr_alipay,
                                    if (isWx) "xixi-support-wechat" else "xixi-support-alipay"
                                )
                                toast = if (ok) "已保存到系统相册" else "存失败，可截图"
                            }
                        )
                    }
                }
            }
        }
    }
}

/** ISO 时间戳 → 本地可读（yyyy-MM-dd HH:mm），对齐 Web `formatLegalStamp` */
internal fun fmtStamp(iso: String): String = runCatching {
    val d = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US).parse(iso)
        ?: java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).parse(iso)
    java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(d!!)
}.getOrDefault(iso)

/** 微信/支付宝语义色按钮（Web 是绿/蓝描边玻璃，不是主按钮） */
@Composable
private fun PayButton(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(Radii.BUTTON.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.50f), RoundedCornerShape(Radii.BUTTON.dp))
            .safeClickable(onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

// ═══════════════════════════════════════════════════════════════
//  检查更新结果
// ═══════════════════════════════════════════════════════════════

@Composable
fun UpdateAvailableDialog(
    release: Updater.Release,
    /** 开始下载（下载、校验、拉安装器都在 ApkDownloader 里串好了） */
    onStart: () -> Unit,
    onDismiss: () -> Unit
) {
    // ★★2026-11-09 从"跳浏览器下载"改成**应用内下载安装**（对齐网页版那套）。
    //   状态住在 ApkDownloader 这个单例里，所以关掉弹窗也在继续下，
    //   再打开还能看到进度 —— 放在 remember 里一关就断了。
    val st by com.xixi.hiking.nativeapp.data.ApkDownloader.state.collectAsState()
    val ctx = androidx.compose.ui.platform.LocalContext.current

    GlassOverlay(onDismiss = onDismiss, maxWidthFraction = 0.92f, corner = 20) {
        Column(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.NewReleases, null, tint = Ink, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (release.isBeta) "测试版 ${release.tag}" else "新版本 ${release.tag}",
                    fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                // ★2026-11-05 预发布（测试版）必须标出来 —— 装的人有权知道
                //   自己拿到的是还没转正的包。文案遵守「说明 ≤10 字」。
                if (release.isBeta) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(6.dp))
                            .background(Color(0xFFF59E0B).copy(alpha = 0.18f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            "测试版", fontSize = 10.sp,
                            color = Color(0xFFB45309), fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "下载完成后按系统提示安装",
                fontSize = 12.sp, lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            // ★★六壬阁：更新内容必须用**本产品自己的** DivChangelog，不能用徒步的 NativeChangelog！
            //
            //   踩过的坑：这里原本继承徒步小记的 `NativeChangelog.firstOrNull { tag }`，
            //   六壬阁 v1.0.1.0 恰好与徒步历史版本撞号，于是弹窗显示了徒步的
            //   「液态玻璃全面上线 / 统计卡主次分离」——完全牛头不对马嘴。
            //   DivChangelog 是结构化三类（added/fixed/optimized），拼成可读文本；
            //   内置日志离线也能显示；找不到该版本才回退到 GitHub Release body。
            val note = com.xixi.hiking.nativeapp.divination.DivChangelog.versions
                .firstOrNull { it.version.equals(release.tag, ignoreCase = true) }
            val builtinBody = note?.let {
                buildString {
                    if (it.added.isNotEmpty()) {
                        append("【新增】\n"); it.added.forEach { s -> append("＋ $s\n") }
                    }
                    if (it.fixed.isNotEmpty()) {
                        append("【修复】\n"); it.fixed.forEach { s -> append("＋ $s\n") }
                    }
                    if (it.optimized.isNotEmpty()) {
                        append("【优化】\n"); it.optimized.forEach { s -> append("＋ $s\n") }
                    }
                }
            }
            val bodyText = (builtinBody?.takeIf { it.isNotBlank() } ?: release.body).trim()
            if (bodyText.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp)
                        .verticalScroll(rememberScrollState())
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.05f))
                        .padding(10.dp)
                ) {
                    Text(
                        bodyText.take(800),
                        fontSize = 11.sp, lineHeight = 17.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // ── 下载进度（只在下载中出现）──
            val downloading = st as? com.xixi.hiking.nativeapp.data.ApkDownloader.State.Downloading
            if (downloading != null) {
                Spacer(Modifier.height(12.dp))
                val done = downloading.done
                val total = downloading.total
                // total <= 0：服务端没给 Content-Length（chunked），只能用已下载大小说话
                val fraction = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                ) {
                    if (fraction > 0f) {
                        Box(
                            Modifier
                                .fillMaxWidth(fraction)
                                .fillMaxHeight()
                                .background(com.xixi.hiking.nativeapp.ui.theme.AccentIndigo)
                        )
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    if (total > 0) {
                        "正在下载 ${(done * 100 / total).toInt()}% · " +
                            "${"%.1f".format(done / 1048576f)}/${"%.1f".format(total / 1048576f)} MB"
                    } else {
                        "正在下载 ${"%.1f".format(done / 1048576f)} MB"
                    },
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            (st as? com.xixi.hiking.nativeapp.data.ApkDownloader.State.Failed)?.let { f ->
                Spacer(Modifier.height(8.dp))
                Text(f.reason, fontSize = 11.5.sp, color = DangerRed)
                // ★2026-11-11 失败不能是死路。
                //   镜像和官方直链都挂了的时候（或被公司网络拦了），
                //   用户手里还剩一条路：拿浏览器下。以前这里只有"重试"，
                //   重试还是同一个网络、同一个结果，等于把人卡死。
                Spacer(Modifier.height(6.dp))
                Text(
                    "改用浏览器下载",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = com.xixi.hiking.nativeapp.ui.theme.AccentIndigo,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            com.xixi.hiking.nativeapp.ui.theme.AccentIndigo.copy(alpha = 0.10f)
                        )
                        .safeClickable {
                            com.xixi.hiking.nativeapp.data.Updater.openDownload(
                                ctx, release.apkUrl
                            )
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            Spacer(Modifier.height(12.dp))
            val busy = downloading != null ||
                st is com.xixi.hiking.nativeapp.data.ApkDownloader.State.Installing
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Box(Modifier.weight(1f)) {
                    GlassButton("稍后再说", onClick = onDismiss)
                }
                Box(Modifier.weight(1f)) {
                    val label = when {
                        downloading != null -> "下载中…"
                        st is com.xixi.hiking.nativeapp.data.ApkDownloader.State.Installing -> "正在安装…"
                        st is com.xixi.hiking.nativeapp.data.ApkDownloader.State.Failed -> "重试"
                        else -> "立即更新"
                    }
                    GlassButton(
                        label,
                        onClick = onStart,
                        primary = !busy,
                        enabled = !busy
                    )
                }
            }
        }
    }
}
