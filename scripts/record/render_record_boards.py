"""월·연 기록 화면의 나무판과 칩·구슬을 3D 로 만들어 실사 렌더링한다 (Blender Cycles, 2026-12-22).

  month_board.webp         월 보기: 받침 선반이 달린 세로 결 오크 판 (345×445dp + 둘레 그림자). 가운데를 세로로 늘여 쓴다
  month_tag_1..3.webp      월 보기, 담은 날: 나무 못에 가죽끈으로 건 흰 나무 조각      month_peg.webp   빈 나무 못 (그림자 포함)
  month_tag_shadow.webp    조각과 못의 그림자. 고른 날은 이것 대신 후광을 깐다
  month_halo.webp          월 보기, 고른 날: 조각 뒤에서 번지는 따뜻한 빛
  record_board.webp        연 보기 판 (360×600dp + 둘레 그림자)          year_recess.webp      연 보기, 고른 날의 얕게 파인 자리
  year_hole.webp           판에 뚫은 홈       year_bead_1..4.webp   홈에 앉은 흰 원목 구슬       year_today_ring.webp   오늘: 박아 넣은 호두나무 고리

재질·도우미는 scripts/main/render_room.py, render_props.py 것을 쓴다. 빛은 다른 화면과 같은 왼쪽 위. 사진·AI 그림은 쓰지 않는다.
사용: python scripts/record/render_record_boards.py <임시폴더> [month_board|tags|halo|board|holes|recess ...] [--quick]   (저장소 루트에서)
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
sys.path.insert(0, os.path.join(HERE, "..", "main"))
from render_props import CM, DETAIL, camera as level_camera, resample, save, shade_only  # noqa: E402
from render_room import (  # noqa: E402
    add, box, catcher, lathe, light, material, math_node, mesh_object, mix, oak, over, plain, ramp, reset, rounded, shoot, world, Tubes)

TILT = math.radians(6)       # 살짝 아래에서 본다: 판·칩의 아래 옆면(두께)이 얇게 보인다


def camera(sc, w, h, scale, centre=(0, 0)):
    """벽을 마주 보는 평행 카메라. 단위 1 = scale px, 그림 가운데가 (x, z) = centre."""
    cam = bpy.data.cameras.new("c")
    cam.type, cam.ortho_scale, cam.clip_end = "ORTHO", max(w, h) / scale, 5000
    ob = bpy.data.objects.new("c", cam)
    target = Vector((centre[0], 0, centre[1]))
    ob.location = target + Vector((0, -math.cos(TILT), -math.sin(TILT))) * 1500
    ob.rotation_euler = (target - ob.location).to_track_quat("-Z", "Y").to_euler()
    bpy.context.collection.objects.link(ob)
    sc.camera = ob
    sc.render.resolution_x, sc.render.resolution_y = w, h


def lamp(size, ambient=0.78, power=1.0, soft=0.75):
    """왼쪽 위 창. size 는 물체 크기 (거리·세기·부드러움이 비례)."""
    world(ambient)
    d = size * 3.0
    light("AREA", (-d * 0.62, -d * 0.62, d * 0.66), (0, 0, 0), 9.2 * power * d * d, d * soft)


def slab(name, w, h, depth, radius, bevel, mat, k=1.0):
    """앞면이 y=0 인 둥근 모서리 판. 단위 / k 로 만들어 k 배 키운다 (나뭇결 크기를 맞추려고)."""
    p = []
    for cx, cz, a0 in ((w / 2 - radius, h / 2 - radius, 0), (-w / 2 + radius, h / 2 - radius, 90), (-w / 2 + radius, -h / 2 + radius, 180), (w / 2 - radius, -h / 2 + radius, 270)):
        p += [(cx + math.cos(math.radians(a0 + t)) * radius, cz + math.sin(math.radians(a0 + t)) * radius) for t in np.linspace(0, 90, 13)]
    n = len(p)
    v = [(x / k, 0, z / k) for x, z in p] + [(x / k, depth / k, z / k) for x, z in p]
    f = [tuple(range(n)), tuple(range(n, 2 * n))[::-1]] + [(i, n + i, n + (i + 1) % n, (i + 1) % n) for i in range(n)]
    ob = mesh_object(name, v, f, mat, smooth=False)
    b = ob.modifiers.new("b", "BEVEL")
    b.width, b.segments, b.limit_method, b.angle_limit = bevel / k, 5, "ANGLE", 0.9
    ob.scale = (k, k, k)
    return ob


def board(tmp):
    s = 2.3
    W, H, side, top, below = 360, 600, 20, 14, 40
    w, h = round((W + side * 2) * s), round((H + top + below) * s)
    layers = []
    for cast in (False, True):
        sc = reset()
        camera(sc, w, h, s, (0, -(below - top) / 2))
        slab("board", W, H, 16, 12, 3.6, oak("oak", "z", 31, 0.10), CM)
        if cast:
            catcher((-900, 16, -900), (900, 18, 900))
        world(0.80)
        light("AREA", (-620, -760, 900), (0, 0, 0), 5.6e6, 420)
        layers.append(shoot(sc, f"{tmp}/board_{int(cast)}.png", 96 if not cast else 64))
    save(DETAIL, "record_board.webp", over(layers[0], shade_only(layers[1], 0.62, 0.14, (side * s * 0.9, 24))), 90)


def turned(name, light_, dark, scale, seed, rough):
    """선반에서 깎은 나무: 한 방향의 결 + 가는 물관."""
    m, nt, out = material(name)
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    mp = add(nt, "ShaderNodeMapping", {"Vector": co, "Location": (seed * 7.3, seed * 3.1, seed * 5.7), "Rotation": (0, 0.10 * (seed % 3 - 1), 0), "Scale": (0.10 * scale, scale, scale)}).outputs[0]
    wave = add(nt, "ShaderNodeTexNoise", {"Vector": mp, "Scale": 0.55, "Detail": 5.0, "Roughness": 0.62, "Distortion": 0.9}).outputs[0]
    pores = add(nt, "ShaderNodeTexNoise", {"Vector": add(nt, "ShaderNodeMapping", {"Vector": co, "Location": (seed, 0, seed * 2), "Scale": (0.35, 3.2, 3.2)}).outputs[0], "Scale": 1.0, "Detail": 3.0}).outputs[0]
    pores = ramp(nt, pores, [(0.60, (0, 0, 0)), (0.72, (1, 1, 1))])
    col = ramp(nt, wave, [(0.30, dark), (0.52, tuple((a + b) / 2 for a, b in zip(light_, dark))), (0.72, light_)])
    col = mix(nt, math_node(nt, "MULTIPLY", pores, 0.38), col, tuple(c * 0.45 for c in dark))
    height = math_node(nt, "MULTIPLY", pores, -0.25)
    b = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": col, "Roughness": rough, "Specular IOR Level": 0.24,
                                            "Normal": add(nt, "ShaderNodeBump", {"Strength": 0.45, "Distance": 0.35, "Height": height}).outputs[0]})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


def disc(name, radius, thick, edge, mat, z=0.0):
    """앞면이 -y 를 보는 원판. 가장자리를 둥글린다. 뒷면이 y = 0."""
    prof = [(0.01, 0.0), (radius, 0.0), (radius, thick)] + [(0.01, thick)]
    ob = lathe(name, rounded(prof, edge, 6), mat, 128)
    ob.rotation_euler = (math.pi / 2, 0, 0)
    return ob


def month_board(tmp):
    """받침 선반이 달린 판. 눈높이가 판 가운데쯤이라 판은 반듯한 네모로, 선반 윗면은 앞으로 벌어져 보인다."""
    s = 2.3
    W, H, LEDGE_TOP, FRONT, side, top, below = 345, 400, 30, 15, 40, 10, 40
    dist, deep = 733, 100                       # 판이 선반 앞면보다 100 뒤: 733/833 = 0.88 배로 보인다
    real = W * (dist + deep) / dist
    w, h = round((W + side * 2) * s), round((top + H + LEDGE_TOP + FRONT + below) * s)
    layers = []
    for cast in (False, True):
        sc = reset()
        level_camera(sc, w, h, s, dist, LEDGE_TOP * (dist + deep) / deep, (top + H + LEDGE_TOP) * s)
        k = CM
        for name, lo, hi, axis, seed in (("panel", (-real / 2, deep, -FRONT), (real / 2, deep + 16, H * (dist + deep) / dist), "z", 47),
                                         ("ledge", (-real / 2, 0, -FRONT), (real / 2, deep, 0), "x", 11)):
            ob = box(name, tuple(v / k for v in lo), tuple(v / k for v in hi), oak(name, axis, seed, -0.10), 0.42)
            ob.modifiers["b"].segments = 5
            ob.scale = (k, k, k)
        if cast:
            catcher((-900, deep + 16, -900), (900, deep + 18, 1200))
        world(0.78)
        light("AREA", (-560, -620, 980), (0, deep, 170), 5.4e6, 380)
        layers.append(shoot(sc, f"{tmp}/month_board_{int(cast)}.png", 96 if not cast else 64))
    save(DETAIL, "month_board.webp", over(layers[0], shade_only(layers[1], 0.60, 0.14, (14 * s, 20))), 90)


# 월 보기 한 칸 (칸 폭 = 46): 못은 위에서 15, 조각 가운데는 43.5. 그림은 60×78 이고 칸 가운데에 맞춘다
TAG_W, TAG_H, TAG_R, DROP, TAG_LOW = 60, 78, 18.4, 28.5, 10.5


def tags(tmp):
    s = 3.6
    w, h = round(TAG_W * s), round(TAG_H * s)
    lift, turn = math.radians(13), math.radians(9)      # 살짝 위·오른쪽에서 본다: 못의 길이가 보인다
    view = Vector((math.sin(turn) * math.cos(lift), -math.cos(turn) * math.cos(lift), math.sin(lift)))
    for name in ("month_peg", "month_tag_1", "month_tag_2", "month_tag_3"):
        i = 0 if name == "month_peg" else int(name[-1])
        layers = []
        for cast in (False, True):
            sc = reset()
            cam = bpy.data.cameras.new("c")
            cam.type, cam.ortho_scale, cam.clip_end = "ORTHO", TAG_H, 3000
            ob = bpy.data.objects.new("c", cam)
            up = (Vector((0, 0, 1)) - view * view.z).normalized()
            target = Vector((0, -8.6, -DROP)) + up * TAG_LOW
            ob.location = target + view * 600
            ob.rotation_euler = (-view).to_track_quat("-Z", "Y").to_euler()
            bpy.context.collection.objects.link(ob)
            sc.camera = ob
            sc.render.resolution_x, sc.render.resolution_y = w, h
            peg = lathe("peg", rounded([(0.01, 0), (2.5, 0), (2.75, 12.5), (0.01, 12.5)], 0.8, 6), turned("peg", (0.42, 0.245, 0.120), (0.235, 0.120, 0.052), 1.1, 5, 0.6), 48)
            peg.rotation_euler = (math.pi / 2 - math.radians(5), 0, 0)
            if i:
                hang(i)
            if cast:
                catcher((-300, 0, -300), (300, 2, 300))
            world(0.80)
            light("AREA", (-95, -115, 110), (0, 0, -20), 92000, 42)
            layers.append(shoot(sc, f"{tmp}/{name}_{int(cast)}.png", 200 if not cast else 96))
        shade = shade_only(layers[1], 0.80, 0.10, (16, 16))
        save(DETAIL, f"{name}.webp", layers[0] if i else over(layers[0], shade), 93)
        if i == 1:
            save(DETAIL, "month_tag_shadow.webp", shade, 90)


def hang(i):
    """못에 걸린 조각 하나: 구멍 뚫린 흰 나무 원판, 구멍을 지나 못을 감고 위에서 묶은 가죽끈."""
    g = random.Random(i + 40)
    front = -10.0
    d = disc("tag", TAG_R, 4.4, 0.9, turned("tag", (0.97, 0.905, 0.80), (0.89, 0.795, 0.655), 0.22, i + 30, 0.6))
    bpy.ops.mesh.primitive_cylinder_add(vertices=40, radius=1.75, depth=30, location=(0, TAG_R - 4.4, 0))
    cutter = bpy.context.object
    cutter.hide_render = True
    m = d.modifiers.new("hole", "BOOLEAN")
    m.object, m.operation = cutter, "DIFFERENCE"
    # 위쪽이 조금 앞으로 기울어 아래 두께가 보인다
    place = Matrix.Translation((0, front + 4.4, -DROP)) @ Matrix.Rotation(math.radians(g.uniform(-3, 3)), 4, "Y") @ Matrix.Rotation(math.pi / 2 - math.radians(28), 4, "X")
    d.matrix_world = place
    cutter.matrix_world = place @ Matrix.Translation((0, TAG_R - 4.4, 0))
    hole = place @ Vector((0, TAG_R - 4.4, 4.4))
    inside = place @ Vector((0, TAG_R - 4.4, 1.0))
    t = Tubes()
    y = -7.6
    knot = Vector((0.5, y - 0.4, 4.0))
    for side in (-1, 1):
        line = [inside, hole + Vector((side * 0.35, -0.5, 0.4)), Vector((side * 1.9, y - 0.8, -7.2)), Vector((side * 3.4, y, -0.6)), Vector((side * 2.6, y, 2.6)), knot]
        line = resample(line, 0.35)
        t.add(line, [0.60] * len(line), 10)
    for dx in (-0.45, 0.45):
        ring = [knot + Vector((dx + 0.25 * math.sin(b), -1.05 * math.cos(b), 1.25 * math.sin(b))) for b in np.linspace(0, 2 * math.pi, 30)]
        t.add(ring, [0.58] * len(ring), 10)
    for end in ((4.6 + g.uniform(-0.6, 0.6), -1.6, 5.6), (6.4 + g.uniform(-0.6, 0.6), -1.0, 3.6 + g.uniform(-0.5, 0.8))):
        e = Vector(end)
        line = resample([knot, knot + e * 0.45 + Vector((-0.2, -0.4, 0.5)), knot + e], 0.35)
        t.add(line, [0.60] * (len(line) - 1) + [0.52], 10)
    mat, nt, out = material("leather")
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    n = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 1.3, "Detail": 5.0}).outputs[0]
    b = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": ramp(nt, n, [(0.3, (0.155, 0.058, 0.026)), (0.7, (0.285, 0.120, 0.058))]), "Roughness": 0.62, "Specular IOR Level": 0.3,
                                            "Normal": add(nt, "ShaderNodeBump", {"Strength": 0.35, "Distance": 0.1, "Height": n}).outputs[0]})
    nt.links.new(b.outputs[0], out.inputs[0])
    mesh_object("cord", t.v, t.f, mat)


def halo(tmp):
    """고른 날의 빛: 조각 뒤에 숨은 등이 판을 비추듯, 조각 가장자리에서 가장 밝고 빠르게 옅어진다. 96×96 가운데가 조각 가운데."""
    s, size = 2.5, 96
    n = round(size * s)
    ys, xs = np.mgrid[0:n, 0:n].astype(np.float32)
    away = np.maximum(np.hypot(xs - (n - 1) / 2, ys - (n - 1) / 2) / s - (TAG_R - 1), 0)
    glow = 0.62 * np.exp(-(away / 4.6) ** 1.2) + 0.36 * np.exp(-(away / 12.0) ** 1.6)
    glow *= np.clip((size / 2 - TAG_R + 1 - away) / 8, 0, 1)
    inner = np.hypot(xs - (n - 1) / 2, ys - (n - 1) / 2) / s
    glow *= np.clip((inner - 16.0) / 1.2, 0, 1)          # 조각 안쪽은 비운다: 끈 구멍으로 빛이 새지 않게
    warm = np.clip(away / 16, 0, 1)[..., None]
    colour = np.array([222, 246, 255]) * (1 - warm) + np.array([150, 208, 255]) * warm      # BGR: 크림 → 호박빛
    rng = np.random.default_rng(3)
    alpha = np.clip(glow * 255 + rng.uniform(-0.5, 0.5, glow.shape), 0, 255)                # 옅은 단계가 띠로 보이지 않게
    save(DETAIL, "month_halo.webp", np.dstack([colour, alpha]).astype(np.uint8), 96)


def holes(tmp):
    """연 보기 (판 단위 = 화면 폭/350). 홈 반지름 4.2, 구슬 반지름 5.1."""
    s = 5.0
    # 홈: 모따기한 입구 → 벽 → 바닥. 둘레는 알파로 판과 이어 붙인다
    px = round(16 * s)
    sc = reset()
    camera(sc, px, px, s)
    prof = [(12, 0), (5.0, 0), (4.75, -0.06), (4.25, -0.65), (4.2, -1.0), (4.15, -4.2), (3.9, -4.5), (0.01, -4.5)]
    wood = oak("oak", "z", 31, 0.10)
    ob = lathe("hole", [(r / CM, z / CM) for r, z in prof], wood, 128)
    ob.scale = (CM, CM, CM)
    ob.rotation_euler = (math.pi / 2, 0, 0)
    lamp(12, 0.80, 0.95, 0.42)
    img = shoot(sc, f"{tmp}/hole.png", 256)
    ys, xs = np.mgrid[0:px, 0:px].astype(np.float32)
    r = np.hypot(xs - (px - 1) / 2, ys - (px - 1) / 2) / s
    img[..., 3] = (np.clip((5.25 - r) / 0.55, 0, 1) * 255).astype(np.uint8)
    save(DETAIL, "year_hole.webp", img, 94)

    # 구슬: 홈 입구에 걸터앉아 반 넘게 올라와 있다
    size = 26
    px = round(size * s)
    for i in range(4):
        layers = []
        for cast in (False, True):
            sc = reset()
            camera(sc, px, px, s)
            bpy.ops.mesh.primitive_uv_sphere_add(segments=64, ring_count=40, radius=1.0)
            b = bpy.context.object
            b.data.polygons.foreach_set("use_smooth", np.ones(len(b.data.polygons), bool))
            b.scale = (5.1,) * 3
            b.location = (0, -2.9, 0)
            g = random.Random(i + 3)
            b.rotation_euler = (g.random() * 6, g.random() * 6, g.random() * 6)
            b.data.materials.append(turned("white", (0.93, 0.815, 0.665), (0.74, 0.565, 0.385), 5.0, i + 21, 0.38))
            if cast:
                catcher((-90, 0, -90), (90, 2, 90))
            # 옆에서 드는 빛: 구슬이 둥글게 보이도록 오른쪽 아래가 그늘진다
            world(0.30)
            light("AREA", (-27, -17, 30), (0, 0, 0), 26000, 13)
            light("AREA", (16, -30, -16), (0, 0, 0), 1500, 22)
            layers.append(shoot(sc, f"{tmp}/bead{i}_{int(cast)}.png", 200 if not cast else 96))
        save(DETAIL, f"year_bead_{i + 1}.webp", over(layers[0], shade_only(layers[1], 0.60, 0.10, (34, 34))), 92)

    # 오늘: 홈 둘레에 박아 넣은 호두나무 고리
    px = round(18 * s)
    sc = reset()
    camera(sc, px, px, s)
    ob = lathe("ring", rounded([(6.1, 0), (6.1, 0.55), (7.3, 0.55), (7.3, 0)], 0.25, 4), plain("w", (0.085, 0.036, 0.018), 0.4), 128)
    ob.rotation_euler = (math.pi / 2, 0, 0)
    lamp(12, 0.80, 1.0, 0.42)
    save(DETAIL, "year_today_ring.webp", shoot(sc, f"{tmp}/ring.png", 160), 93)


def recess(tmp):
    """고른 날: 판을 얕게 깎아 낸 자리. 바닥은 조금 어둡고, 왼쪽 위 안쪽에 그늘, 오른쪽 아래 턱에 빛."""
    for name, w, h, radius, s, deep in (("year_recess", 24, 21, 6, 5.0, 1.1),):
        pad = 1.5
        W, H = round((w + pad * 2) * s), round((h + pad * 2) * s)
        mask = np.zeros((H * 4, W * 4), np.uint8)
        a, b, r = int(pad * s * 4), int(radius * s * 4), 0
        x0, y0, x1, y1 = a, a, W * 4 - a, H * 4 - a
        cv2.rectangle(mask, (x0 + b, y0), (x1 - b, y1), 255, -1)
        cv2.rectangle(mask, (x0, y0 + b), (x1, y1 - b), 255, -1)
        for cx, cy in ((x0 + b, y0 + b), (x1 - b, y0 + b), (x0 + b, y1 - b), (x1 - b, y1 - b)):
            cv2.circle(mask, (cx, cy), b, 255, -1)
        inside = cv2.resize(mask, (W, H), interpolation=cv2.INTER_AREA).astype(np.float32) / 255

        def moved(dx, dy, blur):
            m = cv2.warpAffine(inside, np.float32([[1, 0, dx * s], [0, 1, dy * s]]), (W, H))
            return cv2.GaussianBlur(m, (0, 0), blur * s)
        shade = inside * (1 - moved(deep * 0.5, deep * 0.7, deep * 0.55))
        rim = inside * np.clip(1 - moved(0.22 * deep, 0.3 * deep, 0.10 * deep), 0, 1)
        lip = np.clip(moved(0.18 * deep, 0.26 * deep, 0.10 * deep) - inside, 0, 1)
        dark = np.clip(inside * 0.115 + shade * 0.42 + rim * 0.20, 0, 1)
        out = np.zeros((H, W, 4), np.float32)
        alpha = dark + lip * 0.60
        colour = np.dstack([np.full((H, W), c, np.float32) for c in (18, 38, 66)])
        colour = (colour * dark[..., None] + np.array([225, 243, 255]) * (lip * 0.60)[..., None]) / np.maximum(alpha, 1e-3)[..., None]
        out[..., :3], out[..., 3] = colour, alpha * 255
        save(DETAIL, f"{name}.webp", np.clip(out, 0, 255).astype(np.uint8), 94)


ALL = {"month_board": month_board, "tags": tags, "halo": halo, "board": board, "holes": holes, "recess": recess}

if __name__ == "__main__":
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    for one in [a for a in sys.argv[2:] if not a.startswith("--")] or list(ALL):
        ALL[one](folder)
