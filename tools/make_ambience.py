"""Synthesises quiet, seamlessly looping ambience layers for Formikarya 2.0."""
import math
import random
import struct
import wave
from pathlib import Path

RATE = 22_050
SECONDS = 6.0
OUT = Path(__file__).resolve().parents[1] / "app" / "src" / "main" / "res" / "raw"
OUT.mkdir(parents=True, exist_ok=True)


def write_loop(name, samples):
    path = OUT / name
    with wave.open(str(path), "wb") as wav:
        wav.setnchannels(1)
        wav.setsampwidth(2)
        wav.setframerate(RATE)
        wav.writeframes(b"".join(struct.pack("<h", int(max(-1.0, min(1.0, v)) * 32767)) for v in samples))
    print(f"wrote {path} ({path.stat().st_size} bytes)")


def seam_fade(values, n=900):
    out = []
    for i, value in enumerate(values):
        edge = min(1.0, i / n, (len(values) - 1 - i) / n)
        out.append(value * edge)
    return out


# 1) Soft day wind: brown-ish low-passed noise with a slow swell.
random.seed(31)
low = 0.0
wind = []
for n in range(int(RATE * SECONDS)):
    t = n / RATE
    low = low * 0.985 + (random.random() - 0.5) * 0.045
    swell = 0.55 + 0.25 * math.sin(2 * math.pi * t / SECONDS)
    wind.append(low * 1.8 * swell + (random.random() - 0.5) * 0.006)
write_loop("amb_wind_soft.wav", seam_fade(wind))

# 2) Soft rain: decorrelated sparse droplets plus hiss.
random.seed(41)
rain = []
for n in range(int(RATE * SECONDS)):
    t = n / RATE
    hiss = (random.random() - 0.5) * 0.022
    drop = 0.0
    if random.random() < 0.0018:
        drop = random.uniform(-0.08, 0.08)
    rain.append(hiss + drop * math.exp(-((t * 60) % 1.0) * 4.0))
write_loop("amb_rain_soft.wav", seam_fade(rain))

# 3) Distant dawn birds: a few short, low volume FM chirps separated by quiet gaps.
random.seed(52)
birds = [0.0] * int(RATE * SECONDS)
for start, base, length in ((0.38, 2800, 0.14), (1.92, 3400, 0.10), (2.18, 3650, 0.11), (4.47, 2500, 0.16)):
    begin = int(start * RATE)
    for k in range(int(length * RATE)):
        idx = begin + k
        if idx >= len(birds):
            break
        t = k / RATE
        env = math.sin(math.pi * k / (length * RATE)) ** 1.5
        freq = base + 390 * math.sin(2 * math.pi * 6 * t) + 250 * t / length
        birds[idx] += env * (0.045 * math.sin(2 * math.pi * freq * t) + 0.010 * math.sin(2 * math.pi * freq * 2.02 * t))
write_loop("amb_dawn_birds.wav", seam_fade(birds))

# 4) Nest interior: very quiet low rumble with slow grain ticks.
random.seed(63)
rumble = []
r = 0.0
for n in range(int(RATE * SECONDS)):
    t = n / RATE
    r = r * 0.997 + (random.random() - 0.5) * 0.025
    tick = 0.015 if random.random() < 0.00025 else 0.0
    rumble.append((r * 0.9 + tick) * (0.7 + 0.2 * math.sin(2 * math.pi * t / SECONDS)))
write_loop("amb_nest_soil.wav", seam_fade(rumble))
