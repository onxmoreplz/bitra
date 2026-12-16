#!/usr/bin/env python3
"""병 그림(jar_glass.webp)의 윤곽을 2026-12-16 시안 "The Habit Jar"(우유병형: 벌어진 얇은 입구, 짧은 목, 둥근 어깨, 곧은 원통 몸통) 모양으로 바꾼다.

시안 병: 살짝 벌어진 넓은 입구 → 입구 아래 잘록한 목(끈을 감는 자리) → 아래 2/3 높이에서 가장 넓은 둥근 몸통 → 넓고 둥근 바닥.
새로 그리지 않고 이전 사진 병(물방울형)의 유리 결(테·반사·두께)을 줄마다 가로로 늘이고 줄여 새 윤곽에 맞춘다.
가장자리 [EDGE]px 는 늘이지 않고 옮기기만 해서 유리 두께가 그대로다. 위 입구 테·아래 바닥 타원은 그 둘레의 비율로 함께 늘인다.
세로 위치(입구 38px, 안쪽 바닥 935px, 밑면 980px)는 이전과 같다.

원본은 git 의 이전 jar_glass.webp (물방울형). 실행: python3 scripts/jar/reshape_jar_glass.py <원본.webp>
결과를 만든 뒤 scripts/jar/split_jar_glass.py 를 다시 실행한다.
물리 병 모양 `JarShape.vase` 는 [PROFILE] 에서 유리 두께를 뺀 안쪽 반지름을 쓴다 (값을 바꾸면 함께 바꾼다).
"""
import math
import sys

import numpy as np
from PIL import Image

OUT = "core/jarscene/src/main/res/drawable-nodpi/jar_glass.webp"
OLD_CENTER = 288.5
NEW_W, NEW_CENTER = 640, 320.0
RIM_Y, BOTTOM_Y = 38.0, 985.0
CAP_TOP, CAP_BOTTOM = 60, 960     # 이 사이는 윤곽을 따르고, 바깥(입구 테·바닥 타원)은 경계 줄의 배율을 쓴다
MAX_HALF = 252.0                  # 가장 넓은 곳의 바깥 반폭 (px)
EDGE = 40.0                       # 가장자리에서 이만큼은 늘이지 않는다
# (위에서부터 비율 t, 가장 넓은 폭 대비 바깥 반폭). 시안 병을 재어 옮긴 값
PROFILE = [(0.00, 0.80), (0.025, 0.78), (0.07, 0.68), (0.12, 0.64), (0.17, 0.665), (0.24, 0.80),
           (0.31, 0.93), (0.38, 0.985), (0.46, 1.00), (0.60, 1.00), (0.75, 1.00), (0.88, 1.00),
           (0.95, 0.995), (0.985, 0.97), (1.00, 0.93)]
# 입구 (2026-12-16 2차, 시안의 벌어진 목): 테 타원 가운데 높이와 납작함, 목이 가장 잘록한 높이
RIM_CY = 68.0
RIM_FLAT = 0.13        # 세로 반지름 / 가로 반지름
NECK_Y = 162.0
FLOOR_IN = 905.0       # 두꺼운 바닥 유리 위 안쪽 바닥 (JarCanvas.IMG_FLOOR_Y 와 같게)
COLLAR_SOURCE = 250    # 목·벌어진 입구의 유리 결은 이전 그림의 몸통 윗부분 한 줄을 늘여 쓴다
BLEND = 24             # 목 아래에서 이 높이에 걸쳐 원래 몸통 줄로 넘어간다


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
    import cairo
    old = np.array(Image.open(src).convert("RGBA")).astype(np.float32)
    h = old.shape[0]
    alpha = old[..., 3]
    old_half = np.zeros(h)
    for y in range(h):
        xs = np.where(alpha[y] > 40)[0]
        if len(xs):
            old_half[y] = max(OLD_CENTER - xs.min(), xs.max() - OLD_CENTER) + 0.5
    # 줄마다 정수로 잰 윤곽은 계단이 져서, 몸통 구간은 위아래로 고르게 편다
    body = old_half.copy()
    k = np.ones(15) / 15
    smooth = np.convolve(np.pad(body, 7, mode="edge"), k, mode="valid")
    old_half = np.where((np.arange(h) > CAP_TOP) & (np.arange(h) < CAP_BOTTOM), smooth, old_half)
    pre_old = old.copy()
    pre_old[..., :3] *= old[..., 3:4] / 255.0
    xs_new = np.arange(NEW_W, dtype=np.float32)
    d_new = np.abs(xs_new - NEW_CENTER)

    def warp_row(src_y, wn):
        """이전 그림의 src_y 줄을 바깥 반폭 wn 으로 늘이고 줄인다 (가장자리 EDGE px 는 옮기기만)."""
        wo = old_half[src_y]
        edge = min(EDGE, wo * 0.45, wn * 0.45)
        e = wn - d_new
        d_old = np.where(e < edge, wo - e, d_new * (wo - edge) / max(wn - edge, 1e-3))
        x_old = OLD_CENTER + np.sign(xs_new - NEW_CENTER) * d_old
        x0 = np.clip(np.floor(x_old).astype(int), 0, old.shape[1] - 2)
        fx = np.clip(x_old - x0, 0, 1)[:, None]
        row = pre_old[src_y]
        sample = row[x0] * (1 - fx) + row[x0 + 1] * fx
        sample[(x_old < 0) | (x_old > old.shape[1] - 1) | (d_new > wn + 2)] = 0
        return sample

    out = np.zeros((h, NEW_W, 4), np.float32)
    scale_bottom = new_half(CAP_BOTTOM) / old_half[CAP_BOTTOM]
    for y in range(int(RIM_CY), h):
        if old_half[y] <= 0 and y > CAP_BOTTOM:
            continue
        if y > CAP_BOTTOM:
            out[y] = warp_row(y, old_half[y] * scale_bottom)
            continue
        wn = new_half(y)
        collar = warp_row(COLLAR_SOURCE, wn)
        if y < NECK_Y:
            out[y] = collar
        else:
            body = warp_row(y, wn) if old_half[y] > 0 else collar
            k = np.clip((y - NECK_Y) / BLEND, 0, 1)
            out[y] = collar * (1 - k) + body * k

    # 입구 테: 위에서 비스듬히 본 타원. 뒤쪽 반은 가늘게, 앞쪽 반은 둥글게 말린 두꺼운 테 (시안)
    rx = new_half(RIM_CY)
    ry = rx * RIM_FLAT
    surf = cairo.ImageSurface(cairo.FORMAT_ARGB32, NEW_W, h)
    c = cairo.Context(surf)

    def arc(rx_, ry_, a0, a1, width, rgba, dy=0.0):
        c.save()
        c.translate(NEW_CENTER, RIM_CY + dy)
        c.scale(1, ry_ / rx_)
        c.new_path()
        c.arc(0, 0, rx_, a0, a1)
        c.restore()
        c.set_line_width(width)
        c.set_line_cap(cairo.LINE_CAP_ROUND)
        c.set_source_rgba(*rgba)
        c.stroke()

    top, bottom = math.pi, 2 * math.pi   # cairo 각도: 위쪽 반이 π..2π
    # 뒤쪽 테: 바깥 어두운 선, 그 안쪽 밝은 띠, 안쪽 가는 선
    arc(rx - 1.5, ry, top, bottom, 3.0, (0.58, 0.59, 0.59, 0.85))
    arc(rx - 6, ry - 1.2, top, bottom, 6.0, (0.85, 0.86, 0.86, 0.55))
    arc(rx - 10.5, ry - 2.4, top, bottom, 2.0, (0.62, 0.63, 0.63, 0.55))
    # 앞쪽 테: 두껍게 말린 입술 (그림자 → 유리 몸 → 위쪽 반사 → 바깥 선)
    arc(rx - 8, ry - 0.8, 0, math.pi, 17.0, (0.76, 0.77, 0.77, 0.55), dy=3.5)
    arc(rx - 6.5, ry - 1.0, 0, math.pi, 12.0, (0.93, 0.94, 0.94, 0.80))
    arc(rx - 5, ry - 1.4, 0.15, math.pi - 0.15, 2.4, (1.0, 1.0, 1.0, 0.95), dy=-1.5)
    arc(rx - 1.2, ry, 0, math.pi, 3.2, (0.52, 0.53, 0.53, 0.9))
    arc(rx - 11, ry - 2.6, 0.05, math.pi - 0.05, 1.8, (0.55, 0.56, 0.56, 0.6), dy=1.0)
    # 묵직한 바닥 유리 (시안): 안쪽 바닥을 그림 y FLOOR_IN 까지 올리고, 그 아래 밑면까지를 두꺼운 유리 덩어리로 채운다
    fr = new_half(FLOOR_IN) - 14
    fry = fr * RIM_FLAT
    c.save(); c.translate(NEW_CENTER, FLOOR_IN); c.scale(1, fry / fr)
    c.arc(0, 0, fr, 0, 2 * math.pi); c.restore()
    c.set_source_rgba(0.80, 0.82, 0.82, 0.22); c.fill()
    c.save(); c.translate(NEW_CENTER, FLOOR_IN); c.scale(1, fry / fr)
    c.new_path(); c.arc(0, 0, fr, 0, math.pi); c.restore()
    c.set_line_width(3.0); c.set_source_rgba(0.55, 0.57, 0.57, 0.65); c.stroke()
    c.save(); c.translate(NEW_CENTER, FLOOR_IN - 2); c.scale(1, fry / fr)
    c.new_path(); c.arc(0, 0, fr - 4, 0.2, math.pi - 0.2); c.restore()
    c.set_line_width(2.0); c.set_source_rgba(1, 1, 1, 0.85); c.stroke()
    body_half = new_half(FLOOR_IN + 20) - 4
    c.rectangle(NEW_CENTER - body_half, FLOOR_IN, body_half * 2, 955 - FLOOR_IN)
    c.set_source_rgba(0.78, 0.80, 0.80, 0.16); c.fill()
    surf.flush()
    rim = np.frombuffer(surf.get_data(), np.uint8).reshape(h, NEW_W, 4).astype(np.float32)
    rim_pre = rim[..., [2, 1, 0, 3]]  # 미리 곱한 RGBA (0..255)
    # 테 위쪽 반(타원 가운데보다 위)은 몸통 줄이 없으니 테만, 아래는 몸통 위에 테를 얹는다
    ra = rim_pre[..., 3:4] / 255.0
    out = rim_pre + out * (1 - ra)
    a = out[..., 3:4]
    out[..., :3] = np.where(a > 0, out[..., :3] / np.maximum(a / 255.0, 1e-4), 0)
    img = Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGBA")
    img.save(OUT, lossless=True, method=6)
    print("saved", OUT, img.size)


if __name__ == "__main__":
    main(sys.argv[1])
