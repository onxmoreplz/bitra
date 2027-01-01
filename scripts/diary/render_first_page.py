#!/usr/bin/env python3
"""글이 아직 한 편도 없는 다이어리의 오른쪽 아래에 놓이는 작은 정물 (2027-01-01). Blender Cycles: pip install bpy==5.3.1

구겨진 리넨 위의 다이어리와 연필, 그 옆의 토분 화병. 둘레와 그림자가 비치는 그림이라 밤의 바탕에도 얹힌다.
화병은 화면 오른쪽 끝에서 잘리고, 위쪽의 마른 꽃은 벽으로 스며든다. 리넨·화병·꽃은 보관함의 정물과 같은 모형이다.

    python3 scripts/diary/render_first_page.py /tmp/x [--quick]
"""
import math
import os
import sys

import bpy
import cv2
import numpy as np
from mathutils import Matrix, Vector

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [os.path.join(HERE, "..", "main")]
import render_archive_still as still  # noqa: E402
from render_room import box, mesh_object, plain, reset, shoot  # noqa: E402
from render_props import book_cloth, camera, timber  # noqa: E402

ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
OUT = os.path.join(ROOT, "feature/diary/src/main/res/drawable-nodpi")
TMP = sys.argv[1]
QUICK = "--quick" in sys.argv
SCALE = 1.0 if QUICK else 2.0
SHOWN = 640                         # 앱에 넣는 그림의 폭 (164dp 로 그린다)
SHADE = (0.42, 0.36, 0.275)


def book(length, depth, thick):
    cloth, page = book_cloth("cover", (0.085, 0.048, 0.030)), plain("page", (0.86, 0.81, 0.72), 0.9)
    parts = [box("back", (0, 0, 0), (length, depth, 0.28), cloth, 0.09),
             box("front", (0, 0, thick - 0.28), (length, depth, thick), cloth, 0.09),
             box("pages", (0.35, 0.5, 0.26), (length - 0.4, depth - 0.35, thick - 0.26), page, 0.04)]
    n = 22
    v = [(x, 0.35 - math.cos(a) * 0.75, thick / 2 + math.sin(a) * thick / 2)
         for x in np.linspace(0, length, 40) for a in np.linspace(math.pi / 2, -math.pi / 2, n)]
    f = [(i * n + j, i * n + j + 1, (i + 1) * n + j + 1, (i + 1) * n + j) for i in range(39) for j in range(n - 1)]
    spine = mesh_object("spine", v, f, cloth)
    spine.modifiers.new("thick", "SOLIDIFY").thickness = 0.2
    return [*parts, spine]


def pencil():
    wood = timber("pencil", 9, axis="x", ring=0.3, dye=(0.24, 0.17, 0.13), rough=0.5)
    v = [(x, 0.36 * math.cos(k * math.pi / 3), 0.36 * math.sin(k * math.pi / 3)) for x in (-8, 6) for k in range(6)]
    parts = [mesh_object("shaft", v, [(k, (k + 1) % 6, 6 + (k + 1) % 6, 6 + k) for k in range(6)] + [tuple(range(6))[::-1]],
                         wood, smooth=False)]
    for x0, r0, x1, r1, skin in ((6, 0.34, 7.4, 0.1, plain("raw", (0.72, 0.52, 0.33), 0.7)),
                                 (7.4, 0.1, 7.85, 0.02, plain("lead", (0.05, 0.05, 0.055), 0.4))):
        n = 24
        v = [(x, r * math.cos(2 * math.pi * k / n), r * math.sin(2 * math.pi * k / n)) for x, r in ((x0, r0), (x1, r1)) for k in range(n)]
        parts.append(mesh_object("tip", v, [(k, (k + 1) % n, n + (k + 1) % n, n + k) for k in range(n)], skin))
    return parts


def smooth(t):
    return t * t * (3 - 2 * t)


def scene(shadow):
    sc = reset()
    camera(sc, round(412 * SCALE), round(450 * SCALE), 10.6 * SCALE, 230, 100, 372 * SCALE, x=-7.2)
    still.cloth(TMP)
    place = Matrix.Translation((-20.5, 1.2, 0.55)) @ Matrix.Rotation(math.radians(9), 4, "Z")
    linen, back = bpy.data.objects["cloth"], place.inverted()
    world_of = Matrix.LocRotScale(linen.location, linen.rotation_euler, None)
    for vert in linen.data.vertices:                # 책이 누른 곳은 리넨이 눌려 있다
        p = world_of @ vert.co
        q = back @ p
        away = max(max(-q.x, q.x - 21, 0), max(-q.y - 0.6, q.y - 15, 0))
        p.z = 0.14 + (p.z - 0.14) * (0.03 + 0.97 * smooth(min(away / 4, 1)))
        vert.co = world_of.inverted() @ p
    for ob in book(21, 15, 2.9):
        ob.matrix_world = place @ ob.matrix_basis
    for ob in pencil():
        ob.matrix_world = place @ Matrix.Translation((11, 7, 3.23)) @ Matrix.Rotation(math.radians(16), 4, "Z") @ ob.matrix_basis
    still.vase()
    still.lunaria()
    still.sweep(shadow)
    still.sun()
    return shoot(sc, os.path.join(TMP, f"first_{int(shadow)}.png"), 60 if shadow else 110).astype(np.float32) / 255


def main():
    thing, cast = scene(False), scene(True)[..., 3]
    solid = thing[..., 3]
    dark = np.clip((cast - solid) / np.maximum(1 - solid, 1e-3), 0, 1) * (solid < 0.99)
    dark = np.clip((dark - 0.07) / 0.93, 0, 1) * 0.42
    h, w = dark.shape
    dark *= np.clip((h - 1 - np.arange(h)) / (24 * SCALE), 0, 1)[:, None]
    alpha = solid + (1 - solid) * dark
    col = (thing[..., :3] * solid[..., None] + np.array(SHADE[::-1]) * ((1 - solid) * dark)[..., None]) / np.maximum(alpha, 1e-4)[..., None]
    alpha *= smooth(np.clip(np.arange(h) / (0.30 * h), 0, 1))[:, None]
    # 왼쪽은 벽으로 스러지고 오른쪽은 화면 끝에서 잘린다
    left = round(0.10 * w)
    image = np.dstack([col * alpha[..., None], alpha]).astype(np.float32)[:, left:]
    image = cv2.resize(image, (SHOWN, round(SHOWN * h / (w - left))), interpolation=cv2.INTER_AREA)
    image[..., :3] /= np.maximum(image[..., 3:], 1e-4)
    path = os.path.join(TMP if QUICK else OUT, "diary_first_page.webp")
    cv2.imwrite(path, (image.clip(0, 1) * 255).round().astype(np.uint8), [cv2.IMWRITE_WEBP_QUALITY, 90])
    print("diary_first_page", image.shape[1], "x", image.shape[0], os.path.getsize(path) // 1024, "KB", flush=True)


if __name__ == "__main__":
    main()
