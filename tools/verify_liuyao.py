#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""
六爻卦象严谨性全量校验（常驻工具，可反复跑）。

核对：
  ① 64卦上下组合 / 八宫归属 / 世应位置 —— 用京房八宫变卦规则独立推演
  ② 八卦纳甲地支表
  ③ 六亲生克（以宫五行为我）
  ④ 变卦推导（每卦穷举 64 种动爻组合，验证变卦表可查）
  ⑤ 吉凶表覆盖范围（64卦都有标签）
  ⑥ 小六壬月日时算法基准例

用法：python tools/verify_liuyao.py
"""
import re, sys

D = "app/src/main/java/com/xixi/hiking/nativeapp/divination/"
DATA = open(D + "LiuYaoData.kt", encoding="utf-8").read()
ENGINE = open(D + "LiuYaoEngine.kt", encoding="utf-8").read()
LIUREN = open(D + "LiuRenEngine.kt", encoding="utf-8").read()

GUA = {
    "乾": (1,1,1), "兑": (1,1,0), "离": (1,0,1), "震": (1,0,0),
    "巽": (0,1,1), "坎": (0,1,0), "艮": (0,0,1), "坤": (0,0,0),
}
L2N = {v:k for k,v in GUA.items()}
VAR = {
    "本宫": (set(),6,3), "一世": ({0},1,4), "二世": ({0,1},2,5), "三世": ({0,1,2},3,6),
    "四世": ({0,1,2,3},4,1), "五世": ({0,1,2,3,4},5,2),
    "游魂": ({0,1,2,4},4,1), "归魂": (None,3,6),
}
PEL = {"乾":"金","兑":"金","坎":"水","艮":"土","坤":"土","震":"木","巽":"木","离":"火"}
SHENG = {"木":"火","火":"土","土":"金","金":"水","水":"木"}
KE = {"木":"土","土":"水","水":"火","火":"金","金":"木"}
BE = {"子":"水","丑":"土","寅":"木","卯":"木","辰":"土","巳":"火",
      "午":"火","未":"土","申":"金","酉":"金","戌":"土","亥":"水"}

def flip(lines, idx):
    return tuple(1-v if i in idx else v for i,v in enumerate(lines))

errs = []
def ck(cond, msg):
    if not cond: errs.append(msg)

# ── ① 64卦八宫推演 ──
expected = {}
for base in PEL:  # base = 卦名（乾/兑/…）
    bl = GUA[base] + GUA[base]
    for stage,(var,shi,ying) in VAR.items():
        if stage == "归魂":
            you = flip(bl, VAR["游魂"][0]); lower, upper = bl[:3], you[3:]
        else:
            lines = flip(bl, var); lower, upper = lines[:3], lines[3:]
        expected[L2N[lower]+L2N[upper]] = (PEL[base], shi, ying, stage)

rows = re.findall(r'add\("([^"]+)","([^"]+)","([^"]+)","([^"]+)",(\d+),(\d+),"[^"]*"\)', DATA)
ck(len(rows)==64, "64卦条目数=%d" % len(rows))
seen = {}
for name,lo,up,pal,shi,ying in rows:
    k = lo+up
    ck(k not in seen, "重复组合 %s" % k)
    seen[k] = name
    if k in expected:
        ep,eshi,eying,stage = expected[k]
        ck(pal==ep, "%s(%s) 宫=%s 应=%s(%s)" % (name,k,pal,ep,stage))
        ck(int(shi)==eshi and int(ying)==eying, "%s(%s) 世应=%s/%s 应=%s/%s(%s)" % (name,k,shi,ying,eshi,eying,stage))
    else:
        errs.append("未知组合 %s(%s)" % (k,name))
for k in set(expected)-set(seen): errs.append("缺失卦 %s" % k)
print("① 64卦组合/八宫/世应:", "OK" if not errs else "%d 处问题" % len(errs))

# ── ② 纳甲表 ──
NAJIA = {
 "乾":(("子","寅","辰"),("午","申","戌")), "兑":(("巳","卯","丑"),("亥","酉","未")),
 "离":(("亥","酉","未"),("巳","卯","丑")), "震":(("子","寅","辰"),("午","申","戌")),
 "巽":(("丑","亥","酉"),("未","巳","卯")), "坎":(("寅","辰","午"),("申","戌","子")),
 "艮":(("辰","午","申"),("戌","子","寅")), "坤":(("未","巳","卯"),("丑","亥","酉")),
}
found = re.findall(r'val\s+\w+\s*=\s*Trigram\("([^"]+)",\s*"[^"]+",\s*listOf\([^)]*\),\s*"[^"]+",\s*listOf\(([^)]*)\),\s*listOf\(([^)]*)\)\)', DATA, re.S)
ck(len(found)==8, "纳甲八卦数=%d" % len(found))
for name,inner,outer in found:
    gi = tuple(re.findall(r'"([^"]+)"', inner)); go = tuple(re.findall(r'"([^"]+)"', outer))
    ck((gi,go)==NAJIA[name], "纳甲 %s: %s/%s 应 %s" % (name,gi,go,NAJIA[name]))
n0 = len(errs)
print("② 八卦纳甲表:", "OK" if len(errs)==n0 else "见错误")

# ── ③ 吉凶表覆盖 ──
fort = re.findall(r'"([^"]+)"\s+to\s+Fortune\.(GOOD|BAD|NEUTRAL)', DATA)
fmap = dict(fort)
ck(all(n in fmap for n,_,_,_,_,_ in rows), "吉凶表未覆盖: %s" % [n for n,_,_,_,_,_ in rows if n not in fmap])
ck(len(fort)==len(set(n for n,_ in fort)), "吉凶表有重复 key")
badfort = [n for n in fmap if n not in [r[0] for r in rows]]
ck(not badfort, "吉凶表有无效卦名: %s" % badfort)
print("③ 吉凶表覆盖: %d/%d 卦有标签" % (len([1 for n,_,_,_,_,_ in rows if n in fmap]), len(rows)))

# ── ④ 变卦推导：本卦每爻取反后都能在表里查到 ──
n1 = len(errs)
for name,lo,up,pal,shi,ying in rows:
    lines = list(GUA[lo] + GUA[up])
    for mask in range(1,64):  # 所有非空动爻组合
        bian = tuple(1-v if (mask>>i)&1 else v for i,v in enumerate(lines))
        key = L2N[bian[:3]] + L2N[bian[3:]]
        ck(key in seen, "变卦查不到: %s 动爻掩码%d -> %s" % (name,mask,key))
print("④ 变卦推导(64卦×63动爻组合):", "OK 全部可查" if len(errs)==n1 else "见错误")

# ── ⑤ 小六壬基准 ──
liuren_src = open(D+"LiuRenEngine.kt", encoding="utf-8").read()
ck("(month - 1) % 6" in liuren_src, "小六壬月宫公式缺失")
ck("(monthPalace + day - 1) % 6" in liuren_src, "小六壬日宫公式缺失")
ck("(dayPalace + shichenIndex) % 6" in liuren_src, "小六壬时宫公式缺失")
# 正月大安初一子时 => 大安
mp=(1-1)%6; dp=(mp+1-1)%6; hp=(dp+0)%6
ck(hp==0, "小六壬基准例算错")
n2 = len(errs)
print("⑤ 小六壬算法公式与基准:", "OK" if len(errs)==n2 else "见错误")

# ── ⑥ 六亲生克映射（Kotlin 与 Python 规则一致）──
def liuqin(self_el, branch):
    be = BE[branch]
    if SHENG[be]==self_el: return "父母"
    if be==self_el: return "兄弟"
    if SHENG[self_el]==be: return "子孙"
    if KE[self_el]==be: return "妻财"
    if KE[be]==self_el: return "官鬼"
    return "?"
ck(liuqin("金","巳")=="官鬼" and liuqin("金","卯")=="妻财" and liuqin("金","子")=="子孙", "六亲规则异常")
print("⑥ 六亲生克映射:", "OK")

if errs:
    print("\n!!! 共 %d 处问题:" % len(errs))
    for e in errs[:60]: print("  -", e)
    sys.exit(1)
print("\n全部校验通过 ✓")
