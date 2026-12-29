#!/usr/bin/env python3
"""다이나믹 아일랜드 v1.6.7 펼침·접힘 효과음 생성기.

`app/src/main/res/raw/island_expand.wav` 와 `island_collapse.wav` 를
44.1kHz · 16-bit mono PCM WAV 로 다시 만듭니다.

  펼침 "삐욕~" : 짧게(약 115ms) 590Hz → 1240Hz 로 부드럽게 치고 올라가는 톤
  접힘 "삐곡~" : 약 115ms 980Hz → 450Hz 로 살짝 꺾이며 내려 닫히는 톤

딱딱거리는 팝 노이즈가 없도록 앞뒤에 raised-cosine 페이드 인/아웃을 넣고,
진폭을 낮게 유지해 클리핑이 없게 합니다. numpy 만 있으면 됩니다.

  python3 tools/generate_island_sounds.py
"""

from __future__ import annotations

import math
import os
import struct
import wave

import numpy as np

SAMPLE_RATE = 44100
OUT_DIR = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res", "raw")


def _smoothstep(x: np.ndarray) -> np.ndarray:
    """0..1 구간을 부드럽게 S 자로 잇는 보간(양 끝 기울기 0)."""
    x = np.clip(x, 0.0, 1.0)
    return x * x * (3.0 - 2.0 * x)


def _envelope(n: int, attack_ms: float, release_ms: float, decay: float) -> np.ndarray:
    t = np.arange(n, dtype=np.float64)
    env = np.ones(n, dtype=np.float64)

    attack = max(1, int(SAMPLE_RATE * attack_ms / 1000.0))
    release = max(1, int(SAMPLE_RATE * release_ms / 1000.0))
    a = min(attack, n)
    env[:a] *= 0.5 - 0.5 * np.cos(np.pi * np.arange(a) / a)  # 0 → 1
    r = min(release, n)
    env[n - r:] *= 0.5 + 0.5 * np.cos(np.pi * np.arange(r) / r)  # 1 → 0
    # 중간 구간이 살짝 식는 꼬리(자연스러운 '욕/곡' 여운)
    env *= np.exp(-decay * t / max(1, n))
    # 마지막 샘플이 정확히 0 이 되도록 페이드 아웃 끝을 다시 0 으로 맞춥니다.
    env[-1] = 0.0
    return env


def _chirp(
    duration_ms: float,
    f_start: float,
    f_mid: float,
    f_end: float,
    split: float,
    harm2: float,
    harm3: float,
    gain: float,
    attack_ms: float,
    release_ms: float,
    decay: float,
) -> np.ndarray:
    n = int(SAMPLE_RATE * duration_ms / 1000.0)
    u = np.linspace(0.0, 1.0, n, endpoint=False)

    # 주파수 곡선: 전반(split)은 시작→중간, 후반은 중간→끝으로 매끄럽게 이동.
    f = np.empty(n, dtype=np.float64)
    first = u <= split
    a = _smoothstep(u[first] / split)
    f[first] = f_start + (f_mid - f_start) * a
    b = _smoothstep((u[~first] - split) / (1.0 - split))
    f[~first] = f_mid + (f_end - f_mid) * b

    # 순간 위상을 적분해 주파수 글라이드를 위상 점프 없이 이어 붙입니다.
    phase = 2.0 * np.pi * np.cumsum(f) / SAMPLE_RATE
    tone = (
        np.sin(phase)
        + harm2 * np.sin(2.0 * phase)
        + harm3 * np.sin(3.0 * phase)
    )
    env = _envelope(n, attack_ms, release_ms, decay)
    signal = tone * env * gain

    # 안전하게 ±0.92 안으로 자르되, 실제로는 잘리지 않는 설계입니다.
    peak = float(np.max(np.abs(signal)))
    if peak > 0.92:
        signal = signal * (0.92 / peak)
    return signal


def expand_sound() -> np.ndarray:
    """펼침 '삐욕~': 590Hz 에서 출발해 920Hz 를 거쳐 1240Hz 로 솟는 115ms 톤."""
    return _chirp(
        duration_ms=115.0,
        f_start=590.0,
        f_mid=920.0,
        f_end=1240.0,
        split=0.58,
        harm2=0.16,
        harm3=0.05,
        gain=0.52,
        attack_ms=7.0,
        release_ms=30.0,
        decay=0.55,
    )


def collapse_sound() -> np.ndarray:
    """접힘 '삐곡~': 980Hz 에서 720Hz 를 거쳐 450Hz 로 꺾여 내려오는 115ms 톤."""
    return _chirp(
        duration_ms=115.0,
        f_start=980.0,
        f_mid=720.0,
        f_end=450.0,
        split=0.56,
        harm2=0.13,
        harm3=0.04,
        gain=0.48,
        attack_ms=6.0,
        release_ms=32.0,
        decay=0.6,
    )


def write_wav(path: str, signal: np.ndarray) -> None:
    pcm = np.clip(signal, -1.0, 1.0)
    samples = np.round(pcm * 32767.0).astype(np.int16)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with wave.open(path, "wb") as wav:
        wav.setnchannels(1)
        wav.setsampwidth(2)
        wav.setframerate(SAMPLE_RATE)
        wav.writeframes(struct.pack("<%dh" % len(samples), *samples.tolist()))


def main() -> None:
    for name, signal in (
        ("island_expand.wav", expand_sound()),
        ("island_collapse.wav", collapse_sound()),
    ):
        path = os.path.normpath(os.path.join(OUT_DIR, name))
        write_wav(path, signal)
        peak = float(np.max(np.abs(signal)))
        rms = float(np.sqrt(np.mean(signal ** 2)))
        ms = len(signal) / SAMPLE_RATE * 1000.0
        print(f"{name}: {ms:.1f}ms  peak={peak:.3f}  rms={rms:.3f}  bytes={os.path.getsize(path)}")


if __name__ == "__main__":
    main()
