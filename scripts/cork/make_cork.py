#!/usr/bin/env python3
"""
병 입구에 꽂는 코르크 마개 그림(jar_cork.webp)을 만든다. 결과물은 저장소에 커밋되어 있고, 바꿀 때만 실행한다.

사진이 아니라 코드로 그린 질감이다: 코르크 바탕색 + 여러 크기의 얼룩 + 어두운 알갱이.
넓은 윗판(병 입구 테두리에 얹힘)과, 입구 안으로 들어가는 조금 좁은 마개 몸통(유리 너머로 흐리게 보임)으로 이뤄진다.
치수는 병 그림(jar_glass.webp, 639x1000)의 픽셀을 2배로 키운 값이다. 입구 테두리 타원의 가운데는 위쪽 타원 중심에서 아래로
CAP_THICKNESS 만큼 내려간 곳(CAP_BOTTOM_Y)이다 — JarCanvas.kt 의 CORK_* 상수와 맞춰야 한다.

필요: python3, numpy, Pillow
사용법: scripts/cork/make_cork.py
"""
import os
import numpy as np
from PIL import Image, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, "core/jarscene/src/main/res/drawable-nodpi/jar_cork.webp")

SS = 3                      # 겹쳐 그린 뒤 줄이는 배율 (가장자리 부드럽게)
W, H = 640, 250             # 결과 크기 (병 그림 픽셀의 2배)
CX = W / 2
CAP_RX, CAP_RY = 300, 44    # 윗판 타원 반지름
CAP_TOP_Y = 48              # 윗판 윗면 타원 가운데
CAP_THICKNESS = 60
CAP_BOTTOM_Y = CAP_TOP_Y + CAP_THICKNESS   # 108
PLUG_TOP_HALF, PLUG_BOTTOM_HALF = 262, 238
PLUG_HEIGHT = 92
PLUG_RY = 36

TOP = np.array([212, 181, 146], float)
SIDE = np.array([208, 175, 138], float)
SIDE_DARK = np.array([178, 144, 108], float)
PLUG = np.array([196, 174, 144], float)
FLECK_DARK = np.array([120, 84, 52], float)
FLECK_LIGHT = np.array([232, 208, 172], float)


def blobs(rng, shape, scale, strength):
    """scale 픽셀 크기의 부드러운 얼룩 (-strength..strength)."""
    small = rng.standard_normal((max(2, shape[0] // scale), max(2, shape[1] // scale))).astype(np.float32)
    img = Image.fromarray(((small - small.min()) / (np.ptp(small) + 1e-6) * 255).astype(np.uint8))
    img = img.resize((shape[1], shape[0]), Image.BICUBIC).filter(ImageFilter.GaussianBlur(scale / 3))
    a = np.asarray(img, np.float32) / 255.0 - 0.5
    return a * 2 * strength


def speckles(rng, shape, count, radius, ):
    mask = Image.new("L", (shape[1], shape[0]), 0)
    from PIL import ImageDraw
    d = ImageDraw.Draw(mask)
    for _ in range(count):
        x, y = rng.uniform(0, shape[1]), rng.uniform(0, shape[0])
        r = rng.uniform(radius * 0.5, radius * 1.6)
        rx, ry = r * rng.uniform(0.8, 1.8), r * rng.uniform(0.6, 1.1)
        d.ellipse([x - rx, y - ry, x + rx, y + ry], fill=int(rng.uniform(120, 255)))
    return np.asarray(mask.filter(ImageFilter.GaussianBlur(radius * 0.35)), np.float32) / 255.0


def main():
    rng = np.random.default_rng(7)
    w, h = W * SS, H * SS
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    x, y = xx / SS, yy / SS

    def ell(cx, cy, rx, ry):
        return ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 <= 1

    top_face = ell(CX, CAP_TOP_Y, CAP_RX, CAP_RY)
    cap = top_face | ((np.abs(x - CX) <= CAP_RX) & (y >= CAP_TOP_Y) & (y <= CAP_BOTTOM_Y)) | ell(CX, CAP_BOTTOM_Y, CAP_RX, CAP_RY)
    t = np.clip((y - CAP_BOTTOM_Y) / PLUG_HEIGHT, 0, 1)
    half = PLUG_TOP_HALF + (PLUG_BOTTOM_HALF - PLUG_TOP_HALF) * t
    plug_end = CAP_BOTTOM_Y + PLUG_HEIGHT
    plug = ((np.abs(x - CX) <= half) & (y >= CAP_BOTTOM_Y) & (y <= plug_end)) | ell(CX, plug_end, PLUG_BOTTOM_HALF, PLUG_RY)

    shape = (h, w)
    tex = (blobs(rng, shape, 90 * SS, 0.05) + blobs(rng, shape, 28 * SS, 0.06) + blobs(rng, shape, 9 * SS, 0.05))
    dark = speckles(rng, shape, 6500, 1.5 * SS)
    light = speckles(rng, shape, 3600, 1.3 * SS)

    def colorize(base, mask_dark=0.55):
        c = base[None, None, :] * (1 + tex[..., None])
        c = c * (1 - dark[..., None] * mask_dark) + FLECK_DARK[None, None, :] * dark[..., None] * mask_dark
        c = c * (1 - light[..., None] * 0.45) + FLECK_LIGHT[None, None, :] * light[..., None] * 0.45
        return c

    rgb = np.zeros((h, w, 3), np.float32)
    alpha = np.zeros((h, w), np.float32)

    # 마개 몸통: 유리 너머로 보이므로 옅고 부드럽다
    c = colorize(PLUG, 0.25)
    shade = 1 - 0.18 * np.clip((x - CX) / PLUG_TOP_HALF, -1, 1) - 0.10 * t
    rgb[plug] = (c * shade[..., None])[plug]
    alpha[plug] = 0.90

    # 윗판 옆면: 왼쪽 위에서 오는 빛 — 왼쪽이 밝고 오른쪽·아래가 어둡다
    side_shade = np.clip(0.5 + 0.5 * (x - CX) / CAP_RX, 0, 1)
    side_c = SIDE[None, None, :] * (1 - side_shade[..., None]) + SIDE_DARK[None, None, :] * side_shade[..., None]
    c = colorize(np.array([255.0, 255.0, 255.0]), 0.40) * (side_c / 255.0)
    below = np.clip((y - CAP_TOP_Y) / (CAP_BOTTOM_Y - CAP_TOP_Y + CAP_RY), 0, 1)
    c = c * (1 - 0.18 * below[..., None])
    rgb[cap] = c[cap]
    alpha[cap] = 1.0

    # 윗면: 옆면보다 밝고 알갱이가 더 도드라진다. 뒤쪽 가장자리는 살짝 어둡다
    c = colorize(TOP, 0.50)
    back = np.clip((CAP_TOP_Y - y) / CAP_RY, -1, 1) * 0.05
    c = c * (1 + back[..., None])
    rgb[top_face] = c[top_face]

    # 윗면 가장자리의 얇은 밝은 선(모서리가 둥글게 닳은 느낌)
    inner = ell(CX, CAP_TOP_Y + 2, CAP_RX - 5, CAP_RY - 2.5)
    rim = top_face & ~inner
    rgb[rim] = rgb[rim] * 0.9 + np.array([235, 208, 172], np.float32) * 0.1

    rgb = np.clip(rgb, 0, 255)
    rgba = np.dstack([rgb, alpha * 255]).astype(np.uint8)
    img = Image.fromarray(rgba, "RGBA").resize((W, H), Image.LANCZOS)
    img.save(OUT, "WEBP", quality=94, method=6)
    print(OUT, img.size)


if __name__ == "__main__":
    main()
