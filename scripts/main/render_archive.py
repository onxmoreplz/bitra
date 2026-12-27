"""보관함의 흰 벽과 트래버틴 돌을 3D 로 렌더링한다 (Blender Cycles, 2026-12-27). 돌은 모래시계 화면과 같은 재질을 조금 따뜻하게 쓴다.

  archive_wall.webp            모서리에만 옅은 그늘이 있는 흰 벽. 화면에 고정된다
  archive_stone_right.webp     다이어리를 꽂는 돌. 벽에 박혀 화면 오른쪽 끝으로 이어진다. 벽에 진 그림자까지
  archive_floor_shadow.webp    흰 바닥에 세운 병의 그림자. 병 높이에 맞춰 줄여 모든 병이 같이 쓴다
  archive_ledge.webp           병 하나와 그 메모를 보는 화면의, 양 끝이 화면 밖인 돌
  archive_jar_shadow_*.webp    그 돌 위의 병(14·30·100알)이 돌과 벽에 드리우는 그림자. 병은 앱이 그린다
  archive_bead.webp            빈 돌 위에 놓는 나무 구슬 한 알

치수는 dp 이고 앱의 StoneImages.kt·JarPage.kt 와 같아야 한다. 원점은 돌의 끝(또는 병 가운데)과 돌 앞 윗모서리다.
사용: python3 scripts/main/render_archive.py <임시폴더> [이름 ...] [--quick]   (저장소 루트에서)
"""
import math
import os
import sys

import bpy
import cv2
import numpy as np
from mathutils import Vector

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from render_console import cast_only, veil  # noqa: E402
from render_hourglass_still import plaster, travertine  # noqa: E402
from render_props import ARCHIVE, camera, eased, save, timber, unseen  # noqa: E402
from render_room import (  # noqa: E402
    JAR, JAR_H, box, catcher, lathe, light, mesh_object, plain, reset, shoot, world)

QUICK = "--quick" in sys.argv
U = 8.0                               # 1단위 = 8dp
DIST, EYE, DEPTH = 230, 40, 16        # 카메라 거리·높이, 돌이 벽에서 나온 깊이 (단위)
JAR_Y = 7.6                           # 병 가운데 (돌 앞에서 안쪽으로)
JARS = {100: 196, 30: 153, 14: 127}   # 병 크기별 보이는 높이 (dp)
SCALE = 3.0
# 돌 그림의 틀 (dp): 끝에서 바깥, 끝에서 화면 쪽, 앞 윗모서리 위, 아래
STONE, THICK = (24, 360, 34, 170), 46
LEDGE = (760, 60, 230)                # 폭, 앞 윗모서리 위, 아래
LEDGE_U, LEDGE_THICK = 11.0, 58
SHADOW = (90, 170, 190, 30)           # 병 가운데에서 왼쪽, 오른쪽, 앞 윗모서리 위, 아래
BEAD = (30, 70, 44, 14)
FLOOR = (90, 210, 70, 24)             # 병 가운데에서 왼쪽, 오른쪽, 병 밑면 앞 끝에서 위, 아래
WARM = (0.940, 0.985, 1.01)           # 돌을 조금 따뜻하게 (BGR 배율). 차가운 잿빛이 돌면 흰 벽 앞에서 탁해 보인다
WALL_SHADE = (0.55, 0.45, 0.36)       # 그늘진 벽이 어두워지는 정도 (BGR): 붉은 쪽을 덜 어둡게 해 따뜻하다
INK, SHADE = (24, 56, 80), 0.44         # 벽 그림자의 색(BGR)과 가장 짙은 곳


def sun(strength=3.1):
    """왼쪽 앞 위에서 드는 해. 벽의 그림자는 오른쪽 아래로 진다 (상세 화면과 같은 쪽)."""
    a, e = math.radians(60), math.radians(30)
    d = Vector((math.cos(e) * math.cos(a), math.cos(e) * math.sin(a), -math.sin(e)))
    light("SUN", tuple(-d * 500), (0, 0, 0), strength, 0.085, (1, 0.965, 0.92))
    light("AREA", (-150, -160, 120), (0, 8, 0), 20000, 120)
    world(0.30)


def stage(frame, u=U, scale=SCALE):
    left, right, above, below = frame
    sc = reset()
    w, h = round((left + right) * scale), round((above + below) * scale)
    camera(sc, w, h, u * scale, DIST, EYE, above * scale)
    sc.camera.data.shift_x = (w / 2 - left * scale) / w
    return sc


def slab(x0, x1, thick, seed):
    """켜가 서로 다른 돌 한 덩어리. 모서리는 손으로 갈아 둥글다."""
    xs = np.linspace(x0, x1, max(int((x1 - x0) / 1.2), 2))
    v = [(x, y, z) for x in xs for y, z in ((0, -thick), (0, 0), (DEPTH, 0), (DEPTH, -thick))]
    n = len(xs)
    f = [(4 * i + j, 4 * i + (j + 1) % 4, 4 * i + 4 + (j + 1) % 4, 4 * i + 4 + j) for i in range(n - 1) for j in range(4)]
    f += [(3, 2, 1, 0), tuple(4 * (n - 1) + j for j in range(4))]
    mat = travertine()
    # 돌마다 다른 켜가 보이게 무늬의 자리를 옮긴다
    nt = mat.node_tree
    for node in nt.nodes:
        if node.type == "TEX_COORD":
            shift = nt.nodes.new("ShaderNodeVectorMath")
            shift.inputs[1].default_value = (seed * 37.0, seed * 5.0, seed * 11.0)
            old = [l.to_socket for l in node.outputs["Object"].links]
            nt.links.new(node.outputs["Object"], shift.inputs[0])
            for s in old:
                nt.links.new(shift.outputs[0], s)
    ob = eased(mesh_object("stone", v, f, mat, smooth=False), 0.07, 4 + seed)
    b = ob.modifiers.new("b", "BEVEL")
    b.width, b.segments, b.limit_method, b.angle_limit = 0.30, 5, "ANGLE", 0.9
    return ob


def wall_catcher():
    catcher((-300, DEPTH, -200), (300, DEPTH + 2, 200))


def faded(img, left=0, right=0, top=0, bottom=0):
    """그림자가 그림 끝에서 뚝 잘리지 않게 가장자리를 녹인다 (px)."""
    a = img[..., 3].astype(np.float32)
    h, w = a.shape
    for n, axis, flip in ((left, 1, False), (right, 1, True), (top, 0, False), (bottom, 0, True)):
        if n:
            size = w if axis else h
            r = np.clip(np.arange(size) / n, 0, 1)
            r = r[::-1] if flip else r
            a *= r[None, :] if axis else r[:, None]
    out = img.copy()
    out[..., 3] = a.astype(np.uint8)
    return out


def softened(img, solid):
    """돌([solid] 은 돌만 찍은 알파)은 그대로 두고 벽 그림자만 따뜻하고 옅게. 돌에서 멀어질수록 더 옅다."""
    own, all_ = (i[..., 3].astype(np.float32) / 255 for i in (solid, img))
    cast = np.clip((all_ - own) / np.maximum(1 - own, 1e-3), 0, 1) * (own < 0.99)
    cast = np.clip((cast - 0.04) / 0.96, 0, 1)      # 벽 전체에 옅게 깔린 그늘은 그림의 네모난 끝을 드러낸다
    rows = np.where(own.max(1) > 0.5)[0]
    down = np.clip((np.arange(own.shape[0]) - rows[-1]) / (own.shape[0] - rows[-1]), 0, 1)
    cast *= SHADE * (1 - 0.45 * down)[:, None]
    out = own + cast * (1 - own)
    ink = np.array(INK, np.float32)
    rgb = (np.clip(solid[..., :3] * np.array(WARM, np.float32), 0, 255) * own[..., None] + ink * (cast * (1 - own))[..., None]) / np.maximum(out, 1e-6)[..., None]
    return np.dstack([rgb, out * 255]).clip(0, 255).astype(np.uint8)


def lit_slab(tmp, name, frame, build, u=U, scale=SCALE):
    """돌만, 그리고 벽의 그림자까지 두 번 찍어 합친다."""
    layers = []
    for cast in (False, True):
        sc = stage(frame, u, scale)
        build()
        wall_catcher() if cast else unseen(box("wall", (-300, DEPTH, -200), (300, DEPTH + 2, 200), plain("wall", (0.84, 0.83, 0.81), 1), 0))
        sun()
        layers.append(shoot(sc, f"{tmp}/{name}_{int(cast)}.png", 64 if cast else 160))
    return softened(layers[1], layers[0])


def stone(tmp):
    # 화면 밖으로 넉넉히 길게 두어야 그림자의 다른 쪽 끝이 그림에 들어오지 않는다
    img = lit_slab(tmp, "right", STONE, lambda: slab(0, 90, THICK / U, 1))
    save(ARCHIVE, "archive_stone_right.webp", faded(img, bottom=30), 90)


def ledge(tmp):
    w, above, below = LEDGE
    img = lit_slab(tmp, "ledge", (w / 2, w / 2, above, below), lambda: slab(-80, 80, LEDGE_THICK / LEDGE_U, 3), LEDGE_U, 2.25)
    save(ARCHIVE, "archive_ledge.webp", faded(img, bottom=60), 90)


def jar_shadows(tmp):
    for beads, height in JARS.items():
        sc = stage(SHADOW, scale=1.5)
        k = height / U / JAR_H
        for ob in (lathe("glass", [(r * JAR_H, h * JAR_H) for r, h in JAR] + [(0.001, JAR_H)], veil("glass", 0.80), 64),
                   lathe("foot", [(0.001, 0.05), (6.2, 0.05), (6.5, 0.5), (0.001, 1.1)], veil("foot", 0.55), 64)):
            ob.visible_camera = False
            ob.location, ob.scale = (0, JAR_Y, 0), (k,) * 3
        catcher((-60, 0, -1), (60, DEPTH, 0))
        wall_catcher()
        sun()
        a = shoot(sc, f"{tmp}/shadow_{beads}.png", 240)[..., 3].astype(np.float32)
        a = np.clip(cv2.GaussianBlur(a, (0, 0), 1.2) - 18, 0, 128) * 1.08
        img = np.dstack([np.full((*a.shape, 3), INK, np.float32), a * 0.9]).astype(np.uint8)
        save(ARCHIVE, f"archive_jar_shadow_{beads}.webp", faded(img, right=20, left=10, bottom=8), 88)


def floor_sun():
    """흰 바닥에 세운 병을 비추는 해. 그림자가 옆 병까지 가지 않게 높이 든다."""
    a, e = math.radians(48), math.radians(60)
    d = Vector((math.cos(e) * math.cos(a), math.cos(e) * math.sin(a), -math.sin(e)))
    light("SUN", tuple(-d * 500), (0, 0, 0), 3.1, 0.10, (1, 0.965, 0.92))
    light("AREA", (-150, -160, 120), (0, 8, 0), 20000, 120)
    world(0.30)


def floor_shadow(tmp):
    """벽 없이 흰 바닥에만 진 병 그림자. 어느 크기의 병이든 병 높이에 맞춰 줄여 쓴다."""
    sc = stage(FLOOR, scale=1.5)
    k = JARS[100] / U / JAR_H
    for ob in (lathe("glass", [(r * JAR_H, h * JAR_H) for r, h in JAR] + [(0.001, JAR_H)], veil("glass", 0.80), 64),
               lathe("foot", [(0.001, 0.05), (6.2, 0.05), (6.5, 0.5), (0.001, 1.1)], veil("foot", 0.45), 64)):
        ob.visible_camera = False
        ob.location, ob.scale = (0, 6.24, 0), (k,) * 3
    catcher((-300, -60, -1), (300, 400, 0))
    floor_sun()
    a = shoot(sc, f"{tmp}/floor.png", 240)[..., 3].astype(np.float32)
    a = np.clip(cv2.GaussianBlur(a, (0, 0), 1.6) - 14, 0, 150)
    img = np.dstack([np.full((*a.shape, 3), INK, np.float32), a]).astype(np.uint8)
    save(ARCHIVE, "archive_floor_shadow.webp", faded(img, right=30, left=10, top=12, bottom=8), 90)


def bead(tmp):
    sc = stage(BEAD, scale=4)
    r = 1.45
    bpy.ops.mesh.primitive_uv_sphere_add(radius=r, segments=96, ring_count=48, location=(0, 4.5, r), rotation=(0.5, 0.3, 0.9))
    bpy.ops.object.shade_smooth()
    bpy.context.object.data.materials.append(timber("bead", 62, axis="x", ring=0.6, core=(5, 1), dye=(1.04, 0.96, 0.86), rough=0.36))
    catcher((-60, 0, -1), (60, DEPTH, 0))
    wall_catcher()
    sun()
    save(ARCHIVE, "archive_bead.webp", shoot(sc, f"{tmp}/bead.png", 160), 92)


def quiet(img):
    """앱의 바탕은 흰색이다. 햇살이 든 곳은 순백으로 두고 그늘과 흙손 자국만 아주 옅게 남긴다."""
    v = img.astype(np.float32).mean(2)
    dark = np.clip(1 - v / np.percentile(v, 70), 0, 1)[..., None]
    # 머리줄과 그 아래는 순백이다. 지나가는 병이 머리줄의 흰색으로 스며든다 (앱의 UnderHeader)
    dark = dark * np.clip((np.arange(v.shape[0]) - 200) / 400, 0, 1)[:, None, None]
    v = 255 * (1 - dark * np.array(WALL_SHADE, np.float32) * 0.42)
    return (v + np.random.default_rng(1).uniform(-0.4, 0.4, v.shape)).clip(0, 255).astype(np.uint8)


def wall(tmp):
    """창 너머로 든 햇살이 벽을 비스듬히 스친다. 움직이지 않는 바탕이라 경계는 아주 흐리게 둔다."""
    sc = stage((206, 206, 460, 460), scale=1.5)
    sc.render.film_transparent = False
    box("wall", (-300, DEPTH, -200), (300, DEPTH + 2, 200), plaster(), 0)
    a, e = math.radians(60), math.radians(30)
    d = Vector((math.cos(e) * math.cos(a), math.cos(e) * math.sin(a), -math.sin(e)))
    light("SUN", tuple(-d * 500), (0, 0, 0), 2.6, 0.16, (1, 0.955, 0.90))
    light("AREA", (-150, -160, 120), (0, 8, 0), 60000, 160)
    world(0.42)
    side, black = d.cross(Vector((0, 0, 1))).normalized(), plain("black", (0, 0, 0), 1)
    up = side.cross(d).normalized()
    slope = (side * 0.80 + up * 0.60).normalized()
    across = d.cross(slope).normalized()
    for at in (-46, 44):
        c = Vector((0, DEPTH, 0)) - d * 120 + across * at
        ob = mesh_object("shade", [tuple(c + slope * i * 300 + across * j * 13) for i, j in ((-1, -1), (1, -1), (1, 1), (-1, 1))], [(0, 1, 2, 3)], black, smooth=False)
        for ray in ("camera", "glossy", "transmission", "diffuse"):
            setattr(ob, "visible_" + ray, False)
    save(ARCHIVE, "archive_wall.webp", quiet(shoot(sc, f"{tmp}/wall.png", 64)[..., :3]), 90)


if __name__ == "__main__":
    folder, wanted = sys.argv[1], [a for a in sys.argv[2:] if not a.startswith("-")]
    os.makedirs(folder, exist_ok=True)
    jobs = {"wall": wall, "stone": stone, "ledge": ledge,
            "shadows": jar_shadows, "bead": bead, "floor": floor_shadow}
    for key, job in jobs.items():
        if not wanted or key in wanted:
            job(folder)
