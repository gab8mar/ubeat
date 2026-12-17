"""Generates embedded 16-bit PCM mono 44100 Hz WAV base soundpack for ubeat."""

import math
import os
import random
import struct
import wave

SAMPLE_RATE = 44100
OUT_DIR = os.path.join(
    os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
    "app",
    "src",
    "main",
    "assets",
    "soundpack",
)


def write_wav(filename: str, samples: list[float]) -> None:
    os.makedirs(OUT_DIR, exist_ok=True)
    peak = max((abs(s) for s in samples), default=1.0)
    scale = 0.92 / peak if peak > 0.92 else 1.0
    path = os.path.join(OUT_DIR, filename)
    with wave.open(path, "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(SAMPLE_RATE)
        frames = bytearray()
        for s in samples:
            val = max(-1.0, min(1.0, s * scale))
            frames.extend(struct.pack("<h", int(val * 32767.0)))
        wf.writeframes(bytes(frames))


def gen_kick() -> list[float]:
    n = int(SAMPLE_RATE * 0.38)
    out = []
    phase = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        freq = 48.0 + 135.0 * math.exp(-t * 28.0)
        phase += 2.0 * math.pi * freq / SAMPLE_RATE
        amp = math.exp(-t * 9.5)
        click = 0.35 * math.exp(-t * 180.0) * math.sin(2.0 * math.pi * 1200.0 * t)
        out.append(math.tanh((math.sin(phase) * 1.3 + click) * amp))
    return out


def gen_tom() -> list[float]:
    n = int(SAMPLE_RATE * 0.42)
    out = []
    phase = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        freq = 95.0 + 70.0 * math.exp(-t * 18.0)
        phase += 2.0 * math.pi * freq / SAMPLE_RATE
        amp = math.exp(-t * 7.5)
        out.append(math.sin(phase) * amp * 0.85)
    return out


def gen_clap() -> list[float]:
    rng = random.Random(42)
    n = int(SAMPLE_RATE * 0.32)
    out = []
    prev = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        noise = rng.uniform(-1.0, 1.0)
        hp = noise - 0.7 * prev
        prev = noise
        burst = 0.0
        for offset in (0.0, 0.011, 0.022):
            if t >= offset:
                dt = t - offset
                burst += math.exp(-dt * 120.0)
        tail = math.exp(-max(0.0, t - 0.022) * 16.0) * 0.55
        out.append(hp * min(1.0, burst + tail) * 0.8)
    return out


def gen_snare() -> list[float]:
    rng = random.Random(99)
    n = int(SAMPLE_RATE * 0.30)
    out = []
    prev = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        noise = rng.uniform(-1.0, 1.0)
        hp = noise - 0.65 * prev
        prev = noise
        tone = math.sin(2.0 * math.pi * (185.0 + 40.0 * math.exp(-t * 30.0)) * t) * math.exp(-t * 18.0)
        out.append((tone * 0.55 + hp * math.exp(-t * 14.0) * 0.7) * 0.85)
    return out


def gen_hihat(decay: float, duration: float) -> list[float]:
    rng = random.Random(7 if duration < 0.2 else 13)
    n = int(SAMPLE_RATE * duration)
    out = []
    prev1 = 0.0
    prev2 = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        metal = (
            math.sin(2.0 * math.pi * 3180.0 * t)
            + math.sin(2.0 * math.pi * 4520.0 * t)
            + math.sin(2.0 * math.pi * 6230.0 * t)
        ) * 0.25
        noise = rng.uniform(-1.0, 1.0)
        hp = noise - 1.4 * prev1 + 0.5 * prev2
        prev2 = prev1
        prev1 = noise
        out.append((metal + hp * 0.6) * math.exp(-t * decay) * 0.65)
    return out


def gen_bass_c2() -> list[float]:
    freq = 65.406  # C2
    n = int(SAMPLE_RATE * 0.85)
    out = []
    for i in range(n):
        t = i / SAMPLE_RATE
        attack = min(1.0, t / 0.008)
        decay = math.exp(-t * 3.2)
        s = (
            0.70 * math.sin(2.0 * math.pi * freq * t)
            + 0.28 * math.sin(2.0 * math.pi * freq * 2.0 * t) * math.exp(-t * 5.0)
            + 0.12 * math.sin(2.0 * math.pi * freq * 3.0 * t) * math.exp(-t * 8.0)
        )
        out.append(math.tanh(s * 1.2) * attack * decay * 0.88)
    return out


def gen_piano_c4() -> list[float]:
    freq = 261.626  # C4
    n = int(SAMPLE_RATE * 1.1)
    out = []
    for i in range(n):
        t = i / SAMPLE_RATE
        attack = min(1.0, t / 0.005)
        s = (
            0.65 * math.sin(2.0 * math.pi * freq * t) * math.exp(-t * 2.6)
            + 0.26 * math.sin(2.0 * math.pi * freq * 2.0 * t) * math.exp(-t * 4.2)
            + 0.14 * math.sin(2.0 * math.pi * freq * 3.0 * t) * math.exp(-t * 6.5)
            + 0.07 * math.sin(2.0 * math.pi * freq * 4.0 * t) * math.exp(-t * 9.0)
        )
        out.append(s * attack * 0.9)
    return out


def gen_violin_c4() -> list[float]:
    freq = 261.626  # C4
    n = int(SAMPLE_RATE * 1.15)
    out = []
    for i in range(n):
        t = i / SAMPLE_RATE
        attack = min(1.0, t / 0.09)
        release = min(1.0, (n - i) / (SAMPLE_RATE * 0.15))
        vibrato = 1.0 + 0.005 * math.sin(2.0 * math.pi * 5.5 * t) * min(1.0, t / 0.25)
        f = freq * vibrato
        s = 0.0
        for h in range(1, 7):
            s += (1.0 / (h * 1.15)) * math.sin(2.0 * math.pi * f * h * t)
        out.append(s * attack * release * 0.55)
    return out


def gen_synth_c4() -> list[float]:
    freq = 261.626  # C4
    n = int(SAMPLE_RATE * 0.85)
    out = []
    for i in range(n):
        t = i / SAMPLE_RATE
        attack = min(1.0, t / 0.012)
        env = math.exp(-t * 2.4)
        s = (
            0.45 * math.sin(2.0 * math.pi * freq * t)
            + 0.35 * math.sin(2.0 * math.pi * (freq * 1.004) * t)
            + 0.25 * math.sin(2.0 * math.pi * (freq * 2.0) * t) * math.exp(-t * 4.0)
            + 0.15 * math.sin(2.0 * math.pi * (freq * 3.0) * t) * math.exp(-t * 6.0)
        )
        out.append(s * attack * env * 0.8)
    return out


def gen_vox_chop() -> list[float]:
    freq = 261.626
    n = int(SAMPLE_RATE * 0.55)
    out = []
    for i in range(n):
        t = i / SAMPLE_RATE
        attack = min(1.0, t / 0.02)
        env = math.exp(-t * 3.8)
        formant1 = math.sin(2.0 * math.pi * 730.0 * t) * 0.25
        carrier = (
            0.55 * math.sin(2.0 * math.pi * freq * t)
            + 0.35 * math.sin(2.0 * math.pi * freq * 2.0 * t)
            + formant1 * math.sin(2.0 * math.pi * freq * t)
        )
        out.append(carrier * attack * env * 0.8)
    return out


def gen_sfx_riser() -> list[float]:
    n = int(SAMPLE_RATE * 0.90)
    out = []
    phase = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        progress = t / 0.90
        freq = 160.0 + 1300.0 * (progress ** 2)
        phase += 2.0 * math.pi * freq / SAMPLE_RATE
        amp = (progress ** 1.3) * min(1.0, (n - i) / (SAMPLE_RATE * 0.04))
        out.append(math.sin(phase) * amp * 0.72)
    return out


def gen_sfx_impact() -> list[float]:
    rng = random.Random(2026)
    n = int(SAMPLE_RATE * 0.75)
    out = []
    phase = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        freq = 42.0 + 120.0 * math.exp(-t * 14.0)
        phase += 2.0 * math.pi * freq / SAMPLE_RATE
        sub = math.sin(phase) * math.exp(-t * 3.8)
        whoosh = rng.uniform(-1.0, 1.0) * math.exp(-t * 7.5) * 0.35
        out.append(math.tanh((sub + whoosh) * 1.2) * 0.88)
    return out


def main() -> None:
    samples = {
        "drums_kick.wav": gen_kick(),
        "drums_tom.wav": gen_tom(),
        "claps.wav": gen_clap(),
        "snare.wav": gen_snare(),
        "hihat_closed.wav": gen_hihat(decay=38.0, duration=0.14),
        "hihat_open.wav": gen_hihat(decay=9.0, duration=0.45),
        "bass_c2.wav": gen_bass_c2(),
        "piano_c4.wav": gen_piano_c4(),
        "violin_c4.wav": gen_violin_c4(),
        "synth_c4.wav": gen_synth_c4(),
        "vox_chop.wav": gen_vox_chop(),
        "sfx_riser.wav": gen_sfx_riser(),
        "sfx_impact.wav": gen_sfx_impact(),
    }
    for name, data in samples.items():
        write_wav(name, data)
    print(f"Generated {len(samples)} WAV files in {OUT_DIR}")


if __name__ == "__main__":
    main()
