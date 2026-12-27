"""모래시계 화면의 정물을 3D 로 렌더링한다 (Blender Cycles, 2026-12-27). 모래시계 모양은 render_hourglass.py 와 같다.

  still_{phone,wide}_{high,low}.webp   회벽과 트래버틴 돌, 나무 구슬, 모래시계의 그림자. 해가 높을 때와 낮을 때
  hourglass_glass.webp                 모래가 없는 유리
  hourglass_panes.webp                 그 유리에 비친 창
  sand_grain.webp, sand_stream.webp    모래 알갱이와 떨어지는 줄기 (이어 붙이는 타일)

모래는 넣지 않는다: 남은 시간만큼 앱이 그린다 (feature:hourglass 의 SandShape).
치수는 dp 이고 앱의 StillScene.kt 와 같아야 한다. 원점은 모래시계 가운데(가로)와 돌 앞 모서리(세로)다.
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
    add, box, light, material, math_node, mesh_object, mix, plain, ramp, reset, shoot, world)

OUT = "feature/hourglass/src/main/res/drawable-nodpi"
CM = 17.2                          # 1cm = 17.2dp
DIST, EYE = 330, 62                # 카메라 거리와 높이 (cm)
# (모래시계 왼쪽, 오른쪽, 돌 모서리 위, 아래, 1dp 의 픽셀)
FRAMES = {"phone": (290, 190, 720, 330, 2.25), "wide": (560, 360, 720, 330, 1.6)}
GLASS = (125, 125, 500, 20, 2.5)
# 새긴 글자의 자리: 모래시계 가운데에서 왼쪽으로, 돌 모서리에서 아래로, 반 너비 (dp)
ENGRAVED = {"phone": (58, 129, 100), "wide": (125, 123, 130)}
SUNS = {"high": (38, 36), "low": (29, 22)}
FULL_MINUTES = 60
SAMPLES = {"glass": 140, "still": 56}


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
    save(OUT, f"{name}.webp", smoothed(shoot(sc, f"{tmp}/{name}.png", SAMPLES["still"])[..., :3], size), 90)


def smoothed(picture, size):
    """글자를 새기는 자리의 돌 구멍을 메운다: 구멍이 글자 획처럼 읽혔다. 자리는 앱의 StillScene 과 같다."""
    left, _, above, _, px = FRAMES[size]
    aside, down, half = ENGRAVED[size]
    x, y, w, h = ((left - aside) * px, (above + down) * px, half * px, 24 * px)
    grey = cv2.cvtColor(picture, cv2.COLOR_BGR2GRAY).astype(np.float32)
    # 돌의 층은 가로로 흐르므로 가로로만 흐린 것과 견주어 구멍만 고른다
    holes = (np.abs(cv2.GaussianBlur(grey, (0, 0), 26 * px / 2, sigmaY=0.6) - grey) > 6).astype(np.uint8)
    holes = cv2.dilate(holes, np.ones((7, 11), np.uint8))
    kept = np.zeros_like(holes)
    kept[round(y - h):round(y + h), round(x - w):round(x + w)] = 1
    return cv2.inpaint(picture, holes * kept, 4, cv2.INPAINT_TELEA)


def fill_lower(minutes):
    """아래 칸에 [minutes] 분어치 모래. 그림자를 만드는 데만 쓴다."""
    m = hg.lower_level(hg.FULL * minutes / FULL_MINUTES)
    # 유리 바닥이 비었을 때 밑이 새까맣게 비치지 않게, 빛을 반쯤 통과시켜 그림자를 옅게 한다
    veil, nt, out = material("veil")
    nt.links.new(add(nt, "ShaderNodeBsdfTransparent", {"Color": (0.74, 0.74, 0.74, 1)}).outputs[0], out.inputs[0])
    hs = np.linspace(hg.FLOOR + 0.05, m + hg.HEAP * (hg.R - hg.WALL) - 0.05, 40)
    hg.turned("heap", [(0, hg.WALL + hs[0])] + [(hg.heap_radius(m, q) - 0.05, hg.WALL + q) for q in hs], veil)


def glass(tmp):
    """모래가 없는 유리와 거기 비친 창. 뒤집히는 동안 창 모양이 유리를 따라 돌면 안 되므로 앱이 따로 겹친다."""
    layers = {}
    for panes in (False, True):
        for kind, value in (("white", 1.0), ("black", 0.0)):
            sc = frame(GLASS, False)
            hg.shell()
            box("wall", (-8.8, 16.9, -60), (8.8, 17.0, 60), hg.glow(value), 0)
            hg.edges()
            hg.window_light(panes)
            layers[panes, kind] = shoot(sc, f"{tmp}/glass_{kind}_{panes}.png", SAMPLES["glass"]).astype(np.float32)
    save_glass(*(clear_from(layers[panes, "white"], layers[panes, "black"]) for panes in (False, True)))


def save_glass(plain, lit):
    """[lit] 은 [plain] 위에 흰 막을 겹친 것과 같다. 그 막만 떼어 낸다."""
    clear = lambda picture: 1 - picture[..., 3].astype(np.float32) / 255
    shine = np.clip(1 - clear(lit) / np.maximum(clear(plain), 1e-3), 0, 1)
    shine = np.where(shine > 0.02, shine, 0)
    save(OUT, "hourglass_glass.webp", plain, 94)
    save(OUT, "hourglass_panes.webp", np.dstack([np.full(shine.shape + (3,), 255.0), shine * 255]).astype(np.uint8), 92)


def clear_from(white, black):
    return hg.clear_picture(white, black, np.zeros(white.shape[:2] + (1,), np.float32), hg.R * 1.012 * CM * GLASS[4], GLASS[4])


SAND = np.array((33, 35, 38)) / 255    # 모래색: 검은 모래 (BGR, 2026-12-27 사용자 결정)
GLINT = np.array((0.88, 0.95, 1.0))   # 빛을 받은 알갱이


def looped(rng, shape, blur):
    """위아래·좌우가 이어지는 무늬. 평균 0, 표준편차 1."""
    f = np.hypot(*np.meshgrid(np.fft.fftfreq(shape[1]), np.fft.fftfreq(shape[0])))
    n = np.real(np.fft.ifft2(np.fft.fft2(rng.normal(0, 1, shape)) * np.exp(-(f * blur) ** 2)))
    return n / n.std()


def grain():
    """이어 붙여도 티가 나지 않는 검은 모래. 알갱이마다 밝기가 다르고, 드문드문 빛을 받은 알이 반짝인다."""
    rng = np.random.default_rng(5)
    n = (384, 384)
    a, b, c, d = looped(rng, n, 2.6), looped(rng, n, 60), looped(rng, n, 2.8), looped(rng, n, 3.4)
    v = 1 + 0.26 * a + 0.04 * b - 0.40 * np.clip(d - 1.6, 0, 1)
    glint = 0.42 * np.clip(c - 1.75, 0, 1) + 0.04 * np.clip(c - 0.6, 0, 1)
    save(OUT, "sand_grain.webp", (np.clip(SAND * v[..., None] + GLINT * glint[..., None], 0, 1) * 255).astype(np.uint8), 90)


def stream():
    """떨어지는 줄기 (8×300dp, 1dp = 3px, 위아래로 이어진다). 굵기와 자리가 조금씩 흔들리고 둘레에 흩어진 알이 있다."""
    rng = np.random.default_rng(11)
    w, h = 24, 900
    line = lambda blur: looped(rng, (h, 1), blur)[:, 0]
    x = np.arange(w)[None, :] + 0.5
    middle = w / 2 + 0.55 * line(160) + 0.35 * line(30)
    half = np.clip(1.75 + 0.45 * line(40) + 0.30 * line(9), 0.7, 3.0)
    alpha = np.clip(half[:, None] - np.abs(x - middle[:, None]) + 0.5, 0, 1) * np.clip(0.86 + 0.20 * looped(rng, (h, w), 3.0), 0.35, 1)
    for _ in range(150):
        cy, cx, r = rng.uniform(0, h), w / 2 + rng.normal(0, 2.6), rng.uniform(0.6, 1.1)
        dy = np.abs(np.arange(h) + 0.5 - cy)
        away = np.hypot(np.minimum(dy, h - dy)[:, None], x - cx)
        alpha = np.maximum(alpha, np.clip(r - away + 0.5, 0, 1) * 0.8)
    v = 1.05 + 0.26 * looped(rng, (h, w), 2.6)
    save(OUT, "sand_stream.webp", np.dstack([np.clip(SAND * v[..., None], 0, 1), alpha]).__mul__(255).astype(np.uint8), 92)


if __name__ == "__main__":
    folder, wanted = sys.argv[1], sys.argv[2:]
    os.makedirs(folder, exist_ok=True)
    os.makedirs(os.path.join(HERE, "..", "..", OUT), exist_ok=True)
    jobs = {"sand_grain": grain, "sand_stream": stream, "glass": lambda: glass(folder)}
    for size in FRAMES:
        for sun in SUNS:
            name = f"still_{size}_{sun}"
            jobs[name] = lambda n=name, a=size, b=sun: still(folder, n, a, b)
    for key, job in jobs.items():
        if not wanted or key in wanted:
            job()
