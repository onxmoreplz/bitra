"""모래시계 화면의 정물을 3D 로 렌더링한다 (Blender Cycles, 2026-12-27). 모래시계 모양은 render_hourglass.py 와 같다.

  still_{phone,wide}_{high,low}.webp   회벽과 트래버틴 돌, 나무 구슬, 모래시계의 그림자. 해가 높을 때와 낮을 때
  glass_{up,down}.webp                 모래가 없는 유리. 눈금이 위 칸에 있는 것과 아래 칸에 있는 것
  sand_grain.webp                      모래 알갱이 (이어 붙이는 타일)

모래는 넣지 않는다: 남은 시간만큼 앱이 그린다 (feature:hourglass 의 SandShape).
치수는 dp 이고 앱의 StillLayout.kt 와 같아야 한다. 원점은 모래시계 가운데(가로)와 돌 앞 모서리(세로)다.
사용: python3 scripts/main/render_hourglass_still.py <임시폴더> [이름 ...]   (저장소 루트에서)
"""
import math
import os
import sys

import bpy
import cv2
import numpy as np
from mathutils import Vector

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import render_hourglass as hg  # noqa: E402
from render_props import camera, eased, save, timber  # noqa: E402
from render_room import (  # noqa: E402
    add, box, light, material, math_node, mesh_object, mix, plain, ramp, reset, shoot, Tubes, world)

OUT = "feature/hourglass/src/main/res/drawable-nodpi"
CM = 17.2                          # 1cm = 17.2dp
DIST, EYE = 330, 62                # 카메라 거리와 높이 (cm)
# (모래시계 왼쪽, 오른쪽, 돌 모서리 위, 아래, 1dp 의 픽셀)
FRAMES = {"phone": (290, 190, 800, 230, 2.25), "wide": (560, 360, 800, 230, 1.6)}
GLASS = (125, 125, 500, 20, 2.5)
SUNS = {"high": (38, 36), "low": (29, 22)}
FULL_MINUTES = 60


def plaster():
    """흙손 자국이 옅게 남은 회벽."""
    m, nt, out = material("plaster")
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    n = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 0.055, "Detail": 4.0, "Roughness": 0.5, "Distortion": 0.15}).outputs[0]
    f = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 2.4, "Detail": 4.0, "Roughness": 0.7}).outputs[0]
    h = math_node(nt, "ADD", math_node(nt, "MULTIPLY", n, 2.2), math_node(nt, "MULTIPLY", f, 0.05))
    b = add(nt, "ShaderNodeBump", {"Strength": 0.35, "Distance": 0.8, "Height": h}).outputs[0]
    col = ramp(nt, n, [(0.30, (0.70, 0.685, 0.665)), (0.70, (0.785, 0.772, 0.755))])
    q = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": col, "Normal": b, "Roughness": 0.95, "Specular IOR Level": 0.1})
    nt.links.new(q.outputs[0], out.inputs[0])
    return m


def travertine():
    """켜켜이 쌓인 트래버틴: 가로로 흐르는 옅은 층과 군데군데 뚫린 작은 구멍."""
    m, nt, out = material("stone")
    p = add(nt, "ShaderNodeSeparateXYZ", {0: add(nt, "ShaderNodeTexCoord").outputs["Object"]}).outputs
    M = lambda op, a, b=0.0: math_node(nt, op, a, b)

    def noise(sx, sy, sz, detail, rough, off, bend=0.0):
        v = add(nt, "ShaderNodeCombineXYZ", {0: M("ADD", M("MULTIPLY", p[0], sx), off), 1: M("MULTIPLY", p[1], sy), 2: M("MULTIPLY", p[2], sz)})
        return add(nt, "ShaderNodeTexNoise", {"Vector": v.outputs[0], "Scale": 1.0, "Detail": detail, "Roughness": rough, "Distortion": bend}).outputs[0]
    bed, fine, cloud = noise(0.035, 0.05, 0.62, 5, 0.6, 3, 0.5), noise(0.9, 0.9, 3.2, 4, 0.65, 9), noise(0.10, 0.10, 0.18, 3, 0.5, 40)
    pit = ramp(nt, noise(0.75, 0.75, 2.6, 2, 0.5, 70), [(0.655, (0, 0, 0)), (0.70, (1, 1, 1))])
    hole = M("MULTIPLY", pit, ramp(nt, bed, [(0.46, (0, 0, 0)), (0.56, (1, 1, 1))]))
    t = M("ADD", M("MULTIPLY", bed, 0.62), M("ADD", M("MULTIPLY", fine, 0.16), M("MULTIPLY", cloud, 0.22)))
    col = ramp(nt, t, [(0.36, (0.56, 0.505, 0.44)), (0.50, (0.70, 0.655, 0.595)), (0.64, (0.80, 0.765, 0.715))])
    col = mix(nt, M("MULTIPLY", hole, 0.62), col, (0.30, 0.255, 0.21))
    b = add(nt, "ShaderNodeBump", {"Strength": 0.8, "Distance": 0.10, "Height": M("SUBTRACT", M("MULTIPLY", fine, 0.18), hole)}).outputs[0]
    q = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": col, "Normal": b, "Roughness": 0.72, "Specular IOR Level": 0.3})
    nt.links.new(q.outputs[0], out.inputs[0])
    return m


def slab():
    xs = np.linspace(-90, 90, 120)
    v = [(x, y, z) for x in xs for y, z in ((0, -40), (0, 0), (24, 0), (24, -40))]
    f = [(4 * i + j, 4 * i + (j + 1) % 4, 4 * i + 4 + (j + 1) % 4, 4 * i + 4 + j) for i in range(len(xs) - 1) for j in range(4)]
    ob = eased(mesh_object("stone", v, f, travertine(), smooth=False), 0.09, 4)
    b = ob.modifiers.new("b", "BEVEL")
    b.width, b.segments, b.limit_method, b.angle_limit = 0.32, 5, "ANGLE", 0.9


def only_shadow(ob):
    for ray in ("camera", "glossy", "transmission", "diffuse"):
        setattr(ob, "visible_" + ray, False)


def sun_through_leaves(azimuth, height):
    """왼쪽 앞의 틈으로 드는 햇살 한 줄기와 그 앞의 잎."""
    a, e = math.radians(azimuth), math.radians(height)
    d = Vector((math.cos(e) * math.cos(a), math.cos(e) * math.sin(a), -math.sin(e))).normalized()
    light("SUN", tuple(-d * 500), (0, 0, 0), 4.3, 0.045, (1, 0.955, 0.90))
    black = plain("black", (0, 0, 0), 1)
    side = d.cross(Vector((0, 0, 1))).normalized()
    up = side.cross(d).normalized()
    centre, gap = Vector((4, 24, 17)) - d * 170, 40
    for x in (-200 - gap / 2, 200 + gap / 2):
        c = centre + side * x
        only_shadow(mesh_object("shade", [tuple(c + side * i * 200 + up * j * 300) for i, j in ((-1, -1), (1, -1), (1, 1), (-1, 1))], [(0, 1, 2, 3)], black, smooth=False))
    rng = np.random.default_rng(3)
    for i in range(26):
        t = i / 25
        c = centre + side * (-gap / 2 + gap * (0.15 + 0.75 * t) + rng.normal(0, 1.2)) + up * (22 - 46 * t + rng.normal(0, 2.5)) - d * rng.uniform(0, 30)
        turn, long, wide = rng.uniform(-0.9, 0.5), rng.uniform(4, 7), rng.uniform(0.8, 1.3)
        u, v = side * math.cos(turn) + up * math.sin(turn), up * math.cos(turn) - side * math.sin(turn)
        ring = [tuple(c + u * long * math.cos(z) / 2 + v * wide * math.sin(z) / 2) for z in np.linspace(0, 2 * math.pi, 12, endpoint=False)]
        only_shadow(mesh_object("leaf", ring, [tuple(range(12))], black, smooth=False))


def frame(spec, opaque):
    """원점(모래시계 가운데, 돌 앞 모서리)이 그림의 정해진 자리에 오는 카메라."""
    left, right, above, below, px = spec
    sc = reset()
    sc.cycles.max_bounces = sc.cycles.transmission_bounces = 20
    sc.cycles.seed = 1
    sc.render.film_transparent = not opaque
    w, h = round((left + right) * px), round((above + below) * px)
    camera(sc, w, h, CM * px, DIST, EYE, above * px)
    sc.camera.data.shift_x = (w / 2 - left * px) / w
    return sc


def still(tmp, name, size, sun):
    sc = frame(FRAMES[size], True)
    hg.shell()
    fill_lower(25)
    for o in bpy.context.scene.objects:
        if o.type == "MESH":
            o.visible_camera = o.visible_glossy = False
    slab()
    box("wall", (-300, 24, -60), (300, 26, 160), plaster(), 0)
    bpy.ops.mesh.primitive_uv_sphere_add(radius=1.33, segments=64, ring_count=32, location=(-8.9, 1.75, 1.33), rotation=(0.5, 0.3, 0.9))
    bpy.ops.object.shade_smooth()
    bpy.context.object.data.materials.append(timber("bead", 62, axis="x", ring=0.6, core=(5, 1), dye=(1.04, 0.96, 0.86), rough=0.36))
    world(0.22)
    sun_through_leaves(*SUNS[sun])
    light("AREA", (-150, -160, 120), (0, 8, 10), 24000, 120)
    save(OUT, f"{name}.webp", shoot(sc, f"{tmp}/{name}.png", 56)[..., :3], 90)


def fill_lower(minutes):
    """아래 칸에 [minutes] 분어치 모래. 그림자를 만드는 데만 쓴다."""
    m = hg.lower_level(hg.FULL * minutes / FULL_MINUTES)
    reach = hg.R - hg.WALL
    # 유리 바닥이 비었을 때 밑이 새까맣게 비치지 않게, 빛을 반쯤 통과시켜 그림자를 옅게 한다
    veil, nt, out = material("veil")
    nt.links.new(add(nt, "ShaderNodeBsdfTransparent", {"Color": (0.52, 0.52, 0.52, 1)}).outputs[0], out.inputs[0])
    hg.turned("heap", [(0, hg.WALL + 0.4), (reach - 0.3, hg.WALL + 0.6), (reach - 0.1, hg.WALL + max(0.7, m)), (0, hg.WALL + m + hg.HEAP * reach)], veil)


def etched(marks_up):
    """유리에 새긴 눈금: 5분마다, 모래 부피로 잰 자리라 간격이 고르지 않다."""
    ink = plain("etch", (0.16, 0.13, 0.11), 0.6)
    t = Tubes()
    for minute in range(5, FULL_MINUTES + 1, 5):
        level = hg.upper_level(hg.FULL * minute / FULL_MINUTES)
        z, r = hg.H / 2 + (level if marks_up else -level), hg.outer(level) + 0.012
        half, middle = math.radians(17 if minute % 10 == 0 else 8), -math.pi / 2 - math.radians(38)
        arc = [Vector((hg.CENTRE[0] + r * math.cos(a), hg.CENTRE[1] + r * math.sin(a), z)) for a in np.linspace(middle - half, middle + half, 14)]
        t.add(arc, [0.020] * len(arc), 8)
    mesh_object("marks", t.v, t.f, ink)


def glass(tmp, name, marks_up):
    layers = []
    for kind, value in (("white", 1.0), ("black", 0.0)):
        sc = frame(GLASS, False)
        hg.shell()
        etched(marks_up)
        box("wall", (-8.8, 16.9, -60), (8.8, 17.0, 60), hg.glow(value), 0)
        for x in (-11.4, 11.4):
            hg.unseen(box("edge", (x - 2.4, 16, -10), (x + 2.4, 17, 60), plain("dark", (0.10, 0.10, 0.105), 1), 0))
        hg.room_light()
        light("AREA", (-150, -160, 120), (0, 8, 10), 24000, 120)
        layers.append(shoot(sc, f"{tmp}/{name}_{kind}.png", 140).astype(np.float32))
    save(OUT, f"{name}.webp", thinner(clear_from(*layers)), 94)


def clear_from(white, black):
    return hg.clear_picture(white, black, np.zeros(white.shape[:2] + (1,), np.float32), hg.R * 1.012 * CM * GLASS[4])


def thinner(picture):
    """벽이 얇아 보이게 옆선의 검은 테를 옅게 하고, 모래 앞에 비치는 바닥의 둥근 줄도 줄인다."""
    left, _, above, _, px = GLASS
    h, w = picture.shape[:2]
    cm = CM * DIST / (DIST + hg.CENTRE[1])
    x = np.abs(np.arange(w) / px - left)[None, :] / cm
    drop = np.arange(h)[:, None] / px - above
    z = EYE - (drop / (CM * DIST) + EYE / DIST) * (DIST + hg.CENTRE[1])
    ramp_ = lambda v, a, b: np.clip((v - a) / (b - a), 0, 1)
    side = ramp_(x, 4.55, 4.95) * ramp_(z, 0.6, 1.6) * ramp_(z, 23.6, 22.6)
    foot = ramp_(x, 4.6, 4.0) * ramp_(z, 0.2, 0.5) * ramp_(z, 2.6, 2.0)
    dark = ramp_(picture[..., :3].astype(np.float32).mean(2), 150, 60)
    out = picture.copy()
    out[..., 3] = (picture[..., 3] * (1 - dark * np.maximum(side * 0.5, foot * 0.7))).astype(picture.dtype)
    return out


def grain():
    """이어 붙여도 티가 나지 않는 모래 알갱이."""
    rng = np.random.default_rng(5)
    n = 256
    f = np.fft.fftfreq(n)
    r = np.hypot(*np.meshgrid(f, f))
    layer = lambda s: np.real(np.fft.ifft2(np.fft.fft2(rng.normal(0, 1, (n, n))) * np.exp(-(r * s) ** 2)))
    a, b = layer(1.9), layer(5.0)
    v = 1 + 0.13 * a / a.std() + 0.07 * b / b.std()
    c = np.clip(np.array((0.030, 0.043, 0.064)) * v[..., None], 0, 1) ** (1 / 2.2)
    save(OUT, "sand_grain.webp", (c * 255).astype(np.uint8), 90)


if __name__ == "__main__":
    folder, wanted = sys.argv[1], sys.argv[2:]
    os.makedirs(folder, exist_ok=True)
    os.makedirs(os.path.join(HERE, "..", "..", OUT), exist_ok=True)
    jobs = {"sand_grain": grain, "glass_up": lambda: glass(folder, "glass_up", True), "glass_down": lambda: glass(folder, "glass_down", False)}
    for size in FRAMES:
        for sun in SUNS:
            name = f"still_{size}_{sun}"
            jobs[name] = lambda n=name, a=size, b=sun: still(folder, n, a, b)
    for key, job in jobs.items():
        if not wanted or key in wanted:
            job()
