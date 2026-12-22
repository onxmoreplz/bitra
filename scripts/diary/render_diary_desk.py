"""다이어리 화면의 종이 달력·원목 받침·리넨 노트를 3D 로 만들어 실사 렌더링한다 (Blender Cycles, 2026-12-22 사진 시안).

  diary_card.webp         받침에 꽂힌 달력 종이 묶음 (글자는 앱이 얹는다)
  diary_stand.webp        종이 앞을 덮는 너도밤나무 받침과 연필, 탁상 그림자. 종이 자리는 비어 있다
  diary_day_card.webp     글 화면의 작은 하루 달력 종이      diary_day_stand.webp   그 받침
  diary_notebook.webp     메인 화면 다이어리(diary_book.webp)와 같은 고동색 리넨 표지의 노트를 펼친 모습

1cm = 33dp, 그림은 1dp = 3px. 사진·AI 그림은 재료로 쓰지 않는다.
사용: python scripts/diary/render_diary_desk.py <임시폴더> [month|day|notebook ...] [--quick]   (저장소 루트에서)
"""
import math
import os
import sys

import bpy
import cv2
import numpy as np
from mathutils import Matrix, Vector

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "main"))
from render_props import camera, shade_only  # noqa: E402
from render_room import (  # noqa: E402
    add, box, catcher, light, material, math_node, mesh_object, mix, over, plain, ramp, reset, shoot, world)

OUT = os.path.join(HERE, "..", "..", "feature/diary/src/main/res/drawable-nodpi")
DP, PX = 33.0, 3.0                 # 1cm = 33dp, 1dp = 3px
CM = DP * PX
DIST, HEIGHT = 46.0, 15.5          # 카메라: 받침 앞면까지, 탁상에서 눈까지
GROOVE, DEPTH, TALL = 2.15, 3.6, 1.5   # 받침 앞면에서 종이 홈까지, 받침 깊이·높이 (month·day 가 각자 정한다)
WARM = (1.0, 0.975, 0.93)              # 종이가 푸르게 뜨지 않게 하는 하늘빛


def save(name, bgra, quality=92):
    path = os.path.join(OUT, name)
    cv2.imwrite(path, bgra, [cv2.IMWRITE_WEBP_QUALITY, quality])
    print(name, bgra.shape[1], "x", bgra.shape[0], os.path.getsize(path) // 1024, "KB", flush=True)


def daylight(k=1.0, amb=0.9):
    """메인 화면과 같은 왼쪽 위 창빛."""
    world(amb, WARM)
    light("AREA", (-62, -75, 88), (0, 0, 2), 21500 * k, 30)


def cotton(name, color=(0.93, 0.915, 0.89), tooth=0.35):
    """면 섬유가 섞인 두꺼운 활판 종이."""
    m, nt, out = material(name)
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    fine = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 13.0, "Detail": 5.0, "Roughness": 0.65}).outputs[0]
    pulp = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 1.4, "Detail": 3.0}).outputs[0]
    col = ramp(nt, math_node(nt, "ADD", math_node(nt, "MULTIPLY", fine, 0.6), math_node(nt, "MULTIPLY", pulp, 0.4)),
               [(0.30, tuple(c * 0.955 for c in color)), (0.68, color)])
    b = add(nt, "ShaderNodeBsdfPrincipled", {
        "Base Color": col, "Roughness": 0.95, "Specular IOR Level": 0.1,
        "Normal": add(nt, "ShaderNodeBump", {"Strength": tooth, "Distance": 0.012, "Height": fine}).outputs[0]})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


def beech(name):
    """너도밤나무: 분홍빛 도는 밝은 바탕, 곧은 결, 짧고 짙은 방사조직 점."""
    m, nt, out = material(name)
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]

    def at(sx, sy, sz, detail=2.0, rough=0.5):
        v = add(nt, "ShaderNodeMapping", {"Vector": co, "Scale": (sx, sy, sz), "Location": (3.7, 1.9, 8.3)}).outputs[0]
        return add(nt, "ShaderNodeTexNoise", {"Vector": v, "Scale": 1.0, "Detail": detail, "Roughness": rough}).outputs[0]
    field = at(0.055, 0.50, 0.62)
    ring = math_node(nt, "PINGPONG", math_node(nt, "MULTIPLY", field, 8.0), 0.5)
    ring = math_node(nt, "MULTIPLY", ring, 2.0)
    fibre = at(0.55, 26, 26, 4.0, 0.6)
    fleck = ramp(nt, at(3.0, 34, 34, 1.0), [(0.63, (0, 0, 0)), (0.70, (1, 1, 1))])
    f = math_node(nt, "ADD", math_node(nt, "MULTIPLY", ring, 0.34), math_node(nt, "MULTIPLY", fibre, 0.62))
    col = ramp(nt, f, [(0.24, (0.73, 0.515, 0.335)), (0.50, (0.655, 0.435, 0.265)), (0.80, (0.53, 0.325, 0.18))])
    col = mix(nt, math_node(nt, "MULTIPLY", fleck, 0.50), col, (0.33, 0.175, 0.085))
    h = math_node(nt, "SUBTRACT", math_node(nt, "MULTIPLY", fibre, 0.5), math_node(nt, "MULTIPLY", fleck, 0.5))
    b = add(nt, "ShaderNodeBsdfPrincipled", {
        "Base Color": col, "Roughness": 0.52, "Specular IOR Level": 0.3,
        "Normal": add(nt, "ShaderNodeBump", {"Strength": 0.22, "Distance": 0.012, "Height": h}).outputs[0]})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


def cloth(name, color):
    """메인 다이어리 표지의 고동색 리넨: 씨실·날실이 번갈아 오르내리는 평직. xy 평면."""
    m, nt, out = material(name)
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    warp = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 2.2, "Detail": 2.0}).outputs["Color"]
    co = add(nt, "ShaderNodeVectorMath", {0: co, 1: add(nt, "ShaderNodeVectorMath", {0: warp, 1: (0.035, 0.035, 0)}, operation="MULTIPLY").outputs[0]}).outputs[0]
    sep = add(nt, "ShaderNodeSeparateXYZ", {0: co})
    n = 23.0                                        # 1cm 에 실 23올
    u, v = (math_node(nt, "MULTIPLY", sep.outputs[i], n) for i in (0, 1))
    su, sv = (math_node(nt, "ABSOLUTE", math_node(nt, "SINE", math_node(nt, "MULTIPLY", c, math.pi))) for c in (u, v))
    check = math_node(nt, "MODULO", math_node(nt, "ADD", math_node(nt, "ADD", math_node(nt, "FLOOR", u), math_node(nt, "FLOOR", v)), 4000.0), 2.0)
    a = math_node(nt, "MULTIPLY", su, math_node(nt, "ADD", 0.45, math_node(nt, "MULTIPLY", check, 0.55)))
    b_ = math_node(nt, "MULTIPLY", sv, math_node(nt, "SUBTRACT", 1.0, math_node(nt, "MULTIPLY", check, 0.55)))
    weave = math_node(nt, "MAXIMUM", a, b_)
    slub1 = add(nt, "ShaderNodeTexNoise", {"Vector": add(nt, "ShaderNodeMapping", {"Vector": co, "Scale": (n, 0.7, 1)}).outputs[0], "Scale": 1.0, "Detail": 2.0}).outputs[0]
    slub2 = add(nt, "ShaderNodeTexNoise", {"Vector": add(nt, "ShaderNodeMapping", {"Vector": co, "Scale": (0.7, n, 1)}).outputs[0], "Scale": 1.0, "Detail": 2.0}).outputs[0]
    slub = math_node(nt, "MULTIPLY", math_node(nt, "ADD", slub1, slub2), 0.5)
    tone = math_node(nt, "ADD", math_node(nt, "MULTIPLY", weave, 0.45), math_node(nt, "MULTIPLY", slub, 0.75))
    col = ramp(nt, tone, [(0.35, tuple(c * 0.48 for c in color)), (0.65, color), (0.95, tuple(min(1, c * 1.55) for c in color))])
    s = add(nt, "ShaderNodeBsdfPrincipled", {
        "Base Color": col, "Roughness": 0.92, "Specular IOR Level": 0.12, "Sheen Weight": 0.10,
        "Normal": add(nt, "ShaderNodeBump", {"Strength": 0.55, "Distance": 0.02, "Height": weave}).outputs[0]})
    nt.links.new(s.outputs[0], out.inputs[0])
    return m


def outline(x0, y0, x1, y1, r_left, r_right, steps=14):
    """둥근 네모 윤곽 (반시계). 왼쪽·오른쪽 모서리 반지름이 다르다."""
    p = []
    for cx, cy, r, a0 in ((x1 - r_right, y0 + r_right, r_right, -90), (x1 - r_right, y1 - r_right, r_right, 0),
                          (x0 + r_left, y1 - r_left, r_left, 90), (x0 + r_left, y0 + r_left, r_left, 180)):
        p += [(cx + r * math.cos(math.radians(a0 + 90 * i / steps)), cy + r * math.sin(math.radians(a0 + 90 * i / steps))) for i in range(steps + 1)]
    return p


def slab(name, points, thick, mat, bevel, axis="y"):
    """윤곽을 두께만큼 밀어낸 판. axis=y 는 서 있는 판(점은 x,z), z 는 누운 판(점은 x,y)."""
    n = len(points)
    if axis == "y":
        v = [(x, 0, z) for x, z in points] + [(x, thick, z) for x, z in points]
    else:
        v = [(x, y, thick) for x, y in points] + [(x, y, 0) for x, y in points]
    f = [tuple(range(n)), tuple(range(n, 2 * n))[::-1]] + [(i, n + i, n + (i + 1) % n, (i + 1) % n) for i in range(n)]
    ob = mesh_object(name, v, f, mat, smooth=False)
    if bevel:
        b = ob.modifiers.new("b", "BEVEL")
        b.width, b.segments, b.limit_method, b.angle_limit = bevel, 3, "ANGLE", 1.0
    return ob


# ---------------------------------------------------------------- 종이 달력과 받침

def cards(width, top, r):
    """홈에 꽂힌 두꺼운 종이 네 장. 뒷장은 조금씩 어긋나 가장자리가 보인다."""
    paper = cotton("paper")
    out = []
    # (옆 어긋남, 위 어긋남, 기울기°)
    for i, (dx, dz, turn) in enumerate(((0, 0, 0), (0.050, 0.035, 0.22), (-0.060, 0.055, -0.30), (0.030, 0.105, 0.12))):
        # 위 모서리만 둥글다
        pts = [p for p in outline(-width / 2, 0.35, width / 2, top, r, r) if p[1] > top / 2]
        ob = slab(f"card{i}", [(-width / 2, 0.35), (width / 2, 0.35)] + pts, 0.055, paper, 0.014)
        ob.matrix_world = Matrix.Translation((dx, GROOVE + i * 0.085, dz)) @ Matrix.Rotation(math.radians(turn), 4, "Y")
        out.append(ob)
    return out


def stand(width, with_pencil):
    wood = beech("beech")
    # 옆에서 본 단면에 홈을 판다
    g0, g1, d = GROOVE - 0.05, GROOVE + 0.40, 0.75
    prof = [(0, 0), (0, TALL), (g0, TALL), (g0, TALL - d), (g1, TALL - d), (g1, TALL), (DEPTH, TALL), (DEPTH, 0)]
    n = len(prof)
    v = [(-width / 2, y, z) for y, z in prof] + [(width / 2, y, z) for y, z in prof]
    f = [tuple(range(n)), tuple(range(n, 2 * n))[::-1]] + [(i, n + i, n + (i + 1) % n, (i + 1) % n) for i in range(n)]
    ob = mesh_object("stand", v, f, wood, smooth=False)
    b = ob.modifiers.new("b", "BEVEL")
    b.width, b.segments, b.limit_method = 0.075, 4, "ANGLE"
    bpy.context.view_layer.objects.active = ob
    bpy.ops.object.mode_set(mode="EDIT")
    bpy.ops.mesh.select_all(action="SELECT")
    bpy.ops.mesh.normals_make_consistent(inside=False)
    bpy.ops.object.mode_set(mode="OBJECT")
    if with_pencil:
        pencil(width * 0.40)


def pencil(half):
    """받침 턱에 뉘어 둔 육각 연필: 무광 검정 칠, 깎은 나무, 흑연 심."""
    r, y, z = 0.34, 1.02, TALL + 0.30
    x0, x1 = -half - 0.25, half - 0.1
    paint, nt, out = material("paint")
    b = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": (0.026, 0.022, 0.020, 1), "Roughness": 0.36, "Specular IOR Level": 0.5})
    nt.links.new(b.outputs[0], out.inputs[0])
    cone, clen = 1.55, 0.42

    ang = [math.radians(30 + 60 * k) for k in range(6)]
    v = []
    # 깎은 자리의 물결: 원뿔이 육각 면을 자르는 자리라 면 가운데에서 칠이 심 쪽으로 더 내려온다
    m = 60
    for k in range(m):
        t = 2 * math.pi * k / m
        k6 = (math.degrees(t) - 30) % 60 / 60
        rad = r * math.cos(math.radians(30)) / math.cos(math.radians((k6 - 0.5) * 60))
        v.append((x0 + clen + (rad - 0.085) / (r - 0.085) * (cone - clen), y + rad * math.cos(t), z + rad * math.sin(t)))
    for k in range(m):
        t = 2 * math.pi * k / m
        k6 = (math.degrees(t) - 30) % 60 / 60
        rad = r * math.cos(math.radians(30)) / math.cos(math.radians((k6 - 0.5) * 60))
        v.append((x1, y + rad * math.cos(t), z + rad * math.sin(t)))
    f = [(k, (k + 1) % m, m + (k + 1) % m, m + k) for k in range(m)] + [tuple(range(m, 2 * m))]
    body = mesh_object("body", v, f, paint)
    e = body.modifiers.new("e", "EDGE_SPLIT")
    e.split_angle = math.radians(20)

    def tube(name, rows, mat):
        vv, ff = [], []
        for x, rr in rows:
            vv += [(x, y + rr * math.cos(2 * math.pi * k / m), z + rr * math.sin(2 * math.pi * k / m)) for k in range(m)]
        for i in range(len(rows) - 1):
            ff += [(i * m + k, i * m + (k + 1) % m, (i + 1) * m + (k + 1) % m, (i + 1) * m + k) for k in range(m)]
        return mesh_object(name, vv, ff, mat)
    tube("wood", [(x0 + clen, 0.085), (x0 + cone, r * 0.992)], beech("cedar"))
    tube("lead", [(x0, 0.004), (x0 + 0.02, 0.022), (x0 + clen + 0.01, 0.087)], plain("lead", (0.035, 0.035, 0.038), 0.42))
    band = plain("band", (0.42, 0.27, 0.12), 0.35)
    ring = [(x1 - 0.42, r * 1.002), (x1 - 0.30, r * 1.002)]
    vv = []
    for x, rr in ring:
        vv += [(x, y + rr * math.cos(a), z + rr * math.sin(a)) for a in ang]
    mesh_object("band", [(p[0], y + (p[1] - y) * 1.004, z + (p[2] - z) * 1.004) for p in vv], [(k, (k + 1) % 6, 6 + (k + 1) % 6, 6 + k) for k in range(6)], band, smooth=False)


def desk(tmp, name, stand_w, card_w, card_top, radius, margin, above, below, with_pencil):
    """margin·above·below: 받침 둘레·종이 위·받침 아래 여백 (dp). 결과: 종이 그림, 종이 자리를 비운 받침 그림 (같은 크기)."""
    w = round((stand_w * DP + margin * 2) * PX)
    # 종이는 홈 자리에 서 있어 앞면보다 조금 작고 높게 보인다
    q = DIST / (DIST + GROOVE)
    lift = HEIGHT * (1 - q)                              # 홈 자리의 탁상이 앞 끝보다 올라와 보이는 높이 (cm)
    front = round((above + (card_top * q + lift) * DP) * PX)   # 받침 앞 아래 모서리의 y
    h = front + round(below * PX)
    shots = {}
    for part in ("card", "cardcast", "stand", "standcast"):
        sc = reset()
        camera(sc, w, h, CM, DIST, HEIGHT, front)
        paper = cards(card_w, card_top, radius)
        stand(stand_w, with_pencil)
        if part.startswith("card"):
            for ob in bpy.data.objects:
                if ob.name in ("stand", "body", "wood", "lead", "band"):
                    ob.visible_camera = False
        if part.startswith("stand"):
            for ob in paper:
                ob.is_holdout = True
        if part == "cardcast":
            catcher((-80, 13, -20), (80, 13.5, 60))      # 뒤 벽
        if part == "standcast":
            catcher((-80, -40, -1), (80, 60, 0))         # 탁상
        daylight()
        shots[part] = shoot(sc, f"{tmp}/{name}_{part}.png", 80 if not part.endswith("cast") else 48)
    rim = (margin * PX * 0.9, 14 * PX)
    card = over(shots["card"], shade_only(shots["cardcast"], 0.42, 0.10, rim))
    base = over(shots["stand"], shade_only(shots["standcast"], 0.62, 0.08, (margin * PX * 0.9, below * PX * 0.8)))
    # 종이 아래쪽(받침에 가려지는 곳)은 받침 그림이 맡는다
    left = round((w - card_w * q * CM) / 2)
    top = round(front - (card_top * q + lift) * CM)
    ledge = round(front - (TALL * q + lift) * CM)        # 종이가 홈으로 들어가는 줄
    print(f"{name}: {w / PX:.1f}x{h / PX:.1f}dp  paper x={left / PX:.1f} w={card_w * q * DP:.1f} top={top / PX:.1f} "
          f"groove={ledge / PX:.1f} front={front / PX:.1f}", flush=True)
    return card, base, ledge


def month(tmp):
    global GROOVE, DEPTH, TALL
    GROOVE, DEPTH, TALL = 2.15, 3.6, 1.5
    card, base, ledge = desk(tmp, "month", 10.1, 9.5, 13.35, 0.42, 16, 12, 22, True)
    cut = ledge + round(6 * PX)
    save("diary_card.webp", card[:cut], 93)
    top = ledge - round(34 * PX)                         # 받침 그림은 연필 위부터만
    save("diary_stand.webp", base[top:], 93)
    print("stand image top (dp):", top / PX, "card image height:", cut / PX)


def day(tmp):
    global GROOVE, DEPTH, TALL
    GROOVE, DEPTH, TALL = 1.05, 2.3, 1.15
    card, base, ledge = desk(tmp, "day", 5.3, 4.5, 4.95, 0.36, 16, 10, 18, False)
    cut = ledge + round(6 * PX)
    save("diary_day_card.webp", card[:cut], 93)
    top = ledge - round(30 * PX)
    save("diary_day_stand.webp", base[top:], 93)
    print("stand image top (dp):", top / PX, "card image height:", cut / PX)


# ---------------------------------------------------------------- 노트

def notebook(tmp):
    """바로 위에서 본 펼친 노트. 그림 388×372dp, 노트 372×336dp 가 (8, 6)dp 에 놓인다. 세로로는 빛이 고르게 이어 붙일 수 있다."""
    W, H = 388, 372
    w, h = round(W * PX), round(H * PX)
    layers = []
    c = lambda x, y: ((x - W / 2) / DP, (H / 2 - y) / DP)      # 그림의 dp → cm
    for cast in (False, True):
        sc = reset()
        cam = bpy.data.cameras.new("c")
        cam.type, cam.ortho_scale, cam.sensor_fit = "ORTHO", W / DP, "HORIZONTAL"
        ob = bpy.data.objects.new("c", cam)
        ob.location = (0, 0, 60)
        bpy.context.collection.objects.link(ob)
        sc.camera = ob
        sc.render.resolution_x, sc.render.resolution_y = w, h
        cover = cloth("cover", (0.155, 0.070, 0.033))          # diary_book.webp 표지와 같은 색
        x0, y1 = c(8, 6)
        x1, y0 = c(380, 342)
        board = slab("board", outline(x0, y0, x1, y1, 0.10, 0.36), 0.22, cover, 0.07, "z")
        # 책등 쪽 접힘 홈: 천이 살짝 꺼졌다가 책등으로 솟는다
        ys = np.linspace(y0 + 0.02, y1 - 0.02, 3)
        prof = [(0.0, 0.02), (0.015, 0.16), (0.07, 0.27), (0.17, 0.315), (0.30, 0.30), (0.38, 0.25), (0.44, 0.226), (0.52, 0.222)]
        pts = np.array(prof)
        t = np.linspace(0, 1, 40)
        xs = np.interp(t, np.linspace(0, 1, len(pts)), pts[:, 0])
        zs = np.interp(t, np.linspace(0, 1, len(pts)), pts[:, 1])
        zs = np.convolve(np.pad(zs, 2, mode="edge"), np.ones(5) / 5, "valid")
        v = [(x0 - 0.02 + x, y, z) for y in ys for x, z in zip(xs, zs)]
        n = len(xs)
        f = [(r * n + k, r * n + k + 1, (r + 1) * n + k + 1, (r + 1) * n + k) for r in range(2) for k in range(n - 1)]
        mesh_object("spine", v, f, cover)
        # 낱장 묶음: 아래 장일수록 오른쪽·아래로 조금 더 나온다
        px0, py1 = c(27, 13)
        px1, py0 = c(369, 332)
        sheets = 9
        page = cotton("page", (0.845, 0.822, 0.775), 0.22)
        under = cotton("under", (0.86, 0.80, 0.70), 0.2)
        shade_leaf = cotton("shade", (0.66, 0.60, 0.51), 0.2)      # 장 사이 틈이 보이게 한 장 걸러 짙다
        r = np.random.default_rng(4)
        nx, ny, rr = 180, 40, 0.33

        def leaf(name, right, bottom, up, z, mat):
            """책등 쪽이 안으로 말려 들어가는 종이 한 장. 오른쪽 모서리만 둥글다."""
            # 둥근 모서리는 호를 따라 촘촘히 찍는다
            arc = rr * np.sin(np.linspace(0, math.pi / 2, 41)[1:])
            gx = np.concatenate([np.linspace(0, right - px0 - rr, nx - 40), right - px0 - rr + arc])
            rise = 1 - np.exp(-(gx / 0.30) ** 1.25) + 0.10 * np.exp(-((gx - 1.05) / 0.75) ** 2)
            zs = 0.224 + (z - 0.224) * rise
            far = np.clip(gx + px0 - (right - rr), 0, rr)
            bend = rr - np.sqrt(np.maximum(rr * rr - far * far, 0))
            hi, lo = up - bend, bottom + bend
            v = [(px0 + gx[i], lo[i] + (hi[i] - lo[i]) * j / (ny - 1), zs[i]) for j in range(ny) for i in range(nx)]
            f = [(j * nx + i, j * nx + i + 1, (j + 1) * nx + i + 1, (j + 1) * nx + i) for j in range(ny - 1) for i in range(nx - 1)]
            so = mesh_object(name, v, f, mat).modifiers.new("s", "SOLIDIFY")
            so.thickness, so.offset = 0.014, -1
        for i in range(sheets):
            grow = 0.018 * (sheets - 1 - i) + float(r.uniform(-0.004, 0.004))
            leaf(f"s{i}", px1 + grow, py0 - grow * 0.9, py1, 0.25 + i * 0.030, (under, shade_leaf)[i % 2])
        leaf("top", px1, py0, py1, 0.25 + sheets * 0.030, page)
        # 가름끈: 종이 사이에서 나와 아래로 늘어진다
        rib, nt, rout = material("ribbon")
        co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
        tw = add(nt, "ShaderNodeTexWave", {"Vector": co, "Scale": 15.0, "Distortion": 0.3}, bands_direction="Y").outputs[1]
        bs = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": mix(nt, tw, (0.30, 0.165, 0.080), (0.42, 0.250, 0.135)), "Roughness": 0.45, "Sheen Weight": 0.3,
                                                  "Normal": add(nt, "ShaderNodeBump", {"Strength": 0.3, "Distance": 0.01, "Height": tw}).outputs[0]})
        nt.links.new(bs.outputs[0], rout.inputs[0])
        rx, ry = c(62, 326)
        path = [(0, 0.10, 0.40), (0.0, -0.10, 0.40), (0.01, -0.24, 0.36), (0.03, -0.38, 0.27), (0.05, -0.52, 0.245), (0.075, -0.66, 0.10), (0.10, -0.80, 0.022), (0.14, -1.08, 0.018)]
        hw = 0.105
        v = []
        for dx, dy, z in path:
            v += [(rx + dx - hw, ry + dy, z), (rx + dx, ry + dy, z + 0.006), (rx + dx + hw, ry + dy, z)]
        v[-3] = (v[-3][0], v[-3][1] - 0.10, v[-3][2])          # 비스듬히 자른 끝
        f = []
        for i in range(len(path) - 1):
            f += [(3 * i, 3 * i + 1, 3 * i + 4, 3 * i + 3), (3 * i + 1, 3 * i + 2, 3 * i + 5, 3 * i + 4)]
        rb = mesh_object("ribbon", v, f, rib)
        so = rb.modifiers.new("s", "SOLIDIFY")
        so.thickness = 0.012
        if cast:
            catcher((-40, -40, -1), (40, 40, 0))
        world(0.86, WARM)
        light("SUN", (-40, 46, 62), (0, 0, 0), 1.35, 0.42)
        layers.append(shoot(sc, f"{tmp}/note_{int(cast)}.png", 96 if not cast else 48))
    # 책등으로 말려 들어가는 종이의 그늘
    note = layers[0].astype(np.float32)
    x = np.arange(w) / PX - 27
    shade = np.where(x >= 0, 0.20 * np.exp(-np.clip(x, 0, None) / 9), 0)
    rows = slice(round(13 * PX), round(332 * PX))
    note[rows, :, :3] *= (1 - shade)[None, :, None]
    save("diary_notebook.webp", over(note.astype(np.uint8), shade_only(layers[1], 0.62, 0.06, (7 * PX, 5 * PX))), 92)


ALL = {"month": month, "day": day, "notebook": notebook}

if __name__ == "__main__":
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    for one in [a for a in sys.argv[2:] if not a.startswith("--")] or list(ALL):
        ALL[one](folder)
