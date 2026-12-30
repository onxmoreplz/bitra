"""기념일 구슬 장식장을 3D 로 렌더링한다 (Blender Cycles, 2026-12-29. 2026-12-30 오크 장을 벽을 파낸 칸으로 바꿈).

보관함의 벽감과 같은 회벽을 둥글게 파낸 칸들이다. 가구는 없다. 한 해의 구슬 서른 알이 다섯 칸 여섯 줄에 하나씩 앉고, 맨 위 넓은 칸은 생일 구슬의 자리다.
칸마다 앞 윗선에 작은 등이 숨어 있다. 구슬을 받은 칸만 등이 켜지도록 그림을 나눈다.

  bead_cabinet(_night).webp   등이 모두 꺼진 칸과 둘레의 벽
  bead_cabinet_lit.webp       등이 모두 켜진 칸. 앱은 받은 칸만 오려 겹친다

치수는 dp 이고 앱의 BeadCabinetArt.kt 와 같아야 한다. 끝에 앱이 쓸 자리(칸의 네 모서리, 구슬이 닿는 선)를 적어 준다.
사용: python3 scripts/main/render_bead_cabinet.py <임시폴더> [--quick]   (저장소 루트에서)
"""
import math
import os
import sys

import bpy
import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import render_alcove as alcove  # noqa: E402
import render_niche as niche  # noqa: E402
from render_props import ARCHIVE, camera, save  # noqa: E402
from render_room import box, mesh_object, reset, shoot  # noqa: E402

QUICK = "--quick" in sys.argv
WALL = (0.86, 0.855, 0.845)
LIGHT, DARK = (0.80, 0.745, 0.667), (0.50, 0.44, 0.375)      # 등이 켜진 칸과 꺼진 칸의 속. 꺼진 칸은 그늘에 잠긴다
U = 8.0                                    # 1단위 = 8dp
SCALE = 1.2 if QUICK else 2.5
WIDTH, HEIGHT = 412, 704                   # 그림 (dp)
LEFT, TOP = 33, 25                         # 첫 칸의 왼쪽 위 (dp)
INNER, CROWN = 346, 118                    # 칸들이 차지하는 폭, 생일 칸의 높이
DIVIDER, SHELF = 6.5, 15                   # 칸 사이의 벽
COLS, ROWS, OPENING = 5, 6, 68
ROUND, CROWN_ROUND = 8, 16                 # 칸 모서리의 둥글기
DEPTH = 8.4                                # 칸의 깊이 (단위)
SEAT = 4.0                                 # 구슬 가운데 (앞에서 안쪽으로)
DIST = 330
FACE = 0.0                                 # 벽의 앞면
EYE_DP = 269.6                             # 눈높이
CELL = (INNER - (COLS - 1) * DIVIDER) / COLS
CX = LEFT + INNER / 2


def X(dp): return (dp - CX) / U
def Z(dp): return (EYE_DP - dp) / U


def seen(x, y, z):
    """공간의 점이 그림에 찍히는 자리 (dp)."""
    k = DIST / (DIST + y)
    return CX + x * U * k, EYE_DP - z * U * k


def cells():
    """칸마다 (왼쪽, 위, 오른쪽, 아래) dp. 앞면 기준이고 첫 칸은 지붕 아래다."""
    x0, y0 = LEFT, TOP
    out = [(x0, y0, x0 + INNER, y0 + CROWN)]
    for r in range(ROWS):
        top = y0 + CROWN + SHELF + r * (OPENING + SHELF)
        out += [(x0 + c * (CELL + DIVIDER), top, x0 + c * (CELL + DIVIDER) + CELL, top + OPENING) for c in range(COLS)]
    return out


def rounded_cell(left, up, right, down, inset, radius, n=9):
    """칸의 둥근 네모 (x, z). 왼쪽 위부터 시계 방향."""
    r, pts = (radius - inset) / U, []
    x0, x1, z0, z1 = X(left + inset), X(right - inset), Z(up + inset), Z(down - inset)
    for cx, cz, start in ((x0 + r, z0 - r, 180), (x1 - r, z0 - r, 90), (x1 - r, z1 + r, 0), (x0 + r, z1 + r, -90)):
        pts += [(cx + r * math.cos(math.radians(start - 90 * i / n)), cz + r * math.sin(math.radians(start - 90 * i / n))) for i in range(n + 1)]
    return pts


def carved(mat, inner, front=FACE):
    """칸을 파낸 벽. 칸마다 둘레의 네모와 둥근 입구 사이를 면으로 잇고, 입구에서 안쪽 벽이 뒤로 들어간다."""
    v, f, walls = [], [], ([], [])
    half, gap = DIVIDER / 2, SHELF / 2
    for i, (left, up, right, down) in enumerate(cells()):
        crown, c, r = i == 0, (i - 1) % COLS, (i - 1) // COLS
        a = X(left - (0 if crown else half if c else 3)), X(right + (0 if crown else half if c < COLS - 1 else 3))
        a = (X(LEFT - 3), X(LEFT + INNER + 3)) if crown else a
        b = Z(up - (3 if crown else gap)), Z(down + (3 if r == ROWS - 1 and not crown else gap))
        hole = [rounded_cell(left, up, right, down, inset, CROWN_ROUND if crown else ROUND) for inset in (-1.1, -0.75, -0.3, 0.0)]      # 입구는 모를 살짝 굴렸다
        n = len(hole[0])
        side = n // 4
        corners = [(a[0], b[0]), (a[1], b[0]), (a[1], b[1]), (a[0], b[1])]
        edge = []
        for k, (x, z) in enumerate(hole[0]):
            q, along = k // side, (k % side) / (side - 1)
            cx, cz = corners[q]
            # 모서리의 앞 절반은 앞선 변, 뒤 절반은 다음 변에 닿는다
            edge.append(((cx, z) if along < 0.5 else (x, cz)) if q in (0, 2) else ((x, cz) if along < 0.5 else (cx, z)))
        at = len(v)
        loops = [(edge, front), (hole[0], front), (hole[1], front + 0.02), (hole[2], front + 0.07), (hole[3], front + 0.18), (hole[3], front + 1.0)]
        for loop, y in loops:
            v += [(x, y, z) for x, z in loop]
        for m in range(len(loops) - 1):
            f += [(at + m * n + k, at + m * n + (k + 1) % n, at + (m + 1) * n + (k + 1) % n, at + (m + 1) * n + k) for k in range(n)]
        for q in range(4):      # 네 귀에 남는 세모
            k = q * side + side // 2
            v.append((corners[q][0], front, corners[q][1]))
            f.append((at + k - 1, len(v) - 1, at + k))
        at = len(walls[0])
        walls[0].extend((x, y, z) for y in (front + 1.0, DEPTH) for x, z in hole[3])
        walls[1].extend((at + k, at + (k + 1) % n, at + (k + 1) % n + n, at + k + n) for k in range(n))
    mesh_object("face", v, f, mat, smooth=False)
    mesh_object("walls", *walls, inner, smooth=False)


def cabinet(lit):
    wall = niche.plaster("wall", WALL)
    inner = niche.plaster("inside", LIGHT if lit else DARK, 0.9)
    carved(wall, inner)
    x0, x1, up, down = X(LEFT - 3), X(LEFT + INNER + 3), Z(TOP - 3), Z(cells()[-1][3] + 3)
    for a, b in (((-300, up), (300, 300)), ((-300, -300), (300, down)), ((-300, down), (x0, up)), ((x1, down), (300, up))):
        corners = [(a[0], FACE, a[1]), (b[0], FACE, a[1]), (b[0], FACE, b[1]), (a[0], FACE, b[1])]
        mesh_object("around", corners, [(0, 1, 2, 3)], wall, smooth=False)
    box("back", (x0, DEPTH - 0.02, down - 1), (x1, DEPTH + 1, up + 1), inner, 0)
    if lit:
        for i, (left, up_, right, _) in enumerate(cells()):
            glow(left, up_, right, i == 0)


def glow(left, up, right, crown):
    """칸의 앞 윗선 뒤에 숨은 등."""
    data = bpy.data.lights.new("glow", "AREA")
    data.shape, data.size, data.size_y = "RECTANGLE", (right - left) / U * (0.45 if crown else 0.8), 0.5
    data.energy, data.color = (500 if crown else 170), (1, 0.91, 0.79)
    ob = bpy.data.objects.new("glow", data)
    ob.location = (X((left + right) / 2), 1.9, Z(up) - (1.6 if crown else 0.35))
    ob.rotation_euler = (math.radians(22), 0, 0)
    bpy.context.collection.objects.link(ob)


def take(tmp, name, lit, night, samples):
    sc = reset()
    sc.cycles.max_bounces = 8
    camera(sc, round(WIDTH * SCALE), round(HEIGHT * SCALE), U * SCALE, DIST, 0, EYE_DP * SCALE)
    cabinet(lit)
    alcove.room(night)
    img = shoot(sc, f"{tmp}/{name}.png", samples)[..., :3]
    return niche.melt(niche.neutral(img, *alcove.TIMES["_night" if night else ""][1]), SCALE)


def report():
    """앱에 옮겨 적을 자리."""
    for i, (left, up, right, down) in enumerate(cells()):
        if i in (0, 1, 2, 5, 6, 26, 30):
            x, y = seen(X((left + right) / 2), SEAT, Z(down))
            print(f"cell {i}: {left:.1f} {up:.1f} {right:.1f} {down:.1f}  seat {x:.1f} {y:.1f}")


if __name__ == "__main__":
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    report()
    for name, lit, night, samples in (("bead_cabinet", False, False, 72), ("bead_cabinet_night", False, True, 48), ("bead_cabinet_lit", True, False, 96)):
        save(folder if QUICK else ARCHIVE, f"{name}.webp", take(folder, name, lit, night, samples), 92)
