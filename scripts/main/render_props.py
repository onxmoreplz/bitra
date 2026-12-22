"""메인·상세 화면의 소품을 3D 로 만들어 실사 렌더링한다 (Blender Cycles, 2026-12-22). 재질·도우미는 render_room.py 것을 쓴다.

  wall_shelf.webp       메인 벽 선반 (판자 363×20dp + 둘레 그림자). 왼쪽 위 빛
  detail_shelf.webp     상세 화면 큰 선반 (378×48dp + 그림자)
  detail_ledge.webp     상세 화면 아래 보관 선반 (363×18dp + 그림자)
  shelf_calendar.webp   탁상 달력(달력 화면의 판을 줄인 것)      shelf_calendar_tag.webp   그 위의 작은 나무 조각
  diary_book.webp       리넨 다이어리      jar_coaster.webp  황마 코스터
  jar_tag.webp          삼끈 나비 매듭과 이름표      shelf_mini_jar.webp  코르크 병
  baseboard.webp        걸레받이 단면 (가로로 늘여 쓴다)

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
    add, box, catcher, lathe, light, linen, material, math_node,
    mesh_object, mix, oak, over, plain, ramp, reset, rounded, shoot, world, Tubes)

ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
CORE = "core/designsystem/src/main/res/drawable-nodpi"
LIST = "feature/habit-list/src/main/res/drawable-nodpi"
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


# ---------------------------------------------------------------- 선반

def plank(tmp, name, folder, width, depth, front, side, below, dist, height, slab, scale, shadow, pull=0.0, wall=True):
    """선반 판자 하나. 단위는 dp: 폭 width, 윗면이 보이는 높이 depth, 앞면 front, 둘레 여백 side·below. slab = 판자 실제 깊이(dp)."""
    w, h = round((width + side * 2) * scale), round((depth + front + below) * scale)
    layers = []
    for cast in (False, True):
        sc = reset()
        camera(sc, w, h, scale, dist, height, depth * scale)
        wood = oak("oak", "x", 11, 0.10)
        # 결의 크기: 재질은 cm 기준이라 dp 장면에서는 물체를 줄여 만들고 키운다
        k = CM
        ob = box("plank", (-width / 2 / k, 0, -front / k), (width / 2 / k, slab / k, 0), wood, 0.42)
        ob.modifiers["b"].segments = 5
        ob.scale = (k, k, k)
        if cast:
            catcher((-900, slab, -600), (900, slab + 3, 400))
        world(0.80)
        light("AREA", (-330, -380, 430), (0, 0, -10), 620000, 150)
        layers.append(shoot(sc, f"{tmp}/{name}_{int(cast)}.png", 96 if not cast else 64))
    save(folder, f"{name}.webp", over(layers[0], shade_only(layers[1], shadow, 0.16, (side * scale, 20))), 92)


def wall_shelf(tmp):
    # 앞에서 본 윗면 12dp, 앞면 8dp. 위에 선 병·화분과 같은 눈높이
    plank(tmp, "wall_shelf", CORE, 363, 12, 8, 12, 44, 1650, 440, 46, 3.5, 0.55)


def detail_shelf(tmp):
    # 가까이서 본 선반: 뒤쪽 폭이 앞의 84%. 폭 비 = d/(d+slab), 윗면 높이 = height·slab/(d+slab)
    plank(tmp, "detail_shelf", DETAIL, 378, 36, 12, 12, 40, 525, 225, 100, 3.2, 0.42)


def detail_ledge(tmp):
    plank(tmp, "detail_ledge", DETAIL, 363, 6, 12, 12, 30, 700, 46, 105, 3.2, 0.42)


# ---------------------------------------------------------------- 다이어리

def diary(tmp):
    """리넨 표지, 둥근 책등에 눌러 찍은 2026, 종이 단면, 가죽 끈과 가름끈. 116×45dp."""
    s = 5.0
    w, h = round(116 * s), round(45 * s)
    k = s * CM
    layers = []
    for cast in (False, True):
        sc = reset()
        camera(sc, w, h, k, 640, 172, h - 11.2 * s)
        L, D, T, c = 37.0, 14.5, 7.2, 0.45      # 길이, 깊이, 두께, 표지 두께
        cover = linen("cover", (0.155, 0.070, 0.033), 1.0, 1.0)
        parts = []
        # 표지: 책등(앞) 이 둥글게 이어지는 ㄷ자 단면을 길이로 밀어낸다
        def u(off, back):
            r = T / 2 - off
            hinge = [(4.6, 0), (3.9, 0.02), (3.4, 0.20), (3.0, 0.20), (2.5, 0.02)]      # 책등 옆 접힘 홈
            pts = [(back, T - off)] + [(y, T - off - d) for y, d in hinge]
            pts += [(T / 2 * 0.62 - math.cos(a) * r * 0.62, T / 2 + math.sin(a) * r) for a in np.linspace(math.pi / 2, -math.pi / 2, 21)]
            return pts + [(y, off + d) for y, d in hinge[::-1]] + [(back, off)]
        ring = u(0, D) + u(c, D)[::-1]
        n = len(ring)
        xs = np.linspace(-L / 2, L / 2, 40)
        v = [(x, y, z) for x in xs for (y, z) in ring]
        f = [(i * n + j, i * n + (j + 1) % n, (i + 1) * n + (j + 1) % n, (i + 1) * n + j) for i in range(len(xs) - 1) for j in range(n)]
        f += [tuple(range(n))[::-1], tuple((len(xs) - 1) * n + j for j in range(n))]
        ob = mesh_object("cover", v, f, cover, smooth=False)
        b = ob.modifiers.new("b", "BEVEL")
        b.width, b.segments, b.limit_method, b.angle_limit = 0.10, 3, "ANGLE", 1.1
        parts.append(ob)
        # 종이: 낱장 겹을 얇은 층으로
        m, nt, out = material("pages")
        co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
        mp = add(nt, "ShaderNodeMapping", {"Vector": co, "Scale": (0.05, 0.05, 9.0)}).outputs[0]
        no = add(nt, "ShaderNodeTexNoise", {"Vector": mp, "Scale": 2.2, "Detail": 3.0}).outputs[0]
        bs = add(nt, "ShaderNodeBsdfPrincipled", {
            "Base Color": ramp(nt, no, [(0.35, (0.50, 0.42, 0.30)), (0.55, (0.80, 0.74, 0.62))]), "Roughness": 0.9,
            "Normal": add(nt, "ShaderNodeBump", {"Strength": 0.6, "Distance": 0.05, "Height": no}).outputs[0]})
        nt.links.new(bs.outputs[0], out.inputs[0])
        parts.append(box("pages", (-L / 2 + 0.35, 2.7, c + 0.22), (L / 2 - 0.35, D - 0.4, T - c - 0.22), m, 0.05))
        # 눌러 찍은 옅은 금색 숫자
        cu = bpy.data.curves.new("t", "FONT")
        cu.body, cu.size, cu.extrude, cu.space_character = "2026", 3.0, 0.02, 1.12
        cu.font = bpy.data.fonts.load(os.path.join(ROOT, "core/designsystem/src/main/res/font/maruburi_semibold.ttf"))
        gold, gnt, gout = material("gold")
        gb = add(gnt, "ShaderNodeBsdfPrincipled", {"Base Color": (0.60, 0.43, 0.21, 1), "Roughness": 0.42, "Metallic": 0.55})
        gnt.links.new(gb.outputs[0], gout.inputs[0])
        cu.materials.append(gold)
        t = bpy.data.objects.new("t", cu)
        t.location, t.rotation_euler = (-L / 2 + 3.0, -0.03, T / 2 - 1.05), (math.pi / 2, 0, 0)
        bpy.context.collection.objects.link(t)
        parts.append(t)
        # 둘러 묶은 가죽 끈과 가름끈
        leather = plain("leather", (0.072, 0.024, 0.009), 0.78)
        sx = L / 2 - 8.0
        band = [(sx, y - 0.06 * (1 if y < 2 else 0), z) for (y, z) in [(D * 0.9, T + 0.07), (5.0, T + 0.07), (2.6, T + 0.07)] + [(py - 0.09, pz + (0.07 if pz > T / 2 else -0.0)) for (py, pz) in u(0, D)[6:-6]]]
        vv, ff = [], []
        for (x, y, z) in band:
            vv += [(x - 0.55, y, z), (x + 0.55, y, z)]
        for i in range(len(band) - 1):
            ff.append((2 * i, 2 * i + 1, 2 * i + 3, 2 * i + 2))
        st = mesh_object("strap", vv, ff, leather)
        so = st.modifiers.new("s", "SOLIDIFY")
        so.thickness, so.offset = 0.14, 0
        parts.append(st)
        ribbon = plain("ribbon", (0.36, 0.215, 0.115), 0.6)
        rp = [(L / 2 - 0.5, 4.2, 3.3), (L / 2 + 0.5, 3.9, 3.1), (L / 2 + 0.95, 3.4, 1.9), (L / 2 + 0.9, 2.6, 0.5), (L / 2 + 1.3, 1.2, 0.08), (L / 2 + 1.5, -0.1, 0.07)]
        vv, ff = [], []
        for (x, y, z) in rp:
            vv += [(x, y - 0.34, z), (x, y + 0.34, z)]
        for i in range(len(rp) - 1):
            ff.append((2 * i, 2 * i + 1, 2 * i + 3, 2 * i + 2))
        rb = mesh_object("ribbon", vv, ff, ribbon)
        sd = rb.modifiers.new("sub", "SUBSURF")
        sd.render_levels = 3
        parts.append(rb)
        # 살짝 돌려 오른쪽 종이 단면이 보이게
        turn = Matrix.Translation((-1.2, 1.2, 0)) @ Matrix.Rotation(math.radians(-9), 4, "Z")
        for p in parts:
            p.matrix_world = turn @ p.matrix_basis
        if cast:
            catcher((-60, -1.2, -1), (60, 17, 0))
        daylight()
        layers.append(shoot(sc, f"{tmp}/diary_{int(cast)}.png", 128 if not cast else 64))
    save(LIST, "diary_book.webp", over(layers[0], shade_only(layers[1], 0.75, 0.12, (10, 6))), 93)


# ---------------------------------------------------------------- 탁상 달력

def calendar(tmp):
    """달력 화면의 나무판(받침 선반이 달린 판)을 줄여 세운 탁상 달력. 글자와 조각은 앱이 얹는다 (ShelfCalendar.kt).

    그림은 다이어리와 같은 카메라라 옆에 나란히 서도 눈높이가 같다. 판 앞면은 카메라를 마주 봐 반듯한 네모다.
    """
    s = 5.0
    left, right, top, bottom = 6, 26, 6, 10                     # 둘레 여백 dp
    W, H, foot, deep, back, slab = 42.0, 40.0, 2.2, 13.0, 10.0, 1.8     # cm
    dist, height = 640, 172
    front = W * CM * (dist + back) / dist                       # 받침 폭: 판 앞면이 화면에서 W·CM dp 가 되게
    near = dist / (dist + back)
    lift = lambda z, y: CM * (dist * height / dist - dist * (height - z) / (dist + y))      # 바닥 앞 모서리에서 위로 몇 dp 인가
    tall = lift(foot + H / near, back)
    wdp, hdp = left + front + right, top + tall + bottom
    w, h = round(wdp * s), round(hdp * s)
    layers = []
    for cast in (False, True):
        sc = reset()
        camera(sc, w, h, s * CM, dist, height, h - bottom * s, x=(right - left) / 2 / CM)
        real = W / near
        panel = box("panel", (-real / 2, back, foot - 0.3), (real / 2, back + slab, foot + H / near), oak("panel", "z", 47, -0.10), 0.22)
        ledge = box("ledge", (-real / 2, 0, 0), (real / 2, deep, foot), oak("ledge", "x", 11, -0.10), 0.22)
        for ob in (panel, ledge):
            ob.modifiers["b"].segments = 4
        if cast:
            catcher((-70, -1.2, -1), (90, 17, 0))
            catcher((-70, 17, 0), (90, 18, 90))
        daylight()
        layers.append(shoot(sc, f"{tmp}/calendar_{int(cast)}.png", 128 if not cast else 96))
    # 빛이 왼쪽 위에서 오므로 벽 그림자는 판 오른쪽에만, 받침 앞에는 판자에 닿는 짙은 그늘을 남긴다
    shade = shade_only(layers[1], 0.62, 0.12, (90, 8)).astype(np.float32)
    ys, xs = np.mgrid[0:h, 0:w].astype(np.float32)
    shade[..., 3] *= np.clip((xs - (left + front / 2) * s) / (front / 2 * s), 0, 1) * np.clip((ys - top * s) / (30 * s), 0, 1)
    foot_y = h - bottom * s
    inside = np.clip((xs - (left - 1) * s) / (3 * s), 0, 1) * np.clip(((left + front + 3) * s - xs) / (5 * s), 0, 1)
    contact = np.exp(-np.maximum(ys - foot_y, 0) / (0.9 * s)) * (ys > foot_y - 2 * s) * inside * 165
    shade[..., 3] = np.maximum(shade[..., 3], contact)
    save(LIST, "shelf_calendar.webp", over(layers[0], shade.astype(np.uint8)), 93)
    x = left + (front - W * CM) / 2
    y = top
    print("판 앞면 (dp): x %.1f y %.1f 폭 %.1f 높이 %.1f, 그림 %.1f x %.1f, 바닥 앞 모서리까지 %.1f" % (
        x, y, W * CM, tall - lift(foot, back), wdp, hdp, top + tall), flush=True)
    # 조각: 달력 화면의 조각에서 원판만 잘라 줄인다
    tag_art = cv2.imread(os.path.join(ROOT, "feature/calendar/src/main/res/drawable-nodpi/month_tag_1.webp"), cv2.IMREAD_UNCHANGED)
    k = tag_art.shape[1] / 60
    cx, cy, r = 30 * k, 49.65 * k, 18.8 * k
    disc = tag_art[round(cy - r):round(cy + r), round(cx - r):round(cx + r)].copy()
    ys, xs = np.mgrid[0:disc.shape[0], 0:disc.shape[1]].astype(np.float32)
    away = np.hypot(xs - disc.shape[1] / 2, ys - disc.shape[0] / 2)
    disc[..., 3] = (disc[..., 3] * np.clip(r - away, 0, 1)).astype(np.uint8)
    save(LIST, "shelf_calendar_tag.webp", cv2.resize(disc, (64, 64), interpolation=cv2.INTER_AREA), 93)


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


def coaster(tmp):
    """황마 끈을 돌돌 말아 꿰맨 받침. 57×13.3dp, 윗면 가운데가 위에서 39%."""
    s = 5.6
    w, h = round(57 * s), round(57 * 14 / 60 * s)
    k = s * CM
    layers = []
    for cast in (False, True):
        sc = reset()
        r1, pitch, rad = 9.9, 0.70, 0.36
        dist, height = 640, 118
        # 윗면 가운데(z = 2·rad, y = 0)가 그림 높이의 39% 에 오게
        camera(sc, w, h, k, dist, height, h * 0.39 + 2 * rad * k)
        turns = r1 / pitch
        pts = [Vector((pitch * a / 6.283 * math.cos(a), pitch * a / 6.283 * math.sin(a), rad)) for a in np.arange(0.2, turns * 6.283, 0.075)]
        # 바깥으로 갈수록 각 간격을 좁혀 고르게
        pts = resample(pts[::3], 0.16)
        turn = Matrix.Rotation(1.9, 4, 'Z')          # 끈 끝은 뒤쪽으로
        pts = [turn @ p for p in pts]
        for i in range(14):
            pts[-1 - i] = pts[-1 - i] * (1 - 0.030 * (14 - i) / 14)
        t = Tubes()
        strand(t, pts, rad, random.Random(5), twist=0.50, seg=6, hair=9)
        mesh_object("jute", t.v, t.f, jute("jute", (0.80, 0.64, 0.42), (0.50, 0.355, 0.20)))
        if cast:
            catcher((-60, -14, -1), (60, 14, 0))
        daylight(0.95)
        layers.append(shoot(sc, f"{tmp}/coaster_{int(cast)}.png", 128 if not cast else 64))
    save(LIST, "jar_coaster.webp", over(layers[0], shade_only(layers[1], 0.95, 0.08, (6, 4))), 93)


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
    save(LIST, "jar_tag.webp", over(layers[0], shade_only(layers[1], 0.38, 0.16, (24, 16))), 93)


# ---------------------------------------------------------------- 코르크 병

def mini_jar(tmp):
    """빈 보관 선반의 본보기: 코르크 마개를 닫은 병에 나무·흰 구슬. 31×59dp. 병 밑 그림자까지 담는다."""
    w, h = 195, 370
    pile = room.pile()
    fits = np.hypot(pile[:, 0], pile[:, 1]) + 1.33 < room.jar_radius(pile[:, 2] + 0.8) - 0.3
    room.PILE = pile[fits & (pile[:, 2] < room.JAR_H * 0.70)]
    room.FRONT = -11.0
    layers = []
    for cast in (False, True):
        sc = reset()
        k = (h - 22) / (room.JAR_H + 2.6)
        camera(sc, w, h, k, 640, 84, h - 13 - 0.258 * room.JAR_H * k * 84 / 640)
        room.jar("mixed", 0, 0)
        for ob in list(bpy.data.objects):
            if ob.name.startswith(("twine", "tag")):
                bpy.data.objects.remove(ob)
        sc.cycles.film_transparent_glass = True
        if cast:
            catcher((-60, -20, -1), (60, 14, 0))
        daylight(1.05, 1.1)
        layers.append(shoot(sc, f"{tmp}/mini_{int(cast)}.png", 256 if not cast else 64))
    jar = layers[0].astype(np.float32)
    jar[..., :3] *= (0.955, 0.965, 0.99)          # 유리의 초록 기운을 덜어 다른 병과 맞춘다
    shade = shade_only(layers[1], 0.9, 0.08, (20, 5))
    ground = np.clip((np.arange(h) - (h - 36)) / 14, 0, 1)      # 유리 너머로 비친 그늘은 빼고 바닥 그림자만
    shade[..., 3] = (shade[..., 3] * ground[:, None]).astype(np.uint8)
    save(DETAIL, "shelf_mini_jar.webp", over(jar.astype(np.uint8), shade), 93)


def baseboard(tmp):
    """걸레받이 단면: 위 6dp 는 벽에 지는 그늘, 아래 24dp 가 몰딩. 가로는 한결같아 8px 만 남긴다."""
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
    save(LIST, "baseboard.webp", out_img.astype(np.uint8), 101)


ALL = {"wall_shelf": wall_shelf, "detail_shelf": detail_shelf, "detail_ledge": detail_ledge, "diary": diary, "calendar": calendar, "coaster": coaster,
       "tag": tag, "mini_jar": mini_jar, "baseboard": baseboard}

if __name__ == "__main__":
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    for one in [a for a in sys.argv[2:] if not a.startswith("--")] or list(ALL):
        ALL[one](folder)
