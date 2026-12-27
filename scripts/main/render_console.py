"""상세 화면의 오크 콘솔을 3D 로 만들어 실사 렌더링한다 (Blender Cycles, 2026-12-23 시안 A "콘솔").

  detail_wall.webp          창 햇살과 올리브 그림자가 드는 흰 회벽. 412×602dp, 아래 끝이 상판 바로 위
  detail_console.webp       오크 상판, 황동 손잡이 서랍, 열린 칸, 아래 판. 412×500dp. 앱이 가로로 잘라 높이를 맞춘다
  detail_jar_shadow_*.webp  병(14·30·100알)이 벽과 상판에 드리우는 그림자. 412×602dp 벽 + 상판 자리
  detail_dish.webp          오늘 담을 구슬을 놓는 도자 접시 (그림자 포함). 190×50dp
  detail_tag.webp           시작한 날을 적는, 벽에 끈으로 건 광목 조각 (그림자 포함). 60×78dp, 글자는 앱이 얹는다
  detail_dish_front.webp    그 접시의 앞쪽 테. 구슬 앞에 덧그려 구슬이 접시 안에 앉아 보이게 한다

치수는 폭 412dp 화면 기준이고 앱은 화면 폭에 맞춰 통째로 늘이고 줄인다 (ConsoleArt.kt 의 숫자와 맞춘다).
  *_wide.webp               펼친 폴드·태블릿용 (폭 700dp 기준). 세로 치수는 같고 상판·서랍·칸이 옆으로 길다

사용: python scripts/main/render_console.py <임시폴더> [scene|shadows|dish|tag ...] [--wide] [--quick]   (저장소 루트에서)
"""
import math
import os
import random
import sys

import bpy
import cv2
import numpy as np
from mathutils import Vector

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [HERE, os.path.join(HERE, "..", "calendar")]
import render_room as room  # noqa: E402
from render_calendar_marks import brass, glaze  # noqa: E402
from render_props import CORE, DETAIL, board, camera, jute, resample, save, strand, timber  # noqa: E402
from render_room import (  # noqa: E402
    JAR, JAR_H, add, box, catcher, lathe, light, material, math_node, mesh_object, mix, over, plain, ramp, reset, rounded, shoot, world, Tubes)

ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
OLIVE = os.path.join(ROOT, CORE, "olive_stage_16.webp")
QUICK = "--quick" in sys.argv
U = 8.0                    # 1단위 = 8dp
WIDE = "--wide" in sys.argv
SUFFIX = "_wide" if WIDE else ""
W, H = 700 if WIDE else 412, 1100   # 그림 크기 (dp)
FY = 660                   # 상판 앞 모서리의 y (dp). 이 위는 벽, 아래는 콘솔
OLIVE_UP = 190            # 올리브 가지 그림자를 병과 접시의 그림자가 지는 벽 아래쪽에서 비켜 올린 만큼 (창 그림 px)
CUT = 600                  # 벽 그림과 콘솔 그림을 나누는 y
DIST, EYE, DEPTH = 230, 40, 30
JAR_X, JAR_Y = 246 if WIDE else 162, 12.0   # 병 가운데 (dp, 앞에서 안쪽으로)
SUN = Vector((0.80, 0.62, -0.50)).normalized()   # 해가 나아가는 쪽: 왼쪽 앞 위에서 든다
JARS = {100: 200, 30: 157, 14: 130}   # 병 크기별 보이는 높이 (dp)


def px(x):
    return (x - W / 2) / U


def z(y):
    return (FY - y) / U


# ---------------------------------------------------------------- 재질과 빛

def plaster(name, color, strength=1.0):
    """흙손으로 민 흰 회벽: 넓은 얼룩과 옅은 흙손 자국."""
    m, nt, out = material(name)
    co = add(nt, "ShaderNodeNewGeometry").outputs["Position"]
    noise = lambda scale, detail: add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": scale, "Detail": detail, "Roughness": 0.57, "Distortion": 0.6}).outputs[0]
    wide, trowel, grain = noise(0.045, 3), noise(0.22, 5), noise(2.6, 3)
    col = ramp(nt, math_node(nt, "ADD", math_node(nt, "MULTIPLY", wide, 0.6), math_node(nt, "MULTIPLY", trowel, 0.4)),
               [(0.36, tuple(c * 0.955 for c in color)), (0.62, color)])
    height = math_node(nt, "ADD", trowel, math_node(nt, "MULTIPLY", grain, 0.10))
    b = add(nt, "ShaderNodeBsdfPrincipled", {
        "Base Color": col, "Roughness": 0.86, "Specular IOR Level": 0.2,
        "Normal": add(nt, "ShaderNodeBump", {"Strength": 0.32 * strength, "Distance": 0.5, "Height": height}).outputs[0]})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


def veil(name, through):
    m, nt, out = material(name)
    nt.links.new(add(nt, "ShaderNodeBsdfTransparent", {"Color": (through, through, through, 1)}).outputs[0], out.inputs[0])
    return m


def hidden(ob):
    ob.visible_camera = False
    return ob


def window_mask(path):
    """창살과 창밖 올리브 가지. 흰 곳으로만 해가 든다.

    맨 아래 창살 밑과 오른쪽 창틀 자리는 비워 둔다 (2026-12-27). 창틀이 상판과 서랍 한가운데에 걸려
    병은 그늘에, 접시와 손잡이는 햇볕에 놓였고, 물건마다 그림자의 방향과 세기가 달라 보였다.
    """
    cols = 3 if WIDE else 2
    w, h, edge, bar, rows = 38 + 331 * cols, 1190, 30, 11, 4
    im = np.zeros((h, w), np.float32)
    cw, ch = (w - 2 * edge - bar * (cols - 1)) / cols, 273
    for i in range(cols):
        for j in range(rows):
            x, y = edge + i * (cw + bar), h - edge - (j + 1) * ch - j * bar
            im[int(y):int(y + ch), int(x):int(x + cw)] = 1
    a = cv2.imread(OLIVE, cv2.IMREAD_UNCHANGED)[..., 3].astype(np.float32) / 255
    a = a[:int(a.shape[0] * 0.72)]
    a = cv2.resize(a, None, fx=860 / a.shape[0], fy=860 / a.shape[0], interpolation=cv2.INTER_AREA)
    im[h - edge - ch:, edge:] = 1
    im[:, w - edge:] = 1
    for j in range(1, rows):    # 창살은 오른쪽 끝까지 이어진다
        y = h - edge - j * ch - j * bar
        im[int(y):int(y + bar), w - edge:] = 0
    x, y = w - 400, 60 + h - 900 - OLIVE_UP
    a = a[max(-y, 0):]
    y = max(y, 0)
    part = im[y:y + a.shape[0], x:x + a.shape[1]]
    part *= 1 - a[:part.shape[0], :part.shape[1]] * 0.72
    cv2.imwrite(path, (cv2.GaussianBlur(im, (0, 0), 2.2) * 255).astype(np.uint8))
    return path


def window_sun(tmp, strength):
    """왼쪽 위 창으로 비스듬히 드는 아침 해. 창 그림을 해와 벽 사이에 세워 그림자를 만든다."""
    d = SUN
    right = d.cross(Vector((0, 0, 1))).normalized()
    up = right.cross(d).normalized()
    w, h = 94.3 if WIDE else 64.0, 82.0 * 1190 / 900
    c = Vector((px(W * 0.607), DEPTH, z(FY - 255))) - d * 150 + up * (h - 82.0) / 2
    m, nt, out = material("window")
    im = bpy.data.images.load(window_mask(f"{tmp}/window.png"))
    im.colorspace_settings.name = "Non-Color"
    t = add(nt, "ShaderNodeTexImage", {"Vector": add(nt, "ShaderNodeTexCoord").outputs["UV"]})
    t.image = im
    nt.links.new(add(nt, "ShaderNodeBsdfTransparent", {"Color": t.outputs[0]}).outputs[0], out.inputs[0])
    corners = ((-1, -1), (1, -1), (1, 1), (-1, 1))
    ob = hidden(mesh_object("window", [tuple(c + right * (a * w / 2) + up * (b * h / 2)) for a, b in corners], [(0, 1, 2, 3)], m, smooth=False))
    for loop, (a, b) in zip(ob.data.uv_layers.new(name="uv").data, corners):
        loop.uv = ((a + 1) / 2, (b + 1) / 2)
    ob.visible_diffuse = ob.visible_glossy = ob.visible_transmission = False
    light("SUN", tuple(-d * 500), (0, 0, 0), strength, 0.012, (1, 0.965, 0.91))


def morning(tmp):
    world(0.74, (0.95, 0.98, 1.0))
    light("AREA", (-190, -260, 230), (0, 10, 0), 205000, 140, (0.965, 0.98, 1))
    window_sun(tmp, 1.75)


def stage(tmp, scale, w=W, h=H, front=FY, x=0.0):
    sc = reset()
    camera(sc, round(w * scale), round(h * scale), U * scale, DIST, EYE, front * scale, x)
    return sc


# ---------------------------------------------------------------- 벽과 콘솔

def furniture():
    front = plaster("front", (0.875, 0.870, 0.860), 0.18)
    top = timber("oak", 11, ring=0.55, core=(16, -34), dye=(1.12, 1.05, 0.95))
    inner = timber("inner", 23, ring=0.6, core=(12, -26), dye=(1.08, 1.0, 0.89), rough=0.5, contrast=0.55)
    f = lambda y: z(FY + y)      # 상판 앞 모서리에서 아래로 y dp
    left, right = px(17.5), px(W - 17.5)
    box("wall", (-220, DEPTH, -90), (220, DEPTH + 2, 160), plaster("wall", (0.86, 0.855, 0.845)), 0)
    board("top", -60, 60, DEPTH, -2.6, top, 3)
    # 상판 아래 그늘진 틈 하나를 두고 서랍: 매트한 흰 판, 이음새는 아주 가늘게
    box("gap", (-60, 1.2, f(152)), (60, DEPTH, -2.6), plain("gap", (0.30, 0.265, 0.23), 1), 0)
    box("drawer", (px(19), 0.55, f(148)), (px(W - 19), 2.4, f(28)), front, 0.22)
    for a, b in ((-60, left), (right, 60)):
        box("stile", (a, 0.55, f(460)), (b, 3, f(28)), front, 0.2)
    # 완성한 병을 넣는 열린 칸
    ceil, floor = f(156), f(274)
    box("ceiling", (left, 0.55, ceil - 0.2), (right, DEPTH, ceil + 0.5), inner, 0.12)
    box("floor", (left, 0.55, floor - 1.2), (right, DEPTH, floor), inner, 0.14)
    box("back", (px(10), DEPTH - 3, floor), (px(W - 10), DEPTH - 2, ceil), inner, 0)
    box("side", (left, 1.2, floor), (left + 1, DEPTH, ceil), inner, 0.1)
    box("side", (right - 1, 1.2, floor), (right, DEPTH, ceil), inner, 0.1)
    box("plinth", (px(18.5), 0.55, f(460)), (px(W - 18.5), 3, floor - 1.35), front, 0.2)
    knob = rounded([(0.001, 0), (0.95, 0), (0.62, 0.35), (0.55, 1.0), (1.15, 1.5), (1.42, 2.1), (1.25, 2.7), (0.001, 2.95)], 0.22, 5)
    ob = lathe("knob", knob, brass("brass"), 64)
    ob.rotation_euler, ob.location = (math.pi / 2, 0, 0), (px(W - 62), 0.55, f(80))


def scene(tmp):
    scale = 1 if QUICK else 2.5
    sc = stage(tmp, scale)
    sc.render.film_transparent = False
    furniture()
    morning(tmp)
    im = shoot(sc, f"{tmp}/console.png", 64)[..., :3]
    cut = lambda y: round(y * scale)
    # 오크가 되비친 살구빛이 흰 벽을 누렇게 만들지 않게 벽만 색을 덜어낸다
    edge = cut(FY - U * EYE * DEPTH / (DIST + DEPTH))
    grey = cv2.cvtColor(im[:edge], cv2.COLOR_BGR2GRAY)
    im[:edge] = cv2.addWeighted(im[:edge], 0.45, cv2.merge([grey] * 3), 0.55, 0)
    wall = im[:cut(CUT + 2)]
    save(DETAIL, f"detail_wall{SUFFIX}.webp", cv2.resize(wall, (round(W * min(scale, 1.5)), round((CUT + 2) * min(scale, 1.5))), interpolation=cv2.INTER_AREA), 90)
    save(DETAIL, f"detail_console{SUFFIX}.webp", im[cut(CUT):], 92)


def cast_only(with_, without):
    """그림자 받는 면에는 창살 그림자도 함께 찍힌다. 물건이 더한 몫만 남긴다 (0~255)."""
    lit = lambda im: 1 - im[..., 3].astype(np.float32) / 255
    return np.clip(1 - lit(with_) / np.maximum(lit(without), 0.02), 0, 1) * 255


# ---------------------------------------------------------------- 병 그림자

def shadows(tmp):
    """병은 앱이 그리므로 그림자만 남긴다. 상판과 벽이 그림자를 받는다.

    구슬은 넣지 않는다 (2026-12-27). 담은 수와 상관없는 구슬 더미의 그늘이 접시 뒤 벽에 얼룩처럼 보였다.
    """

    def surfaces():
        catcher((-60, 0, -1), (60, DEPTH, 0))
        catcher((-220, DEPTH, -1), (220, DEPTH + 2, 160))
        morning(tmp)
    sc = stage(tmp, 1)
    surfaces()
    bare = shoot(sc, f"{tmp}/shadow_none.png", 200)[:FY]
    for beads, height in JARS.items():
        sc = stage(tmp, 1)
        k = height / U / JAR_H
        at = (px(JAR_X), JAR_Y, 0)
        parts = [lathe("glass", [(r * JAR_H, h * JAR_H) for r, h in JAR] + [(0.001, JAR_H)], veil("glass", 0.81), 48),
                 lathe("foot", [(0.001, 0.05), (6.2, 0.05), (6.5, 0.5), (0.001, 1.1)], veil("foot", 0.55), 48)]
        for ob in parts:
            hidden(ob).location, ob.scale = at, (k,) * 3
        surfaces()
        a = cast_only(shoot(sc, f"{tmp}/shadow_{beads}.png", 200)[:FY], bare)
        a = np.clip(cv2.GaussianBlur(a, (0, 0), 1.6) - 7, 0, 130)      # 병에 가리는 밑동 자리가 유리 너머로 새까맣게 비치지 않게
        save(DETAIL, f"detail_jar_shadow_{beads}{SUFFIX}.webp", np.dstack([np.full((*a.shape, 3), (22, 30, 38), np.float32), a]).astype(np.uint8), 88)


# ---------------------------------------------------------------- 접시

DISH = rounded([(0.001, 0), (2.9, 0), (3.2, 0.35), (5.6, 0.75), (6.9, 1.75), (6.75, 2.02), (5.5, 1.10), (3.1, 0.72), (0.001, 0.68)], 0.18, 5)


def dish(tmp):
    scale = 2 if QUICK else 4
    w, h, front = 190, 50, 46      # 접시는 110, 나머지는 오른쪽으로 눕는 그림자의 자리
    layers = []
    for part in ("dish", "shadow", "bare", "front"):
        sc = stage(tmp, scale, w, h, front)
        if part == "front":      # 바깥 면만 희게 그려 구슬 앞으로 올 자리를 잰다
            rim = max(range(len(DISH)), key=lambda i: DISH[i][0]) + 3
            glow = lambda name, v: plain(name, (v, v, v), 1)
            lathe("outer", DISH[:rim + 1], glow("white", 1.0), 128).location = (0, 11.0, 0)
            lathe("inner", DISH[rim:], glow("black", 0.0), 128).location = (0, 11.0, 0)
            world(1.0, (1, 1, 1))
        elif part == "bare":
            catcher((-60, 0, -1), (60, DEPTH, 0))
            morning(tmp)
        else:
            ob = lathe("dish", DISH, glaze("glaze", 3, warp=0.25), 128)
            ob.location = (0, 11.0, 0)
            if part == "shadow":
                hidden(ob)
                catcher((-60, 0, -1), (60, DEPTH, 0))
            morning(tmp)
            if part == "dish":
                hidden(box("table", (-60, 0, -1), (60, DEPTH, 0), plain("table", (0.56, 0.37, 0.20), 0.6), 0))
        layers.append(shoot(sc, f"{tmp}/dish_{part}.png", {"dish": 200, "shadow": 200, "bare": 200, "front": 32}[part]))
    body, shade, bare, mask = layers
    a = cast_only(shade, bare)
    ys, xs = np.mgrid[0:a.shape[0], 0:a.shape[1]].astype(np.float32)
    edge = np.minimum(np.minimum(xs, a.shape[1] - 1 - xs), np.minimum(ys, a.shape[0] - 1 - ys)) / (6 * scale)
    shade[..., :3], shade[..., 3] = (22, 30, 38), (np.clip(a - 8, 0, 255) * np.clip(edge, 0, 1)).astype(np.uint8)
    save(DETAIL, "detail_dish.webp", over(body, shade), 94)
    # 뒤쪽 바깥 면은 안 보이므로 흰 자리는 모두 앞쪽 테다
    rim = np.clip((mask[..., :3].max(-1).astype(np.float32) - 90) / 60, 0, 1) * (np.mgrid[0:a.shape[0], 0:1][0] > a.shape[0] * 0.40)
    front_layer = body.copy()
    front_layer[..., 3] = (body[..., 3] * rim).astype(np.uint8)
    save(DETAIL, "detail_dish_front.webp", front_layer, 94)


# ---------------------------------------------------------------- 시작한 날을 적은 천

TAG = (36, 42, 17)         # 천의 폭과 높이, 못에서 천 윗단까지 늘어진 끈 (dp)
HEM, HOLE = 8.0, 3.6       # 천 윗단에서 박음질까지, 끈을 꿴 구멍까지


def cotton(name):
    """바래지 않은 광목: 고르지 않은 올과 드문드문 박힌 목화씨 부스러기."""
    m, nt, out = material(name)
    M = lambda op, p, q=0.0: math_node(nt, op, p, q)
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]

    def noise(scale, detail=2.0):
        return add(nt, "ShaderNodeTexNoise", {"Vector": add(nt, "ShaderNodeMapping", {"Vector": co, "Scale": scale}).outputs[0], "Scale": 1.0, "Detail": detail}).outputs[0]
    weave = M("MULTIPLY", M("ADD", noise((26, 26, 2.2)), noise((2.2, 2.2, 26))), 0.5)
    cloud, fleck = noise((0.35, 0.35, 0.35), 3.0), noise((9, 9, 7), 1.0)
    tone = M("ADD", M("MULTIPLY", weave, 0.75), M("MULTIPLY", cloud, 0.25))
    col = ramp(nt, tone, [(0.30, (0.70, 0.63, 0.515)), (0.52, (0.80, 0.74, 0.635)), (0.74, (0.87, 0.82, 0.73))])
    col = mix(nt, ramp(nt, fleck, [(0.735, (0, 0, 0)), (0.76, (0.55, 0.55, 0.55))]), col, (0.36, 0.26, 0.16))
    b = add(nt, "ShaderNodeBsdfPrincipled", {
        "Base Color": col, "Roughness": 0.95, "Specular IOR Level": 0.1, "Sheen Weight": 0.2,
        "Normal": add(nt, "ShaderNodeBump", {"Strength": 0.45, "Distance": 0.03, "Height": weave}).outputs[0]})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


def drape(x, down):
    """천의 앞면이 벽에서 뜬 거리: 끈에 걸린 윗단은 붙고, 아래로 갈수록 느슨하게 들리며 왼쪽 아래 귀가 조금 말린다."""
    w, h, _ = TAG
    u, v = x / w, down / h
    lift = 0.22 + 0.10 * v + 0.05 * math.sin(5.2 * u + 1.9 * v + 0.6) * v
    return lift + 0.42 * max(0.0, v - 0.62 - 0.5 * (u + 0.5)) ** 1.5 * 4 + 0.05 * math.sin(math.pi * (u + 0.5))


def cloth(mat, rng, sheet):
    """천 한 장. 맨 뒤 장은 왼쪽 아래로 살짝 비켜 있다. 마름질한 가장자리는 곧지 않고 올이 풀려 있다."""
    w, h, cord = TAG
    nx, nz = 88, 112
    ragged = [[rng.uniform(-0.22, 0.22) for _ in range(nz + 1)] for _ in range(4)]
    spot = lambda x, down: (x / U, -drape(x, down) + 0.12 * sheet, -(cord + down) / U)
    verts = []
    for j in range(nz + 1):
        for i in range(nx + 1):
            s, t = i / nx, j / nz
            x = -w / 2 + w * s + (1 - s) ** 24 * ragged[0][j] + s ** 24 * ragged[1][j] - 0.9 * sheet
            down = h * t + (1 - t) ** 24 * ragged[2][i] + t ** 24 * ragged[3][i] + 0.7 * sheet
            verts.append(spot(x, down))
    faces = []
    for j in range(nz):
        for i in range(nx):
            x, down = -w / 2 + w * (i + 0.5) / nx, h * (j + 0.5) / nz
            if math.hypot(x, down - HOLE) > 0.75:      # 끈을 꿴 구멍
                k = j * (nx + 1) + i
                faces.append((k, k + 1, k + nx + 2, k + nx + 1))
    parts = [mesh_object(f"cloth{sheet}", verts, faces, mat)]
    parts[0].modifiers.new("thick", "SOLIDIFY").thickness = 0.035
    loose = Tubes()
    for _ in range(28):
        side = rng.choice("lllbbr")
        a, r = rng.random(), rng.uniform(0.5, 2.1)
        x, down, dx, dz = {"l": (-w / 2, h * a, -1, 0), "r": (w / 2, h * a, 1, 0), "b": (w * (a - 0.5), h, 0, 1)}[side]
        bend = rng.uniform(-1.0, 1.0)
        pts = [Vector(spot(x + dx * r * k + (bend * k * k if dz else 0), down + dz * r * k + (bend * k * k if dx else 0) + 0.5 * k * k)) for k in (-0.2, 0.3, 0.7, 1.0)]
        loose.add(pts, [0.018, 0.016, 0.013, 0.008], 4)
    parts.append(mesh_object(f"loose{sheet}", loose.v, loose.f, mat))
    return parts


def hanging(rng):
    """황동 못에 삼끈으로 건 천 두 장. 원점은 벽의 못 자리다."""
    w, h, cord = TAG
    parts = [ob for sheet in (0, 1) for ob in cloth(cotton(f"cotton{sheet}"), rng, sheet)]
    seam = Tubes()
    for i in range(17):
        x = -w / 2 + 1.9 + i * (w - 3.8) / 17
        pts = [Vector(((x + d) / U, -drape(x + d, HEM) - out, -(cord + HEM) / U)) for d, out in ((0, -0.02), (0.3, 0.03), (1.0, 0.03), (1.3, -0.02))]
        seam.add(pts, [0.024] * 4, 5)
    parts.append(mesh_object("seam", seam.v, seam.f, plain("thread", (0.90, 0.86, 0.78), 0.8)))
    twine = Tubes()
    hole = -(cord + HOLE) / U
    front = -drape(0, HOLE)
    loop = [Vector(p) for p in ((0.02, front + 0.25, hole + 0.02), (-0.03, front - 0.10, hole + 0.12), (-0.16, front - 0.10, hole + 0.72), (-0.22, -0.42, hole + 1.45),
                                (-0.17, -0.48, -0.10), (0.0, -0.48, 0.17), (0.17, -0.48, -0.10), (0.21, -0.40, hole + 1.4), (0.13, front - 0.14, hole + 0.68), (0.04, front - 0.12, hole + 0.12), (0.03, front + 0.25, hole))]
    strand(twine, resample(loop, 0.05), 0.058, rng, plies=2, twist=0.36, hair=3)
    parts.append(mesh_object("twine", twine.v, twine.f, jute("jute", (0.62, 0.48, 0.31), (0.36, 0.25, 0.14))))
    nail = lathe("nail", rounded([(0.001, -0.3), (0.09, -0.3), (0.09, 0.55), (0.22, 0.58), (0.205, 0.68), (0.001, 0.73)], 0.025, 4), brass("brass"), 64)
    nail.rotation_euler = (math.pi / 2, 0, 0)
    return parts + [nail]


def tag(tmp):
    """벽 왼쪽 위에 걸린 천. 글자는 앱이 얹는다. 벽에 지는 그림자까지 한 장이다."""
    scale = 2 if QUICK else 5
    w, h, nail = 60, 78, 11
    layers = []
    for part in ("tag", "shadow", "bare"):
        sc = reset()
        camera(sc, w * scale, h * scale, U * scale, DIST + DEPTH, -(h / 2 - nail) / U, nail * scale)
        if part != "bare":
            for ob in hanging(random.Random(5)):
                if part == "shadow":
                    hidden(ob)
        if part != "tag":
            catcher((-60, 0, -60), (60, 2, 60))
        world(0.74, (0.95, 0.98, 1.0))
        light("AREA", (-190, -290, 190), (0, 0, -5), 205000, 140, (0.965, 0.98, 1))
        light("SUN", tuple(-SUN * 500), (0, 0, 0), 1.75, 0.09, (1, 0.965, 0.91))
        if part == "tag":
            hidden(box("wall", (-60, 0, -60), (60, 2, 60), plain("wall", (0.86, 0.855, 0.845), 0.9), 0))
        layers.append(shoot(sc, f"{tmp}/tag_{part}.png", 200))
    body, shade, bare = layers
    a = cast_only(shade, bare)
    shade[..., :3], shade[..., 3] = (22, 30, 38), np.clip(a - 6, 0, 255).astype(np.uint8)
    save(DETAIL, "detail_tag.webp", over(body, shade), 94)


ALL = {"scene": scene, "shadows": shadows, "dish": dish, "tag": tag}

if __name__ == "__main__":
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    os.makedirs(args[0], exist_ok=True)
    for name in args[1:] or ALL:
        ALL[name](args[0])
