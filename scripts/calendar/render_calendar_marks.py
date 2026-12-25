"""달력에 쓰는 작은 그림 둘을 3D 로 만들어 렌더링한다 (Blender Cycles).

  day_bud.webp          아이콘 없는 일정의 흙 구슬 (달력 아래 목록)
  day_pin.webp          빈 황동 못 (공휴일 시트의 "표시 안 함")

무광 백유(glaze)와 황동(brass)은 scripts/main/render_console.py 도 쓴다. 벽에 걸던 도자기 판은 2026-12-25 에 없앴다.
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

IVORY, CLAY = (0.835, 0.800, 0.735), (0.44, 0.250, 0.130)


def glaze(name, seed, body=IVORY, clay=CLAY, speck=1.0, edge=1.0, warp=1.0, dome=0.0):
    """무광 백유 (2026-12-23 사용자 요청, 반광택에서 한 단계 낮춤): 빛이 맺히지 않고 분처럼 번진다. 얇게 발린 모서리에서 붉은 흙이 비치고, 철점이 드문드문 핀다."""
    m, nt, out = material(name)
    co = add(nt, "ShaderNodeVectorMath", {0: add(nt, "ShaderNodeNewGeometry").outputs["Position"], 1: (seed * 37.1, 0, seed * 91.7)}).outputs[0]
    noise = lambda scale, detail=3.0, rough=0.5: add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": scale, "Detail": detail, "Roughness": rough}).outputs[0]
    cloud, fine = noise(0.018, 4.0, 0.6), noise(0.35, 4.0, 0.65)
    col = ramp(nt, cloud, [(0.34, tuple(c * k for c, k in zip(body, (0.93, 0.925, 0.90)))), (0.62, body)])
    # 철점: 크고 작은 점 두 겹
    for scale, size, keep, dark in ((0.115, 0.085, 0.62, 0.72), (0.34, 0.12, 0.70, 0.45)):
        v = add(nt, "ShaderNodeTexVoronoi", {"Vector": co, "Scale": scale, "Randomness": 1.0})
        pick = add(nt, "ShaderNodeSeparateColor", {0: v.outputs["Color"]}).outputs[0]
        r = math_node(nt, "ADD", v.outputs["Distance"], math_node(nt, "MULTIPLY", math_node(nt, "SUBTRACT", fine, 0.5), 0.08))
        dot = ramp(nt, r, [(size * 0.35, (1, 1, 1)), (size, (0, 0, 0))])
        gate = math_node(nt, "GREATER_THAN", pick, keep)
        col = mix(nt, math_node(nt, "MULTIPLY", math_node(nt, "MULTIPLY", dot, gate), dark * speck), col, (0.20, 0.105, 0.050))
    # 유약이 얇은 자리(둘레 모서리, 도장 자국의 턱, 구멍 입구)는 모양을 만들 때 꼭짓점에 적어 둔다
    thin = add(nt, "ShaderNodeAttribute", attribute_name="thin").outputs["Fac"]
    thin = math_node(nt, "MULTIPLY", thin, math_node(nt, "ADD", 0.45, math_node(nt, "MULTIPLY", fine, 1.1)))
    col = mix(nt, math_node(nt, "MINIMUM", math_node(nt, "MULTIPLY", thin, 0.62 * edge), 0.8), col, clay)
    wave = math_node(nt, "ADD", math_node(nt, "MULTIPLY", noise(0.020, 1.0), 1.7 * warp), math_node(nt, "MULTIPLY", noise(0.075, 1.0), 0.50 * warp))
    wave = math_node(nt, "ADD", wave, math_node(nt, "MULTIPLY", fine, 0.030))
    wave = math_node(nt, "ADD", wave, math_node(nt, "MULTIPLY", noise(1.3, 3.0, 0.7), 0.11))      # 손끝에 걸리는 고운 결
    if dome:      # 큰 판은 아주 조금 배가 불러 창이 한 자리에만 비친다
        p = add(nt, "ShaderNodeSeparateXYZ", {0: add(nt, "ShaderNodeNewGeometry").outputs["Position"]})
        r2 = math_node(nt, "ADD", math_node(nt, "MULTIPLY", p.outputs[0], p.outputs[0]), math_node(nt, "MULTIPLY", p.outputs[2], p.outputs[2]))
        wave = math_node(nt, "SUBTRACT", wave, math_node(nt, "MULTIPLY", r2, dome))
    bump = add(nt, "ShaderNodeBump", {"Strength": 1.0, "Distance": 1.0, "Height": wave}).outputs[0]
    b = add(nt, "ShaderNodeBsdfPrincipled", {
        "Base Color": col, "Roughness": math_node(nt, "ADD", 0.58, math_node(nt, "MULTIPLY", fine, 0.18)), "Specular IOR Level": 0.30,
        "Coat Weight": 0.10, "Coat Roughness": 0.45, "Normal": bump})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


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
