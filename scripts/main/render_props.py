"""메인·상세 화면의 소품을 3D 로 만들어 실사 렌더링한다 (Blender Cycles, 2026-12-22). 재질·도우미는 render_room.py 것을 쓴다.

  wall_shelf_1~3.webp   메인 벽 선반 (판자 363×20dp + 둘레 그림자). 왼쪽 위 빛
  diary_<해>.webp       해마다의 다이어리  diary_spine_<해>.webp  보관함에 꽂은 권
  day_rod.webp, day_bead_*.webp  오늘의 습관을 꿴 황동 막대와 구슬
  shelf_bowl*.webp      오늘의 구슬이 떨어지는 작은 나무 그릇
  jar_tag.webp          삼끈 나비 매듭과 이름표

사진·AI 그림은 쓰지 않는다.
사용: python scripts/main/render_props.py <임시폴더> [이름 ...] [--quick]   (저장소 루트에서)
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
import render_room as room  # noqa: E402
from render_room import (  # noqa: E402
    add, box, catcher, lathe, light, material, math_node,
    mesh_object, mix, over, plain, ramp, reset, rounded, shoot, world, Tubes)

ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
CORE = "core/designsystem/src/main/res/drawable-nodpi"
LIST = "feature/habit-list/src/main/res/drawable-nodpi"
JAR = "core/jarscene/src/main/res/drawable-nodpi"
COVER = "core/designsystem/src/main/res/drawable-nodpi"
ARCHIVE = "feature/archive/src/main/res/drawable-nodpi"
YEARS = []
DETAIL = "feature/habit-detail/src/main/res/drawable-nodpi"
CM = 2.545     # 메인 화면에서 1cm = 2.545dp (보관함과 같은 배율)


def save(folder, name, bgra, quality=92):
    path = os.path.join(ROOT, folder, name)
    cv2.imwrite(path, bgra, [cv2.IMWRITE_WEBP_QUALITY, quality])
    print(name, bgra.shape[1], "x", bgra.shape[0], os.path.getsize(path) // 1024, "KB", flush=True)


def camera(sc, w, h, scale, dist, height, front_y, x=0.0):
    """물체 앞면(y=0, z=0)이 그림 (가운데, front_y) 에 오고 그곳에서 1cm = scale px 인 수평 카메라."""
    focal = scale * dist
    horizon = front_y - focal * height / dist
    cam = bpy.data.cameras.new("c")
    cam.sensor_fit, cam.sensor_width = "HORIZONTAL", 36
    cam.lens = focal * 36 / w
    cam.shift_y = (horizon - h / 2) / w
    cam.clip_end = 5000
    ob = bpy.data.objects.new("c", cam)
    ob.location, ob.rotation_euler = (x, -dist, height), (math.pi / 2, 0, 0)
    bpy.context.collection.objects.link(ob)
    sc.camera = ob
    sc.render.resolution_x, sc.render.resolution_y = w, h


def daylight(k=1.0, amb=0.85):
    """왼쪽 위 창에서 드는 부드러운 빛."""
    world(amb)
    light("AREA", (-230, -300, 330), (0, 0, 0), 330000 * k, 110)


def shade_only(img, strength, floor=0.0, rim=(24, 24)):
    """그림자 잡는 면에서 옅게 깔린 그늘을 덜고 가장자리를 0 으로."""
    a = np.clip((img[..., 3].astype(np.float32) / 255 - floor) / (1 - floor), 0, 1) * strength
    h, w = a.shape
    ys, xs = np.mgrid[0:h, 0:w].astype(np.float32)
    edge = np.minimum(np.minimum(xs, w - 1 - xs) / rim[0], np.minimum(ys, h - 1 - ys) / rim[1])
    a *= np.clip(edge, 0, 1)
    return np.dstack([np.zeros((h, w, 3), np.float32), a * 255]).astype(np.uint8)


# ---------------------------------------------------------------- 나무

def timber(name, seed, axis="x", ring=0.52, core=(9.0, -30.0), dye=(1.0, 1.0, 1.0), rough=0.44, contrast=1.0):
    """통나무에서 켠 오크 (2026-12-23): 나이테를 통나무 축에서 잰 거리로 만들어 윗면의 산 무늬, 앞면의 곧은 줄, 마구리의 둥근 테가 한 덩어리로 이어진다.
    봄나무의 짧은 물관, 가는 섬유, 밝은 방사 조직, 판마다 다른 얼룩까지. 단위는 cm, axis = 결 방향, core = 통나무 가운데 (나머지 두 축)."""
    m, nt, out = material(name)
    M = lambda op, a, b=0.0: math_node(nt, op, a, b)
    r = random.Random(seed)
    raw = add(nt, "ShaderNodeSeparateXYZ", {0: add(nt, "ShaderNodeTexCoord").outputs["Object"]}).outputs
    a_, b_ = [k for k in range(3) if k != "xyz".index(axis)]
    u, a, b = M("ADD", raw["xyz".index(axis)], r.random() * 500), raw[a_], raw[b_]

    def noise(su, sab, detail=2.0, rough_=0.5, off=0.0):
        v = add(nt, "ShaderNodeCombineXYZ", {0: M("MULTIPLY", u, su), 1: M("ADD", M("MULTIPLY", a, sab), off + seed * 3.7), 2: M("MULTIPLY", b, sab)}).outputs[0]
        return add(nt, "ShaderNodeTexNoise", {"Vector": v, "Scale": 1.0, "Detail": detail, "Roughness": rough_}).outputs[0]
    centred = lambda n, k: M("MULTIPLY", M("SUBTRACT", n, 0.5), k)
    # 나무가 곧게 자라지 않아 나이테가 길이 방향으로 굽이친다
    da = M("ADD", M("SUBTRACT", a, core[0]), M("ADD", centred(noise(0.013, 0.02), 26.0), centred(noise(0.05, 0.10, off=40), 3.0)))
    db = M("ADD", M("SUBTRACT", b, core[1]), M("ADD", centred(noise(0.010, 0.02, off=80), 9.0), centred(noise(0.09, 0.35, off=120), 0.55)))
    dist = M("SQRT", M("ADD", M("MULTIPLY", da, da), M("MULTIPLY", db, db)))
    saw = M("FRACT", M("DIVIDE", dist, ring))
    late = ramp(nt, saw, [(0.0, (0.55,) * 3), (0.10, (0.08,) * 3), (0.55, (0.30,) * 3), (0.90, (1.0,) * 3), (0.985, (0.95,) * 3)])
    spring = ramp(nt, saw, [(0.02, (0.2,) * 3), (0.08, (1,) * 3), (0.34, (0.75,) * 3), (0.52, (0,) * 3)])
    fibre = noise(0.10, 5.0, 5.0, 0.66)
    pore = ramp(nt, noise(0.50, 9.0, 2.0, off=7), [(0.57, (0, 0, 0)), (0.67, (1, 1, 1))])
    pore = M("MULTIPLY", pore, spring)
    ray = ramp(nt, noise(1.3, 2.6, 1.0, off=19), [(0.70, (0, 0, 0)), (0.78, (1, 1, 1))])
    cloud = noise(0.022, 0.05, 3.0, off=33)
    f = M("ADD", M("MULTIPLY", late, 0.44 * contrast), M("ADD", centred(fibre, 0.95 * contrast), centred(cloud, 0.60)))
    d = lambda c: tuple(x * y for x, y in zip(c, dye))
    col = ramp(nt, M("ADD", f, 0.28), [(0.10, d((0.735, 0.545, 0.340))), (0.42, d((0.610, 0.415, 0.232))), (0.72, d((0.455, 0.280, 0.140))), (1.0, d((0.325, 0.185, 0.085)))])
    col = mix(nt, M("MULTIPLY", pore, 0.55 * contrast), col, d((0.150, 0.080, 0.036)))
    col = mix(nt, M("MULTIPLY", ray, 0.16), col, d((0.82, 0.64, 0.42)))
    height = M("SUBTRACT", M("MULTIPLY", fibre, 0.35), M("ADD", M("MULTIPLY", pore, 0.8), M("MULTIPLY", late, -0.12)))
    bump = add(nt, "ShaderNodeBump", {"Strength": 0.30, "Distance": 0.05, "Height": height}).outputs[0]
    b = add(nt, "ShaderNodeBsdfPrincipled", {
        "Base Color": col, "Normal": bump, "Specular IOR Level": 0.42, "Coat Weight": 0.10, "Coat Roughness": 0.35,
        "Roughness": M("ADD", rough, M("MULTIPLY", pore, 0.25))})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


def unseen(ob):
    """카메라에는 안 보이고 빛만 주고받는 것: 벽·판자가 물건 아래와 뒤를 어둡게 하고 제 색을 되비춘다."""
    ob.visible_camera = False
    return ob


def eased(ob, amount, seed, step=1.0):
    """대패로 다듬은 모서리: 기계로 자른 듯 똑바르지 않게 앞 모서리를 아주 조금 흔든다."""
    rng = np.random.default_rng(seed)
    ph = rng.random(4) * 6.28
    for v in ob.data.vertices:
        w = sum(math.sin(v.co.x * k + p) for k, p in zip((0.031, 0.083, 0.19, 0.41), ph)) / 4
        v.co.y += w * amount * (1 if v.co.y < 1 else 0)
        v.co.z += w * amount * 0.5
    return ob


# ---------------------------------------------------------------- 선반

def board(name, x0, x1, y1, z0, mat, seed):
    """길이로 잘게 나눈 판자. 앞 모서리가 살짝 흔들리고 네 모서리를 둥글렸다. 앞면 y=0, 윗면 z=0."""
    xs = np.linspace(x0, x1, 60)
    ring = [(0, z0), (0, 0), (y1, 0), (y1, z0)]
    v = [(x, y, z) for x in xs for y, z in ring]
    f = [(4 * i + j, 4 * i + (j + 1) % 4, 4 * i + 4 + (j + 1) % 4, 4 * i + 4 + j) for i in range(len(xs) - 1) for j in range(4)]
    f += [(3, 2, 1, 0), tuple(4 * (len(xs) - 1) + j for j in range(4))]
    ob = eased(mesh_object(name, v, f, mat, smooth=False), 0.10, seed)
    b = ob.modifiers.new("b", "BEVEL")
    b.width, b.segments, b.limit_method, b.angle_limit = 0.34, 4, "ANGLE", 0.9
    return ob


def plank(tmp, name, folder, width, depth, front, side, below, dist, height, slab, scale, shadow, seed=11, core=(9.0, -30.0), ring=0.52):
    """선반 판자 하나. 단위는 dp: 폭 width, 윗면이 보이는 높이 depth, 앞면 front, 둘레 여백 side·below. slab = 판자 실제 깊이(dp)."""
    w, h = round((width + side * 2) * scale), round((depth + front + below) * scale)
    layers = []
    for cast in (False, True):
        sc = reset()
        camera(sc, w, h, scale, dist, height, depth * scale)
        # 결의 크기: 재질은 cm 기준이라 dp 장면에서는 물체를 줄여 만들고 키운다
        k = CM
        ob = board("plank", -width / 2 / k, width / 2 / k, slab / k, -front / k, timber("oak", seed, ring=ring, core=core, dye=(1.10, 1.03, 0.93)), seed)
        ob.scale = (k, k, k)
        if cast:
            catcher((-900, slab, -600), (900, slab + 3, 400))
        else:
            unseen(box("wall", (-900, slab, -600), (900, slab + 3, 400), plain("wall", (0.86, 0.86, 0.85), 1), 0))
        world(0.60, (1.0, 0.96, 0.90))
        light("AREA", (-330, -230, 520), (0, 0, -10), 1230000, 90, (1, 0.94, 0.84))
        layers.append(shoot(sc, f"{tmp}/{name}_{int(cast)}.png", 160 if not cast else 64))
    wood = room.grade(layers[0], 1.14, 0.55, 0.88)
    save(folder, f"{name}.webp", over(wood, shade_only(layers[1], shadow, 0.16, (side * scale, below * scale * 0.6))), 93)


def wall_shelf(tmp):
    # 앞에서 본 윗면 12dp, 앞면 8dp. 위에 선 병·화분과 같은 눈높이. 줄마다 결이 다르게 세 장을 만든다
    for n, (seed, core) in enumerate(((11, (6.0, -30.0)), (27, (13.0, -24.0)), (42, (-2.0, 34.0))), 1):
        plank(tmp, f"wall_shelf_{n}", CORE, 363, 12, 8, 12, 44, 1650, 440, 46, 3.5, 0.60, seed, core)


# ---------------------------------------------------------------- 다이어리

def book_cloth(name, color):
    """두꺼운 책 천 (북클로스): 씨실·날실이 엇갈리고 군데군데 굵은 실이 지나가며, 모서리는 손을 타 밝게 닳았다."""
    m, nt, out = material(name)
    M = lambda op, a, b=0.0: math_node(nt, op, a, b)
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    p = add(nt, "ShaderNodeSeparateXYZ", {0: co}).outputs
    v = M("ADD", p[1], p[2])
    def slub(sx, sv, off):
        w = add(nt, "ShaderNodeCombineXYZ", {0: M("MULTIPLY", p[0], sx), 1: M("ADD", M("MULTIPLY", v, sv), off)}).outputs[0]
        return add(nt, "ShaderNodeTexNoise", {"Vector": w, "Scale": 1.0, "Detail": 3.0, "Roughness": 0.6}).outputs[0]
    weft, warp = slub(0.35, 6.5, 0), slub(6.5, 0.35, 50)
    weave = M("MULTIPLY", M("ADD", M("SINE", M("MULTIPLY", p[0], 30.0)), 0.0), M("SINE", M("MULTIPLY", v, 30.0)))
    thread = M("ADD", M("MULTIPLY", M("ADD", weft, warp), 0.5), M("MULTIPLY", weave, 0.07))
    cloud = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 0.12, "Detail": 3.0}).outputs[0]
    t = M("ADD", thread, M("MULTIPLY", M("SUBTRACT", cloud, 0.5), 0.25))
    # 밝은 천은 같은 비율로 벌리면 얼룩져 보인다: 실의 명암을 좁힌다
    low, high, rub = (0.80, 1.18, 1.25) if color[0] > 0.5 else (0.52, 1.75, 2.6)
    col = ramp(nt, t, [(0.34, tuple(c * low for c in color)), (0.50, color), (0.68, tuple(min(1, c * high + 0.012) for c in color))])
    n0 = add(nt, "ShaderNodeNewGeometry").outputs["Normal"]
    soft = add(nt, "ShaderNodeBevel", {"Radius": 0.42}).outputs[0]
    same = add(nt, "ShaderNodeVectorMath", {0: n0, 1: soft}, operation="DOT_PRODUCT").outputs["Value"]
    worn = M("MULTIPLY", ramp(nt, same, [(0.86, (1, 1, 1)), (0.985, (0, 0, 0))]), M("ADD", 0.15, M("MULTIPLY", thread, 0.9)))
    col = mix(nt, worn, col, tuple(min(1, c * rub + 0.03) for c in color))
    bump = add(nt, "ShaderNodeBump", {"Strength": 0.55, "Distance": 0.045, "Height": thread}).outputs[0]
    b = add(nt, "ShaderNodeBsdfPrincipled", {
        "Base Color": col, "Roughness": 0.74, "Specular IOR Level": 0.30, "Normal": bump, "Sheen Weight": 0.35, "Sheen Roughness": 0.45})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


def saddle(name, color):
    """가죽 끈: 잔주름과 반들거리는 면."""
    m, nt, out = material(name)
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    n = add(nt, "ShaderNodeTexVoronoi", {"Vector": co, "Scale": 5.0}).outputs["Distance"]
    c = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 0.8, "Detail": 4.0}).outputs[0]
    b = add(nt, "ShaderNodeBsdfPrincipled", {
        "Base Color": ramp(nt, c, [(0.35, tuple(x * 0.6 for x in color)), (0.65, tuple(x * 1.5 for x in color))]), "Roughness": 0.42, "Specular IOR Level": 0.5,
        "Normal": add(nt, "ShaderNodeBump", {"Strength": 0.35, "Distance": 0.05, "Height": n}).outputs[0]})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


# 반년에 한 권이다 (2026-12-31 사용자 결정): 한 해의 두 권은 같은 천의 짝이고, 해 옆에 찍은 I 과 II 로 상·하반기를 가른다.
# 해마다 다른 표지 (2026-12-25 사용자 요청): 천 색, 눌러 찍은 박의 색(밝은 쪽), 여밈. 앱의 DiaryCover.kt 와 순서·색을 맞춘다.
#   strap 넓은 가죽 끈 · cord 가는 고무 끈 · lines 책등 양 끝의 박 줄 · label 붙인 종이 이름표
GOLD, SILVER, UMBER, CREAM = (0.80, 0.58, 0.28), (0.78, 0.77, 0.74), (0.085, 0.040, 0.020), (0.88, 0.84, 0.74)
COVERS = {
    2026: ((0.172, 0.072, 0.031), GOLD, "strap"),       # 고동색
    2027: ((0.340, 0.098, 0.047), GOLD, "cord"),        # 테라코타 (2026-12-26 사용자 결정)
    2028: ((0.060, 0.095, 0.058), GOLD, "lines"),       # 짙은 올리브
    2029: ((0.030, 0.052, 0.098), SILVER, "strap"),     # 잉크 남색
    2030: ((0.560, 0.470, 0.350), UMBER, "lines"),      # 생아마
    2031: ((0.135, 0.028, 0.040), GOLD, "label"),       # 버건디
    2032: ((0.075, 0.150, 0.155), SILVER, "cord"),      # 청록 회색
    2033: ((0.370, 0.195, 0.040), CREAM, "strap"),      # 겨자
    2034: ((0.045, 0.043, 0.042), GOLD, "lines"),       # 먹색
    2035: ((0.400, 0.215, 0.185), UMBER, "label"),      # 마른 장미
    2036: ((0.175, 0.215, 0.135), CREAM, "strap"),       # 세이지
    None: ((0.250, 0.180, 0.125), GOLD, "cord"),        # 표에 없는 해: 숫자 없는 표지
}


def volumes():
    """만들 권들: (해, 반기). 표에 없는 해의 표지는 하나뿐이다."""
    return [(y, half) for y in (YEARS or COVERS) for half in ((1, 2) if y else (None,))]


def diary(tmp):
    """반기마다의 다이어리 표지. 다 만들거나 `diary:2027,2028` 처럼 해를 골라 두 권씩 만든다."""
    for year, half in volumes():
        diary_cover(tmp, year, half, *COVERS[year])


def spine(tmp):
    """보관함 책꽂이에 세워 꽂은 같은 책 (2026-12-26). 책등이 정면을 보고 해는 위에서 아래로 읽는다."""
    for year, half in volumes():
        diary_cover(tmp, year, half, *COVERS[year], stand=True)


SPINE_CM = 4.1                         # 책꽂이에서는 1cm = 4.1dp (책등 25×141dp)
SPINE_FRAME = (78, 188, 14, 172)       # 그림 폭·높이, 책등 왼쪽 끝, 책 바닥 (dp)


def diary_cover(tmp, year, half, color, foil, detail, stand=False):
    """북클로스 표지, 둥근 책등에 눌러 찍은 해, 겹겹의 종이 단면, 여밈. 116:45. stand 면 같은 책을 세운다."""
    s = 5.0 if not stand else 3.5
    w, h = (round(116 * s), round(45 * s)) if not stand else (round(SPINE_FRAME[0] * s), round(SPINE_FRAME[1] * s))
    k = s * (CM if not stand else SPINE_CM)
    layers = []
    for cast in (False, True):
        sc = reset()
        if stand:
            camera(sc, w, h, k, 640, 172, SPINE_FRAME[3] * s, x=(SPINE_FRAME[0] / 2 - SPINE_FRAME[2]) / SPINE_CM - 3.1)
        else:
            camera(sc, w, h, k, 640, 172, h - 11.2 * s)
        L, D, T, c = 34.5, 15.5, 6.2, 0.36      # 길이, 깊이, 두께, 표지 두께
        cover = book_cloth("cover", color)
        parts = []

        # 표지: 책등(앞) 이 둥글게 이어지는 ㄷ자 단면을 길이로 밀어낸다
        def u(off, back):
            r = T / 2 - off
            hinge = [(4.9, 0), (4.1, 0.04), (3.6, 0.30), (3.1, 0.30), (2.5, 0.03)]      # 책등 옆 접힘 홈
            pts = [(back, T - off)] + [(y, T - off - d) for y, d in hinge]
            pts += [(T / 2 * 0.62 - math.cos(a) * r * 0.62, T / 2 + math.sin(a) * r) for a in np.linspace(math.pi / 2, -math.pi / 2, 25)]
            return pts + [(y, off + d) for y, d in hinge[::-1]] + [(back, off)]
        ring = u(0, D) + u(c, D)[::-1]
        n = len(ring)
        xs = np.linspace(-L / 2, L / 2, 60)
        rng = np.random.default_rng(8)
        ph = rng.random(3) * 6.28
        sag = lambda x, z: (z / T) * 0.018 * (math.sin(x * 0.21 + ph[0]) + math.sin(x * 0.47 + ph[1]))      # 손을 타 살짝 울었다
        v = [(x, y, z + sag(x, z)) for x in xs for (y, z) in ring]
        f = [(i * n + j, i * n + (j + 1) % n, (i + 1) * n + (j + 1) % n, (i + 1) * n + j) for i in range(len(xs) - 1) for j in range(n)]
        f += [tuple(range(n))[::-1], tuple((len(xs) - 1) * n + j for j in range(n))]
        ob = mesh_object("cover", v, f, cover, smooth=False)
        b = ob.modifiers.new("b", "BEVEL")
        b.width, b.segments, b.limit_method, b.angle_limit = 0.11, 3, "ANGLE", 1.1
        parts.append(ob)
        # 종이: 몇 장씩 묶인 접지가 조금씩 들쭉날쭉하다
        m, nt, out = material("pages")
        co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
        mp = add(nt, "ShaderNodeMapping", {"Vector": co, "Scale": (0.05, 0.05, 11.0)}).outputs[0]
        no = add(nt, "ShaderNodeTexNoise", {"Vector": mp, "Scale": 2.0, "Detail": 4.0, "Roughness": 0.7}).outputs[0]
        bs = add(nt, "ShaderNodeBsdfPrincipled", {
            "Base Color": ramp(nt, no, [(0.36, (0.40, 0.31, 0.20)), (0.47, (0.74, 0.66, 0.52)), (0.60, (0.88, 0.82, 0.70))]), "Roughness": 0.92,
            "Normal": add(nt, "ShaderNodeBump", {"Strength": 0.8, "Distance": 0.07, "Height": no}).outputs[0]})
        nt.links.new(bs.outputs[0], out.inputs[0])
        lo, hi, folds = c + 0.12, T - c - 0.12, 11
        for q in range(folds):
            z0, z1 = lo + (hi - lo) * q / folds, lo + (hi - lo) * (q + 1) / folds - 0.03
            parts.append(box("fold", (-L / 2 + 0.55, 2.6, z0), (L / 2 - 0.50 + rng.uniform(-0.10, 0.10), D - 0.5, z1), m, 0.10))
        # 책등 끝의 머리띠 (줄무늬 실)
        band_mat = plain("headband", (0.55, 0.40, 0.22), 0.7)
        parts.append(box("headband", (L / 2 - 0.52, 1.1, T * 0.24), (L / 2 - 0.22, 1.9, T * 0.76), band_mat, 0.12))
        # 눌러 찍은 옅은 금색 숫자
        gold, gnt, gout = material("gold")
        gn = add(gnt, "ShaderNodeTexNoise", {"Vector": add(gnt, "ShaderNodeTexCoord").outputs["Object"], "Scale": 7.0, "Detail": 4.0}).outputs[0]
        gb = add(gnt, "ShaderNodeBsdfPrincipled", {
            "Base Color": ramp(gnt, gn, [(0.32, tuple(v * 0.40 for v in foil)), (0.46, foil)]), "Roughness": 0.34, "Metallic": 0.75 if foil in (GOLD, SILVER) else 0.0})
        gnt.links.new(gb.outputs[0], gout.inputs[0])
        if detail == "label":
            # 책등에 붙인 종이 이름표. 숫자는 갈색 잉크다
            paper = plain("label", (0.83, 0.78, 0.68), 0.9)
            parts.append(box("label", (-L / 2 + 2.2, -0.05, T / 2 - 1.55), (-L / 2 + 11.7, 0.2, T / 2 + 1.55), paper, 0.04))
            gold = plain("ink", (0.10, 0.055, 0.030), 0.8)
        # 해와, 그 오른쪽의 권 번호 (숫자보다 조금 작은 I · II)
        for text, size, at in ((str(year), 2.9, 2.8), ("I" * half, 2.35, 9.5)) if year else ():
            cu = bpy.data.curves.new("t", "FONT")
            cu.body, cu.size, cu.extrude, cu.space_character = text, size, 0.012, 1.14
            cu.font = bpy.data.fonts.load(os.path.join(ROOT, "core/designsystem/src/main/res/font/maruburi_semibold.ttf"))
            cu.materials.append(gold)
            t = bpy.data.objects.new("t", cu)
            t.location, t.rotation_euler = (-L / 2 + at, -0.07 if detail == "label" else -0.02, T / 2 - 1.0), (math.pi / 2, 0, 0)
            bpy.context.collection.objects.link(t)
            parts.append(t)
        if detail == "lines":
            for x in (-L / 2 + 0.95, -L / 2 + 1.45, L / 2 - 1.55, L / 2 - 1.05):
                ribs = [(y - (0.02 if z < T * 0.8 else 0), z + 0.012) for (y, z) in u(0, D)[4:-6]]
                vv = [(x + dx, y, z) for (y, z) in ribs for dx in (-0.06, 0.06)]
                parts.append(mesh_object("line", vv, [(2 * i, 2 * i + 1, 2 * i + 3, 2 * i + 2) for i in range(len(ribs) - 1)], gold))
        if detail in ("strap", "cord"):
            # 둘러 묶은 끈: 넓은 가죽 끈이나 가는 고무 끈
            reach = 0.60 if detail == "strap" else 0.20
            leather = saddle("leather", tuple(v * 0.45 for v in color) if year == 2026 else tuple(v * 0.5 + 0.004 for v in color))
            sx = L / 2 - 7.6
            band = [(sx, y - 0.10 * (1 if y < 2 else 0), z) for (y, z) in [(D * 0.9, T + 0.10), (5.0, T + 0.10), (2.6, T + 0.10)] + [(py - 0.12, pz + (0.09 if pz > T / 2 else 0.0)) for (py, pz) in u(0, D)[6:-6]]]
            vv, ff = [], []
            for (x, y, z) in band:
                vv += [(x - reach, y, z), (x + reach, y, z)]
            for i in range(len(band) - 1):
                ff.append((2 * i, 2 * i + 1, 2 * i + 3, 2 * i + 2))
            st = mesh_object("strap", vv, ff, leather)
            so = st.modifiers.new("s", "SOLIDIFY")
            so.thickness, so.offset = (0.22 if detail == "strap" else 0.26), 0
            sb = st.modifiers.new("b", "BEVEL")
            sb.width, sb.segments = 0.07, 3
            parts.append(st)
        if stand:
            # 왼쪽 끝이 위로 오게 세운다: 두께 T 가 폭이 되고 가운데가 x=0 이다
            up = Matrix.Translation((-T / 2, 0, L / 2)) @ Matrix.Rotation(math.pi / 2, 4, "Y")
            for one in parts:
                one.matrix_world = up @ one.matrix_basis
        # 책등이 정면을 보게 선반과 나란히 놓는다 (2026-12-24, 13도 돌려 놓았던 것을 바꿈)
        if stand and cast:
            catcher((-60, -1.6, -1), (60, 17, 0))
            catcher((-60, 17, -1), (60, 18, 60))
        elif cast:
            catcher((-60, -1.6, -1), (60, 17, 0))
        else:
            room_around(-1.6)
        world(0.62)
        light("AREA", (-250, -230, 330), (0, 0, 0), 400000, 90)
        name = f"diary_{'spine_' if stand else ''}{f'{year}_{half}' if year else 'plain'}"
        layers.append(shoot(sc, f"{tmp}/{name}_{int(cast)}.png", (200 if not stand else 120) if not cast else 64))
    if stand:
        save(ARCHIVE, f"{name}.webp", over(layers[0], shade_only(layers[1], 0.55, 0.10, (14 * s, 14 * s))), 94)
        return
    save(COVER, f"{name}.webp", over(layers[0], shade_only(layers[1], 0.85, 0.08, (10, 6))), 94)


def room_around(front, wall=17.5):
    """물건이 선 선반과 뒤쪽 벽 (카메라에는 안 보인다)."""
    unseen(box("shelf", (-70, front, -3), (70, wall, 0), plain("shelf", (0.56, 0.37, 0.20), 0.6), 0))
    unseen(box("wall", (-200, wall, -60), (200, wall + 1, 200), plain("wall", (0.86, 0.86, 0.85), 1), 0))


def bookend(tmp):
    """책이 넘어지지 않게 받치는 큰 나무 구슬과 작은 흰 구슬."""
    s, k = 3.5, SPINE_CM
    w, h = round(88 * s), round(64 * s)
    layers = []
    for cast in (False, True):
        sc = reset()
        camera(sc, w, h, k * s, 640, 172, 50 * s, x=(88 / 2 - 6) / k)
        for name, x, y, r, mat in (("big", 4.7, 6.4, 4.7, timber("oak", 71, axis="z", ring=0.75, core=(7.0, 2.0), dye=(1.06, 0.98, 0.88), rough=0.38)),
                                   ("small", 11.6, 5.0, 2.7, plain("ivory", (0.80, 0.765, 0.69), 0.42))):
            bpy.ops.mesh.primitive_uv_sphere_add(radius=r, location=(x, y, r), segments=96, ring_count=64)
            ob = bpy.context.object
            bpy.ops.object.shade_smooth()
            ob.data.materials.append(mat)
            ob.rotation_euler = (0.5, 0.35, 0.3)
        if cast:
            catcher((-60, -0.4, -1), (90, 17, 0))
        else:
            room_around(-0.4)
        world(0.62)
        light("AREA", (-250, -230, 330), (0, 0, 0), 400000, 90)
        layers.append(shoot(sc, f"{tmp}/bookend_{int(cast)}.png", 160 if not cast else 64))
    save(ARCHIVE, "book_rack_beads.webp", over(layers[0], shade_only(layers[1], 0.80, 0.08, (8, 6))), 94)


# ---------------------------------------------------------------- 코스터

def strand(tubes, pts, radius, rng, plies=3, twist=2.4, seg=6, hair=2):
    """꼬인 실: 가닥 세 개가 서로 감긴다. 잔털도 몇 올."""
    out = []
    side = Vector((0.2, 0.1, 1)).normalized()
    dist = 0.0
    frames = []
    for i, p in enumerate(pts):
        d = (pts[min(i + 1, len(pts) - 1)] - pts[max(i - 1, 0)]).normalized()
        a = side - d * side.dot(d)
        a = a.normalized() if a.length > 1e-4 else d.orthogonal().normalized()
        side = a
        if i:
            dist += (p - pts[i - 1]).length
        frames.append((p, a, d.cross(a), dist))
    for ply in range(plies):
        ph = 2 * math.pi * ply / plies
        line = [p + (a * math.cos(ph + s * twist / radius) + b * math.sin(ph + s * twist / radius)) * radius * 0.52 for p, a, b, s in frames]
        tubes.add(line, [radius * 0.60 * (1 + 0.10 * math.sin(i * 0.9 + ply)) for i in range(len(line))], seg)
    if hair:
        for p, a, b, _ in frames[::hair]:
            t = rng.random() * 6.28
            o = a * math.cos(t) + b * math.sin(t)
            q = p + o * radius
            r = Vector([(rng.random() - 0.5) for _ in range(3)]) * radius * 1.2
            tubes.add([q, q + o * radius * 0.45 + r * 0.5, q + o * radius * 0.7 + r], [radius * 0.045] * 3, 3)
    return out


def resample(pts, step):
    """점들을 매끈한 곡선(캣멀롬)으로 이어 step 간격으로 다시 찍는다."""
    p = [pts[0] * 2 - pts[1]] + list(pts) + [pts[-1] * 2 - pts[-2]]
    fine = []
    for i in range(1, len(p) - 2):
        for t in np.linspace(0, 1, 24, endpoint=False):
            a, b, c, d = p[i - 1], p[i], p[i + 1], p[i + 2]
            fine.append(0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
    fine.append(p[-2])
    out, acc = [fine[0]], 0.0
    for a, b in zip(fine, fine[1:]):
        acc += (b - a).length
        if acc >= step:
            out.append(b)
            acc = 0.0
    return out


def jute(name, light_, dark):
    m, nt, out = material(name)
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    n = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 5.0, "Detail": 6.0, "Roughness": 0.7}).outputs[0]
    b = add(nt, "ShaderNodeBsdfPrincipled", {
        "Base Color": ramp(nt, n, [(0.32, dark), (0.66, light_)]), "Roughness": 0.92, "Specular IOR Level": 0.12,
        "Normal": add(nt, "ShaderNodeBump", {"Strength": 0.5, "Distance": 0.03, "Height": n}).outputs[0]})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


# ---------------------------------------------------------------- 오늘의 습관 막대와 선반의 그릇

BEAD_PX = 44            # 1cm = 44px. 앱에서는 구슬 지름 1.4cm 를 14dp 로 그린다
BEAD_CM, ROD_CM, KNOB_CM = 0.70, 0.075, 0.27     # 구슬·막대·끝 알의 반지름
BEAD_SIDE, ROD_LENGTH = 2.2, 20.0


def ball(name, x, r, mat, squash=1.0):
    """[x] 에 놓인 알. [squash] 는 막대 쪽으로 눌린 정도."""
    n = 40
    profile = [(r * math.sin(math.pi * i / n) + 1e-4, -r * math.cos(math.pi * i / n)) for i in range(n + 1)]
    ob = lathe(name, profile, mat, 96)
    ob.rotation_euler = (0, math.pi / 2, 0)
    ob.location = (x, 0, 0)
    ob.scale = (1, 1, squash)
    return ob


def on_the_wall(tmp, name, w_cm, build, h_cm=BEAD_SIDE):
    """벽 앞에 떠 있는 것을 찍고, 왼쪽 위 빛이 벽에 지우는 옅고 부드러운 그림자를 오른쪽 아래에 깐다."""
    w, h = round(w_cm * BEAD_PX), round(h_cm * BEAD_PX)
    sc = reset()
    camera(sc, w, h, BEAD_PX, 640, 40, h / 2)
    build()
    world(0.80, (1.0, 0.96, 0.90))
    light("AREA", (-200, -400, 260), (0, 0, 0), 360000, 120, (1, 0.95, 0.86))
    picture = shoot(sc, f"{tmp}/{name}.png", 96)
    # 그림자는 그림의 모양을 흐리고 비켜 만든다: 그림자 잡는 면을 쓰면 옅은 그늘이 네모로 남는다
    alpha = picture[..., 3].astype(np.float32)
    moved = cv2.warpAffine(alpha, np.float32([[1, 0, 0.10 * BEAD_PX], [0, 1, 0.16 * BEAD_PX]]), (w, h))
    soft = cv2.GaussianBlur(moved, (0, 0), 0.11 * BEAD_PX)
    shade = np.zeros_like(picture)
    shade[..., :3] = (28, 44, 62)       # 따뜻한 짙은 갈색 (BGR)
    shade[..., 3] = (soft * 0.40).astype(np.uint8)
    save(LIST, f"{name}.webp", over(picture, shade), 95)


def day_string(tmp):
    """오늘의 습관을 꿴 황동 막대와 두 가지 구슬 (2027-01-02). 한 것은 짙게 손때 오른 나무, 남은 것은 칠하지 않은 흰 나무."""
    def bead(name, seed, dye, contrast, rough):
        return lambda: ball("bead", 0, BEAD_CM, timber(name, seed, "x", 0.24, (3.0, -8.0), dye, rough, contrast), 0.97)

    on_the_wall(tmp, "day_bead_done", BEAD_SIDE, bead("walnut", 31, (0.46, 0.33, 0.25), 0.75, 0.30))
    on_the_wall(tmp, "day_bead_left", BEAD_SIDE, bead("maple", 7, (1.22, 1.45, 1.90), 0.28, 0.36))

    def rod():
        m, nt, out = material("brass")
        q = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": (0.50, 0.33, 0.12, 1), "Metallic": 0.85, "Roughness": 0.32})
        nt.links.new(q.outputs[0], out.inputs[0])
        half = ROD_LENGTH / 2
        bar = lathe("rod", [(0.001, -half), (ROD_CM, -half), (ROD_CM, half), (0.001, half)], m, 32)
        bar.rotation_euler = (0, math.pi / 2, 0)
        for x in (-half, half):
            ball("knob", x, KNOB_CM, m)

    on_the_wall(tmp, "day_rod", ROD_LENGTH + 0.8, rod)


def shelf_bowl(tmp):
    """맨 위 선반 가운데의 작은 나무 그릇. 52×24dp, 바닥이 그림 아래에서 5dp. 앞쪽 벽은 따로 찍어 구슬을 가린다."""
    s = 6
    w, h = 52 * s, 24 * s
    k = s * CM
    dist = 640
    outer = [(0.001, 0.0), (4.6, 0.0), (6.9, 1.0), (8.4, 2.6), (8.9, 4.0), (8.75, 4.45), (8.3, 4.5)]
    inner = [(7.9, 4.25), (6.9, 2.6), (5.2, 1.55), (2.6, 1.05), (0.001, 1.0)]
    layers = {}
    for name in ("back", "front", "shade"):
        sc = reset()
        camera(sc, w, h, k, dist, 118, h - 5 * s)
        wood = timber("bowlwood", 19, "x", 0.55, (2.0, -11.0), (0.78, 0.66, 0.56), 0.38, 1.0)
        lathe("bowl", rounded(outer + inner, 0.18), wood, 128)
        if name == "front":
            sc.camera.data.clip_end = dist        # 그릇 가운데보다 앞에 있는 것만 찍힌다
        if name == "shade":
            catcher((-60, -14, -1), (60, 14, -0.01))
        daylight(0.95)
        layers[name] = shoot(sc, f"{tmp}/bowl_{name}.png", 128 if name != "shade" else 64)
    shade = shade_only(layers["shade"], 0.85, 0.24, (40, 10))
    save(LIST, "shelf_bowl.webp", over(layers["back"], shade), 93)
    save(LIST, "shelf_bowl_front.webp", layers["front"], 93)


# ---------------------------------------------------------------- 끈과 이름표

def tag(tmp):
    """병목에 두 번 감아 앞 오른쪽에서 묶은 삼끈과 크래프트지 이름표. 단위: 병 칸 폭 = 100, 원점 = 병목 가운데 (JarTag.kt)."""
    s = 7.0                                   # 칸 폭 1% = 7px → 511×420
    x0, y0, ww, hh = -21.0, -8.0, 73.0, 60.0
    w, h = round(ww * s), round(hh * s)
    layers = []
    for cast in (False, True):
        sc = reset()
        cam = bpy.data.cameras.new("c")
        cam.type, cam.ortho_scale = "ORTHO", ww
        ob = bpy.data.objects.new("c", cam)
        tilt = math.asin(0.12)
        centre = Vector((x0 + ww / 2, 0, -(y0 + hh / 2)))
        ob.location = centre + Vector((0, -math.cos(tilt), math.sin(tilt))) * 300
        ob.rotation_euler = (centre - ob.location).to_track_quat("-Z", "Y").to_euler()
        bpy.context.collection.objects.link(ob)
        sc.camera = ob
        sc.render.resolution_x, sc.render.resolution_y = w, h
        rng = random.Random(9)
        t = Tubes()
        r, rad = 13.6, 0.62
        for turn, z in enumerate((0.75, -0.75)):
            ring = [Vector((math.cos(a) * r, math.sin(a) * r, z + 0.18 * math.sin(a * 2 + turn))) for a in np.linspace(0, 2 * math.pi, 150)]
            strand(t, ring, rad, rng, twist=0.62, hair=4)
        a = math.radians(-68)
        kx, ky = math.cos(a) * (r + 0.6), math.sin(a) * (r + 0.6)
        K = Vector((kx, ky - 0.5, 0))
        V = lambda x, y, z: K + Vector((x, y, z))
        loops = [
            [V(0, -0.4, 0.2), V(-2.4, -1.6, 3.4), V(-6.4, -2.2, 6.6), V(-10.0, -2.0, 6.8), V(-10.8, -1.6, 4.2), V(-8.0, -1.8, 1.6), V(-3.6, -1.7, 0.5), V(0, -0.8, 0)],
            [V(0, -0.4, 0.2), V(2.4, -1.6, 3.2), V(6.6, -2.2, 6.0), V(10.6, -1.8, 6.4), V(12.0, -1.3, 4.0), V(9.0, -1.5, 1.4), V(4.0, -1.6, 0.4), V(0, -0.8, 0)],
            [V(0, -0.7, 0), V(-0.6, -1.7, -3.2), V(-2.2, -2.0, -7.6), V(-3.4, -1.4, -11.6)],
        ]
        hole = Vector((12.6, -r - 6.2, -10.0))
        loops.append([V(0, -0.7, 0), V(2.6, -1.9, -1.2), V(5.6, -4.4, -4.6), hole + Vector((-0.1, -1.0, 1.4)), hole + Vector((0.1, 0.6, -0.2))])
        for q in loops:
            strand(t, resample(q, 0.42), rad * 0.94, rng, twist=0.62, hair=4)
        # 매듭: 가운데를 감싸는 두 바퀴
        for dx in (-0.55, 0.55):
            ring = [V(dx + 0.25 * math.sin(b), -0.6 - 1.15 * math.cos(b), 1.45 * math.sin(b)) for b in np.linspace(0, 2 * math.pi, 40)]
            strand(t, ring, rad * 0.9, rng, twist=0.62, hair=0)
        # 풀린 꼬리 끝
        end = loops[2][-1]
        for _ in range(9):
            d = Vector(((rng.random() - 0.5) * 1.3, -0.3 * rng.random(), -1.2 - rng.random()))
            t.add([end, end + d * 0.6, end + d + Vector((d.x * 0.4, 0, 0))], [0.17, 0.13, 0.05], 5)
        mesh_object("twine", t.v, t.f, jute("twine", (0.50, 0.335, 0.165), (0.255, 0.150, 0.066)))

        # 이름표: 위 두 모서리를 친 종이. 구멍 자리를 원점으로 만들어 기울인다
        W, H, cut = 10.6, 30.0, 5.2
        p = [(-W + cut, 4.2), (W - cut, 4.2), (W, 4.2 - cut * 1.15), (W, 4.2 - H), (-W, 4.2 - H), (-W, 4.2 - cut * 1.15)]
        p = rounded(p + [p[0], p[1]], 0.8, 5)[1:-1]
        n = len(p)
        m, nt, out = material("kraft")
        co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
        fib = add(nt, "ShaderNodeTexNoise", {"Vector": add(nt, "ShaderNodeMapping", {"Vector": co, "Scale": (0.5, 1, 2.4)}).outputs[0], "Scale": 2.6, "Detail": 8.0, "Roughness": 0.72}).outputs[0]
        fleck = add(nt, "ShaderNodeTexNoise", {"Vector": add(nt, "ShaderNodeMapping", {"Vector": co, "Scale": (0.8, 1, 5.0)}).outputs[0], "Scale": 3.4, "Detail": 2.0}).outputs[0]
        fleck = ramp(nt, fleck, [(0.66, (0, 0, 0)), (0.74, (1, 1, 1))])
        col = ramp(nt, fib, [(0.32, (0.445, 0.280, 0.145)), (0.68, (0.585, 0.395, 0.220))])
        col = mix(nt, math_node(nt, "MULTIPLY", fleck, 0.30), col, (0.27, 0.155, 0.075))
        bs = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": col, "Roughness": 0.93, "Specular IOR Level": 0.12,
                                                  "Normal": add(nt, "ShaderNodeBump", {"Strength": 0.28, "Distance": 0.05, "Height": fib}).outputs[0]})
        nt.links.new(bs.outputs[0], out.inputs[0])
        paper = mesh_object("tag", [(x, 0.0, z) for x, z in p] + [(x, 0.34, z) for x, z in p],
                            [tuple(range(n))[::-1], tuple(range(n, 2 * n))] + [(i, (i + 1) % n, n + (i + 1) % n, n + i) for i in range(n)], m, smooth=False)
        bpy.ops.mesh.primitive_cylinder_add(vertices=48, radius=1.25, depth=6, rotation=(math.pi / 2, 0, 0))
        cutter = bpy.context.object
        cutter.hide_render = True
        bo = paper.modifiers.new("h", "BOOLEAN")
        bo.object, bo.operation = cutter, "DIFFERENCE"
        # 구멍 둘레의 종이 보강 고리
        ring = lathe("ring", [(1.35, 0), (1.35, 0.16), (2.35, 0.16), (2.35, 0)], plain("ring", (0.66, 0.50, 0.32), 0.85), 56)
        ring.rotation_euler = (math.pi / 2, 0, 0)
        # 펜으로 쓴 둥글고 부드러운 체크 (2026-12-21 사용자 취향: 굵고 둥글게)
        ink = Tubes()
        line = resample([Vector((-4.9, 0, -13.6)), Vector((-3.4, 0, -15.2)), Vector((-1.5, 0, -17.9)), Vector((-0.9, 0, -18.0)), Vector((1.6, 0, -13.4)), Vector((5.4, 0, -7.6))], 0.25)
        q = len(line) - 1
        ink.add(line, [0.92 * (0.80 + 0.28 * math.sin(math.pi * min(1, i / q * 1.05)) ** 0.5) * (0.86 if i in (0, q) else 1) for i in range(q + 1)], 14)
        im = plain("ink", (0.060, 0.026, 0.012), 0.7)
        pen = mesh_object("ink", [(v.x, v.y * 0.05 - 0.005, v.z) for v in ink.v], ink.f, im)
        caps = []
        low = min(line, key=lambda v: v.z)
        for e, er in ((line[0], 0.80), (line[-1], 0.80), (low, 0.98)):
            bpy.ops.mesh.primitive_uv_sphere_add(radius=er, location=e, segments=24, ring_count=12)
            c = bpy.context.object
            c.scale = (1, 0.05, 1)
            c.data.materials.append(im)
            caps.append(c)
        bpy.context.view_layer.update()
        turn = Matrix.Translation(hole) @ Matrix.Rotation(math.radians(20), 4, "Y").inverted() @ Matrix.Rotation(math.radians(-4), 4, "X")
        for o in [paper, cutter, ring, pen] + caps:
            o.matrix_world = turn @ o.matrix_world
        if cast:
            pl = box("catch", (-200, -14.6, -200), (200, -14.2, 200), plain("c", (0.6, 0.6, 0.6), 1), 0)
            pl.is_shadow_catcher = True
        world(0.86)
        light("AREA", (-120, -170, 170), (0, 0, -10), 98000, 46)
        layers.append(shoot(sc, f"{tmp}/tag_{int(cast)}.png", 160 if not cast else 64))
    save(JAR, "jar_tag.webp", over(layers[0], shade_only(layers[1], 0.38, 0.16, (24, 16))), 93)


# ---------------------------------------------------------------- 걸레받이

def baseboard(tmp):
    """보관함 화면의 바닥(`render_archive_room.py`)에 쓰는 걸레받이 단면. 앱에는 넣지 않고 scripts/main/src 에 둔다. 위 6dp 는 벽에 지는 그늘, 아래 24dp 가 몰딩. 가로는 한결같아 8px 만 남긴다."""
    s = 6
    w, h = 96, 30 * s
    sc = reset()
    camera(sc, w, h, s, 1700, 420, 30 * s, 0)
    m, nt, out = material("paint")
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    n = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 1.2, "Detail": 4.0}).outputs[0]
    b = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": (0.86, 0.845, 0.81, 1), "Roughness": 0.42,
                                            "Normal": add(nt, "ShaderNodeBump", {"Strength": 0.05, "Distance": 0.1, "Height": n}).outputs[0]})
    nt.links.new(b.outputs[0], out.inputs[0])
    prof = [(0, 0), (0, 14.5), (0.7, 15.4), (1.4, 15.6), (1.5, 16.4)]
    prof += [(1.5 + 2.6 * (1 - math.cos(a)), 16.4 + 3.2 * math.sin(a)) for a in np.linspace(0, math.pi / 2, 10)]
    prof += [(4.2, 20.6), (3.4, 21.2), (3.4, 22.4), (4.0, 23.0), (8, 23.0)]
    v = [(x, y, z) for x in (-60, 60) for (y, z) in prof]
    k = len(prof)
    mesh_object("base", v, [(i, k + i, k + i + 1, i + 1) for i in range(k - 1)], m)
    box("wall", (-200, 7.4, -5), (200, 9, 400), plain("wall", (0.93, 0.93, 0.925), 0.95), 0)
    box("floor", (-200, -300, -2), (200, 0, -0.02), plain("floor", (0.42, 0.27, 0.14), 0.5), 0)
    world(0.88)
    light("AREA", (-330, -420, 460), (0, 0, 10), 620000, 160)
    img = shoot(sc, f"{tmp}/base.png", 200).astype(np.float32)
    row = img[:, 20:-20, :3].mean(1)
    # 벽은 흰 벽 그림이 맡으므로 위 6dp 는 벽 색과의 차이만 그늘로 남긴다
    top = 6 * s + 2
    face = row[round(16 * s):round(22 * s)].mean(0)
    row = row.copy()
    row[top:] = np.clip(row[top:] * (np.array([233, 239, 242]) / face), 0, 252)       # 흰 벽보다 조금 따뜻한 흰색 (BGR)
    row[top:] = row[top:] * 0.75 + np.array([233, 239, 242]) * 0.25
    out_img = np.zeros((h, 8, 4), np.float32)
    ref = row[:6].mean()
    dark = np.clip(1 - row[:top].mean(1) / ref, 0, 1)
    out_img[:top, :, 3] = (dark * 255)[:, None]
    out_img[top:, :, :3] = row[top:, None]
    out_img[top:, :, 3] = 255
    save("scripts/main/src", "baseboard.webp", out_img.astype(np.uint8), 101)


ALL = {"wall_shelf": wall_shelf, "diary": diary, "spine": spine, "day_string": day_string, "shelf_bowl": shelf_bowl,
       "tag": tag, "baseboard": baseboard}

if __name__ == "__main__":
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    for one in [a for a in sys.argv[2:] if not a.startswith("--")] or list(ALL):
        name, _, years = one.partition(":")
        YEARS[:] = [int(y) if y != "plain" else None for y in years.split(",") if y]
        ALL[name](folder)
