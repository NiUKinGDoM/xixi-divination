#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""
生成「XiXiの占卜屋」启动图标：钱眼藏卦（铜钱方孔内一个兑卦）。

兑卦 ☱ = 上爻断（阴）、中爻实（阳）、下爻实（阳）——口诀「兑上缺」。
配色走 Liquid 设计语言：靛蓝底 + 黑白符号，克制不用 emoji/照片。

输出各 mipmap 密度的 ic_launcher.png / ic_launcher_round.png，直接覆盖 res。
"""
import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "app", "src", "main", "res")

# 高密度母版尺寸
S = 1024
# ★按用户反馈：弃用深紫渐变底（"丑成啥了"），改回示例那种浅底 + 金铜钱
BG = (236, 242, 252)        # 浅灰蓝底，干净不闷
BG_DARK = (224, 232, 248)   # 极淡渐变，避免死板
GOLD = (245, 197, 66)       # 铜钱金
GOLD_DK = (206, 150, 38)
INK = (30, 27, 75)          # 卦爻深色（压在白色钱眼上）

DENSITIES = {
    "mdpi": 48,
    "hdpi": 72,
    "xhdpi": 96,
    "xxhdpi": 144,
    "xxxhdpi": 192,
}


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def draw_master():
    img = Image.new("RGB", (S, S), BG)
    d = ImageDraw.Draw(img)
    # 垂直柔和渐变（用横条画，避免渐变 API 差异）
    for y in range(S):
        t = y / S
        d.line([(0, y), (S, y)], fill=lerp(BG, BG_DARK, t))
    # 圆角方背景（自适应图标的安全区：主体控制在中间 ~66%）
    # 铜钱外圆
    cx = cy = S // 2
    r_out = int(S * 0.30)
    r_in = int(S * 0.235)
    d.ellipse([cx - r_out, cy - r_out, cx + r_out, cy + r_out], fill=GOLD_DK)
    d.ellipse([cx - r_out + 6, cy - r_out + 6, cx + r_out - 6, cy + r_out - 6], fill=GOLD)
    # 方孔（钱眼）
    hole = int(S * 0.155)
    d.rectangle([cx - hole, cy - hole, cx + hole, cy + hole], fill=(255, 255, 255))
    d.rectangle([cx - hole, cy - hole, cx + hole, cy + hole], outline=GOLD_DK, width=8)
    # 兑卦三爻：上断（阴）、中实、下实（阳）
    # 阳爻要拉满到接近方孔边缘、阴爻断成明显两段留大缺口——这样小尺寸也看得出区别
    inner = int(hole * 0.82)          # 爻线可用半宽（不顶到方孔描边）
    bar_h = int(S * 0.030)
    y_top = cy - hole + int(S * 0.045)
    step = int(S * 0.062)
    # 上爻（阴，断开两段，中间缺口明显）
    seg = int(inner * 0.40)
    notch = int(inner * 0.34)
    d.rounded_rectangle([cx - inner, y_top, cx - notch, y_top + bar_h], radius=bar_h // 2, fill=INK)
    d.rounded_rectangle([cx + notch, y_top, cx + inner, y_top + bar_h], radius=bar_h // 2, fill=INK)
    # 中爻、下爻（阳，整条拉满）
    for k in (1, 2):
        yy = y_top + k * step
        d.rounded_rectangle([cx - inner, yy, cx + inner, yy + bar_h], radius=bar_h // 2, fill=INK)
    return img


def main():
    master = draw_master()
    # 方形
    for name, size in DENSITIES.items():
        folder = os.path.join(RES, "mipmap-" + name)
        os.makedirs(folder, exist_ok=True)
        master.resize((size, size), Image.LANCZOS).save(os.path.join(folder, "ic_launcher.png"))
    # 圆形（带透明角）
    for name, size in DENSITIES.items():
        folder = os.path.join(RES, "mipmap-" + name)
        small = master.resize((size, size), Image.LANCZOS).convert("RGBA")
        mask = Image.new("L", (size, size), 0)
        ImageDraw.Draw(mask).ellipse([0, 0, size - 1, size - 1], fill=255)
        small.putalpha(mask)
        small.save(os.path.join(folder, "ic_launcher_round.png"))
    print("图标已生成：", ", ".join(DENSITIES))


if __name__ == "__main__":
    main()
