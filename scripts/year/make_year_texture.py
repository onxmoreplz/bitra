"""한 해 보기 판의 밝은 물푸레(애시) 나무 그림을 만든다 (2026-12-11, 시안 "연 보기").

세로 결의 아주 밝고 차분한 판이다. 월 보기 판(오크)과 같은 방식으로 만들되 대비를 낮췄다.
결과는 feature/habit-detail/src/main/res/drawable-nodpi/year_ash_board.webp (700x1484, 판 비율 350:742).
실행: python3 scripts/year/make_year_texture.py
"""
import importlib.util
import os

import numpy as np

HERE = os.path.dirname(__file__)
spec = importlib.util.spec_from_file_location("month_textures", os.path.join(HERE, "..", "month", "make_month_textures.py"))
month = importlib.util.module_from_spec(spec)
spec.loader.exec_module(month)

ASH_BASE = np.array([243.0, 233.0, 214.0])
ASH_DARK = np.array([212.0, 194.0, 163.0])


def wavy_ash(width, height, seed):
    """결 방향(축 1)으로 흐르는 물결 무늬 물푸레: 시안 사진처럼 가는 결이 크게 굽이친다.
    width 가 결 방향 길이다. 큰 굽이(warp) 위에 가는 결선을 얹고, 곳곳에 짧은 갈색 줄을 넣는다."""
    rng = np.random.default_rng(seed)
    shape = (height, width)
    xx = np.linspace(0, 1, height)[:, None] * np.ones((1, width))  # 결에 수직인 좌표
    big = month.smooth_noise(shape, sigma_long=width / 5, sigma_cross=height / 5, rng=rng)
    mid = month.smooth_noise(shape, sigma_long=width / 16, sigma_cross=height / 20, rng=rng)
    phase = xx * 34 + big * 3.4 + mid * 0.9
    line = np.abs(np.sin(phase * np.pi)) ** 5  # 가는 결선 (0 근처가 선)
    fiber = month.smooth_noise(shape, sigma_long=width / 3, sigma_cross=0.8, rng=rng)
    cloud = month.smooth_noise(shape, sigma_long=width / 3, sigma_cross=height / 10, rng=rng)
    streak = month.smooth_noise(shape, sigma_long=70, sigma_cross=1.2, rng=rng)
    tone = (
        0.34 * (1 - line)
        + 0.16 * np.clip(fiber * 0.5 + 0.5, 0, 1)
        + 0.30 * np.clip(cloud * 0.5 + 0.5, 0, 1)
        + 0.20 * np.clip(streak * 0.5 + 0.5, 0, 1)
    )
    tone = np.clip(tone, 0, 1)[..., None]
    img = ASH_BASE * (1 - tone) + ASH_DARK * tone
    return np.clip(img, 0, 255).astype(np.uint8)


def main():
    month.save(wavy_ash(1484, 700, seed=113), "year_ash_board.webp", rotate=True)


if __name__ == "__main__":
    main()
