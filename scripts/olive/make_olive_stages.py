#!/usr/bin/env python3
"""올리브나무 성장 13단계 그림 (core/designsystem/.../drawable-nodpi/olive_stage_00..12.webp).

한 그루의 뼈대를 시드로 한 번 만들고, 단계가 오를수록 더 깊은 가지·더 많은 잎·열매를 보이게 한다 (같은 나무가 자라는 모습).
화분은 기존 그림(olive_plant.webp)의 화분을 오려 쓴다. 나무는 cairo 로 직접 그린다 (가는 가지 + 길쭉한 잎, 회녹색).
단계 배율·선반/바닥 경계는 OliveStages.kt 와 같아야 한다 (SCALE_MIN/SCALE_MAX/STAGES).

  python3 scripts/olive/make_olive_stages.py
"""
import math
import random
from pathlib import Path

import cairocffi as cairo
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "core/designsystem/src/main/res/drawable-nodpi"
POT_SRC = RES / "olive_plant.webp"

STAGES = 13
SCALE_MIN, SCALE_MAX = 0.55, 2.6
PLANT_H, PLANT_W = 776, 456          # 원본 그림 (배율 1.0 = 이 크기)
POT_TOP = 448                        # 원본에서 화분 윗테두리 y
POT_X0, POT_X1 = 78, 332             # 원본에서 화분 몸통 x 범위
MAX_PX = 1000                        # 한 장의 최대 높이(px). 큰 단계는 줄여서 저장한다


def scale_of(stage):
    return SCALE_MIN * (SCALE_MAX / SCALE_MIN) ** (stage / (STAGES - 1))


def build_skeleton(rng):
    """단위 높이(1.0) 나무의 가지 뼈대. 각 가지: (x0,y0,x1,y1,depth,thick). y 는 위쪽이 음수."""
    segs = []

    def branch(x, y, ang, length, depth, thick):
        steps = 3
        px, py, a = x, y, ang
        for k in range(steps):
            a += rng.uniform(-0.12, 0.12)
            nx, ny = px + math.sin(a) * length / steps, py - math.cos(a) * length / steps
            segs.append((px, py, nx, ny, depth, thick * (1 - 0.25 * k / steps)))
            px, py = nx, ny
            if depth == 0 and k == 0:    # 줄기 아랫부분에서 옆가지 하나
                branch(px, py, a + rng.choice([-1, 1]) * 0.55, length * 0.9, 1, thick * 0.6)
        if depth >= 4:
            return
        kids = 2 if depth < 2 else rng.choice([2, 2, 3])
        for j in range(kids):
            side = -1 if (j % 2 == 0) else 1
            da = side * rng.uniform(0.28, 0.55) + (rng.uniform(-0.1, 0.1) if j == 2 else 0)
            frac = rng.uniform(0.45, 0.7) if depth > 0 else rng.uniform(0.35, 0.6)
            branch(px, py, a + da, length * rng.uniform(0.6, 0.78), depth + 1, thick * 0.62)
        # 끝 가지는 위로 이어간다
        branch(px, py, a + rng.uniform(-0.2, 0.2), length * 0.6, depth + 1, thick * 0.62) if depth < 3 else None

    # 줄기: 두 번 꺾이며 올라간다
    branch(0.0, 0.0, rng.uniform(-0.05, 0.05), 0.40, 0, 0.034)
    return segs


def depth_of_stage(g):
    return 1 + int(g * 3.99)             # 줄기(0)에 가지가 1→4 단계까지 늘어난다


def leaf_path(ctx, length, width):
    ctx.move_to(0, 0)
    ctx.curve_to(length * 0.25, -width, length * 0.7, -width * 0.9, length, 0)
    ctx.curve_to(length * 0.7, width * 0.9, length * 0.25, width, 0, 0)
    ctx.close_path()


def draw_leaf(ctx, x, y, ang, length, rng):
    ctx.save()
    ctx.translate(x, y)
    ctx.rotate(ang)
    dark = rng.random() < 0.5
    top, bottom = ((0.36, 0.45, 0.33), (0.52, 0.60, 0.44)) if dark else ((0.55, 0.62, 0.45), (0.70, 0.76, 0.58))
    grad = cairo.LinearGradient(0, -length * 0.1, length, length * 0.1)
    grad.add_color_stop_rgb(0, *top)
    grad.add_color_stop_rgb(1, *bottom)
    leaf_path(ctx, length, length * 0.13)
    ctx.set_source(grad)
    ctx.fill_preserve()
    ctx.set_source_rgba(0.25, 0.33, 0.24, 0.55)
    ctx.set_line_width(max(0.6, length * 0.012))
    ctx.stroke()
    ctx.move_to(length * 0.05, 0)
    ctx.line_to(length * 0.92, 0)
    ctx.set_source_rgba(0.80, 0.85, 0.70, 0.55)
    ctx.set_line_width(max(0.5, length * 0.01))
    ctx.stroke()
    ctx.restore()


def draw_olive(ctx, x, y, size):
    ctx.save()
    ctx.translate(x, y)
    ctx.scale(1, 1.45)
    grad = cairo.RadialGradient(-size * 0.25, -size * 0.3, 0, 0, 0, size)
    grad.add_color_stop_rgb(0, 0.38, 0.30, 0.38)
    grad.add_color_stop_rgb(1, 0.13, 0.09, 0.14)
    ctx.arc(0, 0, size, 0, 2 * math.pi)
    ctx.set_source(grad)
    ctx.fill()
    ctx.restore()


def make_stage(stage, pot_img):
    g = stage / (STAGES - 1)
    s = scale_of(stage)
    ps = s ** 0.55
    total_h = PLANT_H * s
    total_w = PLANT_W * s
    k = min(1.0, MAX_PX / total_h)       # 저장 해상도
    H, W = int(round(total_h * k)), int(round(total_w * k))
    surf = cairo.ImageSurface(cairo.FORMAT_ARGB32, W, H)
    ctx = cairo.Context(surf)
    ctx.scale(k, k)                      # 이후는 '원본 그림 px × 배율' 좌표
    pot_h, pot_w = (PLANT_H - POT_TOP) * ps, (POT_X1 - POT_X0) * ps
    cx = total_w / 2
    rim_y = total_h - pot_h
    rng = random.Random(7)
    skeleton = build_skeleton(rng)
    crown_h = rim_y * 0.94               # 줄기 밑동에서 가지 끝까지
    dmax = depth_of_stage(g)
    ctx.translate(cx, rim_y + 4 * ps)
    sc = crown_h * (0.70 + 0.30 * g)     # 어린 나무는 뼈대 일부만 쓴다 (키는 단계 배율이 정함)
    # 가지 그리기: 깊이 낮은 것부터
    rng_leaf = random.Random(11)
    ctx.set_line_cap(cairo.LINE_CAP_ROUND)
    shown = [sg for sg in skeleton if sg[4] <= dmax]
    ymin = min(min(sg[1], sg[3]) for sg in shown)
    leaf_len = 66 * s ** 0.6
    fit = ((crown_h - leaf_len * 0.95) / (-ymin)) if ymin < 0 else 1.0
    xs = [abs(sg[0]) for sg in shown] + [abs(sg[2]) for sg in shown]
    fit = min(fit, (total_w * 0.5 - leaf_len * 0.95) / (max(xs) if max(xs) > 0 else 1))
    for x0, y0, x1, y1, d, th in sorted(shown, key=lambda t: t[4]):
        ctx.move_to(x0 * fit, y0 * fit)
        ctx.line_to(x1 * fit, y1 * fit)
        ctx.set_source_rgb(0.42, 0.34, 0.27)
        ctx.set_line_width(max(1.6 * s ** 0.5, th * fit * 0.55))
        ctx.stroke()
        ctx.move_to(x0 * fit - th * fit * 0.12, y0 * fit)
        ctx.line_to(x1 * fit - th * fit * 0.12, y1 * fit)
        ctx.set_source_rgba(0.66, 0.56, 0.45, 0.6)
        ctx.set_line_width(max(0.8, th * fit * 0.16))
        ctx.stroke()
    # 잎: 가지 곳곳과 끝에
    density = 0.28 + 0.42 * g
    leaves = []
    for x0, y0, x1, y1, d, th in shown:
        if d == 0 and g < 0.99:
            if y1 * fit > -crown_h * 0.25:
                continue                 # 줄기 아랫부분엔 잎이 없다
        n = 2 + (1 if d >= 2 else 0)
        for i in range(n):
            t = (i + 1) / n
            bx, by = (x0 + (x1 - x0) * t) * fit, (y0 + (y1 - y0) * t) * fit
            base = math.atan2(y1 - y0, x1 - x0)
            for side in (-1, 1):
                if rng_leaf.random() > density:
                    continue
                ang = base + side * rng_leaf.uniform(0.5, 1.0)
                leaves.append((by, bx, by, ang, leaf_len * rng_leaf.uniform(0.8, 1.1)))
        if d == dmax or d >= 3:          # 가지 끝
            if rng_leaf.random() <= density + 0.2:
                base = math.atan2(y1 - y0, x1 - x0)
                leaves.append((y1 * fit, x1 * fit, y1 * fit, base + rng_leaf.uniform(-0.3, 0.3), leaf_len))
    leaves.sort(key=lambda lf: lf[0])
    for _, x, y, ang, ln in leaves:
        draw_leaf(ctx, x, y, ang, ln, rng_leaf)
    if stage >= 8:                       # 열매는 후반 단계에서 맺힌다
        rf = random.Random(23)
        count = int((stage - 7) * 3 * (1 + s * 0.3))
        for lf in rf.sample(leaves, min(count, len(leaves))):
            _, x, y, ang, ln = lf
            draw_olive(ctx, x + math.cos(ang) * ln * 0.45, y + math.sin(ang) * ln * 0.45 + ln * 0.12, 5.2 * s ** 0.5)
    # 화분(원본 그림에서 오려 배율 ps 로)
    ctx.identity_matrix()
    pot = pot_img.resize((max(1, int(round(pot_w * k))), max(1, int(round(pot_h * k)))), Image.LANCZOS)
    surf.flush()
    data = bytes(surf.get_data())
    tree = Image.frombuffer("RGBA", (W, H), data, "raw", "BGRA", 0, 1)
    out = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    out.alpha_composite(tree)
    out.alpha_composite(pot, (int(round((W - pot.width) / 2)), H - pot.height))
    return out


def main():
    src = Image.open(POT_SRC).convert("RGBA")
    pot = src.crop((POT_X0, POT_TOP, POT_X1, PLANT_H))
    for i in range(STAGES):
        img = make_stage(i, pot)
        path = RES / f"olive_stage_{i:02d}.webp"
        img.save(path, "WEBP", quality=88, method=6)
        print(path.name, img.size, f"scale={scale_of(i):.3f}", f"{path.stat().st_size // 1024}KB")


if __name__ == "__main__":
    main()
