"""기념일 구슬 장식장을 3D 로 렌더링한다 (Blender Cycles, 2026-12-29).

벽에 거는 둥근 지붕의 호두나무 장. 한 해의 구슬 서른 알이 다섯 칸 여섯 줄에 하나씩 앉고, 지붕 아래 넓은 칸은 생일 구슬의 자리다.
칸마다 앞 윗선에 작은 등이 숨어 있다. 구슬을 받은 칸만 등이 켜지도록 그림을 두 장으로 나눈다.

  bead_cabinet.webp       등이 모두 꺼진 장과 벽에 진 그림자
  bead_cabinet_lit.webp   등이 모두 켜진 장. 앱은 받은 칸만 오려 겹친다

치수는 dp 이고 앱의 BeadCabinetArt.kt 와 같아야 한다. 끝에 앱이 쓸 자리(칸의 네 모서리, 구슬이 닿는 선)를 적어 준다.
사용: python3 scripts/main/render_bead_cabinet.py <임시폴더> [--quick]   (저장소 루트에서)
"""
import math
import os
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from render_props import ARCHIVE, camera, save, timber, unseen  # noqa: E402
from render_room import add, box, catcher, light, material, math_node, mesh_object, plain, ramp, reset, shoot, world  # noqa: E402

QUICK = "--quick" in sys.argv
WALNUT = (0.38, 0.275, 0.225)            # 앱의 주 버튼과 같은 계열의 호두색
U = 8.0                                    # 1단위 = 8dp
SCALE = 1.2 if QUICK else 2.5
WIDTH, HEIGHT = 412, 704                   # 그림 (dp)
LEFT, TOP = 24, 16                         # 장의 왼쪽 위 (dp)
OUTER, CROWN = 364, 118                    # 장의 폭, 지붕 칸의 높이(가운데에서)
FRAME, DIVIDER, SHELF = 10, 3.5, 15          # 테두리, 칸막이, 선반 앞면의 두께
COLS, ROWS, OPENING = 5, 6, 68
RISE = 78                                  # 지붕이 둥글게 솟은 높이
DEPTH = 8.4                                # 칸의 깊이 (단위)
SEAT = 4.0                                 # 구슬 가운데 (앞에서 안쪽으로)
DIST = 330
BODY = CROWN + SHELF + ROWS * (OPENING + SHELF) - SHELF + FRAME * 2
EYE_DP = TOP + BODY * 0.40                 # 눈높이
INNER = OUTER - 2 * FRAME
CELL = (INNER - (COLS - 1) * DIVIDER) / COLS
CX = LEFT + OUTER / 2


def X(dp): return (dp - CX) / U
def Z(dp): return (EYE_DP - dp) / U


def seen(x, y, z):
    """공간의 점이 그림에 찍히는 자리 (dp)."""
    k = DIST / (DIST + y)
    return CX + x * U * k, EYE_DP - z * U * k


def roof(inset, n=48):
    """지붕의 곡선: 왼쪽 어깨에서 오른쪽 어깨까지 (x, z). 안쪽 선은 같은 간격으로 물러난다."""
    a, b = (OUTER / 2 - inset) / U, (RISE - inset * 0.45) / U
    shoulder = Z(TOP + RISE)
    return [(-a * math.cos(t), shoulder + b * math.sin(t) - inset * 0.55 / U * math.sin(t)) for t in np.linspace(0, math.pi, n)]


def extruded(name, ring, y0, y1, mat, bevel=0.0):
    n = len(ring)
    v = [(x, y0, z) for x, z in ring] + [(x, y1, z) for x, z in ring]
    f = [tuple(range(n)), tuple(reversed(range(n, 2 * n)))] + [(i, i + n, (i + 1) % n + n, (i + 1) % n) for i in range(n)]
    ob = mesh_object(name, v, [tuple(reversed(q)) for q in f], mat, smooth=False)
    if bevel:
        m = ob.modifiers.new("b", "BEVEL")
        m.width, m.segments, m.limit_method, m.angle_limit = bevel, 4, "ANGLE", 0.7
    return ob


def lime():
    """안쪽 벽: 붓자국이 옅게 남은 크림색 석회 칠. 어떤 색의 구슬도 받쳐 준다."""
    m, nt, out = material("lime")
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    n = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 0.35, "Detail": 5.0, "Roughness": 0.6, "Distortion": 0.6}).outputs[0]
    col = ramp(nt, n, [(0.30, (0.74, 0.675, 0.585)), (0.70, (0.86, 0.805, 0.725))])
    b = add(nt, "ShaderNodeBump", {"Strength": 0.12, "Distance": 0.2, "Height": n}).outputs[0]
    q = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": col, "Normal": b, "Roughness": 0.92, "Specular IOR Level": 0.1})
    nt.links.new(q.outputs[0], out.inputs[0])
    return m


def cells():
    """칸마다 (왼쪽, 위, 오른쪽, 아래) dp. 앞면 기준이고 첫 칸은 지붕 아래다."""
    x0, y0 = LEFT + FRAME, TOP + FRAME
    out = [(x0, y0, x0 + INNER, y0 + CROWN)]
    for r in range(ROWS):
        top = y0 + CROWN + SHELF + r * (OPENING + SHELF)
        out += [(x0 + c * (CELL + DIVIDER), top, x0 + c * (CELL + DIVIDER) + CELL, top + OPENING) for c in range(COLS)]
    return out


def cabinet(lit):
    wood = [timber(f"wood{k}", 21 + k, axis=a, ring=0.42, contrast=0.62, dye=WALNUT, rough=0.40) for k, a in enumerate("xzx")]
    back = lime()
    bottom = Z(TOP + BODY)
    outer, inner = roof(0), roof(FRAME)
    # 옆판과 지붕은 한 줄로 이어 굽힌 나무다
    path_o = [(X(LEFT), bottom)] + outer + [(X(LEFT + OUTER), bottom)]
    path_i = [(X(LEFT + FRAME), bottom)] + inner + [(X(LEFT + OUTER - FRAME), bottom)]
    n = len(path_o)
    v = [(x, y, z) for y in (0, DEPTH) for path in (path_o, path_i) for x, z in path]
    f = []
    for i in range(n - 1):
        a, b, c, d = i, n + i, 2 * n + i, 3 * n + i
        f += [(a, b, b + 1, a + 1), (c, c + 1, d + 1, d), (a, a + 1, c + 1, c), (b, d, d + 1, b + 1)]
    f += [(0, 2 * n, 3 * n, n), (n - 1, 2 * n - 1, 4 * n - 1, 3 * n - 1)]
    shell = mesh_object("shell", v, f, wood[1], smooth=False)
    m = shell.modifiers.new("b", "BEVEL")
    m.width, m.segments, m.limit_method, m.angle_limit = 0.16, 4, "ANGLE", 0.7
    extruded("back", path_i, DEPTH - 0.3, DEPTH + 0.1, back)
    x0, x1 = X(LEFT + FRAME) - 0.05, X(LEFT + OUTER - FRAME) + 0.05
    all_cells = cells()
    box("base", (X(LEFT) - 0.55, -0.55, bottom - FRAME / U * 0.55), (X(LEFT + OUTER) + 0.55, DEPTH, bottom + FRAME / U), wood[0], 0.18)
    for r in range(ROWS):
        top = all_cells[1 + r * COLS][1]
        box(f"shelf{r}", (x0, 0.18, Z(top)), (x1, DEPTH, Z(top - SHELF)), wood[2 if r % 2 else 0], 0.10)
        for c in range(COLS - 1):
            left, up, right, down = all_cells[1 + r * COLS + c]
            box("div", (X(right), 0.45, Z(down) - 0.02), (X(right + DIVIDER), DEPTH, Z(up) + 0.02), wood[1], 0.05)
    # 구슬이 구르지 않게 선반에 판 얕은 자리에 놋쇠 고리를 앉힌다
    import bpy
    brass = material("brass")
    q = add(brass[1], "ShaderNodeBsdfPrincipled", {"Base Color": (0.80, 0.58, 0.30, 1), "Metallic": 1.0, "Roughness": 0.28})
    brass[1].links.new(q.outputs[0], brass[2].inputs[0])
    for i, (left, up, right, down) in enumerate(all_cells):
        x, z = X((left + right) / 2), Z(down)
        bpy.ops.mesh.primitive_torus_add(major_radius=2.0 if i == 0 else 1.25, minor_radius=0.13, major_segments=72, minor_segments=16, location=(x, SEAT, z + 0.12))
        bpy.context.object.data.materials.append(brass[0])
        for p in bpy.context.object.data.polygons:
            p.use_smooth = True
        if lit:
            glow(left, up, right, i == 0)


def glow(left, up, right, crown):
    """칸의 앞 윗선 뒤에 숨은 등."""
    import bpy
    data = bpy.data.lights.new("glow", "AREA")
    data.shape, data.size, data.size_y = "RECTANGLE", (right - left) / U * (0.45 if crown else 0.8), 0.5
    data.energy, data.color = (1200 if crown else 640), (1, 0.89, 0.74)
    ob = bpy.data.objects.new("glow", data)
    ob.location = (X((left + right) / 2), 1.3, Z(up) - (1.6 if crown else 0.25))
    ob.rotation_euler = (math.radians(22), 0, 0)
    bpy.context.collection.objects.link(ob)


def sun(k=1.0):
    """보관함의 다른 물건과 같은 해: 왼쪽 앞 위에서 들어 그림자가 오른쪽 아래로 진다."""
    a, e = math.radians(60), math.radians(30)
    d = (math.cos(e) * math.cos(a), math.cos(e) * math.sin(a), -math.sin(e))
    light("SUN", tuple(-q * 500 for q in d), (0, 0, 0), 2.1 * k, 0.10, (1, 0.965, 0.92))
    light("AREA", (-150, -190, 120), (0, 8, 0), 26000 * k, 140)
    world(0.42 * k)


def take(tmp, name, lit, cast, samples):
    sc = reset()
    sc.cycles.max_bounces = 8
    camera(sc, round(WIDTH * SCALE), round(HEIGHT * SCALE), U * SCALE, DIST, 0, EYE_DP * SCALE)
    sc.camera.data.shift_x = (WIDTH / 2 - CX) / WIDTH
    cabinet(lit)
    if cast:
        catcher((-300, DEPTH, -200), (300, DEPTH + 2, 200))
    else:
        unseen(box("wall", (-300, DEPTH, -200), (300, DEPTH + 2, 200), plain("wall", (0.84, 0.83, 0.81), 1), 0))
    sun()
    return shoot(sc, f"{tmp}/{name}.png", samples)


def report():
    """앱에 옮겨 적을 자리."""
    for i, (left, up, right, down) in enumerate(cells()):
        if i in (0, 1, 2, 5, 6, 26, 30):
            x, y = seen(X((left + right) / 2), SEAT, Z(down))
            print(f"cell {i}: {left:.1f} {up:.1f} {right:.1f} {down:.1f}  seat {x:.1f} {y:.1f}")


if __name__ == "__main__":
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    from render_archive import faded, softened
    report()
    solid = take(folder, "solid", False, False, 72)
    cast = take(folder, "cast", False, True, 32)
    lamp = take(folder, "lit", True, False, 96)
    dark = faded(softened(cast, solid), left=20, right=40, bottom=60)
    save(ARCHIVE if not QUICK else folder, "bead_cabinet.webp", dark, 90)
    save(ARCHIVE if not QUICK else folder, "bead_cabinet_lit.webp", lamp, 90)
