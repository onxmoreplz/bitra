"""완성한 병을 두는 호두나무 벽장을 3D 로 렌더링한다 (Blender Cycles, 2027-01-01 사용자 참고 사진).

벽에 거는 네모난 장. 한 층이 네 칸이고, 칸은 막지 않고 선반 위아래로 짧게 나온 칸막이로만 나눈다. 해는 왼쪽 앞 위 하나다.
병이 늘면 층이 늘어나야 해서 토막으로 찍는다. 앞면은 카메라에서 같은 거리라 어느 층을 이어 붙여도 어긋나지 않는다.

  archive_case_top.webp      맨 위 판
  archive_case_bay_1~3.webp  한 층 (칸과 선반). 1 은 맨 위층이라 벽 그림자가 그 안에서 시작하고, 아래로는 2·3 을 번갈아 쓴다
  archive_case_foot.webp     옆판의 끝과 벽에 진 그림자

치수는 dp 이고 앱의 JarCabinet.kt 와 같아야 한다.
사용: python3 scripts/main/render_walnut_cabinet.py <임시폴더> [top bay1 bay2 bay3 foot] [--quick]   (저장소 루트에서)
"""
import math
import os
import sys
from functools import partial

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import render_archive_room as room  # noqa: E402
from render_archive import faded  # noqa: E402
from render_archive_room import QUICK, U, out, twice, wall_at, z_of  # noqa: E402
from render_props import save, timber  # noqa: E402
from render_room import box  # noqa: E402

import bpy  # noqa: E402

room.DIST = 135                         # 가까이서 보아 옆판과 선반의 안쪽이 보인다
WIDE, POST, COLUMNS = 364, 12, 4        # 장의 폭, 옆판과 맨 위 판의 두께, 한 층의 칸 수
SIDE_L, SIDE_R, ABOVE = 14, 30, 10      # 그림에 담는 둘레
BAY, SHELF, BAYS = 96, 9, 3             # 한 층의 높이, 선반의 두께, 서로 다른 층의 수
STUB, STUB_UP, STUB_DOWN = 7, 25, 21    # 칸막이의 두께, 선반 위로 선 높이, 선반 아래로 내려온 높이
LIP, BELOW = 3, 70                      # 옆판이 밑판보다 더 내려온 길이, 밑으로 담는 벽
DEEP = 9.0
BAY_EYE = 9                             # 선반에서 카메라까지의 높이 (단위)
WALNUT = (0.185, 0.112, 0.092)
EDGE = (0.285, 0.162, 0.128)              # 손이 닿아 밝아진 앞 모서리의 선반


def sill(b):
    """[b] 번째 층의 선반 윗면 (맨 위 판의 위 끝이 0)."""
    return POST + BAY + b * (SHELF + BAY)


def case():
    layers = BAYS + 2
    a, w = (WIDE / 2 - POST) / U, WIDE / 2 / U
    end = sill(layers - 1) + SHELF
    along = [timber(f"along{k}", 31 + k, ring=0.30, core=(13.0 + 4 * k, -24.0 - 6 * k), dye=d, contrast=0.9)
             for k, d in enumerate((EDGE, WALNUT, EDGE, WALNUT))]
    upright = timber("upright", 42, axis="z", ring=0.32, core=(-12.0, -22.0), dye=WALNUT, contrast=0.9)
    stub = [timber(f"stub{k}", 52 + k, axis="y", ring=0.34, core=(-7.0 - 3 * k, -15.0), dye=d, contrast=0.9)
            for k, d in enumerate((WALNUT, EDGE, WALNUT))]
    # 뒤판은 곧은결 무늬목 네 장
    for k in range(COLUMNS):
        veneer = timber(f"veneer{k}", 63 + k, axis="z", ring=0.22, core=(-30.0 - 5 * k, 2.0 + k), dye=WALNUT, contrast=1.6)
        x = -a + 2 * a * k / COLUMNS
        box("back", (x, DEEP - 0.3, z_of(end)), (x + 2 * a / COLUMNS, DEEP, 0), veneer, 0.01)
    for s in (-1, 1):
        x = sorted((s * a, s * w))
        box("side", (x[0], -0.12, z_of(end + LIP)), (x[1], DEEP, 0.2), upright, 0.09)
    box("lid", (-a - 0.02, 0.0, z_of(POST)), (a + 0.02, DEEP - 0.1, 0), along[1], 0.07)
    for b in range(layers):
        box("shelf", (-a - 0.02, 0.0, z_of(sill(b) + SHELF)), (a + 0.02, DEEP - 0.2, z_of(sill(b))), along[b % 4], 0.07)
        ceiling = sill(b) - BAY
        for k in range(1, COLUMNS):
            x, t = -a + 2 * a * k / COLUMNS, STUB / 2 / U
            box("up", (x - t, 0.35, z_of(sill(b)) - 0.02), (x + t, DEEP * 0.72, z_of(sill(b) - STUB_UP)), stub[(b + k) % 3], 0.07)
            box("down", (x - t, 0.35, z_of(ceiling + STUB_DOWN)), (x + t, DEEP * 0.72, z_of(ceiling) + 0.02), stub[(b + k + 1) % 3], 0.07)
        for k in range(COLUMNS):
            lamp(-a + 2 * a * (k + 0.5) / COLUMNS, ceiling + 3)


def lamp(x, top):
    """칸의 앞 윗선 뒤에서 병의 어깨와 뒤판을 은은하게 비춘다."""
    data = bpy.data.lights.new("lamp", "AREA")
    data.shape, data.size, data.size_y = "RECTANGLE", 6.5, 0.5
    data.energy, data.color = 300, (1, 0.88, 0.72)
    ob = bpy.data.objects.new("lamp", data)
    ob.location, ob.rotation_euler = (x, 1.2, z_of(top)), (math.radians(28), 0, 0)
    ob.visible_camera = False
    bpy.context.collection.objects.link(ob)


def deepened(img):
    """기름을 먹인 호두나무처럼 어두운 곳은 더 깊게. 그림자만 있는 곳은 그대로 둔다."""
    solid = (img[..., 3:] > 250).astype(np.float32)
    rgb = img[..., :3].astype(np.float32) / 255
    rich = rgb * (0.78 + 0.62 * rgb.mean(2, keepdims=True))
    img[..., :3] = ((rich * solid + rgb * (1 - solid)) * 255).clip(0, 255)
    return img


def part(tmp, name, first, height, eye, above=0, samples=150, shade=0.20):
    """장에서 위 끝 아래 [first] dp 부터 [height] dp 만 찍는다."""
    scale = 1.4 if QUICK else 3
    frame = (WIDE / 2 + SIDE_L, WIDE / 2 + SIDE_R, above, height)

    def moved():
        case()
        for ob in bpy.data.objects:
            if ob.type in ("MESH", "LIGHT"):
                ob.location.z += first / U
    return deepened(twice(tmp, name, frame, eye, scale, moved, wall_at(DEEP), shade, samples)), scale


def top(tmp):
    img, s = part(tmp, "case_top", 0, POST, -(POST + BAY) / U + BAY_EYE, above=ABOVE)
    save(out(tmp), "archive_case_top.webp", faded(img, left=round(8 * s), right=round(18 * s), top=round(6 * s)), 90)


def bay(tmp, b):
    img, s = part(tmp, f"case_bay_{b}", sill(b) - BAY, BAY + SHELF, -BAY / U + BAY_EYE)
    save(out(tmp), f"archive_case_bay_{b + 1}.webp", faded(img, left=round(8 * s), right=round(18 * s)), 88)


def foot(tmp):
    img, s = part(tmp, "case_foot", sill(BAYS + 1) + SHELF, BELOW, SHELF / U + BAY_EYE)
    save(out(tmp), "archive_case_foot.webp", faded(img, left=round(8 * s), right=round(18 * s), bottom=round(24 * s)), 90)


if __name__ == "__main__":
    folder, wanted = sys.argv[1], [a for a in sys.argv[2:] if not a.startswith("-")]
    os.makedirs(folder, exist_ok=True)
    for key, job in {"top": top, **{f"bay{b + 1}": partial(bay, b=b) for b in range(BAYS)}, "foot": foot}.items():
        if not wanted or key in wanted:
            job(folder)
