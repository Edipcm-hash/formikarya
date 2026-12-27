"""Synthesises a quiet, seamless 6-second cricket ambience for the live world."""
import math
import random
import struct
import wave
from pathlib import Path

RATE = 22_050
SECONDS = 6.0
OUT = Path(__file__).resolve().parents[1] / "app" / "src" / "main" / "res" / "raw" / "cricket_ambience.wav"
random.seed(71)

samples = []
for n in range(int(RATE * SECONDS)):
    t = n / RATE
    value = (random.random() - 0.5) * 0.012  # very low night air
    # Two distant crickets with their own slow pulse periods.
    for period, offset, carrier, level in ((1.12, 0.10, 4300.0, 0.075), (1.47, 0.63, 4750.0, 0.040)):
        local = (t - offset) % period
        if local < 0.105:
            pulse = min(1.0, local / 0.006, (0.105 - local) / 0.010)
            value += level * pulse * math.sin(2.0 * math.pi * carrier * local)
            value += level * 0.30 * pulse * math.sin(2.0 * math.pi * carrier * 2.0 * local)
    # Gentle fade at the seam keeps the loop click-free.
    edge = min(1.0, n / 600.0, (len(range(int(RATE * SECONDS))) - 1 - n) / 600.0)
    samples.append(int(max(-1.0, min(1.0, value)) * edge * 32767))

OUT.parent.mkdir(parents=True, exist_ok=True)
with wave.open(str(OUT), "wb") as wav:
    wav.setnchannels(1)
    wav.setsampwidth(2)
    wav.setframerate(RATE)
    wav.writeframes(b"".join(struct.pack("<h", s) for s in samples))
print(f"wrote {OUT} ({OUT.stat().st_size} bytes)")
