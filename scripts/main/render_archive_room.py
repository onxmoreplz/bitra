"""보관함의 회벽을 만들고, 가구 렌더링이 함께 쓰는 해와 카메라를 둔다 (Blender Cycles, 2026-12-30 사용자 시안).

해는 왼쪽 앞 위 하나다. 병을 두는 오크 장·다이어리 선반·마루는 render_oak_case.py 가 찍는다.

  archive_wall.webp              햇살이 비스듬히 스치는 회벽. 화면에 고정된다

사용: python3 scripts/main/render_archive_room.py <임시폴더> [wall] [--quick]   (저장소 루트에서)
"""
import math
import os
import sys

import bpy
import cv2
import numpy as np
from mathutils import Vector

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from render_props import ARCHIVE, camera, save, unseen  # noqa: E402
from render_room import (  # noqa: E402
    box, catcher, light, plain, reset, shoot, world)

QUICK = "--quick" in sys.argv
U, DIST = 8.0, 230                     # 1단위 = 8dp, 카메라 거리 (단위)
INK = (30, 44, 58)                     # 벽 그림자의 색 (BGR)
LIT, SHADED = (222, 231, 236), (176, 186, 193)      # 햇살이 든 벽과 그늘진 벽 (BGR)


def out(tmp):
    return tmp if QUICK else ARCHIVE


def sun(k=1.0, sky=0.36):
    """왼쪽 앞 위에서 드는 해. 그림자는 오른쪽 아래로 진다."""
    a, e = math.radians(56), math.radians(32)
    d = Vector((math.cos(e) * math.cos(a), math.cos(e) * math.sin(a), -math.sin(e)))
    light("SUN", tuple(-d * 500), (0, 0, 0), 2.5 * k, 0.09, (1, 0.955, 0.90))
    light("AREA", (-150, -190, 120), (0, 8, 0), 26000 * k, 140, (1, 0.97, 0.93))
    world(sky)


def stage(frame, eye, scale):
    """frame = (왼쪽, 오른쪽, 위, 아래) dp. 원점은 앞면(y=0) 의 (0, 0)."""
    left, right, above, below = frame
    sc = reset()
    w, h = round((left + right) * scale), round((above + below) * scale)
    camera(sc, w, h, U * scale, DIST, eye, above * scale)
    sc.camera.data.shift_x = (w / 2 - left * scale) / w
    return sc


def merged(solid, both, shade, floor=0.05, ink=INK):
    """물건은 그대로 두고 벽과 바닥에 진 그림자만 옅은 갈색으로 얹는다."""
    own, all_ = (i[..., 3].astype(np.float32) / 255 for i in (solid, both))
    cast = np.clip((all_ - own) / np.maximum(1 - own, 1e-3), 0, 1) * (own < 0.99)
    cast = np.clip((cast - floor) / (1 - floor), 0, 1) * shade
    a = own + cast * (1 - own)
    rgb = (solid[..., :3] * own[..., None] + np.array(ink, np.float32) * (cast * (1 - own))[..., None]) / np.maximum(a, 1e-6)[..., None]
    return np.dstack([rgb, a * 255]).clip(0, 255).astype(np.uint8)


def twice(tmp, name, frame, eye, scale, build, behind, shade, samples=120, k=1.0):
    """물건만, 그리고 그림자까지 두 번 찍어 합친다. behind(True) 는 그림자를 받는 면, behind(False) 는 되비추는 면."""
    layers = []
    for cast in (False, True):
        sc = stage(frame, eye, scale)
        build()
        behind(cast)
        sun(k)
        layers.append(shoot(sc, f"{tmp}/{name}_{int(cast)}.png", samples // 3 if cast else samples))
    return merged(layers[0], layers[1], shade)


def calmer(img, keep=0.88):
    """나무의 붉은 기를 덜어 시안의 가라앉은 오크로."""
    rgb = img[..., :3].astype(np.float32)
    grey = rgb.mean(2, keepdims=True)
    img[..., :3] = np.clip(grey + (rgb - grey) * keep, 0, 255)
    return img


def wall_at(y):
    def behind(cast):
        if cast:
            catcher((-400, y, -300), (400, y + 2, 300))
        else:
            unseen(box("wall", (-400, y, -300), (400, y + 2, 300), plain("wall", (0.70, 0.66, 0.60), 1), 0))
    return behind


# ---------------------------------------------------------------- 벽

def fractal(shape, cell, seed, octaves=5, keep=0.55, stretch=1.0):
    """여러 굵기의 얼룩을 겹친 무늬 (평균 0, 표준편차 1)."""
    rng, total = np.random.default_rng(seed), np.zeros(shape, np.float32)
    h, w = shape
    for o in range(octaves):
        c = max(cell / 2 ** o, 1.0)
        grid = rng.normal(0, 1, (int(h / c) + 4, int(w / (c * stretch)) + 4)).astype(np.float32)
        big = cv2.resize(grid, (round(grid.shape[1] * c * stretch), round(grid.shape[0] * c)), interpolation=cv2.INTER_CUBIC)
        total += big[:h, :w] * keep ** o
    return (total - total.mean()) / total.std()


def wall(tmp):
    """창 너머로 든 햇살이 회벽을 비스듬히 스친다. 글을 적는 바탕이라 그늘의 경계는 흐리게 두고 흙손 자국만 또렷하다.
    벽은 평평해서 모형을 만들지 않고, 흙손이 지나간 높낮이에 스치는 빛을 바로 셈한다."""
    s = 1.75
    h, w = round(920 * s), round(412 * s)
    y, x = np.mgrid[0:h, 0:w].astype(np.float32) / s
    # 비스듬한 두 줄기 햇살: 위 왼쪽은 그늘, 가운데와 오른쪽 아래가 밝다
    along = (x - 206) * 0.82 + (y - 460) * 0.57
    across = -(x - 206) * 0.57 + (y - 460) * 0.82 + fractal((h, w), 260 * s, 4, 2) * 9
    beam = lambda at, half, soft: 1 / (1 + np.exp(-(half - np.abs(across - at)) / soft))
    t = 0.40 + 0.50 * beam(-30, 95, 30) + 0.46 * beam(330, 150, 40) + 0.26 * beam(-330, 50, 36)
    t *= 1 - 0.16 * np.clip((x - 300) / 112, 0, 1) ** 2 - 0.10 * np.clip((60 - x) / 60, 0, 1)
    # 흙손 자국: 옆으로 길게 눌린 결, 군데군데 겹친 켜의 모서리, 고운 모래
    broad, sweep_, grit = fractal((h, w), 90 * s, 7, 4), fractal((h, w), 13 * s, 8, 4, 0.6, 2.6), fractal((h, w), 2.6, 9, 2)
    coat = np.tanh(fractal((h, w), 60 * s, 12, 6, 0.62, 1.6) * 5)
    height = cv2.GaussianBlur(broad * 3.0 + sweep_ * 0.62 + coat * 0.42, (0, 0), 0.9) + grit * 0.05
    gy, gx = np.gradient(height)
    relief = np.clip((gx * 0.8 + gy * 0.6) * 0.20, -0.16, 0.16)
    t = t + relief + broad * 0.018
    t = np.clip(t, -0.1, 1.1)[..., None]
    img = np.array(SHADED, np.float32) * (1 - t) + np.array(LIT, np.float32) * t
    img += np.random.default_rng(1).normal(0, 0.9, (h, w))[..., None]
    save(out(tmp), "archive_wall.webp", img.clip(0, 255).astype(np.uint8), 93)


if __name__ == "__main__":
    folder, wanted = sys.argv[1], [a for a in sys.argv[2:] if not a.startswith("-")]
    os.makedirs(folder, exist_ok=True)
    jobs = {"wall": wall}
    for key, job in jobs.items():
        if not wanted or key in wanted:
            job(folder)
