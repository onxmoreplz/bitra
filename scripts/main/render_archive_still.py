"""보관함 맨 아래의 정물을 3D 로 렌더링한다 (Blender Cycles, 2026-12-27).

구김이 남은 리넨 위에 흙빛 화병과 마른 루나리아, 구슬 몇 알이 든 나무 그릇. 병과 같은 바닥에 같은 크기로 놓인 물건이라
치수를 병에 맞췄다 (병 22cm = 화면 128dp). 해는 왼쪽 앞 위 하나이고 그림자는 오른쪽으로 진다.

  archive_still.webp   412×400dp. 오른쪽 끝을 화면 끝에 맞춘다. 위 절반은 가지가 오른쪽에만 있어 마지막 줄의 병과 나란히 선다

치수는 앱의 ArchiveStill.kt 와 같아야 한다.
사용: python3 scripts/main/render_archive_still.py <임시폴더> [--quick]   (저장소 루트에서)
"""
import math
import os
import random
import sys

import bpy
import cv2
import numpy as np
from mathutils import Matrix, Vector

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from render_props import ARCHIVE, camera, resample, save, timber  # noqa: E402
from render_room import (  # noqa: E402
    Tubes, add, bead_material, lathe, light, material, math_node, mesh_object, mix, plain, ramp, reset, shoot, world)

QUICK = "--quick" in sys.argv
W, ABOVE, BELOW = 412, 352, 48        # dp: 폭, 바닥 앞(y=0)에서 위, 아래
CM = 5.8                              # 1cm = 5.8dp
SCALE = 2.0 if QUICK else 2.4
DIST, EYE = 230, 74
WALL = 50                             # 뒤 벽까지 (cm)
VASE, BOWL = (11.5, 11.0), (-15.5, 6.5)  # 물건의 자리 (x, y)
INK, SHADE = (24, 56, 80), 0.40


def curve(points, n=160):
    """(반지름, 높이) 몇 점을 매끈한 옆선으로."""
    p = resample([Vector((r, 0, z)) for r, z in points], 0.12)
    return [(max(v.x, 0.001), v.z) for v in p]


# --- 리넨

def flax():
    """물에 빨아 말린 아마: 굵기가 고르지 않은 씨실·날실, 군데군데 마디, 접어 박은 단."""
    m, nt, out = material("flax")
    M = lambda op, a, b=0.0: math_node(nt, op, a, b)
    uv = add(nt, "ShaderNodeTexCoord").outputs["UV"]
    p = add(nt, "ShaderNodeSeparateXYZ", {0: uv}).outputs
    noise = lambda sx, sy, d=2.0: add(nt, "ShaderNodeTexNoise", {
        "Vector": add(nt, "ShaderNodeMapping", {"Vector": uv, "Scale": (sx, sy, 1)}).outputs[0], "Scale": 1.0, "Detail": d}).outputs[0]
    weft, warp = noise(0.35, 7.5), noise(7.5, 0.35)
    slub = ramp(nt, noise(0.25, 5.0), [(0.62, (0,) * 3), (0.74, (1,) * 3)])
    grid = M("MULTIPLY", M("SINE", M("MULTIPLY", p[0], 34.0)), M("SINE", M("MULTIPLY", p[1], 34.0)))
    thread = M("ADD", M("MULTIPLY", M("ADD", weft, warp), 0.5), M("ADD", M("MULTIPLY", grid, 0.10), M("MULTIPLY", slub, 0.16)))
    col = ramp(nt, thread, [(0.32, (0.56, 0.47, 0.345)), (0.52, (0.735, 0.645, 0.51)), (0.74, (0.85, 0.775, 0.655))])
    bump = add(nt, "ShaderNodeBump", {"Strength": 0.42, "Distance": 0.06, "Height": thread}).outputs[0]
    b = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": col, "Normal": bump, "Roughness": 0.92, "Specular IOR Level": 0.15,
                                             "Sheen Weight": 0.25, "Sheen Roughness": 0.5})
    t = add(nt, "ShaderNodeBsdfTranslucent", {"Color": col, "Normal": bump}).outputs[0]
    nt.links.new(add(nt, "ShaderNodeMixShader", {0: 0.12, 1: b.outputs[0], 2: t}).outputs[0], out.inputs[0])
    return m


def cloth(tmp):
    """바닥에 툭 놓은 리넨. 주름은 그리지 않고 천을 떨어뜨려 만든다. 떨어뜨린 결과는 임시 폴더에 두고 다시 쓴다."""
    kept = f"{tmp}/cloth.npy"
    w, d, n = 52.0, 34.0, (156, 102)
    r = random.Random(5)
    verts, uvs = [], []
    wave = [(r.uniform(0.10, 0.34), r.uniform(-0.22, 0.22), r.uniform(0, 6.28), r.uniform(0.6, 1.9)) for _ in range(9)]
    for j in range(n[1] + 1):
        for i in range(n[0] + 1):
            x, y = (i / n[0] - 0.5) * w, (j / n[1] - 0.5) * d
            uvs.append((x, y))
            verts.append((x * 0.88, y * 0.84, 5.0 + sum(a * math.sin(kx * x + ky * y + ph) for kx, ky, ph, a in wave)))
    s = n[0] + 1
    faces = [(j * s + i, j * s + i + 1, (j + 1) * s + i + 1, (j + 1) * s + i) for j in range(n[1]) for i in range(n[0])]
    ob = mesh_object("cloth", verts, faces, flax())
    layer = ob.data.uv_layers.new(name="uv")
    for lp in ob.data.loops:
        layer.data[lp.index].uv = uvs[lp.vertex_index]
    ob.rotation_euler = (0, 0, math.radians(-13))
    ob.location = (6.5, 12.5, 0)
    if not os.path.exists(kept):
        np.save(kept, dropped(ob))
    me = ob.data
    me.vertices.foreach_set("co", np.load(kept).ravel())
    # 화병과 그릇이 누른 자리는 납작하다
    mat = Matrix.LocRotScale(ob.location, ob.rotation_euler, None)
    inv = mat.inverted()
    for v in me.vertices:
        p = mat @ v.co
        for (x, y), foot in ((VASE, 5.6), (BOWL, 4.6)):
            t = min(max((math.hypot(p.x - x, p.y - y) - foot) / 5.0, 0), 1)
            p.z = 0.12 + (p.z - 0.12) * (0.02 + 0.98 * t * t * (3 - 2 * t))
        v.co = inv @ p
    me.update()
    ob.modifiers.new("s", "SUBSURF").render_levels = 2
    ob.modifiers.new("t", "SOLIDIFY").thickness = 0.10


def dropped(ob):
    """[ob] 을 바닥에 떨어뜨려 멈춘 점들."""
    ground = mesh_object("ground", [(-90, -60, 0), (90, -60, 0), (90, 90, 0), (-90, 90, 0)], [(0, 1, 2, 3)], plain("g", (1, 1, 1), 1), smooth=False)
    ground.modifiers.new("c", "COLLISION")
    ground.collision.thickness_outer, ground.collision.cloth_friction = 0.10, 40
    md = ob.modifiers.new("cloth", "CLOTH")
    c = md.settings
    c.quality, c.mass, c.air_damping = 8, 0.35, 2.0
    c.tension_stiffness = c.compression_stiffness = 25
    c.shear_stiffness, c.bending_stiffness = 12, 1.6
    c.shrink_min = -0.20
    md.collision_settings.distance_min, md.collision_settings.use_self_collision = 0.12, True
    md.collision_settings.self_distance_min, md.collision_settings.collision_quality = 0.14, 4
    md.point_cache.frame_end = 90
    sc = bpy.context.scene
    sc.gravity, sc.frame_end = (0, 0, -9.8 * 6), 90
    for f in range(1, 91):
        sc.frame_set(f)
    me = bpy.data.meshes.new_from_object(ob.evaluated_get(bpy.context.evaluated_depsgraph_get()))
    out = np.empty(len(me.vertices) * 3, np.float32)
    me.vertices.foreach_get("co", out)
    ob.modifiers.clear()
    bpy.data.objects.remove(ground)
    print("cloth top", out[2::3].max(), flush=True)
    return out


# --- 화병

def clay():
    """유약 없이 구운 흙: 물레 자국, 모래알, 손이 닿은 얼룩."""
    m, nt, out = material("clay")
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    noise = lambda s, d=3.0, z=1.0: add(nt, "ShaderNodeTexNoise", {
        "Vector": add(nt, "ShaderNodeMapping", {"Vector": co, "Scale": (s, s, s * z)}).outputs[0], "Scale": 1.0, "Detail": d}).outputs[0]
    M = lambda op, a, b=0.0: math_node(nt, op, a, b)
    cloud, rings, grit = noise(0.16, 4), noise(0.10, 3, 22), noise(9.0, 2)
    f = M("ADD", M("MULTIPLY", cloud, 0.62), M("MULTIPLY", rings, 0.38))
    col = ramp(nt, f, [(0.34, (0.205, 0.122, 0.078)), (0.50, (0.300, 0.185, 0.122)), (0.66, (0.405, 0.268, 0.185))])
    col = mix(nt, ramp(nt, grit, [(0.66, (0,) * 3), (0.72, (1,) * 3)]), col, (0.52, 0.39, 0.28))
    h = M("ADD", M("MULTIPLY", rings, 1.0), M("MULTIPLY", grit, 0.22))
    bump = add(nt, "ShaderNodeBump", {"Strength": 0.40, "Distance": 0.10, "Height": h}).outputs[0]
    b = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": col, "Normal": bump, "Roughness": 0.86, "Specular IOR Level": 0.25})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


NECK = 21.6


def vase():
    outer = [(0.001, 0.05), (4.7, 0.05), (5.3, 0.35), (6.7, 2.6), (8.3, 6.2), (8.75, 9.8), (7.9, 13.2), (5.6, 16.2), (3.5, 18.0), (2.75, 19.4),
             (2.75, 20.8), (3.25, 22.0), (3.42, 22.25), (3.30, 22.42), (3.05, 22.3), (2.45, 20.8), (2.4, 19.0), (3.0, 17.0), (3.0, 14.0)]
    ob = lathe("vase", curve(outer), clay(), 160)
    # 손으로 빚어 똑바르지 않다
    for v in ob.data.vertices:
        a = math.atan2(v.co.y, v.co.x)
        k = 1 + 0.010 * math.sin(2 * a + 0.6 + v.co.z * 0.05) + 0.005 * math.sin(3 * a - v.co.z * 0.2)
        v.co.x, v.co.y = v.co.x * k + 0.004 * v.co.z, v.co.y * k
    ob.location = (*VASE, 0.16)


# --- 마른 루나리아

def parchment():
    """씨가 떨어지고 남은 얇은 막: 빛이 비치고, 속에 씨 자국과 가는 결이 있다."""
    m, nt, out = material("parchment")
    M = lambda op, a, b=0.0: math_node(nt, op, a, b)
    a = add(nt, "ShaderNodeAttribute", attribute_name="rim").outputs["Fac"]
    tone = add(nt, "ShaderNodeAttribute", attribute_name="tone").outputs["Fac"]
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    vein = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 2.6, "Detail": 5.0}).outputs[0]
    f = M("ADD", M("MULTIPLY", M("POWER", a, 5.0), 0.55), M("ADD", M("MULTIPLY", tone, 0.42), M("MULTIPLY", vein, 0.36)))
    col = ramp(nt, f, [(0.12, (0.92, 0.86, 0.74)), (0.45, (0.82, 0.72, 0.55)), (0.95, (0.45, 0.32, 0.19))])
    skin = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": col, "Roughness": 0.38, "Specular IOR Level": 0.5, "Sheen Weight": 0.3}).outputs[0]
    glow = add(nt, "ShaderNodeBsdfTranslucent", {"Color": col}).outputs[0]
    body = add(nt, "ShaderNodeMixShader", {0: 0.45, 1: skin, 2: glow}).outputs[0]
    clear = add(nt, "ShaderNodeBsdfTransparent", {"Color": (0.98, 0.95, 0.88, 1)}).outputs[0]
    nt.links.new(add(nt, "ShaderNodeMixShader", {0: M("ADD", 0.80, M("MULTIPLY", a, 0.2)), 1: clear, 2: body}).outputs[0], out.inputs[0])
    return m


class Coins:
    def __init__(self):
        self.v, self.f, self.rim, self.tone = [], [], [], []

    def add(self, centre, up, face, size, rng):
        """납작한 타원 막 하나. up 은 끝이 향하는 쪽, face 는 막이 보는 쪽."""
        up = up.normalized()
        face = (face - up * face.dot(up)).normalized()
        side = up.cross(face)
        base, tone, cup = len(self.v), rng.random(), rng.uniform(-0.10, 0.16)
        self.v.append(centre + face * cup * size); self.rim.append(0.0); self.tone.append(tone)
        rings, seg = (0.45, 0.80, 0.94, 1.0), 26
        for q in rings:
            for k in range(seg):
                a = 2 * math.pi * k / seg
                # 달걀꼴에 끝이 아주 조금 뾰족하다
                x, y = math.sin(a) * 0.80, math.cos(a) * (1.0 + 0.10 * max(math.cos(a), 0) ** 6)
                wob = 1 + 0.02 * math.sin(3 * a + tone * 9)
                p = centre + (side * x + up * y) * size * q * wob + face * size * (cup * (1 - q * q) + 0.05 * q * q * math.sin(2 * a + tone * 20))
                self.v.append(p); self.rim.append(q ** 2 if q < 1 else 1.0); self.tone.append(tone)
        self.f += [(base, base + 1 + k, base + 1 + (k + 1) % seg) for k in range(seg)]
        for r_ in range(len(rings) - 1):
            o = base + 1 + r_ * seg
            self.f += [(o + k, o + seg + k, o + seg + (k + 1) % seg, o + (k + 1) % seg) for k in range(seg)]


def lunaria():
    rng = random.Random(21)
    stems, coins = Tubes(), Coins()
    mouth = Vector((*VASE, NECK))
    # (끝의 x, y, 높이): 화병 입구에서 잰 cm. 왼쪽으로는 많이 나가지 않는다
    tips = [(-10.5, 1, 26), (-3.5, -2, 34.5), (5.0, 2, 30.5), (12.0, -1, 24.0), (17.0, 1.5, 14.5), (-13.0, -1, 14.0)]
    for tx, ty, tz in tips:
        sway = rng.uniform(-1.2, 1.2)
        line = resample([mouth + Vector((-tx * 0.10, 0, -8)), mouth + Vector((tx * 0.05, ty * 0.1, 0.4)),
                         mouth + Vector((tx * 0.32 + sway, ty * 0.5, tz * 0.42)), mouth + Vector((tx * 0.70 + sway * 0.6, ty * 0.8, tz * 0.76)),
                         mouth + Vector((tx, ty, tz))], 0.35)
        stems.add(line, [0.17 - 0.115 * i / len(line) for i in range(len(line))], 7)
        first = next(i for i, p in enumerate(line) if p.z > mouth.z + tz * 0.30)
        at, turn = first, rng.random() * 6.28
        while at < len(line) - 2:
            p, d = line[at], (line[at + 1] - line[at - 1]).normalized()
            high = (at - first) / (len(line) - first)
            turn += 2.4 + rng.uniform(-0.3, 0.3)
            out = Vector((math.cos(turn), math.sin(turn) * 0.7, 0))
            if high < 0.55 and rng.random() < 0.42:
                # 곁가지 하나에 막이 서넛
                reach = rng.uniform(3.4, 5.6) * (1 - high * 0.4)
                q = [p, p + (out * 0.5 + d * 0.6) * reach * 0.5, p + (out * 0.75 + d * 0.95) * reach]
                twig = resample(q, 0.3)
                stems.add(twig, [0.075 - 0.03 * i / len(twig) for i in range(len(twig))], 5)
                for k in (0.45, 0.72, 1.0):
                    b = twig[min(int(k * len(twig)), len(twig) - 1)]
                    away = (out * rng.uniform(-0.6, 0.9) + d * rng.uniform(0.5, 1.0) + Vector((rng.uniform(-.5, .5), rng.uniform(-.4, .4), 0))).normalized()
                    pod(stems, coins, b, away, rng, 1.0)
            else:
                pod(stems, coins, p, (out * 0.95 + d * rng.uniform(0.35, 0.8)).normalized(), rng, 1.12 - 0.35 * high)
            at += max(2, int(rng.uniform(3.0, 5.2)))
        pod(stems, coins, line[-1], (line[-1] - line[-4]).normalized(), rng, 0.75)
    stalk = material("stalk")
    b = add(stalk[1], "ShaderNodeBsdfPrincipled", {"Base Color": (0.40, 0.275, 0.155, 1), "Roughness": 0.75})
    stalk[1].links.new(b.outputs[0], stalk[2].inputs[0])
    mesh_object("stems", stems.v, stems.f, stalk[0])
    mesh_object("coins", coins.v, coins.f, parchment(), attrs={"rim": coins.rim, "tone": coins.tone})
    print("coins", len(coins.v) // 105, flush=True)


def pod(stems, coins, base, away, rng, k):
    """짧은 꼭지 끝에 달린 막 하나. 저마다 다른 쪽을 보지만 옆만 보이지는 않게 한다."""
    neck = rng.uniform(0.7, 1.3)
    droop = Vector((0, 0, -0.18))
    tip = base + (away + droop * 0.4) * neck
    stems.add([base, base + away * neck * 0.55, tip], [0.05, 0.042, 0.038], 5)
    size = rng.uniform(1.35, 1.85) * k
    face = Vector((rng.uniform(-0.95, 0.95), -1.0, rng.uniform(-0.5, 0.55)))
    coins.add(tip + away * size * 0.98, away, face, size, rng)


# --- 그릇과 구슬

def bowl():
    prof = [(0.001, 0.05), (3.7, 0.05), (4.0, 0.25), (4.1, 0.7), (6.2, 2.0), (7.9, 4.0), (8.5, 5.9), (8.45, 6.15), (8.15, 6.2), (7.9, 6.0),
            (7.2, 4.2), (5.6, 2.4), (3.4, 1.35), (0.001, 1.1)]
    ob = lathe("bowl", curve(prof), timber("bowl", 37, axis="x", ring=0.62, core=(3, -14), dye=(0.80, 0.70, 0.60), rough=0.50), 160)
    ob.location = (*BOWL, 0.16)
    r = 1.33
    spots = [(-3.5, 1.0, 0, "wood"), (-0.8, -1.2, 0, "white"), (2.0, 0.6, 0, "wood"), (-0.7, 1.8, 0, "wood"), (4.4, -1.0, 1, "white"), (-1.6, 0.3, 2, "white"),
             (0.6, 0.5, 2, "wood"), (1.9, -2.0, 0, "wood"), (-3.0, -1.7, 0, "wood"), (4.3, 1.9, 1, "wood"),
             (-4.4, 0.2, 1, "wood"), (0.2, -3.0, 1, "wood"), (2.6, -0.4, 2, "white"), (-0.4, 3.4, 1, "white"), (0.4, -0.6, 3, "wood")]
    kinds = {k: bead_material(k) for k in ("wood", "white")}
    # 그릇 안쪽은 반지름 9.9cm 의 공과 거의 같다. 위에서 천천히 내리며 서로 밀어낸다
    pos, hollow = np.array([(x, y, 4.0 + 2.6 * lv) for x, y, lv, _ in spots], float), np.array([0, 0, 11.0])
    for _ in range(4000):
        pos[:, 2] -= 0.002
        for i in range(len(pos)):
            for j in range(i):
                d = pos[i] - pos[j]
                n = np.linalg.norm(d)
                if n < 2 * r:
                    pos[i] += d / n * (2 * r - n) / 2
                    pos[j] -= d / n * (2 * r - n) / 2
            d = pos[i] - hollow
            n = np.linalg.norm(d)
            if n > 9.9 - r:
                pos[i] = hollow + d / n * (9.9 - r)
    for i, (p, (_, _, _, kind)) in enumerate(zip(pos, spots)):
        bead((BOWL[0] + p[0], BOWL[1] + p[1], 0.16 + p[2]), kinds[kind], i)
    # 굴러 나온 한 알
    bead((-26.5, -1.0, r), kinds["wood"], 40)


def bead(at, mat, seed, r=1.33):
    bpy.ops.mesh.primitive_uv_sphere_add(radius=r, segments=64, ring_count=32, location=at, rotation=(seed * 0.7, seed * 1.3, seed * 0.9))
    bpy.ops.object.shade_smooth()
    bpy.context.object.data.materials.append(mat)


# --- 빛과 바탕

def sweep(shadow):
    """바닥에서 벽으로 이음매 없이 휘어 올라가는 흰 바탕."""
    r, pts = 14.0, [(-140.0, 0.0), (WALL - 14.0, 0.0)]
    pts += [(WALL - r + r * math.sin(a), r - r * math.cos(a)) for a in np.linspace(0, math.pi / 2, 24)[1:]] + [(WALL, 260.0)]
    v = [(x, y, z) for y, z in pts for x in (-260, 260)]
    ob = mesh_object("sweep", v, [(2 * i, 2 * i + 1, 2 * i + 3, 2 * i + 2) for i in range(len(pts) - 1)], plain("sweep", (0.86, 0.85, 0.83), 1))
    if shadow:
        ob.is_shadow_catcher = True
    else:
        ob.visible_camera = False


def sun():
    a, e = math.radians(52), math.radians(38)
    d = Vector((math.cos(e) * math.cos(a), math.cos(e) * math.sin(a), -math.sin(e)))
    light("SUN", tuple(-d * 500), (0, 0, 0), 3.0, 0.07, (1, 0.965, 0.92))
    light("AREA", (-150, -160, 130), (0, 8, 10), 24000, 120)
    world(0.34)


def layer(tmp, shadow):
    sc = reset()
    camera(sc, round(W * SCALE), round((ABOVE + BELOW) * SCALE), CM * SCALE, DIST, EYE, ABOVE * SCALE)
    cloth(tmp)
    vase()
    lunaria()
    bowl()
    sweep(shadow)
    sun()
    return shoot(sc, f"{tmp}/still_{int(shadow)}.png", 96 if shadow else 160)


def still(tmp):
    solid, both = layer(tmp, False), layer(tmp, True)
    own, all_ = (i[..., 3].astype(np.float32) / 255 for i in (solid, both))
    cast = np.clip((all_ - own) / np.maximum(1 - own, 1e-3), 0, 1) * (own < 0.99)
    cast = np.clip((cast - 0.07) / 0.93, 0, 1) * SHADE
    h, w = cast.shape
    cast *= np.clip(np.arange(w) / (40 * SCALE), 0, 1)[None, :]                      # 왼쪽 끝
    cast *= np.clip((h - 1 - np.arange(h)) / (26 * SCALE), 0, 1)[:, None]            # 아래 끝
    cast *= np.clip(np.arange(h) / (40 * SCALE), 0, 1)[:, None]                      # 위 끝
    out = own + cast * (1 - own)
    rgb = (solid[..., :3].astype(np.float32) * own[..., None] + np.array(INK, np.float32) * (cast * (1 - own))[..., None]) / np.maximum(out, 1e-6)[..., None]
    img = np.dstack([rgb, out * 255]).clip(0, 255).astype(np.uint8)
    if QUICK:
        cv2.imwrite(f"{tmp}/still.png", img)
    else:
        save(ARCHIVE, "archive_still.webp", img, 88)


if __name__ == "__main__":
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    still(folder)
