"""도자기 벽걸이 달력을 3D 로 만들어 실사 렌더링한다 (Blender Cycles, 2026-12-23 사진 시안).

  calendar_board.webp        유약 바른 도자기 판 + 오크 막대 + 삼끈 + 황동 못 42개 (달력 화면)
  day_tiles.webp             1~31 이 눌려 찍힌 도자기 타일 (7×5 칸)      day_tile_ink.webp  그 홈에 스민 안료 (앱이 색을 입힌다)
  day_pin / day_hoop / day_bud.webp   타일을 건 황동 못 · 특별한 날의 붉은 흙 고리 · 일정이 있는 날의 흙 구슬
  month_plaque_<1~12>.webp   월 명패 (영어 / drawable-ko 는 한국어)       weekday_stamps.webp   판에 찍은 요일 (월~일, 영어는 한 글자)
  holiday_bar.webp           연휴에 걸치는 붉은 흙 막대

모양은 모두 이 파일의 좌표와 도장 글꼴(scripts/calendar/fonts: Cutive, Hahmlet — 둘 다 SIL OFL 1.1)로 만들었다. 사진·AI 그림은 쓰지 않는다.
단위 1 = 화면 폭 411dp 에서 1dp. 빛은 다른 화면과 같은 왼쪽 위.
사용: python scripts/calendar/render_ceramic_calendar.py <임시폴더> [board|tiles|marks|plaques|weekdays ...] [--quick]   (저장소 루트에서)
"""
import math
import os
import random
import sys

import bpy
import cv2
import numpy as np
from mathutils import Vector
from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "record"))
from render_record_boards import TILT, camera  # noqa: E402
from render_props import jute, resample, save, shade_only, strand  # noqa: E402
from render_room import (  # noqa: E402
    add, box, catcher, lathe, light, material, math_node, mesh_object, mix, oak, over, ramp, reset, rounded, shoot, world, Tubes)

CORE = "core/designsystem/src/main/res/drawable-nodpi"
CORE_KO = "core/designsystem/src/main/res/drawable-ko-nodpi"
CALENDAR = "feature/calendar/src/main/res/drawable-nodpi"
LATIN, HANGUL = (os.path.join(HERE, "fonts", f) for f in ("cutive_stamp.ttf", "hahmlet_stamp.ttf"))

# ---------------------------------------------------------------- 치수 (CalendarDayArt.kt · CeramicBoard.kt 와 같은 값)
CELL_W, CELL_H, COLS, ROWS = 46, 48, 7, 6
ART_W, ART_H = 400, 496           # 판 그림 전체
SLAB_W, SLAB_TOP, SLAB_BOTTOM = 350, 84, 474       # 위에서부터 잰 자리
BAR_W, BAR_TOP, BAR_BOTTOM = 366, 60, 87
NAIL = 11                         # 벽못
PLAQUE_Y, PLAQUE_W, PLAQUE_H = 116, 150, 36        # 명패 가운데
ARROW_X = 118                     # 판에 찍은 앞뒤 화살표
WEEKDAY_Y, GRID_TOP = 151, 163
TILE_W, TILE_H, TILE_ART = 38.5, 39.5, 56          # 타일과 그 그림 한 칸
PIN_UP = 13.6                     # 타일 가운데에서 못 구멍까지
NUMBER_DOWN = 3.0                 # 타일 가운데에서 숫자 가운데까지
SLAB_THICK, TILE_THICK = 8.0, 4.4
LEVEL = 1 / math.cos(TILT)        # 카메라가 조금 아래에서 봐 세로가 줄어 보이는 만큼 미리 늘려 놓는다


WINDOW = (-0.150, 0.215)          # 유약에 비치는 창의 방향 (왼쪽 위)


def lamp(size):
    """왼쪽 위 창. 유약에 비치도록 하늘에도 창살이 있는 창을 하나 둔다."""
    world(1.0, (1, 1, 1))
    w = bpy.context.scene.world.node_tree
    bg = next(n for n in w.nodes if n.type == "BACKGROUND")
    d = add(w, "ShaderNodeSeparateXYZ", {0: add(w, "ShaderNodeTexCoord").outputs["Generated"]})
    x, y, z = d.outputs
    m = lambda op, a, b=0.0: math_node(w, op, a, b)
    dx, dz = m("ABSOLUTE", m("SUBTRACT", x, WINDOW[0])), m("ABSOLUTE", m("SUBTRACT", z, WINDOW[1]))
    inside = lambda v, edge, soft: ramp(w, v, [(max(0, edge - soft), (1, 1, 1)), (edge + soft, (0, 0, 0))])
    pane = m("MULTIPLY", m("MULTIPLY", inside(dx, 0.062, 0.008), inside(dz, 0.090, 0.008)), m("LESS_THAN", y, 0.0))
    bars = m("MULTIPLY", m("GREATER_THAN", dx, 0.006), m("GREATER_THAN", dz, 0.006))
    w.links.new(mix(w, m("MULTIPLY", pane, bars), (0.56, 0.556, 0.548), (8.5, 8.35, 8.0)), bg.inputs[0])
    d = size * 3.0
    light("AREA", (-d * 0.62, -d * 0.74, d * 0.70), (0, 0, 0), 7.7 * d * d, d * 0.32)


# ---------------------------------------------------------------- 재질

IVORY, CLAY = (0.835, 0.800, 0.735), (0.44, 0.250, 0.130)


def glaze(name, seed, body=IVORY, clay=CLAY, speck=1.0, edge=1.0, warp=1.0, dome=0.0):
    """무광 백유 (2026-12-23 사용자 요청, 반광택에서 한 단계 낮춤): 빛이 맺히지 않고 분처럼 번진다. 얇게 발린 모서리에서 붉은 흙이 비치고, 철점이 드문드문 핀다."""
    m, nt, out = material(name)
    co = add(nt, "ShaderNodeVectorMath", {0: add(nt, "ShaderNodeNewGeometry").outputs["Position"], 1: (seed * 37.1, 0, seed * 91.7)}).outputs[0]
    noise = lambda scale, detail=3.0, rough=0.5: add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": scale, "Detail": detail, "Roughness": rough}).outputs[0]
    cloud, fine = noise(0.018, 4.0, 0.6), noise(0.35, 4.0, 0.65)
    col = ramp(nt, cloud, [(0.34, tuple(c * k for c, k in zip(body, (0.93, 0.925, 0.90)))), (0.62, body)])
    # 철점: 크고 작은 점 두 겹
    for scale, size, keep, dark in ((0.115, 0.085, 0.62, 0.72), (0.34, 0.12, 0.70, 0.45)):
        v = add(nt, "ShaderNodeTexVoronoi", {"Vector": co, "Scale": scale, "Randomness": 1.0})
        pick = add(nt, "ShaderNodeSeparateColor", {0: v.outputs["Color"]}).outputs[0]
        r = math_node(nt, "ADD", v.outputs["Distance"], math_node(nt, "MULTIPLY", math_node(nt, "SUBTRACT", fine, 0.5), 0.08))
        dot = ramp(nt, r, [(size * 0.35, (1, 1, 1)), (size, (0, 0, 0))])
        gate = math_node(nt, "GREATER_THAN", pick, keep)
        col = mix(nt, math_node(nt, "MULTIPLY", math_node(nt, "MULTIPLY", dot, gate), dark * speck), col, (0.20, 0.105, 0.050))
    # 유약이 얇은 자리(둘레 모서리, 도장 자국의 턱, 구멍 입구)는 모양을 만들 때 꼭짓점에 적어 둔다
    thin = add(nt, "ShaderNodeAttribute", attribute_name="thin").outputs["Fac"]
    thin = math_node(nt, "MULTIPLY", thin, math_node(nt, "ADD", 0.45, math_node(nt, "MULTIPLY", fine, 1.1)))
    col = mix(nt, math_node(nt, "MINIMUM", math_node(nt, "MULTIPLY", thin, 0.62 * edge), 0.8), col, clay)
    wave = math_node(nt, "ADD", math_node(nt, "MULTIPLY", noise(0.020, 1.0), 1.7 * warp), math_node(nt, "MULTIPLY", noise(0.075, 1.0), 0.50 * warp))
    wave = math_node(nt, "ADD", wave, math_node(nt, "MULTIPLY", fine, 0.030))
    wave = math_node(nt, "ADD", wave, math_node(nt, "MULTIPLY", noise(1.3, 3.0, 0.7), 0.11))      # 손끝에 걸리는 고운 결
    if dome:      # 큰 판은 아주 조금 배가 불러 창이 한 자리에만 비친다
        p = add(nt, "ShaderNodeSeparateXYZ", {0: add(nt, "ShaderNodeNewGeometry").outputs["Position"]})
        r2 = math_node(nt, "ADD", math_node(nt, "MULTIPLY", p.outputs[0], p.outputs[0]), math_node(nt, "MULTIPLY", p.outputs[2], p.outputs[2]))
        wave = math_node(nt, "SUBTRACT", wave, math_node(nt, "MULTIPLY", r2, dome))
    bump = add(nt, "ShaderNodeBump", {"Strength": 1.0, "Distance": 1.0, "Height": wave}).outputs[0]
    b = add(nt, "ShaderNodeBsdfPrincipled", {
        "Base Color": col, "Roughness": math_node(nt, "ADD", 0.58, math_node(nt, "MULTIPLY", fine, 0.18)), "Specular IOR Level": 0.30,
        "Coat Weight": 0.10, "Coat Roughness": 0.45, "Normal": bump})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


def brass(name):
    """오래 쓴 황동: 가장자리는 닳아 밝고 면에는 옅은 녹이 앉았다."""
    m, nt, out = material(name)
    co = add(nt, "ShaderNodeNewGeometry").outputs["Position"]
    n = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 0.9, "Detail": 5.0, "Roughness": 0.65}).outputs[0]
    b = add(nt, "ShaderNodeBsdfPrincipled", {
        "Base Color": ramp(nt, n, [(0.35, (0.20, 0.125, 0.055)), (0.62, (0.62, 0.42, 0.17))]), "Metallic": 0.92, "Roughness": ramp(nt, n, [(0.35, (0.55,) * 3), (0.65, (0.30,) * 3)]),
        "Normal": add(nt, "ShaderNodeBump", {"Strength": 0.25, "Distance": 0.10, "Height": n}).outputs[0]})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


def red_clay(name):
    """유약을 바르지 않고 구운 붉은 흙."""
    m, nt, out = material(name)
    co = add(nt, "ShaderNodeNewGeometry").outputs["Position"]
    n = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 0.8, "Detail": 7.0, "Roughness": 0.72}).outputs[0]
    b = add(nt, "ShaderNodeBsdfPrincipled", {
        "Base Color": ramp(nt, n, [(0.34, (0.31, 0.092, 0.042)), (0.66, (0.50, 0.175, 0.088))]), "Roughness": 0.72, "Specular IOR Level": 0.28,
        "Normal": add(nt, "ShaderNodeBump", {"Strength": 0.5, "Distance": 0.22, "Height": n}).outputs[0]})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


# ---------------------------------------------------------------- 흙을 눌러 만든 판

BAR_ART_W, BAR_ART_H, BAR_LEN, BAR_THIN = 340, 14, 328, 5.0      # 연휴 막대 그림과 막대 (HolidayBar.kt 와 같은 값)
PRESS = 12            # 도장 그림의 단위당 px


def stamp(w, h, marks):
    """도장 자국 (0~1). marks = [(글, 글꼴, 크기, x, z, 굵기)], x·z 는 판 가운데가 0, 위가 +."""
    img = Image.new("L", (round(w * PRESS), round(h * PRESS)), 0)
    d = ImageDraw.Draw(img)
    for text, path, size, x, z, fat in marks:
        font = ImageFont.truetype(path, round(size * PRESS))
        d.text(((w / 2 + x) * PRESS, (h / 2 - z) * PRESS), text, font=font, fill=255, anchor="ls", stroke_width=round(fat * PRESS), stroke_fill=255)
    return np.asarray(img, np.float32) / 255


def centred(text, path, size, x, z, fat):
    """글자 모양의 한가운데가 (x, z) 에 오게 놓는다."""
    l, t, r, b = ImageFont.truetype(path, round(size * PRESS)).getbbox(text, anchor="ls")
    return text, path, size, x - (l + r) / 2 / PRESS, z + (t + b) / 2 / PRESS, fat


def groove(mask, wall=0.30):
    """눌린 깊이: 벽이 살짝 비스듬하고 바닥이 둥글다."""
    k = wall * PRESS
    return cv2.GaussianBlur(mask, (0, 0), k)


def clay(name, w, h, radius, thick, edge, step, mat, press=None, depth=0.9, holes=(), bow=0.0, seed=0, at=(0, 0, 0), tilt=0.0):
    """뒷면이 y=0, 앞면이 y=-thick 인 둥근 네모 판. 앞면에 [press] 를 깊이 depth 로 누르고 [holes] = (x, z, 반지름) 를 뚫는다."""
    nx, nz = max(8, round(w / step)), max(8, round(h / step))
    rng = np.random.default_rng(seed)
    u, v = np.meshgrid(np.linspace(-1, 1, nx), np.linspace(-1, 1, nz))
    # 가장자리 근처를 촘촘하게
    x, z = u * w / 2, v * h / 2
    ax, az = np.abs(x) - (w / 2 - radius), np.abs(z) - (h / 2 - radius)
    corner = (ax > 0) & (az > 0)
    m, d = np.maximum(ax, az), np.hypot(ax, az)
    k = np.where(corner, m / np.maximum(d, 1e-6), 1.0)
    x = np.where(corner, np.sign(x) * (w / 2 - radius + ax * k), x)
    z = np.where(corner, np.sign(z) * (h / 2 - radius + az * k), z)
    inset = np.where(corner, radius - d * k, np.minimum(w / 2 - np.abs(x), h / 2 - np.abs(z)))
    # 손으로 다듬은 윤곽: 가장자리가 아주 조금 흔들린다
    a = np.arctan2(z / h, x / w)
    wob = sum(rng.normal(0, 1) * np.cos(n * a + rng.random() * 6.28) for n in (2, 3, 5)) * 0.0036 * min(w, h, 60)
    s = 1 + wob / (min(w, h) / 2)
    t = np.clip(inset / edge, 0, 1)
    y = thick - edge * (1 - np.sqrt(np.clip(1 - (1 - t) ** 2, 0, 1)))
    y += bow * (1 - (2 * x / w) ** 2 * 0.5 - (2 * z / h) ** 2 * 0.5)
    thin = np.exp(-((inset - edge * 0.30) / (edge * 0.30)) ** 2)
    if press is not None:
        px = ((x + w / 2) * PRESS).astype(np.float32)
        pz = ((h / 2 - z) * PRESS).astype(np.float32)
        dent = cv2.remap(groove(press), px, pz, cv2.INTER_LINEAR)
        y -= dent * depth
        thin = np.maximum(thin, np.exp(-((dent - 0.10) / 0.10) ** 2) * (dent > 0.01) * 0.55)
    for hx, hz, r in holes:
        e = np.hypot(x - hx, z - hz)
        y -= np.clip((r + 0.5 - e) / 0.8, 0, 1) * thick * 0.85
        y -= np.exp(-np.clip(e - r, 0, None) / 0.7) * 0.25
        thin = np.maximum(thin, np.exp(-((e - r - 0.35) / 0.5) ** 2) * 0.9)
    x, z = x * s, z * s
    c, sn = math.cos(tilt), math.sin(tilt)
    pivot = holes[0][1] if holes else 0
    x, z = x * c - (z - pivot) * sn, x * sn + (z - pivot) * c + pivot
    vs = np.stack([x + at[0], -y + at[1], z + at[2]], -1).reshape(-1, 3)
    i = np.arange(nx * nz).reshape(nz, nx)
    quads = np.stack([i[:-1, :-1], i[:-1, 1:], i[1:, 1:], i[1:, :-1]], -1).reshape(-1, 4)
    # 둘레를 벽까지 내린다
    loop = np.concatenate([i[0, :-1], i[:-1, -1], i[-1, :0:-1], i[:0:-1, 0]])
    low = vs[loop].copy()
    low[:, 1] = at[1]
    n0 = len(vs)
    j = np.arange(len(loop))
    skirt = np.stack([loop, n0 + j, n0 + (j + 1) % len(loop), np.roll(loop, -1)], -1)
    return grid_object(name, np.concatenate([vs, low]), np.concatenate([quads, skirt]), mat, np.concatenate([thin.ravel(), np.zeros(len(low))]))


def grid_object(name, verts, quads, mat, thin):
    me = bpy.data.meshes.new(name)
    me.vertices.add(len(verts))
    me.vertices.foreach_set("co", verts.astype(np.float32).ravel())
    me.loops.add(len(quads) * 4)
    me.loops.foreach_set("vertex_index", quads.astype(np.int32).ravel())
    me.polygons.add(len(quads))
    me.polygons.foreach_set("loop_start", np.arange(0, len(quads) * 4, 4, dtype=np.int32))
    me.polygons.foreach_set("use_smooth", np.ones(len(quads), bool))
    me.update(calc_edges=True)
    me.attributes.new("thin", "FLOAT", "POINT").data.foreach_set("value", thin.astype(np.float32))
    ob = bpy.data.objects.new(name, me)
    ob.data.materials.append(mat)
    bpy.context.collection.objects.link(ob)
    return ob


def pin(x, z, y, length, mat, radius=1.8, up=0.30, turn=0.0):
    """위로 조금 들린 황동 못. (x, y, z) 는 벽에 박힌 자리."""
    r = radius
    ob = lathe("pin", rounded([(0.01, length), (r, length), (r, 0)], r * 0.42, 5), mat, 28)
    ob.rotation_euler = (math.pi / 2 - up, 0, turn)
    ob.location = (x, y, z)
    return ob


# ---------------------------------------------------------------- 판

def cell(col, row):
    """칸 가운데 (x, z). z 는 그림 가운데가 0."""
    return (col - 3) * CELL_W, (ART_H / 2 - (GRID_TOP + (row + 0.5) * CELL_H)) * LEVEL


def knot(x, z, y, mat, rng):
    """막대 위에 앉은 옭매듭과 풀린 끝."""
    t = Tubes()
    pts = []
    for a in np.linspace(0, 2 * math.pi, 40):
        pts.append(Vector((x + 2.5 * (math.sin(a) + 2 * math.sin(2 * a)) * 0.62, y + 1.6 * math.sin(3 * a), z + 4.6 + 2.5 * (math.cos(a) - 2 * math.cos(2 * a)) * 0.62)))
    strand(t, resample(pts, 0.8), 1.75, rng, twist=1.1)
    for k in range(9):
        a = rng.uniform(-0.9, 0.9)
        p = Vector((x + rng.uniform(-1, 1), y - 1.5, z + 2))
        t.add([p, p + Vector((math.sin(a) * 3, -1.6, -1.2)), p + Vector((math.sin(a) * 5.2, -1.2, -3.4 - rng.random() * 1.8))], [0.36, 0.32, 0.20], 5)
    mesh_object("knot", t.v, t.f, mat)


def board(tmp):
    s = 2.75
    w, h = round(ART_W * s), round(ART_H * s)
    up = lambda top: (ART_H / 2 - top) * LEVEL
    layers = []
    for cast in (False, True):
        sc = reset()
        camera(sc, w, h, s)
        rng = random.Random(7)
        slab_h = (SLAB_BOTTOM - SLAB_TOP) * LEVEL
        mid = up((SLAB_TOP + SLAB_BOTTOM) / 2)
        # 앞뒤 화살표도 도장으로 찍혀 있다
        press = np.zeros((round(slab_h * PRESS), round(SLAB_W * PRESS)), np.float32)
        for sx in (-1, 1):
            cx, cy = (SLAB_W / 2 + sx * ARROW_X) * PRESS, (PLAQUE_Y - SLAB_TOP) * LEVEL * PRESS
            p = np.array([(cx - sx * 2.6 * PRESS, cy - 5.4 * PRESS), (cx + sx * 2.8 * PRESS, cy), (cx - sx * 2.6 * PRESS, cy + 5.4 * PRESS)], np.int32)
            cv2.polylines(press, [p], False, 1.0, round(1.7 * PRESS), cv2.LINE_AA)
        clay("slab", SLAB_W, slab_h, 9, SLAB_THICK, 3.4, 0.5, inked(glaze("slab", 3, dome=3.3e-4), press, SLAB_W, slab_h, (0, mid)), press, 1.0, bow=1.2, seed=5, at=(0, 0, mid))
        # 오크 막대: 판 앞뒤를 문다
        k = 2.545
        bar = box("bar", (-BAR_W / 2 / k, -15 / k, up(BAR_BOTTOM) / k), (BAR_W / 2 / k, 0, up(BAR_TOP) / k), oak("bar", "x", 23, -0.20), 0.55)
        bar.modifiers["b"].segments = 5
        bar.scale = (k, k, k)
        # 벽못과 삼끈
        metal = brass("brass")
        ob = lathe("nail", rounded([(0.01, 13), (4.0, 13), (4.0, 10.6), (1.6, 10.2), (1.6, 0)], 0.7, 5), metal, 48)
        ob.rotation_euler, ob.location = (math.pi / 2 - 0.16, 0, 0), (0, 0, up(NAIL + 3))
        rope = jute("rope", (0.62, 0.43, 0.235), (0.36, 0.225, 0.110))
        ends = 122
        t = Tubes()
        pts = [Vector((-ends, -7, up(BAR_TOP) + 5)), Vector((-ends * 0.5, -6.4, up(BAR_TOP) + 26.2)), Vector((-9, -5.4, up(NAIL) - 1.4)), Vector((0, -5.2, up(NAIL) + 2.4)),
               Vector((9, -5.4, up(NAIL) - 1.4)), Vector((ends * 0.5, -6.4, up(BAR_TOP) + 26.2)), Vector((ends, -7, up(BAR_TOP) + 5))]
        strand(t, resample(pts, 0.9), 1.75, rng, twist=1.1, hair=5)
        mesh_object("rope", t.v, t.f, rope)
        for sx in (-1, 1):
            knot(sx * ends, up(BAR_TOP) - 0.6, -7.5, rope, rng)
        for r in range(ROWS):
            for c in range(COLS):
                x, z = cell(c, r)
                pin(x, z + PIN_UP, -SLAB_THICK + 1.5, 10.5, metal, up=0.30 + rng.uniform(-0.05, 0.05), turn=rng.uniform(-0.10, 0.10))
        if cast:
            catcher((-900, 0.4, -900), (900, 3, 900))
        lamp(280)
        layers.append(shoot(sc, f"{tmp}/board_{int(cast)}.png", 72 if not cast else 48))
    art = over(layers[0], shade_only(layers[1], 0.60, 0.10, (16 * s, 14 * s)))
    save(CALENDAR, "calendar_board.webp", art, 90)



def inked(mat, press, w, h, at, strength=1.22):
    """도장 자국에 검은 안료를 스민 [mat]. 자국 그림을 판 앞면에 그대로 비춘다."""
    nt = mat.node_tree
    img = bpy.data.images.new("press", press.shape[1], press.shape[0], float_buffer=True)
    img.colorspace_settings.name = "Non-Color"
    a = ink_mask(press)[::-1]
    img.pixels.foreach_set(np.stack([a, a, a, np.ones_like(a)], -1).astype(np.float32).ravel())
    img.update()
    img.pack()
    pos = add(nt, "ShaderNodeSeparateXYZ", {0: add(nt, "ShaderNodeNewGeometry").outputs["Position"]})
    uv = add(nt, "ShaderNodeCombineXYZ", {0: math_node(nt, "ADD", math_node(nt, "MULTIPLY", math_node(nt, "SUBTRACT", pos.outputs[0], at[0]), 1 / w), 0.5),
                                          1: math_node(nt, "ADD", math_node(nt, "MULTIPLY", math_node(nt, "SUBTRACT", pos.outputs[2], at[1]), 1 / h), 0.5)}).outputs[0]
    tex = add(nt, "ShaderNodeTexImage", {"Vector": uv}, image=img, extension="CLIP").outputs[0]
    bsdf = next(n for n in nt.nodes if n.type == "BSDF_PRINCIPLED")
    old = bsdf.inputs["Base Color"].links[0].from_socket
    nt.links.new(mix(nt, math_node(nt, "MINIMUM", math_node(nt, "MULTIPLY", tex, strength), 0.985), old, (0.040, 0.030, 0.026)), bsdf.inputs["Base Color"])
    return mat


def ink_mask(mask, seed=1):
    """홈에 스민 안료: 가장자리는 조금 안쪽에서 멎고, 닦여 나간 자리가 옅다."""
    h, w = mask.shape
    rng = np.random.default_rng(seed)
    blot = cv2.resize(rng.normal(0, 1, (max(3, h // 34), max(3, w // 34))).astype(np.float32), (w, h), interpolation=cv2.INTER_CUBIC)
    grain = cv2.resize(rng.normal(0, 1, (max(3, h // 5), max(3, w // 5))).astype(np.float32), (w, h), interpolation=cv2.INTER_LINEAR)
    soft = cv2.GaussianBlur(mask, (0, 0), 1.6)
    edge = np.clip((soft - 0.50 - blot * 0.05 - grain * 0.045) / 0.16, 0, 1)
    return edge * np.clip(0.94 - np.clip(blot * 0.10 + grain * 0.05, -0.05, 0.4), 0, 1)


# ---------------------------------------------------------------- 날짜 타일

def tile_press(day):
    size = 17.6
    return stamp(TILE_W, TILE_H, [centred(str(day), LATIN, size, 0, -NUMBER_DOWN, 0.42)])


def tiles(tmp):
    s = 3.5
    side = round(TILE_ART * s)
    W, H = side * 7, side * 5
    ink = np.zeros((H, W), np.float32)
    layers = []
    for cast in (False, True):
        sc = reset()
        camera(sc, W, H, s)
        for day in range(1, 32):
            c, r = (day - 1) % 7, (day - 1) // 7
            x, z = (c - 3) * TILE_ART, (2 - r) * TILE_ART * LEVEL
            rng = random.Random(day * 17)
            tilt = math.radians(rng.uniform(-1.9, 1.9))
            press = tile_press(day)
            clay(f"t{day}", TILE_W, TILE_H, 5.2, TILE_THICK, 1.9, 0.22, glaze(f"g{day}", day, speck=0.9, warp=0.5) if day <= 6 else bpy.data.materials[f"g{(day - 1) % 6 + 1}"],
                 press, 0.95, holes=[(0, PIN_UP, 2.3)], bow=0.9, seed=day, at=(x, 0, z), tilt=tilt)
            if not cast:
                ink_in(ink, ink_mask(press, day), (c + 0.5) * side, (r + 0.5) * side, s, tilt)
        if cast:
            catcher((-600, 0.02, -600), (600, 3, 600))
        lamp(420)
        layers.append(shoot(sc, f"{tmp}/tiles_{int(cast)}.png", 72 if not cast else 48))
    shade = shade_only(layers[1], 0.66, 0.08, (1, 1))
    # 칸 가장자리에서 그림자를 0 으로 (줄여 그릴 때 옆 칸이 번지지 않게)
    e = np.minimum(np.arange(side), np.arange(side)[::-1]) / (side * 0.07)
    e = np.clip(e, 0, 1)
    shade[..., 3] = (shade[..., 3] * np.tile(np.minimum.outer(e, e), (5, 7))).astype(np.uint8)
    save(CORE, "day_tiles.webp", over(layers[0], shade), 90)
    save(CORE, "day_tile_ink.webp", np.dstack([np.full((H, W, 3), 255, np.uint8), (ink * 255).astype(np.uint8)]), 90)


def ink_in(sheet, mask, cx, cy, s, tilt):
    """도장 그림을 타일이 기운 만큼 돌려 칸에 옮긴다. 카메라가 6° 아래에서 봐 앞면은 조금 위로 비친다."""
    h, w = mask.shape
    k = s / PRESS
    lift = TILE_THICK * math.tan(TILT) * s
    c, sn = math.cos(tilt) * k, math.sin(tilt) * k
    hole = h / 2 - PIN_UP * PRESS
    ox, oy = cx, cy - PIN_UP * s - lift
    m = np.float32([[c, sn, ox - c * w / 2 - sn * hole], [-sn, c, oy + sn * w / 2 - c * hole]])
    big = cv2.warpAffine(cv2.GaussianBlur(mask, (0, 0), 1 / k * 0.42), m, (sheet.shape[1], sheet.shape[0]), flags=cv2.INTER_LINEAR)
    np.maximum(sheet, big, out=sheet)


# ---------------------------------------------------------------- 못 · 고리 · 구슬

def shot(tmp, name, side, scale, build, back=0.0, strength=0.62, folder=CORE, samples=96):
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
    save(folder, f"{name}.webp", over(layers[0], shade_only(layers[1], strength, 0.08, (rim, rim))), 93)


def hoop():
    """못에 건 붉은 흙 고리: 손으로 말아 굵기가 고르지 않다."""
    t = Tubes()
    n, rng = 96, random.Random(4)
    ph = [rng.random() * 6.28 for _ in range(4)]
    pts, rad = [], []
    for i in range(n + 1):
        a = 2 * math.pi * i / n
        r = 16.7 + 0.22 * math.sin(2 * a + ph[0]) + 0.14 * math.sin(3 * a + ph[1])
        pts.append(Vector((r * math.cos(a), -1.35, r * math.sin(a))))
        rad.append(1.32 + 0.10 * math.sin(3 * a + ph[2]) + 0.07 * math.sin(7 * a + ph[3]))
    t.add(pts, rad, 18)
    mesh_object("hoop", t.v, t.f, red_clay("clay"))


def bud():
    ob = lathe("bud", [(max(0.01, 2.5 * math.sin(a)), 1.7 - 2.0 * math.cos(a)) for a in np.linspace(0, math.pi, 20)], red_clay("clay"), 40)
    ob.rotation_euler = (math.pi / 2, 0, 0)


def holiday_bar(tmp):
    """연휴 막대: 이어진 날짜 타일 아래쪽에 가로로 걸치는 가는 붉은 흙 막대. 앱이 필요한 길이만큼 잘라 이어 붙인다."""
    s = 4
    pw, ph = round(BAR_ART_W * s), round(BAR_ART_H * s)
    layers = []
    for cast in (False, True):
        sc = reset()
        camera(sc, pw, ph, s)
        # 손으로 민 가락: 둥근 끝, 고르지 않은 굵기, 타일에 닿게 납작하다
        t, r, rng = Tubes(), BAR_THIN / 2, random.Random(6)
        ends = [(BAR_LEN / 2 - r + r * math.sin(a), r * math.cos(a)) for a in np.linspace(math.pi / 2 - 0.12, 0, 7)]
        xs = np.linspace(-BAR_LEN / 2 + r + 3, BAR_LEN / 2 - r - 3, 60)
        spine = [(-x, k) for x, k in ends] + [(x, r + rng.uniform(-0.13, 0.13)) for x in xs] + ends[::-1]
        t.add([Vector((x, 0, rng.uniform(-0.06, 0.06))) for x, _ in spine], [k for _, k in spine], 20)
        roll = mesh_object("roll", t.v, t.f, red_clay("clay"))
        roll.scale, roll.location = (1, 0.55, 1), (0, -r * 0.5, 0)
        if cast:
            catcher((-600, 0.02, -600), (600, 3, 600))
        lamp(200)
        layers.append(shoot(sc, f"{tmp}/bar_{int(cast)}.png", 72 if not cast else 48))
    save(CORE, "holiday_bar.webp", over(layers[0], shade_only(layers[1], 0.55, 0.08, (2 * s, 2 * s))), 93)


def marks(tmp):
    shot(tmp, "day_pin", 18, 7, lambda: pin(0, 0, 3.0, 9.0, brass("b")), strength=0.62)
    shot(tmp, "day_hoop", 46, 4, hoop)
    shot(tmp, "day_bud", 12, 8, bud)


# ---------------------------------------------------------------- 명패와 요일

MONTHS = ["January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"]


def plaque_marks(month, korean):
    if not korean:
        # 가장 긴 September 도 못에 닿지 않는 크기. 글자 밑선은 달마다 같다
        name, size = MONTHS[month - 1], 16.4
        return [(name, LATIN, size, -ImageFont.truetype(LATIN, round(size * PRESS)).getlength(name) / PRESS / 2, -4.9, 0.36)]
    size, gap = 21.5, 1.6
    num = ImageFont.truetype(LATIN, round(size * PRESS)).getlength(str(month)) / PRESS
    han = ImageFont.truetype(HANGUL, round(size * 0.93 * PRESS)).getlength("월") / PRESS
    x = -(num + gap + han) / 2
    return [(str(month), LATIN, size, x, -7.8, 0.42), ("월", HANGUL, size * 0.93, x + num + gap, -7.4, 0.0)]


def plaques(tmp, languages=(False, True)):
    s = 3.4
    cw, ch = PLAQUE_W + 14, PLAQUE_H + 14
    pw, ph = round(cw * s), round(ch * s)
    for korean in languages:
        layers = []
        for cast in (False, True):
            sc = reset()
            camera(sc, pw * 2, ph * 6, s)
            metal = brass("brass")
            for i in range(12):
                x, z = (i % 2 - 0.5) * pw / s, (2.5 - i // 2) * ph / s * LEVEL
                press = stamp(PLAQUE_W, PLAQUE_H, plaque_marks(i + 1, korean))
                rng = random.Random(i + 50)
                clay(f"p{i}", PLAQUE_W, PLAQUE_H, 5, 5.0, 2.0, 0.25, inked(glaze(f"p{i}", 40 + i, speck=0.9, warp=0.6), press, PLAQUE_W, PLAQUE_H, (x, z)), press, 1.0, bow=0.6, seed=90 + i, at=(x, 0, z))
                for sx in (-1, 1):
                    dome = lathe("stud", [(0.01, 1.9), (1.2, 1.75), (2.3, 1.2), (3.0, 0.3), (3.0, -1.0)], metal, 40)
                    dome.rotation_euler, dome.location = (math.pi / 2, 0, 0), (x + sx * (PLAQUE_W / 2 - 10), -5.2, z + rng.uniform(-0.3, 0.3))
            if cast:
                catcher((-600, 0.02, -600), (600, 3, 600))
            lamp(420)
            layers.append(shoot(sc, f"{tmp}/plaque_{int(korean)}{int(cast)}.png", 72 if not cast else 48))
        for i in range(12):
            x0, y0 = (i % 2) * pw, (i // 2) * ph
            top, low = (a[y0:y0 + ph, x0:x0 + pw] for a in layers)
            save(CORE_KO if korean else CORE, f"month_plaque_{i + 1}.webp", over(top, shade_only(low, 0.62, 0.08, (5 * s, 5 * s))), 91)


WEEK = {False: list("MTWTFSS"), True: list("월화수목금토일")}
WEEK_INK = {5: (0x34, 0x59, 0x7F), 6: (0xA8, 0x34, 0x26)}


def weekdays(_tmp):
    """판에 찍은 요일: 안료 + 홈 아래 턱이 받는 가는 빛. 작은 글자라 2D 로 그린다."""
    s, w, h = 4, CELL_W, 18
    for korean, names in WEEK.items():
        sheet = np.zeros((h * s, w * s * 7, 4), np.float32)
        for i, name in enumerate(names):
            mark = centred(name, HANGUL if korean else LATIN, 12.5 if korean else 13.2, 0, 0, 0.0 if korean else 0.26)
            press = stamp(w, h, [mark])
            a = cv2.resize(ink_mask(press, i), (w * s, h * s), interpolation=cv2.INTER_AREA)
            g = cv2.resize(cv2.GaussianBlur(press, (0, 0), 3), (w * s, h * s), interpolation=cv2.INTER_AREA)
            lit = np.clip(np.roll(g, (3, 2), (0, 1)) - g, 0, 1) * 0.75
            dark = np.clip(np.roll(g, (-3, -2), (0, 1)) - g, 0, 1) * 0.22
            rgb = np.array(WEEK_INK.get(i, (0x33, 0x2B, 0x27)), np.float32)[::-1] / 255
            alpha = 1 - (1 - a) * (1 - lit) * (1 - dark)
            color = (a[..., None] * rgb + (1 - a[..., None]) * (lit[..., None] * np.float32([0.97, 0.99, 1.0]) + dark[..., None] * np.float32([0.10, 0.14, 0.20]))) / np.maximum(alpha, 1e-4)[..., None]
            sheet[:, i * w * s:(i + 1) * w * s] = np.dstack([np.clip(color, 0, 1), alpha])
        save(CORE_KO if korean else CORE, "weekday_stamps.webp", (sheet * 255).astype(np.uint8), 92)


JOBS = {"board": board, "tiles": tiles, "marks": marks, "bar": holiday_bar, "plaques": plaques, "plaques_en": lambda tmp: plaques(tmp, (False,)), "weekdays": weekdays}

if __name__ == "__main__":
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    os.makedirs(CORE_KO, exist_ok=True)
    for one in [a for a in sys.argv[2:] if not a.startswith("--")] or ["board", "tiles", "marks", "bar", "plaques", "weekdays"]:
        JOBS[one](folder)
