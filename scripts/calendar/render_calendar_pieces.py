"""달력 판에 놓는 나무 조각을 3D 로 만들어 실사 렌더링한다 (Blender Cycles, 2026-12-22).

  day_disc_1..3.webp   날짜 조각 (흰 나무 원판)        day_disc_today.webp   오늘 (호두나무 원판)
  day_ring.webp        특별한 날을 두르는 호두나무 링      day_hole.webp         날짜가 없는 칸의 작은 구멍
  piece_<이름>.webp     특별한 날·명절 조각: 케이크, 반지, 젖병, 강아지, 고양이, 별, 하트, 사탕, 트리, 복주머니, 보름달, 바람개비, 호박

모양은 모두 이 파일의 좌표로 만들었다. 사진·AI 그림은 쓰지 않는다. 빛은 판과 같은 왼쪽 위.
사용: python scripts/calendar/render_calendar_pieces.py <임시폴더> [이름 ...] [--quick]   (저장소 루트에서)
"""
import math
import os
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "record"))
from render_record_boards import camera, disc, turned  # noqa: E402
from render_props import save, shade_only  # noqa: E402
from render_room import (  # noqa: E402
    add, catcher, lathe, light, material, mesh_object, over, ramp, reset, rounded, shoot, world, Tubes)

COMMON = "core/designsystem/src/main/res/drawable-nodpi"      # 선반 위 작은 달력도 같은 조각을 쓴다


def lamp(size):
    world(0.62)
    d = size * 3.0
    light("AREA", (-d * 0.62, -d * 0.74, d * 0.70), (0, 0, 0), 10.5 * d * d, d * 0.45)


def shot(tmp, name, side, scale, build, back=0.0, strength=0.62, quality=93, samples=160):
    """가로세로 side 단위 그림 한 장. build() 가 벽면(y = back)에 붙은 물체를 만든다."""
    px = round(side * scale)
    layers = []
    for cast in (False, True):
        sc = reset()
        camera(sc, px, px, scale)
        build()
        if cast:
            catcher((-300, back, -300), (300, back + 2, 300))
        lamp(side * 0.6)
        layers.append(shoot(sc, f"{tmp}/{name}_{int(cast)}.png", samples if not cast else 96))
    rim = side * scale * 0.10
    save(COMMON, f"{name}.webp", over(layers[0], shade_only(layers[1], strength, 0.08, (rim, rim))), quality)


# ---------------------------------------------------------------- 날짜 조각 (칸 폭 = 46 단위)

def discs(tmp):
    for i in range(1, 4):
        shot(tmp, f"day_disc_{i}", 50, 3.4, lambda: disc("d", 17.4, 5.2, 1.3, turned("w", (0.95, 0.865, 0.735), (0.76, 0.625, 0.455), 0.30, i + 30, 0.55)))
    shot(tmp, "day_disc_today", 50, 3.4, lambda: disc("d", 17.4, 5.2, 1.3, turned("w", (0.30, 0.150, 0.070), (0.135, 0.060, 0.026), 0.30, 44, 0.50)))

    def ring():
        ob = lathe("ring", rounded([(18.3, 0), (18.3, 3.4), (22.2, 3.4), (22.2, 0)], 0.9, 6), turned("r", (0.27, 0.130, 0.060), (0.125, 0.054, 0.024), 0.5, 12, 0.48), 128)
        ob.rotation_euler = (math.pi / 2, 0, 0)
    shot(tmp, "day_ring", 58, 3.4, ring)

    def hole():
        ob = lathe("h", [(0.01, 0.05), (1.25, 0.05), (1.5, 0.12), (1.5, 0)], paint("h", (0.075, 0.038, 0.018)), 40)
        ob.rotation_euler = (math.pi / 2, 0, 0)
    shot(tmp, "day_hole", 8, 6, hole, strength=0.2)


# ---------------------------------------------------------------- 칠한 나무 조각 (20 단위 안팎)

def paint(name, color, rough=0.62):
    """나무에 칠한 무광 물감: 결이 아주 옅게 비친다."""
    m, nt, out = material(name)
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    mp = add(nt, "ShaderNodeMapping", {"Vector": co, "Scale": (0.5, 1, 3.2)}).outputs[0]
    n = add(nt, "ShaderNodeTexNoise", {"Vector": mp, "Scale": 0.8, "Detail": 5.0, "Roughness": 0.6}).outputs[0]
    b = add(nt, "ShaderNodeBsdfPrincipled", {
        "Base Color": ramp(nt, n, [(0.30, tuple(c * 0.80 for c in color)), (0.65, color)]), "Roughness": rough, "Specular IOR Level": 0.25,
        "Normal": add(nt, "ShaderNodeBump", {"Strength": 0.25, "Distance": 0.10, "Height": n}).outputs[0]})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


def cut(points, front, thick, color, bevel=0.35, rough=0.62):
    """점들을 이은 판. 앞면이 y = -front, 두께 thick."""
    area = sum(x0 * z1 - x1 * z0 for (x0, z0), (x1, z1) in zip(points, points[1:] + points[:1]))
    p = points if area > 0 else points[::-1]
    n = len(p)
    v = [(x, -front, z) for x, z in p] + [(x, -front + thick, z) for x, z in p]
    f = [tuple(range(n)), tuple(range(n, 2 * n))[::-1]] + [(i, n + i, n + (i + 1) % n, (i + 1) % n) for i in range(n)]
    ob = mesh_object("cut", v, f, paint("p", color, rough), smooth=False)
    b = ob.modifiers.new("b", "BEVEL")
    b.width, b.segments, b.limit_method, b.angle_limit = bevel, 4, "ANGLE", 0.9
    return ob


def oval(cx, cz, rx, rz=None, n=48, a0=0, a1=360, tilt=0):
    rz = rz or rx
    c, s = math.cos(math.radians(tilt)), math.sin(math.radians(tilt))
    pts = [(rx * math.cos(t), rz * math.sin(t)) for t in np.radians(np.linspace(a0, a1, n, endpoint=(a1 - a0) < 360))]
    return [(cx + x * c - z * s, cz + x * s + z * c) for x, z in pts]


def bar(cx, cz, w, h, r=0.8):
    p = []
    for sx, sz, a in ((1, 1, 0), (-1, 1, 90), (-1, -1, 180), (1, -1, 270)):
        p += oval(cx + sx * (w / 2 - r), cz + sz * (h / 2 - r), r, n=7, a0=a, a1=a + 90)
    return p


def soft(points, r, seg=5):
    """모서리를 둥글린 다각형."""
    q = rounded(points + [points[0], points[1]], r, seg)[1:-1]
    return q


def line(points, front, radius, color):
    t = Tubes()
    from mathutils import Vector
    t.add([Vector((x, -front, z)) for x, z in points], [radius] * len(points), 10)
    mesh_object("line", t.v, t.f, paint("l", color))


INK, CREAM, WHITE = (0.055, 0.026, 0.014), (0.88, 0.76, 0.58), (0.90, 0.86, 0.78)
RED, PINK, GOLD = (0.50, 0.052, 0.036), (0.80, 0.36, 0.33), (0.80, 0.46, 0.10)
GREEN, BROWN, BLUE = (0.085, 0.215, 0.105), (0.20, 0.090, 0.040), (0.17, 0.33, 0.47)


def face(cx, cz, gap, front, eye=0.62, smile=1.3):
    for s in (-1, 1):
        cut(oval(cx + s * gap, cz, eye, n=20), front, 0.35, INK, 0.1)
    line(oval(cx, cz - 0.9, smile, smile * 0.8, n=12, a0=205, a1=335), front - 0.1, 0.24, INK)


def cake():
    cut(bar(0, -5.6, 18, 8.4, 1.4), 3.4, 3.4, CREAM)
    cut(bar(0, 1.4, 12.4, 6.6, 1.2), 3.4, 3.4, CREAM)
    for cx, cz, w, k in ((0, -2.6, 18.2, 6), (0, 3.6, 12.6, 4)):
        top = [(cx + w / 2, cz + 1.5), (cx - w / 2, cz + 1.5)]
        drip = []
        step = w / k
        for i in range(k):
            x = cx - w / 2 + step * (i + 0.5)
            drip += oval(x, cz - (0.4 if i % 2 else -0.3), step / 2, 1.5, n=9, a0=180, a1=360)
        cut(top + drip, 4.1, 1.2, PINK, 0.25)
    cut(bar(0, 6.9, 1.7, 4.6, 0.4), 3.0, 1.7, WHITE, 0.2)
    cut([(0, 12.0), (-1.1, 10.4), (-0.8, 9.4), (0, 9.1), (0.8, 9.4), (1.1, 10.4)], 3.0, 1.2, (0.90, 0.45, 0.06), 0.25)
    for x in (-6, 0, 6):
        cut(oval(x, -7.4, 0.95, n=20), 3.9, 0.8, RED, 0.2)


def rings():
    for cx, cz, y in ((-3.9, -1.6, 0), (3.9, -1.6, 1.4)):
        ob = lathe("band", rounded([(5.2, 0), (5.2, 2.4), (7.0, 2.4), (7.0, 0)], 0.7, 6), paint("g", (0.85, 0.52, 0.13), 0.30), 96)
        ob.rotation_euler, ob.location = (math.pi / 2, 0, 0), (cx, -y, cz)
    cut([(3.9, 5.0), (0.9, 8.2), (2.1, 10.2), (5.7, 10.2), (6.9, 8.2)], 4.4, 2.8, (0.62, 0.78, 0.86), 0.3, 0.25)


def bottle():
    cut(bar(0, -4.0, 10.4, 13.2, 2.6), 3.6, 3.6, WHITE)
    cut(bar(0, -5.9, 8.0, 7.4, 1.6), 4.1, 0.9, (0.93, 0.80, 0.56), 0.25)
    cut(bar(0, 4.1, 9.0, 3.2, 0.9), 4.2, 4.2, (0.42, 0.60, 0.66))
    cut([(-3.0, 5.7), (-2.6, 7.6), (-1.5, 8.6), (-1.5, 10.0), (-0.7, 11.0), (0.7, 11.0), (1.5, 10.0), (1.5, 8.6), (2.6, 7.6), (3.0, 5.7)], 3.4, 3.0, (0.83, 0.50, 0.30), 0.5)
    for z in (-3.6, -5.8, -8.0):
        cut(bar(2.7, z, 2.2, 0.55, 0.2), 4.4, 0.5, INK, 0.08)


def dog():
    cut(oval(0, 0, 8.0, 7.6), 3.4, 3.4, (0.72, 0.42, 0.19))
    for s in (-1, 1):
        cut(oval(s * 7.6, 0.6, 3.0, 6.4, tilt=s * 14), 4.2, 3.2, BROWN)
    cut(oval(0, -3.0, 4.4, 3.6), 4.0, 1.0, CREAM, 0.3)
    cut(oval(0, -1.5, 1.6, 1.1, n=24), 4.7, 1.0, INK, 0.25)
    for s in (-1, 1):
        cut(oval(s * 3.1, 2.2, 0.95, n=20), 3.8, 0.6, INK, 0.12)
    line(oval(0, -3.0, 1.7, 1.3, n=12, a0=200, a1=340), 4.05, 0.26, INK)


def cat():
    cut(oval(0, -0.8, 8.4, 7.2), 3.4, 3.4, (0.42, 0.40, 0.385))
    for s in (-1, 1):
        cut(soft([(s * 7.8, 9.0), (s * 1.6, 5.0), (s * 7.9, 0.0)], 0.7), 3.2, 3.2, (0.42, 0.40, 0.385))
        cut(soft([(s * 6.7, 7.0), (s * 3.4, 4.8), (s * 6.7, 2.4)], 0.4), 3.6, 0.6, PINK, 0.15)
        cut(oval(s * 3.4, 0.4, 1.05, 1.3, n=20), 3.8, 0.6, INK, 0.12)
        for dz, a in ((-2.2, 6), (-3.6, -8)):
            line([(s * 4.2, dz), (s * 8.6, dz + math.tan(math.radians(a)) * 4.4)], 3.55, 0.17, WHITE)
    cut([(0, -2.9), (-1.0, -1.7), (1.0, -1.7)], 4.0, 0.8, PINK, 0.15)
    for s in (-1, 1):
        line(oval(s * 1.1, -3.1, 1.1, 1.0, n=10, a0=190, a1=350), 3.5, 0.22, INK)


def star():
    p = [(math.cos(a) * r, math.sin(a) * r) for i in range(10) for a, r in [(math.pi / 2 + i * math.pi / 5, 10.2 if i % 2 == 0 else 5.6)]]
    cut(soft(p, 1.1), 3.4, 3.4, (0.86, 0.55, 0.12))
    face(0, 0.4, 2.1, 3.7)


def heart():
    p = [(16 * math.sin(t) ** 3 * 0.60, (13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t)) * 0.60 + 1) for t in np.linspace(0, 2 * math.pi, 64, endpoint=False)]
    cut(p, 3.8, 3.8, (0.56, 0.060, 0.045), 0.9)


def candy():
    for s in (-1, 1):
        cut(soft([(s * 4.8, 0), (s * 11.2, 4.8), (s * 9.7, 0), (s * 11.2, -4.8)], 0.5), 2.6, 2.4, (0.83, 0.52, 0.52))
    cut(oval(0, 0, 6.4), 4.2, 4.2, WHITE, 0.9)
    for k in range(5):
        a = k * 72
        arc = oval(0, 0, 5.6, n=8, a0=a, a1=a + 34)
        inner = oval(0, 0, 1.1, n=5, a0=a + 50, a1=a + 70)[::-1]
        cut(arc + inner, 4.55, 0.6, (0.46, 0.66, 0.62), 0.12)


def tree():
    cut(bar(0, -9.2, 3.4, 4.2, 0.5), 2.8, 2.8, BROWN)
    for i, (z, w) in enumerate(((-7.6, 17.6), (-2.4, 14.0), (2.6, 10.4))):
        cut(soft([(-w / 2, z), (w / 2, z), (0, z + 8.6)], 1.0), 3.2 + i * 0.5, 3.0, GREEN)
    for x, z, c, y in ((-4.2, -5.7, RED, 3.7), (3.4, -5.0, GOLD, 3.7), (0.2, -0.8, WHITE, 4.2), (-2.6, 0.6, GOLD, 4.2), (2.0, 4.6, RED, 4.7)):
        cut(oval(x, z, 1.05, n=20), y, 0.9, c, 0.25)
    p = [(math.cos(a) * r, 11.0 + math.sin(a) * r) for i in range(10) for a, r in [(math.pi / 2 + i * math.pi / 5, 2.6 if i % 2 == 0 else 1.2)]]
    cut(p, 4.6, 1.6, GOLD, 0.2)


def pouch():
    body = [(-2.6, 3.4), (-6.4, 0.6), (-8.8, -4.0), (-7.6, -8.4), (-3.6, -10.4), (3.6, -10.4), (7.6, -8.4), (8.8, -4.0), (6.4, 0.6), (2.6, 3.4)]
    cut(soft(body, 2.2, 7), 3.8, 3.8, RED, 0.8)
    cut(soft([(-2.4, 3.6), (-6.2, 9.4), (-3.0, 8.6), (0, 10.4), (3.0, 8.6), (6.2, 9.4), (2.4, 3.6)], 0.7), 3.2, 3.0, RED)
    cut(bar(0, 3.5, 6.6, 2.0, 0.9), 4.4, 4.0, GOLD, 0.4)
    cut(oval(0, -4.6, 3.5), 4.3, 0.9, GOLD, 0.25)
    cut(oval(0, -4.6, 2.3), 4.6, 0.6, RED, 0.2)
    for s in (-1, 1):
        line([(0, 3.2), (s * 1.6, 1.0), (s * 2.4, -0.4)], 4.6, 0.42, GOLD)


def moon():
    cut(oval(0, 0.8, 9.0), 3.4, 3.4, (0.90, 0.66, 0.22), 0.6)
    for x, z, r in ((3.6, 4.6, 1.5), (-4.8, 4.0, 1.1), (5.4, 0.6, 0.9)):
        cut(oval(x, z, r, n=24), 3.6, 0.4, (0.76, 0.50, 0.13), 0.12)
    face(-0.4, 0.8, 2.3, 3.7)
    cloud = oval(-5.0, -6.6, 3.0, n=14, a0=60, a1=250) + oval(5.4, -6.8, 2.7, n=14, a0=-70, a1=110) + oval(0.4, -5.2, 3.6, n=12, a0=30, a1=150)
    cut(cloud, 4.6, 1.8, WHITE, 0.4)


def pinwheel():
    cut(bar(0, -7.0, 1.6, 12.0, 0.5), 2.0, 1.6, (0.66, 0.44, 0.23))
    for k, c in enumerate((RED, GOLD, (0.16, 0.38, 0.33), BLUE)):
        a = math.radians(k * 90)
        p = [(0, 0), (-0.6, 9.0), (4.2, 8.8), (6.6, 5.4)]
        q = [(x * math.cos(a) - (z) * math.sin(a), x * math.sin(a) + z * math.cos(a) + 2.6) for x, z in p]
        cut(soft(q, 0.4), 3.2 + 0.25 * k, 1.6, c, 0.25)
    cut(oval(0, 2.6, 1.5, n=24), 4.8, 1.4, WHITE, 0.35)


def pumpkin():
    orange = (0.76, 0.27, 0.045)
    for x, w, y in ((-5.4, 4.4, 3.0), (5.4, 4.4, 3.0), (-2.6, 4.4, 3.6), (2.6, 4.4, 3.6), (0, 3.6, 4.2)):
        cut(oval(x, -1.6, w, 7.4), y, 3.0, orange, 0.9)
    cut(soft([(-1.4, 5.0), (-1.8, 8.6), (0.8, 9.6), (1.4, 5.0)], 0.5), 4.0, 2.2, GREEN)
    cut(oval(4.2, 6.6, 3.0, 1.6, tilt=20), 3.8, 1.2, GREEN, 0.3)


PIECES = {f.__name__: f for f in (cake, rings, bottle, dog, cat, star, heart, candy, tree, pouch, moon, pinwheel, pumpkin)}

if __name__ == "__main__":
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    for one in [a for a in sys.argv[2:] if not a.startswith("--")] or ["discs", *PIECES]:
        if one == "discs":
            discs(folder)
        else:
            shot(folder, f"piece_{one}", 28, 6, PIECES[one])
