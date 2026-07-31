#!/usr/bin/env python3
"""Summarize a MaxTouch Logger JSONL capture. Standard library only.

Usage:
    python3 tools/analyze_touch_log.py path/to/touch_<session>-000.jsonl [more.jsonl ...]
"""
from __future__ import annotations

import json
import math
import sys
from collections import Counter, defaultdict


def summarize(paths: list[str]) -> int:
    total_samples = 0
    total_pointer_rows = 0
    tool_counts: Counter[str] = Counter()
    action_counts: Counter[str] = Counter()
    source_counts: Counter[str] = Counter()
    devices: Counter[str] = Counter()
    pressures: list[float] = []
    first_ms: float | None = None
    last_ms: float | None = None
    # Per pointer id: accumulated path length and last (x, y).
    path_len: dict[int, float] = defaultdict(float)
    last_xy: dict[int, tuple[float, float]] = {}

    for path in paths:
        try:
            with open(path, "r", encoding="utf-8") as fh:
                for line in fh:
                    line = line.strip()
                    if not line:
                        continue
                    try:
                        rec = json.loads(line)
                    except json.JSONDecodeError:
                        continue
                    total_samples += 1
                    action_counts[rec.get("action", "?")] += 1
                    source_counts[rec.get("source", "?")] += 1
                    devices[rec.get("device", "?")] += 1
                    ems = rec.get("event_ms")
                    if isinstance(ems, (int, float)):
                        first_ms = ems if first_ms is None else min(first_ms, ems)
                        last_ms = ems if last_ms is None else max(last_ms, ems)
                    for p in rec.get("pointers", []):
                        total_pointer_rows += 1
                        tool_counts[p.get("tool", "?")] += 1
                        pr = p.get("pressure")
                        if isinstance(pr, (int, float)):
                            pressures.append(float(pr))
                        pid = p.get("id")
                        x, y = p.get("x"), p.get("y")
                        if pid is not None and isinstance(x, (int, float)) and isinstance(y, (int, float)):
                            if pid in last_xy:
                                lx, ly = last_xy[pid]
                                path_len[pid] += math.hypot(x - lx, y - ly)
                            last_xy[pid] = (x, y)
        except FileNotFoundError:
            print(f"! not found: {path}", file=sys.stderr)
            return 2

    span_s = ((last_ms - first_ms) / 1000.0) if (first_ms is not None and last_ms is not None) else 0.0

    print("=" * 60)
    print(f"files                : {len(paths)}")
    print(f"event samples        : {total_samples:,}")
    print(f"pointer rows         : {total_pointer_rows:,}")
    print(f"time span            : {span_s:.3f} s")
    if span_s > 0:
        print(f"mean sample rate     : {total_samples / span_s:,.1f} samples/s")
    if pressures:
        print(f"pressure min/mean/max: {min(pressures):.4f} / "
              f"{sum(pressures)/len(pressures):.4f} / {max(pressures):.4f}")
    print("-" * 60)
    print("tools     :", dict(tool_counts))
    print("sources   :", dict(source_counts))
    print("devices   :", dict(devices))
    print("top actions:")
    for name, n in action_counts.most_common(8):
        print(f"    {n:>10,}  {name}")
    if path_len:
        print("-" * 60)
        print("per-pointer stroke length (px, screen space):")
        for pid in sorted(path_len):
            print(f"    pointer {pid:>2}: {path_len[pid]:,.1f}")
    print("=" * 60)
    return 0


if __name__ == "__main__":
    if len(sys.argv) < 2:
        print(__doc__)
        raise SystemExit(1)
    raise SystemExit(summarize(sys.argv[1:]))
