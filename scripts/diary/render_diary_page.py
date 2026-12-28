#!/usr/bin/env python3
"""다이어리의 종이를 찍는다 (2026-12-28 사용자 선택 "책 한 쪽"). Blender Cycles: pip install bpy==5.3.1

바로 위에서 내려다본 종이다. 폰은 골이 없는 평평한 한 장이다 (diary_page.webp, 왼쪽의 골 그늘은 사용자 요청으로 뺐다).
펼친 폴드·태블릿은 책이 접히는 골이 가운데에 오고 (diary_page_spread.webp), 한 쪽만 쓰는 글·모아보기는 왼쪽 끝에 골이
조금 보인다 (diary_page_fold.webp). 글자는 모두 앱이 얹는다.
폰의 종이에는 그늘이 없다. 펼친 화면에서 창으로 든 볕의 그늘은 오른쪽 아래로만 진다: 글이 시작되는 곳에 그늘이 걸리면 얼룩으로 읽힌다.

fold 의 폭은 `DiaryPage.kt` 의 PaperWidth 와 같아야 한다.

    python3 scripts/diary/render_diary_page.py /tmp/x [phone] [fold] [spread] [--quick]
"""
import math
import os
import sys

import bpy
import cv2
import numpy as np
from mathutils import Vector

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [os.path.join(HERE, "..", "main")]
from render_niche import OLIVE, hidden, plaster  # noqa: E402
from render_room import add, light, material, mesh_object, reset, shoot, world  # noqa: E402

ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
OUT = os.path.join(ROOT, "feature/diary/src/main/res/drawable-nodpi")
QUICK = "--quick" in sys.argv
U = 8.0                                 # 1단위 = 8dp
SCALE = 1 if QUICK else 2               # 1dp 의 픽셀 수
PAPER = (0.845, 0.83, 0.795)
SUN = Vector((0.60, -0.42, -0.58)).normalized()     # 해가 나아가는 쪽: 왼쪽 위에서 든다
GUTTER = 13                             # 한 쪽만 쓸 때 골이 보이는 자리 (dp)
# 이름: (폭, 높이, 골의 x) dp. 골이 없으면 None
PAGES = {"phone": (412, 917, None), "fold": (412, 917, GUTTER), "spread": (700, 880, 350)}
FILES = {"phone": "diary_page.webp", "fold": "diary_page_fold.webp", "spread": "diary_page_spread.webp"}


def height(d):
    """골에서 d 만큼 떨어진 곳의 종이 높이: 골로 말려 내려가고 조금 떨어진 곳이 살짝 솟는다."""
    return 3.4 * (1 - math.exp(-abs(d) / 2.6)) + 0.35 * math.exp(-((abs(d) - 9) / 7) ** 2)


def paper(w, h, gutter):
    half, tall = w / 2 / U + 6, h / 2 / U + 5
    # 골이 없으면 화면 밖 멀리에 둔다: 보이는 곳은 평평하다
    g = -half - 60 if gutter is None else (gutter - w / 2) / U
    near = np.linspace(0, 1, 120)[1:] ** 1.8 * 14       # 휘는 곳에 점을 몰아 둔다
    xs = np.unique(np.concatenate([[-half, half, g], g - near, g + near, np.linspace(g + 14, max(g + 14, half), 40),
                                   np.linspace(min(g - 14, -half), g - 14, 40)]))
    ys, n = np.linspace(-tall, tall, 60), len(xs)
    v = [(x, y, height(x - g) + 0.03 * math.sin(y * .12 + x * .2)) for y in ys for x in xs]
    f = [(j * n + i, j * n + i + 1, (j + 1) * n + i + 1, (j + 1) * n + i) for j in range(len(ys) - 1) for i in range(n - 1)]
    mesh_object("page", v, f, plaster("paper", PAPER, 0.10))


def window():
    """창살 두 칸 세 줄과 나뭇가지의 흐린 그림자. 글이 놓이는 가운데와 왼쪽 위는 볕만 들게 걷어 낸다."""
    h, w, bar = 1190, 640, 11
    im = np.zeros((h, w), np.float32)
    cw, ch = (w - bar) / 2, (h - bar * 2) / 3
    for i in range(2):
        for j in range(3):
            x, y = i * (cw + bar), j * (ch + bar)
            im[int(y):int(y + ch), int(x):int(x + cw)] = 1
    a = cv2.imread(OLIVE, -1)[..., 3].astype(np.float32) / 255
    a = a[:int(a.shape[0] * 0.72)]
    a = cv2.resize(a, None, fx=h * 0.72 / a.shape[0], fy=h * 0.72 / a.shape[0], interpolation=cv2.INTER_AREA)
    x = int(w * 0.22)
    part = im[:a.shape[0], x:x + a.shape[1]]
    part *= 1 - a[:part.shape[0], :part.shape[1]] * 0.55
    im = cv2.GaussianBlur(im, (0, 0), 9)
    yy, xx = np.mgrid[0:h, 0:w]
    m = np.clip(1.15 - ((xx / w - 0.40) / 0.42) ** 2 - ((yy / h - 0.52) / 0.30) ** 2, 0, 1)
    m = m * m * (3 - 2 * m)
    return ((im + (1 - im) * m * 0.92) * 255).astype(np.uint8)


def sunlight(tmp, w, shaded):
    path = os.path.join(tmp, "diary_window.png")
    cv2.imwrite(path, window() if shaded else np.full((8, 8), 255, np.uint8))
    right = SUN.cross(Vector((0, 0, 1))).normalized()
    up = right.cross(SUN).normalized()
    c = Vector((0, 4, 0)) - SUN * 150
    m, nt, out = material("window")
    im = bpy.data.images.load(path)
    im.colorspace_settings.name = "Non-Color"
    t = add(nt, "ShaderNodeTexImage", {"Vector": add(nt, "ShaderNodeTexCoord").outputs["UV"]})
    t.image, t.extension = im, "EXTEND"
    nt.links.new(add(nt, "ShaderNodeBsdfTransparent", {"Color": t.outputs[0]}).outputs[0], out.inputs[0])
    cs, half = ((-1, -1), (1, -1), (1, 1), (-1, 1)), (39 * w / 412, 75)
    ob = hidden(mesh_object("window", [tuple(c + right * (a * half[0]) + up * (b * half[1])) for a, b in cs],
                            [(0, 1, 2, 3)], m, smooth=False))
    for loop, (a, b) in zip(ob.data.uv_layers.new(name="uv").data, cs):
        loop.uv = ((a + 1) / 2, (b + 1) / 2)
    ob.visible_diffuse = ob.visible_glossy = ob.visible_transmission = False
    light("SUN", tuple(-SUN * 500), (0, 0, 0), 1.55, 0.035, (1, 0.965, 0.91))


def photo(tmp, name, shaded):
    w, h, gutter = PAGES[name]
    sc = reset()
    paper(w, h, gutter)
    world(0.70, (0.975, 0.985, 1.0))
    light("AREA", (-120, 120, 150), (0, 0, 0), 70000, 90, (0.98, 0.985, 1.0))
    sunlight(tmp, w, shaded)
    cam = bpy.data.cameras.new("c")
    cam.type, cam.sensor_fit, cam.ortho_scale = "ORTHO", "HORIZONTAL", w / U
    ob = bpy.data.objects.new("c", cam)
    ob.location = (0, 0, 150)
    bpy.context.collection.objects.link(ob)
    sc.camera = ob
    sc.render.resolution_x, sc.render.resolution_y = w * SCALE, h * SCALE
    sc.render.film_transparent = False
    return shoot(sc, os.path.join(tmp, f"diary_{name}.png"), 64)[..., :3]


def render(tmp, name):
    # 골이 없는 종이에 그늘만 남기면 왼쪽 가장자리나 구석의 얼룩으로 보인다: 폰에서는 고르게 볕만 든다
    im = photo(tmp, name, shaded=PAGES[name][2] is not None)
    path = os.path.join(tmp if QUICK else OUT, FILES[name])
    # 넓고 고른 면이라 압축이 세면 띠가 진다
    cv2.imwrite(path, im, [cv2.IMWRITE_WEBP_QUALITY, 95])
    print(path, im.shape[1], "x", im.shape[0], os.path.getsize(path) // 1024, "KB", flush=True)


if __name__ == "__main__":
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    for page in [a for a in sys.argv[2:] if a in PAGES] or list(PAGES):
        render(folder, page)
