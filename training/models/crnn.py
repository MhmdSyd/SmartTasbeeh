"""Small CRNN: per-frame phrase class + onset probability (onset separates back-to-back repeats)."""
import torch
from torch import nn

PHRASES = ["subhan_allah", "alhamdulillah", "allahu_akbar", "astaghfirullah", "la_ilaha_illa_allah",
           "subhan_allah_wabihamdih", "subhan_allah_alazim", "la_hawla", "salat_nabi", "astaghfirullah_alazim"]
N_MELS = 40


class CRNN(nn.Module):
    def __init__(self, classes=len(PHRASES) + 1):  # 0 = background
        super().__init__()
        self.conv = nn.Sequential(
            nn.Conv1d(N_MELS, 64, 5, padding=2), nn.BatchNorm1d(64), nn.ReLU(),
            nn.Conv1d(64, 64, 5, padding=2), nn.BatchNorm1d(64), nn.ReLU())
        self.rnn = nn.GRU(64, 64, batch_first=True)  # unidirectional: streamable
        self.cls = nn.Linear(64, classes)
        self.onset = nn.Linear(64, 1)

    def forward(self, mel):  # (batch, time, mels)
        x = self.conv(mel.transpose(1, 2)).transpose(1, 2)
        x, _ = self.rnn(x)
        return self.cls(x), self.onset(x).squeeze(-1)
