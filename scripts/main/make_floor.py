#!/usr/bin/env python3
"""메인 화면 맨 아래 바닥 그림 두 장을 만든다 (2026-12-17 시안 "보관함 + 러그", 같은 날 마루는 곧은 오크·러그는 무지로 바꿈).

  floor_oak.webp      이어 붙여 쓰는 곧은 가로 판 밝은 내추럴 오크 마루 한 칸: 480×320px (4px = 1dp, 120×80dp). 은은한 결, 줄마다 다른 이음새.
  floor_rug.webp      술 달린 무지 베이지 직물 러그: 양끝에 얇은 줄만 있고, 바닥에 닿는 그림자.
                      1320×420px (330×105dp). 위쪽이 아래보다 조금 좁은 원근.

사용: python3 scripts/main/make_floor.py [미리보기폴더]   (저장소 루트에서. cairocffi, numpy, opencv-python 필요)
"""
import os
import sys

import cairocffi as cairo
import cv2
import numpy as np

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
OUT = os.path.join(ROOT, "feature/habit-list/src/main/res/drawable-nodpi")

RNG = np.random.default_rng(2026)


def value_noise(shape, cell, seed):
    """cell px 마다 값이 바뀌는 부드러운 잡음 0~1 (가로·세로 이어 붙음)."""
    r = np.random.default_rng(seed)
    h, w = shape
    gh, gw = max(2, h // cell), max(2, w // cell)
    grid = r.random((gh, gw)).astype(np.float32)
    tiled = np.tile(grid, (3, 3))
    big = cv2.resize(tiled, (gw * 3 * cell, gh * 3 * cell), interpolation=cv2.INTER_CUBIC)
    oy, ox = gh * cell, gw * cell
    return np.clip(big[oy:oy + h, ox:ox + w], 0, 1)


def planks():
    """가로로 곧게 깔린 밝은 내추럴 오크 마루 한 칸 (480×320px = 120×80dp). 판자 8줄, 줄마다 이음새 위치가 다르다."""
    P, D, ROWS = 480, 40, 8
    Q = D * ROWS
    yy, xx = np.mgrid[0:Q, 0:P].astype(np.float32)
    row = (yy // D).astype(np.int32)
    t = (yy % D) / D
    r = np.random.default_rng(11)
    tone = (0.96 + 0.07 * r.random(ROWS)).astype(np.float32)
    joint = (r.random(ROWS) * P).astype(np.float32)            # 줄마다 판자 끝 이음새 위치
    # 이음새를 기준으로 좌우 판자의 톤을 달리한다 (가로로 이어 붙어도 끊기지 않게 한 주기 안에서 두 번 바뀜)
    side = (((xx - joint[row]) % P) < P * 0.5).astype(np.float32)
    base = np.array([228, 200, 160], np.float32)
    col = base[None, None, :] * (tone[row] * (0.985 + 0.03 * side))[..., None]
    streak = cv2.resize(value_noise((Q, P // 24), 2, 44), (P, Q), interpolation=cv2.INTER_CUBIC) - 0.5
    grain = 0.5 * (value_noise((Q, P), 4, 41) - 0.5) + 1.2 * streak
    long = cv2.resize(value_noise((Q // 8, P // 48), 2, 42), (P, Q), interpolation=cv2.INTER_CUBIC) - 0.5
    col *= (1.0 + 0.07 * grain + 0.07 * long)[..., None]
    # 이음선: 판자 사이 가는 홈 + 아래쪽 모따기 빛, 판자 끝 이음 홈
    gap = np.exp(-((np.minimum(t, 1 - t) * D) / 1.0) ** 2)
    col *= (1.0 - 0.15 * gap)[..., None]
    col += (np.exp(-(((t * D) - 2.5) / 1.4) ** 2) * 6.0)[..., None]
    dx = np.minimum(np.abs(((xx - joint[row]) + P / 2) % P - P / 2), 99)
    col *= (1.0 - 0.14 * np.exp(-(dx / 1.0) ** 2))[..., None]
    col *= (0.99 + 0.02 * value_noise((Q, P), 160, 43))[..., None]
    return np.clip(col, 0, 255).astype(np.uint8)


def rug():
    W, H = 1320, 420
    FR = 56                      # 술 길이(양끝)
    BW = W - FR * 2
    top_inset = 38               # 위쪽이 좁은 원근
    shadow_h = 26
    body_h = H - shadow_h - 6

    surf = cairo.ImageSurface(cairo.FORMAT_A8, W, H)
    c = cairo.Context(surf)
    c.move_to(FR + top_inset, 6)
    c.line_to(FR + BW - top_inset, 6)
    c.line_to(FR + BW, 6 + body_h)
    c.line_to(FR, 6 + body_h)
    c.close_path()
    c.set_source_rgba(0, 0, 0, 1)
    c.fill()
    surf.flush()
    mask = np.frombuffer(surf.get_data(), np.uint8).reshape(H, surf.get_stride())[:, :W].astype(np.float32) / 255.0

    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    u = (xx - FR) / BW
    # 바탕: 따뜻한 베이지 직물 (가는 이랑 + 아주 옅은 실 뭉치). 패턴 없이 양끝에 얇은 줄만 둔다
    beige = np.array([222, 208, 184], np.float32)
    col = np.tile(beige, (H, W, 1))
    rows = np.sin(yy / 4.0 * np.pi)
    knots = value_noise((H, W), 6, 21) - 0.5
    cols = value_noise((H, W), 2, 22) - 0.5
    col *= (1.0 + 0.020 * rows[..., None] + 0.07 * knots[..., None] + 0.04 * cols[..., None])
    stripe = np.array([196, 176, 148], np.float32)
    for center in (0.085, 0.915):
        for off, wd in ((0.0, 0.007), (0.026, 0.0035)):
            for sg in (-1, 1):
                line = np.abs(u - (center + sg * off * (1 if off else 0))) < wd
                col = np.where(line[..., None], stripe * (1.0 + 0.04 * knots[..., None]), col)
    # 가장자리 단: 두툼한 테
    edge = np.minimum(np.minimum(xx - FR, FR + BW - xx), 1e9)
    top_dist = yy - 6
    bot_dist = 6 + body_h - yy
    rim = np.minimum(np.minimum(top_dist, bot_dist), 1e9)
    col *= (1.0 - 0.12 * np.exp(-np.minimum(rim, 30) / 5.0))[..., None]
    # 위쪽(먼 쪽)은 조금 어둡고 아래(가까운 쪽)는 밝게
    v = np.clip((yy - 6) / body_h, 0, 1)
    col *= (0.93 + 0.09 * v)[..., None]
    col = np.clip(col, 0, 255)

    rgba = np.zeros((H, W, 4), np.float32)
    rgba[..., :3] = col
    rgba[..., 3] = mask * 255

    # 술: 러그 양 끝에서 바깥으로 흩어진 실 가닥
    fringe = np.zeros((H, W), np.float32)
    ftmp = cairo.ImageSurface(cairo.FORMAT_A8, W, H)
    fc = ftmp and cairo.Context(ftmp)
    fc.set_line_cap(cairo.LINE_CAP_ROUND)
    fc.set_source_rgba(0, 0, 0, 1)
    n = 46
    for side in (0, 1):
        for k in range(n):
            y0 = 6 + (k + 0.5) * body_h / n
            x_edge = FR + (BW if side else 0)
            # 원근: 위쪽 가장자리가 안으로 들어간다
            inset = top_inset * (1 - (y0 - 6) / body_h)
            x0 = x_edge + (-inset if side else inset)
            length = FR * (0.75 + 0.5 * RNG.random())
            bend = (RNG.random() - 0.5) * 16
            dirx = 1 if side else -1
            fc.set_line_width(3.2)
            fc.move_to(x0, y0)
            fc.curve_to(x0 + dirx * length * 0.4, y0 + bend * 0.3, x0 + dirx * length * 0.75, y0 + bend, x0 + dirx * length, y0 + bend * 1.2)
            fc.stroke()
    ftmp.flush()
    fringe = np.frombuffer(ftmp.get_data(), np.uint8).reshape(H, ftmp.get_stride())[:, :W].astype(np.float32) / 255.0
    fcol = np.array([232, 222, 204], np.float32) * (0.95 + 0.1 * (value_noise((H, W), 4, 33)))[..., None]
    fa = fringe * (1 - mask)
    rgba[..., :3] = rgba[..., :3] * (1 - fa[..., None]) + fcol * fa[..., None]
    rgba[..., 3] = np.maximum(rgba[..., 3], fa * 255)

    # 바닥에 닿는 그림자: 러그 아래로 번지는 어두운 띠
    sh = np.roll(mask, 14, axis=0)
    sh = cv2.GaussianBlur(sh, (0, 0), 10) * 0.30
    sh_a = sh * (1 - rgba[..., 3] / 255.0)
    final_a = rgba[..., 3] / 255.0 + sh_a
    rgb = rgba[..., :3] * (rgba[..., 3:4] / 255.0)
    out_rgb = rgb / np.clip(final_a[..., None], 1e-6, 1)
    out_rgb = np.where(final_a[..., None] > 0.001, out_rgb, 0)
    return np.dstack([out_rgb[..., 2], out_rgb[..., 1], out_rgb[..., 0], np.clip(final_a, 0, 1) * 255]).astype(np.uint8)


def main():
    os.makedirs(OUT, exist_ok=True)
    tile = planks()
    cv2.imwrite(os.path.join(OUT, "floor_oak.webp"), cv2.cvtColor(tile, cv2.COLOR_RGB2BGR), [cv2.IMWRITE_WEBP_QUALITY, 90])
    r = rug()
    cv2.imwrite(os.path.join(OUT, "floor_rug.webp"), r, [cv2.IMWRITE_WEBP_QUALITY, 92])
    for name in ("floor_oak.webp", "floor_rug.webp"):
        print(name, os.path.getsize(os.path.join(OUT, name)) // 1024, "KB")
    if len(sys.argv) > 1:
        d = sys.argv[1]
        os.makedirs(d, exist_ok=True)
        big = np.tile(tile, (2, 3, 1))
        cv2.imwrite(os.path.join(d, "oak_tiled.png"), cv2.cvtColor(big, cv2.COLOR_RGB2BGR))
        bg = np.full((r.shape[0], r.shape[1], 3), (150, 190, 225), np.uint8)
        a = r[..., 3:4] / 255.0
        cv2.imwrite(os.path.join(d, "rug_preview.png"), (bg * (1 - a) + r[..., :3] * a).astype(np.uint8))


if __name__ == "__main__":
    main()
