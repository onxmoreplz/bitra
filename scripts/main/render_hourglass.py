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
SHELF_FILL = 0.85                 # 선반의 모래시계에 담는 모래 (한 시간어치에 대한 비율)
SAND_LEFT = {"full": 1.0, "three_quarters": 0.75, "half": 0.5, "quarter": 0.25, "empty": 0.0}

# 모양 (cm): 전체 높이, 가장 불룩한 곳의 반지름, 유리 두께. 앱의 GlassShape.kt 와 같아야 한다.
# 목에는 두꺼운 유리 고리가 있고, 그 위아래로 물방울처럼 불룩해졌다가 납작한 끝으로 오므라든다.
H, R, WALL = 25.0, 5.5, 0.17
COLLAR, RING, BORE = 0.55, 0.86, 0.15   # 고리의 반높이, 바깥 반지름, 가장 좁은 구멍
BELLY, CURVE = 8.0, 5.5                 # 목에서 불룩한 곳까지, 거기서 끝으로 오므라드는 타원의 반길이
SWELL = 1.06
CENTRE = (0, 8.0)
HEAP = 0.52                       # 쌓인 모래의 기울기
DIP = 0.42                        # 빠지는 모래 윗면이 파이는 기울기
FLOOR = 0.36                      # 아래 모래의 바닥 (유리 두께 위)
INK = 0.10                        # 유리 옆선의 밝기
FILL = 0.62                       # 한 칸을 이만큼 채우면 한 시간


def outer(d):
    """목에서 [d] 만큼 떨어진 곳의 바깥 반지름."""
    if d < COLLAR:
        return RING - 0.07 * (1 - (d / COLLAR) ** 2)
    if d < BELLY:
        return RING + (R - RING) * math.sin(math.pi / 2 * ((d - COLLAR) / (BELLY - COLLAR)) ** SWELL)
    return R * math.sqrt(1 - ((d - BELLY) / CURVE) ** 2)


def inner(d):
    if d < COLLAR:
        return BORE + (RING - WALL - BORE) * (d / COLLAR) ** 1.6
    return outer(d) - WALL


PROFILE = np.r_[np.linspace(0, COLLAR, 9), np.linspace(COLLAR + 0.04, BELLY, 48), np.linspace(BELLY + 0.15, H / 2 - 0.06, 40)]


def volume(a, b, n=400):
    return sum(math.pi * inner(x) ** 2 for x in np.linspace(a, b, n)) * (b - a) / n


FULL = volume(0, H / 2 - WALL) * FILL


def bisect(lo, hi, enough):
    for _ in range(50):
        m = (lo + hi) / 2
        lo, hi = (lo, m) if enough(m) else (m, hi)
    return m


def upper_level(v):
    """위 칸에 부피 [v] 가 남았을 때 모래 가장자리의 높이 (목에서)."""
    return bisect(0.2, H / 2 - WALL, lambda m: volume(0, m) - math.pi * inner(m) ** 3 * DIP / 3 >= v)


def heap_radius(m, q):
    """[q] 높이에서 더미의 반지름: 유리벽과 비탈 가운데 안쪽 것. [m] 은 비탈을 가장 불룩한 반지름까지 이었을 때의 높이다."""
    return max(0, min(inner(H / 2 - WALL - q), (m - q) / HEAP + R - WALL))


def lower_level(v):
    """아래 칸에 부피 [v] 가 쌓였을 때의 [m] ([heap_radius])."""
    z = np.linspace(FLOOR, H / 2 - WALL, 500)
    return bisect(-3.5, H / 2, lambda m: sum(math.pi * heap_radius(m, q) ** 2 for q in z) * (z[1] - z[0]) >= v)


def heap_top(m, r):
    return max(FLOOR, m + HEAP * (R - WALL - math.sqrt(r * r + 0.35)))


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
    col = ramp(nt, n, [(0.30, (0.010, 0.009, 0.008)), (0.54, (0.026, 0.023, 0.021)), (0.76, (0.17, 0.155, 0.14))])
    b = add(nt, "ShaderNodeBump", {"Strength": 0.5, "Distance": 0.05, "Height": n}).outputs[0]
    q = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": col, "Normal": b, "Roughness": 0.85, "Specular IOR Level": 0.25})
    nt.links.new(q.outputs[0], out.inputs[0])
    return m


def shell():
    """모래가 없는 유리. 위아래 끝은 불어 만든 유리처럼 가운데가 살짝 오목하다."""
    mid = H / 2
    clear = glass("glass", tint=(0.988, 0.994, 0.992))
    rim = outer(PROFILE[-1])
    end = [(0, 0.34), (0.35, 0.28), (0.75, 0.15), (1.2, 0.10), (rim - 0.65, 0.09), (rim - 0.35, 0.0), (rim - 0.12, 0.01)]
    outside = [(outer(d), mid - d) for d in PROFILE[::-1]] + [(outer(d), mid + d) for d in PROFILE[1:]]
    turned("out", end + outside + [(r, H - z) for r, z in end[::-1]], clear)
    near = [d for d in PROFILE if d < mid - WALL - FLOOR]
    cap = [(0, WALL + 0.38), (inner(near[-1]) - 0.35, WALL + 0.33), (inner(near[-1]) - 0.10, WALL + 0.35)]
    turned("in", [(r, H - z) for r, z in cap] + [(inner(d), mid + d) for d in near[:0:-1]] + [(inner(d), mid - d) for d in near] + cap[::-1], clear)


def build(left):
    """위 칸에 모래가 [left] 만큼 남은 모래시계. 0 이면 다 떨어졌다."""
    shell()
    mid = H / 2
    grain, gap = sand(), 0.03
    m = lower_level(FULL * SHELF_FILL * (1 - left))
    hs = np.linspace(FLOOR + 0.02, H / 2, 400)
    rim = next((q for q in hs if heap_radius(m, q) < inner(mid - WALL - q) - 1e-6), FLOOR)
    side = [(heap_radius(m, q) - gap, WALL + q) for q in np.linspace(FLOOR + 0.02, max(rim, FLOOR + 0.03), 30)]
    foot = side[-1][0]
    turned("lower", [(0, WALL + FLOOR + 0.02)] + side + [(foot * (1 - t), WALL + heap_top(m, foot * (1 - t))) for t in np.linspace(0.03, 1, 30)], grain)
    if left <= 0:
        return
    level = upper_level(FULL * SHELF_FILL * left)
    r = inner(level) - gap
    turned("upper", [(0, mid + 0.02)] + [(max(0.05, inner(d) - gap), mid + d) for d in np.linspace(0.02, level, 60)]
           + [(r * (1 - t), mid + level - DIP * r * t ** 1.25) for t in np.linspace(0.04, 1, 20)], grain)
    turned("stream", [(0.055, WALL + heap_top(m, 0)), (0.055, mid)], grain, 12)


def window_light():
    """물건에는 고른 빛, 유리에 비치는 것은 왼쪽 앞의 넓은 창과 오른쪽의 좁은 창."""
    world(0.62)
    nt = bpy.context.scene.world.node_tree
    bg = next(n for n in nt.nodes if n.type == "BACKGROUND")
    glossy = add(nt, "ShaderNodeLightPath").outputs["Is Glossy Ray"]
    even = math_node(nt, "MULTIPLY", math_node(nt, "SUBTRACT", 1.0, glossy), 0.62)
    nt.links.new(math_node(nt, "ADD", even, math_node(nt, "MULTIPLY", glossy, 0.24)), bg.inputs[1])
    for x, y, z, w, h, e in ((-62, -62, 44, 52, 120, 90000), (84, -30, 40, 24, 110, 26000)):
        lamp = light("AREA", (x, y, z), (0, 8, 13), e, w)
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
    elif kind == "sand":
        for o in list(bpy.context.scene.objects):
            o.hide_render = o.type == "MESH" and o.name.split(".")[0] in ("out", "in")
        sc.render.film_transparent = True
        world(0.62)
        return shoot(sc, f"{tmp}/{name}_{kind}.png", 32).astype(np.float32)
    else:
        unseen(box("shelf", (-120, -1.6, -3), (120, 17, -0.02), plain("shelf", (0.62, 0.44, 0.27), 0.6), 0))
        box("wall", (-8.6, 16.9, -60), (8.6, 17.0, 60), glow(1.0 if kind == "white" else 0.0), 0)
        for x in (-11.2, 11.2):
            unseen(box("edge", (x - 2.4, 16, -10), (x + 2.4, 17, 60), plain("dark", (0.22, 0.22, 0.22), 1), 0))
        window_light()
    light("AREA", (-250, -230, 330), (0, 0, 0), 400000, 90)
    return shoot(sc, f"{tmp}/{name}_{kind}.png", 60 if kind == "shadow" else 220).astype(np.float32)


def clear_picture(white, black, shade, half_width, dp):
    """흰 벽과 검은 벽 앞에서 찍은 두 장으로 뒤가 비치는 그림을 만든다. [half_width] 밖은 유리가 없는 곳이다 (px).

    어두운 막(굴절된 옆선과 그림자) 위에 밝은 막(창의 반사)을 겹친 한 장이라, 밝은 벽에서는 옆선이, 어두운 벽에서는 반사가 보인다.
    """
    linear = lambda x: np.where(x / 255 <= 0.04045, x / 255 / 12.92, ((x / 255 + 0.055) / 1.055) ** 2.4).mean(2, keepdims=True)
    back, front = linear(black[..., :3]), linear(white[..., :3])
    lost = np.where(front > 0.985, 0, np.clip(1 - (front - back), 0, 1))
    beside = np.abs(np.arange(white.shape[1]) - white.shape[1] / 2) > half_width
    lost[:, beside], back[:, beside] = 0, 0
    # 얇은 유리는 색이 없다: 네 겹을 지나며 고르게 어두워진 만큼은 덜고, 넓게 검은 위아래 끝도 연하게 한다
    broad = cv2.GaussianBlur(lost, (0, 0), 1.5 * dp)[..., None]
    lost = lost * np.interp(lost, (0.0, 0.12, 0.35, 0.7, 1.0), (0.0, 0.16, 0.66, 0.94, 1.0)) * np.interp(broad, (0.35, 0.75), (1.0, 0.55))
    film = 1 - (1 - shade) * (1 - lost) ** (1 / 2.2)
    shine = np.clip((back - 0.035) * 1.2, 0, 0.6)
    alpha = 1 - (1 - film) * (1 - shine)
    colour = (film * INK * (1 - shine) + shine) / np.maximum(alpha, 1e-3)
    return (np.dstack([np.clip(colour, 0, 1).repeat(3, 2), alpha]) * 255 + 0.5).astype(np.uint8)


def with_sand(picture, white, black, sand_only):
    """비치지 않는 모래를 유리 그림에 얹는다. 색은 유리 너머로 찍힌 것(검은 벽 앞)을 쓰고, 굴절로 뒤가 보이는 곳은 뺀다.

    유리에 눌린 모래에는 판자의 갈색이 비치므로 색을 덜고 검게 가라앉힌다. 창의 반사는 남긴다.
    """
    where = cv2.dilate(sand_only[..., 3] / 255, np.ones((3, 3)))
    seen_through = np.clip((white[..., :3] - black[..., :3]).mean(2) / 255 * 1.3 - 0.15, 0, 1)
    m = (where * (1 - seen_through))[..., None]
    seen = (black[..., :3] / 255).mean(2, keepdims=True)
    tone = np.interp(seen, (0.0, 0.10, 0.22, 0.34, 0.60, 1.0), (0.045, 0.095, 0.17, 0.21, 0.52, 0.95)) * np.array((0.94, 0.97, 1.0))
    glassy = picture.astype(np.float32) / 255
    alpha = glassy[..., 3:] * (1 - m) + m
    colour = (glassy[..., :3] * glassy[..., 3:] * (1 - m) + tone * m) / np.maximum(alpha, 1e-3)
    return (np.dstack([np.clip(colour, 0, 1), alpha]) * 255 + 0.5).astype(np.uint8)


def hourglass(tmp, part, left):
    white, black, shadow, sand_only = (layer(tmp, part, k, left) for k in ("white", "black", "shadow", "sand"))
    shade = shade_only(shadow.astype(np.uint8), 0.62, 0.10, (60, 50))[..., 3:].astype(np.float32) / 255
    img = with_sand(clear_picture(white, black, shade, R * 1.007 * SCALE * CM, SCALE), white, black, sand_only)
    save(CORE, f"hourglass_{part}.webp", img[:-round(CROP_BOTTOM * SCALE)], 94)


if __name__ == "__main__":
    folder, wanted = sys.argv[1], sys.argv[2:]
    os.makedirs(folder, exist_ok=True)
    for key, amount in SAND_LEFT.items():
        if not wanted or key in wanted:
            hourglass(folder, key, amount)
