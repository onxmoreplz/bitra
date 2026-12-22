"""다이어리 화면의 탁상 달력과 줄 노트를 3D 로 만들어 실사 렌더링한다 (Blender Cycles, 2026-12-22 사진 시안).

  diary_card.webp         받침에 비스듬히 기댄 달력 종이 묶음 (글자는 앱이 얹는다)
  diary_stand.webp        종이 앞을 덮는 원목 받침과 책상 그림자
  diary_book_page.webp    목록과 글 화면의 노트 오른쪽 쪽 (메인 화면 diary_book.webp 와 같은 고동색 리넨 표지). 왼쪽 쪽은 화면 밖으로 이어진다. 가운데는 세로로 이어 붙일 수 있다

모두 같은 카메라(60도로 내려다보는 직교)와 같은 왼쪽 위 창빛으로 찍어 한 책상 위에 놓인 것처럼 맞는다. 책상은 흰색이라 그리지 않고 그림자만 남긴다.
1cm = 33dp, 그림은 1dp = 3px. 사진·AI 그림은 재료로 쓰지 않는다.
사용: python scripts/diary/render_diary_desk.py <임시폴더> [month|page ...] [--quick]   (저장소 루트에서)
"""
import math
import os
import sys

import bpy
import cv2
import numpy as np
from mathutils import Matrix, Vector

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "main"))
from render_props import shade_only  # noqa: E402
from render_room import (  # noqa: E402
    QUICK, add, box, light, material, math_node, mesh_object, mix, over, plain, ramp, reset, shoot, world)

OUT = os.path.join(HERE, "..", "..", "feature/diary/src/main/res/drawable-nodpi")
DP = 33.0                          # 1cm = 33dp
PX = 1.5 if QUICK else 3.0         # 1dp = 3px
PITCH = math.radians(60)           # 책상을 내려다보는 각
LEAN = math.radians(30)            # 달력 종이가 뒤로 기댄 각
UP_Y, UP_Z = math.sin(PITCH), math.cos(PITCH)      # 책상에서 1cm 멀어질 때 / 1cm 높아질 때 화면에서 올라가는 cm


def save(name, bgra, quality=92):
    path = os.path.join(OUT, name)
    cv2.imwrite(path, bgra, [cv2.IMWRITE_WEBP_QUALITY, quality])
    print(name, bgra.shape[1], "x", bgra.shape[0], os.path.getsize(path) // 1024, "KB", flush=True)


def view(sc, w_dp, h_dp, x_dp, y_dp, px=PX):
    """직교 카메라. 책상 위의 원점 (0,0,0) 이 그림의 (x_dp, y_dp) 에 온다."""
    cam = bpy.data.cameras.new("c")
    cam.type, cam.sensor_fit, cam.ortho_scale = "ORTHO", "HORIZONTAL", w_dp / DP
    cam.clip_end = 500
    ob = bpy.data.objects.new("c", cam)
    up = Vector((0, UP_Y, UP_Z))
    centre = Vector(((w_dp / 2 - x_dp) / DP, 0, 0)) + up * ((y_dp - h_dp / 2) / DP)
    ob.location = centre + Vector((0, -math.cos(PITCH), math.sin(PITCH))) * 120
    ob.rotation_euler = (math.pi / 2 - PITCH, 0, 0)
    bpy.context.collection.objects.link(ob)
    sc.camera = ob
    sc.render.resolution_x, sc.render.resolution_y = round(w_dp * px), round(h_dp * px)


def window(k=1.0):
    """왼쪽 위 창에서 드는 볕과 방 안의 약한 반사광. 해라서 어느 자리나 밝기가 같다."""
    world(0.50, (0.97, 0.98, 1.0))
    light("SUN", (-58, 15, 60), (0, 0, 0), 2.80 * k, 0.30, (1, 0.945, 0.86))


def desk_plane(catch):
    """책상. catch 면 그림자만 받고, 아니면 물체에 흰 반사광만 준다 (화면에는 안 보인다)."""
    if catch:
        ob = box("desk", (-60, -60, -1), (60, 60, 0), plain("c", (0.6, 0.6, 0.6), 1), 0)
        ob.is_shadow_catcher = True
    else:
        ob = box("desk", (-60, -60, -1), (60, 60, 0), plain("c", (0.80, 0.79, 0.77), 0.8), 0)
        ob.visible_camera = False


def layered(tmp, name, frame, build, strength=0.50, rim=(6, 6), caster=None, clear=None):
    """물체 그림 위에 책상 그림자를 합친다. caster 는 그림자를 찍을 때의 물체, clear 는 그림자를 비울 자리(알파)."""
    shots = []
    for cast in (False, True):
        sc = reset()
        view(sc, *frame)
        (caster if cast and caster else build)()
        desk_plane(cast)
        window()
        shots.append(shoot(sc, f"{tmp}/{name}_{int(cast)}.png", 56 if not cast else 32))
    shade = shade_only(shots[1], strength, 0.03, (rim[0] * PX, rim[1] * PX))
    if clear is not None:
        shade[..., 3] = (shade[..., 3] * (1 - clear.astype(np.float32) / 255)).astype(np.uint8)
    return over(shots[0], shade)


def cotton(name, color=(0.93, 0.915, 0.89), tooth=0.35):
    """면 섬유가 섞인 두꺼운 활판 종이."""
    m, nt, out = material(name)
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    fine = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 13.0, "Detail": 5.0, "Roughness": 0.65}).outputs[0]
    pulp = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 1.4, "Detail": 3.0}).outputs[0]
    col = ramp(nt, math_node(nt, "ADD", math_node(nt, "MULTIPLY", fine, 0.6), math_node(nt, "MULTIPLY", pulp, 0.4)),
               [(0.30, tuple(c * 0.955 for c in color)), (0.68, color)])
    b = add(nt, "ShaderNodeBsdfPrincipled", {
        "Base Color": col, "Roughness": 0.95, "Specular IOR Level": 0.1,
        "Normal": add(nt, "ShaderNodeBump", {"Strength": tooth, "Distance": 0.012, "Height": fine}).outputs[0]})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


def ash(name):
    """작은 토막의 물푸레·오크 결: 곧게 흐르다 살짝 굽는 나이테 줄, 줄을 따라 몰린 가는 물관, 손때 묻은 오일 마감의 얼룩."""
    m, nt, out = material(name)
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    sway = add(nt, "ShaderNodeTexNoise", {"Vector": add(nt, "ShaderNodeMapping", {"Vector": co, "Scale": (0.22, 0.5, 0.5)}).outputs[0], "Scale": 1.0, "Detail": 2.0}).outputs["Color"]
    co = add(nt, "ShaderNodeVectorMath", {0: co, 1: add(nt, "ShaderNodeVectorMath", {0: sway, 1: (0.0, 0.26, 0.26)}, operation="MULTIPLY").outputs[0]}).outputs[0]

    def at(sx, sy, sz, detail=2.0, rough=0.5, seed=0.0):
        v = add(nt, "ShaderNodeMapping", {"Vector": co, "Scale": (sx, sy, sz), "Location": (3.7 + seed, 1.9, 8.3)}).outputs[0]
        return add(nt, "ShaderNodeTexNoise", {"Vector": v, "Scale": 1.0, "Detail": detail, "Roughness": rough}).outputs[0]
    # 나이테: 토막 뒤쪽 아래에 나무 심이 있는 동심원. 봄철 쪽은 천천히, 가을 쪽은 또렷하게 짙어진다
    sep = add(nt, "ShaderNodeSeparateXYZ", {0: co})
    y = math_node(nt, "ADD", sep.outputs[1], 1.6)
    z = math_node(nt, "ADD", sep.outputs[2], 5.4)
    far = math_node(nt, "SQRT", math_node(nt, "ADD", math_node(nt, "MULTIPLY", y, y), math_node(nt, "MULTIPLY", z, z)))
    year = math_node(nt, "FRACT", math_node(nt, "ADD", math_node(nt, "MULTIPLY", far, 5.2), math_node(nt, "MULTIPLY", at(0.10, 0.9, 0.9), 0.9)))
    late = ramp(nt, year, [(0.0, (0.25, 0.25, 0.25)), (0.10, (0, 0, 0)), (0.62, (0.30, 0.30, 0.30)), (0.93, (1, 1, 1)), (1.0, (0.25, 0.25, 0.25))])
    fibre = at(0.8, 44, 44, 4.0, 0.62)
    patch = at(0.5, 1.1, 1.1, 3.0, 0.5, 5.0)
    early = ramp(nt, year, [(0.0, (1, 1, 1)), (0.30, (0.15, 0.15, 0.15)), (1.0, (0.4, 0.4, 0.4))])
    pore = ramp(nt, at(2.2, 62, 62, 1.0, 0.5, 9.0), [(0.62, (0, 0, 0)), (0.74, (1, 1, 1))])
    pore = math_node(nt, "MULTIPLY", pore, early)
    f = math_node(nt, "ADD", math_node(nt, "MULTIPLY", late, 0.30), math_node(nt, "MULTIPLY", fibre, 0.42))
    f = math_node(nt, "ADD", f, math_node(nt, "MULTIPLY", patch, 0.34))
    col = ramp(nt, f, [(0.26, (0.640, 0.455, 0.290)), (0.52, (0.545, 0.365, 0.215)), (0.82, (0.400, 0.240, 0.125))])
    col = mix(nt, math_node(nt, "MULTIPLY", pore, 0.55), col, (0.20, 0.110, 0.055))
    h = math_node(nt, "SUBTRACT", math_node(nt, "MULTIPLY", fibre, 0.45), math_node(nt, "MULTIPLY", pore, 0.8))
    b = add(nt, "ShaderNodeBsdfPrincipled", {
        "Base Color": col, "Specular IOR Level": 0.38, "Roughness": math_node(nt, "ADD", 0.40, math_node(nt, "MULTIPLY", patch, 0.22)),
        "Normal": add(nt, "ShaderNodeBump", {"Strength": 0.20, "Distance": 0.008, "Height": h}).outputs[0]})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


def cloth(name, color):
    """메인 다이어리 표지의 고동색 리넨: 씨실·날실이 번갈아 오르내리는 평직. xy 평면."""
    m, nt, out = material(name)
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    warp = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 2.2, "Detail": 2.0}).outputs["Color"]
    co = add(nt, "ShaderNodeVectorMath", {0: co, 1: add(nt, "ShaderNodeVectorMath", {0: warp, 1: (0.035, 0.035, 0)}, operation="MULTIPLY").outputs[0]}).outputs[0]
    sep = add(nt, "ShaderNodeSeparateXYZ", {0: co})
    n = 23.0                                        # 1cm 에 실 23올
    u, v = (math_node(nt, "MULTIPLY", sep.outputs[i], n) for i in (0, 1))
    su, sv = (math_node(nt, "ABSOLUTE", math_node(nt, "SINE", math_node(nt, "MULTIPLY", c, math.pi))) for c in (u, v))
    check = math_node(nt, "MODULO", math_node(nt, "ADD", math_node(nt, "ADD", math_node(nt, "FLOOR", u), math_node(nt, "FLOOR", v)), 4000.0), 2.0)
    a = math_node(nt, "MULTIPLY", su, math_node(nt, "ADD", 0.45, math_node(nt, "MULTIPLY", check, 0.55)))
    b_ = math_node(nt, "MULTIPLY", sv, math_node(nt, "SUBTRACT", 1.0, math_node(nt, "MULTIPLY", check, 0.55)))
    weave = math_node(nt, "MAXIMUM", a, b_)
    slub1 = add(nt, "ShaderNodeTexNoise", {"Vector": add(nt, "ShaderNodeMapping", {"Vector": co, "Scale": (n, 0.7, 1)}).outputs[0], "Scale": 1.0, "Detail": 2.0}).outputs[0]
    slub2 = add(nt, "ShaderNodeTexNoise", {"Vector": add(nt, "ShaderNodeMapping", {"Vector": co, "Scale": (0.7, n, 1)}).outputs[0], "Scale": 1.0, "Detail": 2.0}).outputs[0]
    slub = math_node(nt, "MULTIPLY", math_node(nt, "ADD", slub1, slub2), 0.5)
    tone = math_node(nt, "ADD", math_node(nt, "MULTIPLY", weave, 0.45), math_node(nt, "MULTIPLY", slub, 0.75))
    col = ramp(nt, tone, [(0.35, tuple(c * 0.48 for c in color)), (0.65, color), (0.95, tuple(min(1, c * 1.55) for c in color))])
    s = add(nt, "ShaderNodeBsdfPrincipled", {
        "Base Color": col, "Roughness": 0.92, "Specular IOR Level": 0.12, "Sheen Weight": 0.10,
        "Normal": add(nt, "ShaderNodeBump", {"Strength": 0.55, "Distance": 0.02, "Height": weave}).outputs[0]})
    nt.links.new(s.outputs[0], out.inputs[0])
    return m


def outline(x0, y0, x1, y1, r_left, r_right, steps=14):
    """둥근 네모 윤곽 (반시계). 왼쪽·오른쪽 모서리 반지름이 다르다."""
    p = []
    for cx, cy, r, a0 in ((x1 - r_right, y0 + r_right, r_right, -90), (x1 - r_right, y1 - r_right, r_right, 0),
                          (x0 + r_left, y1 - r_left, r_left, 90), (x0 + r_left, y0 + r_left, r_left, 180)):
        p += [(cx + r * math.cos(math.radians(a0 + 90 * i / steps)), cy + r * math.sin(math.radians(a0 + 90 * i / steps))) for i in range(steps + 1)]
    return p


def slab(name, points, thick, mat, bevel, axis="y"):
    """윤곽을 두께만큼 밀어낸 판. axis=y 는 서 있는 판(점은 x,z), z 는 누운 판(점은 x,y)."""
    n = len(points)
    if axis == "y":
        v = [(x, 0, z) for x, z in points] + [(x, thick, z) for x, z in points]
    else:
        v = [(x, y, thick) for x, y in points] + [(x, y, 0) for x, y in points]
    f = [tuple(range(n)), tuple(range(n, 2 * n))[::-1]] + [(i, n + i, n + (i + 1) % n, (i + 1) % n) for i in range(n)]
    ob = mesh_object(name, v, f, mat, smooth=False)
    if bevel:
        b = ob.modifiers.new("b", "BEVEL")
        b.width, b.segments, b.limit_method, b.angle_limit = bevel, 3, "ANGLE", 1.0
    return ob


# ---------------------------------------------------------------- 달력

def cards(width, length, r, groove, floor):
    """홈에 꽂혀 뒤로 기댄 두꺼운 종이 네 장. 뒷장은 조금씩 어긋나 가장자리가 보인다."""
    paper = cotton("paper", (0.80, 0.785, 0.75), 0.45)
    tilt = Matrix.Rotation(-LEAN, 4, "X")
    for i, (dx, dz, turn) in enumerate(((0, 0, 0), (0.055, 0.045, 0.24), (-0.065, 0.070, -0.32), (0.030, 0.130, 0.12))):
        pts = [p for p in outline(-width / 2, 0, width / 2, length, r, r) if p[1] > length / 2]
        ob = slab(f"card{i}", [(-width / 2, 0), (width / 2, 0)] + pts, 0.055, paper, 0.014)
        ob.matrix_world = Matrix.Translation((0, groove, floor)) @ tilt @ Matrix.Translation((dx, i * 0.075, dz)) @ Matrix.Rotation(math.radians(turn), 4, "Y")


def stand(width, depth, tall, groove, floor):
    """한 덩어리로 깎은 낮은 받침: 위에서 보면 네 귀가 둥글고, 모서리를 사포로 눌러 굴렸다. 종이보다 좁아 종이 양 끝이 받침 밖으로 나온다."""
    ob = slab("stand", outline(-width / 2, 0, width / 2, depth, 0.42, 0.42, 12), tall, ash("ash"), 0, "z")
    soft = ob.modifiers.new("soft", "BEVEL")
    soft.width, soft.segments, soft.limit_method, soft.angle_limit = 0.17, 8, "ANGLE", 1.0
    lean = math.tan(LEAN)
    a, b = groove - 0.05, groove + 0.40
    low, high = floor, tall + 1
    prof = [(a, low), (b, low), (b + (high - low) * lean, high), (a + (high - low) * lean, high)]
    v = [(-width, y, z) for y, z in prof] + [(width, y, z) for y, z in prof]
    n = len(prof)
    f = [tuple(range(n)), tuple(range(n, 2 * n))[::-1]] + [(i, n + i, n + (i + 1) % n, (i + 1) % n) for i in range(n)]
    slot = mesh_object("slot", v, f, plain("slot", (0.4, 0.25, 0.13), 0.8), smooth=False)
    for one in (ob, slot):
        bpy.context.view_layer.objects.active = one
        bpy.ops.object.mode_set(mode="EDIT")
        bpy.ops.mesh.select_all(action="SELECT")
        bpy.ops.mesh.normals_make_consistent(inside=False)
        bpy.ops.object.mode_set(mode="OBJECT")
    slot.hide_render = slot.hide_viewport = True
    saw = ob.modifiers.new("saw", "BOOLEAN")
    saw.object, saw.operation, saw.solver = slot, "DIFFERENCE", "EXACT"
    edge = ob.modifiers.new("edge", "BEVEL")
    edge.width, edge.segments, edge.limit_method, edge.angle_limit = 0.035, 3, "ANGLE", 0.9


def calendar(tmp, name, card_w, seen, r, wood_w, depth, tall, groove, margin, above, below):
    """seen: 받침 위로 보이는 종이 높이(dp). 종이 그림과, 종이 자리를 비운 받침 그림(그림자 포함)을 같은 자리에서 찍는다."""
    floor = tall - 0.62
    along = math.sin(LEAN) * UP_Y + math.cos(LEAN) * UP_Z            # 종이를 따라 1cm 올라갈 때 화면에서 오르는 cm
    base = groove * UP_Y + floor * UP_Z                              # 홈 바닥
    lip = (groove - 0.05 + (tall - floor) * math.tan(LEAN)) * UP_Y + tall * UP_Z      # 종이를 가리는 턱
    length = (seen / DP + lip - base) / along
    w = max(wood_w, card_w) * DP + margin * 2
    front = above + seen + lip * DP
    h = front + below
    frame = (w, h, w / 2, front)
    build = lambda: (cards(card_w, length, r, groove, floor), stand(wood_w, depth, tall, groove, floor))

    def card_only():
        build()
        bpy.data.objects["stand"].visible_camera = False

    def stand_only():
        build()
        for ob in bpy.data.objects:
            if ob.name.startswith("card"):
                ob.is_holdout = True
    sc = reset()
    view(sc, *frame)
    card_only()
    desk_plane(False)
    window()
    card = shoot(sc, f"{tmp}/{name}_card.png", 56)
    # 종이는 빛을 비스듬히 받아 어둡게 찍힌다. 앞장이 창가의 흰 종이로 보이게 밝기와 흰색을 맞춘다
    ch, cw = card.shape[:2]
    face = card[int(ch * 0.25):int(ch * 0.45), int(cw * 0.4):int(cw * 0.6), :3].reshape(-1, 3).mean(0)
    card[..., :3] = np.clip(card[..., :3] * (np.array([229, 237, 241]) / face), 0, 253).astype(np.uint8)
    block = layered(tmp, name, frame, stand_only, 0.46, (margin * 0.6, below * 0.7), build, card[..., 3])
    # 받침 밖으로 나온 종이 양 끝까지 담는다
    cut = int(np.nonzero(card[..., 3].any(1))[0].max()) + 2
    save(f"{name}.webp" if name == "diary_card" else f"{name}_card.webp", card[:cut], 93)
    save("diary_stand.webp" if name == "diary_card" else f"{name}_stand.webp", block, 93)
    print(f"{name}: size {w:.1f}x{h:.1f} paper left {(w - card_w * DP) / 2:.1f} width {card_w * DP:.1f} top {above} seen {seen}", flush=True)


def month(tmp):
    calendar(tmp, "diary_card", 7.2, 216, 0.34, 4.9, 2.5, 1.0, 0.72, 44, 10, 26)


# ---------------------------------------------------------------- 펼친 책

def page_material(name):
    """달력과 같은 면 종이에 미색을 조금 더한 것 (사진 시안의 줄 노트). 줄은 앱이 글줄에 맞춰 긋는다."""
    return cotton(name, (0.815, 0.787, 0.728), 0.34)


def edge_material(name):
    """책장 옆면: 낱장이 겹친 가는 줄. layer 속성이 몇 번째 장인지 말해 준다."""
    m, nt, out = material(name)
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    layer = add(nt, "ShaderNodeAttribute", attribute_name="layer").outputs["Fac"]
    wave = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 0.5, "Detail": 2.0}).outputs[0]
    at = math_node(nt, "ADD", layer, math_node(nt, "MULTIPLY", wave, 0.05))
    v = add(nt, "ShaderNodeCombineXYZ", {0: math_node(nt, "MULTIPLY", at, 34.0)}).outputs[0]
    sheet = add(nt, "ShaderNodeTexNoise", {"Vector": v, "Scale": 1.0, "Detail": 3.0, "Roughness": 0.75}).outputs[0]
    col = ramp(nt, sheet, [(0.34, (0.34, 0.31, 0.265)), (0.46, (0.62, 0.585, 0.52)), (0.62, (0.80, 0.77, 0.705))])
    b = add(nt, "ShaderNodeBsdfPrincipled", {
        "Base Color": col, "Roughness": 0.95, "Specular IOR Level": 0.1,
        "Normal": add(nt, "ShaderNodeBump", {"Strength": 0.7, "Distance": 0.03, "Height": sheet}).outputs[0]})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


BOARD, BLOCK = 0.20, 0.56          # 표지 두께, 책장 두께
FAN = 0.26                         # 아래 장일수록 바깥으로 더 나온 폭
CORNER = 0.34                      # 바깥 모서리 반지름


def leaf_height(x, reach):
    """책등에서 x cm 떨어진 맨 위 장의 높이: 책등에서 가파르게 솟아 둥글게 넘어가고 바깥으로 완만히 내려간다."""
    t = x / reach
    return BOARD + 0.10 + BLOCK * (1 - np.exp(-(x / 0.62) ** 0.95)) * (1.0 - 0.26 * t ** 2.2)


def half(side, reach, y0, y1, seed):
    """책장 한쪽. side 는 -1 왼쪽, 1 오른쪽."""
    top_m, edge_m = page_material(f"page{seed}"), edge_material(f"edge{seed}")
    nx, nl, ny = 130, 30, 50
    u = np.concatenate([np.linspace(0, 0.22, 60, endpoint=False), np.linspace(0.22, 1, nx - 60)])
    u = np.concatenate([u[u < 0.90], 0.90 + 0.10 * np.sin(np.linspace(0, math.pi / 2, nx - int((u < 0.90).sum())))])
    ys = np.linspace(0, 1, ny)
    # 바깥 모서리를 둥글린다: 책등에서 멀어져 모서리에 들면 위·아래 끝이 안으로 들어온다
    into = np.clip(u * reach - (reach - CORNER), 0, CORNER)
    bend = CORNER - np.sqrt(np.maximum(CORNER ** 2 - into ** 2, 0))

    def across(r, c):
        return y0 + bend[c] + (y1 - y0 - 2 * bend[c]) * ys[r]

    def at(s, j):
        """s: 책등 0 → 바깥 1, j: 맨 아래 장 0 → 맨 위 장 1."""
        out = reach + FAN * (1 - j) ** 0.85
        z = leaf_height(s * reach, reach)
        return side * s * out, BOARD + (z - BOARD) * j

    def sheet(name, rows, cols, point, mat, attrs):
        v = [point(r, c) for r in range(rows) for c in range(cols)]
        f = [(r * cols + c, r * cols + c + 1, (r + 1) * cols + c + 1, (r + 1) * cols + c) for r in range(rows - 1) for c in range(cols - 1)]
        return mesh_object(name, v, f, mat, attrs=attrs)

    def top_point(r, c):
        x, z = at(u[c], 1.0)
        return (x, across(r, c), z)
    pg = sheet("top", ny, nx, top_point, top_m, None)
    so = pg.modifiers.new("s", "SOLIDIFY")
    so.thickness, so.offset = 0.016, 0
    ls = np.linspace(0, 1, nl)

    def front_point(r, c):
        x, z = at(u[c], ls[r])
        return (x, y0 + bend[c], z - 0.004)
    sheet("front", nl, nx, front_point, edge_m, {"layer": [ls[r] for r in range(nl) for _ in range(nx)]})
    fore = np.linspace(0, 1, 90)

    def outer_point(r, c):
        x, z = at(1.0, fore[c])
        return (x, across(r, nx - 1), z - 0.004)
    sheet("fore", ny, 90, outer_point, edge_m, {"layer": [fore[c] for _ in range(ny) for c in range(90)]})
    # 살짝 들뜬 장 몇 장: 옆면이 기계로 자른 것처럼 보이지 않게
    r = np.random.default_rng(seed)
    for k in range(4):
        j = 0.55 + 0.11 * k + float(r.uniform(-0.03, 0.03))
        grow = float(r.uniform(0.012, 0.040))

        def loose(row, c, j=j, grow=grow):
            x, z = at(u[c], j)
            return (x + side * grow * u[c], across(row, c) - (grow * 0.8 if row == 0 else 0), z)
        sheet(f"loose{k}", ny, nx, loose, top_m, None)


def cover(x0, x1, y0, y1):
    slab("cover", outline(x0, y0, x1, y1, 0.42, 0.42), BOARD, cloth("cover", (0.125, 0.056, 0.027)), 0.06, "z")


def ribbon(x, y0):
    """책등에서 나와 책 아래로 늘어진 가름끈."""
    m, nt, out = material("ribbon")
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    tw = add(nt, "ShaderNodeTexWave", {"Vector": co, "Scale": 15.0, "Distortion": 0.3}, bands_direction="Y").outputs[1]
    bs = add(nt, "ShaderNodeBsdfPrincipled", {
        "Base Color": mix(nt, tw, (0.26, 0.135, 0.062), (0.37, 0.205, 0.105)), "Roughness": 0.42, "Sheen Weight": 0.3,
        "Normal": add(nt, "ShaderNodeBump", {"Strength": 0.3, "Distance": 0.01, "Height": tw}).outputs[0]})
    nt.links.new(bs.outputs[0], out.inputs[0])
    path = [(0, 0.30, 0.40), (0, 0.05, 0.38), (0.01, -0.10, 0.33), (0.04, -0.22, 0.24), (0.07, -0.34, 0.08), (0.10, -0.48, 0.02), (0.14, -0.66, 0.018), (0.20, -0.86, 0.018)]
    v = []
    for dx, dy, z in path:
        v += [(x + dx - 0.10, y0 + dy, z), (x + dx, y0 + dy, z + 0.006), (x + dx + 0.10, y0 + dy, z)]
    v[-3] = (v[-3][0], v[-3][1] - 0.10, v[-3][2])
    f = []
    for i in range(len(path) - 1):
        f += [(3 * i, 3 * i + 1, 3 * i + 4, 3 * i + 3), (3 * i + 1, 3 * i + 2, 3 * i + 5, 3 * i + 4)]
    so = mesh_object("ribbon", v, f, m).modifiers.new("s", "SOLIDIFY")
    so.thickness = 0.012


def report(name, reach, x_dp, y_dp, length):
    """글을 놓을 자리: 책장 가운데쯤(책등에서 60%)의 위·아래 끝."""
    z = float(leaf_height(np.array(reach * 0.6), reach))
    print(f"{name}: gutter x {x_dp:.1f}, page edge x {x_dp + reach * DP:.1f}, top y {y_dp - (length * UP_Y + z * UP_Z) * DP:.1f}, "
          f"bottom y {y_dp - z * UP_Z * DP:.1f}", flush=True)


def close_page(tmp):
    """노트의 오른쪽 쪽을 가까이. 왼쪽 쪽은 그림 왼쪽 끝에서 잘린다. 412×372dp."""
    reach, length, lap = 10.55, 11.0, 0.16
    w, h, x, y = 412, 372, 30, 344

    def build():
        half(-1, reach, 0, length, 3)
        half(1, reach, 0, length, 8)
        cover(-reach - FAN - lap, reach + FAN + lap, -lap, length + lap)
        ribbon(0.05, 0)
    img = layered(tmp, "page", (w, h, x, y), build, rim=(0.4, 6))
    save("diary_book_page.webp", img, 92)
    report("page", reach, x, y, length)


ALL = {"month": month, "page": close_page}

if __name__ == "__main__":
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    for one in [a for a in sys.argv[2:] if not a.startswith("--")] or list(ALL):
        ALL[one](folder)
