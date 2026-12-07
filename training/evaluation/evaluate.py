#!/usr/bin/env python3
"""Compare detected repetitions with hand-annotated ground truth.

truth CSV:    dhikr_id,start_ms,end_ms,speed   (speed: slow|normal|fast)
detected CSV: dhikr_id,start_ms,end_ms,confidence   (output of EvalCli)

usage: evaluate.py truth.csv detected.csv [truth2.csv detected2.csv ...]
"""
import csv
import sys
from collections import Counter


def overlap(a, b):
    inter = min(a["end"], b["end"]) - max(a["start"], b["start"])
    return max(0, inter) / max(1, min(a["end"] - a["start"], b["end"] - b["start"]))


def load(path):
    with open(path, newline="", encoding="utf-8-sig") as f:
        return [{"id": r["dhikr_id"].strip(), "start": float(r["start_ms"]), "end": float(r["end_ms"]),
                 "speed": (r.get("speed") or "unknown").strip()} for r in csv.DictReader(f)]


def score(truth, detected, min_overlap=0.5):
    pairs = sorted(((overlap(t, d), i, j) for i, t in enumerate(truth) for j, d in enumerate(detected)
                    if t["id"] == d["id"] and overlap(t, d) >= min_overlap), reverse=True)
    hit_t, hit_d = set(), set()
    for _, i, j in pairs:
        if i not in hit_t and j not in hit_d:
            hit_t.add(i)
            hit_d.add(j)
    duplicates = false = 0
    for j, d in enumerate(detected):
        if j in hit_d:
            continue
        if any(truth[i]["id"] == d["id"] and overlap(truth[i], d) >= min_overlap for i in hit_t):
            duplicates += 1
        else:
            false += 1
    return {
        "expected": len(truth), "detected": len(detected), "matched": len(hit_t),
        "missed": len(truth) - len(hit_t), "false": false, "duplicate": duplicates,
        "phrase_total": Counter(t["id"] for t in truth),
        "phrase_hit": Counter(truth[i]["id"] for i in hit_t),
        "speed_total": Counter(t["speed"] for t in truth),
        "speed_hit": Counter(truth[i]["speed"] for i in hit_t),
    }


def merge(results):
    total = results[0]
    for r in results[1:]:
        total = {k: total[k] + r[k] for k in total}
    return total


def report(r):
    pct = lambda a, b: f"{100 * a / b:.1f}%" if b else "n/a"
    lines = [f"Expected: {r['expected']}", f"Detected: {r['detected']}",
             f"Missed: {r['missed']}", f"False detections: {r['false']}",
             f"Duplicate detections: {r['duplicate']} ({pct(r['duplicate'], r['detected'])})",
             f"Recall (counted correctly): {pct(r['matched'], r['expected'])}",
             f"Precision: {pct(r['matched'], r['detected'])}", "By phrase:"]
    lines += [f"  {k}: {pct(r['phrase_hit'][k], n)} of {n}" for k, n in sorted(r["phrase_total"].items())]
    lines += ["By speed:"]
    lines += [f"  {k}: {pct(r['speed_hit'][k], n)} of {n}" for k, n in sorted(r["speed_total"].items())]
    return "\n".join(lines)


if __name__ == "__main__":
    args = sys.argv[1:]
    if not args or len(args) % 2:
        sys.exit(__doc__)
    print(report(merge([score(load(args[i]), load(args[i + 1])) for i in range(0, len(args), 2)])))
