"""메인 화면 벽에 드는 빛의 모양을 시간대마다 만든다 (2026-12-26). 색은 넣지 않고 투명도만 담는다: 앱이 시간대의 색을 입힌다.

  wall_light_morning.webp   왼쪽에서 비스듬히 드는 햇살과 흐린 나뭇가지
  wall_light_evening.webp   낮게 가로로 깔리는 빛
  wall_light_dusk.webp      해가 넘어간 뒤 벽 아래쪽에만 남은 밝기
  wall_light_night.webp     희미한 달빛

점심은 그늘이 없어 그림이 필요 없다.
사용: python3 scripts/main/make_daylight.py   (저장소 루트에서)
"""
import os

import cv2
import numpy as np

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
OUT = os.path.join(ROOT, "core/designsystem/src/main/res/drawable-nodpi")
W, H = 412, 892                   # 폰 화면 한 장 (dp = px)
Y, X = np.mgrid[0:H, 0:W].astype(np.float32)
FLOOR = 547                       # 걸레받이 아래 끝이 오는 높이


def beam(start, width, slope, soft):
    """오른쪽 아래로 기운 빛 한 줄기."""
    t = X - start - Y * slope
    return 1 / (1 + np.exp(-t / soft)) / (1 + np.exp((t - width) / soft))


def branch(cx, cy, scale, angle, blur):
    """창밖 나뭇가지의 흐린 그림자: 올리브 그림의 윤곽만 빌린다."""
    leaf = cv2.imread(os.path.join(OUT, "olive_stage_12.webp"), cv2.IMREAD_UNCHANGED)[..., 3].astype(np.float32) / 255
    leaf = leaf[:int(leaf.shape[0] * 0.62)]
    m = cv2.getRotationMatrix2D((leaf.shape[1] / 2, leaf.shape[0] / 2), angle, scale / leaf.shape[1])
    m[0, 2] += cx - leaf.shape[1] / 2
    m[1, 2] += cy - leaf.shape[0] / 2
    return cv2.GaussianBlur(cv2.warpAffine(leaf, m, (W, H), flags=cv2.INTER_AREA), (0, 0), blur)


def morning():
    u = 0.764
    light = np.clip(beam(-60 * u, 250 * u, 0.55, 7) + beam(215 * u, 150 * u, 0.55, 9) * 0.95 + beam(392 * u, 210 * u, 0.55, 12) * 0.8, 0, 1)
    light *= 1 - 0.45 * np.clip(Y / 600, 0, 1)
    return light * (1 - 0.55 * np.clip(branch(W * 0.62, 150, 312, 205, 4) * 1.5, 0, 1))


def evening():
    t = Y - 330 + 0.16 * (X - W / 2)
    light = 1 / (1 + np.exp(-(t + 235) / 26)) / (1 + np.exp((t - 150) / 34))
    light *= 0.55 + 0.45 * np.clip(1 - X / W * 0.8, 0, 1)
    return light * (1 - 0.62 * np.clip(branch(W * 0.70, 235, 376, 250, 4) * 0.8, 0, 1))


def dusk():
    light = np.exp(-((Y - FLOOR + 40) / 210) ** 2) * (0.75 + 0.25 * np.clip(1 - X / W, 0, 1))
    return light * (1 - 0.35 * np.clip(branch(W * 0.72, 260, 360, 250, 4) * 1.1, 0, 1))


def night():
    light = np.clip(beam(115, 100, -0.42, 16) + beam(237, 100, -0.42, 18), 0, 1) * np.clip(1.15 - Y / 520, 0, 1) * 0.75
    return light * (1 - 0.5 * np.clip(branch(W * 0.36, 170, 290, 190, 4) * 1.4, 0, 1))


if __name__ == "__main__":
    for part in (morning, evening, dusk, night):
        alpha = np.clip(part() * 255 + 0.5, 0, 255).astype(np.uint8)
        path = os.path.join(OUT, f"wall_light_{part.__name__}.webp")
        cv2.imwrite(path, np.dstack([np.full((H, W, 3), 255, np.uint8), alpha]), [cv2.IMWRITE_WEBP_QUALITY, 88])
        print(os.path.basename(path), os.path.getsize(path) // 1024, "KB")
