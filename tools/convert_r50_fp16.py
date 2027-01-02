#!/usr/bin/env python3
"""
Convert w600k_r50.onnx (FP32, ~166 MB) to FP16 (~83 MB, float32 I/O preserved)
or Dynamic INT8 (~42 MB) and verify cosine similarity against the original FP32 model.

Usage:
  pip install onnx onnxruntime onnxconverter-common numpy
  python tools/convert_r50_fp16.py --input app/src/main/assets/w600k_r50.onnx --mode fp16
  python tools/convert_r50_fp16.py --input app/src/main/assets/w600k_r50.onnx --mode int8
"""
import argparse
import os
import sys
import numpy as np
import onnx
import onnxruntime as ort


def l2_norm(v: np.ndarray) -> np.ndarray:
    return v / (np.linalg.norm(v, axis=-1, keepdims=True) + 1e-12)


def verify_similarity(orig_path: str, opt_path: str, samples: int = 8) -> float:
    sess_orig = ort.InferenceSession(orig_path, providers=["CPUExecutionProvider"])
    sess_opt = ort.InferenceSession(opt_path, providers=["CPUExecutionProvider"])
    in_name = sess_orig.get_inputs()[0].name
    rng = np.random.default_rng(42)
    sims = []
    for _ in range(samples):
        x = rng.uniform(-1.0, 1.0, size=(1, 3, 112, 112)).astype(np.float32)
        e1 = l2_norm(sess_orig.run(None, {in_name: x})[0].reshape(-1))
        e2 = l2_norm(sess_opt.run(None, {in_name: x})[0].reshape(-1))
        sims.append(float(np.dot(e1, e2)))
    return float(np.mean(sims))


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--input", required=True, help="Path to FP32 w600k_r50.onnx")
    parser.add_argument("--output", help="Output ONNX path")
    parser.add_argument("--mode", choices=["fp16", "int8"], default="fp16")
    args = parser.parse_args()

    out_path = args.output or args.input.replace(".onnx", f".{args.mode}.onnx")
    if args.mode == "fp16":
        from onnxconverter_common import float16
        model = onnx.load(args.input)
        model_fp16 = float16.convert_float_to_float16(model, keep_io_types=True)
        onnx.save(model_fp16, out_path)
    else:
        from onnxruntime.quantization import QuantType, quantize_dynamic
        quantize_dynamic(args.input, out_path, weight_type=QuantType.QUInt8)

    orig_mb = os.path.getsize(args.input) / (1024 * 1024)
    opt_mb = os.path.getsize(out_path) / (1024 * 1024)
    mean_cos = verify_similarity(args.input, out_path)
    print(f"Original : {orig_mb:.1f} MB")
    print(f"Optimized: {opt_mb:.1f} MB ({args.mode.upper()}, saved {orig_mb - opt_mb:.1f} MB)")
    print(f"Mean cosine similarity vs FP32: {mean_cos:.6f}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
