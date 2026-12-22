"""메인 맨 위 선반에 놓는 오브제를 3D 로 만들어 실사 렌더링한다 (Blender Cycles, 2026-12-23).

  moon_jar.webp      백자 달항아리: 위아래 사발을 이어 붙인 허리와 살짝 일그러진 둥근 몸

사진·AI 그림은 쓰지 않는다. 빛은 다른 소품과 같은 왼쪽 위 창.
사용: python scripts/main/render_objet.py <임시폴더> [이름 ...] [--quick]   (저장소 루트에서)
"""
import math
import os
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from render_props import CM, LIST, camera, save, shade_only  # noqa: E402
from render_room import add, catcher, lathe, light, material, math_node, mix, over, ramp, reset, shoot, world  # noqa: E402

SCALE = 4                 # 1dp = 4px
WALL = 17.5               # 물건 가운데에서 벽까지 (cm)


def stage(tmp, name, w, h, build):
    """폭 w · 높이 h dp 그림. 물건 가운데가 그림 가운데, 판자에 닿는 자리가 아래에서 24dp."""
    layers = []
    for cast in (False, True):
        sc = reset()
        camera(sc, w * SCALE, h * SCALE, SCALE * CM, 1650, 440, (h - 24) * SCALE)
        build()
        if cast:
            catcher((-200, -7.5, -1), (200, WALL, 0))
            catcher((-200, WALL, 0), (200, WALL + 1, 200))
        # 다른 소품보다 하늘빛을 줄여 둥근 몸의 밝고 어두운 면이 또렷하다
        world(0.74)
        light("AREA", (-340, -170, 300), (0, 0, 8), 760000, 120)
        layers.append(shoot(sc, f"{tmp}/{name}_{int(cast)}.png", 200 if not cast else 96))
    art = over(layers[0], shade_only(layers[1], 0.60, 0.10, (20 * SCALE, 8 * SCALE)))
    save(LIST, f"{name}.webp", art, 92)


def porcelain(name):
    """유백색 백자: 따뜻한 우윳빛 유약, 아주 드문 철점과 흐린 얼룩."""
    m, nt, out = material(name)
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    noise = lambda scale, detail=3.0: add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": scale, "Detail": detail, "Roughness": 0.55}).outputs[0]
    cloud, fine = noise(0.09, 4.0), noise(1.6, 4.0)
    col = ramp(nt, cloud, [(0.32, (0.775, 0.745, 0.685)), (0.50, (0.845, 0.820, 0.765)), (0.70, (0.825, 0.810, 0.770))])
    v = add(nt, "ShaderNodeTexVoronoi", {"Vector": co, "Scale": 0.42, "Randomness": 1.0})
    gate = math_node(nt, "GREATER_THAN", add(nt, "ShaderNodeSeparateColor", {0: v.outputs["Color"]}).outputs[0], 0.86)
    dot = ramp(nt, v.outputs["Distance"], [(0.03, (1, 1, 1)), (0.075, (0, 0, 0))])
    col = mix(nt, math_node(nt, "MULTIPLY", math_node(nt, "MULTIPLY", dot, gate), 0.55), col, (0.30, 0.20, 0.12))
    bump = add(nt, "ShaderNodeBump", {"Strength": 0.35, "Distance": 0.5, "Height": math_node(nt, "ADD", noise(0.22, 2.0), math_node(nt, "MULTIPLY", fine, 0.03))}).outputs[0]
    b = add(nt, "ShaderNodeBsdfPrincipled", {
        "Base Color": col, "Roughness": 0.30, "Specular IOR Level": 0.45, "Subsurface Weight": 0.12, "Subsurface Radius": (1.0, 0.9, 0.8),
        "Coat Weight": 0.5, "Coat Roughness": 0.10, "Normal": bump})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


def moon_jar():
    """높이 25cm, 폭 26.4cm. 사발 둘을 위아래로 이어 붙인 자리가 허리에 옅은 턱으로 남아 있다."""
    top, r, waist = 25.0, 13.2, 12.2
    ball = lambda z, reach, radius: radius * math.sqrt(max(0.0, 1 - ((z - waist) / reach) ** 2))
    prof = [(0.01, 1.1), (5.2, 1.1), (5.5, 0.0), (6.1, 0.0), (6.2, 1.3)]
    prof += [(ball(z, 12.6, r), z) for z in np.linspace(1.75, waist, 40)]
    prof += [(ball(z, 12.2, r - 0.16), z) for z in np.linspace(waist + 0.35, 22.9, 40)]
    prof += [(6.05, 23.3), (6.15, 24.6), (5.95, 25.0), (5.55, 24.85), (5.45, 22.6), (8.0, 20.0), (9.0, 16.0)]
    ob = lathe("jar", prof, porcelain("porcelain"), 160)
    # 손으로 빚어 완전히 둥글지 않다
    for v in ob.data.vertices:
        a, k = math.atan2(v.co.y, v.co.x), v.co.z / top
        w = 1 + 0.010 * math.cos(2 * a + 0.6 + 2 * k) + 0.006 * math.cos(3 * a + 2.0 - 3 * k)
        v.co.x, v.co.y = v.co.x * w + 0.28 * k * k, v.co.y * w
        v.co.z += 0.09 * math.cos(a + 0.8) * k


JOBS = {"moon_jar": (130, 100, moon_jar)}


if __name__ == "__main__":
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    for one in [a for a in sys.argv[2:] if not a.startswith("--")] or JOBS:
        stage(folder, one, *JOBS[one])
