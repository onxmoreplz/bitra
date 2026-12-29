#!/usr/bin/env python3
"""특별한 구슬(마지막 한 알, 기념일 후보)을 Blender Cycles 로 찍는다 (2026-12-29).

앱의 나무·흰 구슬 사진과 같이 왼쪽 위의 부드러운 빛을 받는 160×160 그림이다. 사진·AI 그림은 쓰지 않는다.
사용: python3 scripts/jar/render_special_beads.py <낼 폴더> [재질 ...]
"""
import math
import sys

import bpy
from mathutils import Vector

SIZE = 160

# 이름: (색 sRGB, 거칠기, 금속, 그 밖의 설정)
FINISHES = {
    "brass": ((0.86, 0.71, 0.45), 0.42, 1.0, {}),
    "gold": ((0.96, 0.80, 0.46), 0.34, 1.0, {"bump": (6.0, 0.16)}),
    "copper": ((0.88, 0.62, 0.50), 0.42, 1.0, {}),
    "silver": ((0.88, 0.88, 0.86), 0.42, 1.0, {}),
    "pearl": ((0.93, 0.91, 0.89), 0.24, 0.0, {"film": True}),
    "rose": ((0.80, 0.55, 0.52), 0.45, 0.0, {"speckle": (0.66, 0.40, 0.38)}),
    "celadon": ((0.60, 0.70, 0.61), 0.22, 0.0, {"cloud": (0.69, 0.76, 0.66)}),
    "ebony": ((0.30, 0.20, 0.14), 0.40, 0.0, {"grain": (0.44, 0.31, 0.21)}),
    "lacquer": ((0.60, 0.18, 0.14), 0.26, 0.0, {}),
    "amber": ((0.80, 0.46, 0.12), 0.18, 0.0, {"cloud": (0.95, 0.68, 0.26), "glow": 0.18}),
    "marble": ((0.91, 0.89, 0.86), 0.28, 0.0, {"vein": (0.68, 0.65, 0.62)}),
    "clay": ((0.72, 0.63, 0.52), 0.70, 0.0, {"speckle": (0.30, 0.24, 0.19)}),
}


def linear(c):
    return tuple(((v + 0.055) / 1.055) ** 2.4 if v > 0.04045 else v / 12.92 for v in c) + (1.0,)


def material(color, rough, metal, extra):
    m = bpy.data.materials.new("m")
    m.use_nodes = True
    nt = m.node_tree
    p = nt.nodes["Principled BSDF"]
    p.inputs["Base Color"].default_value = linear(color)
    p.inputs["Roughness"].default_value = rough
    p.inputs["Metallic"].default_value = metal
    coord = nt.nodes.new("ShaderNodeTexCoord")

    def noise(scale, detail=3.0, stretch=(1, 1, 1), distortion=0.0):
        mapping = nt.nodes.new("ShaderNodeMapping")
        mapping.inputs["Scale"].default_value = stretch
        mapping.inputs["Rotation"].default_value = (0.5, 0.35, 0.0)
        nt.links.new(coord.outputs["Object"], mapping.inputs["Vector"])
        n = nt.nodes.new("ShaderNodeTexNoise")
        n.inputs["Scale"].default_value = scale
        n.inputs["Detail"].default_value = detail
        n.inputs["Distortion"].default_value = distortion
        nt.links.new(mapping.outputs["Vector"], n.inputs["Vector"])
        return n.outputs["Fac"]

    def two_tone(fac, other, low, high):
        r = nt.nodes.new("ShaderNodeValToRGB")
        r.color_ramp.elements[0].position, r.color_ramp.elements[1].position = low, high
        r.color_ramp.elements[0].color, r.color_ramp.elements[1].color = linear(color), linear(other)
        nt.links.new(fac, r.inputs["Fac"])
        nt.links.new(r.outputs["Color"], p.inputs["Base Color"])

    if "speckle" in extra:
        two_tone(noise(16.0, 1.0), extra["speckle"], 0.60, 0.68)
    if "cloud" in extra:
        two_tone(noise(1.6), extra["cloud"], 0.40, 0.65)
    if "grain" in extra:
        two_tone(noise(2.0, 4.0, (0.7, 0.7, 6.0), 0.6), extra["grain"], 0.42, 0.62)
    if "vein" in extra:
        two_tone(noise(0.8, 4.0, distortion=1.4), extra["vein"], 0.53, 0.60)
        r = nt.nodes["Color Ramp"].color_ramp
        r.elements[0].position = 0.47
        r.elements.new(0.545).color = linear(extra["vein"])
        r.elements[0].color = r.elements[2].color = linear(color)
    if "bump" in extra:
        scale, strength = extra["bump"]
        bump = nt.nodes.new("ShaderNodeBump")
        bump.inputs["Strength"].default_value = strength
        bump.inputs["Distance"].default_value = 0.12
        nt.links.new(noise(scale, 2.0), bump.inputs["Height"])
        nt.links.new(bump.outputs["Normal"], p.inputs["Normal"])
    if "film" in extra:
        p.inputs["Thin Film Thickness"].default_value = 420.0
        p.inputs["Coat Weight"].default_value = 0.6
    if "glow" in extra:
        # 속에서 배어 나오는 빛 (호박)
        source = p.inputs["Base Color"].links[0].from_socket
        nt.links.new(source, p.inputs["Emission Color"])
        p.inputs["Emission Strength"].default_value = extra["glow"]
    return m


def scene():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    sc = bpy.context.scene
    sc.render.engine = "CYCLES"
    sc.cycles.samples = 96
    sc.cycles.use_denoising = True
    sc.render.film_transparent = True
    sc.view_settings.view_transform = "Standard"
    sc.render.resolution_x = sc.render.resolution_y = SIZE * 2
    w = bpy.data.worlds.new("w")
    sc.world = w
    w.use_nodes = True
    nt = w.node_tree
    # 위는 밝고 아래는 따뜻하게 어두운 방. 금속은 비칠 것이 있어야 금속으로 보인다
    coord = nt.nodes.new("ShaderNodeTexCoord")
    sep = nt.nodes.new("ShaderNodeSeparateXYZ")
    nt.links.new(coord.outputs["Generated"], sep.inputs[0])
    shift = nt.nodes.new("ShaderNodeMapRange")
    shift.inputs["From Min"].default_value, shift.inputs["From Max"].default_value = -1.0, 1.0
    nt.links.new(sep.outputs["Z"], shift.inputs["Value"])
    r = nt.nodes.new("ShaderNodeValToRGB")
    e = r.color_ramp.elements
    e[0].position, e[0].color = 0.05, (0.52, 0.42, 0.32, 1)
    e[1].position, e[1].color = 0.90, (0.95, 0.95, 0.95, 1)
    e.new(0.50).color = (0.62, 0.59, 0.55, 1)
    nt.links.new(shift.outputs["Result"], r.inputs["Fac"])
    nt.links.new(r.outputs["Color"], nt.nodes["Background"].inputs["Color"])
    nt.nodes["Background"].inputs["Strength"].default_value = 0.80

    lamp = bpy.data.lights.new("sun", "AREA")
    lamp.shape, lamp.size, lamp.energy = "DISK", 4.0, 120
    ob = bpy.data.objects.new("sun", lamp)
    ob.location = Vector((-3.0, -3.0, 3.2))
    ob.rotation_euler = (-ob.location).to_track_quat("-Z", "Y").to_euler()
    bpy.context.collection.objects.link(ob)

    cam = bpy.data.cameras.new("c")
    cam.type, cam.ortho_scale = "ORTHO", 2.0 * SIZE / (SIZE - 3)
    co = bpy.data.objects.new("c", cam)
    co.location, co.rotation_euler = (0, -10, 0), (math.pi / 2, 0, 0)
    bpy.context.collection.objects.link(co)
    sc.camera = co
    return sc


def main(out, names):
    for name in names or FINISHES:
        sc = scene()
        bpy.ops.mesh.primitive_uv_sphere_add(segments=128, ring_count=64, radius=1.0)
        ball = bpy.context.object
        bpy.ops.object.shade_smooth()
        ball.data.materials.append(material(*FINISHES[name]))
        sc.render.filepath = f"{out}/{name}.png"
        bpy.ops.render.render(write_still=True)
        img = bpy.data.images.load(sc.render.filepath)
        img.scale(SIZE, SIZE)
        img.save()
        print("done", name, flush=True)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2:])
