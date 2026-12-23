#!/usr/bin/env python3
"""구슬 메모를 적는 종이(note_paper.webp)를 만든다: 두툼한 면지, 손으로 뜬 듯 살짝 고르지 않은 가장자리, 옅은 그림자.

앱은 가장자리 조각은 그대로 두고 가운데만 늘여 쓴다(NotePaper.kt). MARGIN·PX 를 바꾸면 거기도 함께 고친다.
사진을 쓰지 않고 모두 계산으로 만든다. 실행: python3 scripts/note/make_note_paper.py
"""
import sys
from pathlib import Path

import numpy as np
from PIL import Image
from scipy import ndimage

ROOT = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(__file__).resolve().parents[2]
OUT = ROOT / "feature/habit-detail/src/main/res/drawable-nodpi/note_paper.webp"
PX = 3        # 1dp = 3px
MARGIN = 12   # 종이 둘레 그림자 자리(dp)
W, H = 340, 160  # 종이 크기(dp)
rng = np.random.default_rng(20261222)


def noise(shape, sigma):
    n = ndimage.gaussian_filter(rng.normal(size=shape), sigma, mode="wrap")
    return n / n.std()


def main():
    h, w = (H + MARGIN * 2) * PX, (W + MARGIN * 2) * PX
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    m = MARGIN * PX
    # 가장자리까지의 거리(안쪽이 +). 크고 느린 물결 + 잔 섬유 결만큼 들쭉날쭉하다
    r = 5 * PX
    qx = np.abs(xx - w / 2) - (w / 2 - m - r)
    qy = np.abs(yy - h / 2) - (h / 2 - m - r)
    dist = r - (np.hypot(np.maximum(qx, 0), np.maximum(qy, 0)) + np.minimum(np.maximum(qx, qy), 0))
    edge = dist + noise((h, w), 26) * 1.1 + noise((h, w), 5) * 0.7 + noise((h, w), 1.4) * 0.45 - 2
    alpha = np.clip(edge / 1.8 + 0.5, 0, 1)

    # 종이 바탕: 아주 옅은 구름 얼룩 + 고운 요철 (빛은 왼쪽 위)
    height = noise((h, w), 1.1) * 0.55 + noise((h, w), 2.6) * 0.8
    light = ndimage.sobel(height, axis=1) + ndimage.sobel(height, axis=0)
    tone = noise((h, w), 40) * 0.8 - light / light.std() * 1.15
    # 짧고 휜 면 섬유 몇 가닥
    fibers = np.zeros((h, w), np.float32)
    for _ in range(70):
        x, y, a = rng.uniform(0, w), rng.uniform(0, h), rng.uniform(0, 2 * np.pi)
        bend = rng.normal(0, 0.05)
        for _ in range(int(rng.uniform(14, 46))):
            x, y, a = x + np.cos(a), y + np.sin(a), a + bend
            fibers[int(y) % h, int(x) % w] = 1
    tone -= ndimage.gaussian_filter(fibers, 0.7) * 7
    # 가장자리는 얇아 빛이 비치고, 바로 안쪽은 살짝 눌려 어둡다
    tone += np.exp(-(edge / 3.0) ** 2) * 5 - np.exp(-((edge - 9) / 7) ** 2) * 2.2
    base = np.array([251, 247, 238], np.float32)
    rgb = np.clip(base + tone[..., None] * np.array([1, 1.02, 1.12]), 0, 255)

    # 그림자: 바로 밑의 좁은 것 + 넓고 옅은 것
    near = ndimage.gaussian_filter(np.roll(alpha, (3, 1), (0, 1)), 2.5) * 0.16
    far = ndimage.gaussian_filter(np.roll(alpha, (9, 2), (0, 1)), 9) * 0.15
    shadow = 1 - (1 - near) * (1 - far)
    ink = np.array([84, 64, 44], np.float32)
    a = alpha + shadow * (1 - alpha)
    out = (rgb * alpha[..., None] + ink * (shadow * (1 - alpha))[..., None]) / np.maximum(a, 1e-4)[..., None]
    im = Image.fromarray(np.dstack([out, a * 255]).round().astype(np.uint8), "RGBA")
    OUT.parent.mkdir(parents=True, exist_ok=True)
    im.save(OUT, quality=88, method=6)
    print(OUT, im.size, OUT.stat().st_size)


if __name__ == "__main__":
    main()
