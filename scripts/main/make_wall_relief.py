"""메인 화면 벽의 몰딩과 그림자를 만든다 (2026-12-30 시안). 벽색은 넣지 않고 명암만 담아, 어느 시간대의 벽 위에나 얹는다.

  wall_molding.webp        허리 몰딩(마루에서 134dp 위)부터 걸레받이까지의 세로 띠. 가로로 한결같아 8px 만 두고 늘인다
  wall_panel.webp          그 사이에 되풀이해 놓는 액자 몰딩 84×66dp
  shelf_cast.webp          볕이 만든 선반 그림자. 판자 폭 363dp, 양옆 여백 60dp
  hourglass_cast.webp      모래시계 그림자

몰딩은 단면의 높이를 정하고 왼쪽 앞 위에서 드는 빛으로 밝기를 셈한다. 사진이나 AI 그림은 쓰지 않는다.
사용: python3 scripts/main/make_wall_relief.py   (저장소 루트에서)
"""
import os

import cv2
import numpy as np

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
CORE = os.path.join(ROOT, "core/designsystem/src/main/res/drawable-nodpi")
LIST = os.path.join(ROOT, "feature/habit-list/src/main/res/drawable-nodpi")
S = 4                                         # 1dp = 4px
SHADE = np.array([44, 56, 72], np.float32)    # 그늘색 (BGR): 따뜻한 갈색
SUN = np.array([-0.52, -0.62, 0.59])          # 빛이 오는 쪽 (x 오른쪽, y 아래, z 앞)


def save(folder, name, bgra, quality=92):
    path = os.path.join(folder, name)
    cv2.imwrite(path, np.clip(bgra + 0.5, 0, 255).astype(np.uint8), [cv2.IMWRITE_WEBP_QUALITY, quality])
    print(name, bgra.shape[1], "x", bgra.shape[0], os.path.getsize(path) // 1024, "KB")


def tone(level, soft=0.52):
    """1 이 벽과 같은 밝기. 어두우면 갈색 그늘, 밝으면 흰빛으로 옮긴다. soft 는 벽보다 튀지 않게 누르는 정도."""
    level = 1 + (level - 1) * soft
    out = np.zeros(level.shape + (4,), np.float32)
    dark = level < 1
    out[..., :3] = np.where(dark[..., None], SHADE, 255)
    out[..., 3] = np.where(dark, (1 - level) * 1.15, (level - 1) * 1.6) * 255
    return np.clip(out, 0, 255)


def lit(height, relief=1.0):
    """높이 지도(px)를 비춘다: 면의 기울기로 받는 빛 + 튀어나온 곳이 오른쪽 아래에 드리우는 그늘 + 파인 곳의 어둠."""
    gy, gx = np.gradient(height * relief)
    n = np.stack([-gx, -gy, np.ones_like(gx)], -1)
    n /= np.linalg.norm(n, axis=-1, keepdims=True)
    level = 0.42 + 0.58 * np.clip(n @ (SUN / np.linalg.norm(SUN)), 0, 1) / (SUN[2] / np.linalg.norm(SUN))
    h, w = height.shape
    cast = np.zeros_like(height)
    for k in range(1, 26):       # 빛 쪽으로 거슬러 올라가며 가리는 것이 있는지 본다
        dx, dy = int(round(k * 0.64)), int(round(k * 0.77))
        up = np.pad(height, ((dy, 0), (dx, 0)), mode="edge")[:h, :w]
        cast = np.maximum(cast, np.clip((up - height) - k * 0.62, 0, 3) / 3)
    level *= 1 - 0.30 * cv2.GaussianBlur(cast.astype(np.float32), (0, 0), 2.2)
    pit = cv2.GaussianBlur(height.astype(np.float32), (0, 0), 7) - height
    return level * (1 - 0.022 * np.clip(pit, 0, 8))


def ogee(t):
    """0→1 로 오르는 S 자 곡면."""
    return 0.5 - 0.5 * np.cos(np.pi * np.clip(t, 0, 1))


def frame(d):
    """액자 몰딩의 단면: 바깥 가장자리에서 안쪽으로 d dp 들어온 자리의 높이(px)."""
    up = 7.0 * ogee(d / 1.6) + 3.0 * ogee((d - 2.4) / 1.0)
    return (up - 6.0 * ogee((d - 4.0) / 1.8) - 4.0 * ogee((d - 6.2) / 1.0)) * (d > 0)


def panel():
    pad, w, h = 8, 84, 66
    y, x = (np.mgrid[0:(h + pad * 2) * S, 0:(w + pad * 2) * S] + 0.5) / S - pad
    d = np.minimum(np.minimum(x, w - x), np.minimum(y, h - y))
    level = lit(cv2.GaussianBlur(frame(d).astype(np.float32), (0, 0), 1.3))
    save(LIST, "wall_panel.webp", tone(level), 94)


def molding():
    top, pad = 134, 10
    y = (np.arange((top + pad) * S) + 0.5) / S - pad      # 허리 몰딩 위 끝에서 아래로 (dp)
    up = top - y                                          # 마루에서의 높이
    rail = 9 * ogee(y / 1.4) + 5 * ogee((y - 2.6) / 1.2) - 6 * ogee((y - 5.2) / 1.6) - 8 * ogee((y - 9.0) / 1.6)
    base = 6 * ogee((35 - up) / 1.6) + 5 * ogee((31.5 - up) / 3.0) - 3 * ogee((27.5 - up) / 0.9) + 6 * ogee((25.5 - up) / 1.2)
    height = np.repeat((rail * (y > 0) + base).astype(np.float32)[:, None], 64, 1)
    level = lit(cv2.GaussianBlur(height, (0, 0), 1.3))[:, 28:36]
    level = level * (1 + 0.035 * ((up < 34) | ((y > 0) & (y < 10))))[:, None]             # 칠한 나무는 회벽보다 조금 밝다
    level = level * (1 - 0.60 * np.exp(-np.maximum(up, 0) / 1.6))[:, None]                # 마루와 닿는 틈
    level = level * (1 - 0.05 * np.clip(1 - up / 60, 0, 1))[:, None]
    save(LIST, "wall_molding.webp", tone(level), 101)


def shelf_cast():
    """왼쪽 위의 해가 판자를 벽에 눌러 찍은 그늘: 판자를 빛 방향으로 밀며 쌓는다. 멀어질수록 옅고 흐리다."""
    s, pad, width, below = 2, 60, 363, 76
    h, w = (20 + below) * s, (width + pad * 2) * s
    out = np.zeros((h, w), np.float32)
    n = 26
    for k in range(n):
        t = k / (n - 1)
        one = np.zeros((h, w), np.float32)
        x0, y0 = pad + 4 + 17 * t, 14 + 19 * t
        cv2.rectangle(one, (int(x0 * s), int(y0 * s)), (int((x0 + width - 4) * s), int((y0 + 5) * s)), 1.0, -1)
        out = np.maximum(out, cv2.GaussianBlur(one, (0, 0), (1.6 + 3.2 * t) * s) * (1 - 0.62 * t))
    fade = np.clip((h - 1 - np.mgrid[0:h, 0:w][0]) / (14 * s), 0, 1)
    img = np.zeros((h, w, 4), np.float32)
    img[..., :3], img[..., 3] = SHADE, np.clip(out * fade * 0.42, 0, 1) * 255
    save(CORE, "shelf_cast.webp", img, 88)


def hourglass_cast():
    a = cv2.imread(os.path.join(CORE, "hourglass_empty.webp"), cv2.IMREAD_UNCHANGED)[..., 3]
    fill = np.zeros_like(a)
    for y, row in enumerate(a > 26):          # 유리는 속이 비쳐 보이므로 줄마다 양 끝 사이를 채운다
        xs = np.where(row)[0]
        if len(xs) > 4:
            fill[y, xs[0]:xs[-1] + 1] = 1
    fill = cv2.medianBlur(fill, 9)
    small = cv2.resize(fill.astype(np.float32), (144, 180), interpolation=cv2.INTER_AREA)
    rim = cv2.morphologyEx((small > 0.5).astype(np.uint8), cv2.MORPH_GRADIENT, np.ones((5, 5), np.uint8)).astype(np.float32)
    body = small * 0.55 + rim * 0.40
    body[100:] = np.maximum(body[100:], small[100:] * 0.80)      # 모래가 찬 아래 칸은 빛이 새지 않는다
    img = np.zeros((180, 144, 4), np.float32)
    img[..., :3], img[..., 3] = SHADE, np.clip(cv2.GaussianBlur(body, (0, 0), 3.4), 0, 1) * 255
    save(CORE, "hourglass_cast.webp", img, 90)


if __name__ == "__main__":
    panel()
    molding()
    shelf_cast()
    hourglass_cast()
