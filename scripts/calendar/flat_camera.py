"""벽을 마주 보고 찍는 카메라. 달력 그림을 만드는 두 스크립트가 같이 쓴다 (전에는 나무 기록판 스크립트에 있었다)."""
import math

import bpy
from mathutils import Vector

TILT = math.radians(6)       # 살짝 아래에서 본다: 판·타일의 아래 옆면(두께)이 얇게 보인다


def camera(sc, w, h, scale, centre=(0, 0)):
    """벽을 마주 보는 평행 카메라. 단위 1 = scale px, 그림 가운데가 (x, z) = centre."""
    cam = bpy.data.cameras.new("c")
    cam.type, cam.ortho_scale, cam.clip_end = "ORTHO", max(w, h) / scale, 5000
    ob = bpy.data.objects.new("c", cam)
    target = Vector((centre[0], 0, centre[1]))
    ob.location = target + Vector((0, -math.cos(TILT), -math.sin(TILT))) * 1500
    ob.rotation_euler = (target - ob.location).to_track_quat("-Z", "Y").to_euler()
    bpy.context.collection.objects.link(ob)
    sc.camera = ob
    sc.render.resolution_x, sc.render.resolution_y = w, h
