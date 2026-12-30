"""보관함의 벽과 벽감을 3D 로 렌더링한다 (Blender Cycles, 2026-12-30 "심플하고 고급스럽게").

보관함에는 가구가 없다. 습관 상세 화면과 같은 회벽 하나를 옆으로 길게 파고 얇은 돌을 깔아 책·구슬·병을 놓는다.
벽감마다 천장 앞쪽에 등이 숨어 있어 낮에는 은은하고 밤에는 그 등만 남는다. 재질과 빛은 render_niche.py 의 것이다.

  archive_wall(_night).webp       벽감이 없는 회벽. 화면에 고정된다
  archive_alcove(_night).webp     책과 병의 벽감. 앱이 가운데를 늘이고 줄여 어느 폭과 높이로도 쓴다
  archive_seats(_night).webp      구슬의 벽감. 돌에 구슬이 앉는 얕은 자리 다섯이 파여 있다. 늘이지 않고 통째로 쓴다
  archive_floor_shadow.webp       병이 돌과 안쪽 벽에 드리우는 그림자. 병 높이에 맞춰 줄여 모든 병이 같이 쓴다
  archive_book_shadow.webp        세워 꽂은 책의 그림자. 가운데를 늘여 쓴다

치수는 폭 412dp 화면 기준이고 앱의 Alcove.kt 와 같아야 한다.
사용: python3 scripts/main/render_alcove.py <임시폴더> [wall|alcove|seats|shadows ...] [--quick]   (저장소 루트에서)
"""
import math
import os
import sys

import bpy  # noqa: F401  (mathutils 보다 먼저 불러야 한다)
import cv2
import numpy as np
from mathutils import Vector

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import render_niche as niche  # noqa: E402
from render_props import ARCHIVE, save  # noqa: E402
from render_room import JAR, JAR_H, box, lathe, light, mesh_object, plain, reset, shoot, world  # noqa: E402

QUICK = "--quick" in sys.argv
SCALE = 1.25 if QUICK else 2.5
LEFT, RIGHT, EDGE = 24, 388, 14            # 벽감이 열린 자리와, 그림이 그보다 넓게 담는 둘레 (dp)
TALL, LOW = 176, 104                       # 책·병의 벽감과 구슬 벽감의 높이 (천장에서 돌 앞 모서리까지)
DEPTH = 10.5                               # 벽감의 깊이 (단위 = 8dp)
FACE = 1.0                                 # 돌 앞면의 높이 (단위)
STONE = 12                                 # 돌 앞 모서리에서 그림 아래로 남기는 자리 (dp). 여기에 EDGE 가 더 붙는다
SEATS = [62 + 72 * k for k in range(5)]    # 구슬이 앉는 자리의 가운데 (dp, 화면 왼쪽에서)
SEAT_Y, SEAT_R, SEAT_D = 4.6, 2.9, 0.95   # 자리의 깊이 방향 가운데, 반지름, 파인 깊이 (단위)
JAR_DP, JAR_Y = 120, 5.0                   # 그림자를 찍을 때의 병 높이(dp)와 자리
SUN = Vector((0.62, 0.60, -0.62)).normalized()


def setup(tall):
    niche.LEFT, niche.RIGHT, niche.TALL, niche.DEPTH = LEFT, RIGHT, tall, DEPTH
    niche.W, niche.ABOVE, niche.BELOW, niche.FACE, niche.LIP = 412, 60, 90, FACE, 0.45
    niche.FY = niche.ABOVE + tall
    niche.H = niche.FY + niche.BELOW


def sill(mat, seats):
    """벽감 바닥의 얇은 돌. 앞 모서리를 굴리고, 구슬이 앉을 자리를 얕게 팠다."""
    x0, x1, e, lip = niche.px(LEFT), niche.px(RIGHT), 0.12, niche.LIP
    xs = np.linspace(x0, x1, 1100 if seats else 120)
    rows = [(-lip, -FACE), (-lip, -FACE + 0.02), (-lip, -FACE / 2)]
    rows += [(-lip + e * (1 - math.cos(a)), -e + e * math.sin(a)) for a in np.linspace(0, math.pi / 2, 7)]
    rows += [(y, 0.0) for y in np.linspace(-lip + e, DEPTH + 0.4, 220 if seats else 30)[1:]]
    verts = []
    for y, q in rows:
        near = np.min([np.hypot(xs - niche.px(s), y - SEAT_Y) for s in seats], axis=0) / SEAT_R if seats else np.full(len(xs), 9.0)
        dip = np.where(near < 1, SEAT_D * (1 - np.minimum(near, 1) ** 4) ** 1.5, 0.0) if q > -e else 0 * xs
        verts += [(float(x), float(y), float(q - d)) for x, d in zip(xs, dip)]
    n = len(xs)
    faces = [(j * n + i, j * n + i + 1, (j + 1) * n + i + 1, (j + 1) * n + i) for j in range(len(rows) - 1) for i in range(n - 1)]
    mesh_object("sill", verts, faces, mat)
    box("under", (x0, -lip + 0.01, -FACE), (x1, DEPTH, -FACE + 0.3), mat, 0)
    for a, b in ((x0, x0 + 0.2), (x1 - 0.2, x1)):
        box("side", (a, -lip + 0.04, -FACE), (b, DEPTH, -0.03), mat, 0)


def recess(seats=()):
    niche.opening(niche.plaster("wall", (0.86, 0.855, 0.845)), radius=1.9)
    box("back", (niche.px(LEFT) - 0.5, DEPTH - 0.02, -1), (niche.px(RIGHT) + 0.5, DEPTH + 1, niche.z(niche.ABOVE) + 1),
        niche.plaster("inside", (0.80, 0.745, 0.667), 0.9), 0)
    sill(niche.stone(), list(seats))


def cove(power, color):
    """천장 앞쪽에 숨은 긴 등. 낮은 벽감에서는 등이 가까워 그만큼 약하게 켠다."""
    x0, x1, top = niche.px(LEFT) + 1.5, niche.px(RIGHT) - 1.5, niche.z(niche.ABOVE)
    k = (niche.TALL / TALL) ** 1.2
    for x in np.linspace(x0, x1, 12):
        light("AREA", (x, 1.0, top - 0.3), (x, DEPTH - 1.5, top * 0.35), power * k / 12, 1.8, color)


def room(night):
    """방에 드는 빛. 벽감 그림, 빈 벽, 구슬 장식장이 모두 이 빛을 받는다."""
    if night:
        world(0.16, (0.98, 0.98, 1.0))
        light("AREA", (-190, -260, 230), (0, 10, 0), 30000, 140, (1, 0.985, 0.965))
        return
    world(0.78, (0.96, 0.98, 1.0))
    light("AREA", (-190, -260, 230), (0, 10, 0), 215000, 140, (0.975, 0.985, 1))
    light("SUN", tuple(-SUN * 500), (0, 0, 0), 0.75, 0.16, (1, 0.965, 0.915))


def morning():
    room(False)
    cove(1150, (1, 0.91, 0.79))


def evening():
    room(True)
    cove(2300, (1, 0.86, 0.68))


TIMES = {"": (morning, (1.05,)), "_night": (evening, (1.0, (0.955, 0.985, 1.01)))}


def wall(tmp):
    """벽감이 없는 벽: 벽감 그림의 둘레와 같은 재질에 같은 빛이라 이음매가 보이지 않는다."""
    setup(TALL)
    for name, (_, tone) in TIMES.items():
        sc = reset()
        niche.H, niche.FY = 920, 460
        mesh_object("wall", [(-300, 0, -300), (300, 0, -300), (300, 0, 300), (-300, 0, 300)], [(0, 1, 2, 3)],
                    niche.plaster("wall", (0.86, 0.855, 0.845)), smooth=False)
        room(bool(name))
        niche.frame(sc, 1.25)
        save(tmp if QUICK else ARCHIVE, f"archive_wall{name}.webp", niche.neutral(shoot(sc, f"{tmp}/wall{name}.png", 64)[..., :3], *tone), 95)


def carve(tmp, file, tall, seats):
    setup(tall)
    for name, (lights, tone) in TIMES.items():
        sc = reset()
        recess(seats)
        lights()
        niche.frame(sc, SCALE, LEFT - EDGE, RIGHT + EDGE, niche.ABOVE - EDGE, niche.FY + STONE + EDGE)
        img = niche.neutral(shoot(sc, f"{tmp}/{file}{name}.png", 48 if QUICK else 128)[..., :3], *tone)
        save(tmp if QUICK else ARCHIVE, f"{file}{name}.webp", niche.melt(hollowed(img, SCALE) if seats else img, SCALE), 93)


def hollowed(img, scale):
    """돌빛이 고르게 밝아 얕은 자리가 잘 보이지 않는다. 빛을 등진 왼쪽 위 안벽은 조금 어둡게, 마주 보는 오른쪽 아래는 조금 밝게 눌러 준다."""
    k = niche.DIST / (niche.DIST + SEAT_Y)
    out, (h, w) = img.astype(np.float32), img.shape[:2]
    ys, xs = np.mgrid[0:h, 0:w].astype(np.float32) / scale
    rise = lambda y: niche.EYE * niche.U * (1 - niche.DIST / (niche.DIST + y))
    cy, ry = niche.FY - rise(SEAT_Y) - (niche.ABOVE - EDGE), (rise(SEAT_Y + SEAT_R) - rise(SEAT_Y - SEAT_R)) / 2
    for s in SEATS:
        cx, rx = 206 + (s - 206) * k - (LEFT - EDGE), SEAT_R * niche.U * k
        x, y = (xs - cx) / rx, (ys - cy) / ry
        r = np.hypot(x, y)
        inside = np.clip((1.0 - r) * 9, 0, 1)
        slope = np.clip(r, 0, 1) ** 1.6 * (0.30 * x + 0.95 * y) / np.maximum(r, 1e-3)
        out *= (1 + inside * (0.17 * slope - 0.085))[..., None]
    return np.clip(out, 0, 255).astype(np.uint8)


def alcove(tmp):
    carve(tmp, "archive_alcove", TALL, ())


def seats(tmp):
    carve(tmp, "archive_seats", LOW, SEATS)


def shadows(tmp):
    """물건은 앱이 그리므로 물건이 어둡게 한 몫만 남긴다: 물건을 놓은 장면을 빈 벽감으로 나눈다."""
    setup(TALL)
    frame = (206 - 70, 206 + 130, niche.FY - 140, niche.FY + 4)

    def shot(name, build):
        sc = reset()
        recess()
        build()
        morning()
        niche.frame(sc, 1.5, *frame)
        return shoot(sc, f"{tmp}/shadow_{name}.png", 90 if QUICK else 400)[..., :3].astype(np.float32).mean(-1)

    def jar():
        k = JAR_DP / 8 / JAR_H
        for ob in (lathe("glass", [(r * JAR_H, h * JAR_H) for r, h in JAR] + [(0.001, JAR_H)], niche.veil("glass", 0.62), 48),
                   lathe("foot", [(0.001, 0.05), (6.2, 0.05), (6.5, 0.5), (0.001, 1.1)], niche.veil("foot", 0.45), 48)):
            niche.hidden(ob).location, ob.scale = (0, JAR_Y, 0), (k,) * 3

    def books():
        niche.hidden(box("books", (-3, 1.6, 0), (3, 8.4, 10.6), plain("book", (0.4, 0.3, 0.2), 0.9), 0.05))

    bare = shot("none", lambda: None)
    for name, build in (("archive_floor_shadow", jar), ("archive_book_shadow", books)):
        a = np.clip(1 - shot(name, build) / np.maximum(bare, 1), 0, 1) * 255
        a = cv2.GaussianBlur(a, (0, 0), 1.3)
        h, w = a.shape
        ys, xs = np.mgrid[0:h, 0:w].astype(np.float32)
        fade = np.clip(np.minimum(ys / 40, np.minimum(xs, w - 1 - xs) / 24), 0, 1)
        a = np.clip(a - np.median(a[:20]) - 3, 0, 150) * fade
        save(tmp if QUICK else ARCHIVE, f"{name}.webp", np.dstack([np.full((h, w, 3), (22, 30, 38), np.float32), a]).astype(np.uint8), 90)


ALL = {"wall": wall, "alcove": alcove, "seats": seats, "shadows": shadows}

if __name__ == "__main__":
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    os.makedirs(args[0], exist_ok=True)
    for job in args[1:] or ALL:
        ALL[job](args[0])
