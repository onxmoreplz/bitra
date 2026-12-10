"""월 보기의 오크 판과 나무 칩 그림을 만든다 (2026-12-11, 시안 "월별 조회").

판은 세로 결 화이트 오크(큰 물결 + 가는 도관 자국), 칩은 같은 오크를 더 따뜻하게 한 작은 조각이다.
결과는 feature/habit-detail/src/main/res/drawable-nodpi/ 에 쓴다.
실행: python3 scripts/month/make_month_textures.py
"""
import os

import numpy as np
from PIL import Image

OUT = os.path.join(
    os.path.dirname(__file__), "..", "..", "feature", "habit-detail", "src", "main", "res", "drawable-nodpi"
)
# 시안 판 색: 밝은 곳 (211,179,142) ~ 어두운 곳 (135,97,59), 평균 (180,146,106)
BOARD_BASE = np.array([228.0, 201.0, 160.0])
BOARD_DARK = np.array([176.0, 138.0, 96.0])
CHIP_BASE = np.array([178.0, 128.0, 80.0])
CHIP_DARK = np.array([118.0, 76.0, 40.0])


def smooth_noise(shape, sigma_long, sigma_cross, rng):
    """결 방향(축 1)으로 길게 늘인 부드러운 잡음."""
    h, w = shape
    noise = rng.standard_normal((h, w))
    fy = np.fft.fftfreq(h)[:, None]
    fx = np.fft.fftfreq(w)[None, :]
    gauss = np.exp(-2 * (np.pi ** 2) * ((fy * sigma_cross) ** 2 + (fx * sigma_long) ** 2))
    out = np.fft.ifft2(np.fft.fft2(noise) * gauss).real
    return (out - out.mean()) / (out.std() + 1e-9)


def oak(width, height, seed, rings, base, dark, contrast):
    """가로 결 오크 (width 가 결 방향). 세로 결이 필요하면 돌려서 쓴다."""
    rng = np.random.default_rng(seed)
    shape = (height, width)
    yy = np.linspace(0, 1, height)[:, None] * np.ones((1, width))
    warp = smooth_noise(shape, sigma_long=width / 5, sigma_cross=height / 4, rng=rng)
    ring = (np.sin((yy * rings + warp * 0.45) * 2 * np.pi) + 1) / 2
    fiber = smooth_noise(shape, sigma_long=width / 3, sigma_cross=0.9, rng=rng)
    pore = smooth_noise(shape, sigma_long=18, sigma_cross=0.55, rng=rng)
    fleck = smooth_noise(shape, sigma_long=60, sigma_cross=1.4, rng=rng)  # 화이트 오크의 짧은 줄무늬
    streak = smooth_noise(shape, sigma_long=width / 2, sigma_cross=height / 40, rng=rng)  # 판을 가로지르는 긴 줄무늬
    tone = (
        0.32 * ring
        + 0.26 * np.clip(fiber * 0.5 + 0.5, 0, 1)
        + 0.10 * np.clip(pore * 0.5 + 0.5, 0, 1)
        + 0.10 * np.clip(fleck * 0.5 + 0.5, 0, 1)
        + 0.22 * np.clip(streak * 0.5 + 0.5, 0, 1)
    )
    tone = np.clip(tone, 0, 1)[..., None]
    img = base * (1 - tone * contrast) + dark * (tone * contrast)
    return np.clip(img, 0, 255).astype(np.uint8)


def save(array, name, rotate=False):
    image = Image.fromarray(array)
    if rotate:
        image = image.transpose(Image.Transpose.ROTATE_90)
    image.save(os.path.join(OUT, name), "WEBP", quality=88, method=6)


def main():
    # 판: 세로 결. 돌리기 전 크기가 (결 방향 길이 x 폭) 이므로 960 x 720 을 돌려 720 x 960 으로 쓴다
    save(oak(960, 720, seed=71, rings=9.0, base=BOARD_BASE, dark=BOARD_DARK, contrast=0.9), "month_oak_board.webp", rotate=True)
    # 칩: 둥글게 오려 쓰는 작은 조각 (결은 가로로 둬서 판과 어긋나 보이게 한다)
    save(oak(256, 256, seed=19, rings=6.0, base=CHIP_BASE, dark=CHIP_DARK, contrast=0.9), "month_oak_chip.webp")


if __name__ == "__main__":
    main()
