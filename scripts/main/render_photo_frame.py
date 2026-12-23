"""사진을 넣는 작은 스탠드 액자를 3D 로 만들어 실사 렌더링한다 (Blender Cycles, 2026-12-23).

  photo_frame.webp         메인 맨 위 선반에 선 액자 (살짝 틀어 세운 모습)
  photo_frame_large.webp   액자 화면의 큰 액자 (정면)
  frame_print.webp         사진을 넣기 전에 들어 있는 그림: 청자색 원과, 더하기가 찍힌 붉은 흙빛 점

액자 그림은 사진 자리가 비어 있고(투명) 틀이 드리운 그늘과 유리에 비친 빛만 남아 있다. 앱이 사진을 먼저 그리고 그 위에 얹는다.
사진 자리의 세 모서리는 실행할 때 출력한다 → ShelfFrame.kt · FrameStage.kt 의 FrameOpening 에 적는다.
사진·AI 그림은 쓰지 않는다. 빛은 다른 소품과 같은 왼쪽 위 창.
사용: python scripts/main/render_photo_frame.py <임시폴더> [small|large|print ...] [--quick]   (저장소 루트에서)
"""
import math
import os
import sys

import bpy  # noqa: F401  (mathutils 보다 먼저)
import cv2
import numpy as np
from mathutils import Matrix, Vector

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from render_props import CM, LIST, camera, save, shade_only  # noqa: E402
from render_room import add, box, catcher, light, mesh_object, oak, over, plain, reset, shoot, world  # noqa: E402

CORE = "core/designsystem/src/main/res/drawable-nodpi"
FRAME = "feature/photo-frame/src/main/res/drawable-nodpi"
OPEN_W, OPEN_H, RIM, DEPTH = 15.2, 19.0, 1.55, 1.7       # 사진 자리 4:5, 틀 폭, 두께 (cm)
INSET = 0.55                                              # 사진이 틀 앞면에서 들어간 깊이


def stained(name, axis, seed):
    """갈색으로 물들인 참나무: 다이어리 표지보다 밝고 환한 밤색."""
    m = oak(name, axis, seed, rough=0.36)
    nt = m.node_tree
    b = next(n for n in nt.nodes if n.type == "BSDF_PRINCIPLED")
    old = b.inputs["Base Color"].links[0].from_socket
    dyed = add(nt, "ShaderNodeVectorMath", {0: old, 1: (0.66, 0.475, 0.45)}, operation="MULTIPLY").outputs[0]
    nt.links.new(dyed, b.inputs["Base Color"])
    b.inputs["Coat Weight"].default_value, b.inputs["Coat Roughness"].default_value = 0.35, 0.22
    return m


def rail(name, a, b, inward, mat):
    """모서리를 45°로 맞춘 틀 하나. a→b 는 바깥 모서리, inward 는 안쪽 방향. 안쪽 앞 모서리를 비스듬히 깎았다."""
    a, b, n = Vector(a), Vector(b), Vector(inward)
    d = (b - a).normalized()
    section = [(0, DEPTH), (0, 0.16), (0.16, 0), (RIM - 0.42, 0), (RIM, 0.30), (RIM, DEPTH)]       # (안쪽으로, 뒤로)
    vs = []
    for end, sign in ((a, 1), (b, -1)):
        for (u, y) in section:
            p = end + n * u + d * u * sign
            vs.append((p.x, y, p.z))
    k = len(section)
    ob = mesh_object(name, vs, [(i, i + 1, k + i + 1, k + i) for i in range(k - 1)], mat, smooth=False)
    return ob


def frame_mesh():
    w, h = OPEN_W / 2 + RIM, OPEN_H + RIM * 2
    up, side = stained("side", "z", 41), stained("rail", "x", 17)
    return [rail("l", (-w, 0, 0), (-w, 0, h), (1, 0, 0), up), rail("r", (w, 0, h), (w, 0, 0), (-1, 0, 0), up),
            rail("t", (-w, 0, h), (w, 0, h), (0, 0, -1), side), rail("b", (w, 0, 0), (-w, 0, 0), (0, 0, 1), side)]


def corners():
    x, z = OPEN_W / 2, RIM
    return [Vector((-x, INSET, z + OPEN_H)), Vector((x, INSET, z + OPEN_H)), Vector((x, INSET, z)), Vector((-x, INSET, z))]


def build(kind, w, h, scale, dist, height, front_y, pose, wall, shelf):
    """kind: frame 액자만 / cast 벽·판자의 그림자 / lip 사진 면에 지는 틀 그늘."""
    sc = reset()
    camera(sc, w, h, scale, dist, height, front_y)
    parts = frame_mesh()
    if shelf and kind == "cast":     # 뒤에서 받치는 다리: 앞에서는 가려지고 그림자만 보인다
        back = plain("back", (0.16, 0.10, 0.06), 0.8)
        parts.append(box("leg", (-2.2, DEPTH + 0.1, 0.0), (2.2, DEPTH + 0.5, 15), back, 0.1))
        parts[-1].matrix_basis = Matrix.Translation((0, 6.2, 0)) @ Matrix.Rotation(math.radians(24), 4, "X")
    if kind != "frame":
        photo = box("photo", (-OPEN_W / 2 - 0.4, INSET, RIM - 0.4), (OPEN_W / 2 + 0.4, INSET + 0.1, RIM + OPEN_H + 0.4), plain("photo", (0.6, 0.6, 0.6), 1), 0)
        photo.is_shadow_catcher = kind == "lip"
        parts.append(photo)
    for p in parts:
        p.matrix_world = pose @ p.matrix_basis
    if kind == "cast":
        if shelf:
            catcher((-200, -7.5, -1), (200, wall, 0))
        catcher((-200, wall, 0 if shelf else -200), (200, wall + 1, 200))
    world(0.80)
    light("AREA", (-300, -230, 330), (0, 0, 10), 520000, 110)
    return sc


def compose(tmp, name, folder, w, h, scale, dist, height, front_y, pose, wall, shelf, shade, quality):
    args = (w, h, scale, dist, height, front_y, pose, wall, shelf)
    img = {k: shoot(build(k, *args), f"{tmp}/{name}_{k}.png", 160 if k == "frame" else 96) for k in ("frame", "cast", "lip")}
    # 사진 자리의 네 모서리를 카메라로 옮긴다
    focal = scale * dist
    pts = []
    for c in corners():
        p = pose @ c
        pts.append((w / 2 + focal * p.x / (dist + p.y), front_y - focal * height / dist - focal * (p.z - height) / (dist + p.y)))
    hole = np.zeros((h, w), np.uint8)
    cv2.fillConvexPoly(hole, np.round(np.array(pts) * 16).astype(np.int32), 255, cv2.LINE_AA, 4)
    inside = hole.astype(np.float32)[..., None] / 255
    below = shade_only(img["cast"], shade, 0.10, (10 * w / 110, 6 * h / 92)).astype(np.float32)
    lip = img["lip"][..., 3:].astype(np.float32) / 255
    lip = np.clip((lip - 0.10) / 0.90, 0, 1) * 0.85
    # 유리에 비친 창빛: 왼쪽 위에서 비스듬히 두 줄
    ys, xs = np.mgrid[0:h, 0:w].astype(np.float32)
    (x0, y0), (x1, _), _, (_, y1) = pts
    t = (xs - x0) / (x1 - x0) + (ys - y0) / (y1 - y0) * 0.62
    band = lambda c, r: np.clip(1 - np.abs(t - c) / r, 0, 1) ** 0.6
    shine = cv2.GaussianBlur((band(0.42, 0.17) * 0.13 + band(0.74, 0.05) * 0.09) * np.clip(1.15 - (ys - y0) / (y1 - y0) * 0.7, 0, 1), (0, 0), w / 260)[..., None]
    a = 1 - (1 - lip) * (1 - shine)
    glass = np.dstack([np.repeat(shine * (1 - lip) / np.maximum(a, 1e-4) * 255, 3, 2), a * 255])
    under = below * (1 - inside) + glass * inside
    save(folder, f"{name}.webp", over(img["frame"], np.clip(under, 0, 255).astype(np.uint8)), quality)
    print(name, "FrameOpening", [(round(x / w, 4), round(y / h, 4)) for x, y in (pts[0], pts[1], pts[3])], flush=True)


def small(tmp):
    """110×92dp. 액자 밑이 아래에서 22dp."""
    s = 4
    pose = Matrix.Translation((0, 0, 0)) @ Matrix.Rotation(math.radians(13), 4, "Z") @ Matrix.Rotation(math.radians(-9), 4, "X")
    compose(tmp, "photo_frame", LIST, 110 * s, 92 * s, s * CM, 1650, 440, 70 * s, pose, 13.0, True, 0.40, 93)


def large(tmp):
    """360×440dp, 1cm = 17dp. 벽에 바로 기댄 정면 모습."""
    s = 2.6
    w, h = round(360 * s), round(440 * s)
    k = 17 * s
    tall = (OPEN_H + RIM * 2) * k
    compose(tmp, "photo_frame_large", FRAME, w, h, k, 900, (OPEN_H + RIM * 2) / 2, (h + tall) / 2 - 14 * s, Matrix.Identity(4), 2.6, False, 0.55, 92)


def print_(_tmp):
    """빈 액자에 들어 있는 그림. 두꺼운 종이에 찍은 실크스크린처럼 결이 있다."""
    w, h, z = 480, 600, 2
    rng = np.random.default_rng(3)
    n = lambda k: cv2.resize(rng.normal(0, 1, (h * z // k + 2, w * z // k + 2)).astype(np.float32), (w * z, h * z), interpolation=cv2.INTER_CUBIC)
    grain, blot = n(2) * 0.6 + n(5) * 0.4, n(90) * 0.7 + n(34) * 0.3
    img = np.array([222, 233, 238], np.float32) + grain[..., None] * 2.2 + blot[..., None] * 1.0
    ys, xs = np.mgrid[0:h * z, 0:w * z].astype(np.float32) / z

    def disc(cx, cy, r, color, ink):
        nonlocal img
        d = np.hypot(xs - cx, ys - cy) + blot * 0.7 + grain * 0.35
        a = np.clip((r - d) * 1.4 + 0.5, 0, 1) * np.clip(0.96 - np.clip(grain, 0, 3) * 0.035, 0, 1)
        img = img * (1 - a[..., None]) + (np.array(color[::-1], np.float32) + blot[..., None] * ink) * a[..., None]

    disc(218, 232, 132, (120, 150, 137), 5.0)
    disc(352, 432, 50, (178, 100, 76), 3.0)
    for (dx, dy) in ((20, 3.0), (3.0, 20)):                 # 점 안의 더하기
        a = np.clip((dx - np.abs(xs - 352)) * 2, 0, 1) * np.clip((dy - np.abs(ys - 432)) * 2, 0, 1)
        img = img * (1 - a[..., None]) + np.array([232, 241, 246], np.float32) * a[..., None]
    img = cv2.resize(np.clip(img, 0, 255).astype(np.uint8), (w, h), interpolation=cv2.INTER_AREA)
    save(CORE, "frame_print.webp", img, 88)


JOBS = {"small": small, "large": large, "print": print_}

if __name__ == "__main__":
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    for one in [a for a in sys.argv[2:] if not a.startswith("--")] or JOBS:
        JOBS[one](folder)
