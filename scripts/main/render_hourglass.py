"""선반 위의 모래시계를 3D 로 만들어 렌더링한다 (Blender Cycles, 2026-12-26). 재질·도우미는 render_props.py 것을 쓴다.

  hourglass_<시간대>.webp   60×75dp. 하루가 지날수록 위의 모래가 아래로 내려간다 (morning·noon·evening·dusk·night)

사진 속 제품을 옮기지 않았다: 뼈대 없는 통유리 모래시계라는 흔한 모양에 비율을 새로 잡았다.
유리는 흰 벽과 검은 벽 앞에서 한 번씩 찍어 투과와 반사를 따로 얻는다. 그래서 어떤 색의 벽 앞에 놓아도 뒤가 비친다.
모래는 부피로 높이를 정한다: 위에서 줄어든 만큼 아래에 쌓인다.
사용: python3 scripts/main/render_hourglass.py <임시폴더> [시간대 ...]   (저장소 루트에서)
"""
import math
import os
import sys

import bpy
import cv2
import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from render_props import CM, CORE, camera, save, shade_only, unseen  # noqa: E402
from render_room import (  # noqa: E402
    add, box, catcher, glass, light, material, math_node, mesh_object, plain, ramp, reset, shoot, world)

SCALE = 6.0                       # 1dp = 6px
W_DP, H_DP, FRONT_DP = 60, 92, 20  # 그림 크기와, 판자 앞 모서리(y=0, z=0)가 그림 아래에서 떨어진 거리
CROP_BOTTOM = 17                  # 아래 빈 곳을 잘라 60×75dp 로 만든다
SAND_LEFT = {"morning": 0.90, "noon": 0.62, "evening": 0.30, "dusk": 0.17, "night": 0.06}

# 모양 (cm): 전체 높이, 몸통 반지름, 목 반지름, 유리 두께, 목에서 몸통까지, 끝 모서리의 둥글기
H, R, NECK, WALL, FLARE, END = 25.0, 5.3, 0.62, 0.24, 5.2, 1.5
CENTRE = (0, 8.0)
HEAP = 0.52                       # 쌓인 모래의 기울기
DIP = 0.42                        # 빠지는 모래 윗면이 파이는 기울기


def outer(d):
    """목에서 [d] 만큼 떨어진 곳의 바깥 반지름."""
    if d < FLARE:
        return NECK + (R - NECK) * math.sin(math.pi / 2 * d / FLARE) ** 1.35
    e = H / 2 - d
    if e < END:
        return R - END + math.sqrt(max(0, END ** 2 - (END - e) ** 2))
    return R


def inner(d):
    return max(0.16, outer(d) - WALL if d < H / 2 - WALL else 0)


PROFILE = np.r_[np.linspace(0, FLARE, 40), np.linspace(FLARE + .3, H / 2 - END, 12),
                H / 2 - END + END * np.sin(np.linspace(0.05, math.pi / 2, 18))]


def volume(a, b, n=400):
    return sum(math.pi * inner(x) ** 2 for x in np.linspace(a, b, n)) * (b - a) / n


FULL = volume(0, H / 2 - WALL) * 0.56


def bisect(lo, hi, enough):
    for _ in range(50):
        m = (lo + hi) / 2
        lo, hi = (lo, m) if enough(m) else (m, hi)
    return m


def upper_level(v):
    """위 칸에 부피 [v] 가 남았을 때 모래 가장자리의 높이 (목에서)."""
    return bisect(0.2, H / 2 - WALL, lambda m: volume(0, m) - math.pi * inner(m) ** 3 * DIP / 3 >= v)


def lower_level(v):
    """아래 칸에 부피 [v] 가 쌓였을 때 벽에 닿는 높이 (바닥에서). 꼭대기는 이보다 HEAP × 반지름만큼 높다."""
    z = np.linspace(0, H / 2 - 0.4, 500)

    def filled(m):
        total = 0
        for q in z:
            wall = inner(H / 2 - WALL - q) if q < H / 2 - WALL - 0.01 else 0
            r = max(0, min(wall, (m + HEAP * (R - WALL) - q) / HEAP)) if q > m else wall
            total += math.pi * r * r * (z[1] - z[0])
        return total
    return bisect(-3.0, H / 2 - FLARE, lambda m: filled(m) >= v)


def turned(name, points, mat, n=96):
    """(반지름, 높이) 옆선을 돌려 만든 그릇."""
    cx, cy = CENTRE
    v = [(cx + r * math.cos(2 * math.pi * i / n), cy + r * math.sin(2 * math.pi * i / n), z) for r, z in points for i in range(n)]
    f = [(a * n + i, a * n + (i + 1) % n, (a + 1) * n + (i + 1) % n, (a + 1) * n + i) for a in range(len(points) - 1) for i in range(n)]
    return mesh_object(name, v, f, mat)


def sand():
    m, nt, out = material("sand")
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    n = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 14.0, "Detail": 3.0, "Roughness": 0.7}).outputs[0]
    col = ramp(nt, n, [(0.30, (0.018, 0.011, 0.007)), (0.52, (0.055, 0.034, 0.022)), (0.74, (0.16, 0.105, 0.07))])
    b = add(nt, "ShaderNodeBump", {"Strength": 0.5, "Distance": 0.05, "Height": n}).outputs[0]
    q = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": col, "Normal": b, "Roughness": 0.85, "Specular IOR Level": 0.25})
    nt.links.new(q.outputs[0], out.inputs[0])
    return m


def shell():
    """모래가 없는 유리."""
    mid = H / 2
    clear = glass("glass", tint=(0.985, 0.992, 0.99))
    outside = [(outer(d), mid - d) for d in PROFILE[::-1]] + [(outer(d), mid + d) for d in PROFILE[1:]]
    turned("out", [(0, 0.10), (R - END - 0.6, 0.10), (R - END, 0)] + outside[1:] + [(0, H)], clear)
    near = [d for d in PROFILE if d < H / 2 - 0.55]
    fit = lambda d: inner(d) * (1 if d < H / 2 - 1.0 else 0.9)
    turned("in", [(0, H - WALL - 0.2)] + [(fit(d), mid + d) for d in near[:0:-1]] + [(fit(d), mid - d) for d in near] + [(0, WALL + 0.35)], clear)


def build(left):
    """위 칸에 모래가 [left] 만큼 남은 모래시계."""
    shell()
    mid = H / 2
    grain, gap = sand(), 0.05
    level = upper_level(FULL * left)
    r = inner(level) - gap
    turned("upper", [(0, mid - 0.3)] + [(max(0.1, inner(d) - gap), mid + d) for d in np.linspace(0, level, 40)]
           + [(r * (1 - t), mid + level - DIP * r * t ** 1.25) for t in np.linspace(0.04, 1, 20)], grain)
    m = lower_level(FULL * (1.10 - left))
    reach = R - WALL
    base = max(m, 0.36)
    foot = min(inner(H / 2 - WALL - base) - gap, (m + HEAP * reach - base) / HEAP)
    side = [(max(0, inner(H / 2 - WALL - q) - gap) * (1 if q > 1 else 0.9), WALL + q) for q in np.linspace(0.36, m, 30)] if m > 0.4 else [(foot, WALL + base)]
    top = [(foot * (1 - t), WALL + m + HEAP * reach - HEAP * math.sqrt((foot * (1 - t)) ** 2 + 0.35)) for t in np.linspace(0.03, 1, 24)]
    turned("lower", [(0, WALL + 0.36)] + side + top, grain)
    turned("stream", [(0.055, top[-1][1]), (0.055, mid)], grain, 12)


def room_light():
    """물건에는 고른 빛, 유리에 비치는 것은 어두운 방과 세로로 긴 창 둘."""
    world(0.62)
    nt = bpy.context.scene.world.node_tree
    bg = next(n for n in nt.nodes if n.type == "BACKGROUND")
    glossy = add(nt, "ShaderNodeLightPath").outputs["Is Glossy Ray"]
    z = add(nt, "ShaderNodeSeparateXYZ", {0: add(nt, "ShaderNodeTexCoord").outputs["Generated"]}).outputs[2]
    up = math_node(nt, "MAXIMUM", math_node(nt, "MULTIPLY", z, 0.40), 0.05)
    k = math_node(nt, "ADD", math_node(nt, "MULTIPLY", math_node(nt, "SUBTRACT", 1.0, glossy), 0.62), math_node(nt, "MULTIPLY", glossy, up))
    nt.links.new(k, bg.inputs[1])
    for x, y, z, w, h, e in ((-46, -52, 16, 7, 46, 2600), (60, -20, 14, 3, 40, 700)):
        lamp = light("AREA", (x, y, z), (0, 8, z), e, w)
        lamp.data.shape, lamp.data.size_y, lamp.visible_diffuse = "RECTANGLE", h, False


def glow(v):
    m, nt, out = material("backdrop")
    nt.links.new(add(nt, "ShaderNodeEmission", {"Color": (v, v, v, 1), "Strength": 1.0}).outputs[0], out.inputs[0])
    return m


def layer(tmp, name, kind, left):
    k = SCALE * CM
    w, h = round(W_DP * SCALE), round(H_DP * SCALE)
    sc = reset()
    sc.cycles.max_bounces = sc.cycles.transmission_bounces = 24
    sc.cycles.seed = 3
    camera(sc, w, h, k, 640, 172, h - FRONT_DP * SCALE)
    build(left)
    if kind == "shadow":
        for o in list(bpy.context.scene.objects):
            if o.type == "MESH":
                o.visible_camera = False
        catcher((-300, -1.6, -3.2), (300, 17, 0))
        catcher((-300, 17, -80), (300, 18, 120))
        world(0.62)
    else:
        unseen(box("shelf", (-120, -1.6, -3), (120, 17, -0.02), plain("shelf", (0.62, 0.44, 0.27), 0.6), 0))
        box("wall", (-8.6, 16.9, -60), (8.6, 17.0, 60), glow(1.0 if kind == "white" else 0.0), 0)
        for x in (-11.2, 11.2):
            unseen(box("edge", (x - 2.4, 16, -10), (x + 2.4, 17, 60), plain("dark", (0.10, 0.10, 0.105), 1), 0))
        room_light()
    light("AREA", (-250, -230, 330), (0, 0, 0), 400000, 90)
    return shoot(sc, f"{tmp}/{name}_{kind}.png", 60 if kind == "shadow" else 220).astype(np.float32)


def clear_picture(white, black, shade, half_width):
    """흰 벽과 검은 벽 앞에서 찍은 두 장으로 뒤가 비치는 그림을 만든다. [half_width] 밖은 유리가 없는 곳이다 (px)."""
    linear = lambda x: np.where(x / 255 <= 0.04045, x / 255 / 12.92, ((x / 255 + 0.055) / 1.055) ** 2.4)
    back = linear(black[..., :3])
    through = np.clip(linear(white[..., :3]) - back, 0, 1)
    through[through > 0.985] = 1
    beside = np.abs(np.arange(white.shape[1]) - white.shape[1] / 2) > half_width
    through[:, beside], back[:, beside] = 1, 0
    # 흰 벽 위에서 보이는 색이 그대로 나오도록 투명도와 색을 정한다
    alpha = 1 - (1 - shade) * through.mean(2, keepdims=True) ** (1 / 2.2)
    seen = np.clip((1 - shade) ** 2.2 * through + back, 0, 1) ** (1 / 2.2)
    colour = np.clip((seen - (1 - alpha)) / np.maximum(alpha, 1e-3), 0, 1)
    return (np.dstack([colour, alpha]) * 255 + 0.5).astype(np.uint8)


def hourglass(tmp, part, left):
    white, black, shadow = (layer(tmp, part, k, left) for k in ("white", "black", "shadow"))
    shade = shade_only(shadow.astype(np.uint8), 0.62, 0.10, (60, 50))[..., 3:].astype(np.float32) / 255
    img = clear_picture(white, black, shade, R * 1.007 * SCALE * CM)
    save(CORE, f"hourglass_{part}.webp", img[:-round(CROP_BOTTOM * SCALE)], 94)


if __name__ == "__main__":
    folder, wanted = sys.argv[1], sys.argv[2:]
    os.makedirs(folder, exist_ok=True)
    for key, amount in SAND_LEFT.items():
        if not wanted or key in wanted:
            hourglass(folder, key, amount)
