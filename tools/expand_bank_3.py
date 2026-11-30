#!/usr/bin/env python3
"""第三批追加：只加词汇，复用 expand_bank_2 的追加与去重逻辑。"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import expand_bank_2 as e2

ns = {}
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "expand_bank_3_extra.py"), encoding="utf-8").read(), ns)
total = 0
for grade, v in ns["DATA"].items():
    for kind, rows in v.items():
        added, n = e2.append(grade, kind, rows)
        total += added
        print(f"{grade:8s} {kind:10s} 新增 {added:3d} 总量 {n:4d}")
print("合计新增", total)
