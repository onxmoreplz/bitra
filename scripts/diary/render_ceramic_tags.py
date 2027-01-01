#!/usr/bin/env python3
"""다이어리 한 달에 거는 도자기 이름표와 황동 핀을 찍는다 (2027-01-01 사용자 선택). Blender Cycles: pip install bpy==5.3.1

글을 쓴 날에는 흰 유약의 이름표가, 고른 날에는 같은 이름표에 짙은 철유를 입힌 것이 걸린다. 안 쓴 날은 핀만 있다.
손으로 빚은 것처럼 넷이 조금씩 다르다: 둘레, 걸린 각도, 흙 점. 유약은 모서리에서 얇아져 흙색이 비치고 구멍 둘레에 고인다.
해는 왼쪽 위에서 들고 그림자는 오른쪽 아래로 짧게 진다. 둘레가 비치는 그림이라 밤의 어두운 벽에도 그대로 얹힌다.
숫자는 앱이 얹는다. 치수는 `CeramicTag.kt` 와 같아야 한다.

    python3 scripts/diary/render_ceramic_tags.py /tmp/x [--quick]
"""
import math
import os
import random
import sys

import bpy
import cv2
import numpy as np
from mathutils import Matrix, Vector, noise

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [os.path.join(HERE, "..", "main")]
from render_room import add, light, material, math_node, mesh_object, mix, plain, ramp, reset, shoot, world  # noqa: E402

ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
OUT = os.path.join(ROOT, "feature/diary/src/main/res/drawable-nodpi")
TMP = sys.argv[1]
QUICK = "--quick" in sys.argv
U = 10.0                            # 1단위 = 10dp
SCALE = 5                           # 1dp 의 픽셀 수
CANVAS = (60, 66)                   # dp
PIN = (27, 13)                      # 그림 안에서 핀의 가운데 (dp, 왼쪽 위에서)
TAG = (1.56, 2.06, 0.46)            # 이름표의 반폭, 반높이, 두께
HOLE = (1.36, 0.26)                 # 가운데에서 구멍까지의 높이, 구멍의 반지름
SHADE = (0.20, 0.155, 0.12)         # 그림자의 색
RING = 144


def glaze(name, seed, body, flow, thick, thin, rough, specks):
    """유약을 입힌 흙. thick 은 고인 곳, body 와 flow 는 고른 면의 두 색, thin 은 모서리에서 얇아진 곳의 색이다."""
    m, nt, out = material(name)
    calc = lambda op, a, b=0.0: math_node(nt, op, a, b)  # noqa: E731
    # 장마다 다른 흙에서 떼어 낸다: 점과 얼룩이 되풀이되지 않는다
    co = add(nt, "ShaderNodeMapping", {"Vector": add(nt, "ShaderNodeTexCoord").outputs["Object"], "Location": (seed * 9.0, seed * 4.0, 0)}).outputs[0]
    cloud = lambda s, d: add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": s, "Detail": d}).outputs[0]  # noqa: E731
    edge = add(nt, "ShaderNodeAttribute")
    edge.attribute_name = "edge"
    pool = add(nt, "ShaderNodeAttribute")
    pool.attribute_name = "pool"
    # 얇아진 곳은 둘레를 따라 굵어졌다 끊어졌다 한다
    wander = calc("ADD", calc("MULTIPLY", calc("SUBTRACT", cloud(1.1, 1.0), 0.5), 1.5), calc("MULTIPLY", calc("SUBTRACT", cloud(7.0, 3.0), 0.5), 0.5))
    ragged = calc("ADD", edge.outputs["Fac"], calc("MULTIPLY", wander, calc("MINIMUM", calc("MULTIPLY", edge.outputs["Fac"], 2.5), 1.0)))
    base = mix(nt, ramp(nt, cloud(0.9, 3.0), [(0.36, (0, 0, 0)), (0.66, (1, 1, 1))]), (*body, 1), (*flow, 1))
    if not specks:
        # 철유가 흘러내리며 남긴 얼룩
        down = add(nt, "ShaderNodeMapping", {"Vector": co, "Scale": (3.4, 1.3, 1.0)}).outputs[0]
        hair = add(nt, "ShaderNodeTexNoise", {"Vector": down, "Scale": 2.6, "Detail": 7.0, "Roughness": 0.68}).outputs[0]
        base = mix(nt, calc("MULTIPLY", ramp(nt, hair, [(0.50, (0, 0, 0)), (0.78, (1, 1, 1))]), 0.38), base, (*(c * 0.42 for c in thin), 1))
    base = mix(nt, calc("MULTIPLY", pool.outputs["Fac"], 0.75), base, (*thick, 1))
    if specks:
        dot = ramp(nt, cloud(9.0, 0.5), [(0.755, (0, 0, 0)), (0.80, (1, 1, 1))])
        base = mix(nt, calc("MULTIPLY", dot, 0.45), base, (0.30, 0.20, 0.12, 1))
    bare = ramp(nt, ragged, [(0.42, (0, 0, 0)), (1.05, (1, 1, 1))])
    col = mix(nt, bare, base, (*thin, 1))
    skin = calc("ADD", calc("MULTIPLY", cloud(1.5, 2.0), 0.9), calc("MULTIPLY", cloud(14.0, 2.0), 0.035))
    bump = add(nt, "ShaderNodeBump", {"Strength": 0.20, "Distance": 0.10, "Height": skin}).outputs[0]
    shader = add(nt, "ShaderNodeBsdfPrincipled", {
        "Base Color": col, "Normal": bump, "Specular IOR Level": 0.5 if specks else 0.25, "Coat Weight": 0.55 if specks else 0.40, "Coat Roughness": rough * 0.55,
        "Roughness": calc("ADD", rough, calc("MULTIPLY", bare, 0.30)), "Subsurface Weight": 0.10 if specks else 0.0,
        "Subsurface Scale": 0.08})
    nt.links.new(shader.outputs[0], out.inputs[0])
    return m


def brass():
    m, nt, out = material("brass")
    shader = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": (0.58, 0.395, 0.185, 1), "Metallic": 1.0, "Roughness": 0.30})
    nt.links.new(shader.outputs[0], out.inputs[0])
    return m


def tag(seed, skin):
    """눌러 편 흙판: 둘레는 둥글게 말리고 가운데가 아주 조금 도톰하다. 구멍은 비켜 뚫고 둘레를 눌러 다듬었다."""
    r = random.Random(seed)
    half_w, half_h, thick = TAG
    hole_y, hole_r = HOLE
    wander = [(r.uniform(0.008, 0.020), r.uniform(0, 6.28)) for _ in range(4)]

    def rim(a, inset):
        c, s = math.cos(a), math.sin(a)
        k = 4.6
        reach = (abs(c / (half_w - inset)) ** k + abs(s / (half_h - inset)) ** k) ** (-1 / k)
        return reach * (1 + sum(d * math.sin((i + 2) * a + p) for i, (d, p) in enumerate(wander)) * 0.55)

    def outline(inset):
        return [(math.cos(a) * rim(a, inset), math.sin(a) * rim(a, inset)) for a in angles]

    # 구멍에서 본 각도로 둘레를 나눠야 겉면을 구멍까지 고르게 이을 수 있다
    probe = [2 * math.pi * i / 2048 for i in range(2048)]
    seen = [(math.atan2(math.sin(a) * rim(a, 0) - hole_y, math.cos(a) * rim(a, 0)) % (2 * math.pi), a) for a in probe]
    seen.sort()
    angles = [min(seen, key=lambda q, w=2 * math.pi * i / RING: abs(q[0] - w))[1] for i in range(RING)]

    verts, edge, pool, rings = [], [], [], []

    def ring(points, z, e, p):
        rings.append(len(verts))
        for x, y in points:
            verts.append((x, y, z if callable(z) is False else z(x, y)))
            edge.append(e)
            pool.append(p)

    def face(x, y):
        """겉면의 높이: 도톰한 가운데와, 밀대가 지나간 아주 얕은 물결."""
        swell = 0.13 * (1 - (x / half_w) ** 2) * (1 - (y / half_h) ** 2)
        return thick + swell + 0.018 * noise.noise(Vector((x * 0.9 + seed * 7, y * 0.7, 0)))

    ring(outline(0.16), 0.0, 0.95, 0)
    for k in range(9):                                  # 옆면에서 겉면으로 말려 올라가는 모서리
        t = k / 8 * math.pi / 2
        drop = 0.25
        ring(outline(0.25 * (1 - math.cos(t)) + 0.0), lambda x, y, t=t: face(x, y) - drop * (1 - math.sin(t)),
             0.95 if k < 4 else 0.95 * (1 - (k - 3) / 5) ** 1.1, 0)
    rim_in = outline(0.25)
    lip = [(hole_r * 1.55 * math.cos(2 * math.pi * i / RING), hole_y + hole_r * 1.55 * math.sin(2 * math.pi * i / RING))
           for i in range(RING)]
    for k in range(1, 27):                              # 겉면
        f = k / 26
        ring([(a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f) for a, b in zip(rim_in, lip)], face,
             0.0, max(0.0, 1 - f * 5) * 0.55 + max(0.0, f - 0.9) * 4)
    for k in range(1, 9):                               # 눌러 다듬은 구멍 둘레
        t = k / 8 * math.pi / 2
        radius = hole_r * (1 + 0.55 * (1 - math.sin(t)))
        ring([(radius * math.cos(2 * math.pi * i / RING), hole_y + radius * math.sin(2 * math.pi * i / RING))
              for i in range(RING)], lambda x, y, t=t: face(x, y) - 0.17 * (1 - math.cos(t)), 0.12 + 0.5 * (k / 8) ** 4, 0.7)
    ring([(hole_r * math.cos(2 * math.pi * i / RING), hole_y + hole_r * math.sin(2 * math.pi * i / RING))
          for i in range(RING)], 0.0, 0.5, 0)
    faces = [(a + i, a + (i + 1) % RING, b + (i + 1) % RING, b + i)
             for a, b in zip(rings, rings[1:]) for i in range(RING)]
    ob = mesh_object("tag", verts, faces, skin)
    for name, values in (("edge", edge), ("pool", pool)):
        ob.data.attributes.new(name, "FLOAT", "POINT").data.foreach_set("value", values)
    lean = Matrix.Rotation(math.radians(r.uniform(-1.3, 1.3)), 4, "Z") @ Matrix.Rotation(math.radians(1.2), 4, "X")
    # 구멍의 윗둘레가 핀의 대에 걸린다
    ob.matrix_world = Matrix.Translation((0, 0, 0.05)) @ lean @ Matrix.Translation((0, -hole_y - hole_r + 0.11, 0))


def pin(metal, out_by):
    bpy.ops.mesh.primitive_cylinder_add(radius=0.10, depth=out_by, location=(0, 0, out_by / 2), vertices=40)
    bpy.ops.object.shade_smooth()
    bpy.context.object.data.materials.append(metal)
    # 납작하고 가장자리가 둥근 머리
    prof = [(0.0, 0.105), (0.10, 0.10), (0.165, 0.078), (0.20, 0.042), (0.205, 0.015), (0.17, 0.0), (0.0, 0.0)]
    n = 48
    v = [(x * math.cos(2 * math.pi * i / n), x * math.sin(2 * math.pi * i / n), z + out_by - 0.02) for x, z in prof for i in range(n)]
    f = [(k * n + i, k * n + (i + 1) % n, (k + 1) * n + (i + 1) % n, (k + 1) * n + i) for k in range(len(prof) - 1) for i in range(n)]
    mesh_object("head", v, [q[::-1] for q in f], metal)


def stage():
    sc = reset()
    w, h = CANVAS
    data = bpy.data.cameras.new("c")
    data.type, data.ortho_scale, data.clip_end = "ORTHO", max(w, h) / U, 300
    cam = bpy.data.objects.new("c", data)
    cam.location = ((w / 2 - PIN[0]) / U, (PIN[1] - h / 2) / U, 60)
    bpy.context.collection.objects.link(cam)
    sc.camera = cam
    sc.render.resolution_x, sc.render.resolution_y = w * SCALE, h * SCALE
    sc.render.film_transparent = False
    mesh_object("wall", [(-40, -40, 0), (40, -40, 0), (40, 40, 0), (-40, 40, 0)], [(0, 1, 2, 3)], plain("wall", (0.80,) * 3, 1.0))
    world(0.62, (0.985, 0.99, 1.0))
    light("SUN", (-170, 190, 235), (0, 0, 0), 2.0, 0.16, (1, 0.965, 0.915))
    # 유약에 비치는 창: 왼쪽 위 모서리와 겉면의 완만한 곳에 맺힌다
    window = light("AREA", (-5.4, 8.6, 26), (0, 0, 0), 300, 3.4, (1, 0.985, 0.96))
    window.data.shape, window.data.size_y = "RECTANGLE", 6.0
    return sc


def cut(sc, name):
    """물건은 그대로, 벽에 진 그림자는 비치는 어둠으로 바꿔 한 장에 담는다."""
    full = shoot(sc, os.path.join(TMP, f"{name}.png"), 260)[..., :3].astype(np.float32) / 255
    emit, black = [], []
    for store, strength in ((emit, 1.0), (black, 0.0)):
        m, nt, out = material("flat")
        nt.links.new(add(nt, "ShaderNodeEmission", {"Strength": strength}).outputs[0], out.inputs[0])
        store.append(m)
    for ob in bpy.data.objects:
        if ob.type == "MESH":
            ob.data.materials.clear()
            ob.data.materials.append(black[0] if ob.name.startswith("wall") else emit[0])
    sc.cycles.use_denoising = False
    world(0.0)
    mask = shoot(sc, os.path.join(TMP, f"{name}_mask.png"), 64)[..., :1].astype(np.float32) / 255
    lin = full ** 2.2
    bare = np.percentile(lin.reshape(-1, 3), 96, axis=0)
    dark = cv2.GaussianBlur(1 - np.clip((lin / bare).mean(2), 0, 1) ** (1 / 2.2), (0, 0), 0.8)[..., None]
    dark = np.clip((dark - 0.012) * 1.05, 0, 1) * 0.92
    h, w = dark.shape[:2]
    y, x = np.mgrid[0:h, 0:w]
    dark *= np.clip(np.minimum.reduce([x, y, w - 1 - x, h - 1 - y]) / (5 * SCALE), 0, 1)[..., None]
    alpha = mask + (1 - mask) * dark
    # 가장자리의 반쯤 비치는 점에는 벽의 흰색이 섞여 있다. 물건 안쪽의 색을 끌어와 밤에 흰 테가 뜨지 않게 한다
    inside = (mask > 0.995).astype(np.float32)
    near = cv2.GaussianBlur(full * inside, (0, 0), 1.6) / np.maximum(cv2.GaussianBlur(inside, (0, 0), 1.6), 1e-3)[..., None]
    full = full * inside + near * (1 - inside)
    col = (full * mask + np.array(SHADE[::-1]) * (1 - mask) * dark) / np.maximum(alpha, 1e-4)
    image = (np.dstack([col.clip(0, 1), alpha]) * 255).round().astype(np.uint8)
    path = os.path.join(TMP if QUICK else OUT, f"{name}.webp")
    cv2.imwrite(path, image, [cv2.IMWRITE_WEBP_QUALITY, 94])
    print(name, image.shape[1], "x", image.shape[0], os.path.getsize(path) // 1024, "KB", flush=True)


def main():
    for seed in range(1, 2 if QUICK else 5):
        for name, skin in (("white", dict(body=(0.800, 0.770, 0.716), flow=(0.765, 0.727, 0.662), thick=(0.845, 0.828, 0.792),
                                          thin=(0.49, 0.345, 0.225),
                                          rough=0.24, specks=True)),
                           ("iron", dict(body=(0.021, 0.012, 0.009), flow=(0.034, 0.018, 0.011), thick=(0.012, 0.007, 0.005),
                                         thin=(0.27, 0.115, 0.048),
                                         rough=0.17, specks=False))):
            sc = stage()
            tag(seed, glaze(name, seed, **skin))
            pin(brass(), 0.74)
            cut(sc, f"diary_tag_{name}_{seed}")
    sc = stage()
    pin(brass(), 0.42)
    cut(sc, "diary_pin")


if __name__ == "__main__":
    main()
