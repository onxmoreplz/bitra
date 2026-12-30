"""보관함의 벽과 가구를 3D 로 렌더링한다 (Blender Cycles, 2026-12-30 사용자 시안).

회벽에 황동 난간을 두른 책 선반과 종이 카드를 걸고, 아래 마루에는 병을 넣는 오크 진열장이 선다. 해는 왼쪽 앞 위 하나다.
진열장은 병이 늘면 층이 늘어나야 해서 토막으로 찍는다: 상판, 층(칸 하나와 그 아래 이름표를 붙이는 앞판), 다리.
앞면은 카메라에서 같은 거리라 어느 층을 이어 붙여도 어긋나지 않는다.

  archive_wall.webp              햇살이 비스듬히 스치는 회벽. 화면에 고정된다
  archive_shelf.webp             왼쪽 벽 끝에서 나온 책 선반과 벽 그림자   archive_shelf_rail.webp  책 앞을 지나는 황동 난간
  archive_blank_1~7.webp         다이어리 사이의 빈 책 (해가 없다)
  archive_card.webp              벽에 붙인 종이. 앱이 글 길이에 맞춰 가운데를 늘인다
  archive_vitrine_top / _bay_1~3 / _foot.webp   진열장   archive_plate.webp  병 이름을 적는 황동 이름표
  archive_bowl.webp              빈 칸에 놓는 구슬 그릇   archive_floor.webp  걸레받이와 마루 (메인 화면의 그림을 옮긴다)

치수는 dp 이고 앱의 ArchiveShelf.kt·Vitrine.kt 와 같아야 한다.
사용: python3 scripts/main/render_archive_room.py <임시폴더> [이름 ...] [--quick]   (저장소 루트에서)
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
sys.path.insert(0, HERE)
from render_archive import faded  # noqa: E402
from render_niche import cotton_paper  # noqa: E402
from render_props import ARCHIVE, LIST, ROOT, book_cloth, camera, eased, resample, save, timber, unseen  # noqa: E402
from render_room import (  # noqa: E402
    Tubes, add, box, catcher, lathe, light, material, mesh_object, plain, reset, shoot, world)

QUICK = "--quick" in sys.argv
U, DIST = 8.0, 230                     # 1단위 = 8dp, 카메라 거리 (단위)
INK = (30, 44, 58)                     # 벽 그림자의 색 (BGR)
OAK = (0.91, 0.82, 0.735)               # 시안의 조금 가라앉은 오크
LIT, SHADED = (222, 231, 236), (176, 186, 193)      # 햇살이 든 벽과 그늘진 벽 (BGR)


def out(tmp):
    return tmp if QUICK else ARCHIVE


def sun(k=1.0, sky=0.36):
    """왼쪽 앞 위에서 드는 해. 그림자는 오른쪽 아래로 진다."""
    a, e = math.radians(56), math.radians(32)
    d = Vector((math.cos(e) * math.cos(a), math.cos(e) * math.sin(a), -math.sin(e)))
    light("SUN", tuple(-d * 500), (0, 0, 0), 2.5 * k, 0.09, (1, 0.955, 0.90))
    light("AREA", (-150, -190, 120), (0, 8, 0), 26000 * k, 140, (1, 0.97, 0.93))
    world(sky)


def stage(frame, eye, scale):
    """frame = (왼쪽, 오른쪽, 위, 아래) dp. 원점은 앞면(y=0) 의 (0, 0)."""
    left, right, above, below = frame
    sc = reset()
    w, h = round((left + right) * scale), round((above + below) * scale)
    camera(sc, w, h, U * scale, DIST, eye, above * scale)
    sc.camera.data.shift_x = (w / 2 - left * scale) / w
    return sc


def merged(solid, both, shade, floor=0.05, ink=INK):
    """물건은 그대로 두고 벽과 바닥에 진 그림자만 옅은 갈색으로 얹는다."""
    own, all_ = (i[..., 3].astype(np.float32) / 255 for i in (solid, both))
    cast = np.clip((all_ - own) / np.maximum(1 - own, 1e-3), 0, 1) * (own < 0.99)
    cast = np.clip((cast - floor) / (1 - floor), 0, 1) * shade
    a = own + cast * (1 - own)
    rgb = (solid[..., :3] * own[..., None] + np.array(ink, np.float32) * (cast * (1 - own))[..., None]) / np.maximum(a, 1e-6)[..., None]
    return np.dstack([rgb, a * 255]).clip(0, 255).astype(np.uint8)


def twice(tmp, name, frame, eye, scale, build, behind, shade, samples=120, k=1.0):
    """물건만, 그리고 그림자까지 두 번 찍어 합친다. behind(True) 는 그림자를 받는 면, behind(False) 는 되비추는 면."""
    layers = []
    for cast in (False, True):
        sc = stage(frame, eye, scale)
        build()
        behind(cast)
        sun(k)
        layers.append(shoot(sc, f"{tmp}/{name}_{int(cast)}.png", samples // 3 if cast else samples))
    return merged(layers[0], layers[1], shade)


def calmer(img, keep=0.88):
    """나무의 붉은 기를 덜어 시안의 가라앉은 오크로."""
    rgb = img[..., :3].astype(np.float32)
    grey = rgb.mean(2, keepdims=True)
    img[..., :3] = np.clip(grey + (rgb - grey) * keep, 0, 255)
    return img


def wall_at(y):
    def behind(cast):
        if cast:
            catcher((-400, y, -300), (400, y + 2, 300))
        else:
            unseen(box("wall", (-400, y, -300), (400, y + 2, 300), plain("wall", (0.70, 0.66, 0.60), 1), 0))
    return behind


def brass(name="brass", rough=0.30):
    """손때가 앉은 황동: 군데군데 흐리고 모서리가 밝다."""
    m, nt, end = material(name)
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    n = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 1.4, "Detail": 5.0, "Roughness": 0.65}).outputs[0]
    ramp_ = add(nt, "ShaderNodeValToRGB", {0: n})
    ramp_.color_ramp.elements[0].position, ramp_.color_ramp.elements[1].position = 0.34, 0.68
    ramp_.color_ramp.elements[0].color, ramp_.color_ramp.elements[1].color = (0.36, 0.235, 0.105, 1), (0.66, 0.475, 0.245, 1)
    rgh = add(nt, "ShaderNodeMapRange", {"Value": n, "To Min": rough + 0.16, "To Max": rough}).outputs[0]
    b = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": ramp_.outputs[0], "Metallic": 1.0, "Roughness": rgh})
    nt.links.new(b.outputs[0], end.inputs[0])
    return m


# ---------------------------------------------------------------- 벽

def fractal(shape, cell, seed, octaves=5, keep=0.55, stretch=1.0):
    """여러 굵기의 얼룩을 겹친 무늬 (평균 0, 표준편차 1)."""
    rng, total = np.random.default_rng(seed), np.zeros(shape, np.float32)
    h, w = shape
    for o in range(octaves):
        c = max(cell / 2 ** o, 1.0)
        grid = rng.normal(0, 1, (int(h / c) + 4, int(w / (c * stretch)) + 4)).astype(np.float32)
        big = cv2.resize(grid, (round(grid.shape[1] * c * stretch), round(grid.shape[0] * c)), interpolation=cv2.INTER_CUBIC)
        total += big[:h, :w] * keep ** o
    return (total - total.mean()) / total.std()


def wall(tmp):
    """창 너머로 든 햇살이 회벽을 비스듬히 스친다. 글을 적는 바탕이라 그늘의 경계는 흐리게 두고 흙손 자국만 또렷하다.
    벽은 평평해서 모형을 만들지 않고, 흙손이 지나간 높낮이에 스치는 빛을 바로 셈한다."""
    s = 1.75
    h, w = round(920 * s), round(412 * s)
    y, x = np.mgrid[0:h, 0:w].astype(np.float32) / s
    # 비스듬한 두 줄기 햇살: 위 왼쪽은 그늘, 가운데와 오른쪽 아래가 밝다
    along = (x - 206) * 0.82 + (y - 460) * 0.57
    across = -(x - 206) * 0.57 + (y - 460) * 0.82 + fractal((h, w), 260 * s, 4, 2) * 9
    beam = lambda at, half, soft: 1 / (1 + np.exp(-(half - np.abs(across - at)) / soft))
    t = 0.40 + 0.50 * beam(-30, 95, 30) + 0.46 * beam(330, 150, 40) + 0.26 * beam(-330, 50, 36)
    t *= 1 - 0.16 * np.clip((x - 300) / 112, 0, 1) ** 2 - 0.10 * np.clip((60 - x) / 60, 0, 1)
    # 흙손 자국: 옆으로 길게 눌린 결, 군데군데 겹친 켜의 모서리, 고운 모래
    broad, sweep_, grit = fractal((h, w), 90 * s, 7, 4), fractal((h, w), 13 * s, 8, 4, 0.6, 2.6), fractal((h, w), 2.6, 9, 2)
    coat = np.tanh(fractal((h, w), 60 * s, 12, 6, 0.62, 1.6) * 5)
    height = cv2.GaussianBlur(broad * 3.0 + sweep_ * 0.62 + coat * 0.42, (0, 0), 0.9) + grit * 0.05
    gy, gx = np.gradient(height)
    relief = np.clip((gx * 0.8 + gy * 0.6) * 0.20, -0.16, 0.16)
    t = t + relief + broad * 0.018
    t = np.clip(t, -0.1, 1.1)[..., None]
    img = np.array(SHADED, np.float32) * (1 - t) + np.array(LIT, np.float32) * t
    img += np.random.default_rng(1).normal(0, 0.9, (h, w))[..., None]
    save(out(tmp), "archive_wall.webp", img.clip(0, 255).astype(np.uint8), 93)


# ---------------------------------------------------------------- 책 선반

SHELF = (345, 70, 100, 100)             # 선반 끝(오른쪽)에서 왼쪽, 오른쪽, 앞 윗모서리 위, 아래
SHELF_DEPTH, SHELF_THICK = 9.0, 10 / U
SHELF_EYE = 22
RAIL, POSTS = 17 / U, (-23, -147, -271)      # 난간 높이, 기둥 자리 (dp)


def shelf_plank():
    ob = box("plank", (-90, 0, -SHELF_THICK), (0, SHELF_DEPTH, 0), timber("oak", 27, ring=0.40, core=(8.0, -19.0), dye=OAK), 0.14)
    return ob


def railing():
    """선반 앞 위를 지나는 가는 황동 봉. 기둥이 판자를 감싸 내려가 아래에서 받친다."""
    mat, t = brass(), Tubes()
    y, r = -0.42, 0.155
    curl = [Vector((-2.4 + q * 0.3, y, RAIL)) for q in range(3)] + [Vector((-1.42, y, RAIL - 0.06)), Vector((-1.18, y, RAIL - 0.28)), Vector((-1.12, y, RAIL - 0.62))]
    line = [Vector((x, y, RAIL)) for x in np.linspace(-90, -2.5, 60)] + resample(curl, 0.08)
    t.add(line, [r] * len(line), 16)
    parts = []
    for x in (p / U for p in POSTS):
        bottom = -SHELF_THICK - 0.42
        bend = [Vector((x, y, bottom + 0.6)), Vector((x, y, bottom + 0.35)), Vector((x, y + 0.10, bottom + 0.10)), Vector((x, y + 0.35, bottom)), Vector((x, y + 0.6, bottom))]
        line = [Vector((x, y, z)) for z in np.linspace(RAIL, bottom + 0.65, 24)] + resample(bend, 0.06) + [Vector((x, q, bottom)) for q in np.linspace(0.3, SHELF_DEPTH, 12)]
        t.add(line, [r * 0.92] * len(line), 16)
        for z, rad in ((RAIL, 0.29), (0.14, 0.24)):
            parts.append(ball((x, y, z), rad, mat))
        # 판자 아래에서 조이는 둥근 너트와 벽에 닿는 접시
        parts.append(turned("nut", [(0.001, 0), (0.42, 0), (0.46, 0.10), (0.40, 0.34), (0.22, 0.42), (0.001, 0.42)], (x, y + 0.42, bottom - 0.42), mat))
    parts.append(ball((-1.12, y - 0.02, RAIL - 0.72), 0.23, mat))
    parts.append(mesh_object("rail", t.v, t.f, mat))
    return parts


def ball(at, r, mat):
    bpy.ops.mesh.primitive_uv_sphere_add(radius=r, segments=40, ring_count=24, location=at)
    bpy.ops.object.shade_smooth()
    bpy.context.object.data.materials.append(mat)
    return bpy.context.object


def turned(name, profile, at, mat):
    ob = lathe(name, profile, mat, 48)
    ob.location = at
    return ob


def shelf(tmp):
    scale = 2 if QUICK else 3

    def build():
        shelf_plank()
        for ob in railing():
            unseen(ob)
        # 책은 앱이 그린다. 여기서는 벽에 그림자만 드리운다
        rng = random.Random(3)
        x = -146 / U
        while x < -30 / U:
            w = rng.uniform(1.3, 1.6)
            unseen(box("book", (x, 0.9, 0.3), (x + w, 7.6, rng.uniform(7.8, 9.9)), plain("book", (0.45, 0.36, 0.28), 1), 0.1))
            x += w
    img = calmer(twice(tmp, "shelf", SHELF, SHELF_EYE, scale, build, wall_at(SHELF_DEPTH), 0.36))
    save(out(tmp), "archive_shelf.webp", faded(img, right=round(24 * scale), bottom=round(34 * scale), top=round(12 * scale)), 93)
    sc = stage(SHELF[:3] + (40,), SHELF_EYE, scale)
    railing()
    shelf_plank().is_holdout = True      # 판자 뒤로 숨은 황동은 그림에서 뺀다
    unseen(box("books", (-18, 0.8, 0), (-4, 7.6, 9), plain("books", (0.45, 0.33, 0.24), 1), 0.1))
    sun()
    save(out(tmp), "archive_shelf_rail.webp", shoot(sc, f"{tmp}/rail.png", 160), 92)


# 빈 책: 높이, 두께 (dp), 천 색, 기울기(도)
BLANKS = (
    (64, 11.0, (0.375, 0.285, 0.195), 0),
    (69, 11.5, (0.455, 0.370, 0.270), 0),
    (66, 11.0, (0.270, 0.105, 0.060), 0),
    (62, 10.5, (0.400, 0.290, 0.190), 0),
    (70, 12.0, (0.500, 0.420, 0.315), 0),
    (65, 10.5, (0.215, 0.155, 0.105), 0),
    (67, 10.5, (0.165, 0.165, 0.095), -7),
)
BLANK = (14, 26, 86, 10)               # 책등 왼쪽 아래에서 왼쪽, 오른쪽, 위, 아래


def blanks(tmp):
    scale, cm = 4, 2.4 / U               # 천의 결은 cm 기준이라 1cm = 2.4dp 로 줄인다
    for i, (h, t, color, lean) in enumerate(BLANKS, 1):
        H, T, D, c = h / 2.4, t / 2.4, 22.0, 0.30

        def build():
            def u(off, back):
                pts = [(T - off, back)] + [(T - off, y) for y in (5.2, 4.2)] + [(T - off - 0.24, 3.6), (T - off - 0.24, 3.2), (T - off, 2.5)]
                r = T / 2 - off
                pts += [(T / 2 + math.cos(a) * r, 1.9 - math.sin(a) * r * 0.78) for a in np.linspace(0, math.pi, 23)]
                return pts + [(off, 2.5), (off + 0.24, 3.2), (off + 0.24, 3.6), (off, 4.2), (off, 5.2), (off, back)]
            ring = u(0, D) + u(c, D)[::-1]
            n, zs = len(ring), np.linspace(0, H, 40)
            v = [(x, y, z) for z in zs for x, y in ring]
            f = [(a * n + j, a * n + (j + 1) % n, (a + 1) * n + (j + 1) % n, (a + 1) * n + j) for a in range(len(zs) - 1) for j in range(n)]
            f += [tuple(range(n))[::-1], tuple((len(zs) - 1) * n + j for j in range(n))]
            cover = mesh_object("cover", v, f, book_cloth("cover", color), smooth=False)
            b = cover.modifiers.new("b", "BEVEL")
            b.width, b.segments, b.limit_method, b.angle_limit = 0.10, 3, "ANGLE", 1.1
            pages = box("pages", (c + 0.1, 2.4, 0.3), (T - c - 0.1, D - 0.5, H - 0.42), plain("pages", (0.80, 0.735, 0.62), 0.9), 0.05)
            for ob in (cover, pages):
                ob.scale = (cm,) * 3
                ob.location = (0, 0.5, 0)
                ob.rotation_euler = (0, math.radians(lean), 0)

        def behind(cast):
            if cast:
                catcher((-60, 0, -1), (60, SHELF_DEPTH, 0))
            else:
                unseen(box("plank", (-60, 0, -1), (60, SHELF_DEPTH, 0), plain("plank", (0.50, 0.36, 0.22), 1), 0))
                unseen(box("wall", (-200, SHELF_DEPTH, -60), (200, SHELF_DEPTH + 1, 200), plain("wall", (0.70, 0.66, 0.60), 1), 0))
        img = twice(tmp, f"blank_{i}", BLANK, SHELF_EYE, scale, build, behind, 0.62, 100)
        save(out(tmp), f"archive_blank_{i}.webp", faded(img, left=8, right=24, bottom=12), 90)


# ---------------------------------------------------------------- 종이 카드

CARD, CARD_SIDE = (136, 78), 14


def card(tmp):
    """벽에 붙인 두꺼운 면 종이. 두 변은 곧게 자르고 오른쪽과 아래는 뜯은 자국이 남았다."""
    scale, (w, h) = 4, CARD
    wave = lambda t, s: sum(a * math.sin(f * 6.283 * t + s * k) for f, k, a in ((2.3, 1.1, 0.30), (7.1, 2.3, 0.22), (17.0, 3.7, 0.16), (31.0, 5.1, 0.10)))

    def build():
        nx, nz, v = 170, 100, []
        for j in range(nz + 1):
            for i in range(nx + 1):
                s, t = i / nx, j / nz
                x, z = (w + wave(t, 1.0)) * s, (h + wave(s, 2.0)) * t
                lift = 0.10 + 0.20 * s ** 6 * t ** 3 + 0.10 * (1 - s) ** 8 * t ** 6 + 0.05 * math.sin(s * 3.1) * t
                v.append((x / U, -lift, -z / U))
        f = [(j * (nx + 1) + i, j * (nx + 1) + i + 1, (j + 1) * (nx + 1) + i + 1, (j + 1) * (nx + 1) + i) for j in range(nz) for i in range(nx)]
        mesh_object("sheet", v, f, cotton_paper("paper")).modifiers.new("t", "SOLIDIFY").thickness = 0.06
    img = twice(tmp, "card", (CARD_SIDE, w + CARD_SIDE, CARD_SIDE, h + CARD_SIDE), -h / 2 / U, scale, build, wall_at(0), 0.50)
    a = img[..., 3:] > 250
    grey = img[..., :3].astype(np.float32).mean(2, keepdims=True)      # 얼룩은 밝기로만 남기고 미색 하나로 맞춘다
    lifted = np.clip((grey / np.median(grey[a]) - 1) * 0.6 + 1, 0.8, 1.05) * np.array((226, 235, 240))
    img[..., :3] = np.where(a, lifted, img[..., :3])
    save(out(tmp), "archive_card.webp", faded(img, left=16, top=16, right=20, bottom=20), 96)


# ---------------------------------------------------------------- 진열장

WIDE, POST = 520, 14                   # 진열장의 폭, 양옆 기둥 (dp)
SIDE_L, SIDE_R = 14, 30                # 그림에 담는 둘레
TOP, TOP_ABOVE = 24, 16                # 상판 앞면에서 첫 칸까지, 그 위에 보이는 상판 윗면
OPEN, RAIL_H = 150, 46                 # 칸의 높이, 이름표를 붙이는 앞판의 높이
FOOT, FLOOR_FRONT = 50, 26             # 앞판 아래에서 바닥까지, 바닥 앞의 그림자
DEEP = 13.0                            # 앞에서 벽까지 (단위)
BAYS = 3
BAY_EYE, TOP_EYE, FOOT_EYE = 30, 34, 55      # 선반(또는 상판, 바닥)에서 카메라까지의 높이 (단위)


def z_of(dp):
    return -dp / U


def vitrine():
    """상판 윗면 앞 모서리가 z=0. 세 층짜리 한 채."""
    w = WIDE / U
    along = [timber(f"along{k}", 61 + k, axis="x", ring=0.42, core=(16.0 + 5 * k, -34.0 - 7 * k), dye=OAK, contrast=0.66) for k in range(4)]
    upright = timber("upright", 71, axis="z", ring=0.40, core=(-12.0, -20.0), dye=OAK, contrast=0.85)
    inside = [timber(f"inside{k}", 81 + k, axis="z", ring=0.55, core=(-9.0 - 4 * k, -18.0), dye=(0.68, 0.61, 0.535), contrast=0.7) for k in range(3)]
    eased(box("slab", (-0.85, -0.85, z_of(9)), (w + 0.85, DEEP, 0), along[0], 0.16), 0.03, 4)
    box("cove1", (-0.50, -0.50, z_of(12.5)), (w + 0.50, DEEP, z_of(9) + 0.02), along[1], 0.14)
    box("cove2", (-0.22, -0.22, z_of(15.5)), (w + 0.22, DEEP, z_of(12.5) + 0.02), along[2], 0.12)
    box("head", (0, 0, z_of(TOP)), (w, 1.4, z_of(15.4)), along[1], 0.05)
    bottom = TOP + BAYS * (OPEN + RAIL_H)
    p = POST / U
    for x in (0, w - p):
        box("post", (x, 0, z_of(bottom + 1)), (x + p, DEEP, z_of(TOP - 1)), upright, 0.10)
        # 기둥 앞면에 판 두 줄의 홈
        for q in (0.36, 0.64):
            for b in range(BAYS):
                top = TOP + b * (OPEN + RAIL_H)
                box("flute", (x + p * q - 0.07, -0.012, z_of(top + OPEN - 8)), (x + p * q + 0.07, 0.03, z_of(top + 8)), plain("flute", (0.16, 0.095, 0.05), 0.9), 0.01)
    boards = 13
    bw = (w - 2 * p) / boards
    for i in range(boards):
        x = p + i * bw
        box("back", (x + 0.03, DEEP - 0.7, z_of(bottom)), (x + bw - 0.03, DEEP - 0.3, z_of(TOP - 6)), inside[i % 3], 0.09)
    box("behind", (p, DEEP - 0.32, z_of(bottom)), (w - p, DEEP - 0.05, z_of(TOP - 6)), plain("gap", (0.10, 0.06, 0.03), 1), 0)
    for b in range(BAYS):
        top = TOP + b * (OPEN + RAIL_H)
        sill = top + OPEN
        box("shelf", (p, 0.95, z_of(sill + 8)), (w - p, DEEP - 0.4, z_of(sill)), along[(b + 2) % 4], 0.08)
        # 앞판: 테두리를 둘러 가운데가 살짝 들어간 서랍 앞면
        box("rail", (p, 0.16, z_of(sill + RAIL_H)), (w - p, 1.2, z_of(sill + 6)), along[b], 0.03)
        for lo, hi in ((0, 5.0), (RAIL_H - 4.0, RAIL_H)):
            box("lip", (p, 0.0, z_of(sill + hi)), (w - p, 1.0 if lo == 0 else 1.6, z_of(sill + lo)), along[(b + 1) % 4], 0.09)
        strip(p, w - p, top)


def strip(x0, x1, top):
    """칸의 앞 윗선 뒤에 숨은 긴 등. 병의 어깨와 뒤판을 따뜻하게 비춘다."""
    for k in range(4):
        data = bpy.data.lights.new("strip", "AREA")
        data.shape, data.size, data.size_y = "RECTANGLE", (x1 - x0) / 5, 0.5
        data.energy, data.color = 760, (1, 0.80, 0.56)
        ob = bpy.data.objects.new("strip", data)
        ob.location, ob.rotation_euler = (x0 + (x1 - x0) * (0.14 + 0.24 * k), 1.9, z_of(top + 2)), (math.radians(24), 0, 0)
        ob.visible_camera = False
        bpy.context.collection.objects.link(ob)


def vitrine_part(tmp, name, first, height, eye, build, behind, shade=0.42, above=0, samples=110):
    """진열장에서 [first] dp 아래의 [height] dp 만 찍는다."""
    scale = 1.4 if QUICK else 2.2
    frame = (SIDE_L, WIDE + SIDE_R, above, height)

    def moved():
        build()
        for ob in bpy.data.objects:
            if ob.type in ("MESH", "LIGHT"):
                ob.location.z += first / U
    return calmer(twice(tmp, name, frame, eye, scale, moved, behind, shade, samples)), scale


def vitrine_top(tmp):
    img, s = vitrine_part(tmp, "vitrine_top", 0, TOP, TOP_EYE, vitrine, wall_at(DEEP), above=TOP_ABOVE)
    # 오른쪽 벽의 그림자는 칸 그림의 첫 줄과 같은 짙기로 끝나게 이어 준다 (층마다 눈높이가 달라 뒤의 벽은 조금씩 어긋난다)
    bay = cv2.imread(os.path.join(ROOT, out(tmp), "archive_vitrine_bay_1.webp"), cv2.IMREAD_UNCHANGED)
    side = round((SIDE_L + WIDE + 9) * s)
    t = np.clip((np.arange(img.shape[0]) / s - TOP_ABOVE - 8) / (TOP - 8), 0, 1)
    # 상판의 튀어나온 턱 아래부터는 기둥 바로 옆까지 이어 준다
    for first, x in ((0, side), (round((TOP_ABOVE + 16.5) * s), round((SIDE_L + WIDE + 0.6) * s))):
        img[first:, x:, 3] = bay[0, x:, 3][None, :] * (t * t * (3 - 2 * t))[first:, None]
        img[first:, x:, :3] = INK
    save(out(tmp), "archive_vitrine_top.webp", faded(img, left=round(8 * s)), 90)


def vitrine_bays(tmp):
    for b in range(BAYS):
        top = TOP + b * (OPEN + RAIL_H)
        img, s = vitrine_part(tmp, f"vitrine_bay_{b + 1}", top, OPEN + RAIL_H, -OPEN / U + BAY_EYE, vitrine, wall_at(DEEP))
        save(out(tmp), f"archive_vitrine_bay_{b + 1}.webp", faded(img, left=round(8 * s), right=round(20 * s)), 88)


def legs():
    """앞판 아래의 활처럼 휜 앞치마와 아래로 가늘어지는 다리. z=0 이 앞판 아래 끝."""
    w, p = WIDE / U, POST / U
    mat, leg = timber("apron", 91, ring=0.42, core=(9.0, -26.0), dye=OAK, contrast=0.85), timber("leg", 92, axis="z", ring=0.40, dye=OAK, contrast=0.85)
    box("plinth", (-0.40, -0.40, z_of(6)), (w + 0.40, DEEP, 0), mat, 0.16)
    n = 80
    ring = [(p * 0.6 + (w - p * 1.2) * i / n, z_of(5)) for i in range(n + 1)]
    low = [(x, z_of(18 - 7.5 * math.sin(math.pi * i / n) ** 0.55)) for i, (x, _) in enumerate(ring)]
    loop = ring + low[::-1]
    m = len(loop)
    v = [(x, y, z) for y in (0.10, 0.9) for x, z in loop]
    f = [tuple(range(m))[::-1], tuple(range(m, 2 * m))] + [(i, (i + 1) % m, (i + 1) % m + m, i + m) for i in range(m)]
    mesh_object("apron", v, f, mat, smooth=False)
    for x in (0.0, w - 2.1):
        for y in (0.0, DEEP - 3.0):
            top, foot = 2.1, 1.25
            at = x + (0 if x == 0 else top - foot)
            vs = [(x, y, z_of(5)), (x + top, y, z_of(5)), (x + top, y + top, z_of(5)), (x, y + top, z_of(5)),
                  (at, y, z_of(FOOT)), (at + foot, y, z_of(FOOT)), (at + foot, y + foot, z_of(FOOT)), (at, y + foot, z_of(FOOT))]
            ob = mesh_object("leg", vs, [(3, 2, 1, 0), (4, 5, 6, 7), (0, 1, 5, 4), (1, 2, 6, 5), (2, 3, 7, 6), (3, 0, 4, 7)], leg, smooth=False)
            b = ob.modifiers.new("b", "BEVEL")
            b.width, b.segments = 0.12, 3
    unseen(box("body", (0, 0, 0.02), (w, DEEP, 40), plain("body", (0.45, 0.32, 0.2), 1), 0))


def vitrine_foot(tmp):
    def behind(cast):
        ground = z_of(FOOT)
        if cast:
            catcher((-300, DEEP, ground), (400, DEEP + 2, 300))
            catcher((-300, -200, ground - 2), (400, DEEP, ground))
        else:
            unseen(box("ground", (-300, -200, ground - 2), (400, DEEP, ground), plain("ground", (0.42, 0.27, 0.14), 0.6), 0))
            unseen(box("wall", (-300, DEEP, ground), (400, DEEP + 2, 300), plain("wall", (0.7, 0.66, 0.6), 1), 0))
    img, s = vitrine_part(tmp, "vitrine_foot", 0, FOOT + FLOOR_FRONT, -FOOT / U + FOOT_EYE, legs, behind, 0.66)
    save(out(tmp), "archive_vitrine_foot.webp", faded(img, left=round(8 * s), right=round(20 * s), bottom=round(16 * s)), 90)


# ---------------------------------------------------------------- 이름표

PLATE, PLATE_SIDE = (92, 35), 5


def plate(tmp):
    """작은 못 두 개로 박은 황동 테와 그 안에 끼운 미색 종이."""
    scale, (w, h) = 5, PLATE
    W, H = w / U, h / U

    def ring(inset, r, n=10):
        a, b = inset / U, r / U
        pts = []
        for cx, cz, start in ((W - a - b, -a - b, 0), (a + b, -a - b, 90), (a + b, -H + a + b, 180), (W - a - b, -H + a + b, 270)):
            pts += [(cx + b * math.cos(math.radians(start + 90 * i / n)), cz + b * math.sin(math.radians(start + 90 * i / n))) for i in range(n + 1)]
        return pts

    def build():
        loops = [(ring(0, 3.2), 0.0), (ring(0, 3.2), -0.10), (ring(0.55, 2.8), -0.17), (ring(1.5, 2.2), -0.17), (ring(2.0, 1.8), -0.08)]
        n = len(loops[0][0])
        v = [(x, y, z) for pts, y in loops for x, z in pts]
        f = [(k * n + i, k * n + (i + 1) % n, (k + 1) * n + (i + 1) % n, (k + 1) * n + i) for k in range(len(loops) - 1) for i in range(n)]
        mesh_object("frame", v, f, brass("frame", 0.26))
        paper = ring(1.6, 2.0)
        mesh_object("paper", [(x, -0.07, z) for x, z in paper], [tuple(range(len(paper)))[::-1]], cotton_paper("paper"), smooth=False)
    img = twice(tmp, "plate", (PLATE_SIDE, w + PLATE_SIDE, PLATE_SIDE, h + PLATE_SIDE), -H / 2, scale, build, wall_at(0), 0.60)
    save(out(tmp), "archive_plate.webp", faded(img, left=6, right=8, top=6, bottom=8), 95)


# ---------------------------------------------------------------- 빈 칸의 그릇, 마루

BOWL = (52, 62, 66, 10)                # 그릇 가운데 밑면 앞 끝에서 왼쪽, 오른쪽, 위, 아래


def bowl(tmp):
    """병이 없는 칸에 두는 나무 그릇과 구슬 몇 알. 병과 같은 자로 잰 크기다."""
    import render_archive_still as still
    still.BOWL = (0.0, 9.2)

    def build():
        before = set(bpy.data.objects)
        still.bowl()
        k = 4.7 / U
        for ob in set(bpy.data.objects) - before:
            if ob.location.x < -20:      # 굴러 나온 한 알은 두지 않는다
                bpy.data.objects.remove(ob)
                continue
            ob.location, ob.scale = ob.location * k, ob.scale * k

    def behind(cast):
        if cast:
            catcher((-60, -4, -1), (60, 11, 0))
        else:
            unseen(box("shelf", (-60, -4, -1), (60, 11, 0), plain("shelf", (0.5, 0.35, 0.2), 1), 0))
    img = twice(tmp, "bowl", BOWL, BAY_EYE, 3, build, behind, 0.55, 140, 0.8)
    save(out(tmp), "archive_bowl.webp", faded(img, left=10, right=24, bottom=8), 90)


def floor(tmp):
    """메인 화면의 걸레받이와 마루를 한 장으로. 위 6dp 는 벽에 지는 그늘이라 비친다."""
    read = lambda n: cv2.imread(os.path.join(ROOT, LIST, n), cv2.IMREAD_UNCHANGED)
    oak = read("floor_oak.webp")
    skirting = cv2.imread(os.path.join(ROOT, "scripts/main/src/baseboard.webp"), cv2.IMREAD_UNCHANGED)
    s, w = 2, oak.shape[1]
    top = cv2.resize(np.repeat(skirting[:, 4:5], w, 1), (w, 30 * s), interpolation=cv2.INTER_AREA)
    top[..., :3] = np.clip(top[..., :3] * np.array((0.905, 0.945, 0.965)), 0, 255)      # 회벽과 같은 칠
    ground = oak[:400 * s, :, :3]
    # 걸레받이 바로 앞은 벽이 하늘을 가려 어둡다
    near = 1 - 0.30 * np.exp(-np.arange(ground.shape[0]) / (9 * s))
    ground = (ground * near[:, None, None]).astype(np.uint8)
    grey = ground.mean(2, keepdims=True)
    ground = np.clip(grey + (ground - grey) * 0.74, 0, 255).astype(np.uint8)               # 진열장과 같이 조금 가라앉힌다
    img = np.vstack([top, np.dstack([ground, np.full(ground.shape[:2], 255, np.uint8)])])
    save(out(tmp), "archive_floor.webp", img, 88)


if __name__ == "__main__":
    folder, wanted = sys.argv[1], [a for a in sys.argv[2:] if not a.startswith("-")]
    os.makedirs(folder, exist_ok=True)
    jobs = {"wall": wall, "shelf": shelf, "blanks": blanks, "card": card, "bays": vitrine_bays, "top": vitrine_top, "foot": vitrine_foot,
            "plate": plate, "bowl": bowl, "floor": floor}
    for key, job in jobs.items():
        if not wanted or key in wanted:
            job(folder)
