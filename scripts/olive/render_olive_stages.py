"""메인 화면 올리브나무 성장 21단계를 3D 로 만들어 실사 렌더링한다 (Blender Cycles, 2026-12-22).

사진·AI 그림을 오려 쓰지 않는다: 잎(앞은 짙은 녹색 광택, 뒤는 은빛, 빛이 비쳐 듦)·껍질·열매·꽃·토분·석분·흙이 모두 이 코드의 모형과 재질이다.
같은 씨앗으로 가지를 뻗고 단계마다 크기와 곁가지 수만 늘려, 21단계가 한 그루로 이어진다.

준비: pip install bpy==5.3.1 pillow numpy  (Python 3.13)
사용: python scripts/olive/render_olive_stages.py <나갈폴더> [단계 0~20 ...]   (저장소 루트에서)
나온 PNG 는 scripts/olive/pack_olive_stages.py 가 잘라 webp 와 Kotlin 표로 옮긴다.
"""
import math
import random
import sys

import bpy
import numpy as np
from mathutils import Matrix, Vector

DP = 0.00275  # 화면 1dp = 2.75mm. 잎 크기는 단계와 무관하게 실제 크기라, 어린 나무일수록 잎이 커 보인다
HEIGHTS = [165.5, 177.0, 188.5, 200.0, 217.8, 235.7, 253.5, 273.3, 293.2, 313.0, 333.3, 353.7,
           374.0, 393.5, 413.0, 432.5, 452.0, 474.8, 497.5, 520.2, 543.0]
MARGIN = 1.36  # 우듬지가 잘리지 않게 두는 여백
STONE_FROM = 16   # 17단계(성목)부터 석분
UP = Vector((0, 0, 1))


def lerp(a, b, t):
    return a + (b - a) * t


def count(x, *key):
    """소수 개수: 2.3 이면 열에 셋은 3개. 같은 가지는 단계가 올라도 줄지 않는다."""
    return int(x) + (rnd("count", *key).random() < x - int(x))


def rnd(*key):
    return random.Random("olive-" + "-".join(map(str, key)))


# ---------------------------------------------------------------- 재질

def material(name):
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    nt = m.node_tree
    nt.nodes.clear()
    out = nt.nodes.new("ShaderNodeOutputMaterial")
    return m, nt, out


def add(nt, kind, inputs=None, **props):
    n = nt.nodes.new(kind)
    for k, v in props.items():
        setattr(n, k, v)
    for k, v in (inputs or {}).items():
        if hasattr(v, "is_output"):
            nt.links.new(v, n.inputs[k])
        else:
            n.inputs[k].default_value = v
    return n


def ramp(nt, fac, stops):
    n = nt.nodes.new("ShaderNodeValToRGB")
    e = n.color_ramp.elements
    while len(e) < len(stops):
        e.new(0.5)
    for el, (p, c) in zip(e, stops):
        el.position = p
        el.color = (*c, 1)
    nt.links.new(fac, n.inputs[0])
    return n.outputs[0]


def mix(nt, fac, a, b, blend="MIX"):
    n = nt.nodes.new("ShaderNodeMix")
    n.data_type = "RGBA"
    n.blend_type = blend
    for sock, v in ((n.inputs[0], fac), (n.inputs[6], a), (n.inputs[7], b)):
        if hasattr(v, "is_output"):
            nt.links.new(v, sock)
        else:
            sock.default_value = v if not isinstance(v, tuple) or len(v) == 4 else (*v, 1)
    return n.outputs[2]


def math_node(nt, op, a, b=0.0):
    n = nt.nodes.new("ShaderNodeMath")
    n.operation = op
    for i, v in enumerate((a, b)):
        if hasattr(v, "is_output"):
            nt.links.new(v, n.inputs[i])
        else:
            n.inputs[i].default_value = v
    return n.outputs[0]


def leaf_material():
    m, nt, out = material("leaf")
    tint = add(nt, "ShaderNodeAttribute", attribute_name="tint").outputs["Fac"]
    age = add(nt, "ShaderNodeAttribute", attribute_name="age").outputs["Fac"]
    uv = add(nt, "ShaderNodeSeparateXYZ", {0: add(nt, "ShaderNodeUVMap").outputs[0]})
    u, v = uv.outputs[0], uv.outputs[1]
    top = ramp(nt, tint, [(0, (0.040, 0.074, 0.020)), (0.5, (0.075, 0.122, 0.034)), (1, (0.130, 0.180, 0.056))])
    top = mix(nt, age, top, (0.20, 0.27, 0.095))       # 새순은 연두
    under = ramp(nt, tint, [(0, (0.27, 0.325, 0.205)), (1, (0.42, 0.46, 0.31))])
    # 주맥: 가운데 밝은 줄, 옆맥: 비스듬한 옅은 줄
    d = math_node(nt, "ABSOLUTE", math_node(nt, "SUBTRACT", u, 0.5))
    rib = math_node(nt, "SUBTRACT", 1.0, math_node(nt, "DIVIDE", d, 0.045))
    rib = math_node(nt, "MAXIMUM", rib, 0.0)
    veins = math_node(nt, "SINE", math_node(nt, "MULTIPLY", math_node(nt, "SUBTRACT", v, math_node(nt, "MULTIPLY", d, 0.55)), 95.0))
    veins = math_node(nt, "MULTIPLY", math_node(nt, "MAXIMUM", veins, 0.0), 0.14)
    top = mix(nt, veins, top, (0.12, 0.17, 0.075))
    top = mix(nt, math_node(nt, "MULTIPLY", rib, 0.6), top, (0.25, 0.30, 0.15))
    under = mix(nt, math_node(nt, "MULTIPLY", rib, 0.6), under, (0.42, 0.44, 0.27))
    geo = add(nt, "ShaderNodeNewGeometry")
    back = geo.outputs["Backfacing"]
    color = mix(nt, back, top, under)
    rough = math_node(nt, "ADD", 0.36, math_node(nt, "MULTIPLY", back, 0.40))
    noise = add(nt, "ShaderNodeTexNoise", {"Scale": 420.0, "Detail": 2.0})
    bump = add(nt, "ShaderNodeBump", {"Strength": 0.12, "Distance": 0.0006, "Height": math_node(nt, "ADD", noise.outputs[0], rib)})
    bsdf = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": color, "Roughness": rough, "Normal": bump.outputs[0],
                                               "Specular IOR Level": 0.45})
    trans = add(nt, "ShaderNodeBsdfTranslucent", {"Color": mix(nt, 0.55, color, (0.20, 0.32, 0.06))})
    sh = add(nt, "ShaderNodeMixShader", {0: 0.24, 1: bsdf.outputs[0], 2: trans.outputs[0]})
    nt.links.new(sh.outputs[0], out.inputs[0])
    return m


def bark_material():
    m, nt, out = material("bark")
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    mp = add(nt, "ShaderNodeMapping", {"Vector": co, "Scale": (1.0, 1.0, 0.13)}).outputs[0]
    n1 = add(nt, "ShaderNodeTexNoise", {"Vector": mp, "Scale": 95.0, "Detail": 9.0, "Roughness": 0.66, "Distortion": 0.6}).outputs[0]
    n2 = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 26.0, "Detail": 5.0}).outputs[0]
    vor = add(nt, "ShaderNodeTexVoronoi", {"Vector": add(nt, "ShaderNodeVectorMath", {0: mp, 1: add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 30.0, "Detail": 4.0}).outputs[1]}).outputs[0], "Scale": 85.0}, feature="DISTANCE_TO_EDGE").outputs[0]
    crack = math_node(nt, "MINIMUM", math_node(nt, "MULTIPLY", vor, 6.0), 1.0)
    old = ramp(nt, n1, [(0.28, (0.085, 0.062, 0.042)), (0.5, (0.235, 0.182, 0.125)), (0.74, (0.43, 0.365, 0.275))])
    old = mix(nt, math_node(nt, "MULTIPLY", n2, 0.45), old, (0.22, 0.215, 0.165))
    old = mix(nt, math_node(nt, "MULTIPLY", math_node(nt, "SUBTRACT", 1.0, crack), 0.45), old, (0.055, 0.040, 0.026))
    young = ramp(nt, n2, [(0.3, (0.16, 0.135, 0.075)), (0.7, (0.27, 0.235, 0.145))])
    thin = add(nt, "ShaderNodeAttribute", attribute_name="thin").outputs["Fac"]
    col = mix(nt, thin, old, young)
    h = math_node(nt, "ADD", math_node(nt, "MULTIPLY", n1, 0.8), math_node(nt, "MULTIPLY", crack, 0.22))
    bump = add(nt, "ShaderNodeBump", {"Strength": 0.9, "Distance": 0.0035, "Height": h})
    b = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": col, "Roughness": 0.86, "Normal": bump.outputs[0], "Specular IOR Level": 0.2})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


def terracotta_material():
    m, nt, out = material("terracotta")
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    big = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 14.0, "Detail": 6.0, "Roughness": 0.6}).outputs[0]
    fine = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 520.0, "Detail": 3.0}).outputs[0]
    mp = add(nt, "ShaderNodeMapping", {"Vector": co, "Scale": (0.15, 0.15, 6.0)}).outputs[0]
    rings = add(nt, "ShaderNodeTexNoise", {"Vector": mp, "Scale": 60.0, "Detail": 3.0}).outputs[0]
    col = ramp(nt, big, [(0.25, (0.27, 0.098, 0.046)), (0.5, (0.40, 0.165, 0.084)), (0.78, (0.52, 0.255, 0.150))])
    # 물이 배어 마른 하얀 자국
    lime = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 33.0, "Detail": 8.0, "Roughness": 0.72}).outputs[0]
    lime = ramp(nt, lime, [(0.50, (0, 0, 0)), (0.72, (1, 1, 1))])
    col = mix(nt, math_node(nt, "MULTIPLY", lime, 0.46), col, (0.66, 0.50, 0.40))
    h = math_node(nt, "ADD", math_node(nt, "MULTIPLY", fine, 0.35), math_node(nt, "MULTIPLY", rings, 0.6))
    bump = add(nt, "ShaderNodeBump", {"Strength": 0.35, "Distance": 0.0012, "Height": h})
    b = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": col, "Roughness": 0.88, "Normal": bump.outputs[0], "Specular IOR Level": 0.2})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


def stone_material():
    """시안의 크림색 석분: 매트하고 얼룩이 은은하며 작은 기공이 있다."""
    m, nt, out = material("stone")
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    big = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 11.0, "Detail": 8.0, "Roughness": 0.62}).outputs[0]
    fine = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 260.0, "Detail": 4.0}).outputs[0]
    pit = add(nt, "ShaderNodeTexVoronoi", {"Vector": co, "Scale": 75.0, "Randomness": 1.0}).outputs[0]
    pit = ramp(nt, pit, [(0.05, (0, 0, 0)), (0.13, (1, 1, 1))])
    col = ramp(nt, big, [(0.28, (0.55, 0.485, 0.40)), (0.5, (0.69, 0.635, 0.55)), (0.75, (0.79, 0.75, 0.68))])
    col = mix(nt, math_node(nt, "MULTIPLY", math_node(nt, "SUBTRACT", 1.0, pit), 0.35), col, (0.38, 0.32, 0.25))
    h = math_node(nt, "ADD", math_node(nt, "MULTIPLY", fine, 0.4), math_node(nt, "MULTIPLY", pit, 0.6))
    bump = add(nt, "ShaderNodeBump", {"Strength": 0.35, "Distance": 0.0016, "Height": h})
    b = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": col, "Roughness": 0.9, "Normal": bump.outputs[0], "Specular IOR Level": 0.2})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


def soil_material():
    m, nt, out = material("soil")
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    n = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 160.0, "Detail": 6.0}).outputs[0]
    col = ramp(nt, n, [(0.3, (0.018, 0.011, 0.007)), (0.55, (0.060, 0.038, 0.023)), (0.8, (0.14, 0.095, 0.06))])
    b = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": col, "Roughness": 0.95, "Specular IOR Level": 0.15})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


def fruit_material(name, stops, rough):
    m, nt, out = material(name)
    co = add(nt, "ShaderNodeTexCoord").outputs["Object"]
    n = add(nt, "ShaderNodeTexNoise", {"Vector": co, "Scale": 70.0, "Detail": 3.0}).outputs[0]
    col = ramp(nt, n, stops)
    speck = add(nt, "ShaderNodeTexVoronoi", {"Vector": co, "Scale": 620.0}).outputs[0]
    speck = ramp(nt, speck, [(0.10, (1, 1, 1)), (0.22, (0, 0, 0))])
    col = mix(nt, math_node(nt, "MULTIPLY", speck, 0.22), col, (0.55, 0.56, 0.36))
    b = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": col, "Roughness": rough, "Specular IOR Level": 0.5,
                                            "Coat Weight": 0.25, "Coat Roughness": 0.25})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


def plain(name, color, rough):
    m, nt, out = material(name)
    b = add(nt, "ShaderNodeBsdfPrincipled", {"Base Color": (*color, 1), "Roughness": rough})
    nt.links.new(b.outputs[0], out.inputs[0])
    return m


# ---------------------------------------------------------------- 모형

def mesh_object(name, verts, faces, mat, smooth=True, attrs=None, uvs=None):
    me = bpy.data.meshes.new(name)
    me.from_pydata([tuple(v) for v in verts], [], faces)
    if smooth:
        me.polygons.foreach_set("use_smooth", np.ones(len(faces), bool))
    for key, values in (attrs or {}).items():
        a = me.attributes.new(key, "FLOAT", "POINT")
        a.data.foreach_set("value", np.asarray(values, np.float32))
    if uvs is not None:
        layer = me.uv_layers.new(name="UVMap")
        idx = np.empty(len(me.loops), np.int32)
        me.loops.foreach_get("vertex_index", idx)
        layer.data.foreach_set("uv", np.asarray(uvs, np.float32)[idx].ravel())
    me.update()
    ob = bpy.data.objects.new(name, me)
    ob.data.materials.append(mat)
    bpy.context.collection.objects.link(ob)
    return ob


def lathe(name, profile, mat, seg=128):
    verts, faces = [], []
    for r, z in profile:
        for k in range(seg):
            a = 2 * math.pi * k / seg
            verts.append((r * math.cos(a), r * math.sin(a), z))
    for i in range(len(profile) - 1):
        for k in range(seg):
            k2 = (k + 1) % seg
            faces.append((i * seg + k, i * seg + k2, (i + 1) * seg + k2, (i + 1) * seg + k))
    return mesh_object(name, verts, faces, mat)


def rounded(points, radius, steps=6):
    """꺾인 단면을 둥글린다 (모서리마다 작은 호)."""
    out = [points[0]]
    for p0, p1, p2 in zip(points, points[1:], points[2:]):
        a, b, c = Vector(p0), Vector(p1), Vector(p2)
        r = min(radius, (a - b).length * 0.45, (c - b).length * 0.45)
        s, e = b + (a - b).normalized() * r, b + (c - b).normalized() * r
        for i in range(steps + 1):
            t = i / steps
            q = s * (1 - t) ** 2 + b * 2 * t * (1 - t) + e * t ** 2
            out.append((q.x, q.y))
    out.append(points[-1])
    return out


def terracotta_pot(width, mat):
    """전형적인 토분: 넓은 테 + 아래로 좁아지는 몸통. 돌려주는 값은 (흙 높이, 흙 반지름, 전체 높이)."""
    r, h = width / 2, width * 0.86
    rim = h * 0.24
    p = [(0.001, 0), (r * 0.66, 0), (r * 0.905, h - rim), (r * 0.985, h - rim), (r, h), (r * 0.90, h), (r * 0.79, h * 0.55)]
    # 얕은 받침 위에 선다 (2026-12-30 시안)
    lift = width * 0.030
    lathe("pot", rounded([(x, z + lift) for x, z in p], r * 0.035), mat)
    s = r * 0.90
    saucer = [(0.001, 0), (s * 0.86, 0), (s, width * 0.095), (s * 0.945, width * 0.100), (s * 0.83, width * 0.030), (0.001, width * 0.030)]
    lathe("saucer", rounded(saucer, r * 0.028), mat)
    return h * 0.90 + lift, r * 0.885, h + lift


def stone_pot(width, mat):
    """시안의 둥근 석분과 얕은 받침."""
    r, h = width / 2, width * 0.84
    lift = width * 0.045
    body = []
    for i in range(29):
        t = i / 28
        body.append((r * (0.70 + 0.30 * math.sin(min(t * 1.25, 1) * math.pi / 2) ** 0.75), lift + h * t))
    top = lift + h
    body = [(0.001, lift), (r * 0.62, lift)] + body + [(r * 0.995, top + r * 0.012), (r * 0.93, top + r * 0.012), (r * 0.90, top - h * 0.4)]
    lathe("pot", rounded(body, r * 0.03, 4), mat)
    s = r * 0.98
    saucer = [(0.001, 0), (s * 0.84, 0), (s, width * 0.072), (s * 0.955, width * 0.078), (s * 0.84, width * 0.028), (0.001, width * 0.028)]
    lathe("saucer", rounded(saucer, r * 0.03), mat)
    return top - h * 0.07, r * 0.915, top


def soil(z, radius, mat, stage):
    n, rng = 90, rnd("soil", stage)
    xs = np.linspace(-1, 1, n)
    verts, index, faces = [], {}, []
    for j, y in enumerate(xs):
        for i, x in enumerate(xs):
            d = math.hypot(x, y)
            if d <= 1.0:
                index[i, j] = len(verts)
                bump = (rng.random() - 0.5) * 0.045 + 0.10 * (1 - d) ** 1.5
                verts.append((x * radius, y * radius, z + bump * radius))
    for (i, j) in index:
        q = [(i, j), (i + 1, j), (i + 1, j + 1), (i, j + 1)]
        if all(c in index for c in q):
            faces.append([index[c] for c in q])
    mesh_object("soil", verts, faces, mat)
    # 흙 알갱이
    pts, sizes = [], []
    for _ in range(420):
        a, d = rng.random() * 6.283, math.sqrt(rng.random()) * 0.96
        pts.append((d * radius * math.cos(a), d * radius * math.sin(a), z + (0.10 * (1 - d) ** 1.5 + 0.01) * radius))
        sizes.append(lerp(0.0010, 0.0036, rng.random() ** 2))
    blobs("clods", pts, sizes, mat, rng)


ICO = None


def ico():
    global ICO
    if ICO is None:
        bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=3, radius=1)
        ob = bpy.context.object
        ICO = (np.array([v.co for v in ob.data.vertices]), [tuple(p.vertices) for p in ob.data.polygons])
        bpy.data.objects.remove(ob)
    return ICO


def blobs(name, points, sizes, mat, rng, stretch=(1, 1, 1)):
    base, tris = ico()
    verts, faces = [], []
    for p, s in zip(points, sizes):
        k = len(verts) * len(base)
        rot = np.array(Matrix.Rotation(rng.random() * 6.28, 3, "Z") @ Matrix.Rotation((rng.random() - 0.5) * 0.7, 3, "X"))
        verts.append((base * np.array(stretch) * s) @ rot.T + np.array(p))
        faces += [tuple(i + k for i in t) for t in tris]
    if verts:
        mesh_object(name, np.concatenate(verts), faces, mat)


class Tubes:
    """가지들을 한 메시로 모은다."""

    def __init__(self):
        self.v, self.f, self.thin = [], [], []

    def add(self, pts, radii, seg, rough_key=None):
        rng = rnd("tube", rough_key) if rough_key else None
        lumps = [(rng.random() * 6.28, rng.randint(2, 5), 0.05 + 0.06 * rng.random()) for _ in range(3)] if rng else []
        start = len(self.v)
        side = Vector((1, 0.13, 0.07))
        for i, (p, r) in enumerate(zip(pts, radii)):
            d = (pts[min(i + 1, len(pts) - 1)] - pts[max(i - 1, 0)]).normalized()
            a = (side - d * side.dot(d)).normalized()
            b = d.cross(a)
            side = a
            for k in range(seg):
                t = 2 * math.pi * k / seg
                # 줄기는 골이 지고 비틀려 있다
                w = 1 + sum(amp * math.sin(n * t + ph + i * 0.16) for ph, n, amp in lumps)
                self.v.append(p + (a * math.cos(t) + b * math.sin(t)) * r * w)
                self.thin.append(max(0.0, min(1.0, 1 - (r - 0.0012) / 0.0035)))
        for i in range(len(pts) - 1):
            for k in range(seg):
                k2 = (k + 1) % seg
                a, b = start + i * seg, start + (i + 1) * seg
                self.f.append((a + k, a + k2, b + k2, b + k))
        self.f.append(tuple(start + (len(pts) - 1) * seg + k for k in range(seg)))


def leaf_template():
    """피침형 잎 하나: 길이 1, 폭 0.2. 가운데가 접히고 끝이 아래로 휜다."""
    rows, cols = 13, 5
    v, uv = [], []
    for i in range(rows):
        t = i / (rows - 1)
        w = 0.105 * (math.sin(math.pi * min(t * 1.02, 1) ** 0.86) ** 0.85) + 0.004 * (1 - t)
        if t < 0.07:
            w = 0.009
        for j in range(cols):
            s = j / (cols - 1) * 2 - 1
            v.append((t, s * w, abs(s) * w * 0.42))
            uv.append((j / (cols - 1), t))
    f = [(i * cols + j, i * cols + j + 1, (i + 1) * cols + j + 1, (i + 1) * cols + j)
         for i in range(rows - 1) for j in range(cols - 1)]
    return np.array(v), np.array(uv), f


class Leaves:
    def __init__(self):
        self.t, self.uv, self.f = leaf_template()
        self.v, self.faces, self.uvs, self.tint, self.age = [], [], [], [], []

    def add(self, pos, direction, normal, length, rng, age):
        x = direction.normalized()
        z = (normal - x * normal.dot(x))
        z = z.normalized() if z.length > 1e-4 else x.orthogonal().normalized()
        y = z.cross(x)
        p = self.t.copy()
        curl = lerp(0.02, 0.30, rng.random())
        twist = (rng.random() - 0.5) * 0.9
        p[:, 2] -= curl * p[:, 0] ** 2
        c, s = np.cos(twist * p[:, 0]), np.sin(twist * p[:, 0])
        yy, zz = p[:, 1] * c - p[:, 2] * s * 0.25, p[:, 2] + p[:, 1] * s
        wide = lerp(0.85, 1.2, rng.random())
        m = np.array([x, y, z])
        k = sum(len(a) for a in self.v[-1:]) and len(self.v) * len(self.t)
        self.v.append((np.stack([p[:, 0], yy * wide, zz], 1) * length) @ m + np.array(pos))
        self.faces += [tuple(i + k for i in q) for q in self.f]
        self.uvs.append(self.uv)
        self.tint.append(np.full(len(p), rng.random()))
        self.age.append(np.full(len(p), age))

    def build(self, mat):
        mesh_object("leaves", np.concatenate(self.v), self.faces, mat,
                    attrs={"tint": np.concatenate(self.tint), "age": np.concatenate(self.age)}, uvs=np.concatenate(self.uvs))


def path(start, direction, length, n, wobble, lift, rng):
    pts, d, p = [start.copy()], direction.normalized(), start.copy()
    for _ in range(n):
        d = (d + Vector([(rng.random() - 0.5) * wobble for _ in range(3)]) + UP * lift).normalized()
        p = p + d * (length / n)
        pts.append(p.copy())
    return pts


def at(pts, t):
    x = t * (len(pts) - 1)
    i = min(int(x), len(pts) - 2)
    return pts[i].lerp(pts[i + 1], x - i), (pts[i + 1] - pts[i]).normalized()


class Tree:
    def __init__(self, stage):
        self.stage, self.g = stage, stage / 20
        self.tubes, self.leaves, self.spots = Tubes(), Leaves(), []

    def twig(self, key, start, direction, length, radius):
        rng = rnd("twig", key)
        pts = path(start, direction, length, 8, 0.20, 0.035, rng)
        self.tubes.add(pts, [lerp(radius, 0.0008, i / 8) for i in range(9)], 6)
        pairs = max(3, round(length / 0.0180))
        spin = rng.random() * 3.14
        for i in range(pairs):
            t = lerp(0.12, 0.98, i / (pairs - 1))
            p, d = at(pts, t)
            a = spin + i * 1.571 + (rng.random() - 0.5) * 0.7
            o = d.orthogonal().normalized()
            o = (Matrix.Rotation(a, 3, d) @ o)
            size = lerp(0.063, 0.040, max(0, t - 0.45) / 0.55) * lerp(0.82, 1.15, rng.random())
            for sign in (1, -1):
                if rng.random() < 0.07:
                    continue
                open_ = lerp(0.75, 0.50, t) + (rng.random() - 0.5) * 0.35
                ld = d * math.cos(open_) + o * sign * math.sin(open_)
                # 잎은 빛(위)을 향해 앞면을 돌린다
                normal = UP * 0.85 + d * 0.35 + Vector([(rng.random() - 0.5) * 1.1 for _ in range(3)])
                self.leaves.add(p, ld, normal, size, rng, max(0, t - 0.72) * 1.6 * rng.random())
            if 0.15 < t < 0.8:
                self.spots.append((rng.random(), p.copy(), o * (1 if rng.random() < 0.5 else -1)))
        self.leaves.add(pts[-1], pts[-1] - pts[-2], UP + Vector((rng.random() - .5, rng.random() - .5, 0)), 0.036, rng, 0.45)

    def branch(self, key, start, direction, length, radius, twigs, lift=0.06):
        rng = rnd("branch", key)
        pts = path(start, direction, length, 10, 0.26, lift, rng)
        self.tubes.add(pts, [lerp(radius, max(radius * 0.38, 0.0011), i / 10) for i in range(11)], 9)
        spin = rng.random() * 6.28
        for i in range(count(twigs, "twigs", key)):
            t = lerp(0.22, 0.97, (i + 0.5 * rng.random()) / max(twigs, i + 1))
            p, d = at(pts, min(t, 1))
            a = spin + i * 2.4
            side = Matrix.Rotation(a, 3, d) @ d.orthogonal().normalized()
            # 화면에 납작하게 눕지 않게 위·바깥으로
            direct = d * 0.62 + side * 0.80 + UP * 0.12
            self.twig(f"{key}-{i}", p, direct, lerp(0.085, 0.15, rng.random()) * self.twig_scale, 0.0016)
        self.twig(f"{key}-tip", pts[-1], pts[-1] - pts[-2], 0.12 * self.twig_scale, max(radius * 0.4, 0.0014))
        return pts

    def build(self, base_z, height, half_width):
        """줄기 밑동은 base_z, 수관 꼭대기는 base_z+height. 수관 반폭은 half_width."""
        g = self.g
        self.twig_scale = lerp(0.80, 1.0, min(1, g * 2))
        rng = rnd("trunk")
        fork = height * lerp(0.16, 0.36, min(1, g * 1.15))
        r0 = lerp(0.0055, 0.024, g ** 0.9)
        # S 자로 살짝 굽은 줄기 (시안)
        n = 26
        bend = lerp(0.010, 0.035, g)
        trunk = [Vector((bend * math.sin(i / n * 5.2 + 0.4) - bend * math.sin(0.4), bend * 0.5 * math.sin(i / n * 3.3),
                         base_z - 0.012 + (fork + 0.012) * i / n)) for i in range(n + 1)]
        flare = [r0 * (1 + 0.75 * math.exp(-i / n * 9)) * lerp(1, 0.80, i / n) for i in range(n + 1)]
        self.tubes.add(trunk, flare, 28, "trunk")
        # 뿌리 목: 흙으로 스며드는 굵은 뿌리
        if g > 0.35:
            for k in range(6):
                a = k * 1.05 + rng.random() * 0.5
                d = Vector((math.cos(a), math.sin(a), 0))
                pts = [trunk[0] + UP * (0.012 + r0 * lerp(1.5, -0.35, t)) + d * r0 * lerp(0.55, 2.6, t) for t in (0, .25, .5, .75, 1)]
                self.tubes.add(pts, [r0 * q for q in (0.55, 0.5, 0.40, 0.28, 0.12)], 10, f"root{k}")
        top = trunk[-1]
        crown = height - fork
        # 주지: 가운데 하나는 꼭대기로, 나머지는 바깥으로 돌아가며
        limbs = 4 + round(3 * min(1, g * 1.3))
        subs = lerp(1.0, 5.4, g ** 0.75)
        twigs = lerp(2.0, 3.7, g)
        for k in range(limbs):
            lr = rnd("limb", k)
            if k == 0:
                aim, length, start = Vector((0.06, 0.02, 1)), crown * 0.86, top
            else:
                a = k * 2.399 + 0.5
                spread = lerp(0.62, 1.12, (k % 3) / 2)
                aim = Vector((math.cos(a) * spread, math.sin(a) * spread * 0.8, lerp(0.75, 1.05, lr.random())))
                reach = math.hypot(aim.x, aim.y) / aim.length
                length = min(half_width / max(reach, 0.2) * 0.80, crown * 0.84)
                start = at(trunk, lerp(0.82, 1.0, (k % 4) / 3))[0]
            pts = path(start, aim, length, 16, 0.22, 0.035 if k else 0.0, lr)
            rl = r0 * lerp(0.62, 0.50, k / limbs)
            self.tubes.add(pts, [lerp(rl, max(rl * 0.22, 0.0016), (i / 16) ** 0.8) for i in range(17)], 16, f"limb{k}")
            spin = lr.random() * 6.28
            for j in range(count(subs, "subs", k)):
                t = lerp(0.30, 0.95, (j + 0.4) / max(subs, j + 1))
                p, d = at(pts, t)
                side = Matrix.Rotation(spin + j * 2.4, 3, d) @ d.orthogonal().normalized()
                blen = length * lerp(0.46, 0.20, t) * lerp(0.85, 1.15, lr.random())
                self.branch(f"{k}-{j}", p, d * 0.5 + side * 0.9 + UP * 0.05, max(blen, 0.05), rl * lerp(0.42, 0.25, t), twigs)
            self.branch(f"{k}-end", pts[-1], pts[-1] - pts[-2], max(crown * 0.10, 0.035), max(rl * 0.24, 0.0016), twigs)


def dress(tree, mats):
    """꽃(8~12단계)·초록 열매(12단계~)·검은 열매(14단계~)를 가지에 단다."""
    s = tree.stage + 1
    flowers = {8: 10, 9: 20, 10: 34, 11: 34, 12: 16}.get(s, 0)
    green = {12: 8, 13: 18, 14: 22, 15: 26, 16: 28, 17: 30, 18: 30, 19: 32, 20: 32, 21: 34}.get(s, 0)
    dark = {14: 4, 15: 9, 16: 14, 17: 20, 18: 24, 19: 28, 20: 32, 21: 36}.get(s, 0)
    # 카메라 쪽(-y) 가지에 먼저 단다: 안쪽에 묻히면 보이지 않는다
    spots = sorted(tree.spots, key=lambda q: q[0] * 0.5 + q[1].y * 4)
    chosen, gap = [], lerp(0.045, 0.060, tree.g)
    for q in spots:
        if len(chosen) >= flowers + green + dark:
            break
        if all((q[1] - c[1]).length > gap for c in chosen):
            chosen.append(q)
    rng = rnd("dress", s)
    rng.shuffle(chosen)
    groups = {"flower": chosen[:flowers], "green": chosen[flowers:flowers + green], "dark": chosen[flowers + green:]}
    for name in ("green", "dark"):
        pts, sizes, stems = [], [], groups[name]
        for _, p, o in stems:
            size = lerp(0.0118, 0.0146, rng.random())
            hang = p + o * 0.008 - UP * (0.010 + size) + Vector((0, -0.022, 0))
            tree.tubes.add([p, p + o * 0.005 - UP * 0.004, hang + UP * size], [0.0010, 0.0008, 0.0009], 6)
            pts.append(hang)
            sizes.append(size)
        blobs(name, pts, sizes, mats[name], rng, (0.80, 0.80, 1.12))
    pts, sizes = [], []
    for _, p, o in groups["flower"]:
        # 원추 꽃차례: 짧은 꽃대에 작은 꽃이 다닥다닥
        d = (o + UP * 0.7).normalized()
        tree.tubes.add([p, p + d * 0.034], [0.0008, 0.0005], 5)
        for i in range(20):
            t = i / 20
            j = Vector([(rng.random() - 0.5) for _ in range(3)]) * lerp(0.021, 0.007, t)
            pts.append(p + d * lerp(0.008, 0.038, t) + j)
            sizes.append(lerp(0.0019, 0.0032, rng.random()))
    blobs("flower", pts, sizes, mats["flower"], rng)


def sun_and_camera(height, width, px):
    sc = bpy.context.scene
    world = bpy.data.worlds.new("w")
    sc.world = world
    world.use_nodes = True
    bg = next(n for n in world.node_tree.nodes if n.type == "BACKGROUND")
    bg.inputs[0].default_value = (0.95, 0.97, 1.0, 1)
    bg.inputs[1].default_value = 0.66
    for loc, size, power, color in (((-1.6, -1.5, 2.0), 0.55, 84, (1.0, 0.945, 0.86)), ((1.5, -1.8, 0.9), 1.6, 9, (0.93, 0.96, 1.0))):
        light = bpy.data.lights.new("a", "AREA")
        light.size, light.energy, light.color = size, power, color
        ob = bpy.data.objects.new("a", light)
        ob.location = Vector(loc) * max(height, 0.6) + Vector((0, 0, height * 0.4))
        light.energy = power * max(height, 0.6) ** 2
        light.size = size * max(height, 0.6)
        ob.rotation_euler = (Vector((0, 0, height * 0.55)) - ob.location).to_track_quat("-Z", "Y").to_euler()
        bpy.context.collection.objects.link(ob)
    cam = bpy.data.cameras.new("c")
    ob = bpy.data.objects.new("c", cam)
    cam.type = "ORTHO"
    tilt = math.radians(9)
    centre = Vector((0, 0, height * 0.58))
    ob.location = centre + Vector((0, -math.cos(tilt), math.sin(tilt))) * 6
    ob.rotation_euler = (centre - ob.location).to_track_quat("-Z", "Y").to_euler()
    bpy.context.collection.objects.link(ob)
    sc.camera = ob
    view_h = height * MARGIN
    sc.render.resolution_y = round(px * MARGIN)
    sc.render.resolution_x = round(px * MARGIN * width / view_h)
    cam.ortho_scale = max(view_h, width)


def render(stage, out_dir, samples=80, scale=1.0):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    global ICO
    ICO = None
    g = stage / 20
    total = HEIGHTS[stage] * DP
    mats = {"leaf": leaf_material(), "bark": bark_material(), "soil": soil_material(),
            "green": fruit_material("green", [(0.3, (0.17, 0.23, 0.035)), (0.7, (0.34, 0.40, 0.085))], 0.30),
            "dark": fruit_material("dark", [(0.3, (0.012, 0.008, 0.014)), (0.7, (0.060, 0.022, 0.040))], 0.26),
            "flower": plain("flower", (0.86, 0.82, 0.62), 0.6)}
    if stage >= STONE_FROM:
        pot_w = lerp(116, 128, (stage - STONE_FROM) / 4) * DP
        z, r, pot_h = stone_pot(pot_w, stone_material())
    else:
        pot_w = lerp(60, 104, stage / 15) * DP
        z, r, pot_h = terracotta_pot(pot_w, terracotta_material())
    soil(z, r, mats["soil"], stage)
    tree = Tree(stage)
    half = total * lerp(0.285, 0.235, g)
    # 잔가지가 뻗는 만큼 빼고 뼈대를 세운다
    tree.build(z + r * 0.09, total - z - 0.095, half - 0.03)
    dress(tree, mats)
    mesh_object("wood", tree.tubes.v, tree.tubes.f, mats["bark"], attrs={"thin": tree.tubes.thin})
    tree.leaves.build(mats["leaf"])
    sun_and_camera(total, total * 0.95, min(HEIGHTS[stage] * 3.5, 1080) * scale)
    sc = bpy.context.scene
    sc.render.engine = "CYCLES"
    sc.cycles.samples = samples
    sc.cycles.use_denoising = True
    sc.cycles.max_bounces = 6
    sc.render.film_transparent = True
    sc.view_settings.view_transform = "Standard"
    sc.view_settings.look = "None"
    sc.render.image_settings.file_format = "PNG"
    sc.render.image_settings.color_mode = "RGBA"
    sc.render.filepath = f"{out_dir}/olive_{stage:02d}.png"
    bpy.ops.render.render(write_still=True)
    print("stage", stage, "leaves", len(tree.leaves.v), flush=True)


if __name__ == "__main__":
    folder = sys.argv[1]
    quick = "--quick" in sys.argv
    wanted = [int(a) for a in sys.argv[2:] if a.isdigit()] or range(21)
    for one in wanted:
        render(one, folder, samples=48 if quick else 80, scale=0.5 if quick else 1.0)
