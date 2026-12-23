#!/usr/bin/env python3
"""상세 화면 ⋯ 시트의 메뉴 그림을 만든다 (Blender Cycles, pip install bpy==5.3.1).

연필(병 수정)·구긴 종이가 든 라탄 바구니(병 삭제)·봉투(초대하기)·나무 화살표(나가기). 앱의 다른 소품처럼
왼쪽 위 창 빛 하나로 찍고, 사진은 재료로 쓰지 않는다. 실행: python3 scripts/menu/render_menu_props.py [저장소 경로] [이름]
"""
import math
import random
import sys
from pathlib import Path

import bpy
import numpy as np
from mathutils import Vector, noise
from PIL import Image

ROOT = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(__file__).resolve().parents[2]
OUT = ROOT / "feature/habit-detail/src/main/res/drawable-nodpi"
SIZE = 208  # 화면에서 52dp
SCALE = 3
SAMPLES = 160


def material(name, color, rough=0.6, grain=None, bump=0.0, scale=(1, 1, 1)):
    """[grain] 색과 섞이는 길쭉한 결을 넣는다. scale 이 작은 축을 따라 결이 길어진다."""
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    t = m.node_tree
    b = t.nodes["Principled BSDF"]
    b.inputs["Base Color"].default_value = (*color, 1)
    b.inputs["Roughness"].default_value = rough
    if grain:
        co = t.nodes.new("ShaderNodeTexCoord")
        mp = t.nodes.new("ShaderNodeMapping")
        mp.inputs["Scale"].default_value = scale
        n = t.nodes.new("ShaderNodeTexNoise")
        n.inputs["Scale"].default_value = 4
        n.inputs["Detail"].default_value = 8
        r = t.nodes.new("ShaderNodeValToRGB")
        r.color_ramp.elements[0].position, r.color_ramp.elements[1].position = 0.35, 0.68
        r.color_ramp.elements[0].color, r.color_ramp.elements[1].color = (*grain, 1), (*color, 1)
        t.links.new(co.outputs["Object"], mp.inputs["Vector"])
        t.links.new(mp.outputs["Vector"], n.inputs["Vector"])
        t.links.new(n.outputs["Fac"], r.inputs["Fac"])
        t.links.new(r.outputs["Color"], b.inputs["Base Color"])
        if bump:
            bp = t.nodes.new("ShaderNodeBump")
            bp.inputs["Strength"].default_value = bump
            t.links.new(n.outputs["Fac"], bp.inputs["Height"])
            t.links.new(bp.outputs["Normal"], b.inputs["Normal"])
    return m


def mesh(name, verts, faces, mat, smooth=False):
    me = bpy.data.meshes.new(name)
    me.from_pydata(verts, [], faces)
    me.update()
    o = bpy.data.objects.new(name, me)
    bpy.context.collection.objects.link(o)
    me.materials.append(mat)
    if smooth:
        me.polygons.foreach_set("use_smooth", [True] * len(me.polygons))
    return o


def bevel(o, width, segments=3):
    b = o.modifiers.new("bevel", "BEVEL")
    b.width, b.segments, b.limit_method = width, segments, "ANGLE"
    return o


def strand(points, radius, mat, cyclic=False):
    cu = bpy.data.curves.new("strand", "CURVE")
    cu.dimensions, cu.bevel_depth, cu.bevel_resolution = "3D", radius, 3
    sp = cu.splines.new("POLY")
    sp.points.add(len(points) - 1)
    for p, q in zip(sp.points, points):
        p.co = (*q, 1)
    sp.use_cyclic_u = cyclic
    o = bpy.data.objects.new("strand", cu)
    bpy.context.collection.objects.link(o)
    cu.materials.append(mat)
    return o


def prism(outline, height, mat, name="prism"):
    n = len(outline)
    v = [(x, y, 0) for x, y in outline] + [(x, y, height) for x, y in outline]
    f = [tuple(reversed(range(n))), tuple(range(n, 2 * n))]
    f += [(i, (i + 1) % n, n + (i + 1) % n, n + i) for i in range(n)]
    return mesh(name, v, f, mat)


def turned(objects, angle, lift=0.0):
    e = bpy.data.objects.new("turn", None)
    bpy.context.collection.objects.link(e)
    for o in objects:
        o.parent = e
    e.rotation_euler[2] = math.radians(angle)
    e.location[2] = lift


OAK, OAK_DARK = (0.66, 0.44, 0.25), (0.50, 0.30, 0.15)


def pencil():
    r, tip, end = 0.27, 0.85, 1.55
    wood = material("body", (0.36, 0.17, 0.09), 0.42, (0.27, 0.12, 0.06), 0.05, (0.25, 5, 5))
    bare = material("bare", (0.80, 0.60, 0.39), 0.65, (0.66, 0.44, 0.26), 0.1, (0.4, 6, 6))
    lead = material("lead", (0.05, 0.048, 0.045), 0.4)
    cork = material("end", (0.80, 0.60, 0.39), 0.7)
    ring = lambda x, rad, n=6: [(x, rad * math.cos(2 * math.pi * i / n), rad * math.sin(2 * math.pi * i / n)) for i in range(n)]
    # 육각 몸통. 깎인 경계는 모서리에서 뒤로, 면 가운데에서 앞으로 물결친다
    n = 96
    hexr = lambda a: r * math.cos(math.pi / 6) / math.cos((a % (math.pi / 3)) - math.pi / 6)
    cut = lambda a: -0.75 + 0.10 * (hexr(a) / r - 0.93) / 0.07
    around = [2 * math.pi * i / n for i in range(n)]
    v = [(cut(a), hexr(a) * math.cos(a), hexr(a) * math.sin(a)) for a in around]
    v += [(end, hexr(a) * math.cos(a), hexr(a) * math.sin(a)) for a in around]
    f = [(i, (i + 1) % n, n + (i + 1) % n, n + i) for i in range(n)] + [tuple(range(n, 2 * n))]
    body = mesh("body", v, f, wood)
    v, f = [], []
    steps = 14
    for s in range(steps + 1):
        u = s / steps
        for i in range(n):
            a = 2 * math.pi * i / n
            rad = hexr(a) * (1 - u) + 0.075 * u
            x = cut(a) * (1 - u) + (-0.75 - tip) * u
            v.append((x, rad * math.cos(a), rad * math.sin(a)))
    for s in range(steps):
        for i in range(n):
            j = (i + 1) % n
            f.append((s * n + i, (s + 1) * n + i, (s + 1) * n + j, s * n + j))
    cone = mesh("cone", v, f, bare, True)
    base = ring(-0.75 - tip, 0.076, 32)
    nib = mesh("nib", base + [(-0.75 - tip - 0.27, 0, 0)], [(i, 32, (i + 1) % 32) for i in range(32)], lead, True)
    # 끝: 드러난 나무와 심
    cap = mesh("cap", ring(end + 0.004, r * 0.93), [tuple(range(6))], cork)
    core = mesh("core", ring(end + 0.009, 0.075, 24), [tuple(range(24))], lead)
    turned([body, cone, nib, cap, core], 38, r * 0.87)


def basket():
    rattan = material("rattan", (0.68, 0.45, 0.24), 0.55, (0.52, 0.31, 0.15), 0.1, (3, 3, 3))
    pale = material("pale", (0.78, 0.57, 0.34), 0.55, (0.62, 0.40, 0.21), 0.1, (3, 3, 3))
    inner = material("inner", (0.30, 0.18, 0.09), 0.9)
    paper = material("paper", (0.93, 0.89, 0.80), 0.85)
    height, stakes, rows = 1.62, 22, 15
    radius = lambda z: 0.72 + 0.24 * (z / height) ** 0.8
    for row in range(rows):
        z = 0.05 + (height - 0.1) * row / (rows - 1)
        pts = []
        for i in range(264):
            a = 2 * math.pi * i / 264
            rad = radius(z) + 0.034 * math.cos(stakes / 2 * a + math.pi * (row % 2))
            pts.append((rad * math.cos(a), rad * math.sin(a), z))
        strand(pts, 0.054, rattan if row % 5 else pale, True)
    for s in range(stakes):
        a = 2 * math.pi * s / stakes
        strand([(radius(z) * math.cos(a), radius(z) * math.sin(a), z) for z in (0, 0.4, 0.8, 1.2, height)], 0.036, pale)
    # 테두리: 두 가닥을 꼬아 두른다
    for k in range(2):
        pts = []
        for i in range(360):
            a, t = 2 * math.pi * i / 360, 26 * 2 * math.pi * i / 360 + math.pi * k
            rad = radius(height) + 0.05 * math.cos(t)
            pts.append((rad * math.cos(a), rad * math.sin(a), height + 0.03 + 0.05 * math.sin(t)))
        strand(pts, 0.066, pale, True)
    # 안쪽 어둠
    n = 48
    v = [(radius(z) * 0.93 * math.cos(2 * math.pi * i / n), radius(z) * 0.93 * math.sin(2 * math.pi * i / n), z) for z in (0.02, height - 0.05) for i in range(n)]
    mesh("inner", v, [(i, (i + 1) % n, n + (i + 1) % n, n + i) for i in range(n)] + [tuple(range(n))], inner, True)
    # 구긴 종이 두 뭉치
    for (x, y, z, size, seed) in ((-0.20, 0.02, height + 0.10, 0.50, 3), (0.42, 0.10, height - 0.02, 0.40, 9)):
        bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=5, radius=1, location=(x, y, z))
        o = bpy.context.object
        for vert in o.data.vertices:
            p = vert.co.normalized()
            crease = 0.0
            for f, w in ((1.5, 0.30), (3.1, 0.17), (6.0, 0.07)):
                crease += w * (noise.voronoi(p * f + Vector((seed, seed * 2, 0)))[0][0] - 0.35)
            vert.co = p * size * (1 + crease)
        o.data.materials.append(paper)
        d = o.modifiers.new("flat", "DECIMATE")
        d.ratio = 0.14


def envelope():
    paper = material("paper", (0.90, 0.84, 0.72), 0.8, (0.86, 0.79, 0.66), 0.03, (3, 3, 3))
    flap = material("flap", (0.93, 0.88, 0.77), 0.8, (0.89, 0.83, 0.71), 0.03, (3, 3, 3))
    bead = material("bead", (0.70, 0.48, 0.28), 0.45, (0.52, 0.32, 0.16), 0.02, (1, 5, 1))
    w, h = 1.35, 0.92
    body = bevel(prism([(-w, -h), (w, -h), (w, h), (-w, h)], 0.09, paper), 0.03)
    left = bevel(prism([(-w + .02, -h + .02), (-w + .02, h - .02), (-0.02, -0.06)], 0.018, paper), 0.008)
    right = bevel(prism([(w - .02, h - .02), (w - .02, -h + .02), (0.02, -0.06)], 0.018, paper), 0.008)
    low = bevel(prism([(-w + .03, -h + .02), (w - .03, -h + .02), (0.0, 0.08)], 0.020, paper), 0.008)
    top = bevel(prism([(w - .02, h - .01), (-w + .02, h - .01), (-0.10, -0.16), (0.10, -0.16)], 0.030, flap), 0.010)
    for o, z in ((left, 0.088), (right, 0.088), (low, 0.104), (top, 0.128)):
        o.location[2] = z
    bpy.ops.mesh.primitive_uv_sphere_add(segments=48, ring_count=24, radius=0.23, location=(0, -0.12, 0.30))
    seal = bpy.context.object
    seal.data.materials.append(bead)
    seal.data.polygons.foreach_set("use_smooth", [True] * len(seal.data.polygons))
    turned([body, left, right, low, top, seal], 14)


def arrow():
    oak = material("oak", OAK, 0.5, OAK_DARK, 0.06, (0.5, 6, 6))
    a = prism([(-1.3, -0.26), (0.18, -0.26), (0.18, -0.80), (1.35, 0), (0.18, 0.80), (0.18, 0.26), (-1.3, 0.26)], 0.36, oak)
    turned([bevel(a, 0.09, 5)], 16)


def scene(build, focus_z):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    random.seed(1)
    build()
    bpy.ops.mesh.primitive_plane_add(size=40)
    bpy.context.object.is_shadow_catcher = True
    s = bpy.context.scene
    w = bpy.data.worlds.new("w")
    s.world = w
    w.use_nodes = True
    w.node_tree.nodes["Background"].inputs["Color"].default_value = (1.0, 0.975, 0.94, 1)
    w.node_tree.nodes["Background"].inputs["Strength"].default_value = 0.75
    light = bpy.data.lights.new("window", "AREA")
    light.energy, light.size, light.color = 520, 3.2, (1.0, 0.94, 0.86)
    lo = bpy.data.objects.new("window", light)
    lo.location = (-4.5, 2.6, 6.0)
    lo.rotation_euler = (Vector((0, 0, 0.4)) - lo.location).to_track_quat("-Z", "Y").to_euler()
    s.collection.objects.link(lo)
    cam = bpy.data.cameras.new("cam")
    cam.lens = 85
    co = bpy.data.objects.new("cam", cam)
    target, el = Vector((0, 0, focus_z)), math.radians(48)
    co.location = target + Vector((0, -math.cos(el), math.sin(el))) * 9.2
    co.rotation_euler = (target - co.location).to_track_quat("-Z", "Y").to_euler()
    s.collection.objects.link(co)
    s.camera = co
    s.render.engine = "CYCLES"
    s.cycles.samples, s.cycles.use_denoising = SAMPLES, True
    s.render.film_transparent = True
    s.render.resolution_x = s.render.resolution_y = SIZE * SCALE
    s.view_settings.view_transform = "Standard"
    s.render.image_settings.color_mode = "RGBA"


PROPS = {"pencil": (pencil, 0.1), "basket": (basket, 0.85), "envelope": (envelope, 0.0), "arrow": (arrow, 0.0)}


def finish(im):
    """그림자를 옅게 하고 가장자리로 갈수록 거둔 뒤 줄인다. 알파를 곱한 채 줄여 테두리에 흰 선이 남지 않게 한다."""
    px = np.asarray(im).astype(np.float32) / 255
    rgb, a = px[..., :3], px[..., 3]
    dark = rgb.max(axis=2) < 0.05
    solid = np.clip((a - 0.80) / 0.18, 0, 1)
    h, w = a.shape
    yy, xx = np.mgrid[0:h, 0:w]
    # 둥글게 거둔다 (네모나게 자르면 그림자에 모서리가 보인다)
    fade = np.clip((0.48 - np.hypot(xx / w - 0.5, yy / h - 0.5)) / 0.2, 0, 1)
    fade = fade * fade * (3 - 2 * fade)
    a = np.where(dark, a * (solid + (1 - solid) * 0.5 * fade), a)
    rgb = np.where((dark & (solid < 0.5))[..., None], np.array([0.24, 0.17, 0.11]), rgb)
    pre = np.dstack([rgb * a[..., None], a])
    small = pre.reshape(SIZE, SCALE, SIZE, SCALE, 4).mean(axis=(1, 3))
    small[..., :3] /= np.maximum(small[..., 3:], 1e-4)
    return Image.fromarray((np.clip(small, 0, 1) * 255).round().astype(np.uint8), "RGBA")


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for name, (build, focus) in PROPS.items():
        if len(sys.argv) > 2 and name not in sys.argv[2:]:
            continue
        scene(build, focus)
        tmp = Path("/tmp") / f"menu_{name}.png"
        bpy.context.scene.render.filepath = str(tmp)
        bpy.ops.render.render(write_still=True)
        im = finish(Image.open(tmp).convert("RGBA"))
        im.save(OUT / f"menu_{name}.webp", quality=92, method=6)


if __name__ == "__main__":
    main()
