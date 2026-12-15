#!/usr/bin/env python3
"""올리브나무 성장 40단계 그림 (core/designsystem/.../drawable-nodpi/olive_stage_00..39.webp).

참고 시안(올리브나무 성장 40단계): 새싹 → 첫 잎 → 줄기 → 가지 → 어린 나무 → 꽃눈·꽃 → 어린 열매 → 익어 가는 열매 → 풍성한 결실.
한 그루의 뼈대(좌우 균형이 잡힌 Y 갈래)를 한 번 만들고, 단계마다 가지·잎·꽃·열매가 얼마나 자랐는지만 바꿔 같은 나무가 자라는 모습으로 그린다.
화분은 시안처럼 낮고 넓은 토분이다. 수채화 느낌은 잎마다 달라지는 색, 부드러운 가장자리, 종이 결 잡음으로 낸다.

그림 크기·배율 상수는 OliveStages.kt 와 같아야 한다 (SCALE_MIN/SCALE_MAX/STAGES/BASE_HEIGHT_PX/POT_BODY_PX).
각 장의 높이는 BASE_HEIGHT_PX × 배율, 폭은 화분과 수관 중 넓은 쪽이다 (앱은 높이만 정해 주고 폭은 그림 비율을 따른다).

  python3 scripts/olive/make_olive_stages.py            # 40장 저장
  python3 scripts/olive/make_olive_stages.py --from 35  # 35~39 단계만 다시 저장 (크림 화분)
  python3 scripts/olive/make_olive_stages.py --from 35  # 35~39 단계만 다시 저장 (크림 화분)
  python3 scripts/olive/make_olive_stages.py --sheet    # 한눈에 보는 시안 /tmp/olive_sheet.png 만 만든다
"""
import math
import random
import sys
from pathlib import Path

import cairocffi as cairo
import numpy as np
from PIL import Image, ImageFilter

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "core/designsystem/src/main/res/drawable-nodpi"

STAGES = 40
SCALE_MIN, SCALE_MAX = 0.55, 2.3
BASE_HEIGHT_PX = 600                 # 배율 1.0 일 때 그림 높이
POT_BODY_PX = 254                    # 배율 1.0 일 때 화분 윗폭
POT_HEIGHT_PX = 190
POT_GROWTH = 0.85                    # 화분은 나무보다 덜 커진다: ps = s ** POT_GROWTH
CREAM_POT_STAGES = 5                 # 마지막 5단계는 크림색 둥근 도자기 화분 + 이끼 (2026-12-15)
POT_STYLE = "cream"                  # 마지막 단계 화분: cream(크림 도자기 + 이끼) | clay(황토 항아리 + 흙)
X_SQUEEZE = 0.70                     # 수관 가로 폭 (뼈대 x 에 곱한다)
MAX_PX = 1000                        # 한 장의 최대 높이(px). 큰 단계는 줄여서 저장한다


def scale_of(stage):
    return SCALE_MIN * (SCALE_MAX / SCALE_MIN) ** (stage / (STAGES - 1))


def clip(v, lo=0.0, hi=1.0):
    return max(lo, min(hi, v))


def ease(v):
    v = clip(v)
    return v * v * (3 - 2 * v)


def lerp(a, b, t):
    return a + (b - a) * t


def mix(c0, c1, t):
    return tuple(lerp(a, b, t) for a, b in zip(c0, c1))


# ---------------------------------------------------------------- 뼈대

class Branch:
    def __init__(self, pts, depth, start, dur, width, parent=None):
        self.pts, self.depth, self.start, self.dur, self.width = pts, depth, start, dur, width
        self.parent = parent
        self.lens = [0.0]
        for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
            self.lens.append(self.lens[-1] + math.hypot(x1 - x0, y1 - y0))
        self.length = self.lens[-1]

    def at(self, t):
        """길이의 t(0~1) 지점의 (x, y, 진행 각도)."""
        d = clip(t) * self.length
        for i in range(1, len(self.pts)):
            if d <= self.lens[i] + 1e-9:
                seg = self.lens[i] - self.lens[i - 1] or 1e-9
                u = (d - self.lens[i - 1]) / seg
                (x0, y0), (x1, y1) = self.pts[i - 1], self.pts[i]
                return lerp(x0, x1, u), lerp(y0, y1, u), math.atan2(x1 - x0, -(y1 - y0))
        (x0, y0), (x1, y1) = self.pts[-2], self.pts[-1]
        return x1, y1, math.atan2(x1 - x0, -(y1 - y0))

    def growth(self, n):
        return clip(0.0 + ease((n - self.start) / self.dur))


def make_branch(rng, x, y, ang, length, depth, start, dur, width, bend, parent=None):
    pts = [(x, y)]
    a = ang
    steps = 6
    for k in range(steps):
        a += bend / steps + rng.uniform(-0.035, 0.035)
        x += math.sin(a) * length / steps
        y -= math.cos(a) * length / steps
        pts.append((x, y))
    return Branch(pts, depth, start, dur, width, parent)


def build_tree(seed, trunk_len=0.25):
    """좌우가 거의 같은 Y 갈래 나무. 반환: (가지 목록, 높이 1.0 으로 맞춘 배율 적용 후 뼈대)."""
    rng = random.Random(seed)
    branches = []

    lean = rng.uniform(-0.04, 0.04)
    trunk = make_branch(rng, 0.0, 0.0, lean, trunk_len, 0, 1, 15, 0.034, rng.choice([-1, 1]) * 0.10)
    branches.append(trunk)
    tx, ty, tang = trunk.at(1.0)

    def twigs(parent, side, depth):
        """깊이마다 정해진 규칙으로 자식 가지를 만든다 (좌우 같은 규칙, 각도·길이에만 작은 흔들림)."""
        if depth == 1:
            x, y, a = parent.at(0.55)
            b = make_branch(rng, x, y, a + side * rng.uniform(0.68, 0.82), 0.20 * rng.uniform(0.92, 1.06), 2,
                            13 + rng.uniform(-0.6, 0.6), 10, 0.011, -side * 0.10, parent)
            branches.append(b)
            twigs(b, side, 3)
            x, y, a = parent.at(1.0)
            for s2 in (-1, 1):
                c = make_branch(rng, x, y, a + s2 * rng.uniform(0.38, 0.48), 0.24 * rng.uniform(0.92, 1.06), 2,
                                15 + rng.uniform(-0.6, 0.6), 11, 0.012, -s2 * 0.08, parent)
                branches.append(c)
                twigs(c, s2, 2)
        elif depth == 2:
            x, y, a = parent.at(1.0)
            for s2 in (-1, 1):
                c = make_branch(rng, x, y, a + s2 * rng.uniform(0.40, 0.52), 0.17 * rng.uniform(0.9, 1.08), 3,
                                19 + rng.uniform(-0.6, 0.6), 9, 0.007, -s2 * 0.06, parent)
                branches.append(c)
                twigs(c, s2, 3)
            x, y, a = parent.at(0.55)
            c = make_branch(rng, x, y, a + side * rng.uniform(0.62, 0.78), 0.13 * rng.uniform(0.9, 1.08), 3,
                            20 + rng.uniform(-0.6, 0.6), 8, 0.006, -side * 0.05, parent)
            branches.append(c)
        elif depth == 3:
            x, y, a = parent.at(1.0)
            for s2 in (-1, 1):
                c = make_branch(rng, x, y, a + s2 * rng.uniform(0.42, 0.55), 0.10 * rng.uniform(0.9, 1.1), 4,
                                22 + rng.uniform(-0.6, 0.6), 7, 0.004, 0.0, parent)
                branches.append(c)

    for side in (-1, 1):
        limb = make_branch(rng, tx, ty, tang + side * rng.uniform(0.50, 0.60), 0.32 * rng.uniform(0.95, 1.05), 1,
                           9 + rng.uniform(-0.5, 0.5), 12, 0.020, -side * 0.14, trunk)
        branches.append(limb)
        twigs(limb, side, 1)

    ymin = min(min(p[1] for p in b.pts) for b in branches)
    k = 1.0 / -ymin
    for b in branches:
        scaled = [(x * k, y * k) for x, y in b.pts]
        b.__init__(scaled, b.depth, b.start, b.dur, b.width, b.parent)
    return branches


# ---------------------------------------------------------------- 그리기 재료

def leaf_path(ctx, length, width):
    ctx.move_to(0, 0)
    ctx.curve_to(length * 0.22, -width * 1.05, length * 0.72, -width * 0.95, length, 0)
    ctx.curve_to(length * 0.72, width * 0.95, length * 0.22, width * 1.05, 0, 0)
    ctx.close_path()


def draw_leaf(ctx, x, y, ang, length, aspect, young, rng):
    """ang: 잎이 향하는 방향(위쪽=0, 시계 방향 +). young 0(성숙)~1(막 돋은 잎)."""
    ctx.save()
    ctx.translate(x, y)
    ctx.rotate(ang - math.pi / 2)
    width = length * aspect
    tone = rng.uniform(-1, 1)
    mature = ((0.40 + 0.03 * tone, 0.52 + 0.04 * tone, 0.37), (0.58, 0.67 + 0.03 * tone, 0.50))
    fresh = ((0.52, 0.68, 0.34), (0.70, 0.80, 0.48))
    top = mix(mature[0], fresh[0], young)
    bottom = mix(mature[1], fresh[1], young)
    grad = cairo.LinearGradient(0, -width, 0, width)
    grad.add_color_stop_rgb(0, *top)
    grad.add_color_stop_rgb(1, *bottom)
    leaf_path(ctx, length, width)
    ctx.set_source(grad)
    ctx.fill_preserve()
    ctx.set_source_rgba(0.24, 0.34, 0.24, 0.50)
    ctx.set_line_width(max(0.7, length * 0.014))
    ctx.stroke()
    ctx.move_to(length * 0.04, 0)
    ctx.curve_to(length * 0.35, -width * 0.06, length * 0.65, -width * 0.04, length * 0.93, 0)
    ctx.set_source_rgba(0.86, 0.90, 0.74, 0.60)
    ctx.set_line_width(max(0.6, length * 0.012))
    ctx.stroke()
    ctx.restore()


def draw_flower(ctx, x, y, size, openness, rng):
    ctx.save()
    ctx.translate(x, y)
    ctx.rotate(rng.uniform(0, math.pi))
    if openness < 0.35:                  # 꽃눈
        r = size * (0.35 + openness)
        ctx.arc(0, 0, r, 0, 2 * math.pi)
        ctx.set_source_rgb(0.86, 0.90, 0.70)
        ctx.fill()
    else:
        petal = size * (0.55 + 0.45 * openness)
        for i in range(4):
            ctx.save()
            ctx.rotate(i * math.pi / 2)
            ctx.translate(petal * 0.52, 0)
            ctx.scale(1.0, 0.72)
            ctx.arc(0, 0, petal * 0.50, 0, 2 * math.pi)
            ctx.restore()
            ctx.set_source_rgb(0.99, 0.97, 0.90)
            ctx.fill_preserve()
            ctx.set_source_rgba(0.72, 0.68, 0.50, 0.55)
            ctx.set_line_width(max(0.5, size * 0.06))
            ctx.stroke()
        ctx.arc(0, 0, size * 0.20, 0, 2 * math.pi)
        ctx.set_source_rgb(0.90, 0.80, 0.42)
        ctx.fill()
    ctx.restore()


GREEN = (0.50, 0.62, 0.26)
YELLOW_GREEN = (0.70, 0.72, 0.30)
RED_PURPLE = (0.50, 0.24, 0.36)
DARK_PURPLE = (0.20, 0.10, 0.24)


def olive_color(ripe):
    if ripe < 0.25:
        return mix(GREEN, YELLOW_GREEN, ripe / 0.25)
    if ripe < 0.6:
        return mix(YELLOW_GREEN, RED_PURPLE, (ripe - 0.25) / 0.35)
    return mix(RED_PURPLE, DARK_PURPLE, (ripe - 0.6) / 0.4)


def draw_olive_fruit(ctx, x, y, length, ang, ripe):
    ctx.save()
    ctx.translate(x, y)
    ctx.rotate(ang)
    base = olive_color(ripe)
    light = mix(base, (1, 1, 1), 0.28)
    dark = mix(base, (0, 0, 0), 0.30)
    w = length * 0.62
    grad = cairo.RadialGradient(-w * 0.35, -length * 0.22, 0, 0, 0, length * 0.65)
    grad.add_color_stop_rgb(0, *light)
    grad.add_color_stop_rgb(0.55, *base)
    grad.add_color_stop_rgb(1, *dark)
    ctx.save()
    ctx.scale(w / length, 1.0)
    ctx.arc(0, 0, length / 2, 0, 2 * math.pi)
    ctx.restore()
    ctx.set_source(grad)
    ctx.fill()
    ctx.arc(-w * 0.18, -length * 0.18, length * 0.07, 0, 2 * math.pi)
    ctx.set_source_rgba(1, 1, 1, 0.42 if ripe > 0.45 else 0.28)
    ctx.fill()
    ctx.restore()


# ---------------------------------------------------------------- 한 단계

def season(n):
    """n(1~40) 의 꽃·열매 상태."""
    flower_density = {29: 0.35, 30: 0.60, 31: 0.80, 32: 1.00, 33: 0.90, 34: 0.60, 35: 0.30}.get(n, 0.0)
    openness = {29: 0.10, 30: 0.25, 31: 0.60, 32: 1.00, 33: 0.90, 34: 0.70, 35: 0.50}.get(n, 0.0)
    fruit_density = {33: 0.25, 34: 0.45, 35: 0.60, 36: 0.70, 37: 0.78, 38: 0.88, 39: 0.96, 40: 1.0}.get(n, 0.0)
    fruit_size = 0.35 + 0.65 * clip((n - 33) / 4.0) if n >= 33 else 0.0
    if n >= 40:
        fruit_size = 1.08
    return flower_density, openness, fruit_density, fruit_size


def terracotta_pot(ctx, cx, base_y, pot_w, pot_h, rng):
    rim_h = pot_h * 0.24
    top_y = base_y - pot_h
    bottom_w = pot_w * 0.70
    ry = pot_w * 0.060
    body_w = pot_w * 0.92
    left, right = cx - pot_w / 2, cx + pot_w / 2

    def body_path():
        ctx.move_to(cx - body_w / 2, top_y + rim_h)
        ctx.line_to(cx + body_w / 2, top_y + rim_h)
        ctx.line_to(cx + bottom_w / 2, base_y - pot_h * 0.05)
        ctx.curve_to(cx + bottom_w / 2, base_y, cx + bottom_w / 2 - pot_w * 0.05, base_y, cx + bottom_w / 2 - pot_w * 0.08, base_y)
        ctx.line_to(cx - bottom_w / 2 + pot_w * 0.08, base_y)
        ctx.curve_to(cx - bottom_w / 2 + pot_w * 0.05, base_y, cx - bottom_w / 2, base_y, cx - bottom_w / 2, base_y - pot_h * 0.05)
        ctx.close_path()

    # 몸통
    body = cairo.LinearGradient(left, 0, right, 0)
    body.add_color_stop_rgb(0.0, 0.90, 0.60, 0.44)
    body.add_color_stop_rgb(0.45, 0.82, 0.50, 0.34)
    body.add_color_stop_rgb(1.0, 0.66, 0.35, 0.24)
    body_path()
    ctx.set_source(body)
    ctx.fill_preserve()
    ctx.save()
    ctx.clip()
    for _ in range(14):                  # 수채 번짐
        bx, by = rng.uniform(left, right), rng.uniform(top_y + rim_h, base_y)
        ctx.save()
        ctx.translate(bx, by)
        ctx.scale(rng.uniform(0.5, 1.3), rng.uniform(0.3, 0.8))
        ctx.arc(0, 0, pot_w * rng.uniform(0.10, 0.22), 0, 2 * math.pi)
        ctx.restore()
        ctx.set_source_rgba(*rng.choice([(0.95, 0.68, 0.52), (0.62, 0.32, 0.22)]), 0.10)
        ctx.fill()
    shade = cairo.LinearGradient(0, top_y + rim_h, 0, top_y + rim_h + pot_h * 0.12)
    shade.add_color_stop_rgba(0, 0.45, 0.22, 0.14, 0.55)
    shade.add_color_stop_rgba(1, 0.45, 0.22, 0.14, 0.0)
    ctx.rectangle(left, top_y + rim_h, pot_w, pot_h * 0.12)
    ctx.set_source(shade)
    ctx.fill()
    ctx.restore()
    ctx.set_source_rgba(0.45, 0.22, 0.14, 0.55)
    body_path()
    ctx.set_line_width(max(0.8, pot_w * 0.006))
    ctx.stroke()

    # 테두리 띠: 위쪽 가장자리는 입구 타원의 앞쪽 호
    def rim_path():
        ctx.move_to(left, top_y)
        ctx.curve_to(left, top_y + ry * 1.45, right, top_y + ry * 1.45, right, top_y)
        ctx.line_to(right, top_y + rim_h)
        ctx.curve_to(right, top_y + rim_h + ry * 0.55, left, top_y + rim_h + ry * 0.55, left, top_y + rim_h)
        ctx.close_path()

    rim = cairo.LinearGradient(left, 0, right, 0)
    rim.add_color_stop_rgb(0.0, 0.94, 0.65, 0.48)
    rim.add_color_stop_rgb(0.5, 0.86, 0.55, 0.38)
    rim.add_color_stop_rgb(1.0, 0.70, 0.38, 0.27)
    rim_path()
    ctx.set_source(rim)
    ctx.fill_preserve()
    ctx.set_source_rgba(0.45, 0.22, 0.14, 0.55)
    ctx.set_line_width(max(0.8, pot_w * 0.006))
    ctx.stroke()
    ctx.move_to(left + pot_w * 0.03, top_y + rim_h * 0.25)
    ctx.curve_to(left + pot_w * 0.30, top_y + rim_h * 0.55, right - pot_w * 0.30, top_y + rim_h * 0.55, right - pot_w * 0.03, top_y + rim_h * 0.25)
    ctx.set_source_rgba(1.0, 0.86, 0.72, 0.30)
    ctx.set_line_width(max(1.0, pot_w * 0.012))
    ctx.stroke()


def cream_opening(pot_w):
    """크림 화분의 입구 지름. 배가 가장 넓은 곳이 pot_w 라 입구는 그보다 좁다."""
    return pot_w * 0.86


def cream_pot(ctx, cx, base_y, pot_w, pot_h):
    """마지막 단계용: 입구가 살짝 좁고 배가 둥근 크림색 도자기 화분 (2026-12-15 사진 참고)."""
    top_y = base_y - pot_h
    op = cream_opening(pot_w)
    ry = op * 0.065
    belly_y = top_y + pot_h * 0.42
    bot_w = pot_w * 0.62
    left, right = cx - pot_w / 2, cx + pot_w / 2

    def body_path():
        ctx.move_to(cx - op / 2, top_y)
        ctx.curve_to(cx - op / 2, top_y + ry * 1.45, cx + op / 2, top_y + ry * 1.45, cx + op / 2, top_y)
        ctx.curve_to(cx + pot_w * 0.50, top_y + pot_h * 0.10, right, belly_y - pot_h * 0.20, right, belly_y)
        ctx.curve_to(right, belly_y + pot_h * 0.30, cx + bot_w / 2 + pot_w * 0.04, base_y - pot_h * 0.02, cx + bot_w / 2 - pot_w * 0.06, base_y)
        ctx.line_to(cx - bot_w / 2 + pot_w * 0.06, base_y)
        ctx.curve_to(cx - bot_w / 2 - pot_w * 0.04, base_y - pot_h * 0.02, left, belly_y + pot_h * 0.30, left, belly_y)
        ctx.curve_to(left, belly_y - pot_h * 0.20, cx - pot_w * 0.50, top_y + pot_h * 0.10, cx - op / 2, top_y)
        ctx.close_path()

    clay = POT_STYLE == "clay"
    pal = ((0.80, 0.56, 0.40), (0.90, 0.68, 0.52), (0.82, 0.58, 0.42), (0.60, 0.38, 0.27)) if clay else \
          ((0.93, 0.91, 0.87), (0.96, 0.94, 0.91), (0.93, 0.91, 0.87), (0.80, 0.77, 0.72))
    body = cairo.LinearGradient(left, 0, right, 0)
    for at, c in zip((0.0, 0.22, 0.62, 1.0), pal):
        body.add_color_stop_rgb(at, *c)
    body_path()
    ctx.set_source(body)
    ctx.fill_preserve()
    ctx.save()
    ctx.clip()
    floor = cairo.LinearGradient(0, base_y - pot_h * 0.28, 0, base_y)     # 바닥으로 갈수록 살짝 어둡게
    floor.add_color_stop_rgba(0, 0.45, 0.40, 0.34, 0.0)
    floor.add_color_stop_rgba(1, 0.45, 0.40, 0.34, 0.30)
    ctx.rectangle(left, base_y - pot_h * 0.28, pot_w, pot_h * 0.28)
    ctx.set_source(floor)
    ctx.fill()
    under = cairo.LinearGradient(0, top_y, 0, top_y + pot_h * 0.16)       # 입구 아래 그림자
    under.add_color_stop_rgba(0, 0.45, 0.40, 0.34, 0.22)
    under.add_color_stop_rgba(1, 0.45, 0.40, 0.34, 0.0)
    ctx.rectangle(left, top_y, pot_w, pot_h * 0.16)
    ctx.set_source(under)
    ctx.fill()
    ctx.restore()
    if not clay:                                     # 무광 도자기의 아주 고운 점 결
        ctx.save()
        body_path()
        ctx.clip()
        grng = random.Random(9)
        for _ in range(260):
            ctx.arc(grng.uniform(left, right), grng.uniform(top_y, base_y), pot_w * grng.uniform(0.002, 0.005), 0, 2 * math.pi)
            ctx.set_source_rgba(*grng.choice([(0.55, 0.50, 0.44), (1.0, 1.0, 0.98)]), 0.14)
            ctx.fill()
        ctx.restore()
    if clay:                                         # 황토 항아리의 잔 얼룩
        ctx.save()
        body_path()
        ctx.clip()
        grng = random.Random(5)
        for _ in range(160):
            ctx.arc(grng.uniform(left, right), grng.uniform(top_y, base_y), pot_w * grng.uniform(0.004, 0.012), 0, 2 * math.pi)
            ctx.set_source_rgba(*grng.choice([(0.55, 0.33, 0.22), (0.96, 0.78, 0.64)]), 0.22)
            ctx.fill()
        ctx.restore()
    ctx.set_source_rgba(*((0.45, 0.25, 0.16, 0.45) if clay else (0.50, 0.46, 0.40, 0.40)))
    body_path()
    ctx.set_line_width(max(0.8, pot_w * 0.005))
    ctx.stroke()
    ctx.move_to(cx - op / 2 + op * 0.04, top_y + ry * 0.55)             # 입구 앞 가장자리의 밝은 선
    ctx.curve_to(cx - op * 0.25, top_y + ry * 1.15, cx + op * 0.25, top_y + ry * 1.15, cx + op / 2 - op * 0.04, top_y + ry * 0.55)
    ctx.set_source_rgba(1.0, 0.92, 0.84, 0.45) if clay else ctx.set_source_rgba(1.0, 1.0, 1.0, 0.20)
    ctx.set_line_width(max(1.0, pot_w * 0.008))
    ctx.stroke()


def soil(ctx, cx, top_y, pot_w, moss=False):
    if moss and POT_STYLE == "clay":
        moss = False
        pot_w = cream_opening(pot_w)
    if moss:
        op = cream_opening(pot_w)
        ry = op * 0.065
        ctx.save()
        ctx.translate(cx, top_y)
        ctx.scale(1.0, ry / (op / 2) * 1.45)
        ctx.arc(0, 0, op / 2, 0, 2 * math.pi)       # 도자기 입구 안쪽 벽
        ctx.restore()
        ctx.set_source_rgb(0.86, 0.84, 0.80)
        ctx.fill()
        mrng = random.Random(77)
        ctx.save()
        ctx.translate(cx, top_y + ry * 0.12)
        ctx.scale(1.0, ry / (op / 2) * 1.30)
        ctx.arc(0, 0, op / 2 * 0.95, 0, 2 * math.pi)
        ctx.restore()
        ctx.set_source_rgb(0.33, 0.41, 0.19)
        ctx.fill_preserve()
        ctx.save()
        ctx.clip()
        for _ in range(70):                          # 이끼 얼룩
            ctx.arc(cx + mrng.uniform(-op / 2, op / 2), top_y + mrng.uniform(-ry * 0.6, ry * 1.5), op * mrng.uniform(0.012, 0.04), 0, 2 * math.pi)
            ctx.set_source_rgba(*mrng.choice([(0.42, 0.52, 0.22), (0.27, 0.34, 0.15), (0.50, 0.58, 0.28)]), 0.55)
            ctx.fill()
        ctx.restore()
        return
    ry = pot_w * 0.060
    ctx.save()
    ctx.translate(cx, top_y)
    ctx.scale(1.0, ry / (pot_w / 2) * 1.45 / 1.0)
    ctx.arc(0, 0, pot_w / 2 * 0.985, 0, 2 * math.pi)
    ctx.restore()
    ctx.set_source_rgb(0.30, 0.20, 0.14)
    ctx.fill()


def make_stage(stage, n=None, s=None, trunk_len=0.25, leaf_share=0.135, gap_scale=1.0, top_pad=0.55, cream=None, spread_scale=1.0, aspect_scale=1.0):
    """기본값은 40단계 그림. 거대 시안(make_olive_giant_mock.py)은 n·s·줄기·잎 크기·잎 간격을 직접 정한다."""
    n = stage + 1 if n is None else n
    s = scale_of(stage) if s is None else s
    ps = s ** POT_GROWTH
    H = BASE_HEIGHT_PX * s
    pot_w, pot_h = POT_BODY_PX * ps, POT_HEIGHT_PX * ps
    avail = H - pot_h + pot_h * 0.12      # 입구 안으로 들어간 만큼 더 쓴다
    leaf_full = avail * leaf_share
    leaf_aspect = (0.145 + 0.34 * max(0.0, 1.0 - (n - 2) / 7.0)) * aspect_scale

    rng = random.Random(1000 + n)
    tree = build_tree(7, trunk_len)
    scale_tree = avail - leaf_full * top_pad   # 뼈대가 1.0(높이)일 때의 픽셀 높이

    # 폭: 다 자란 뼈대의 가장 넓은 곳 + 잎
    xs = []
    for b in tree:
        g = b.growth(n) if b.depth else max(0.06 + 0.94 * b.growth(n), 0.0)
        for x, _ in b.pts:
            xs.append(abs(x))
    ext = 0.0
    for b in tree:
        g = max(0.06 + 0.94 * b.growth(n), 0.0) if b.depth == 0 else b.growth(n)
        if g <= 0:
            continue
        for i in range(0, 61):
            x, _, _ = b.at(i / 60.0 * g)
            ext = max(ext, abs(x))
    half = max(pot_w * 0.60, ext * X_SQUEEZE * scale_tree + leaf_full * 1.05)
    W = 2 * half
    k = min(1.0, MAX_PX / H)
    surf = cairo.ImageSurface(cairo.FORMAT_ARGB32, int(math.ceil(W * k)), int(round(H * k)))
    ctx = cairo.Context(surf)
    ctx.scale(k, k)
    cx = half
    base_y = H
    rim_y = base_y - pot_h

    if cream is None:
        cream = stage >= STAGES - CREAM_POT_STAGES
    soil(ctx, cx, rim_y, pot_w, moss=cream)

    trunk_thick = 0.45 + 0.55 * ease(n / 28.0)

    def pos(b, t):
        x, y, a = b.at(t)
        return cx + x * X_SQUEEZE * scale_tree, rim_y + pot_h * 0.10 + y * scale_tree, a

    ctx.set_line_cap(cairo.LINE_CAP_ROUND)
    ctx.set_line_join(cairo.LINE_JOIN_ROUND)
    leaves, sites = [], []
    for b in sorted(tree, key=lambda q: q.depth):
        g = b.growth(n)
        if b.depth == 0:
            g = 0.06 + 0.94 * g
        if g <= 0.001:
            continue
        steps = 18
        px = [pos(b, g * i / steps) for i in range(steps + 1)]
        base_w = b.width * scale_tree * (trunk_thick if b.depth < 2 else lerp(0.6, 1.0, ease((n - b.start) / 14.0)))
        for i in range(steps):
            u = i / steps
            wd = max(1.4, base_w * lerp(1.0, 0.55, u))
            (x0, y0, _), (x1, y1, _) = px[i], px[i + 1]
            ctx.move_to(x0, y0)
            ctx.line_to(x1, y1)
            ctx.set_source_rgb(0.40, 0.30, 0.23)
            ctx.set_line_width(wd)
            ctx.stroke()
            ctx.move_to(x0 - wd * 0.18, y0)
            ctx.line_to(x1 - wd * 0.18, y1)
            ctx.set_source_rgba(0.68, 0.56, 0.44, 0.65)
            ctx.set_line_width(max(0.8, wd * 0.26))
            ctx.stroke()

        # 잎 마디: 마주나기 한 쌍씩
        gap = 0.098 * gap_scale / max(b.length, 1e-6)
        t = 0.30 if b.depth == 0 else 0.22
        node_idx = 0
        while t <= g + 1e-6:
            x, y, a = pos(b, t)
            if b.depth == 0:
                drop_n = 15 + 8 * (1 - clip((t - 0.2) / 0.8))
                keep = 1.0 - ease((n - drop_n) / 4.0)
            else:
                keep = 1.0
            ripe_in = clip((g - t) / 0.28)
            size = (0.45 + 0.55 * ripe_in) * keep
            if size > 0.05:
                for sd in (-1, 1):
                    spread = (0.95 if b.depth < 3 else 0.80) * spread_scale
                    leaves.append((y, x, y, a + sd * (spread + rng.uniform(-0.12, 0.12)),
                                   leaf_full * size * rng.uniform(0.86, 1.08), 1.0 - ripe_in))
            if b.depth >= 3 and node_idx % 2 == 1:
                sites.append((x, y, a))
            t += gap
            node_idx += 1
        # 가지 끝 잎(자라는 중이면 지금 끝에)
        x, y, a = pos(b, g)
        tip_size = 0.62 + 0.30 * clip(g)
        if b.depth == 0 and n >= 20 and False:
            tip_size = 0
        leaves.append((y, x, y, a + rng.uniform(-0.12, 0.12), leaf_full * tip_size, 1.0 - clip(g)))
        if b.depth >= 3 and g >= 0.9:
            sites.append((x, y, a))

    # 잎은 아래에서 위로 겹쳐 그린다
    leaves.sort(key=lambda lf: lf[0], reverse=True)
    for _, x, y, ang, ln, young in leaves:
        draw_leaf(ctx, x, y, ang, ln, leaf_aspect, young, rng)

    # 꽃·열매
    flower_d, openness, fruit_d, fruit_size = season(n)
    srng = random.Random(77)
    for i, (x, y, a) in enumerate(sites):
        roll_f, roll_fruit, ripe_bias = srng.random(), srng.random(), srng.random()
        fx, fy = x + srng.uniform(-0.3, 0.3) * leaf_full, y + srng.uniform(-0.1, 0.35) * leaf_full
        if roll_f < flower_d:
            cluster = 3 + (i % 3)
            for j in range(cluster):
                ang = j / cluster * 2 * math.pi + i
                draw_flower(ctx, fx + math.cos(ang) * leaf_full * 0.16, fy + math.sin(ang) * leaf_full * 0.13,
                            leaf_full * 0.15, openness, srng)
        if roll_fruit < fruit_d and fruit_size > 0:
            count = 2 if (i % 3 != 0) else 1
            for j in range(count):
                ripe = clip((n - 36.5 + (ripe_bias - 0.5) * 1.8 + j * 0.3) / 3.2)
                ox = fx + (j - 0.5) * leaf_full * 0.28
                oy = fy + leaf_full * (0.22 + 0.10 * j)
                draw_olive_fruit(ctx, ox, oy, leaf_full * 0.30 * fruit_size, srng.uniform(-0.25, 0.25), ripe)

    if cream:
        cream_pot(ctx, cx, base_y, pot_w, pot_h)
    else:
        terracotta_pot(ctx, cx, base_y, pot_w, pot_h, rng)

    surf.flush()
    w, h = surf.get_width(), surf.get_height()
    img = Image.frombuffer("RGBA", (w, h), bytes(surf.get_data()), "raw", "BGRA", 0, 1)
    calm_y = int(rim_y * k) if cream else None      # 도자기는 종이 결 잡음을 줄여 매끈하게
    return paper(img, int(n) if float(n).is_integer() else int(n * 4), calm_y)


def paper(img, n, calm_y=None):
    """수채화 종이 결: 색을 아주 살짝 흔들고 가장자리를 부드럽게."""
    rgba = np.asarray(img).astype(np.float32)
    h, w = rgba.shape[:2]
    rs = np.random.RandomState(n)
    low = Image.fromarray((rs.rand(max(2, h // 24), max(2, w // 24)) * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC)
    grain = Image.fromarray((rs.rand(h, w) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(0.8))
    noise = (np.asarray(low).astype(np.float32) / 255 - 0.5) * 0.07 + (np.asarray(grain).astype(np.float32) / 255 - 0.5) * 0.05
    if calm_y is not None:
        noise[calm_y:, :] *= 0.25
    rgba[..., :3] = np.clip(rgba[..., :3] * (1.0 + noise[..., None]), 0, 255)
    out = Image.fromarray(rgba.astype(np.uint8), "RGBA")
    alpha = out.getchannel("A").filter(ImageFilter.GaussianBlur(0.5))
    out.putalpha(alpha)
    return out


def main():
    sheet_only = "--sheet" in sys.argv
    images = []
    first = int(sys.argv[sys.argv.index("--from") + 1]) if "--from" in sys.argv else 0
    for i in range(STAGES):
        if i < first and not sheet_only:
            continue
        img = make_stage(i)
        images.append(img)
        if not sheet_only:
            path = RES / f"olive_stage_{i:02d}.webp"
            img.save(path, "WEBP", quality=90, method=6)
            print(path.name, img.size, f"scale={scale_of(i):.3f}", f"{path.stat().st_size // 1024}KB")
    cols, cell_h, cell_w = 8, 420, 250
    rows = (STAGES + cols - 1) // cols
    sheet = Image.new("RGB", (cols * cell_w, rows * cell_h), (252, 250, 245))
    for i, img in enumerate(images):
        # 시안처럼 화분 크기가 같게 보이도록 화분 폭을 맞춰 줄인다
        r = (cell_w * 0.46) / (POT_BODY_PX * scale_of(i) ** POT_GROWTH * min(1.0, MAX_PX / (BASE_HEIGHT_PX * scale_of(i))))
        tile = img.resize((max(1, int(img.width * r)), max(1, int(img.height * r))), Image.LANCZOS)
        x = (i % cols) * cell_w + (cell_w - tile.width) // 2
        y = (i // cols) * cell_h + cell_h - 20 - tile.height
        sheet.paste(tile, (x, y), tile)
    sheet.save("/tmp/olive_sheet.png")
    print("sheet", sheet.size)


if __name__ == "__main__":
    main()
