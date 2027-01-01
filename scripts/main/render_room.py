"""메인 화면 맨 아래 방(마루·러그·보관함)을 3D 로 만들어 실사 렌더링한다 (Blender Cycles, 2026-12-22 사진 시안).

  floor_oak.webp            앞으로 뻗은 긴 오크 마루. 412×560dp, 위 끝이 벽 모서리. 창으로 든 햇살 포함
  floor_rug.webp            술 달린 평직 러그. 330×105dp, 마루 위 끝에서 40dp 아래에 놓일 때 마루와 원근이 맞는다
  archive_cabinet.webp      줄무늬 유리 미닫이 오크 장. 두 칸 모두 비어 있다. 880×557px
  archive_bowl_*.webp       왼쪽 칸에 비친 구슬 그릇 (가운데, 지난 다이어리가 꽂히면 오른쪽)
  archive_jar_*_*.webp      오른쪽 칸에 병이 선 모습 (병이 비치는 유리 부분만 잘라 둔다). 장 위 제자리에 겹친다

세 그림이 같은 카메라 높이·빛을 쓴다. 사진이나 AI 그림은 쓰지 않는다.
준비: pip install bpy==5.3.1 numpy opencv-python-headless  (Python 3.13)
사용: python scripts/main/render_room.py <임시폴더> [floor|rug|cabinet|bowls|jars|pack ...] [--quick]   (저장소 루트에서)
"""
import math
import os
import random
import sys

import bpy
import cv2
import numpy as np
from mathutils import Vector

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "olive"))
from render_olive_stages import (  # noqa: E402
    Tubes, add, lathe, math_node, material, mesh_object, mix, plain, ramp, rounded)

OUT = os.path.join(HERE, "..", "..", "feature/habit-list/src/main/res/drawable-nodpi")
SHARED = os.path.join(HERE, "..", "..", "core/designsystem/src/main/res/drawable-nodpi")
QUICK = "--quick" in sys.argv
CAM_H = 161.0      # 카메라 높이 (cm)
WALL_D = 680.0     # 카메라에서 벽까지
FOCAL = 1700.0     # 방 그림의 초점거리 (dp)
FLOOR_LINE = FOCAL * CAM_H / WALL_D   # 지평선에서 벽 모서리까지 (dp)


# ---------------------------------------------------------------- 공통

def reset():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    sc = bpy.context.scene
    sc.render.engine = "CYCLES"
    sc.cycles.use_denoising = True
    sc.cycles.max_bounces = 10
    sc.cycles.transparent_max_bounces = 16
    sc.cycles.caustics_refractive = False
    sc.cycles.caustics_reflective = False
    sc.view_settings.view_transform = "Standard"
    sc.render.film_transparent = True
    sc.render.image_settings.file_format = "PNG"
    sc.render.image_settings.color_mode = "RGBA"
    return sc


def camera(sc, w, h, focal, horizon, centre_x=None, x=0.0):
    """세로선이 기울지 않는 수평 카메라. horizon 은 그림 위 끝에서 지평선까지의 픽셀(위면 음수)."""
    cam = bpy.data.cameras.new("c")
    cam.sensor_fit = "HORIZONTAL"
    cam.sensor_width = 36
    cam.lens = focal * 36 / w
    cam.shift_y = (horizon - h / 2) / w
    cam.shift_x = 0 if centre_x is None else (w / 2 - centre_x) / w
    cam.clip_end = 5000
    ob = bpy.data.objects.new("c", cam)
    ob.location = (x, -WALL_D, CAM_H)
    ob.rotation_euler = (math.pi / 2, 0, 0)
    bpy.context.collection.objects.link(ob)
    sc.camera = ob
    sc.render.resolution_x, sc.render.resolution_y = w, h


def world(strength, color=(0.96, 0.98, 1.0)):
    w = bpy.data.worlds.new("w")
    w.use_nodes = True
    bpy.context.scene.world = w
    bg = next(n for n in w.node_tree.nodes if n.type == "BACKGROUND")
    bg.inputs[0].default_value = (*color, 1)
    bg.inputs[1].default_value = strength


def light(kind, loc, target, energy, size, color=(1, 0.95, 0.87)):
    data = bpy.data.lights.new("l", kind)
    data.energy, data.color = energy, color
    if kind == "AREA":
        data.size = size
    else:
        data.angle = size
    ob = bpy.data.objects.new("l", data)
    ob.location = loc
    ob.rotation_euler = (Vector(target) - Vector(loc)).to_track_quat("-Z", "Y").to_euler()
    bpy.context.collection.objects.link(ob)
    return ob


def box(name, lo, hi, mat, bevel=0.12):
    x0, y0, z0 = lo
    x1, y1, z1 = hi
    v = [(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0), (x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)]
    f = [(0, 3, 2, 1), (4, 5, 6, 7), (0, 1, 5, 4), (1, 2, 6, 5), (2, 3, 7, 6), (3, 0, 4, 7)]
    ob = mesh_object(name, v, f, mat, smooth=False)
    if bevel:
        m = ob.modifiers.new("b", "BEVEL")
        m.width, m.segments = bevel, 3
        m.harden_normals = False
    return ob


def oak(name, axis, seed, tone=0.0, attribute=False, rough=0.46):
    """오크: 나이테가 판을 비스듬히 지나며 생기는 산 모양 무늬 + 가는 섬유 + 짧고 짙은 물관."""
    m, nt, out = material(name)
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    r = random.Random(seed)
    shift = (r.random() * 900, r.random() * 900, r.random() * 900)
    vary = None
    if attribute:   # 판자마다 다른 결·색: 꼭짓점 속성으로 결 자리를 옮긴다
        a = add(nt, "ShaderNodeAttribute", attribute_name="plank").outputs["Fac"]
        vary = add(nt, "ShaderNodeAttribute", attribute_name="tone").outputs["Fac"]
        off = add(nt, "ShaderNodeCombineXYZ", {0: math_node(nt, "MULTIPLY", a, 713.0), 1: math_node(nt, "MULTIPLY", a, 377.0),
                                              2: math_node(nt, "MULTIPLY", a, 191.0)}).outputs[0]
        co = add(nt, "ShaderNodeVectorMath", {0: co, 1: off}).outputs[0]
    co = add(nt, "ShaderNodeVectorMath", {0: co, 1: shift}).outputs[0]

    def stretched(along, across):
        s = [across] * 3
        s["xyz".index(axis)] = along
        return add(nt, "ShaderNodeMapping", {"Vector": co, "Scale": tuple(s)}).outputs[0]
    field = add(nt, "ShaderNodeTexNoise", {"Vector": stretched(0.006, 0.085), "Scale": 1.0, "Detail": 2.0, "Roughness": 0.45}).outputs[0]
    ring = math_node(nt, "PINGPONG", math_node(nt, "MULTIPLY", field, 15.0), 0.5)
    ring = math_node(nt, "POWER", math_node(nt, "MULTIPLY", ring, 2.0), 1.7)
    fibre = add(nt, "ShaderNodeTexNoise", {"Vector": stretched(0.05, 3.2), "Scale": 1.0, "Detail": 5.0, "Roughness": 0.62}).outputs[0]
    pore = add(nt, "ShaderNodeTexNoise", {"Vector": stretched(0.38, 7.5), "Scale": 1.0, "Detail": 2.0}).outputs[0]
    pore = ramp(nt, pore, [(0.60, (0, 0, 0)), (0.72, (1, 1, 1))])
    cloud = add(nt, "ShaderNodeTexNoise", {"Vector": stretched(0.012, 0.06), "Scale": 1.0, "Detail": 3.0}).outputs[0]
    f = math_node(nt, "ADD", math_node(nt, "MULTIPLY", ring, 0.20), math_node(nt, "MULTIPLY", fibre, 0.68))
    f = math_node(nt, "ADD", f, math_node(nt, "MULTIPLY", cloud, 0.30))
    col = ramp(nt, f, [(0.30, (0.66, 0.455, 0.250)), (0.55, (0.545, 0.350, 0.175)), (0.85, (0.385, 0.222, 0.098))])
    col = mix(nt, math_node(nt, "MULTIPLY", math_node(nt, "MULTIPLY", pore, 0.55), math_node(nt, "ADD", ring, 0.35)), col, (0.17, 0.092, 0.040))
    if vary is not None:
        hsv = add(nt, "ShaderNodeHueSaturation", {"Color": col, "Value": math_node(nt, "ADD", 0.88, math_node(nt, "MULTIPLY", vary, 0.22)),
                                                 "Saturation": math_node(nt, "ADD", 1.0, math_node(nt, "MULTIPLY", vary, 0.10))})
        col = hsv.outputs[0]
    elif tone:
        col = add(nt, "ShaderNodeHueSaturation", {"Color": col, "Value": 1 + tone}).outputs[0]
    h = math_node(nt, "SUBTRACT", math_node(nt, "MULTIPLY", fibre, 0.4), math_node(nt, "MULTIPLY", pore, 0.6))
    bump = add(nt, "ShaderNodeBump", {"Strength": 0.16, "Distance": 0.05, "Height": h}).outputs[0]
    b = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": col, "Normal": bump, "Specular IOR Level": 0.35,
                                            "Roughness": math_node(nt, "ADD", rough, math_node(nt, "MULTIPLY", fibre, 0.12))})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


def shoot(sc, path, samples):
    sc.cycles.samples = samples // 4 if QUICK else samples
    sc.render.filepath = path
    bpy.ops.render.render(write_still=True)
    print("shot", os.path.basename(path), flush=True)
    return cv2.imread(path, cv2.IMREAD_UNCHANGED)


def save(name, bgra, quality=92):
    # 장과 그 속은 메인과 보관함 화면이 함께 쓴다 (CabinetPicture.kt)
    path = os.path.join(SHARED if name.startswith("archive_") else OUT, name)
    cv2.imwrite(path, bgra, [cv2.IMWRITE_WEBP_QUALITY, quality])
    print(name, bgra.shape[1], "x", bgra.shape[0], os.path.getsize(path) // 1024, "KB", flush=True)


def grade(img, contrast=1.16, pivot=0.50, saturation=1.12, warm=1.0):
    """사진처럼 마감한다: 밝은 곳과 그늘의 차이를 벌리고 나무색을 조금 진하게. 알파는 그대로 둔다."""
    out = img.astype(np.float32) / 255
    rgb = out[..., :3]
    t = np.clip(rgb, 0, 1)
    curved = pivot + (t - pivot) * contrast
    # 끝에서 뭉개지지 않게 S 자로 눕힌다
    rgb = np.where(curved > 0.88, 0.88 + 0.12 * np.tanh((curved - 0.88) / 0.12), curved)
    rgb = np.where(rgb < 0.08, 0.08 * np.exp((rgb - 0.08) / 0.08), rgb)
    grey = (rgb @ np.array([0.114, 0.587, 0.299], np.float32))[..., None]
    rgb = grey + (rgb - grey) * saturation
    rgb = rgb * np.array([2 - warm, 1.0, warm], np.float32)
    out[..., :3] = np.clip(rgb, 0, 1)
    return (out * 255 + 0.5).astype(np.uint8)


def window_light(strength):
    """왼쪽 창으로 비스듬히 드는 햇살. 창살이 마루에 그림자를 만든다 (메인 벽의 빛과 같은 방향)."""
    direction = Vector((0.80, 0.42, -0.62)).normalized()
    light("SUN", tuple(-direction * 500), (0, 0, 0), strength, 0.035, (1, 0.90, 0.74))
    black = plain("black", (0, 0, 0), 1)
    # 해를 등지고 선 벽(창 구멍 둘): 바닥 기준점에서 해 쪽으로 320cm
    side = direction.cross(Vector((0, 0, 1))).normalized()
    up = side.cross(direction).normalized()

    def pane(cx, cy, w, h):
        c = Vector((-14, -150, 0)) - direction * 320 + side * cx + up * cy
        p = [c - side * w / 2 - up * h / 2, c + side * w / 2 - up * h / 2, c + side * w / 2 + up * h / 2, c - side * w / 2 + up * h / 2]
        ob = mesh_object("gobo", p, [(0, 1, 2, 3)], black, smooth=False)
        ob.visible_camera = ob.visible_glossy = ob.visible_diffuse = False
    # 열린 곳: 가로 [-95,-12],[6,80] × 세로 [-60,62], 나머지는 막는다
    pane(-600, 0, 1010, 2000)
    pane(585, 0, 1010, 2000)
    pane(-3, 0, 18, 2000)
    pane(0, 565, 400, 1006)
    pane(0, -563, 400, 1006)
    pane(0, 4, 400, 7)


# ---------------------------------------------------------------- 마루

def floor_mesh():
    r = random.Random(41)
    verts, faces, plank, tone = [], [], [], []
    width, gap, c = 15.0, 0.055, 0.14
    n = 0
    x = -15 * width - 4
    while x < 15 * width:
        y = -560 + r.random() * -150
        while y < 0:
            length = 120 + 90 * r.random()
            x0, x1, y0, y1 = x + gap, x + width - gap, y + gap, min(y + length - gap, 6)
            k = len(verts)
            # 윗면 가장자리를 깎아(모따기) 이음매에 빛과 그늘이 생긴다
            verts += [(x0, y0, -c), (x1, y0, -c), (x1, y1, -c), (x0, y1, -c),
                      (x0 + c, y0 + c, 0), (x1 - c, y0 + c, 0), (x1 - c, y1 - c, 0), (x0 + c, y1 - c, 0)]
            faces += [(k + 4, k + 5, k + 6, k + 7), (k, k + 1, k + 5, k + 4), (k + 1, k + 2, k + 6, k + 5),
                      (k + 2, k + 3, k + 7, k + 6), (k + 3, k, k + 4, k + 7)]
            plank += [r.random()] * 8
            tone += [r.random()] * 8
            y += length
            n += 1
        x += width
    mesh_object("planks", verts, faces, oak("floor", "y", 5, attribute=True, rough=0.40), smooth=False, attrs={"plank": plank, "tone": tone})
    box("under", (-900, -900, -2), (900, 10, -0.9), plain("dark", (0.035, 0.018, 0.008), 1), 0)


def room_light(sun):
    # 2026-12-30 시안: 고르게 밝던 방을 창 하나가 비추는 방으로. 그늘을 가라앉히고 햇살을 키운다
    world(0.56, (1.0, 0.93, 0.83))
    light("AREA", (-330, -420, 330), (0, -120, 0), 640000, 200, (1, 0.92, 0.80))
    if sun:
        window_light(2.9)


def room_wall():
    wall = box("wall", (-900, 1, -5), (900, 12, 500), plain("wall", (0.80, 0.79, 0.77), 0.9), 0)
    return wall


def floor(tmp):
    s = 1.5 if QUICK else 3.5
    w, h = round(412 * s), round(560 * s)
    sc = reset()
    camera(sc, w, h, FOCAL * s, -FLOOR_LINE * s)
    floor_mesh()
    room_wall()
    room_light(True)
    shoot(sc, f"{tmp}/floor.png", 48)
    pack_floor(tmp)


def pack_floor(tmp):
    """앱에는 1dp = 2px 로 줄여 넣는다: 펼친 메모리가 11.3MB → 3.7MB 이고, 폰에서 늘려 깔아도 차이가 거의 없다."""
    img = grade(cv2.imread(f"{tmp}/floor.png"), 1.12, 0.46, 0.90, 1.0).astype(np.float32)
    h, w = img.shape[:2]
    ys, xs = np.mgrid[0:h, 0:w].astype(np.float32)
    # 벽과 만나는 줄의 접지 그늘, 앞으로 올수록 창에서 멀어지는 그늘
    near = 1 - 0.22 * np.exp(-ys / (h * 0.012)) - 0.10 * np.exp(-ys / (h * 0.05))
    far = 1 - 0.26 * np.clip((ys / h - 0.42) / 0.50, 0, 1) ** 1.2 - 0.07 * np.clip((ys / h - 0.3) * 2, 0, 1) * np.clip(xs / w - 0.4, 0, 1)
    img = np.clip(img * (near * far)[..., None], 0, 255)
    img = cv2.addWeighted(img, 1.5, cv2.GaussianBlur(img, (0, 0), 2.2), -0.5, 0)      # 결을 또렷하게
    save("floor_oak.webp", cv2.resize(np.clip(img, 0, 255).astype(np.uint8), (824, 1120), interpolation=cv2.INTER_AREA), 88)


# ---------------------------------------------------------------- 러그

def rug_mesh(w=82.0):
    """평직 러그: 굵은 씨실·날실이 번갈아 오르내리는 높이 지도를 그대로 형상으로 만든다. w 는 폭 (cm)."""
    d = 97.0
    top = -78.0                      # 러그 뒤 끝 (벽에서 78cm)
    step = 0.22 if QUICK else 0.115
    nx, ny = int(w / step), int(d / step)
    xs, ys = np.linspace(-w / 2, w / 2, nx), np.linspace(top - d, top, ny)
    x, y = np.meshgrid(xs, ys)
    g = np.random.default_rng(8)

    def noise(cx, cy):
        a = g.normal(0, 1, (max(3, int(d / cy)), max(3, int(w / cx)))).astype(np.float32)
        return cv2.resize(a, (nx, ny), interpolation=cv2.INTER_CUBIC)
    # 실이 조금씩 비뚤다
    u = x + 0.05 * noise(9, 5) + 0.02 * noise(1.5, 1.5)
    v = y + 0.16 * noise(7, 9) + 0.04 * noise(1.5, 1.5)
    pw, ph = 0.62, 0.50              # 날실 간격, 씨실 간격
    iu, iv = np.floor(u / pw), np.floor(v / ph)
    fu, fv = u / pw - iu, v / ph - iv
    over = ((iu + iv) % 2)
    weft = np.sqrt(np.clip(1 - (2 * fv - 1) ** 2, 0, 1)) * (0.45 + 0.55 * np.where(over == 1, np.sin(np.pi * fu), 0.15))
    warp = np.sqrt(np.clip(1 - (2 * fu - 1) ** 2, 0, 1)) * (0.45 + 0.55 * np.where(over == 0, np.sin(np.pi * fv), 0.15))
    thick = g.random((400,)) * 0.35 + 0.8
    height = np.maximum(weft * thick[(iv % 400).astype(int)], warp * 0.92 * thick[(iu * 7 % 400).astype(int)])
    fuzz = g.normal(0, 1, (ny, nx)).astype(np.float32)
    z = 0.75 + 0.26 * height + 0.014 * fuzz + 0.05 * noise(16, 16)
    edge = np.minimum(np.minimum(x + w / 2, w / 2 - x), np.minimum(y - top + d, top - y))
    z = np.where(edge < 0.5, z * np.sqrt(np.clip(edge / 0.5, 0, 1)), z)
    # 가장자리는 곧지 않다
    x = x + 0.22 * noise(500, 7) * (np.abs(x) / (w / 2)) ** 6
    y = y + 0.25 * noise(9, 500) * (np.abs(y - top + d / 2) / (d / 2)) ** 6
    cream, brown = np.array([0.60, 0.51, 0.39]), np.array([0.285, 0.190, 0.115])
    yarn = 1 + 0.16 * (g.random((400,))[(iv % 400).astype(int)] - 0.5) + 0.10 * noise(3.5, 0.5) * 0.5 + 0.05 * noise(20, 20)
    col = cream * yarn[..., None]
    a = np.abs(u)
    band = np.zeros_like(a, bool)
    for c, half in ((31.0, 1.9), (35.0, 0.42), (36.9, 0.42), (27.0, 0.42), (25.1, 0.42)):
        band |= np.abs(a - c - (w - 82.0) / 2) < half
    # 줄무늬는 씨실만 물들어 날실 사이로 크림색이 비친다
    dyed = band & (np.where(over == 1, weft, warp * 0.5) > 0.22)
    col = np.where(dyed[..., None], brown * yarn[..., None] * (1 + 0.12 * noise(0.8, 0.8))[..., None], col)
    col = np.clip(col * (0.62 + 0.42 * height[..., None]), 0, 1)

    me = bpy.data.meshes.new("rug")
    co = np.stack([x, y, z], -1).reshape(-1, 3)
    idx = np.arange(nx * ny).reshape(ny, nx)
    q = np.stack([idx[:-1, :-1], idx[:-1, 1:], idx[1:, 1:], idx[1:, :-1]], -1).reshape(-1, 4)
    me.vertices.add(len(co))
    me.vertices.foreach_set("co", co.ravel())
    me.loops.add(q.size)
    me.loops.foreach_set("vertex_index", q.ravel())
    me.polygons.add(len(q))
    me.polygons.foreach_set("loop_start", np.arange(0, q.size, 4))
    me.update(calc_edges=True)
    attr = me.color_attributes.new("yarn", "FLOAT_COLOR", "POINT")
    attr.data.foreach_set("color", np.concatenate([col.reshape(-1, 3), np.ones((len(co), 1))], 1).ravel())
    m, nt, out = material("yarn")
    c = add(nt, "ShaderNodeAttribute", attribute_name="yarn").outputs["Color"]
    b = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": c, "Roughness": 0.95, "Specular IOR Level": 0.1, "Sheen Weight": 0.25})
    nt.links.new(b.outputs[0], out.inputs[0])
    ob = bpy.data.objects.new("rug", me)
    me.materials.append(m)
    bpy.context.collection.objects.link(ob)

    # 술: 매듭 하나에 실 여러 가닥, 바깥으로 흩어져 바닥에 눕는다
    r = random.Random(3)
    tubes = Tubes()
    for side in (-1, 1):
        y0 = top - d + 0.8
        while y0 < top - 0.6:
            base = Vector((side * (w / 2 - 0.3), y0, 0.70))
            knot = base + Vector((side * 1.5, (r.random() - 0.5) * 0.4, -0.05))
            tubes.add([base, base.lerp(knot, 0.6), knot, knot + Vector((side * 0.5, 0, 0))], [0.42, 0.44, 0.52, 0.36], 7)
            lean = (r.random() - 0.5) * 1.6
            for _ in range(9):
                p, pts = knot + Vector((side * 0.3, (r.random() - 0.5) * 0.5, 0)), []
                heading = lean * 0.35 + (r.random() - 0.5) * 0.75
                length = 5.0 + 2.2 * r.random()
                for k in range(8):
                    pts.append(p.copy())
                    heading += (r.random() - 0.5) * 0.35
                    p = p + Vector((side * math.cos(heading), math.sin(heading), 0)) * length / 7
                    p.z = 0.16 + 0.50 * max(0.0, 1 - (k + 1) / 7) ** 1.6 + 0.10 * r.random()
                tubes.add(pts, [0.125] * 7 + [0.09], 5)
            y0 += 1.75
    yarn_mat, nt, out = material("fringe")
    n = add(nt, "ShaderNodeTexNoise", {"Vector": add(nt, "ShaderNodeTexCoord").outputs["Object"], "Scale": 0.8, "Detail": 4.0}).outputs[0]
    b = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": ramp(nt, n, [(0.3, (0.54, 0.455, 0.345)), (0.7, (0.74, 0.665, 0.545))]), "Roughness": 0.95,
                                            "Specular IOR Level": 0.1})
    nt.links.new(b.outputs[0], out.inputs[0])
    mesh_object("fringe", tubes.v, tubes.f, yarn_mat)


def over(top, below):
    """알파 합성 (BGRA uint8)."""
    a, b = top.astype(np.float32) / 255, below.astype(np.float32) / 255
    al = a[..., 3:] + b[..., 3:] * (1 - a[..., 3:])
    rgb = (a[..., :3] * a[..., 3:] + b[..., :3] * b[..., 3:] * (1 - a[..., 3:])) / np.maximum(al, 1e-6)
    return (np.clip(np.concatenate([rgb, al], 2), 0, 1) * 255 + 0.5).astype(np.uint8)


def catcher(lo, hi):
    ob = box("catch", lo, hi, plain("catch", (0.6, 0.6, 0.6), 1), 0)
    ob.is_shadow_catcher = True
    return ob


def rug(tmp, name="floor_rug", dp=330, cm=82.0, px=4):
    s = 2 if QUICK else px
    w, h = dp * s, 105 * s
    layers = []
    for sun in (True, False):
        sc = reset()
        camera(sc, w, h, FOCAL * s, -(FLOOR_LINE + 40) * s)
        rug_mesh(cm)
        room_light(sun)
        if not sun:      # 바닥에 지는 그림자만 (창살 그림자는 마루 그림에 이미 있다)
            catcher((-400, -500, -1), (400, 0, 0))
        layers.append(shoot(sc, f"{tmp}/{name}_{int(sun)}.png", 64 if sun else 40))
    save(f"{name}.webp", over(grade(layers[0], 1.12, 0.52, 0.86), layers[1]), 90)


def rug_wide(tmp):
    """펼친 폴드·태블릿의 긴 러그 (2026-12-26): 줄무늬와 술은 그대로 두고 가운데만 길다."""
    rug(tmp, "floor_rug_wide", 590, 147.0, 3)


# ---------------------------------------------------------------- 보관함

CW, CD, LEG, BODY = 96.0, 30.0, 13.2, 45.4      # 폭, 깊이, 다리, 몸통 높이 (cm). 그림 10px = 1cm
FRONT = -34.0                                    # 장 앞면의 y (벽에서 34cm)
PX_W, PX_H, LEG_Y = 1100, 696, 640               # 그림 크기, 앞다리 끝의 y
T = 2.4                                          # 판 두께
MULLION = 4.4
JAR_X = {"left": 13.9, "right": 31.9, "center": 22.9}


def glass(name, rough=0.0, tint=(1, 1, 1), ior=1.45):
    """그림자 광선은 통과시키는 유리 (속이 어두워지지 않게)."""
    m, nt, out = material(name)
    g = add(nt, "ShaderNodeBsdfGlass", {"Color": (*tint, 1), "Roughness": rough, "IOR": ior})
    t = add(nt, "ShaderNodeBsdfTransparent", {"Color": (*(0.96 * c for c in tint), 1)})
    path = add(nt, "ShaderNodeLightPath")
    f = math_node(nt, "MAXIMUM", path.outputs["Is Shadow Ray"], path.outputs["Is Diffuse Ray"])
    nt.links.new(add(nt, "ShaderNodeMixShader", {0: f, 1: g.outputs[0], 2: t.outputs[0]}).outputs[0], out.inputs[0])
    return m


def fluted_pane(x0, x1, z0, z1, y, mat):
    period, depth, n = 0.92, 0.036, 14
    cols = int((x1 - x0) / period * n)
    verts, faces = [], []
    for z in (z0, z1):
        for k in range(cols + 1):
            x = x0 + (x1 - x0) * k / cols
            t = ((x - x0) / period) % 1
            verts.append((x, y - depth * math.sqrt(max(0, 1 - (2 * t - 1) ** 2)) * 0.9, z))
        for k in range(cols + 1):
            verts.append((x0 + (x1 - x0) * k / cols, y + 0.35, z))
    m = cols + 1
    for k in range(cols):
        faces.append((k, k + 1, 2 * m + k + 1, 2 * m + k))
        faces.append((m + k + 1, m + k, 3 * m + k, 3 * m + k + 1))
    ob = mesh_object("pane", verts, faces, mat)
    return ob


def linen(name, color, fine=9.0, bump_strength=0.5):
    m, nt, out = material(name)
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    a = add(nt, "ShaderNodeTexNoise", {"Vector": add(nt, "ShaderNodeMapping", {"Vector": co, "Scale": (fine, fine, fine * 0.08)}).outputs[0], "Detail": 2.0}).outputs[0]
    b = add(nt, "ShaderNodeTexNoise", {"Vector": add(nt, "ShaderNodeMapping", {"Vector": co, "Scale": (fine * 0.08, fine * 0.08, fine)}).outputs[0], "Detail": 2.0}).outputs[0]
    weave = math_node(nt, "MULTIPLY", math_node(nt, "ADD", a, b), 0.5)
    col = mix(nt, weave, tuple(c * 0.62 for c in color), tuple(min(1, c * 1.35) for c in color))
    bump = add(nt, "ShaderNodeBump", {"Strength": bump_strength, "Distance": 0.05, "Height": weave}).outputs[0]
    s = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": col, "Roughness": 0.9, "Normal": bump, "Specular IOR Level": 0.15})
    nt.links.new(s.outputs[0], out.inputs[0])
    return m


BOWL_R, BOWL_H = 11.6, 7.4
BOWL_X = {"center": -23.0, "right": -15.2}     # 왼쪽 칸에서 그릇의 자리. 지난 다이어리가 꽂히면 오른쪽으로 비켜선다
BEAD_R = 2.25


def bowl_inside(z):
    """그릇 안쪽 반지름."""
    return (BOWL_R - 0.7) * np.sqrt(np.clip(1 - (1 - np.clip((z - 0.9) / (BOWL_H - 0.9), 0, 1)) ** 2, 0, 1)) ** 0.9


def heap(r=BEAD_R, seed=5):
    """그릇에 수북이 담긴 구슬의 보이는 윗면: 둘레 한 바퀴, 안쪽 한 바퀴, 가운데 한 알."""
    g, p = random.Random(seed), []
    for count, radius, z in ((10, BOWL_R - 0.9 - r, BOWL_H - 0.3), (5, r * 1.78, BOWL_H + 1.5), (1, 0.0, BOWL_H + 2.1)):
        turn = g.random()
        for i in range(count):
            t = (i + turn) / count * 2 * math.pi
            p.append((math.cos(t) * radius, math.sin(t) * radius, z + g.uniform(-0.25, 0.25)))
    return p


def bead_bowl(x, base):
    """왼쪽 칸의 구슬 그릇 (2027-01-01 사용자 승인): 첫날부터 나무 구슬이 담겨 있고, 받은 기념일 구슬은 앱이 그 위에 얹는다."""
    y = FRONT + 15.5
    zs = np.linspace(0, 1, 16)
    outer = [(0.001, 0.0), (4.4, 0.0), (4.6, 0.7)] + [(4.6 + (BOWL_R - 4.6) * math.sin(t * math.pi / 2), 0.7 + (BOWL_H - 0.7) * (1 - math.cos(t * math.pi / 2)) ** 0.92) for t in zs[1:]]
    inner = [(float(bowl_inside(z)), float(z)) for z in np.linspace(BOWL_H + 0.05, 0.9, 20)]
    ob = lathe("bowl", outer + [(BOWL_R - 0.35, BOWL_H + 0.16)] + inner[:-1] + [(0.001, 0.9)], plain("bowlwood", (0.115, 0.058, 0.030), 0.42), 96)
    ob.location = (x, y, base)
    mats = {k: bead_material(k) for k in ("wood", "white")}
    for i, p in enumerate(heap()):
        bpy.ops.mesh.primitive_uv_sphere_add(segments=64, ring_count=40, radius=BEAD_R, location=(x + p[0], y + p[1], base + p[2]))
        bead = bpy.context.object
        bpy.ops.object.shade_smooth()
        bead.rotation_euler = (i * 1.3, i * 0.7, i * 2.1)
        bead.data.materials.append(mats["white" if i % 3 == 1 else "wood"])


def cabinet_mesh():
    z0, z1 = LEG, LEG + BODY
    x0, x1, y0, y1 = -CW / 2, CW / 2, FRONT, FRONT + CD
    h, v = (lambda s, t=0.0: oak("oak", "x", s, t)), (lambda s, t=0.0: oak("oak", "z", s, t))
    box("top", (x0 - 0.7, y0 - 0.7, z1 - T), (x1 + 0.7, y1, z1), h(1), 0.28)
    box("bottom", (x0, y0, z0), (x1, y1, z0 + T), h(2), 0.16)
    box("left", (x0, y0, z0 + T), (x0 + T, y1, z1 - T), v(3), 0.12)
    box("right", (x1 - T, y0, z0 + T), (x1, y1, z1 - T), v(4), 0.12)
    box("back", (x0 + T, y1 - 1, z0 + T), (x1 - T, y1, z1 - T), oak("back", "z", 6, -0.12), 0)
    # 다리와 가로대
    for px, py in ((x0 + 5.5, y0 + 3.4), (x1 - 5.5, y0 + 3.4), (x0 + 5.5, y1 - 3.4), (x1 - 5.5, y1 - 3.4)):
        ob = lathe("leg", rounded([(0.001, 0), (1.12, 0), (1.72, LEG + 0.2), (0.001, LEG + 0.2)], 0.14), v(int(px * 7 + py) + 90), 48)
        ob.location = (px, py, 0)
    box("apron", (x0 + 6, y0 + 2.6, z0 - 2.7), (x1 - 6, y0 + 4.2, z0), h(7), 0.1)
    # 미닫이문 두 짝: 왼쪽 문이 뒤, 오른쪽 문이 앞
    fw = 3.3
    pane = glass("fluted", 0.05, (0.985, 0.99, 0.975))
    for i, (a, b, depth) in enumerate(((x0 + T, MULLION / 2, 2.3), (-MULLION / 2, x1 - T, 0.6))):
        y, th = y0 + depth, 1.5
        lo, hi = z0 + T + 0.1, z1 - T - 0.1
        box("stile", (a, y, lo), (a + (MULLION if i else fw), y + th, hi), v(20 + i), 0.10)
        box("stile", (b - (fw if i else MULLION), y, lo), (b, y + th, hi), v(30 + i), 0.10)
        ia, ib = a + (MULLION if i else fw), b - (fw if i else MULLION)
        box("rail", (ia, y, lo), (ib, y + th, lo + fw), h(40 + i), 0.10)
        box("rail", (ia, y, hi - fw), (ib, y + th, hi), h(50 + i), 0.10)
        fluted_pane(ia - 0.1, ib + 0.1, lo + fw - 0.1, hi - fw + 0.1, y + 0.75, pane)
    knob = lathe("knob", rounded([(0.45, 0), (0.45, 0.9), (0.95, 1.1), (0.95, 2.0), (0.001, 2.1)], 0.18), v(77, -0.15), 40)
    knob.rotation_euler = (math.pi / 2, 0, 0)
    knob.location = (x1 - T - fw / 2, y0 + 0.6, z0 + BODY * 0.5)
    # 안쪽 바닥판: 아래 문틀 높이까지 올려 세운 것들의 밑동이 문틀에 가리지 않는다
    box("inner", (x0 + T, y0 + 4.4, z0 + T), (x1 - T, y1 - 1, z0 + T + 2.7), h(60), 0.05)
    return z0 + T + 2.7


# 앱의 우유병 (JarShape.vase 와 같은 윤곽): 높이 1 에 대한 (반지름, 높이)
JAR_H = 25.5
JAR = [(0.200, 0.000), (0.245, 0.012), (0.256, 0.060), (0.258, 0.60), (0.246, 0.68), (0.205, 0.765), (0.168, 0.82), (0.160, 0.86), (0.172, 0.93), (0.190, 0.985), (0.190, 1.0)]


def jar_radius(z):
    zs = [p[1] * JAR_H for p in JAR]
    return np.interp(z, zs, [p[0] * JAR_H for p in JAR])


def pile(n=100, r=1.33, seed=2):
    """구슬 100알을 병 안에 쌓는다 (위치 보정 방식의 간단한 물리)."""
    g = np.random.default_rng(seed)
    p = np.stack([g.uniform(-3, 3, n), g.uniform(-3, 3, n), np.linspace(3, 34, n)], 1)
    old = p.copy()
    for _ in range(1500):
        vel = np.clip(p - old, -0.6, 0.6) * 0.985
        old = p.copy()
        p = p + vel - np.array([0, 0, 0.006])
        for _ in range(8):
            d = p[:, None] - p[None]
            dist = np.sqrt((d ** 2).sum(-1)) + np.eye(n) * 99
            push = np.clip(2 * r - dist, 0, None)
            p = p + (d / dist[..., None] * push[..., None] * 0.42).sum(1)
            rad = np.hypot(p[:, 0], p[:, 1])
            lim = np.where(p[:, 2] > JAR_H * 0.6, 0.25 * JAR_H, jar_radius(p[:, 2])) - 0.35 - r
            k = np.minimum(1, lim / np.maximum(rad, 1e-6))
            p[:, :2] *= k[:, None]
            p[:, 2] = np.maximum(p[:, 2], 1.15 + r)
    return p


def bead_material(kind):
    m, nt, out = material(kind)
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    seed = add(nt, "ShaderNodeObjectInfo").outputs["Random"]
    shift = add(nt, "ShaderNodeVectorMath", {0: co, 1: add(nt, "ShaderNodeCombineXYZ", {0: math_node(nt, "MULTIPLY", seed, 90.0)}).outputs[0]}).outputs[0]
    mp = add(nt, "ShaderNodeMapping", {"Vector": shift, "Scale": (0.5, 0.5, 3.4)}).outputs[0]
    n = add(nt, "ShaderNodeTexNoise", {"Vector": mp, "Scale": 1.6, "Detail": 4.0, "Distortion": 0.8}).outputs[0]
    if kind == "wood":
        col = ramp(nt, n, [(0.3, (0.64, 0.41, 0.215)), (0.55, (0.52, 0.30, 0.135)), (0.8, (0.33, 0.165, 0.065))])
        col = add(nt, "ShaderNodeHueSaturation", {"Color": col, "Value": math_node(nt, "ADD", 0.80, math_node(nt, "MULTIPLY", seed, 0.45))}).outputs[0]
    else:
        col = ramp(nt, n, [(0.3, (0.83, 0.79, 0.71)), (0.8, (0.70, 0.64, 0.54))])
    b = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": col, "Roughness": 0.42})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


def jar(kind, x, base):
    y = FRONT + 11.0
    outer = rounded([(0.001, 0.0)] + [(r * JAR_H, z * JAR_H) for r, z in JAR], 0.6, 4)
    inner = [(max(r - 0.33, 0.001), max(z, 1.05)) for r, z in outer][::-1]
    j = lathe("jar", outer + [(outer[-1][0] - 0.16, outer[-1][1] + 0.12)] + inner, glass("jar", 0.0, (0.975, 0.99, 0.98)), 96)
    cork = lathe("cork", rounded([(0.001, JAR_H - 2.0), (4.35, JAR_H - 2.0), (4.45, JAR_H + 0.12), (5.35, JAR_H + 0.15), (5.35, JAR_H + 1.9), (0.001, JAR_H + 1.9)], 0.25), None or cork_material(), 72)
    for ob in (j, cork):
        ob.location = (x, y, base)
    mats = {k: bead_material(k) for k in ("wood", "white")}
    bpy.ops.mesh.primitive_uv_sphere_add(segments=32, ring_count=20, radius=1.33)
    proto = bpy.context.object
    proto.data.polygons.foreach_set("use_smooth", np.ones(len(proto.data.polygons), bool))
    meshes = {}
    for k, m in mats.items():
        meshes[k] = proto.data.copy()
        meshes[k].materials.append(m)
    bpy.data.objects.remove(proto)
    r = random.Random(4)
    for i, p in enumerate(PILE):
        k = kind if kind != "mixed" else ("wood" if i % 2 else "white")
        ob = bpy.data.objects.new("bead", meshes[k])
        ob.location = (x + p[0], y + p[1], base + p[2])
        ob.rotation_euler = (r.random() * 6, r.random() * 6, r.random() * 6)
        bpy.context.collection.objects.link(ob)
    # 병목의 삼끈과 이름표
    tubes = Tubes()
    neck = 0.160 * JAR_H + 0.18
    for turn in range(3):
        tubes.add([Vector((x + math.cos(a) * neck, y + math.sin(a) * neck, base + 0.855 * JAR_H + turn * 0.33)) for a in np.linspace(0, 2 * math.pi, 49)], [0.19] * 49, 7)
    knot = Vector((x + 1.6, y - neck + 0.1, base + 0.86 * JAR_H))
    tag = Vector((x + 3.0, y - 0.258 * JAR_H - 0.25, base + 0.70 * JAR_H))
    tubes.add([knot, knot.lerp(tag, 0.5) + Vector((0, -0.6, 0)), tag], [0.12] * 3, 6)
    mesh_object("twine", tubes.v, tubes.f, plain("twine", (0.42, 0.29, 0.15), 0.95))
    t = box("tag", (-1.7, -0.06, -5.2), (1.7, 0.06, 0.5), linen("kraft", (0.44, 0.285, 0.15)), 0.05)
    t.location, t.rotation_euler = tag, (0.0, -0.16, 0)


def cork_material():
    m, nt, out = material("cork")
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    n = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 1.7, "Detail": 6.0}).outputs[0]
    v = ramp(nt, add(nt, "ShaderNodeTexVoronoi", {"Vector": co, "Scale": 1.3}).outputs[0], [(0.08, (1, 1, 1)), (0.2, (0, 0, 0))])
    col = mix(nt, math_node(nt, "MULTIPLY", v, 0.6), ramp(nt, n, [(0.3, (0.56, 0.37, 0.20)), (0.7, (0.40, 0.235, 0.11))]), (0.18, 0.09, 0.04))
    b = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": col, "Roughness": 0.9})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


PILE = None


def cabinet_scene(kind=None, slot=None, shadow=False, bowl=None):
    sc = reset()
    s = 1100 / PX_W
    # 장 앞면에서 10px = 1cm
    d = WALL_D + FRONT
    focal = 10.0 * d * s
    camera(sc, PX_W, PX_H, focal, LEG_Y - focal * CAM_H / (d + 3.4))
    base = cabinet_mesh()
    if bowl:
        bead_bowl(BOWL_X[bowl], base)
    if kind:
        jar(kind, JAR_X[slot], base)
    if shadow:
        catcher((-400, -500, -1), (400, 1, 0))
        catcher((-400, 0.5, 0), (400, 2, 300))
    world(0.55, (1.0, 0.95, 0.88))
    light("AREA", (-330, -400, 330), (0, -20, 30), 1050000, 110, (1, 0.93, 0.82))
    # 유리 너머가 보이게 칸 안을 옅게 밝힌다
    for cx in (-23, 23):
        inside = light("AREA", (cx, FRONT + 18, LEG + BODY - T - 0.6), (cx, FRONT + 14, 0), 3600, 17, (1, 0.93, 0.82))
        inside.visible_camera = inside.visible_glossy = inside.visible_transmission = False
    return sc


GLASS = ((129, 117, 527, 451), (572, 120, 972, 457))   # 두 유리의 그림 자리 (x0, y0, x1, y1)


def finish_glass(img):
    """유리 부분만 다듬는다: 뿌연 색을 또렷하게 하고, 골마다 가는 빛과 그늘을 얹어 세로 줄이 읽히게 한다."""
    out = img.astype(np.float32)
    for x0, y0, x1, y1 in GLASS:
        part = out[y0:y1, x0:x1, :3] / 255
        grey = part.mean(2, keepdims=True)
        part = grey + (part - grey) * 1.10
        part = np.clip((part - 0.42) * 1.22 + 0.43, 0, 1)
        part = part * np.array([0.90, 0.965, 1.03], np.float32)     # 유리의 푸른 기를 뺀다 (BGR)
        t = (np.arange(x1 - x0) / 9.06) % 1
        lit, dark = np.exp(-((t - 0.28) / 0.13) ** 2), np.exp(-((t - 0.97) / 0.10) ** 2) + np.exp(-((t + 0.03) / 0.10) ** 2)
        part = part * (1 - 0.13 * dark[None, :, None]) + 0.055 * lit[None, :, None]
        out[y0:y1, x0:x1, :3] = np.clip(part, 0, 1) * 255
    return (out + 0.5).astype(np.uint8)


CABINET_GRADE = (1.20, 0.50, 0.95, 1.01)     # 장과 병 겹은 같은 마감이어야 이음매가 보이지 않는다
SHRINK = 0.8   # 앱에는 1100px 장을 880px 로 줄여 넣는다 (화면에서 280dp, 메모리 절약)
JAR_CROP = {"center": (575, 965), "left": (575, 790), "right": (760, 965)}   # 병 그림에서 남기는 가로 자리 (1100px 기준)
JAR_ROWS = (90, 470)                                                         # 세로 자리. ArchiveCabinet.kt 의 JarSlot 과 같아야 한다


def shrink(img, w, h):
    """투명한 곳의 검정이 번지지 않게 알파를 곱해 줄인다."""
    f = img.astype(np.float32) / 255
    f[..., :3] *= f[..., 3:]
    f = cv2.resize(f, (w, h), interpolation=cv2.INTER_AREA)
    f[..., :3] /= np.maximum(f[..., 3:], 1e-4)
    return (np.clip(f, 0, 1) * 255 + 0.5).astype(np.uint8)


def cabinet(tmp):
    shoot(cabinet_scene(), f"{tmp}/cabinet.png", 200)
    shoot(cabinet_scene(shadow=True), f"{tmp}/cabinet_shadow.png", 40)
    pack_cabinet(tmp)


def pack_cabinet(tmp):
    img = grade(finish_glass(cv2.imread(f"{tmp}/cabinet.png", cv2.IMREAD_UNCHANGED)), *CABINET_GRADE)
    dark = cv2.imread(f"{tmp}/cabinet_shadow.png", cv2.IMREAD_UNCHANGED).astype(np.float32)
    # 넓게 깔린 옅은 그늘은 덜고(벽·마루가 이미 밝기를 갖고 있다) 그림 가장자리에서 0 이 되게 한다
    a = np.clip((dark[..., 3] / 255 - 0.42) / 0.58, 0, 1) * 0.42
    ys, xs = np.mgrid[0:PX_H, 0:PX_W].astype(np.float32)
    rim = np.minimum(np.minimum(xs, PX_W - 1 - xs) / 60, np.minimum(ys, PX_H - 1 - ys) / 40)
    a = cv2.GaussianBlur(a, (0, 0), 2) * np.clip(rim, 0, 1)
    shade = np.dstack([np.zeros((PX_H, PX_W, 3), np.float32), a * 255]).astype(np.uint8)
    save("archive_cabinet.webp", shrink(over(img, shade), round(PX_W * SHRINK), round(PX_H * SHRINK)), 93)


def jar_window(slot):
    """병이 비치는 유리 부분 (x0, x1, y0, y1). 두 병이면 왼쪽·오른쪽 반쪽이 가운데서 서서히 이어진다."""
    def px(x):
        return PX_W / 2 + x * 9.85
    return (px(2.6 if slot != "right" else 21.4), px(42.0 if slot != "left" else 24.4),
            LEG_Y - (LEG + BODY - 4) * 10, LEG_Y - (LEG + 4) * 10)


BOWL_CROP = (115, 541, 100, 470)       # 그릇 겹의 자리 (x0, x1, y0, y1). ArchiveCabinet.kt 와 같아야 한다


def bowls(tmp):
    """왼쪽 유리 너머의 그릇. 장 그림 위에 얹는 겹이다."""
    x0, x1, y0, y1 = BOWL_CROP
    for slot in BOWL_X:
        sc = cabinet_scene(bowl=slot)
        sc.render.use_border = True
        sc.render.border_min_x, sc.render.border_max_x = x0 / PX_W, x1 / PX_W
        sc.render.border_min_y, sc.render.border_max_y = 1 - y1 / PX_H, 1 - y0 / PX_H
        shoot(sc, f"{tmp}/bowl_{slot}.png", 24 if "--quick" in sys.argv else 200)
    pack_bowls(tmp)


def pack_bowls(tmp):
    x0, x1, y0, y1 = BOWL_CROP
    ramp_ = lambda n: np.clip(np.minimum(np.arange(n), np.arange(n)[::-1]) / 10.0, 0, 1)
    for slot in BOWL_X:
        img = grade(finish_glass(cv2.imread(f"{tmp}/bowl_{slot}.png", cv2.IMREAD_UNCHANGED)), *CABINET_GRADE)[y0:y1, x0:x1]
        img[..., 3] = (img[..., 3] * ramp_(y1 - y0)[:, None] * ramp_(x1 - x0)[None]).astype(np.uint8)
        save(f"archive_bowl_{slot}.webp", shrink(img, round((x1 - x0) * SHRINK), round((y1 - y0) * SHRINK)), 92)


JARS = [(kind, slot) for kind in ("wood", "white", "mixed") for slot in ("center", "left", "right")]


def jars(tmp):
    global PILE
    PILE = pile()
    for kind, slot in JARS:
        sc = cabinet_scene(kind, slot)
        a, b, top, bottom = jar_window(slot)
        sc.render.use_border = True
        sc.render.border_min_x, sc.render.border_max_x = (a - 14) / PX_W, (b + 14) / PX_W
        sc.render.border_min_y, sc.render.border_max_y = 1 - (bottom + 14) / PX_H, 1 - (top - 14) / PX_H
        shoot(sc, f"{tmp}/jar_{kind}_{slot}.png", 128)
    pack_jars(tmp)


def pack_jars(tmp):
    xs, ys, soft = np.arange(PX_W, dtype=np.float32), np.arange(PX_H, dtype=np.float32), 14.0
    for kind, slot in JARS:
        img = grade(finish_glass(cv2.imread(f"{tmp}/jar_{kind}_{slot}.png", cv2.IMREAD_UNCHANGED)), *CABINET_GRADE)
        a, b, top, bottom = jar_window(slot)
        mx = np.clip((xs - a) / soft, 0, 1) * np.clip((b - xs) / soft, 0, 1)
        my = np.clip((ys - top) / soft, 0, 1) * np.clip((bottom - ys) / soft, 0, 1)
        img[..., 3] = (img[..., 3] * my[:, None] * mx[None]).astype(np.uint8)
        (x0, x1), (y0, y1) = JAR_CROP[slot], JAR_ROWS
        part = shrink(img[y0:y1, x0:x1], round((x1 - x0) * SHRINK), round((y1 - y0) * SHRINK))
        save(f"archive_jar_{kind}_{slot}.webp", part, 92)


def pack(tmp):
    """이미 찍은 PNG 로 보관함 그림만 다시 만든다 (유리 마감을 고칠 때)."""
    pack_floor(tmp)
    pack_cabinet(tmp)
    if os.path.exists(f"{tmp}/jar_wood_left.png"):
        pack_jars(tmp)


if __name__ == "__main__":
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    wanted = [a for a in sys.argv[2:] if not a.startswith("--")] or ["floor", "rug", "cabinet", "bowls", "jars"]
    for one in wanted:
        {"floor": floor, "rug": rug, "rug_wide": rug_wide, "cabinet": cabinet, "bowls": bowls, "jars": jars, "pack": pack}[one](folder)
