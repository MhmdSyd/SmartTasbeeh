#!/usr/bin/env python3
"""Export crnn.pt to ONNX and quantize to INT8. NOT YET RUN: no trained weights exist."""
import pathlib
import sys

import torch
from onnxruntime.quantization import QuantType, quantize_dynamic

sys.path.insert(0, str(pathlib.Path(__file__).parent.parent / "models"))
from crnn import CRNN, N_MELS

model = CRNN()
model.load_state_dict(torch.load("crnn.pt", map_location="cpu"))
model.eval()
torch.onnx.export(model, torch.zeros(1, 200, N_MELS), "crnn.onnx", input_names=["mel"],
                  output_names=["classes", "onset"], dynamic_axes={"mel": {1: "time"}}, opset_version=17)
quantize_dynamic("crnn.onnx", "crnn.int8.onnx", weight_type=QuantType.QInt8)
print("wrote crnn.int8.onnx")
