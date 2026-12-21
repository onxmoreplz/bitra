#!/usr/bin/env python3
"""메인 화면 맨 아래 바닥 그림 두 장을 만든다 (2026-12-17 시안 "보관함 + 러그", 같은 날 마루는 곧은 오크·러그는 무지로 바꿈).

  floor_oak.webp      이어 붙여 쓰는 긴 곧은 판 내추럴 오크 마루 한 칸: 1440×512px (4px = 1dp, 360×128dp, 판자 8줄). 긴 결·옹이·모따기 홈, 줄마다 다른 이음새.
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


def wrap_blur(img, sx, sy):
    """가로·세로로 감싸 이어지는 가우시안 블러 (OpenCV 에는 감싸기 경계가 없어 복사해 붙인 뒤 자른다)."""
    py, px = int(sy * 4) + 2, int(sx * 4) + 2
    h, w = img.shape
    big = np.tile(img, (3, 3))
    py, px = min(py, h), min(px, w)
    big = cv2.GaussianBlur(big, (0, 0), sigmaX=sx, sigmaY=sy)
    return big[h:2 * h, w:2 * w]


def planks():
    """긴 곧은 판 밝은 내추럴 오크 마루 한 칸 (1440×512px = 360×128dp). 판자 8줄(줄당 16dp), 판자 길이 175~330dp, 줄마다 이음새가 엇갈린다.

    2026-12-22 사진 시안 "실사화": 판자를 길게(한 칸 안에 줄당 판자 1~2장), 판자마다 색조·밝기·붉은기가 다르고,
    긴 결 + 잔 숨구멍 + 산 모양(cathedral) 무늬 + 옹이(고리 무늬), 판자 사이 좁은 홈과 윗면 모따기 빛, 판자 폭 방향 은은한 광택.
    가로·세로로 이어 붙어도 이음새가 보이지 않는다(모든 잡음이 감싸 이어짐).
    """
    P, D, ROWS = 1440, 64, 8
    Q = D * ROWS
    yy, xx = np.mgrid[0:Q, 0:P].astype(np.float32)
    r = np.random.default_rng(22)
    row = (yy // D).astype(np.int32)
    t = (yy % D) / D

    # 줄마다 판자 이음새 위치 (한 줄에 2~3장, 이음새 간격이 줄마다 다르다)
    joints = []
    for k in range(ROWS):
        n = 2 if k % 3 else 3
        cuts = np.sort(r.random(n) * P)
        while np.min(np.diff(np.r_[cuts, cuts[0] + P])) < P * 0.22:
            cuts = np.sort(r.random(n) * P)
        joints.append(cuts)
    plank_id = np.zeros((Q, P), np.int32)
    dist_joint = np.full((Q, P), 1e6, np.float32)
    pid = 0
    plank_meta = []
    for k in range(ROWS):
        cuts = joints[k]
        ys = slice(k * D, (k + 1) * D)
        xs = np.arange(P, dtype=np.float32)
        which = np.searchsorted(cuts, xs, side="right") - 1          # -1 이면 마지막 판자 이어짐
        which = np.where(which < 0, len(cuts) - 1, which)
        plank_id[ys] = (pid + which)[None, :]
        d = np.min(np.abs(((xs[None, :] - cuts[:, None]) + P / 2) % P - P / 2), axis=0)
        dist_joint[ys] = d[None, :]
        for j in range(len(cuts)):
            plank_meta.append(j)
        pid += len(cuts)
    N = pid
    tone = (0.90 + 0.17 * r.random(N)).astype(np.float32)
    hue = ((r.random(N) - 0.5) * 0.55 + 0.1).astype(np.float32)
    base = np.array([218, 182, 134], np.float32)
    warm = np.array([14, 1, -16], np.float32)
    col = base[None, None, :] + warm[None, None, :] * hue[plank_id][..., None]
    col *= tone[plank_id][..., None]

    # 긴 결: 한 장의 잡음을 판자마다 다른 위치로 읽어 판자마다 결이 다르게 한다 (긴 줄 + 가는 줄)
    g_long = wrap_blur(np.random.default_rng(300).normal(0, 1, (Q, P)).astype(np.float32), 120, 1.3)
    g_long /= np.abs(g_long).max() + 1e-6
    g_fine = wrap_blur(np.random.default_rng(700).normal(0, 1, (Q, P)).astype(np.float32), 22, 0.55)
    g_fine /= np.abs(g_fine).max() + 1e-6
    sh_x = (r.random(N) * P).astype(np.int32)
    sh_y = (r.random(N) * Q).astype(np.int32)
    iy = ((yy.astype(np.int32) + sh_y[plank_id]) % Q)
    ix = ((xx.astype(np.int32) + sh_x[plank_id]) % P)
    grain_l = g_long[iy, ix]
    grain_f = g_fine[iy, ix]
    pores = wrap_blur(np.random.default_rng(9).normal(0, 1, (Q, P)).astype(np.float32), 3.0, 0.45)
    pores /= np.abs(pores).max() + 1e-6
    # 산 모양 무늬: 판자 안쪽에서 완만하게 굽는 결 (flat-sawn cathedral)
    warp = wrap_blur(np.random.default_rng(11).normal(0, 1, (Q, P)).astype(np.float32), 90, 9)
    warp /= np.abs(warp).max() + 1e-6
    local_y = (yy % D)
    arch = np.sin((local_y * 0.62 + warp * 26.0) * 0.5)
    arch2 = np.sin((local_y * 1.15 + warp * 40.0 + plank_id * 3.1) * 0.5)
    col *= (1.0 + 0.11 * grain_l + 0.06 * grain_f + 0.035 * pores + 0.05 * arch + 0.025 * arch2)[..., None]
    # 결을 따라 아주 옅은 어두운 줄 (겨울 나이테)
    streak = np.clip(wrap_blur(np.random.default_rng(13).normal(0, 1, (Q, P)).astype(np.float32), 160, 0.35) * 5, -1, 1)
    col *= (1.0 - 0.045 * np.clip(streak, 0, 1))[..., None]

    # 옹이: 타원 + 고리 + 주변으로 휘는 결
    knots = ((250, 52), (980, 180), (620, 300), (1250, 420), (420, 480), (80, 380))
    for (kx, ky) in knots:
        for ox in (-P, 0, P):
            dx = (xx - (kx + ox)) / 20.0
            dy = (yy - ky) / 7.5
            d2 = dx * dx + dy * dy
            col *= (1.0 - 0.34 * np.exp(-d2 * 1.4))[..., None]
            ring = np.exp(-((np.sqrt(d2) - 1.7) ** 2) / 0.22) + 0.6 * np.exp(-((np.sqrt(d2) - 2.8) ** 2) / 0.35)
            col *= (1.0 - 0.10 * ring)[..., None]
            col *= (1.0 + 0.05 * np.exp(-((np.sqrt(d2) - 3.6) ** 2) / 0.6))[..., None]

    # 판자 폭 방향의 은은한 광택 (가운데가 밝고 가장자리로 갈수록 어둡다)
    col *= (1.0 + 0.035 * np.cos((t - 0.5) * np.pi))[..., None]
    # 판자 사이 홈 + 윗면 모따기 빛
    edge = np.minimum(t, 1 - t) * D
    col *= (1.0 - 0.34 * np.exp(-(edge / 0.95) ** 2))[..., None]
    col += (np.exp(-(((t * D) - 2.6) / 1.2) ** 2) * 11.0)[..., None]
    col -= (np.exp(-((((1 - t) * D) - 2.4) / 1.4) ** 2) * 6.0)[..., None]
    # 판자 끝 이음 홈
    dj = dist_joint
    col *= (1.0 - 0.30 * np.exp(-(dj / 0.9) ** 2))[..., None]
    col += (np.exp(-(((dj - 2.0) / 1.1) ** 2)) * 5.0)[..., None]
    # 큰 얼룩: 마루 전체의 부드러운 명암 (이어 붙인 자리가 반복돼 보이지 않게)
    col *= (0.975 + 0.05 * value_noise((Q, P), 220, 43))[..., None]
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
    # 바탕: 밝은 크림색 평직 러그 (2026-12-19 사진 시안). 굵은 실이 바둑판처럼 엇갈린 바스켓 직조 + 실 뭉치(슬럽) + 양끝 줄무늬 띠
    cream = np.array([238, 230, 214], np.float32)
    cell = 8.0
    cx = np.floor(xx / cell)
    cy = np.floor(yy / cell)
    alt = ((cx + cy) % 2).astype(np.float32)
    fx = (xx % cell) / cell
    fy = (yy % cell) / cell
    horiz = 0.5 + 0.5 * np.sin(fy * np.pi)            # 가로 실: 위아래로 볼록
    vert = 0.5 + 0.5 * np.sin(fx * np.pi)             # 세로 실
    thread = alt * horiz + (1 - alt) * vert
    strand = 0.5 + 0.5 * np.sin((xx * alt + yy * (1 - alt)) * np.pi * 2 / 2.2)   # 실 한 가닥의 꼬임 무늬
    slub = value_noise((H, W), 5, 21) - 0.5
    fuzz = value_noise((H, W), 2, 22) - 0.5
    shade = 0.78 + 0.22 * thread
    col = cream[None, None, :] * (shade * (1.0 + 0.035 * strand) * (1.0 + 0.10 * slub + 0.05 * fuzz))[..., None]
    # 칸 사이 어두운 틈 (실이 맞닿는 곳)
    gap = np.exp(-((np.minimum(fx, 1 - fx) * cell) / 0.9) ** 2) + np.exp(-((np.minimum(fy, 1 - fy) * cell) / 0.9) ** 2)
    col *= (1.0 - 0.07 * np.clip(gap, 0, 1))[..., None]
    stripe = np.array([192, 168, 142], np.float32)
    for center in (0.088, 0.912):
        for off, wd in ((0.0, 0.0125), (0.040, 0.0042), (0.056, 0.0042)):
            for sg in ((-1, 1) if off else (1,)):
                line = np.abs(u - (center + sg * off)) < wd
                tint = stripe * (0.80 + 0.28 * thread[..., None]) * (1.0 + 0.06 * slub[..., None])
                col = np.where(line[..., None], tint, col)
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
    n = 40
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
            fc.set_line_width(4.6)
            fc.move_to(x0, y0)
            fc.curve_to(x0 + dirx * length * 0.4, y0 + bend * 0.3, x0 + dirx * length * 0.75, y0 + bend, x0 + dirx * length, y0 + bend * 1.2)
            fc.stroke()
    ftmp.flush()
    fringe = np.frombuffer(ftmp.get_data(), np.uint8).reshape(H, ftmp.get_stride())[:, :W].astype(np.float32) / 255.0
    fcol = np.array([240, 232, 216], np.float32) * (0.95 + 0.1 * (value_noise((H, W), 4, 33)))[..., None]
    fa = fringe * (1 - mask)
    rgba[..., :3] = rgba[..., :3] * (1 - fa[..., None]) + fcol * fa[..., None]
    rgba[..., 3] = np.maximum(rgba[..., 3], fa * 255)

    # 바닥에 닿는 그림자: 러그 아래로 번지는 어두운 띠
    sh = np.roll(mask, 14, axis=0)
    sh = cv2.GaussianBlur(sh, (0, 0), 9) * 0.42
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
