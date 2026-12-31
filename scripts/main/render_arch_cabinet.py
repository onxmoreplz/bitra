"""완성한 병을 두는 아치 책장을 3D 로 렌더링한다 (Blender Cycles, 2026-12-31 사용자 참고 사진).

윗부분이 둥근 오크 책장. 통나무를 굽힌 테두리, 골을 판 뒤판, 얇은 선반, 비스듬히 벌어진 다리. 해는 왼쪽 앞 위 하나다.
병이 늘면 층이 늘어나야 해서 토막으로 찍는다. 앞면은 카메라에서 같은 거리라 어느 층을 이어 붙여도 어긋나지 않는다.

  archive_arch_top.webp      둥근 지붕 아래의 첫 칸과 그 선반
  archive_arch_bay_1~3.webp  아래로 이어지는 층 (칸과 선반)
  archive_arch_foot.webp     아래 띠와 다리, 바닥의 그림자

치수는 dp 이고 앱의 ArchCabinet.kt 와 같아야 한다.
사용: python3 scripts/main/render_arch_cabinet.py <임시폴더> [top bays foot] [--quick]   (저장소 루트에서)
"""
import math
import os
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import render_archive_room as room  # noqa: E402
from render_archive import faded  # noqa: E402
from render_archive_room import OAK, QUICK, U, calmer, out, twice, z_of  # noqa: E402
from render_props import save, timber, unseen  # noqa: E402
from render_room import box, catcher, mesh_object, plain  # noqa: E402

import bpy  # noqa: E402

room.DIST = 135                         # 가까이서 보아 옆판과 지붕의 안쪽이 보인다
WIDE, POST = 364, 12                    # 책장의 폭, 테두리의 두께
SIDE_L, SIDE_R, ABOVE = 14, 30, 10      # 그림에 담는 둘레
ARCH, BAY, SHELF = 132, 100, 10         # 꼭대기에서 첫 선반까지, 한 층의 높이, 선반의 두께
FOOT, FLOOR_FRONT = 46, 24              # 마지막 선반 아래에서 바닥까지, 바닥 앞의 그림자
DEEP, BAYS = 10.0, 3
ROUND = 2.12                            # 지붕의 둥글기 (2 면 타원)
TOP_EYE, BAY_EYE, FOOT_EYE = -9, 9, 26  # 선반(바닥)에서 카메라까지의 높이 (단위)
INNER = (0.70, 0.625, 0.545)


def half(inset):
    return (WIDE / 2 - inset) / U, (ARCH - inset) / U


def roof(x, inset):
    """지붕 선의 높이: 꼭대기가 0 이고 첫 선반이 -ARCH."""
    a, b = half(inset)
    return z_of(ARCH) + b * max(0.0, 1 - abs(x / a) ** ROUND) ** (1 / ROUND)


def outline(inset, bottom, n=90):
    a, b = half(inset)
    e = 2 / ROUND
    arc = [(-a * math.copysign(abs(math.cos(t)) ** e, math.cos(t)), z_of(ARCH) + b * math.sin(t) ** e) for t in np.linspace(0, math.pi, n)]
    straight = np.linspace(bottom, z_of(ARCH), 12)[:-1]
    return [(-a, z) for z in straight] + arc + [(a, z) for z in straight[::-1]]


def shell(bottom, mat):
    """앞에서 보아 둥글게 굽은 테두리. 앞 모서리는 조금 죽인다."""
    c = 1.0
    loops = [(outline(0, bottom), DEEP), (outline(0, bottom), 0.10), (outline(c, bottom), 0.0),
             (outline(POST - c, bottom), 0.0), (outline(POST, bottom), 0.10), (outline(POST, bottom), DEEP)]
    n = len(loops[0][0])
    v = [(x, y, z) for ring, y in loops for x, z in ring]
    f = [(k * n + i, k * n + i + 1, (k + 1) * n + i + 1, (k + 1) * n + i) for k in range(len(loops) - 1) for i in range(n - 1)]
    mesh_object("shell", v, f, mat, smooth=False)


def fluted(bottom, mat):
    """세로로 골을 판 뒤판. 가운데에 두 판이 만나는 틈이 있다."""
    a = (WIDE / 2 - POST) / U
    pitch, per = 3.1 / U, 9
    n = round(2 * a / pitch) * per
    v, f = [], []
    for i in range(n + 1):
        x = -a + 2 * a * i / n
        q = (i % per) / per
        y = DEEP - 0.45 - 0.085 * abs(math.sin(math.pi * q)) ** 0.6
        if abs(x) < 0.09:
            y = DEEP - 0.12
        top = roof(x, POST - 1)
        v += [(x, y, bottom), (x, y, top)]
    f = [(2 * i, 2 * i + 2, 2 * i + 3, 2 * i + 1) for i in range(n)]
    mesh_object("back", v, f, mat, smooth=False)


def sill(b):
    """[b] 번째 층의 선반 윗면 (0 이 지붕 아래)."""
    return ARCH + b * (SHELF + BAY)


def book_case():
    along = [timber(f"along{k}", 61 + k, axis="x", ring=0.40, core=(14.0 + 5 * k, -30.0 - 7 * k), dye=OAK, contrast=0.72) for k in range(3)]
    upright = timber("upright", 72, axis="z", ring=0.42, core=(-12.0, -22.0), dye=OAK, contrast=0.8)
    inside = timber("inside", 83, axis="z", ring=0.55, core=(-9.0, -18.0), dye=INNER, contrast=0.8)
    bottom = z_of(sill(BAYS) + SHELF + 1)
    shell(bottom, upright)
    fluted(bottom, inside)
    a = (WIDE / 2 - POST) / U
    for b in range(BAYS + 1):
        box("shelf", (-a - 0.05, 0.06, z_of(sill(b) + SHELF)), (a + 0.05, DEEP - 0.3, z_of(sill(b))), along[b % 3], 0.07)
        lamp(a, sill(b) - (ARCH - 26 if b == 0 else BAY - 3), 0.55 if b == 0 else 1.0)


def lamp(a, top, reach):
    """칸의 앞 윗선 뒤에서 병의 어깨와 뒤판을 은은하게 비춘다."""
    for k in (-0.5, 0.0, 0.5):
        data = bpy.data.lights.new("lamp", "AREA")
        data.shape, data.size, data.size_y = "RECTANGLE", a * 0.55, 0.5
        data.energy, data.color = 330 * reach, (1, 0.86, 0.68)
        ob = bpy.data.objects.new("lamp", data)
        ob.location, ob.rotation_euler = (a * k * 1.25 * reach, 1.4, z_of(top)), (math.radians(28), 0, 0)
        ob.visible_camera = False
        bpy.context.collection.objects.link(ob)


def wall(cast):
    if cast:
        catcher((-400, DEEP, -300), (400, DEEP + 2, 300))
    else:
        unseen(box("wall", (-400, DEEP, -300), (400, DEEP + 2, 300), plain("wall", (0.70, 0.66, 0.60), 1), 0))


def part(tmp, name, first, height, eye, build, behind, shade=0.20, above=0, samples=130):
    """책장에서 꼭대기 아래 [first] dp 부터 [height] dp 만 찍는다."""
    scale = 1.4 if QUICK else 3
    frame = (WIDE / 2 + SIDE_L, WIDE / 2 + SIDE_R, above, height)

    def moved():
        build()
        for ob in bpy.data.objects:
            if ob.type in ("MESH", "LIGHT"):
                ob.location.z += first / U
    return calmer(twice(tmp, name, frame, eye, scale, moved, behind, shade, samples)), scale


def top(tmp):
    img, s = part(tmp, "arch_top", 0, ARCH + SHELF, -ARCH / U + TOP_EYE, book_case, wall, above=ABOVE)
    save(out(tmp), "archive_arch_top.webp", faded(img, left=round(8 * s), right=round(18 * s), top=round(6 * s)), 90)


def bays(tmp):
    for b in range(1, BAYS + 1):
        img, s = part(tmp, f"arch_bay_{b}", sill(b) - BAY, BAY + SHELF, -BAY / U + BAY_EYE, book_case, wall)
        save(out(tmp), f"archive_arch_bay_{b}.webp", faded(img, left=round(8 * s), right=round(18 * s)), 88)


def legs():
    """선반 밑의 띠와, 아래로 가늘어지며 바깥으로 벌어지는 네 다리. z=0 이 마지막 선반의 아래 끝."""
    w = WIDE / 2 / U
    mat, leg = timber("band", 91, ring=0.42, core=(9.0, -26.0), dye=OAK, contrast=0.8), timber("leg", 92, axis="z", ring=0.40, dye=OAK, contrast=0.8)
    box("band", (-w, 0.0, z_of(3)), (w, DEEP, 0), mat, 0.08)
    box("apron", (-w + 3.4, 0.55, z_of(14)), (w - 3.4, 1.5, z_of(2.5)), mat, 0.06)
    for side in (-1, 1):
        for y in (0.15, DEEP - 2.4):
            a, b, spread = 2.5, 1.15, 1.5
            hi = [side * (w - 1.0), side * (w - 1.0 - a)]
            lo = [side * (w - 1.0 + spread), side * (w - 1.0 + spread - b)]
            hi, lo = sorted(hi), sorted(lo)
            v = [(hi[0], y, z_of(2.5)), (hi[1], y, z_of(2.5)), (hi[1], y + 1.9, z_of(2.5)), (hi[0], y + 1.9, z_of(2.5)),
                 (lo[0], y, z_of(FOOT)), (lo[1], y, z_of(FOOT)), (lo[1], y + 1.1, z_of(FOOT)), (lo[0], y + 1.1, z_of(FOOT))]
            ob = mesh_object("leg", v, [(3, 2, 1, 0), (4, 5, 6, 7), (0, 1, 5, 4), (1, 2, 6, 5), (2, 3, 7, 6), (3, 0, 4, 7)], leg, smooth=False)
            m = ob.modifiers.new("b", "BEVEL")
            m.width, m.segments = 0.10, 3
    unseen(box("body", (-w, 0, 0.02), (w, DEEP, 40), plain("body", (0.45, 0.32, 0.2), 1), 0))


def foot(tmp):
    def behind(cast):
        ground = z_of(FOOT)
        if cast:
            catcher((-300, DEEP, ground), (400, DEEP + 2, 300))
            catcher((-300, -200, ground - 2), (400, DEEP, ground))
        else:
            unseen(box("ground", (-300, -200, ground - 2), (400, DEEP, ground), plain("ground", (0.42, 0.27, 0.14), 0.6), 0))
            unseen(box("wall", (-300, DEEP, ground), (400, DEEP + 2, 300), plain("wall", (0.7, 0.66, 0.6), 1), 0))
    img, s = part(tmp, "arch_foot", 0, FOOT + FLOOR_FRONT, -FOOT / U + FOOT_EYE, legs, behind, 0.42)
    # 왼쪽 앞뒤 다리 사이로 샌 세모난 볕은 얼룩처럼 보여 옆의 그늘로 메운다
    for row in range(round(14 * s), round(33 * s)):
        shade = int(np.median(img[row, round(110 * s):round(300 * s), 3]))
        gap = img[row, round(28 * s):round(90 * s)]
        gap[gap[:, 3] < shade] = (*room.INK, shade)
    save(out(tmp), "archive_arch_foot.webp", faded(img, left=round(8 * s), right=round(18 * s), bottom=round(16 * s)), 90)


if __name__ == "__main__":
    folder, wanted = sys.argv[1], [a for a in sys.argv[2:] if not a.startswith("-")]
    os.makedirs(folder, exist_ok=True)
    for key, job in {"top": top, "bays": bays, "foot": foot}.items():
        if not wanted or key in wanted:
            job(folder)
