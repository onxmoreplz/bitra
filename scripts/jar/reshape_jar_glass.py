#!/usr/bin/env python3
"""병 그림(jar_glass.webp)의 윤곽을 2026-12-16 시안의 병 모양으로 바꾼다.

시안 병: 살짝 벌어진 넓은 입구 → 입구 아래 잘록한 목(끈을 감는 자리) → 아래 2/3 높이에서 가장 넓은 둥근 몸통 → 넓고 둥근 바닥.
새로 그리지 않고 이전 사진 병(물방울형)의 유리 결(테·반사·두께)을 줄마다 가로로 늘이고 줄여 새 윤곽에 맞춘다.
가장자리 [EDGE]px 는 늘이지 않고 옮기기만 해서 유리 두께가 그대로다. 위 입구 테·아래 바닥 타원은 그 둘레의 비율로 함께 늘인다.
세로 위치(입구 38px, 안쪽 바닥 935px, 밑면 980px)는 이전과 같다.

원본은 git 의 이전 jar_glass.webp (물방울형). 실행: python3 scripts/jar/reshape_jar_glass.py <원본.webp>
결과를 만든 뒤 scripts/jar/split_jar_glass.py 를 다시 실행한다.
물리 병 모양 `JarShape.vase` 는 [PROFILE] 에서 유리 두께를 뺀 안쪽 반지름을 쓴다 (값을 바꾸면 함께 바꾼다).
"""
import sys

import numpy as np
from PIL import Image

OUT = "core/jarscene/src/main/res/drawable-nodpi/jar_glass.webp"
OLD_CENTER = 288.5
NEW_W, NEW_CENTER = 640, 320.0
RIM_Y, BOTTOM_Y = 38.0, 985.0
CAP_TOP, CAP_BOTTOM = 60, 960     # 이 사이는 윤곽을 따르고, 바깥(입구 테·바닥 타원)은 경계 줄의 배율을 쓴다
MAX_HALF = 292.0                  # 가장 넓은 곳의 바깥 반폭 (px)
EDGE = 40.0                       # 가장자리에서 이만큼은 늘이지 않는다
# (위에서부터 비율 t, 가장 넓은 폭 대비 바깥 반폭). 시안 병을 재어 옮긴 값
PROFILE = [(0.00, 0.80), (0.04, 0.78), (0.10, 0.745), (0.18, 0.775), (0.32, 0.875), (0.48, 0.958),
           (0.62, 1.00), (0.74, 0.995), (0.85, 0.955), (0.93, 0.87), (0.975, 0.77), (1.00, 0.70)]


def catmull(points, t):
    ks = [p[0] for p in points]
    vs = [p[1] for p in points]
    i = max(0, min(len(ks) - 2, int(np.searchsorted(ks, t, side="right")) - 1))
    p0, p1, p2, p3 = vs[max(i - 1, 0)], vs[i], vs[i + 1], vs[min(i + 2, len(vs) - 1)]
    u = (t - ks[i]) / (ks[i + 1] - ks[i])
    return 0.5 * (2 * p1 + (-p0 + p2) * u + (2 * p0 - 5 * p1 + 4 * p2 - p3) * u * u + (-p0 + 3 * p1 - 3 * p2 + p3) * u ** 3)


def new_half(y):
    t = np.clip((y - RIM_Y) / (BOTTOM_Y - RIM_Y), 0, 1)
    return MAX_HALF * catmull(PROFILE, t)


def main(src):
    old = np.array(Image.open(src).convert("RGBA")).astype(np.float32)
    h = old.shape[0]
    alpha = old[..., 3]
    old_half = np.zeros(h)
    for y in range(h):
        xs = np.where(alpha[y] > 40)[0]
        if len(xs):
            old_half[y] = max(OLD_CENTER - xs.min(), xs.max() - OLD_CENTER) + 0.5
    out = np.zeros((h, NEW_W, 4), np.float32)
    xs_new = np.arange(NEW_W, dtype=np.float32)
    scale_top = new_half(CAP_TOP) / old_half[CAP_TOP]
    scale_bottom = new_half(CAP_BOTTOM) / old_half[CAP_BOTTOM]
    for y in range(h):
        wo = old_half[y]
        if wo <= 0:
            continue
        if y < CAP_TOP:
            wn = wo * scale_top
        elif y > CAP_BOTTOM:
            wn = wo * scale_bottom
        else:
            wn = new_half(y)
        d_new = np.abs(xs_new - NEW_CENTER)
        edge = min(EDGE, wo * 0.45, wn * 0.45)
        e = wn - d_new
        d_old = np.where(e < edge, wo - e, d_new * (wo - edge) / max(wn - edge, 1e-3))
        x_old = OLD_CENTER + np.sign(xs_new - NEW_CENTER) * d_old
        # 선형 보간으로 한 줄을 다시 뽑는다 (미리 곱한 값으로 섞어 가장자리가 번지지 않게)
        row = old[y]
        pre = row.copy()
        pre[:, :3] *= row[:, 3:4] / 255.0
        x0 = np.clip(np.floor(x_old).astype(int), 0, old.shape[1] - 2)
        fx = np.clip(x_old - x0, 0, 1)[:, None]
        sample = pre[x0] * (1 - fx) + pre[x0 + 1] * fx
        valid = (x_old >= 0) & (x_old <= old.shape[1] - 1) & (d_new <= wn + 2)
        sample[~valid] = 0
        out[y] = sample
    a = out[..., 3:4]
    out[..., :3] = np.where(a > 0, out[..., :3] / np.maximum(a / 255.0, 1e-4), 0)
    img = Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGBA")
    img.save(OUT, lossless=True, method=6)
    print("saved", OUT, img.size)


if __name__ == "__main__":
    main(sys.argv[1])
