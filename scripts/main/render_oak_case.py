"""보관함의 밝은 오크 가구를 3D 로 렌더링한다 (Blender Cycles, 2027-01-02 사용자 시안, 호두나무 벽장과 긴 책 선반을 바꿈).

해는 왼쪽 앞 위 하나다.

  archive_case_top.webp      완성한 병을 두는 액자 모양 장의 위 판
  archive_case_bay_1~3.webp  한 층 (열린 칸과 그 밑판). 1 은 맨 위층이라 벽 그림자가 그 안에서 시작하고, 아래로는 2·3 을 번갈아 쓴다
  archive_case_foot.webp     아래 귀의 맞춤(45도)과 벽에 진 그림자. 마지막 층의 밑판 위에 겹친다
  archive_shelf.webp         다이어리를 세우는 짧은 선반. 앱은 가운데만 늘여 길이를 맞춘다
  archive_brass.webp         선반 끝의 놋 막대와 놋 토막
  archive_floor.webp         오크 걸레받이와 마루

치수는 dp 이고 앱의 JarCabinet.kt·BookShelf.kt 와 같아야 한다.
사용: python3 scripts/main/render_oak_case.py <임시폴더> [top bay1 bay2 bay3 foot shelf brass floor] [--quick]   (저장소 루트에서)
"""
import math
import os
import sys
from functools import partial

import cv2
import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import render_archive_room as room  # noqa: E402
from render_archive import faded  # noqa: E402
from render_archive_room import QUICK, U, calmer, out, twice, wall_at  # noqa: E402
from render_props import LIST, ROOT, save, timber, unseen  # noqa: E402
from render_room import box, catcher, mesh_object, plain  # noqa: E402

import bpy  # noqa: E402

OAK = (0.93, 0.85, 0.765)                  # 장의 틀
BACK = (0.80, 0.69, 0.585)                 # 칸 안의 세로 무늬목은 한 단계 짙다
CALM = 0.80                             # 나무의 붉은 기를 덜어 시안의 밝고 가라앉은 오크로

# ---------------------------------------------------------------- 병을 두는 장

WIDE, POST = 368, 11                    # 장의 폭, 옆판과 위 판의 두께
SIDE_L, SIDE_R, ABOVE = 14, 30, 10      # 그림에 담는 둘레
BAY, SHELF, BAYS = 100, 15, 3           # 칸의 높이, 밑판의 두께, 서로 다른 층의 수
BELOW = 60                              # 밑으로 담는 벽
DEEP, CASE_DIST = 6.0, 140
BAY_EYE = 24                            # 밑판에서 카메라까지의 높이 (단위). 밑판의 윗면이 보인다


def z_of(dp):
    return -dp / U


def sill(b):
    """[b] 번째 층 밑판의 윗면 (위 판의 위 끝이 0)."""
    return POST + BAY + b * (SHELF + BAY)


def corner(name, points, mat):
    """액자처럼 45도로 맞춘 귀: 옆판의 결을 가진 세모를 가로 판 앞에 덧댄다. points 는 (x, z)."""
    v = [(x, -0.135, z) for x, z in points] + [(x, 0.05, z) for x, z in points]
    mesh_object(name, v, [(0, 2, 1), (3, 4, 5), (0, 1, 4, 3), (1, 2, 5, 4), (2, 0, 3, 5)], mat, smooth=False)


def case():
    layers = BAYS + 2
    a, w = (WIDE / 2 - POST) / U, WIDE / 2 / U
    end = sill(layers - 1) + SHELF
    along = [timber(f"along{k}", 31 + k, ring=0.30, core=(13.0 + 4 * k, -24.0 - 6 * k), dye=OAK, contrast=0.8)
             for k in range(4)]
    upright = timber("upright", 42, axis="z", ring=0.30, core=(-12.0, -22.0), dye=OAK, contrast=0.8)
    # 뒤판은 곧은결 무늬목 여섯 장
    for k in range(6):
        veneer = timber(f"veneer{k}", 63 + k, axis="z", ring=0.24, core=(-30.0 - 5 * k, 2.0 + k), dye=BACK, contrast=1.25)
        x = -a + 2 * a * k / 6
        box("back", (x, DEEP - 0.3, z_of(end)), (x + 2 * a / 6, DEEP, 0), veneer, 0.01)
    for s in (-1, 1):
        x = sorted((s * a, s * w))
        box("side", (x[0], -0.12, z_of(end - 0.3)), (x[1], DEEP, z_of(0.3)), upright, 0.06)
    box("lid", (-w, -0.125, z_of(POST)), (w, DEEP - 0.1, 0), along[1], 0.06)
    for b in range(layers):
        x = w if b == layers - 1 else a + 0.02
        box("shelf", (-x, -0.118, z_of(sill(b) + SHELF)), (x, DEEP - 0.2, z_of(sill(b))), along[b % 4], 0.07)
        light_strip(a, sill(b) - BAY)
    for s in (-1, 1):
        corner("mitre", [(s * w, z_of(0.4)), (s * w, z_of(POST)), (s * a, z_of(POST))], upright)
        corner("mitre", [(s * w, z_of(end - 0.4)), (s * a, z_of(sill(layers - 1))), (s * w, z_of(sill(layers - 1)))], upright)


def light_strip(a, ceiling):
    """칸의 앞 윗선 뒤에 숨은 긴 등: 뒤판 위쪽과 병의 어깨를 은은하게 비춘다."""
    data = bpy.data.lights.new("strip", "AREA")
    data.shape, data.size, data.size_y = "RECTANGLE", 2 * a - 1.2, 0.3
    data.energy, data.color = 2600, (1, 0.85, 0.64)
    ob = bpy.data.objects.new("strip", data)
    ob.location, ob.rotation_euler = (0, 1.7, z_of(ceiling + 3)), (math.radians(40), 0, 0)
    ob.visible_camera = False
    bpy.context.collection.objects.link(ob)


def part(tmp, name, first, height, eye, above=0, samples=140, shade=0.17):
    """장에서 위 끝 아래 [first] dp 부터 [height] dp 만 찍는다."""
    room.DIST = CASE_DIST
    scale = 1.4 if QUICK else 3
    frame = (WIDE / 2 + SIDE_L, WIDE / 2 + SIDE_R, above, height)

    def moved():
        case()
        for ob in bpy.data.objects:
            if ob.type in ("MESH", "LIGHT"):
                ob.location.z += first / U
    return calmer(twice(tmp, name, frame, eye, scale, moved, wall_at(DEEP), shade, samples), CALM), scale


def top(tmp):
    img, s = part(tmp, "case_top", 0, POST, -(POST + BAY) / U + BAY_EYE, above=ABOVE)
    save(out(tmp), "archive_case_top.webp", faded(img, left=round(8 * s), right=round(18 * s), top=round(6 * s)), 90)


def bay(tmp, b):
    img, s = part(tmp, f"case_bay_{b}", sill(b) - BAY, BAY + SHELF, -BAY / U + BAY_EYE)
    save(out(tmp), f"archive_case_bay_{b + 1}.webp", faded(img, left=round(8 * s), right=round(18 * s)), 88)


def foot(tmp):
    """위 [SHELF] 는 밑판 위에 겹치는 자리라 앱은 양 끝의 귀만 쓴다."""
    img, s = part(tmp, "case_foot", sill(BAYS + 1), SHELF + BELOW, BAY_EYE)
    save(out(tmp), "archive_case_foot.webp", faded(img, left=round(8 * s), right=round(18 * s), bottom=round(20 * s)), 90)


# ---------------------------------------------------------------- 다이어리 선반

PLANK, THICK, PLANK_DEEP = 200, 15, 9.0  # 선반 그림의 길이와 두께(dp), 깊이(단위)
SHELF_FRAME = (214, 40, 30, 80)         # 선반 오른쪽 끝에서 왼쪽, 오른쪽, 앞 윗모서리 위, 아래
SHELF_EYE = 22


def shelf(tmp):
    room.DIST = 230
    scale = 2 if QUICK else 3

    def build():
        box("plank", (-PLANK / U, 0, -THICK / U), (0, PLANK_DEEP, 0),
            timber("oak", 27, ring=0.34, core=(8.0, -19.0), dye=OAK, contrast=0.8), 0.07)
    img = calmer(twice(tmp, "shelf", SHELF_FRAME, SHELF_EYE, scale, build, wall_at(PLANK_DEEP), 0.17), CALM)
    save(out(tmp), "archive_shelf.webp", faded(img, right=round(14 * scale), bottom=round(20 * scale), top=round(8 * scale)), 92)


BRASS_FRAME = (44, 30, 26, 12)          # 두 놋 토막 사이에서 왼쪽, 오른쪽, 위, 아래


def brass(tmp):
    """누운 가는 놋 막대와 낮은 놋 토막."""
    room.DIST = 230
    scale = 2 if QUICK else 4

    def build():
        from render_room import material
        from render_props import add
        m, nt, mat_out = material("brass")
        b = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": (0.72, 0.52, 0.24, 1), "Metallic": 1.0, "Roughness": 0.32})
        nt.links.new(b.outputs[0], mat_out.inputs[0])
        bpy.ops.mesh.primitive_cylinder_add(radius=0.16, depth=3.6, location=(-2.6, 2.0, 0.16), rotation=(0, math.pi / 2, math.radians(12)), vertices=32)
        rod = bpy.context.object
        bpy.ops.mesh.primitive_cylinder_add(radius=1.05, depth=1.15, location=(1.5, 2.4, 0.575), vertices=64)
        block = bpy.context.object
        for ob in (rod, block):
            ob.data.materials.append(m)
            mod = ob.modifiers.new("b", "BEVEL")
            mod.width, mod.segments, mod.limit_method, mod.angle_limit = 0.09, 4, "ANGLE", 0.7

    def behind(cast):
        if cast:
            catcher((-30, -3, -1), (30, PLANK_DEEP, 0))
        else:
            unseen(box("top", (-30, -3, -1), (30, PLANK_DEEP, 0), plain("top", (0.62, 0.48, 0.32), 1), 0))
    img = twice(tmp, "brass", BRASS_FRAME, SHELF_EYE, scale, build, behind, 0.45, 140, 0.9)
    save(out(tmp), "archive_brass.webp", faded(img, right=round(8 * scale), bottom=round(4 * scale)), 92)


# ---------------------------------------------------------------- 걸레받이와 마루

FLOOR_WIDE, SKIRT, SHADOW = 412, 24, 6   # 마루 그림의 폭, 걸레받이의 높이와 그 위 벽에 지는 그늘


def floor(tmp):
    """위 30dp 는 걸레받이(윗 6dp 는 벽에 지는 그늘), 아래 400dp 는 메인 화면의 마루를 조금 가라앉힌 것."""
    room.DIST = 230
    s = 2

    def build():
        x = FLOOR_WIDE / 2 / U + 2
        wood = timber("skirt", 57, ring=0.30, core=(15.0, -27.0), dye=(0.90, 0.81, 0.71), contrast=0.85)
        box("skirt", (-x, -0.9, -SKIRT / U), (x, 1.0, 0), wood, 0.16)
        box("cap", (-x, -1.15, -3 / U), (x, 1.0, 0), wood, 0.10)
    frame = (FLOOR_WIDE / 2, FLOOR_WIDE / 2, SHADOW, SKIRT)
    skirt = calmer(twice(tmp, "skirt", frame, 12, s, build, wall_at(1.0), 0.22, 96), CALM)
    oak = cv2.imread(os.path.join(ROOT, LIST, "floor_oak.webp"), cv2.IMREAD_UNCHANGED)
    ground = cv2.resize(oak[:400 * s, :, :3], (FLOOR_WIDE * s, 400 * s), interpolation=cv2.INTER_AREA).astype(np.float32)
    # 걸레받이 바로 앞은 벽이 하늘을 가려 어둡다
    ground *= (1 - 0.30 * np.exp(-np.arange(ground.shape[0]) / (9 * s)))[:, None, None]
    grey = ground.mean(2, keepdims=True)
    ground = np.clip(grey + (ground - grey) * 0.80, 0, 255).astype(np.uint8)
    solid = np.full(ground.shape[:2] + (1,), 255, np.uint8)
    img = np.vstack([skirt, np.dstack([ground, solid])])
    save(out(tmp), "archive_floor.webp", img, 88)


if __name__ == "__main__":
    folder, wanted = sys.argv[1], [a for a in sys.argv[2:] if not a.startswith("-")]
    os.makedirs(folder, exist_ok=True)
    jobs = {"top": top, **{f"bay{b + 1}": partial(bay, b=b) for b in range(BAYS)}, "foot": foot,
            "shelf": shelf, "brass": brass, "floor": floor}
    for key, job in jobs.items():
        if not wanted or key in wanted:
            job(folder)
