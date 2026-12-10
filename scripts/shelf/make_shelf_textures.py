"""선반 판자·기둥의 오크 나무결 그림을 만든다 (2026-12-10).

기존 그림은 277px 짜리를 3배 넘게 늘려 쓰느라 결이 뭉개져 보였다. 결 방향(길이)으로 긴 잡음과 나이테 물결로
1200px 이상의 가로 판자·세로 기둥을 직접 만든다. 결과는 core/designsystem/src/main/res/drawable-nodpi/ 에 쓴다.
실행: python3 scripts/shelf/make_shelf_textures.py
"""
import os

import numpy as np
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), "..", "..", "core", "designsystem", "src", "main", "res", "drawable-nodpi")
BASE = np.array([221.0, 188.0, 148.0])  # 밝은 오크 (기둥)
DARK = np.array([178.0, 138.0, 96.0])
# 2026-12-10 시안: 선반 판자는 더 밝고 결이 가는 애쉬·오크. 윗면은 옅고, 앞면은 조금 짙고 결이 또렷하다
TOP_BASE = np.array([232.0, 209.0, 175.0])
TOP_DARK = np.array([208.0, 180.0, 142.0])
FRONT_BASE = np.array([222.0, 193.0, 154.0])
FRONT_DARK = np.array([190.0, 156.0, 114.0])


def smooth_noise(shape, sigma_long, sigma_cross, rng):
    """결 방향(축 1)으로 길게 늘인 부드러운 잡음. 주파수 영역에서 가우시안으로 거른다."""
    h, w = shape
    noise = rng.standard_normal((h, w))
    fy = np.fft.fftfreq(h)[:, None]
    fx = np.fft.fftfreq(w)[None, :]
    gauss = np.exp(-2 * (np.pi ** 2) * ((fy * sigma_cross) ** 2 + (fx * sigma_long) ** 2))
    out = np.fft.ifft2(np.fft.fft2(noise) * gauss).real
    return (out - out.mean()) / (out.std() + 1e-9)


def wood(width, height, seed, rings=5.0, base=BASE, dark=DARK, contrast=0.55):
    """가로 결 오크 (width 가 결 방향)."""
    rng = np.random.default_rng(seed)
    shape = (height, width)
    yy = np.linspace(0, 1, height)[:, None] * np.ones((1, width))
    warp = smooth_noise(shape, sigma_long=width / 6, sigma_cross=height / 3, rng=rng)
    ring = np.sin((yy * rings + warp * 0.35) * 2 * np.pi)
    ring = (ring + 1) / 2
    fiber = smooth_noise(shape, sigma_long=width / 2.5, sigma_cross=0.8, rng=rng)
    pore = smooth_noise(shape, sigma_long=14, sigma_cross=0.6, rng=rng)
    tone = 0.45 * ring + 0.30 * np.clip(fiber * 0.5 + 0.5, 0, 1) + 0.25 * np.clip(pore * 0.5 + 0.5, 0, 1)
    tone = np.clip(tone, 0, 1)[..., None]
    img = base * (1 - tone * contrast) + dark * (tone * contrast)
    return np.clip(img, 0, 255).astype(np.uint8)


def save(array, name, rotate=False):
    image = Image.fromarray(array)
    if rotate:
        image = image.transpose(Image.Transpose.ROTATE_90)
    image.save(os.path.join(OUT, name), "WEBP", quality=90, method=6)


def main():
    save(wood(1400, 56, seed=11, rings=1.6, base=TOP_BASE, dark=TOP_DARK, contrast=0.9), "oak_shelf_top.webp")  # 윗면: 가로 결
    save(wood(1400, 96, seed=23, rings=2.4, base=FRONT_BASE, dark=FRONT_DARK, contrast=0.9), "oak_shelf_front.webp")  # 앞면: 가로 결
    save(wood(1400, 96, seed=37, rings=3.0), "oak_shelf_post.webp", rotate=True)  # 기둥: 세로 결 (96 x 1400)


if __name__ == "__main__":
    main()
