#!/usr/bin/env python3
"""메인 화면 맨 아래 바닥 그림 두 장을 만든다 (2026-12-17 시안 "보관함 + 러그").

  floor_chevron.webp  이어 붙여 쓰는 쉐브론(V 무늬) 원목 마루 한 칸: 가로 480px × 세로 640px (4px = 1dp, 120×160dp).
                      판자마다 색·결이 다르고 이음선·모따기가 있다. 가로·세로 모두 이어 붙으면 끊김이 없다.
  floor_rug.webp      술 달린 아이보리 러그: 굵은 실로 짠 바탕, 세로 띠(테라코타·베이지 점무늬), 양끝 술, 바닥에 닿는 그림자.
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


def chevron():
    P, D, ROWS = 480, 80, 8          # 가로 한 주기, 판자 한 줄 간격(세로), 세로 줄 수
    Q = D * ROWS
    yy, xx = np.mgrid[0:Q, 0:P].astype(np.float32)
    m = P / 2
    xm = np.abs(xx - m)                # 가운데(0)에서 바깥(320)까지의 거리
    arm = (xx >= m).astype(np.int32)
    diag = xm + yy                     # 판자 띠 방향에 수직인 좌표
    s = np.floor(diag / D).astype(np.int32)
    t = (diag / D) - np.floor(diag / D)           # 판자 폭 방향 0..1

    # 판자마다 고정된 난수(세로 주기 ROWS 로 이어 붙음)
    tbl = np.random.default_rng(5).random((ROWS, 2, 4)).astype(np.float32)
    idx = np.mod(s, ROWS)
    rnd = tbl[idx, arm]
    tone = 0.90 + 0.18 * rnd[..., 0]
    warm = rnd[..., 1] - 0.5

    base = np.array([222, 178, 128], np.float32)   # RGB 밝은 오크
    col = base[None, None, :] * tone[..., None]
    col[..., 0] += warm * 10
    col[..., 2] -= warm * 8

    # 결: 판자 길이 방향으로 길게 늘어선 잡음 + 가는 줄무늬
    coarse = value_noise((Q, P), 20, 3)
    fine = value_noise((Q, P), 5, 4)
    stretch = np.sin((t * 9.0 + rnd[..., 2] * 6.0) * np.pi + coarse * 5.0)
    grain = 0.55 * (coarse - 0.5) + 0.25 * (fine - 0.5) + 0.16 * stretch
    # 길이 방향 변화(옹이 같은 얼룩)
    blotch = value_noise((Q, P), 80, 8) - 0.5
    col *= (1.0 + 0.20 * grain + 0.10 * blotch)[..., None]
    # 이어 붙을 때 끊기지 않도록 한 주기(P, Q)에 정수 번 도는 주파수만 쓴다
    wave = np.sin(2 * np.pi * (30.0 * xm / P - 40.0 * yy / Q) + rnd[..., 3] * 20.0)
    col *= (1.0 + 0.05 * wave)[..., None]

    # 이음선: 판자 사이(대각선)와 쉐브론 접합선(세로)
    edge = np.minimum(t, 1 - t) * D                       # 가장자리까지 px
    seam_x = np.minimum(np.abs(xx - m), np.minimum(xx, P - xx))
    seam = np.minimum(edge, seam_x)
    gap = np.exp(-(seam / 1.6) ** 2)                      # 어두운 홈
    bevel = np.exp(-((seam - 3.2) / 2.0) ** 2)            # 홈 바로 옆의 밝은 모따기
    col *= (1.0 - 0.55 * gap)[..., None]
    col += (bevel * 7.0)[..., None]
    # 판자 한쪽(위)만 살짝 밝게: 윗면에 빛이 비침
    col *= (1.0 + 0.04 * (0.5 - t))[..., None]

    # 아주 옅은 광택 얼룩
    sheen = value_noise((Q, P), 160, 9)
    col *= (0.985 + 0.03 * sheen)[..., None]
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
    # 바탕: 굵은 실로 짠 아이보리 (가로 이랑 + 불규칙한 실 뭉치)
    cream = np.array([236, 228, 212], np.float32)
    col = np.tile(cream, (H, W, 1))
    rows = np.sin(yy / 5.5 * np.pi)
    knots = value_noise((H, W), 7, 21) - 0.5
    cols = value_noise((H, W), 3, 22) - 0.5
    col *= (1.0 + 0.045 * rows[..., None] + 0.20 * knots[..., None] + 0.10 * cols[..., None])
    # 세로 띠: 테라코타 점무늬 띠 둘씩 두 곳, 가는 베이지 줄
    def band(center, width):
        return np.clip(1.0 - np.abs(u - center) / width, 0, 1)

    terra = np.array([196, 128, 98], np.float32)
    sand = np.array([214, 190, 160], np.float32)
    for center in (0.20, 0.80):
        b = (np.abs(u - center) < 0.052)
        dots = (np.sin(xx / 7.0) * np.sin(yy / 7.0) > -0.2)
        mixc = np.where(dots[..., None], terra, sand * 0.97)
        col = np.where(b[..., None], mixc * (1.0 + 0.12 * knots[..., None]), col)
        for off in (-0.075, 0.075):
            line = (np.abs(u - (center + off)) < 0.006)
            col = np.where(line[..., None], sand, col)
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
    tile = chevron()
    cv2.imwrite(os.path.join(OUT, "floor_chevron.webp"), cv2.cvtColor(tile, cv2.COLOR_RGB2BGR), [cv2.IMWRITE_WEBP_QUALITY, 90])
    r = rug()
    cv2.imwrite(os.path.join(OUT, "floor_rug.webp"), r, [cv2.IMWRITE_WEBP_QUALITY, 92])
    for name in ("floor_chevron.webp", "floor_rug.webp"):
        print(name, os.path.getsize(os.path.join(OUT, name)) // 1024, "KB")
    if len(sys.argv) > 1:
        d = sys.argv[1]
        os.makedirs(d, exist_ok=True)
        big = np.tile(tile, (2, 3, 1))
        cv2.imwrite(os.path.join(d, "chevron_tiled.png"), cv2.cvtColor(big, cv2.COLOR_RGB2BGR))
        bg = np.full((r.shape[0], r.shape[1], 3), (150, 190, 225), np.uint8)
        a = r[..., 3:4] / 255.0
        cv2.imwrite(os.path.join(d, "rug_preview.png"), (bg * (1 - a) + r[..., :3] * a).astype(np.uint8))


if __name__ == "__main__":
    main()
