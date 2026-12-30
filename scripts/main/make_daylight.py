"""메인 화면 벽에 드는 빛의 모양을 시간대마다 만든다 (2026-12-26). 색은 넣지 않고 투명도만 담는다: 앱이 시간대의 색을 입힌다.
투명도 0 이 가장 그늘진 벽(RoomLook.wall), 1 이 해가 바로 닿은 벽(RoomLook.lit)이다. 흙손 자국이 남은 회벽의 결도 여기에 옅게 들어 있다 (2026-12-30 시안).

  wall_light_morning.webp   왼쪽 위 창에서 비스듬히 쏟아지는 햇살, 창살과 잎 그늘
  wall_light_noon.webp      높이 뜬 해가 고르게 밝힌 벽
  wall_light_evening.webp   낮게 가로로 깔리는 빛
  wall_light_dusk.webp      해가 넘어간 뒤 벽 아래쪽에만 남은 밝기
  wall_light_night.webp     희미한 달빛

사용: python3 scripts/main/make_daylight.py   (저장소 루트에서)
"""
import os

import cv2
import numpy as np
from PIL import Image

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


def step(d, soft):
    """경계에서의 거리 d 를 0→1 로 부드럽게."""
    return 1 / (1 + np.exp(-np.clip(d / soft, -40, 40)))


def noise(cx, cy, seed):
    g = np.random.default_rng(seed).normal(0, 1, (int(H / cy) + 3, int(W / cx) + 3)).astype(np.float32)
    return cv2.resize(g, (W, H), interpolation=cv2.INTER_CUBIC)


def plaster():
    """흙손으로 민 회벽: 넓은 얼룩, 비스듬한 흙손 자국, 고운 알갱이."""
    stroke = cv2.warpAffine(noise(46, 5, 3), cv2.getRotationMatrix2D((W / 2, H / 2), 24, 1.5), (W, H), borderMode=cv2.BORDER_REFLECT)
    return 0.018 * noise(90, 70, 1) + 0.010 * noise(24, 18, 2) + 0.011 * stroke + 0.013 * noise(1.4, 1.4, 4)


def leaves(seed, count, area, size, angle, blur):
    """창밖 나무의 잎 그늘: 길쭉한 잎을 흩뿌려 크게 흐린다."""
    r = np.random.default_rng(seed)
    out = np.zeros((H, W), np.float32)
    x0, y0, x1, y1 = area
    for _ in range(count):
        c = (int(r.uniform(x0, x1)), int(r.uniform(y0, y1)))
        k = r.uniform(0.6, 1.3)
        cv2.ellipse(out, c, (int(size * k), max(1, int(size * k * 0.24))), angle + r.normal(0, 26), 0, 360, 1.0, -1, cv2.LINE_AA)
    return np.clip(cv2.GaussianBlur(out, (0, 0), blur), 0, 1)


def morning():
    """창틀 모양의 볕: 위 모서리는 비스듬히 잘리고, 창살 하나가 가로지르며, 오른쪽 아래로 갈수록 스러진다."""
    edge = Y - (0.80 * (X - 66) + 18)                       # 볕의 위 모서리에서 아래로 떨어진 거리
    far = np.clip((X - 60) / W, 0, 1)
    sun = step(edge, 3.5 + 9 * far) * step(X - 33, 3.0)     # 왼쪽 끝은 창틀이 가린다
    for at, half, dark in ((118, 9, 0.62), (372, 10, 0.50)):      # 창살. 멀수록 흐리다
        d = edge - at - 0.10 * X
        sun *= 1 - dark * step(half - np.abs(d), 3 + 8 * far)
    sun *= 1 - 0.55 * step(X - 372 + 0.10 * (Y - 300), 22)        # 오른쪽 끝의 그늘
    sun *= 1 - 0.20 * np.clip((Y - 250) / 400, 0, 1)
    sun *= 1 - 0.50 * leaves(7, 34, (190, 190, 420, 420), 17, 38, 4.5)
    sun *= 1 - 0.42 * leaves(9, 30, (40, 330, 260, 560), 19, 52, 5.5)
    ambient = 0.13 + 0.32 * np.clip(1 - X / 260, 0, 1) * np.clip(Y / 260, 0.35, 1) + 0.10 * np.clip((Y - 330) / 300, 0, 1)
    return ambient + (0.97 - ambient) * sun + plaster()


def noon():
    """그늘 없이 고르게 밝다. 위 모서리만 조금 가라앉는다."""
    light = 0.90 - 0.34 * np.exp(-Y / 70) - 0.20 * np.clip((X - 300) / 200, 0, 1) - 0.12 * np.clip((Y - 380) / 400, 0, 1)
    return light * (1 - 0.10 * leaves(5, 40, (120, 60, 420, 420), 22, 40, 11)) + plaster()


def evening():
    """낮게 깔려 길게 뻗는 볕."""
    edge = Y - (0.30 * (X - 40) + 150)
    far = np.clip(X / W, 0, 1)
    sun = step(edge, 5 + 10 * far) * step(330 - edge + 20 * far, 10 + 14 * far) * step(X - 22, 4)
    for at, half in ((112, 8), (228, 8)):
        sun *= 1 - 0.60 * step(half - np.abs(edge - at - 0.04 * X), 3.5 + 7 * far)
    sun *= 1 - 0.45 * leaves(12, 40, (170, 180, 420, 480), 18, 20, 5)
    sun *= 1 - 0.30 * far
    ambient = 0.10 + 0.22 * np.clip(1 - X / 300, 0, 1)
    return ambient + (0.95 - ambient) * sun + plaster()


def dusk():
    light = np.exp(-((Y - FLOOR + 40) / 210) ** 2) * (0.75 + 0.25 * np.clip(1 - X / W, 0, 1))
    return light * (1 - 0.35 * np.clip(branch(W * 0.72, 260, 360, 250, 4) * 1.1, 0, 1)) + 0.05 + plaster()


def night():
    light = np.clip(beam(115, 100, -0.42, 16) + beam(237, 100, -0.42, 18), 0, 1) * np.clip(1.15 - Y / 520, 0, 1) * 0.75
    return light * (1 - 0.5 * np.clip(branch(W * 0.36, 170, 290, 190, 4) * 1.4, 0, 1)) + 0.05 + plaster()


if __name__ == "__main__":
    for part in (morning, noon, evening, dusk, night):
        alpha = np.clip(part() * 255 + 0.5, 0, 255).astype(np.uint8)
        path = os.path.join(OUT, f"wall_light_{part.__name__}.webp")
        Image.fromarray(np.dstack([np.full((H, W, 3), 255, np.uint8), alpha])).save(path, quality=88, alpha_quality=88, method=6)
        print(os.path.basename(path), os.path.getsize(path) // 1024, "KB")
