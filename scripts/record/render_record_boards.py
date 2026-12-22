"""연 기록 화면과 달력의 나무판과 칩·구슬을 3D 로 만들어 실사 렌더링한다 (Blender Cycles, 2026-12-22).

  month_board.webp         달력: 받침 선반이 달린 세로 결 오크 판 (345×445dp + 둘레 그림자). 가운데를 세로로 늘여 쓴다
  record_board.webp        연 보기 판 (360×600dp + 둘레 그림자)
  year_hole.webp           판에 뚫은 홈       year_bead_1..4.webp   홈에 앉은 흰 원목 구슬       year_today_ring.webp   오늘: 박아 넣은 호두나무 고리

재질·도우미는 scripts/main/render_room.py, render_props.py 것을 쓴다. 빛은 다른 화면과 같은 왼쪽 위. 사진·AI 그림은 쓰지 않는다.
사용: python scripts/record/render_record_boards.py <임시폴더> [month_board|board|holes ...] [--quick]   (저장소 루트에서)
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

CALENDAR = "feature/calendar/src/main/res/drawable-nodpi"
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
        slab("board", W, H, 16, 12, 3.6, oak("oak", "z", 31, -0.10), CM)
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
    save(CALENDAR, "month_board.webp", over(layers[0], shade_only(layers[1], 0.60, 0.14, (14 * s, 20))), 90)


def holes(tmp):
    """연 보기 (판 단위 = 화면 폭/350). 홈 반지름 4.2, 구슬 반지름 5.1."""
    s = 5.0
    # 홈: 모따기한 입구 → 벽 → 바닥. 둘레는 알파로 판과 이어 붙인다
    px = round(16 * s)
    sc = reset()
    camera(sc, px, px, s)
    prof = [(12, 0), (5.0, 0), (4.75, -0.06), (4.25, -0.65), (4.2, -1.0), (4.15, -4.2), (3.9, -4.5), (0.01, -4.5)]
    wood = oak("oak", "z", 31, -0.10)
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


ALL = {"month_board": month_board, "board": board, "holes": holes}

if __name__ == "__main__":
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    for one in [a for a in sys.argv[2:] if not a.startswith("--")] or list(ALL):
        ALL[one](folder)
