#!/usr/bin/env python3
"""Play 스토어 그래픽 이미지(1024×500, 영어·한국어)를 만든다.

앱의 벽·벽감 그림에 앱이 그린 병(기념일 구슬 캡처)을 세운다. 병은 밝은 단색 바탕에 그려져 있어,
바탕 색으로 나눈 값을 벽감에 곱해 얹는다. 병 그림이나 벽감을 바꾸면 다시 실행한다.
실행: python3 scripts/store/make_feature_graphic.py
"""
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parents[2]
NICHE_DIR = ROOT / "feature/habit-detail/src/main/res/drawable-nodpi"
BEADS = ROOT / "core/jarscene/src/main/res/drawable-nodpi"
JAR = ROOT / "core/jarscene/src/test/screenshots/jar_event_beads.png"
FONTS = ROOT / "core/designsystem/src/main/res/font"
WORDMARK = ROOT / "scripts/icon/fonts/bitra_wordmark.ttf"
OUT = ROOT / "docs/store"

WIDTH, HEIGHT = 1024, 500
INK, SOFT = (45, 41, 38), (111, 103, 94)
# 벽감 그림(720×1080)에서 빼는 안쪽 벽의 가운데 줄. 앞뒤를 BLEND 만큼 겹쳐 잇는다.
CUT_FROM, CUT_TO, BLEND = 300, 560, 80
JAR_BOTTOM, JAR_CENTER, STONE_JAR_HEIGHT = 1002, 290, 590


def load(path):
    return Image.open(path).convert("RGBA")


def shortened(niche):
    """벽감의 가운데를 덜어 낮은 벽감을 만든다."""
    top = np.asarray(niche.crop((0, 0, niche.width, CUT_FROM + BLEND))).astype(np.float32)
    bottom = np.asarray(niche.crop((0, CUT_TO, niche.width, niche.height))).astype(np.float32)
    mix = np.linspace(0, 1, BLEND)[:, None, None]
    seam = top[CUT_FROM:] * (1 - mix) + bottom[:BLEND] * mix
    return Image.fromarray(np.vstack([top[:CUT_FROM], seam, bottom[BLEND:]]).astype(np.uint8), "RGBA")


def multiply_jar(niche, bottom):
    """캡처의 병을 바탕색으로 나눠 벽감에 곱한다. 바탕은 1이 되어 사라진다."""
    shot = Image.open(JAR).convert("RGB")
    paper = np.array(shot.getpixel((4, 4)), np.float32)
    ratio = np.clip(np.asarray(shot).astype(np.float32) / paper, 0, 1.0)
    ratio[ratio > 0.992] = 1.0
    box = Image.fromarray((np.any(ratio < 0.985, axis=2) * 255).astype(np.uint8)).getbbox()
    jar = Image.fromarray((ratio[box[1]:box[3], box[0]:box[2]] * 255).astype(np.uint8), "RGB")
    width = round(jar.width * STONE_JAR_HEIGHT / jar.height)
    jar = jar.resize((width, STONE_JAR_HEIGHT), Image.LANCZOS)
    x, y = JAR_CENTER - width // 2, bottom - STONE_JAR_HEIGHT
    base = np.asarray(niche).astype(np.float32).copy()
    area = base[y:bottom, x:x + width, :3]
    area *= np.asarray(jar).astype(np.float32) / 255
    return Image.fromarray(base.astype(np.uint8), "RGBA")


def seat_bead(niche, name, cx, floor, size):
    """돌 위에 놓인 구슬 한 알. 해는 왼쪽 위라 그림자는 오른쪽에 둔다."""
    shadow = Image.new("RGBA", niche.size, (90, 70, 48, 0))
    mask = Image.new("L", niche.size)
    ImageDraw.Draw(mask).ellipse((cx - size * 0.32, floor - size * 0.12, cx + size * 0.62, floor + size * 0.1), fill=90)
    shadow.putalpha(mask.filter(ImageFilter.GaussianBlur(size * 0.07)))
    niche.alpha_composite(shadow)
    bead = load(BEADS / f"{name}.webp").resize((size, size), Image.LANCZOS)
    niche.alpha_composite(bead, (round(cx - size / 2), round(floor - size + size * 0.03)))


def scene():
    wall = load(NICHE_DIR / "detail_wall_wide.webp").crop((0, 0, 875, 428)).resize((WIDTH, HEIGHT), Image.LANCZOS)
    niche = shortened(load(NICHE_DIR / "detail_niche.webp"))
    lost = 1080 - niche.height
    niche = multiply_jar(niche, JAR_BOTTOM - lost)
    seat_bead(niche, "bead_wood_2", 534, JAR_BOTTOM - lost - 4, 92)
    height = 476
    niche = niche.resize((round(niche.width * height / niche.height), height), Image.LANCZOS)
    wall.alpha_composite(niche, (WIDTH - niche.width - 56, (HEIGHT - height) // 2))
    return wall


def graphic(tagline, font_name, size):
    im = scene()
    pen = ImageDraw.Draw(im)
    left = 76
    pen.text((left - 4, 232), "bitra", font=ImageFont.truetype(str(WORDMARK), 124), fill=INK, anchor="ls")
    pen.text((left, 292), tagline, font=ImageFont.truetype(str(FONTS / font_name), size), fill=SOFT, anchor="ls")
    return im.convert("RGB")


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    graphic("One bead for every time you do it.", "maruburi_semibold.ttf", 26).save(OUT / "feature-graphic-en.png")
    graphic("해낼 때마다 한 알, 병에 쌓여요", "maruburi_semibold.ttf", 28).save(OUT / "feature-graphic-ko.png")


if __name__ == "__main__":
    main()
