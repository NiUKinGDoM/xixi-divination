#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""
生成「XiXiの占卜屋」启动图标的 PNG 兜底（API < 26）。

风格与待办 app 完全一致：靛蓝底 #4F46E5 + 白色兑卦手绘线条。
API 26+ 走自适应矢量图标（res/mipmap-anydpi-v26 + drawable/ic_launcher_foreground.xml），
本脚本只负责老系统的 PNG 兜底，两者视觉一致。
"""
import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "app", "src", "main", "res")

S = 1024
BG = (15, 118, 110)      # #0F766E 墨青（与待办 app 靛蓝 #4F46E5 区分）
WHITE = (255, 255, 255)

DENSITIES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}


def draw_master():
    img = Image.new("RGB", (S, S), BG)
    d = ImageDraw.Draw(img)
    cx = S // 2
    # viewport 108 映射到 S：卦爻 x≈32..76, y≈38/56/74 → 按比例放大
    k = S / 108.0
    def X(v): return int(v * k)
    lw = int(5 * k)  # 线宽 5dp
    # 上爻（阴）：断开两段，中间留缺口
    d.line([X(32), X(38), X(49), X(38)], fill=WHITE, width=lw)
    d.line([X(59), X(38), X(76), X(38)], fill=WHITE, width=lw)
    # 中爻、下爻（阳）：整条
    d.line([X(32), X(56), X(76), X(56)], fill=WHITE, width=lw)
    d.line([X(32), X(74), X(76), X(74)], fill=WHITE, width=lw)
    # 圆角线帽（模拟 strokeLineCap=round）
    r = lw // 2
    for px, py in [(32,38),(49,38),(59,38),(76,38),(32,56),(76,56),(32,74),(76,74)]:
        x, y = X(px), X(py)
        d.ellipse([x-r, y-r, x+r, y+r], fill=WHITE)
    return img


def main():
    master = draw_master()
    for name, size in DENSITIES.items():
        folder = os.path.join(RES, "mipmap-" + name)
        os.makedirs(folder, exist_ok=True)
        master.resize((size, size), Image.LANCZOS).save(os.path.join(folder, "ic_launcher.png"))
        small = master.resize((size, size), Image.LANCZOS).convert("RGBA")
        mask = Image.new("L", (size, size), 0)
        ImageDraw.Draw(mask).ellipse([0, 0, size - 1, size - 1], fill=255)
        small.putalpha(mask)
        small.save(os.path.join(folder, "ic_launcher_round.png"))
    print("PNG 兜底图标已生成：", ", ".join(DENSITIES))


if __name__ == "__main__":
    main()
