#!/usr/bin/env python3
"""Compose the README banner and square brand mark from real emulator screenshots."""
from __future__ import annotations

import math
import pathlib
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = pathlib.Path(__file__).resolve().parent.parent
SHOTS = ROOT / "docs" / "screenshots"
OUT = ROOT / "docs" / "media"
OUT.mkdir(parents=True, exist_ok=True)

GEORGIA = r"C:\Windows\Fonts\georgia.ttf"
GEORGIA_B = r"C:\Windows\Fonts\georgiab.ttf"
GEORGIA_I = r"C:\Windows\Fonts\georgiai.ttf"
SEGOE = r"C:\Windows\Fonts\segoeui.ttf"
SEGOE_B = r"C:\Windows\Fonts\segoeuib.ttf"
CONSOLA = r"C:\Windows\Fonts\consola.ttf"


def font(path: str, size: int) -> ImageFont.FreeTypeFont:
    return ImageFont.truetype(path, size)


def rounded_shot(shot: pathlib.Path, width: int, radius: int, border: int) -> Image.Image:
    img = Image.open(shot).convert("RGB")
    height = round(width * img.height / img.width)
    img = img.resize((width, height), Image.LANCZOS)
    # Kehribar/kâğıt renkli ince çerçeve
    frame = Image.new("RGB", (width + border * 2, height + border * 2), (231, 221, 202))
    mask = Image.new("L", frame.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, frame.width - 1, frame.height - 1), radius=radius + border, fill=255)
    out = Image.new("RGBA", frame.size, (0, 0, 0, 0))
    out.paste(frame, (0, 0), mask)
    inner = Image.new("RGBA", img.size, (0, 0, 0, 0))
    inner_mask = Image.new("L", img.size, 0)
    ImageDraw.Draw(inner_mask).rounded_rectangle((0, 0, img.width - 1, img.height - 1), radius=radius, fill=255)
    inner.paste(img, (0, 0), inner_mask)
    out.alpha_composite(inner, (border, border))
    return out


def add_phone(canvas: Image.Image, phone: Image.Image, center: tuple[int, int], angle: float) -> None:
    rotated = phone.rotate(angle, expand=True, resample=Image.BICUBIC)
    # yumuşak gölge
    shadow_alpha = rotated.split()[-1].point(lambda a: int(a * 0.45))
    shadow = Image.new("RGBA", rotated.size, (0, 0, 0, 0))
    shadow.putalpha(shadow_alpha)
    shadow = shadow.filter(ImageFilter.GaussianBlur(30))
    sx = int(center[0] - rotated.width / 2 + 18)
    sy = int(center[1] - rotated.height / 2 + 34)
    canvas.alpha_composite(shadow, (sx, sy))
    px = int(center[0] - rotated.width / 2)
    py = int(center[1] - rotated.height / 2)
    canvas.alpha_composite(rotated, (px, py))


def main() -> None:
    # ---- kare marka simgesi: gerçek ekran görüntüsündeki markadan kırpılır
    home = Image.open(SHOTS / "home_tr.png").convert("RGB")
    icon_box = (62, 209, 178, 325)  # bahçe ekranındaki yuvarlak marka logosu
    icon = home.crop(icon_box).resize((512, 512), Image.LANCZOS)
    icon.save(OUT / "logo.png")

    W, H = 1600, 960
    bg = Image.new("RGB", (W, H), (27, 33, 25))
    px = bg.load()
    for y in range(H):
        for x in range(W):
            # sol üstten sağ alta sıcak toprak geçişi
            t = (x * 0.35 + y * 0.65) / W
            r = int(30 + 10 * t + 8 * (1 - x / W))
            g = int(39 + 15 * t)
            b = int(29 + 10 * t)
            px[x, y] = (r, g, b)
    canvas = bg.convert("RGBA")
    deco = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    dd = ImageDraw.Draw(deco)
    # konsantrik alan halkaları
    for radius, alpha in [(520, 16), (380, 20), (250, 22), (140, 26)]:
        dd.ellipse((W - 480 - radius, 120 - radius, W - 480 + radius, 120 + radius), outline=(227, 172, 86, alpha), width=2)
    dd.ellipse((W - 480, -260, W - 480 + 180, -80), fill=(227, 172, 86, 18))
    dd.ellipse((W - 770, H - 270, W - 770 + 220, H - 50), fill=(182, 98, 67, 16))
    for i in range(38):
        cx = int((i * 137 + 61) % W)
        cy = int((i * 89 + 23) % H)
        dd.ellipse((cx, cy, cx + 3 + i % 3, cy + 3 + i % 3), fill=(236, 200, 130, 22 + (i % 4) * 8))
    canvas = Image.alpha_composite(canvas, deco)

    # Sağ tarafa iki gerçek ekran: önde Türkçe bahçe, arkada yuva kesiti
    phone_a = rounded_shot(SHOTS / "world_border_tr.png", 430, 32, 7)
    phone_b = rounded_shot(SHOTS / "world_relations_tr.png", 430, 32, 7)
    add_phone(canvas, phone_b, (1415, 482), 3.8)
    add_phone(canvas, phone_a, (1168, 512), -4.0)

    draw = ImageDraw.Draw(canvas)
    # Küçük marka simgesi
    mark = icon.copy().resize((96, 96), Image.LANCZOS)
    mark_mask = Image.new("L", (96, 96), 0)
    ImageDraw.Draw(mark_mask).ellipse((0, 0, 95, 95), fill=255)
    canvas.paste(mark, (92, 108), mark_mask)
    draw.text((204, 111), "F O R M I K A R Y A", font=font(SEGOE_B, 23), fill=(227, 172, 86))
    draw.text((204, 146), "gerçek zamanlı · müdahalesiz · çevrimdışı", font=font(SEGOE, 19), fill=(207, 200, 182))
    draw.text((92, 252), "Formikarya", font=font(GEORGIA_B, 112), fill=(247, 241, 227))
    draw.text((98, 400), "Kendi kendine işleyen bir dünya.", font=font(GEORGIA_I, 42), fill=(231, 210, 166))
    draw.text((98, 460), "A world that runs on its own.", font=font(GEORGIA_I, 32), fill=(196, 184, 156))
    draw.line((98, 538, 760, 538), fill=(227, 172, 86, 150), width=2)
    facts = [
        ("Altı gerçek karınca türü", "Six real ant species"),
        ("Komşuluklar · sınır sürtüşmeleri · ateşkesler", "Neighbourhoods · border scuffles · truces"),
        ("2.214 çevrimdışı not · EN / TR", "2,214 offline notes · EN / TR"),
    ]
    y = 592
    for tr, en in facts:
        draw.ellipse((100, y + 12, 111, y + 23), fill=(227, 172, 86))
        draw.text((128, y), tr, font=font(SEGOE_B, 25), fill=(240, 233, 217))
        draw.text((128, y + 33), en, font=font(SEGOE, 20), fill=(171, 166, 149))
        y += 79
    draw.text((98, H - 58), "v1.3  ·  Kotlin + Jetpack Compose  ·  Room  ·  WorkManager", font=font(CONSOLA, 19), fill=(163, 160, 142))

    canvas.convert("RGB").save(OUT / "banner.png", optimize=True)
    print("wrote", OUT / "banner.png", canvas.size, "and", OUT / "logo.png")


if __name__ == "__main__":
    main()
