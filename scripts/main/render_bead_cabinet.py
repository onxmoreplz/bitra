"""기념일 구슬 장식장을 3D 로 렌더링한다 (Blender Cycles, 2026-12-29. 2026-12-30 가로로 낮은 장과 세로로 긴 장으로 나눔).

벽에 거는 오크 장. 칸은 통판을 둥글게 파낸 모양이다. 한 해의 구슬 서른 알과 생일 구슬이 칸마다 같은 크기로 앉는다. 가까이서 보는 장은 첫 줄 위의 이름판에 앱이 해를 새긴다.

  bead_cabinet.webp        장식장 화면의 장 (네 칸 여덟 줄). 등이 모두 꺼진 장과 벽에 진 그림자
  bead_cabinet_shelf.webp  보관함 맨 위의 벽에 매립한 낮은 장 (열한 칸 세 줄)
  *_lit.webp               칸마다 앞 윗선에 숨은 등이 켜진 장. 앱은 받은 칸만 오려 겹친다

치수는 그림의 dp 이고 앱의 BeadCabinetArt.kt 와 같아야 한다. 끝에 앱이 쓸 자리(칸의 네 모서리, 구슬이 닿는 선)를 적어 준다.
사용: python3 scripts/main/render_bead_cabinet.py <임시폴더> [page|shelf ...] [--quick]   (저장소 루트에서)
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
OAK = (0.86, 0.80, 0.74)                   # 보관함의 책장·책 선반과 같은 오크
DARK = (0.62, 0.545, 0.475)                  # 칸 속의 나무. 그늘에 잠겨 구슬이 도드라진다
U = 8.0                                    # 1단위 = 8dp
DIST = 330
LAP = 1.4                                  # 통판이 테두리 밑으로 물린 폭 (dp)


class Plan:
    """장 한 채의 치수 (그림 dp). 칸의 깊이와 구슬 가운데까지의 거리는 단위(8dp)다."""

    def __init__(self, name, size, left, top, outer, cols, rows, opening, frame, divider, shelf, round_, corner, depth, seat, power, scale, crown=0):
        self.crown = crown                                      # 첫 줄 위의 이름판 높이. 해는 앱이 새긴다
        self.name, (self.width, self.height), self.left, self.top, self.outer = name, size, left, top, outer
        self.cols, self.rows, self.opening = cols, rows, opening
        self.frame, self.divider, self.shelf, self.round, self.corner = frame, divider, shelf, round_, corner
        self.depth, self.seat, self.power, self.scale = depth, seat, power, 1.0 if QUICK else scale
        self.body = rows * (opening + shelf) - shelf + frame * 2 + crown
        self.eye = top + self.body * 0.40                       # 눈높이
        self.cell = (outer - 2 * frame - (cols - 1) * divider) / cols
        self.middle = left + outer / 2


PLANS = {
    "page": Plan("bead_cabinet", (412, 758), 24, 12, 364, 4, 8, 66, 9, 6.5, 15, 8, 14, 8.4, 4.0, 700, 2.5, crown=42),
    # 벽에 매립한 장 (2027-01-02 사용자 시안). 화면에서는 이 치수의 절반으로 건다. 마지막 두 칸은 빈다
    "shelf": Plan("bead_cabinet_shelf", (752, 262), 12, 12, 728, 11, 3, 66, 12, 6, 8, 5, 12, 5.6, 2.8, 620, 1.6),
}
P = PLANS["page"]


def X(dp): return (dp - P.middle) / U
def Z(dp): return (P.eye - dp) / U


def seen(x, y, z):
    """공간의 점이 그림에 찍히는 자리 (dp)."""
    k = DIST / (DIST + y)
    return P.middle + x * U * k, P.eye - z * U * k


def rim(inset, n=12):
    """장의 옆선: 왼쪽 아래에서 둥근 두 윗귀를 돌아 오른쪽 아래까지 (x, z)."""
    r = (P.corner - inset) / U
    left, right, top = X(P.left + inset), X(P.left + P.outer - inset), Z(P.top + inset)
    bottom = Z(P.top + P.body)
    arc = lambda cx, start: [(cx + r * math.cos(t), top - r + r * math.sin(t)) for t in np.linspace(start, start - math.pi / 2, n)]
    return [(left, bottom)] + arc(left + r, math.pi) + arc(right - r, math.pi / 2) + [(right, bottom)]


def extruded(name, ring, y0, y1, mat, bevel=0.0):
    n = len(ring)
    v = [(x, y0, z) for x, z in ring] + [(x, y1, z) for x, z in ring]
    f = [tuple(range(n)), tuple(reversed(range(n, 2 * n)))] + [(i, i + n, (i + 1) % n + n, (i + 1) % n) for i in range(n)]
    ob = mesh_object(name, v, [tuple(reversed(q)) for q in f], mat, smooth=False)
    if bevel:
        m = ob.modifiers.new("b", "BEVEL")
        m.width, m.segments, m.limit_method, m.angle_limit = bevel, 4, "ANGLE", 0.7
    return ob


def cells():
    """칸마다 (왼쪽, 위, 오른쪽, 아래) dp. 앞면 기준이다."""
    x0, y0 = P.left + P.frame, P.top + P.frame + P.crown
    return [(x0 + c * (P.cell + P.divider), y0 + r * (P.opening + P.shelf), x0 + c * (P.cell + P.divider) + P.cell, y0 + r * (P.opening + P.shelf) + P.opening)
            for r in range(P.rows) for c in range(P.cols)]


def rounded_cell(left, up, right, down, inset, n=7):
    """칸의 둥근 네모 (x, z). 왼쪽 위부터 시계 방향."""
    r, pts = (P.round - inset) / U, []
    x0, x1, z0, z1 = X(left + inset), X(right - inset), Z(up + inset), Z(down - inset)
    for cx, cz, start in ((x0 + r, z0 - r, 180), (x1 - r, z0 - r, 90), (x1 - r, z1 + r, 0), (x0 + r, z1 + r, -90)):
        pts += [(cx + r * math.cos(math.radians(start - 90 * i / n)), cz + r * math.sin(math.radians(start - 90 * i / n))) for i in range(n + 1)]
    return pts


def carved(mat, inner, front=0.22):
    """칸을 파낸 통판. 칸마다 둘레의 네모와 둥근 입구 사이를 면으로 잇고, 입구에서 안쪽 벽이 뒤로 들어간다."""
    v, f, walls = [], [], ([], [])
    half, gap, COLS, ROWS = P.divider / 2, P.shelf / 2, P.cols, P.rows
    rows = cells()
    for i, (left, up, right, down) in enumerate(rows):
        c, r = i % COLS, i // COLS
        a = X(left - (half if c else LAP + 0.3)), X(right + (half if c < COLS - 1 else LAP + 0.3))
        b = Z(up - (gap if r else LAP + 0.3)), Z(down + (gap if r < ROWS - 1 else LAP + 0.3))
        hole = [rounded_cell(left, up, right, down, inset) for inset in (-0.9, -0.35, 0.0)]      # 입구는 모를 살짝 죽였다
        n = len(hole[0])
        # 둥근 입구의 점마다 네모 둘레의 짝을 정한다
        side = n // 4
        corners = [(a[0], b[0]), (a[1], b[0]), (a[1], b[1]), (a[0], b[1])]
        edge = []
        for k, (x, z) in enumerate(hole[0]):
            q, along = k // side, (k % side) / (side - 1)
            cx, cz = corners[q]
            # 모서리의 앞 절반은 앞선 변, 뒤 절반은 다음 변에 닿는다
            edge.append(((cx, z) if along < 0.5 else (x, cz)) if q in (0, 2) else ((x, cz) if along < 0.5 else (cx, z)))
        at = len(v)
        loops = [(edge, front), (hole[0], front), (hole[1], front + 0.05), (hole[2], front + 0.14), (hole[2], front + 0.9)]
        for loop, y in loops:
            v += [(x, y, z) for x, z in loop]
        for m in range(len(loops) - 1):
            f += [(at + m * n + k, at + m * n + (k + 1) % n, at + (m + 1) * n + (k + 1) % n, at + (m + 1) * n + k) for k in range(n)]
        for q in range(4):      # 네 귀에 남는 세모
            k = q * side + side // 2
            v.append((corners[q][0], front, corners[q][1]))
            f.append((at + k - 1, len(v) - 1, at + k))
        at = len(walls[0])
        walls[0].extend((x, y, z) for y in (front + 0.9, P.depth - 0.2) for x, z in hole[2])
        walls[1].extend((at + k, at + (k + 1) % n, at + (k + 1) % n + n, at + k + n) for k in range(n))
    mesh_object("face", v, f, mat, smooth=False)
    mesh_object("walls", *walls, inner, smooth=False)


def cabinet(lit):
    wood = [timber(f"wood{k}", 21 + k, axis=a, ring=0.42, contrast=0.72, dye=OAK, rough=0.42) for k, a in enumerate("xzx")]
    inner = timber("inner", 31, axis="x", ring=0.42, contrast=0.6, dye=DARK, rough=0.5)
    # 옆판과 천판은 한 줄로 이어 굽힌 나무다
    path_o, path_i = rim(0), rim(P.frame - LAP)
    n = len(path_o)
    v = [(x, y, z) for y in (-0.25, P.depth) for path in (path_o, path_i) for x, z in path]
    f = []
    for i in range(n - 1):
        a, b, c, d = i, n + i, 2 * n + i, 3 * n + i
        f += [(a, b, b + 1, a + 1), (c, c + 1, d + 1, d), (a, a + 1, c + 1, c), (b, d, d + 1, b + 1)]
    f += [(0, 2 * n, 3 * n, n), (n - 1, 2 * n - 1, 4 * n - 1, 3 * n - 1)]
    shell = mesh_object("shell", v, f, wood[1], smooth=False)
    m = shell.modifiers.new("b", "BEVEL")
    m.width, m.segments, m.limit_method, m.angle_limit = 0.20, 4, "ANGLE", 0.7
    extruded("back", path_i, P.depth - 0.3, P.depth + 0.1, inner)
    bottom = Z(P.top + P.body)
    box("base", (X(P.left + P.frame - LAP), -0.25, bottom), (X(P.left + P.outer - P.frame + LAP), P.depth, bottom + (P.frame - LAP) / U), wood[0], 0.10)
    carved(wood[0], inner)
    if P.crown:
        # 첫 줄 위를 가로지르는 이름판: 테두리보다 살짝 들어가고, 아래 끝에 가는 턱이 있다
        x0, x1 = X(P.left + P.frame - LAP), X(P.left + P.outer - P.frame + LAP)
        low = P.top + P.frame + P.crown - 4
        box("crown", (x0, 0.05, Z(low)), (x1, 1.4, Z(P.top + P.frame - LAP)), wood[2], 0.05)
        box("bead", (x0, -0.12, Z(low + 2.2)), (x1, 1.4, Z(low)), wood[0], 0.06)
    if lit:
        for left, up, right, down in cells():
            glow(left, up, right)


def glow(left, up, right):
    """칸의 앞 윗선 뒤에 숨은 등."""
    import bpy
    data = bpy.data.lights.new("glow", "AREA")
    data.shape, data.size, data.size_y = "RECTANGLE", (right - left) / U * 0.8, 0.5
    data.energy, data.color = P.power, (1, 0.91, 0.78)
    ob = bpy.data.objects.new("glow", data)
    ob.location = (X((left + right) / 2), P.depth * 0.226, Z(up) - 0.35)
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
    camera(sc, round(P.width * P.scale), round(P.height * P.scale), U * P.scale, DIST, 0, P.eye * P.scale)
    sc.camera.data.shift_x = (P.width / 2 - P.middle) / P.width
    cabinet(lit)
    if cast:
        catcher((-300, P.depth, -200), (300, P.depth + 2, 200))
    else:
        unseen(box("wall", (-300, P.depth, -200), (300, P.depth + 2, 200), plain("wall", (0.70, 0.66, 0.60), 1), 0))
    sun()
    return shoot(sc, f"{tmp}/{P.name}_{name}.png", samples)


RECESSED = ("shelf",)
AFAR_GLOW = 0.42


def revealed(img):
    """벽을 파내고 앉힌 자리: 위·왼쪽 틈은 그늘지고 아래·오른쪽 벽 모서리는 해를 받아 밝다."""
    h, w = img.shape[:2]
    k = lambda dp: max(1, round(dp * P.scale))
    x0, y0, x1, y1 = k(P.left), k(P.top), k(P.left + P.outer), k(P.top + P.body)
    base = np.zeros((h, w, 4), np.float32)

    def band(left, up, right, down, color, alpha):
        base[up:down, left:right] = (*color, alpha * 255)
    band(x0 - k(3), y0 - k(3), x1 + k(1), y0, (52, 72, 94), 0.30)          # 위
    band(x0 - k(3), y0, x0, y1 + k(1), (52, 72, 94), 0.22)                 # 왼쪽
    band(x0, y1, x1 + k(3), y1 + k(2), (244, 250, 255), 0.75)              # 아래
    band(x1, y0, x1 + k(2), y1, (244, 250, 255), 0.55)                     # 오른쪽
    own = img[..., 3:].astype(np.float32) / 255
    alpha = own + base[..., 3:] / 255 * (1 - own)
    rgb = (img[..., :3] * own + base[..., :3] * base[..., 3:] / 255 * (1 - own)) / np.maximum(alpha, 1e-6)
    return np.dstack([rgb, alpha * 255]).clip(0, 255).astype(np.uint8)


def report():
    """앱에 옮겨 적을 자리."""
    print(P.name, f"cell {P.cell:.3f} eye {P.middle:.1f} {P.eye:.1f} foot {P.top + P.body:.1f}")
    for i in (0, 1, P.cols, P.cols * P.rows - 1):
        left, up, right, down = cells()[i]
        x, y = seen(X((left + right) / 2), P.seat, Z(down))
        print(f"cell {i}: {left:.1f} {up:.1f} {right:.1f} {down:.1f}  seat {x:.1f} {y:.1f}")


if __name__ == "__main__":
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    folder = args[0]
    os.makedirs(folder, exist_ok=True)
    from render_archive import faded
    from render_archive_room import merged
    for key in args[1:] or PLANS:
        P = PLANS[key]
        report()
        solid = take(folder, "solid", False, False, 72)
        lamp = take(folder, "lit", True, False, 96)
        edge = lambda dp: round(dp * P.scale)
        if key in RECESSED:
            # 벽 속에 든 장이라 밖으로 지는 그림자가 없고, 벽과 만나는 틈만 가늘게 그늘진다
            # 받지 못한 칸도 LED 가 옅게 비친다: 불을 끄면 칸이 검게 파여 밝은 벽에서 무겁다
            dim = np.rint(solid * (1 - AFAR_GLOW) + lamp * AFAR_GLOW).astype(np.uint8)
            dim[..., 3] = solid[..., 3]
            dark, lamp = revealed(dim), revealed(lamp)
        else:
            cast = take(folder, "cast", False, True, 32)
            dark = faded(merged(solid, cast, 0.24), left=edge(8), right=edge(16), bottom=edge(24))
        save(ARCHIVE if not QUICK else folder, f"{P.name}.webp", dark, 90)
        save(ARCHIVE if not QUICK else folder, f"{P.name}_lit.webp", lamp, 90)
