"""상세 화면의 벽감을 3D 로 만들어 실사 렌더링한다 (Blender Cycles, 2026-12-28 시안 2 "벽감").

  detail_wall.webp          창 햇살이 비스듬히 스치는 흰 회벽. 벽감 둘레까지 한 장이다 (화면 바탕 전체)
  detail_niche.webp         벽감과 돌 선반만 크게 찍은 것. 둘레가 벽 그림에 녹아든다
  detail_*_night.webp       밤: 해가 지고 벽감 위에 숨은 불만 켜져 있다
  detail_jar_shadow_*.webp  병(14·30·100알)이 돌과 벽감 안쪽 벽에 드리우는 그림자
  detail_tag.webp           시작한 날을 적는, 벽에 실로 건 종이 (그림자 포함). 68×87dp, 글자는 앱이 얹는다

돌 선반에는 오늘 담을 구슬이 앉는 얕은 자리가 파여 있다. 다 담으면 빈자리만 남는다 (앱 아이콘과 같은 뜻).
치수는 폭 412dp 화면 기준이고 앱은 화면 폭에 맞춰 통째로 늘이고 줄인다 (NicheArt.kt 의 숫자와 맞춘다).
  *_wide.webp               펼친 폴드·태블릿용 (폭 700dp 기준): 옆으로 긴 벽감

사용: python scripts/main/render_niche.py <임시폴더> [day|night|shadows|tag ...] [--wide] [--quick]   (저장소 루트에서)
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
sys.path[:0] = [HERE]
from render_props import CORE, DETAIL, camera, jute, resample, save, strand, timber  # noqa: E402
from render_room import (  # noqa: E402
    JAR, JAR_H, add, box, catcher, lathe, light, material, math_node, mesh_object, mix, over, plain, ramp, reset, rounded, shoot, world, Tubes)

ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
OLIVE = os.path.join(ROOT, CORE, "olive_stage_16.webp")
QUICK = "--quick" in sys.argv
WIDE = "--wide" in sys.argv
SUFFIX = "_wide" if WIDE else ""
U = 8.0                                    # 1단위 = 8dp
DIST, EYE, DEPTH = 230, 40, 15             # 카메라 거리와 눈높이, 벽감의 깊이
W = 700 if WIDE else 412                   # 그림의 폭 (dp)
LEFT, RIGHT = (120, 580) if WIDE else (76, 336)     # 벽감이 열린 자리
TALL = 340 if WIDE else 392                # 벽감의 높이 (천장에서 돌 앞 모서리까지)
ABOVE, BELOW = (420, 560) if WIDE else (240, 520)   # 벽감 위와 아래로 이어지는 벽
FY = ABOVE + TALL                          # 돌 윗면 앞 모서리의 y
H = FY + BELOW
JAR_X, JAR_Y = 272 if WIDE else 172, 7.5   # 병 가운데 (dp, 앞에서 안쪽으로)
SEAT_X, SEAT_Y, SEAT_R, SEAT_D = 428 if WIDE else 278, 8.0, 4.8, 0.80   # 구슬이 앉는 파인 자리
EDGE = 14                                  # 벽감 그림이 열린 자리보다 넓게 담는 둘레 (dp)
SUN = Vector((0.80, 0.62, -0.50)).normalized()      # 해가 나아가는 쪽: 왼쪽 앞 위에서 든다
JARS = {100: 200, 30: 157, 14: 130}        # 병 크기별 보이는 높이 (dp)
LIP, FACE = 0.55, 1.5                      # 돌이 벽에서 나온 길이와 앞면의 높이


def px(x):
    return (x - W / 2) / U


def z(y):
    return (FY - y) / U


# ---------------------------------------------------------------- 재질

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


def stone():
    """곱게 간 트래버틴: 옆으로 흐르는 옅은 층과, 가까이서만 보이는 메운 구멍 자국."""
    m, nt, out = material("stone")
    p = add(nt, "ShaderNodeSeparateXYZ", {0: add(nt, "ShaderNodeTexCoord").outputs["Object"]}).outputs
    M = lambda op, u, v=0.0: math_node(nt, op, u, v)

    def noise(sx, sy, sz, detail, off, bend=0.0):
        v = add(nt, "ShaderNodeCombineXYZ", {0: M("ADD", M("MULTIPLY", p[0], sx), off), 1: M("MULTIPLY", p[1], sy), 2: M("MULTIPLY", p[2], sz)})
        return add(nt, "ShaderNodeTexNoise", {"Vector": v.outputs[0], "Scale": 1.0, "Detail": detail, "Roughness": 0.6, "Distortion": bend}).outputs[0]
    bed, fine, cloud = noise(0.11, 0.24, 1.3, 4, 3, 1.4), noise(1.9, 2.4, 4.6, 4, 9), noise(0.30, 0.34, 0.5, 4, 40, 0.8)
    scar = ramp(nt, noise(1.5, 2.8, 5.2, 2, 71), [(0.665, (0, 0, 0)), (0.735, (1, 1, 1))])
    t = M("ADD", M("MULTIPLY", bed, 0.38), M("ADD", M("MULTIPLY", fine, 0.22), M("MULTIPLY", cloud, 0.40)))
    col = ramp(nt, t, [(0.36, (0.660, 0.585, 0.490)), (0.50, (0.755, 0.688, 0.598)), (0.64, (0.820, 0.765, 0.688))])
    col = mix(nt, M("MULTIPLY", scar, 0.34), col, (0.42, 0.335, 0.25))
    bump = add(nt, "ShaderNodeBump", {"Strength": 0.5, "Distance": 0.06, "Height": M("SUBTRACT", M("MULTIPLY", fine, 0.2), M("MULTIPLY", scar, 0.7))}).outputs[0]
    b = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": col, "Normal": bump, "Roughness": 0.58, "Specular IOR Level": 0.35})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


def veil(name, through):
    m, nt, out = material(name)
    nt.links.new(add(nt, "ShaderNodeBsdfTransparent", {"Color": (through, through, through, 1)}).outputs[0], out.inputs[0])
    return m


def hidden(ob):
    ob.visible_camera = False
    return ob


# ---------------------------------------------------------------- 벽과 돌

def opening(mat, radius=2.2, fillet=0.18, far=300, n=16):
    """벽 앞면(y=0)에 둥근 네모로 판 자리. 모서리는 살짝 굴리고, 아래 두 귀는 돌에 닿아 각이 진다."""
    x0, x1, top = px(LEFT), px(RIGHT), z(ABOVE)
    pts = []
    for sx, sz, r, start in ((1, 1, radius, 0), (-1, 1, radius, 90), (-1, -1, 0.02, 180), (1, -1, 0.02, 270)):
        ox, oz = (x1 - r if sx > 0 else x0 + r), (top - r if sz > 0 else r - 1.1)      # 아래 끝은 돌 앞면 뒤에 숨는다
        for t in np.linspace(0, 90, n):
            a = math.radians(start + t)
            pts.append((ox + r * math.cos(a), oz + r * math.sin(a), math.cos(a), math.sin(a)))
    rings = [[(x + nx * far, 0, q + nz * far) for x, q, nx, nz in pts]]
    for t in np.linspace(0, 90, 9):
        a = math.radians(t)
        g, y = fillet * (1 - math.sin(a)), fillet * (1 - math.cos(a))
        rings.append([(x + nx * g, y, q + nz * g) for x, q, nx, nz in pts])
    rings.append([(x, DEPTH, q) for x, q, _, _ in pts])
    m = len(pts)
    faces = [(i * m + k, (i + 1) * m + k, (i + 1) * m + (k + 1) % m, i * m + (k + 1) % m) for i in range(len(rings) - 1) for k in range(m)]
    mesh_object("wall", [p for ring in rings for p in ring], faces, mat, smooth=False)


def sill(mat):
    """벽감 바닥의 돌 한 장: 앞 모서리를 굴리고, 오른쪽에 구슬이 앉을 자리를 얕게 팠다."""
    x0, x1, e = px(LEFT), px(RIGHT), 0.13
    cx = px(SEAT_X)
    xs = np.unique(np.concatenate([np.linspace(x0, x1, 90), np.linspace(cx - SEAT_R - 0.3, cx + SEAT_R + 0.3, 150)]))
    rows = [(-LIP, -FACE), (-LIP, -FACE + 0.02), (-LIP, -FACE * 0.5)]
    rows += [(-LIP + e * (1 - math.cos(a)), -e + e * math.sin(a)) for a in np.linspace(0, math.pi / 2, 7)]
    rows += [(y, 0.0) for y in np.concatenate([np.linspace(-LIP + e, SEAT_Y - SEAT_R - 0.3, 14)[1:], np.linspace(SEAT_Y - SEAT_R - 0.3, SEAT_Y + SEAT_R + 0.3, 140)[1:], np.linspace(SEAT_Y + SEAT_R + 0.3, DEPTH + 0.5, 12)[1:]])]
    verts = []
    for y, q in rows:
        for x in xs:
            r = math.hypot(x - cx, y - SEAT_Y) / SEAT_R
            # 가장자리는 손끝에 걸릴 만큼만 굴리고 속은 완만한 그릇이다
            dip = SEAT_D * (1 - r ** 5) if r < 0.98 else SEAT_D * 0.0961 * max(0.0, (1.01 - r) / 0.03) ** 2 if r < 1.01 else 0.0
            verts.append((float(x), float(y), float(q - (dip if q > -e else 0))))
    n = len(xs)
    faces = [(j * n + i, j * n + i + 1, (j + 1) * n + i + 1, (j + 1) * n + i) for j in range(len(rows) - 1) for i in range(n - 1)]
    mesh_object("sill", verts, faces, mat)
    # 밑면과 옆면. 가운데는 파인 자리가 닿지 않게 비운다
    box("under", (x0, -LIP + 0.01, -FACE), (x1, DEPTH, -FACE + 0.3), mat, 0)
    for a, b in ((x0, x0 + 0.3), (x1 - 0.3, x1)):
        box("side", (a, -LIP + 0.04, -FACE), (b, DEPTH, -0.03), mat, 0)


def recess():
    opening(plaster("wall", (0.86, 0.855, 0.845)))
    box("back", (px(LEFT) - 0.5, DEPTH - 0.02, -1), (px(RIGHT) + 0.5, DEPTH + 1, z(ABOVE) + 1), plaster("inside", (0.80, 0.745, 0.667), 0.9), 0)
    sill(stone())


# ---------------------------------------------------------------- 빛

def cove(power, color):
    """벽감 천장 앞쪽에 숨은 긴 등: 위쪽 벽이 가장 밝고 아래로 사그라든다."""
    x0, x1, top = px(LEFT) + 2, px(RIGHT) - 2, z(ABOVE)
    n = 10 if WIDE else 6
    for x in np.linspace(x0, x1, n):
        light("AREA", (x, 1.4, top - 0.35), (x, DEPTH - 2, top * 0.30), power / n, 1.6, color)


def window_mask(path):
    """창살과 창밖 올리브 가지. 흰 곳으로만 해가 든다."""
    cols, w, h, bar, rows = (4, 1280, 1190, 11, 4) if WIDE else (2, 640, 1190, 11, 4)
    im = np.zeros((h, w), np.float32)
    cw, ch = (w - bar * (cols - 1)) / cols, (h - bar * (rows - 1)) / rows
    for i in range(cols):
        for j in range(rows):
            x, y = i * (cw + bar), j * (ch + bar)
            im[int(y):int(y + ch), int(x):int(x + cw)] = 1
    a = cv2.imread(OLIVE, cv2.IMREAD_UNCHANGED)[..., 3].astype(np.float32) / 255
    a = a[:int(a.shape[0] * 0.72)]
    k = h * 0.72 / a.shape[0]
    a = cv2.resize(a, None, fx=k, fy=k, interpolation=cv2.INTER_AREA)
    x, y = int(640 * 0.30), int(h * 0.10)
    part = im[y:y + a.shape[0], x:x + a.shape[1]]
    part *= 1 - a[:part.shape[0], :part.shape[1]] * 0.72
    cv2.imwrite(path, (cv2.GaussianBlur(im, (0, 0), 2.4) * 255).astype(np.uint8))
    return path


def window_sun(tmp, strength):
    """왼쪽 위 창으로 비스듬히 드는 아침 해. 창 그림을 해와 벽 사이에 세워 그림자를 만든다."""
    right = SUN.cross(Vector((0, 0, 1))).normalized()
    up = right.cross(SUN).normalized()
    w, h = 132 if WIDE else 66, 120
    c = Vector((2, 0, z(FY - 180))) - SUN * 150
    m, nt, out = material("window")
    im = bpy.data.images.load(window_mask(f"{tmp}/window{SUFFIX}.png"))
    im.colorspace_settings.name = "Non-Color"
    t = add(nt, "ShaderNodeTexImage", {"Vector": add(nt, "ShaderNodeTexCoord").outputs["UV"]})
    t.image, t.extension = im, "EXTEND"
    nt.links.new(add(nt, "ShaderNodeBsdfTransparent", {"Color": t.outputs[0]}).outputs[0], out.inputs[0])
    corners = ((-1, -1), (1, -1), (1, 1), (-1, 1))
    ob = hidden(mesh_object("window", [tuple(c + right * (a * w / 2) + up * (b * h / 2)) for a, b in corners], [(0, 1, 2, 3)], m, smooth=False))
    for loop, (a, b) in zip(ob.data.uv_layers.new(name="uv").data, corners):
        loop.uv = ((a + 1) / 2, (b + 1) / 2)
    ob.visible_diffuse = ob.visible_glossy = ob.visible_transmission = False
    light("SUN", tuple(-SUN * 500), (0, 0, 0), strength, 0.085, (1, 0.97, 0.925))


def morning(tmp):
    world(0.70, (0.95, 0.98, 1.0))
    light("AREA", (-190, -260, 230), (0, 10, 0), 190000, 140, (0.965, 0.98, 1))
    cove(2050 * (RIGHT - LEFT) / 260, (1, 0.91, 0.79))
    window_sun(tmp, 1.3)


def evening(tmp):
    """해가 지고 숨은 등만 남은 방."""
    world(0.16, (0.98, 0.98, 1.0))
    light("AREA", (-190, -260, 230), (0, 10, 0), 30000, 140, (1, 0.985, 0.965))
    cove(4200 * (RIGHT - LEFT) / 260, (1, 0.86, 0.68))


# ---------------------------------------------------------------- 찍기

def frame(sc, scale, x0=0, x1=None, y0=0, y1=None):
    """그림에서 [x0, x1] × [y0, y1] (dp) 만 찍는다. 원근은 그림 전체와 같다."""
    x1, y1 = W if x1 is None else x1, H if y1 is None else y1
    camera(sc, round(W * scale), round(H * scale), U * scale, DIST, EYE, FY * scale)
    r = sc.render
    r.use_border, r.use_crop_to_border = True, True
    r.border_min_x, r.border_max_x, r.border_min_y, r.border_max_y = x0 / W, x1 / W, 1 - y1 / H, 1 - y0 / H
    r.film_transparent = False


def neutral(im, gain, cast=(0.988, 1.0, 1.006)):
    """하늘빛이 흰 벽을 푸르게 만들지 않게 푸른 자리만 색을 덜어 낸다. 벽감 속의 따뜻한 빛은 그대로 둔다."""
    f = im.astype(np.float32)
    cool = cv2.GaussianBlur(np.clip((f[..., 0] - f[..., 2] + 3) / 5, 0, 1), (0, 0), 3)[..., None]
    grey = (f @ np.array([0.114, 0.587, 0.299], np.float32))[..., None] * np.array(cast, np.float32)
    return np.clip((f * (1 - cool) + grey * cool) * gain, 0, 252).astype(np.uint8)


def melt(im, scale):
    """둘레 EDGE dp 가 뒤의 벽 그림에 녹아들게 알파를 준다."""
    h, w = im.shape[:2]
    ys, xs = np.mgrid[0:h, 0:w].astype(np.float32)
    near = np.minimum(np.minimum(xs, w - 1 - xs), np.minimum(ys, h - 1 - ys)) / (scale * EDGE * 0.7)
    a = np.clip(near, 0, 1)
    return np.dstack([im, (a * a * (3 - 2 * a) * 255).astype(np.uint8)])


def stage(tmp, name, lights, samples, *tone):
    wall_scale, niche_scale = (0.75, 1.5) if QUICK else (1.25, 2.5)
    sc = reset()
    recess()
    lights(tmp)
    frame(sc, wall_scale)
    wall = neutral(shoot(sc, f"{tmp}/wall{name}{SUFFIX}.png", samples)[..., :3], *tone)
    frame(sc, niche_scale, LEFT - EDGE, RIGHT + EDGE, ABOVE - EDGE, FY + 12 + EDGE)
    niche = neutral(shoot(sc, f"{tmp}/niche{name}{SUFFIX}.png", samples)[..., :3], *tone)
    return wall, melt(niche, niche_scale)


def day(tmp):
    wall, niche = stage(tmp, "", morning, 96, 1.05)
    save(DETAIL, f"detail_wall{SUFFIX}.webp", wall, 96)
    save(DETAIL, f"detail_niche{SUFFIX}.webp", niche, 95)


def night(tmp):
    wall, niche = stage(tmp, "_night", evening, 48, 1.0, (0.955, 0.985, 1.01))
    save(DETAIL, f"detail_wall_night{SUFFIX}.webp", wall, 96)
    save(DETAIL, f"detail_niche_night{SUFFIX}.webp", niche, 95)


# ---------------------------------------------------------------- 병 그림자

SHADOW_H = 232             # 그림자 그림의 높이 (dp). 돌 앞 모서리에서 위로


def shadows(tmp):
    """병은 앱이 그리므로 병이 어둡게 한 몫만 남긴다: 병을 세운 장면을 빈 벽감으로 나눈다."""
    def shot(name):
        sc = bpy.context.scene
        frame(sc, 1, LEFT, RIGHT, FY - SHADOW_H, FY)
        return shoot(sc, f"{tmp}/shadow_{name}{SUFFIX}.png", 400)[..., :3].astype(np.float32).mean(-1)

    reset()
    recess()
    morning(tmp)
    bare = shot("none")
    for beads, height in JARS.items():
        reset()
        recess()
        morning(tmp)
        k = height / U / JAR_H
        for ob in (lathe("glass", [(r * JAR_H, h * JAR_H) for r, h in JAR] + [(0.001, JAR_H)], veil("glass", 0.74), 48),
                   lathe("foot", [(0.001, 0.05), (6.2, 0.05), (6.5, 0.5), (0.001, 1.1)], veil("foot", 0.55), 48)):
            hidden(ob).location, ob.scale = (px(JAR_X), JAR_Y, 0), (k,) * 3
        # 8비트 그림의 밝기는 감마가 걸려 있다. 앱도 그 값에 검정을 얹으므로 그대로 나눈다
        a = np.clip(1 - shot(beads) / np.maximum(bare, 1), 0, 1) * 255
        a = cv2.GaussianBlur(a, (0, 0), 1.4)
        # 병이 가린 하늘빛은 벽감 전체를 고르게 조금 어둡게 한다. 그 몫을 빼고, 그림 끝이 줄로 보이지 않게 가장자리를 지운다
        fade = np.clip(np.minimum(np.mgrid[0:a.shape[0], 0:1][0] / 60, np.minimum(np.mgrid[0:1, 0:a.shape[1]][1], np.mgrid[0:1, a.shape[1]:0:-1][1]) / 6), 0, 1)
        a = np.clip(a - np.median(a[:40]), 0, 130) * fade
        save(DETAIL, f"detail_jar_shadow_{beads}{SUFFIX}.webp", np.dstack([np.full((*a.shape, 3), (22, 30, 38), np.float32), a]).astype(np.uint8), 90)


# ---------------------------------------------------------------- 시작한 날을 적은 종이

TAG = (45, 43, 25)         # 종이의 폭과 높이, 못에서 종이 윗단까지 내려온 실 (dp)
BEAD_R, BEAD_UP = 2.9, 8.0  # 실에 꿴 구슬의 반지름과, 구멍에서 구슬 가운데까지 (dp)
HOLE = 3.2                 # 종이 윗단에서 실을 꿴 구멍까지


def cast_only(with_, without):
    """그림자 받는 면에는 창살 그림자도 함께 찍힌다. 물건이 더한 몫만 남긴다 (0~255)."""
    lit = lambda im: 1 - im[..., 3].astype(np.float32) / 255
    return np.clip(1 - lit(with_) / np.maximum(lit(without), 0.02), 0, 1) * 255


def cotton_paper(name):
    """두꺼운 면 종이: 멀리서는 민무늬이고 가까이서만 고운 살결이 보인다. 따뜻한 미색이라 흰 벽과 구분된다."""
    m, nt, out = material(name)
    M = lambda op, p, q=0.0: math_node(nt, op, p, q)
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    noise = lambda scale, detail: add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": scale, "Detail": detail, "Roughness": 0.6}).outputs[0]
    cloud, felt, tooth = noise(0.6, 2.0), noise(5.0, 4.0), noise(18.0, 2.0)
    col = ramp(nt, M("ADD", M("MULTIPLY", cloud, 0.6), M("MULTIPLY", felt, 0.4)), [(0.35, (0.785, 0.735, 0.650)), (0.65, (0.835, 0.790, 0.712))])
    b = add(nt, "ShaderNodeBsdfPrincipled", {
        "Base Color": col, "Roughness": 0.95, "Specular IOR Level": 0.1,
        "Normal": add(nt, "ShaderNodeBump", {"Strength": 0.30, "Distance": 0.05, "Height": M("ADD", M("MULTIPLY", felt, 0.65), M("MULTIPLY", tooth, 0.35))}).outputs[0]})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


def bronze(name):
    """기름 먹인 청동: 짙은 갈색이고 빛은 모서리에만 가늘게 걸린다."""
    m, nt, out = material(name)
    b = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": (0.105, 0.072, 0.046, 1), "Metallic": 0.85, "Roughness": 0.42})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


def drape(x, down):
    """종이의 앞면이 벽에서 뜬 거리: 실에 걸린 윗단은 붙고, 제 무게로 고르게 휘어 아래 끝만 살짝 들린다."""
    w, h, _ = TAG
    v = down / h
    return 0.16 + 0.10 * v + 0.26 * max(v, 0.0) ** 3 + 0.05 * (2 * x / w) ** 2 * v


def sheet(mat, rng):
    """실을 꿴 종이 한 장. 세 변은 곧게 재단하고 아래 한 변만 종이를 뜬 그대로 두었다."""
    w, h, cord = TAG
    nx, nz = 128, 150
    waves = [(2.3, 0.7, 0.16), (6.1, 2.0, 0.13), (14.0, 4.1, 0.09)]
    foot = [sum(a * math.sin(f * 6.283 * i / nx + ph) for f, ph, a in waves) + rng.uniform(-0.10, 0.10) for i in range(nx + 1)]
    verts = []
    for j in range(nz + 1):
        for i in range(nx + 1):
            t = j / nz
            x, down = w * (i / nx - 0.5), (h + foot[i]) * t
            thin = max(0.0, 1 - (1 - t) * h / 1.0)      # 뜬 채로 둔 끝은 얇다
            verts.append((x / U, -drape(x, down) + 0.04 * thin * thin, -(cord + down) / U))
    faces = []
    for j in range(nz):
        for i in range(nx):
            x, down = w * ((i + 0.5) / nx - 0.5), h * (j + 0.5) / nz
            if math.hypot(x, down - HOLE) > 0.62:
                k = j * (nx + 1) + i
                faces.append((k, k + 1, k + nx + 2, k + nx + 1))
    ob = mesh_object("sheet", verts, faces, mat)
    ob.modifiers.new("thick", "SOLIDIFY").thickness = 0.075
    return ob


def hanging(rng):
    """청동 핀에 가는 아마실로 건 종이. 원점은 벽의 핀 자리다. 실은 제 무게로 팽팽해 좁고 긴 세모가 된다."""
    parts = [sheet(cotton_paper("paper"), rng)]
    hole, front, r = -(TAG[2] + HOLE) / U, -drape(0, HOLE), 0.145
    over_pin = [Vector((r * math.cos(a), -0.42, r * math.sin(a))) for a in np.linspace(math.radians(172), math.radians(8), 9)]
    ends = [Vector((s * 0.018, front - 0.055, hole + 0.03)) for s in (-1, 1)]
    into = [Vector((s * 0.012, front + 0.2, hole - 0.01)) for s in (-1, 1)]
    path = [into[0], ends[0]] + [ends[0].lerp(over_pin[0], k) for k in np.linspace(0, 1, 14)[1:-1]] + over_pin
    path += [over_pin[-1].lerp(ends[1], k) for k in np.linspace(0, 1, 14)[1:-1]] + [ends[1], into[1]]
    thread = Tubes()
    strand(thread, resample(path, 0.03), 0.030, rng, plies=2, twist=0.20, hair=0)
    parts.append(mesh_object("thread", thread.v, thread.f, jute("flax", (0.60, 0.52, 0.41), (0.44, 0.36, 0.26))))
    # 이 앱의 구슬 한 알을 종이 바로 위에 꿰었다 (2027-01-01)
    k = BEAD_UP / (TAG[2] + HOLE - 4)
    bpy.ops.mesh.primitive_uv_sphere_add(radius=BEAD_R / U, segments=96, ring_count=64, location=(0, (front - 0.05) * (1 - k) - 0.42 * k, hole + BEAD_UP / U))
    bead = bpy.context.object
    bpy.ops.object.shade_smooth()
    bead.rotation_euler = (0.5, 0.35, 0.3)
    bead.data.materials.append(timber("bead", 71, axis="z", ring=0.10, core=(1.2, 0.4), dye=(0.98, 0.86, 0.74), rough=0.38))
    parts.append(bead)
    pin = lathe("pin", rounded([(0.001, -0.3), (0.13, -0.3), (0.13, 0.50), (0.235, 0.50), (0.235, 0.63), (0.001, 0.63)], 0.035, 5), bronze("bronze"), 96)
    pin.rotation_euler = (math.pi / 2, 0, 0)
    return parts + [pin]


def tag(tmp):
    """벽 왼쪽 위에 걸린 종이. 글자는 앱이 얹는다. 벽에 지는 그림자까지 한 장이다."""
    scale = 2 if QUICK else 5
    w, h, nail = 68, 87, 9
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


ALL = {"day": day, "night": night, "shadows": shadows, "tag": tag}

if __name__ == "__main__":
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    os.makedirs(args[0], exist_ok=True)
    for name in args[1:] or ALL:
        ALL[name](args[0])
