#!/usr/bin/env python3
"""Split an annotation manifest by speaker so no speaker appears in two sets.
usage: split_speakers.py annotations.csv out_dir"""
import csv
import hashlib
import pathlib
import sys

src, out = sys.argv[1], pathlib.Path(sys.argv[2])
rows = list(csv.DictReader(open(src, encoding="utf-8-sig")))
speakers = sorted({r["speaker"] for r in rows}, key=lambda s: hashlib.sha256(s.encode()).hexdigest())
if len(speakers) < 3:
    sys.exit("need at least 3 speakers")
n = max(1, round(len(speakers) * 0.15))
sets = {"test": speakers[:n], "val": speakers[n:2 * n], "train": speakers[2 * n:]}
out.mkdir(parents=True, exist_ok=True)
for name, members in sets.items():
    with open(out / f"{name}.csv", "w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=rows[0].keys())
        w.writeheader()
        w.writerows(r for r in rows if r["speaker"] in members)
    print(name, len(members), "speakers")
