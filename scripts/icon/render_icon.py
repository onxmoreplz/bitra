#!/usr/bin/env python3
"""앱 아이콘의 그림을 Blender Cycles 로 찍는다 (2026-12-25, 로고 시안 3 "빈자리").

도톰한 도자기 판에 앱의 병(core/physics 의 JarShape.vase)과 같은 모양의 자리가 파여 있고, 바닥은 호두색(BitraWalnut 의 그늘),
오른쪽 아래에 나무 구슬 한 알이 놓여 있다. 바닥색을 바꾸면 로고의 색이 바뀐다.

사용: python3 scripts/icon/render_icon.py <출력.png> [픽셀=1440] [샘플=96]   (pip install bpy==5.3.1, 2코어에서 몇 분)
이어서 scripts/icon/make_launcher_icon.py <출력.png> 로 앱 리소스를 만든다.
"""
import math
import sys

import bpy
import numpy as np
from mathutils import Vector

SLAB = "#ece7df"
WALNUT = "#74492e"
BEAD_LIGHT, BEAD_DARK = "#f0cb9c", "#b98250"

# 화면에 보이는 네모(72dp)의 한 변이 10. 적응형 아이콘 그림(108dp)은 15 를 담는다
CANVAS = 15.0
JAR_HEIGHT = 6.9
JAR_HALF_WIDTH = 2.08
FOOT_ROUND = 0.62
SLAB_DEPTH = 1.9
SLAB_BEVEL = 0.10
BEAD = 1.12

# 병 옆선: 높이 비율과 그 높이의 반지름 비율 (core/physics JarShape.vase 와 같은 값)
HEIGHTS = [0, .03, .08, .18, .30, .42, .55, .62, .70, .78, .84, .88, .92, .97, 1]
RADII = [1, 1, 1, 1, 1, 1, .994, .965, .862, .703, .623, .624, .658, .764, .789]

out = sys.argv[1]
pixels = int(sys.argv[2]) if len(sys.argv) > 2 else 1440
samples = int(sys.argv[3]) if len(sys.argv) > 3 else 96

bpy.ops.wm.read_factory_settings(use_empty=True)
scene = bpy.context.scene
scene.render.engine = "CYCLES"
scene.cycles.samples = samples
scene.cycles.use_denoising = True
scene.cycles.max_bounces = 6
scene.render.resolution_x = scene.render.resolution_y = pixels
scene.view_settings.view_transform = "Standard"
scene.render.image_settings.file_format = "PNG"


def linear(hex_color):
    channels = [int(hex_color[i:i + 2], 16) / 255 for i in (1, 3, 5)]
    return tuple(((c + .055) / 1.055) ** 2.4 if c > .04045 else c / 12.92 for c in channels)


class Nodes:
    """머티리얼 노드를 한 줄씩 잇는 도우미."""

    def __init__(self, name):
        self.material = bpy.data.materials.new(name)
        self.material.use_nodes = True
        self.tree = self.material.node_tree
        self.bsdf = self.tree.nodes["Principled BSDF"]

    def _put(self, value, socket):
        if isinstance(value, bpy.types.NodeSocket):
            self.tree.links.new(value, socket)
        else:
            socket.default_value = value

    def add(self, kind, **inputs):
        node = self.tree.nodes.new(kind)
        for name, value in inputs.items():
            self._put(value, node.inputs[name.replace("_", " ")])
        return node

    def math(self, operation, a, b=0.):
        node = self.tree.nodes.new("ShaderNodeMath")
        node.operation = operation
        self._put(a, node.inputs[0])
        self._put(b, node.inputs[1])
        return node.outputs[0]

    def ramp(self, factor, stops):
        node = self.tree.nodes.new("ShaderNodeValToRGB")
        self.tree.links.new(factor, node.inputs[0])
        elements = node.color_ramp.elements
        while len(elements) < len(stops):
            elements.new(.5)
        for element, (position, color) in zip(elements, stops):
            element.position = position
            element.color = (*color, 1)
        return node.outputs[0]

    def finish(self, **values):
        for name, value in values.items():
            self._put(value, self.bsdf.inputs[name.replace("_", " ")])
        return self.material


def matte(name, color, bump, scale, rough, variation, specular=.3):
    n = Nodes(name)
    at = n.add("ShaderNodeTexCoord").outputs["Object"]
    fine = n.add("ShaderNodeTexNoise", Vector=at, Scale=scale, Detail=8., Roughness=.62).outputs[0]
    wide = n.add("ShaderNodeTexNoise", Vector=at, Scale=.35, Detail=3.).outputs[0]
    base = linear(color)
    tint = n.ramp(wide, [
        (.3, tuple(c * (1 - variation) for c in base)),
        (.7, tuple(min(1, c * (1 + variation)) for c in base)),
    ])
    normal = n.add("ShaderNodeBump", Strength=bump, Distance=.05, Height=fine).outputs[0]
    return n.finish(Base_Color=tint, Roughness=rough, Normal=normal, Specular_IOR_Level=specular)


def turned_wood(name, ring=.08, grain=40):
    """선반(旋盤)에 깎은 구슬: 통나무 축에서 잰 나이테에 가는 섬유를 더한다."""
    n = Nodes(name)
    at = n.add("ShaderNodeMapping", Vector=n.add("ShaderNodeTexCoord").outputs["Object"])
    at.inputs["Rotation"].default_value = (1.12, .35, .2)
    at.inputs["Location"].default_value = (.9, .35, 0)
    log = at.outputs[0]
    wobble = n.add("ShaderNodeTexNoise", Vector=log, Scale=.9, Detail=3.).outputs[0]
    x, y = n.add("ShaderNodeSeparateXYZ", Vector=log).outputs[:2]
    distance = n.math("SQRT", n.math("ADD", n.math("MULTIPLY", x, x), n.math("MULTIPLY", y, y)))
    distance = n.math("ADD", distance, n.math("MULTIPLY", wobble, .16))
    year = n.math("FRACT", n.math("DIVIDE", distance, ring))
    late = n.ramp(year, [(0, (.25,) * 3), (.12, (0,) * 3), (.62, (.32,) * 3), (.93, (1,) * 3)])
    stretched = n.add("ShaderNodeMapping", Vector=log)
    stretched.inputs["Scale"].default_value = (grain, grain, grain * .055)
    fibre = n.add(
        "ShaderNodeTexNoise", Vector=stretched.outputs[0], Scale=1., Detail=5., Roughness=.65,
    ).outputs[0]
    tone = n.math("ADD", n.math("MULTIPLY", late, .21), n.math("MULTIPLY", fibre, .74))
    light, dark = linear(BEAD_LIGHT), linear(BEAD_DARK)
    middle = tuple(a * .6 + b * .4 for a, b in zip(light, dark))
    normal = n.add("ShaderNodeBump", Strength=.10, Distance=.03, Height=fibre).outputs[0]
    return n.finish(
        Base_Color=n.ramp(tone, [(.18, light), (.5, middle), (.86, dark)]),
        Roughness=.66, Normal=normal, Specular_IOR_Level=.22,
    )


def jar_outline():
    """병 옆선을 앱의 물리 병과 같은 3차 에르미트 곡선으로 잇는다."""
    last = len(HEIGHTS) - 1

    def slope(k):
        lo, hi = max(k - 1, 0), min(k + 1, last)
        return (RADII[hi] - RADII[lo]) / (HEIGHTS[hi] - HEIGHTS[lo])

    def radius(t):
        i = next((k for k in range(last) if HEIGHTS[k + 1] >= t), last - 1)
        h = HEIGHTS[i + 1] - HEIGHTS[i]
        s = (t - HEIGHTS[i]) / h
        return ((2 * s ** 3 - 3 * s * s + 1) * RADII[i] + (s ** 3 - 2 * s * s + s) * h * slope(i)
                + (-2 * s ** 3 + 3 * s * s) * RADII[i + 1] + (s ** 3 - s * s) * h * slope(i + 1))

    floor = -JAR_HEIGHT / 2
    side = []
    for i in range(24):
        a = -math.pi / 2 + math.pi / 2 * i / 23
        side.append((JAR_HALF_WIDTH - FOOT_ROUND + FOOT_ROUND * math.cos(a), floor + FOOT_ROUND * (1 + math.sin(a))))
    for t in np.linspace(FOOT_ROUND / JAR_HEIGHT + .005, 1, 140):
        side.append((JAR_HALF_WIDTH * radius(t), floor + JAR_HEIGHT * t))
    return side + [(-x, y) for x, y in reversed(side)]


def slab(loops, material):
    curve = bpy.data.curves.new("slab", "CURVE")
    curve.dimensions = "2D"
    curve.fill_mode = "BOTH"
    for loop in loops:
        spline = curve.splines.new("POLY")
        spline.points.add(len(loop) - 1)
        for point, (x, y) in zip(spline.points, loop):
            point.co = (x, y, 0, 1)
        spline.use_cyclic_u = True
    curve.extrude = SLAB_DEPTH / 2 - SLAB_BEVEL
    curve.bevel_depth = SLAB_BEVEL
    curve.bevel_resolution = 8
    curve.offset = -SLAB_BEVEL
    body = bpy.data.objects.new("slab", curve)
    body.location = (0, 0, SLAB_DEPTH / 2)
    scene.collection.objects.link(body)
    bpy.context.view_layer.objects.active = body
    body.select_set(True)
    bpy.ops.object.convert(target="MESH")
    body = bpy.context.object
    body.data.materials.append(material)
    for face in body.data.polygons:
        face.use_smooth = True
    body.modifiers.new("edge", "EDGE_SPLIT").split_angle = math.radians(32)


def lamp(location, size, power, color):
    data = bpy.data.lights.new("lamp", "AREA")
    data.size, data.energy, data.color = size, power, color
    lamp_object = bpy.data.objects.new("lamp", data)
    lamp_object.location = location
    lamp_object.rotation_euler = (-Vector(location)).to_track_quat("-Z", "Y").to_euler()
    scene.collection.objects.link(lamp_object)


edge = 9
slab(
    [[(-edge, -edge), (edge, -edge), (edge, edge), (-edge, edge)], jar_outline()],
    matte("porcelain", SLAB, bump=.045, scale=16, rough=.5, variation=.02, specular=.42),
)
bpy.ops.mesh.primitive_plane_add(size=40)
bpy.context.object.data.materials.append(matte("walnut", WALNUT, bump=.08, scale=18, rough=.7, variation=.08))
bpy.ops.mesh.primitive_uv_sphere_add(
    segments=128, ring_count=96, radius=BEAD,
    location=(JAR_HALF_WIDTH - BEAD - .03, -JAR_HEIGHT / 2 + BEAD, BEAD + .02),
)
bpy.ops.object.shade_smooth()
bpy.context.object.data.materials.append(turned_wood("bead"))

scene.world = bpy.data.worlds.new("room")
scene.world.use_nodes = True
background = scene.world.node_tree.nodes["Background"]
background.inputs[0].default_value = (1, .97, .94, 1)
background.inputs[1].default_value = .50
lamp((-14, 18, 30), 6, 7000, (1, .965, .92))
lamp((16, -10, 24), 16, 700, (.9, .94, 1))

camera = bpy.data.cameras.new("camera")
camera.type = "ORTHO"
camera.ortho_scale = CANVAS
scene.camera = bpy.data.objects.new("camera", camera)
scene.camera.location = (0, 0, 30)
scene.collection.objects.link(scene.camera)

scene.render.filepath = out
bpy.ops.render.render(write_still=True)
