"""달력에 쓰는 작은 그림 둘을 3D 로 만들어 렌더링한다 (Blender Cycles).

  day_bud.webp          흙 구슬 (공휴일 시트에서 고른 줄의 끝)
  day_pin.webp          빈 황동 못 (공휴일 시트의 "표시 안 함")

벽에 걸던 도자기 판은 2026-12-25 에 없앴다.
사용: python scripts/calendar/render_calendar_marks.py <임시폴더>   (저장소 루트에서)
"""
import math
import os
import sys

import bpy
import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "main"))
from flat_camera import camera  # noqa: E402
from render_props import save, shade_only  # noqa: E402
from render_room import (  # noqa: E402
    add, catcher, lathe, light, material, math_node, mix, over, ramp, reset, rounded, shoot, world)

CORE = "core/designsystem/src/main/res/drawable-nodpi"

WINDOW = (-0.150, 0.215)          # 유약에 비치는 창의 방향 (왼쪽 위)


def lamp(size):
    """왼쪽 위 창. 유약에 비치도록 하늘에도 창살이 있는 창을 하나 둔다."""
    world(1.0, (1, 1, 1))
    w = bpy.context.scene.world.node_tree
    bg = next(n for n in w.nodes if n.type == "BACKGROUND")
    d = add(w, "ShaderNodeSeparateXYZ", {0: add(w, "ShaderNodeTexCoord").outputs["Generated"]})
    x, y, z = d.outputs
    m = lambda op, a, b=0.0: math_node(w, op, a, b)
    dx, dz = m("ABSOLUTE", m("SUBTRACT", x, WINDOW[0])), m("ABSOLUTE", m("SUBTRACT", z, WINDOW[1]))
    inside = lambda v, edge, soft: ramp(w, v, [(max(0, edge - soft), (1, 1, 1)), (edge + soft, (0, 0, 0))])
    pane = m("MULTIPLY", m("MULTIPLY", inside(dx, 0.062, 0.008), inside(dz, 0.090, 0.008)), m("LESS_THAN", y, 0.0))
    bars = m("MULTIPLY", m("GREATER_THAN", dx, 0.006), m("GREATER_THAN", dz, 0.006))
    w.links.new(mix(w, m("MULTIPLY", pane, bars), (0.56, 0.556, 0.548), (8.5, 8.35, 8.0)), bg.inputs[0])
    d = size * 3.0
    light("AREA", (-d * 0.62, -d * 0.74, d * 0.70), (0, 0, 0), 7.7 * d * d, d * 0.32)


# ---------------------------------------------------------------- 재질

def brass(name):
    """오래 쓴 황동: 가장자리는 닳아 밝고 면에는 옅은 녹이 앉았다."""
    m, nt, out = material(name)
    co = add(nt, "ShaderNodeNewGeometry").outputs["Position"]
    n = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 0.9, "Detail": 5.0, "Roughness": 0.65}).outputs[0]
    b = add(nt, "ShaderNodeBsdfPrincipled", {
        "Base Color": ramp(nt, n, [(0.35, (0.20, 0.125, 0.055)), (0.62, (0.62, 0.42, 0.17))]), "Metallic": 0.92, "Roughness": ramp(nt, n, [(0.35, (0.55,) * 3), (0.65, (0.30,) * 3)]),
        "Normal": add(nt, "ShaderNodeBump", {"Strength": 0.25, "Distance": 0.10, "Height": n}).outputs[0]})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


def red_clay(name):
    """유약을 바르지 않고 구운 붉은 흙."""
    m, nt, out = material(name)
    co = add(nt, "ShaderNodeNewGeometry").outputs["Position"]
    n = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 0.8, "Detail": 7.0, "Roughness": 0.72}).outputs[0]
    b = add(nt, "ShaderNodeBsdfPrincipled", {
        "Base Color": ramp(nt, n, [(0.34, (0.31, 0.092, 0.042)), (0.66, (0.50, 0.175, 0.088))]), "Roughness": 0.72, "Specular IOR Level": 0.28,
        "Normal": add(nt, "ShaderNodeBump", {"Strength": 0.5, "Distance": 0.22, "Height": n}).outputs[0]})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


# ---------------------------------------------------------------- 구슬 · 못

def shot(tmp, name, side, scale, build, back=0.0, strength=0.62, folder=CORE, samples=96):
    px = round(side * scale)
    layers = []
    for cast in (False, True):
        sc = reset()
        camera(sc, px, px, scale)
        build()
        if cast:
            catcher((-300, back, -300), (300, back + 2, 300))
        lamp(side * 0.6)
        layers.append(shoot(sc, f"{tmp}/{name}_{int(cast)}.png", samples if not cast else 96))
    rim = side * scale * 0.10
    save(folder, f"{name}.webp", over(layers[0], shade_only(layers[1], strength, 0.08, (rim, rim))), 93)


def pin(x, z, y, length, mat, radius=1.8, up=0.30, turn=0.0):
    """위로 조금 들린 황동 못. (x, y, z) 는 벽에 박힌 자리."""
    r = radius
    ob = lathe("pin", rounded([(0.01, length), (r, length), (r, 0)], r * 0.42, 5), mat, 28)
    ob.rotation_euler = (math.pi / 2 - up, 0, turn)
    ob.location = (x, y, z)
    return ob


def bud():
    ob = lathe("bud", [(max(0.01, 2.5 * math.sin(a)), 1.7 - 2.0 * math.cos(a)) for a in np.linspace(0, math.pi, 20)], red_clay("clay"), 40)
    ob.rotation_euler = (math.pi / 2, 0, 0)


def marks(tmp):
    shot(tmp, "day_bud", 12, 8, bud)
    shot(tmp, "day_pin", 18, 7, lambda: pin(0, 0, 3.0, 9.0, brass("b")), strength=0.62)


if __name__ == "__main__":
    os.makedirs(sys.argv[1], exist_ok=True)
    marks(sys.argv[1])
