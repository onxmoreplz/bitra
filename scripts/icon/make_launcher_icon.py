#!/usr/bin/env python3
"""앱 아이콘·스플래시·워드마크를 만든다 (2026-12-25, 로고 시안 3 "빈자리": 병 모양의 빈자리와 구슬 한 알).

render_icon.py 가 찍은 그림 한 장(108dp, 가운데 72dp 가 보이는 자리)에서 모두 잘라 낸다.
- drawable-*dpi/ic_launcher_background.webp: 적응형 아이콘의 그림 전체. 앞 그림은 투명이라 런처가 두 장을 따로 움직여도 어긋나지 않는다.
- mipmap-*dpi/ic_launcher{,_round}.webp, ic_launcher-playstore.png, docs/store/icon-512.png
- drawable/ic_launcher_monochrome.xml: 테마 아이콘. 병 자리를 채우고 구슬은 비운다.
- feature/reminder·feature/hourglass 의 drawable/ic_stat_reminder.xml: 상태 바·알림의 작은 아이콘 (24dp, 같은 모양)
- drawable-nodpi/ic_splash_jar.webp: 흰 화면을 도자기 판으로 보고 병 자리만 파 놓은 스플래시 그림.
- drawable/ic_splash_branding.xml: 워드마크 "bitra" (Marcellus, SIL OFL. fonts/ 에는 쓰는 다섯 글자만 이름을 바꿔 둔다)

사용: python3 scripts/icon/make_launcher_icon.py <render_icon.py 의 출력>   (Pillow, numpy, fonttools)
"""
import math
import os
import sys

import numpy as np
from fontTools.pens.boundsPen import BoundsPen
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont
from PIL import Image, ImageDraw, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
RES = os.path.join(ROOT, "app/src/main/res")
DENSITIES = {"mdpi": 1.0, "hdpi": 1.5, "xhdpi": 2.0, "xxhdpi": 3.0, "xxxhdpi": 4.0}

# render_icon.py 와 같은 치수 (그림 한 변 = 15)
CANVAS = 15.0
JAR_HEIGHT, JAR_HALF_WIDTH, FOOT_ROUND, BEAD = 6.9, 2.08, 0.62, 1.12
HEIGHTS = [0, .03, .08, .18, .30, .42, .55, .62, .70, .78, .84, .88, .92, .97, 1]
RADII = [1, 1, 1, 1, 1, 1, .994, .965, .862, .703, .623, .624, .658, .764, .789]

SPLASH_PX = 864
INK = "#2B2926"
WORD_WIDTH_DP = 92.0
# 글자 사이 (글꼴 단위, 2048 em)
TRACKING = {"b": 70, "i": 80, "t": 52, "r": 34, "a": 0}


def save_lossy(image, path, quality=92):
    image.convert("RGB").save(path, quality=quality, method=6)


def smoothed(image, size):
    return image.resize((size, size), Image.LANCZOS)


def masked(tile, round_icon):
    """옛 런처용: 모서리를 깎거나 동그랗게 자른 투명 바탕 그림."""
    size = tile.width
    big = Image.new("L", (size * 4, size * 4), 0)
    pad = size * 4 // 24
    box = (pad, pad, size * 4 - pad, size * 4 - pad)
    if round_icon:
        ImageDraw.Draw(big).ellipse(box, fill=255)
    else:
        ImageDraw.Draw(big).rounded_rectangle(box, radius=size * 4 * 0.18, fill=255)
    result = tile.convert("RGBA")
    result.putalpha(big.resize((size, size), Image.LANCZOS))
    return result


def jar_radius(t):
    last = len(HEIGHTS) - 1

    def slope(k):
        lo, hi = max(k - 1, 0), min(k + 1, last)
        return (RADII[hi] - RADII[lo]) / (HEIGHTS[hi] - HEIGHTS[lo])

    i = next((k for k in range(last) if HEIGHTS[k + 1] >= t), last - 1)
    h = HEIGHTS[i + 1] - HEIGHTS[i]
    s = (t - HEIGHTS[i]) / h
    return ((2 * s ** 3 - 3 * s * s + 1) * RADII[i] + (s ** 3 - 2 * s * s + s) * h * slope(i)
            + (-2 * s ** 3 + 3 * s * s) * RADII[i + 1] + (s ** 3 - s * s) * h * slope(i + 1))


def jar_outline(to_x, to_y, steps=60):
    floor = -JAR_HEIGHT / 2
    side = []
    for i in range(10):
        a = -math.pi / 2 + math.pi / 2 * i / 9
        side.append((JAR_HALF_WIDTH - FOOT_ROUND + FOOT_ROUND * math.cos(a), floor + FOOT_ROUND * (1 + math.sin(a))))
    start = FOOT_ROUND / JAR_HEIGHT + .005
    for i in range(steps):
        t = start + (1 - start) * i / (steps - 1)
        side.append((JAR_HALF_WIDTH * jar_radius(t), floor + JAR_HEIGHT * t))
    return [(to_x(x), to_y(y)) for x, y in side + [(-x, y) for x, y in reversed(side)]]


def write(path, text):
    with open(path, "w", encoding="utf-8") as file:
        file.write(text)


def mark_path(size, scale):
    """병 모양을 채우고 구슬 한 알을 비운 한 색 그림. scale 은 그림 단위(병 높이 6.9) 하나의 dp."""
    middle = size / 2
    outline = jar_outline(lambda x: middle + x * scale, lambda y: middle - y * scale, steps=30)
    jar = "M" + " L".join(f"{x:.2f},{y:.2f}" for x, y in outline) + " Z"
    # 구슬 둘레에 병 바닥이 가늘게 남도록 조금 작게 비운다
    r = BEAD * scale * 0.90
    cx = middle + (JAR_HALF_WIDTH - BEAD - .03) * scale
    cy = middle + (JAR_HEIGHT / 2 - BEAD) * scale
    bead = f"M{cx - r:.2f},{cy:.2f} a{r:.2f},{r:.2f} 0 1,0 {2 * r:.2f},0 a{r:.2f},{r:.2f} 0 1,0 {-2 * r:.2f},0 Z"
    return f"{jar} {bead}"


def mark_vector(size, scale, color, comment):
    return f"""<?xml version="1.0" encoding="utf-8"?>
<!-- {comment} scripts/icon/make_launcher_icon.py 가 만든다 -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="{size}dp"
    android:height="{size}dp"
    android:viewportWidth="{size}"
    android:viewportHeight="{size}">
    <path
        android:fillColor="{color}"
        android:fillType="evenOdd"
        android:pathData="{mark_path(size, scale)}" />
</vector>
"""


def monochrome():
    write(os.path.join(RES, "drawable/ic_launcher_monochrome.xml"), mark_vector(
        108, 108 / CANVAS, "#FF000000", "테마 아이콘(Android 13+): 병 모양을 채우고 구슬 한 알을 비운다.",
    ))
    for feature in ("reminder", "hourglass"):
        write(os.path.join(ROOT, f"feature/{feature}/src/main/res/drawable/ic_stat_reminder.xml"), mark_vector(
            24, 20 / JAR_HEIGHT, "#FFFFFFFF", "상태 바·알림의 작은 아이콘: 앱 아이콘과 같은 병과 구슬 한 알.",
        ))


def wordmark():
    font = TTFont(os.path.join(HERE, "fonts/bitra_wordmark.ttf"))
    glyphs, names = font.getGlyphSet(), font.getBestCmap()

    def draw(pen, scale=1.0, dx=0.0, dy=0.0):
        x = 0
        for letter in "bitra":
            glyph = glyphs[names[ord(letter)]]
            glyph.draw(TransformPen(pen, (scale, 0, 0, -scale, dx + x * scale, dy)))
            x += glyph.width + TRACKING[letter]

    bounds = BoundsPen(glyphs)
    draw(bounds)
    left, top, right, bottom = bounds.bounds
    scale = WORD_WIDTH_DP / (right - left)
    path = SVGPathPen(glyphs, ntos=lambda v: f"{v:.2f}")
    draw(path, scale, 100 - (left + right) / 2 * scale, 40 - (top + bottom) / 2 * scale)
    write(os.path.join(RES, "drawable/ic_splash_branding.xml"), f"""<?xml version="1.0" encoding="utf-8"?>
<!-- 스플래시 하단 워드마크 (Android 12+ 의 브랜딩 이미지, 200x80dp). 글자 경로는 Marcellus(SIL OFL)의 "bitra".
     scripts/icon/make_launcher_icon.py 가 만든다 -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="200dp"
    android:height="80dp"
    android:viewportWidth="200"
    android:viewportHeight="80">
    <path
        android:fillColor="{INK}"
        android:pathData="{path.getCommands()}" />
</vector>
""")


def splash(art):
    """판의 색을 흰색으로 끌어올려 화면 바탕과 잇고, 파인 자리와 그 모서리만 남긴다."""
    size = art.width
    unit = size / CANVAS
    pixels = np.asarray(art.convert("RGB"), dtype=np.float32)
    # 판은 왼쪽 위가 밝다. 자리 둘레의 밝기를 기울어진 면으로 재서 나눠야 어두운 쪽 둘레에 테가 남지 않는다
    y, x = np.mgrid[0:size, 0:size].astype(np.float32) / size - 0.5
    ring = (np.maximum(np.abs(x) / 0.24, np.abs(y) / 0.31) > 1) & (np.abs(x) < 0.33) & (np.abs(y) < 0.40)
    basis = np.stack([np.ones(ring.sum(), np.float32), x[ring], y[ring]], axis=1)
    plane = np.linalg.lstsq(basis, pixels[ring], rcond=None)[0]
    slab = plane[0] + x[..., None] * plane[1] + y[..., None] * plane[2]
    white = np.clip(pixels * (255.0 / (slab * 0.975)), 0, 255).astype(np.uint8)
    mask = Image.new("L", (size, size), 0)
    outline = jar_outline(lambda x: size / 2 + x * unit, lambda y: size / 2 - y * unit, steps=200)
    ImageDraw.Draw(mask).polygon(outline, fill=255)
    # 모서리의 둥근 턱(0.1)까지 온전히 담고 그 밖에서 부드럽게 사라진다
    grow = int(unit * 0.16) * 2 + 1
    mask = mask.filter(ImageFilter.MaxFilter(grow)).filter(ImageFilter.GaussianBlur(unit * 0.035))
    result = Image.fromarray(white).convert("RGBA")
    result.putalpha(mask)
    result = smoothed(result, SPLASH_PX)
    result.save(os.path.join(RES, "drawable-nodpi/ic_splash_jar.webp"), quality=94, method=6)


def main():
    art = Image.open(sys.argv[1]).convert("RGB")
    size = art.width
    cut = round(size * (1 - 72 / 108) / 2)
    tile = art.crop((cut, cut, size - cut, size - cut))
    for name, density in DENSITIES.items():
        save_lossy(smoothed(art, round(108 * density)), os.path.join(RES, f"drawable-{name}/ic_launcher_background.webp"))
        small = smoothed(tile, round(48 * density))
        for suffix, round_icon in (("", False), ("_round", True)):
            masked(small, round_icon).save(
                os.path.join(RES, f"mipmap-{name}/ic_launcher{suffix}.webp"), quality=95, method=6,
            )
    store = smoothed(tile, 512)
    store.save(os.path.join(ROOT, "docs/store/icon-512.png"))
    store.save(os.path.join(ROOT, "app/src/main/ic_launcher-playstore.png"))
    splash(art)
    monochrome()
    wordmark()


if __name__ == "__main__":
    main()
