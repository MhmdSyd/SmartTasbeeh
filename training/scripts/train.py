#!/usr/bin/env python3
"""Train the CRNN. NOT YET RUN: no dataset exists.
usage: train.py --data splits/ --audio wavs/ [--epochs 40]"""
import argparse
import csv
import pathlib
import sys
from collections import defaultdict

import torch
import torchaudio
from torch import nn

sys.path.insert(0, str(pathlib.Path(__file__).parent.parent / "models"))
from crnn import CRNN, N_MELS, PHRASES

MEL = torchaudio.transforms.MelSpectrogram(16000, n_fft=512, win_length=400, hop_length=160, n_mels=N_MELS, center=False)


def load(manifest, audio_dir):
    files = defaultdict(list)
    for r in csv.DictReader(open(manifest, encoding="utf-8")):
        files[r["file"]].append(r)
    for name, events in files.items():
        wav, sr = torchaudio.load(str(pathlib.Path(audio_dir) / name))
        assert sr == 16000, name
        mel = torch.log(MEL(wav.mean(0)) + 1e-6).T
        mel = mel - mel.mean(0)
        y = torch.zeros(len(mel), dtype=torch.long)
        onset = torch.zeros(len(mel))
        for e in events:
            a, b = int(float(e["start_ms"]) / 10), int(float(e["end_ms"]) / 10)
            y[a:b] = PHRASES.index(e["dhikr_id"]) + 1
            onset[a:a + 5] = 1
        yield mel, y, onset


def run(model, data, opt=None):
    model.train(opt is not None)
    ce, bce = nn.CrossEntropyLoss(), nn.BCEWithLogitsLoss(pos_weight=torch.tensor(10.0))
    total = 0.0
    with torch.set_grad_enabled(opt is not None):
        for mel, y, onset in data:
            logits, o = model(mel[None])
            loss = ce(logits[0], y) + bce(o[0], onset)
            if opt:
                opt.zero_grad()
                loss.backward()
                opt.step()
            total += loss.item()
    return total / max(1, len(data))


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--data", required=True)
    p.add_argument("--audio", required=True)
    p.add_argument("--epochs", type=int, default=40)
    args = p.parse_args()
    torch.manual_seed(0)
    train = list(load(f"{args.data}/train.csv", args.audio))
    val = list(load(f"{args.data}/val.csv", args.audio))
    model = CRNN()
    opt = torch.optim.Adam(model.parameters(), 1e-3)
    best = float("inf")
    for epoch in range(args.epochs):
        tr, va = run(model, train, opt), run(model, val)
        print(f"epoch {epoch} train {tr:.4f} val {va:.4f}")
        if va < best:
            best = va
            torch.save(model.state_dict(), "crnn.pt")


if __name__ == "__main__":
    main()
