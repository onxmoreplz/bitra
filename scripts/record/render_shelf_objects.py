"""월 보기 받침 선반에 놓는 작은 소품 (Blender Cycles, 2026-12-22). 회원마다 하나씩 정해진다 (ShelfObjects.kt).

  shelf_object_<모양 1..8>_<색 1..3>.webp    그림 64×60, 밑면 가운데가 (32, 50). 단위는 월 보기 판과 같다 (판 폭 345)

모양: 1 조약돌 탑  2 나무 버섯  3 나무 집  4 도자기 새  5 선인장 화분  6 마른 꽃병  7 작은 양초  8 나무 고래
눈높이·빛은 month_board 와 같다. 모두 여기서 만든 모형이고 사진·AI 그림·기존 제품 모양은 쓰지 않는다.
사용: python scripts/record/render_shelf_objects.py <임시폴더> [모양 번호 ...] [--quick]   (저장소 루트에서)
"""
import math
import os
import random
import sys

import bpy
import numpy as np
from mathutils import Vector

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
sys.path.insert(0, os.path.join(HERE, "..", "main"))
from render_props import DETAIL, camera, resample, save, shade_only  # noqa: E402
from render_record_boards import turned  # noqa: E402
from render_room import (  # noqa: E402
    add, box, lathe, light, material, math_node, mesh_object, over, plain, ramp, reset, rounded, shoot, world, Tubes)

W, H, FOOT = 64, 60, 50
WALNUT = ((0.30, 0.145, 0.065), (0.125, 0.052, 0.022))
OAK = ((0.66, 0.45, 0.25), (0.45, 0.27, 0.125))
MAPLE = ((0.90, 0.78, 0.60), (0.74, 0.59, 0.40))


def speckled(name, color, spots, rough=0.45, scale=1.4, amount=0.70):
    """유약·돌: 고른 바탕에 잔 점과 옅은 얼룩."""
    m, nt, out = material(name)
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    n = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": scale, "Detail": 7.0, "Roughness": 0.75}).outputs[0]
    col = ramp(nt, n, [(0.30, tuple(c * 0.90 for c in color)), (amount - 0.06, color), (amount, spots)])
    b = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": col, "Roughness": rough, "Specular IOR Level": 0.4,
                                            "Normal": add(nt, "ShaderNodeBump", {"Strength": 0.10, "Distance": 0.2, "Height": n}).outputs[0]})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


def ball(name, at, size, mat, turn=(0, 0, 0), rough=0.0, seed=0):
    """늘린 공. rough 를 주면 조약돌처럼 울퉁불퉁하다."""
    bpy.ops.mesh.primitive_uv_sphere_add(segments=64, ring_count=40, radius=1)
    ob = bpy.context.object
    ob.name = name
    if rough:
        g = random.Random(seed)
        waves = [(Vector((g.uniform(-2, 2), g.uniform(-2, 2), g.uniform(-2, 2))), g.uniform(0, 6)) for _ in range(5)]
        for v in ob.data.vertices:
            v.co *= 1 + rough * sum(math.sin(v.co.dot(k) + p) for k, p in waves) / 5
    ob.data.polygons.foreach_set("use_smooth", np.ones(len(ob.data.polygons), bool))
    ob.scale, ob.location, ob.rotation_euler = size, at, turn
    ob.data.materials.append(mat)
    return ob


def stones(c):
    tones = [((0.46, 0.43, 0.39), (0.24, 0.22, 0.20)), ((0.72, 0.66, 0.56), (0.45, 0.38, 0.30)), ((0.22, 0.22, 0.225), (0.42, 0.41, 0.40))]
    order = [(0, 1, 2), (1, 2, 1), (2, 0, 1)][c]
    z = 0
    for i, (r, t, h) in enumerate(((11.5, 9.5, 4.6), (8.6, 7.4, 3.9), (5.6, 5.0, 3.2))):
        ball("stone", ((-0.8, 1.0, 0.3)[i], 0, z + h * 0.95), (r, t, h), speckled(f"s{i}", *tones[order[i]], 0.75, 1.8), ((0.05, -0.06, 0.08)[i], (0.03, 0.07, -0.05)[i], i * 1.1), 0.10, i + 4)
        z += h * 1.86


def mushroom(c):
    cap = [turned("cap", *WALNUT, 0.7, 3, 0.42), speckled("cap", (0.50, 0.13, 0.075), (0.42, 0.10, 0.06), 0.42), speckled("cap", (0.34, 0.37, 0.25), (0.28, 0.31, 0.20), 0.45)][c]
    lathe("stem", rounded([(0.01, 0), (5.2, 0), (4.0, 6), (3.3, 13), (3.6, 17), (0.01, 17)], 1.6, 8), turned("stem", *MAPLE, 0.7, 7, 0.55), 64)
    top = [(0.01, 27.5), (4, 27.0), (8, 25.0), (11, 21.6), (12.4, 17.6), (12.2, 15.6), (10.8, 14.9), (7, 15.8), (3, 16.4), (0.01, 16.5)]
    ob = lathe("cap", rounded(top, 1.4, 6), cap, 96)
    ob.rotation_euler = (math.radians(-5), math.radians(6), 0)
    if c == 1:
        for a, z, r in ((-2.0, 24.9, 1.25), (-1.0, 21.2, 1.5), (-2.7, 20.0, 1.0), (-1.5, 26.4, 0.9), (-0.4, 24.0, 1.0)):
            d = {24.9: 7.9, 21.2: 11.1, 20.0: 11.7, 26.4: 5.4, 24.0: 9.0}[z]
            ball("dot", (math.cos(a) * d + 1.0, math.sin(a) * d, z), (r, r, r * 0.8), plain("dot", (0.88, 0.82, 0.70), 0.6))


def house(c):
    wall = [turned("wall", *MAPLE, 0.6, 9, 0.55), speckled("wall", (0.85, 0.82, 0.75), (0.80, 0.76, 0.69), 0.7), turned("wall", *OAK, 0.7, 12, 0.5)][c]
    roof = [speckled("roof", (0.52, 0.20, 0.12), (0.46, 0.17, 0.10), 0.6), turned("roof", *WALNUT, 0.8, 4, 0.45), speckled("roof", (0.13, 0.19, 0.25), (0.11, 0.16, 0.21), 0.5)][c]
    w, d, h, peak = 8.5, 7.0, 15.0, 25.0
    v = [(x, y, z) for y in (-d, d) for x, z in ((-w, 0), (w, 0), (w, h), (0, peak - 1.2), (-w, h))]
    body = mesh_object("body", v, [(0, 1, 2, 3, 4), (9, 8, 7, 6, 5), (0, 5, 6, 1), (1, 6, 7, 2), (2, 7, 8, 3), (3, 8, 9, 4), (4, 9, 5, 0)], wall, smooth=False)
    lip, t = 1.5, 1.7
    slope = (peak - h) / w
    panels = []
    for sx in (-1, 1):
        a = Vector((0, 0, peak - 1.2)); b = Vector((sx * (w + lip), 0, h - 1.2 - lip * slope))
        n = Vector((sx * slope, 0, 1)).normalized() * t
        q = [(p.x, y, p.z) for y in (-d - lip, d + lip) for p in (a, b, b + n, a + Vector((0, 0, t * 1.28)))]
        f = [(0, 1, 2, 3), (7, 6, 5, 4), (0, 4, 5, 1), (1, 5, 6, 2), (2, 6, 7, 3), (3, 7, 4, 0)]
        panels.append(mesh_object("roof", q, f if sx > 0 else [x[::-1] for x in f], roof, smooth=False))
    for ob in [body] + panels:
        m = ob.modifiers.new("b", "BEVEL")
        m.width, m.segments = 0.45, 4
    dark = plain("door", (0.10, 0.055, 0.030), 0.6)
    box("door", (-2.0, -d - 0.12, 0.4), (2.0, -d + 1, 7.4), dark, 0.5)
    box("window", (-1.5, -d - 0.12, 11.6), (1.5, -d + 1, 14.6), dark, 0.3)
    box("chimney", (3.4, 0.5, 18), (6.2, 3.3, 26.5), wall, 0.35)
    for ob in list(bpy.data.objects):
        if ob.type == "MESH":
            ob.rotation_euler = (0, 0, math.radians(16))


def bird(c):
    glaze = [speckled("glaze", (0.86, 0.83, 0.77), (0.42, 0.33, 0.25), 0.28, 2.6, 0.69), speckled("glaze", (0.30, 0.40, 0.45), (0.16, 0.22, 0.26), 0.28, 2.6, 0.69), speckled("glaze", (0.70, 0.45, 0.16), (0.42, 0.24, 0.08), 0.28, 2.6, 0.69)][c]
    # 물방울 몸통(머리·꼬리까지 한 덩어리)을 옆으로 눕혀 만든다
    line = [(0.05, -17), (0.9, -15.5), (1.7, -12), (3.4, -8), (6.2, -3), (7.9, 2), (7.6, 6.4), (5.2, 10), (0.05, 11.6)]
    pts = resample([Vector((r, 0, z)) for r, z in line], 0.6)
    b = lathe("body", [(max(p.x, 0.03), p.z) for p in pts], glaze, 72)
    b.rotation_euler = (0, math.radians(-104), 0)
    b.location = (1.0, 0, 9.0)
    ball("head", (-7.6, -0.2, 17.0), (4.9, 4.7, 4.8), glaze)
    ball("neck", (-6.4, 0, 13.2), (5.4, 5.0, 5.0), glaze)
    beak = lathe("beak", [(0.02, 3.8), (0.75, 1.4), (1.25, 0)], turned("beak", *OAK, 1.0, 3, 0.5), 32)
    beak.location, beak.rotation_euler = (-12.0, -0.6, 16.6), (0, math.radians(-98), math.radians(8))
    ball("eye", (-9.6, -4.05, 18.0), (0.62, 0.42, 0.62), plain("eye", (0.02, 0.015, 0.012), 0.25))
    lathe("base", rounded([(0.01, 0), (4.4, 0), (4.4, 1.9), (0.01, 1.9)], 0.5, 4), glaze, 64)


def cactus(c):
    pot = [speckled("pot", (0.60, 0.29, 0.17), (0.68, 0.42, 0.30), 0.9, 0.5, 0.66), speckled("pot", (0.84, 0.81, 0.74), (0.50, 0.44, 0.36), 0.35, 2.4), speckled("pot", (0.30, 0.36, 0.38), (0.22, 0.27, 0.29), 0.4)][c]
    lathe("pot", rounded([(0.01, 0), (6.4, 0), (8.2, 9.6), (8.9, 9.8), (9.0, 12.4), (7.7, 12.4), (7.4, 10.6), (0.01, 10.6)], 0.5, 5), pot, 96)
    g = random.Random(c)
    soil = plain("soil", (0.10, 0.062, 0.038), 1)
    for _ in range(120):
        a, r = g.uniform(0, 6.28), 7.1 * math.sqrt(g.random())
        ball("grit", (math.cos(a) * r, math.sin(a) * r, 10.8), (0.75, 0.7, 0.55), soil)
    ribs, tall, wide = (13, 17.0, 6.4) if c != 1 else (11, 13.5, 7.2)
    v, f, n, rows = [], [], ribs * 12, 48
    for i in range(rows + 1):
        t = i / rows
        prof = math.sin(math.pi * (0.16 + 0.84 * t)) ** 0.62 if t < 1 else 0.0
        for k in range(n):
            a = 2 * math.pi * k / n
            r = wide * max(prof, 0.02) * (1 - 0.13 * (0.5 - 0.5 * math.cos(a * ribs)) ** 0.8)
            v.append((r * math.cos(a), r * math.sin(a), 10.4 + tall * t))
    for i in range(rows):
        f += [(i * n + k, i * n + (k + 1) % n, (i + 1) * n + (k + 1) % n, (i + 1) * n + k) for k in range(n)]
    mesh_object("cactus", v, f, speckled("green", (0.135, 0.25, 0.115), (0.20, 0.33, 0.16), 0.6, 0.8))
    thorns = Tubes()
    for rib in range(ribs):
        a = 2 * math.pi * rib / ribs
        for i in range(3, rows - 2, 4):
            t = i / rows
            r = wide * math.sin(math.pi * (0.16 + 0.84 * t)) ** 0.62
            p = Vector((r * math.cos(a), r * math.sin(a), 10.4 + tall * t))
            for _ in range(4):
                d = Vector((math.cos(a) + g.uniform(-0.8, 0.8), math.sin(a) + g.uniform(-0.8, 0.8), g.uniform(-0.6, 0.9))).normalized()
                thorns.add([p, p + d * 0.8, p + d * 1.5], [0.085, 0.06, 0.02], 4)
    mesh_object("thorns", thorns.v, thorns.f, plain("thorn", (0.86, 0.78, 0.60), 0.6))
    if c == 1:
        for k in range(9):
            a = 2 * math.pi * k / 9
            ball("petal", (1.5 * math.cos(a), 1.5 * math.sin(a), 24.4), (1.5, 0.75, 0.45), plain("petal", (0.80, 0.34, 0.33), 0.6), (0, -0.55, a))
        ball("heart", (0, 0, 24.6), (0.8, 0.8, 0.7), plain("heart", (0.85, 0.62, 0.20), 0.7))


def vase(c):
    glaze = [speckled("vase", (0.82, 0.78, 0.70), (0.45, 0.37, 0.28), 0.4, 2.2), speckled("vase", (0.42, 0.47, 0.38), (0.30, 0.34, 0.26), 0.42, 2.0), speckled("vase", (0.16, 0.20, 0.27), (0.27, 0.33, 0.42), 0.32, 2.0)][c]
    side = resample([Vector((r, 0, z)) for r, z in ((4.8, 0.4), (6.9, 3.2), (7.3, 6.4), (5.8, 10.4), (3.2, 13.4), (2.3, 15.8), (3.0, 17.6))], 0.4)
    lathe("vase", [(0.01, 0), (4.4, 0)] + [(p.x, p.z) for p in side] + [(2.7, 18.0), (2.2, 17.5), (1.7, 15.8), (1.7, 9), (0.01, 8)], glaze, 96)
    g = random.Random(c + 7)
    stems = Tubes()
    straw = plain("straw", (0.50, 0.37, 0.20), 0.85)
    tuft = speckled("tuft", [(0.86, 0.76, 0.60), (0.74, 0.44, 0.33), (0.88, 0.82, 0.70)][c], (0.62, 0.50, 0.36), 1.0, 5.0)
    for lean, tall in ((-0.36, 11.5), (0.05, 14.5), (0.40, 10.5), (0.20, 9.0), (-0.14, 9.6)):
        tip = Vector((math.sin(lean) * tall, g.uniform(-2.5, 1.5), 17 + math.cos(lean) * tall))
        stems.add(resample([Vector((lean * 2, 0, 12)), Vector((lean * 5.0, 0, 21)), tip], 0.6), [0.22] * len(resample([Vector((lean * 2, 0, 12)), Vector((lean * 5.0, 0, 21)), tip], 0.6)), 6)
        axis = Vector((math.sin(lean * 1.3), 0, math.cos(lean * 1.3)))
        hairs = Tubes()
        for _ in range(420):          # 토끼풀 꼬리 모양의 보송한 이삭
            t, a = g.uniform(-1, 1), g.uniform(0, 6.28)
            r = 1.35 * math.sqrt(max(0, 1 - t * t))
            side = Vector((math.cos(a), math.sin(a), 0))
            p = tip + axis * t * 2.5 + side * r * 0.7
            hairs.add([p, p + side * 0.75 + axis * 0.8], [0.10, 0.03], 3)
        mesh_object("tuft", hairs.v, hairs.f, tuft)
        ball("core", tip, (1.05, 1.05, 2.5), tuft, (0, lean * 1.3, 0))
    mesh_object("stems", stems.v, stems.f, straw)


def candle(c):
    cup = [speckled("cup", (0.83, 0.79, 0.71), (0.46, 0.38, 0.29), 0.45, 2.4), speckled("cup", (0.55, 0.28, 0.18), (0.44, 0.21, 0.13), 0.8, 1.2), speckled("cup", (0.17, 0.18, 0.185), (0.30, 0.31, 0.32), 0.4, 2.2)][c]
    lathe("cup", rounded([(0.01, 0), (8.2, 0), (8.8, 14.6), (7.9, 14.6), (7.7, 11.6), (0.01, 11.6)], 0.6, 6), cup, 96)
    wax, nt, out = material("wax")
    b = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": (0.93, 0.86, 0.72, 1), "Roughness": 0.4, "Emission Color": (1, 0.62, 0.25, 1), "Emission Strength": 0.12})
    nt.links.new(b.outputs[0], out.inputs[0])
    lathe("wax", [(0.01, 12.0), (3, 12.05), (6.5, 12.4), (7.8, 12.9), (7.8, 11.4)], wax, 96)
    t = Tubes()
    t.add([Vector((0, 0, 11.8)), Vector((0.1, 0, 13.6)), Vector((0.35, 0, 15.0))], [0.32, 0.30, 0.22], 8)
    mesh_object("wick", t.v, t.f, plain("wick", (0.05, 0.035, 0.025), 0.9))
    fire, nt, out = material("fire")
    z = add(nt, "ShaderNodeSeparateXYZ", {"Vector": add(nt, "ShaderNodeTexCoord").outputs["Object"]}).outputs[2]
    e = add(nt, "ShaderNodeEmission", {"Color": ramp(nt, math_node(nt, "DIVIDE", z, 7.8), [(0.0, (0.95, 0.30, 0.05)), (0.30, (1.0, 0.56, 0.13)), (0.75, (1.0, 0.74, 0.30))]), "Strength": 1.15})
    nt.links.new(e.outputs[0], out.inputs[0])
    f = lathe("flame", [(0.02, 0), (0.95, 0.9), (1.35, 2.2), (1.05, 4.2), (0.42, 6.0), (0.02, 7.4)], fire, 40)
    f.location = (0.3, 0, 14.4)
    lamp = bpy.data.lights.new("glow", "POINT")
    lamp.energy, lamp.color, lamp.shadow_soft_size = 900, (1, 0.60, 0.26), 1.5
    at = bpy.data.objects.new("glow", lamp)
    at.location = (0.3, -0.5, 18.5)
    bpy.context.collection.objects.link(at)


def whale(c):
    skin = [turned("skin", *WALNUT, 0.55, 5, 0.42), speckled("skin", (0.24, 0.33, 0.39), (0.19, 0.27, 0.32), 0.5), turned("skin", *OAK, 0.55, 8, 0.45)][c]
    line = [(0.05, -15.5), (1.1, -14), (1.7, -10.5), (3.6, -6), (6.6, -0.5), (8.0, 5), (7.8, 9.5), (5.6, 13.2), (0.05, 15.0)]
    pts = resample([Vector((r, 0, z)) for r, z in line], 0.6)
    b = lathe("body", [(max(p.x, 0.03), p.z) for p in pts], skin, 80)
    # 꼬리로 갈수록 위로 휜다 (눕히면 이 x 가 위쪽이 된다)
    for v in b.data.vertices:
        if v.co.z < 0:
            v.co.x += (v.co.z / 15.5) ** 2 * 7.5
    b.scale = (0.98, 0.92, 1)
    b.rotation_euler = (0, math.radians(-90), 0)
    b.location = (1.5, 0, 8.2)
    parts = [b, ball("belly", (-6.2, 0, 5.3), (9.6, 7.7, 5.2), turned("belly", *MAPLE, 0.6, 6, 0.55))]
    for side in (-1, 1):
        parts.append(ball("fluke", (18.2, side * 3.4, 16.4), (2.4, 4.4, 0.8), skin, (side * 0.30, -0.45, side * 0.45)))
        parts.append(ball("fin", (-2.0, side * 7.6, 4.6), (3.8, 2.0, 0.7), skin, (side * -0.55, 0.25, side * 0.55)))
        parts.append(ball("eye", (-9.2, side * 6.25, 10.2), (0.62, 0.45, 0.62), plain("eye", (0.02, 0.015, 0.012), 0.25)))
    pivot = bpy.data.objects.new("pivot", None)
    bpy.context.collection.objects.link(pivot)
    for ob in parts:
        ob.parent = pivot
    pivot.rotation_euler = (0, 0, math.radians(30))


SHAPES = [stones, mushroom, house, bird, cactus, vase, candle, whale]


def one(tmp, shape, c, s=4.0):
    w, h = round(W * s), round(H * s)
    layers = []
    for cast in (False, True):
        sc = reset()
        camera(sc, w, h, s, 733, 250, FOOT * s)
        SHAPES[shape](c)
        if cast:
            floor = box("floor", (-200, -40, -2), (200, 44, 0), plain("f", (0.6, 0.6, 0.6), 1), 0)
            back = box("back", (-200, 42, -2), (200, 44, 200), plain("f", (0.6, 0.6, 0.6), 1), 0)
            floor.is_shadow_catcher = back.is_shadow_catcher = True
        world(0.72)
        light("AREA", (-120, -130, 190), (0, 0, 8), 118000, 60)
        layers.append(shoot(sc, f"{tmp}/object_{shape}_{c}_{int(cast)}.png", 144 if not cast else 64))
    save(DETAIL, f"shelf_object_{shape + 1}_{c + 1}.webp", over(layers[0], shade_only(layers[1], 0.72, 0.08, (28, 14))), 92)


if __name__ == "__main__":
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    for n in [int(a) - 1 for a in sys.argv[2:] if a.isdigit()] or range(len(SHAPES)):
        for colour in range(3):
            one(folder, n, colour)
