#!/usr/bin/env python3
"""병의 유리와 코르크 마개를 Blender Cycles 로 찍는다 (2027-01-02 사용자 결정, 그림을 늘려 만들던 병과 마개를 바꿈).

core/jarscene 의 jar_glass(빈 병)·jar_glass_back(구슬 뒤)·jar_glass_front(구슬 앞)·jar_cork(마개, 앞 유리 뒤에 그림)·
jar_cork_head(입구 위로 나온 부분, 앞 유리 위에 그림)·jar_cork_seated(꽂힌 뒤 유리 너머로 본 마개)를 만든다.
사진은 재료로 쓰지 않는다.
유리는 검은 바탕과 흰 바탕을 두 번 찍어 투명도를 뽑는다. 병 그림의 좌표는 640×1000 이고 JarCanvas.kt 와 같아야 한다.
실행(저장소 루트, pip install bpy==5.3.1): python3 scripts/jar/render_jar.py  (15분쯤)
이어서 python3 scripts/edit/make_jar_sizes.py 를 다시 실행한다.
"""
import math
import tempfile
from pathlib import Path

import bpy
import cv2
import numpy as np
from mathutils import Vector, noise
from PIL import Image

RES = Path("core/jarscene/src/main/res/drawable-nodpi")
TMP = Path(tempfile.mkdtemp())
pi=math.pi
TH=math.asin(0.125); CT=math.cos(TH)
def Z(y): return (500-y)/100/CT
PROFILE=[(0.00,0.80),(0.025,0.78),(0.07,0.68),(0.12,0.64),(0.17,0.665),(0.24,0.80),(0.31,0.93),(0.38,0.985),(0.46,1.00),(0.60,1.00),(0.75,1.00),(0.88,1.00),(0.95,0.995),(0.985,0.97),(1.00,0.93)]
def half(y):
    ks=[p[0] for p in PROFILE]; vs=[p[1] for p in PROFILE]; t=min(1,max(0,(y-38)/(985-38)))
    i=max(0,min(len(ks)-2,int(np.searchsorted(ks,t,side='right'))-1)); p0,p1,p2,p3=vs[max(i-1,0)],vs[i],vs[i+1],vs[min(i+2,len(vs)-1)]; u=(t-ks[i])/(ks[i+1]-ks[i])
    return 2.52*0.5*(2*p1+(-p0+p2)*u+(2*p0-5*p1+4*p2-p3)*u*u+(-p0+3*p1-3*p2+p3)*u**3)

def revolve(profile,mat,n=256,name='g'):
    vs=[];fs=[]
    for r,z in profile:
        for k in range(n):
            a=2*pi*k/n; vs.append((r*math.cos(a),r*math.sin(a),z))
    for i in range(len(profile)-1):
        for k in range(n): fs.append((i*n+k,i*n+(k+1)%n,(i+1)*n+(k+1)%n,(i+1)*n+k))
    me=bpy.data.meshes.new(name); me.from_pydata(vs,[],fs); me.polygons.foreach_set('use_smooth',[True]*len(fs)); me.materials.append(mat)
    import bmesh
    bm=bmesh.new(); bm.from_mesh(me); bmesh.ops.remove_doubles(bm,verts=bm.verts,dist=1e-5); bmesh.ops.recalc_face_normals(bm,faces=bm.faces); bm.to_mesh(me); bm.free()
    o=bpy.data.objects.new(name,me); bpy.context.collection.objects.link(o); return o

def glass_profile():
    p=[]
    zb=Z(956)
    # 밑면 (가운데가 살짝 들어간 묵직한 바닥)
    rb=half(956)
    p+= [(0,zb+0.07),(rb*0.55,zb+0.06),(rb*0.74,zb),(rb*0.86,zb-0.005)]
    for a in np.linspace(-pi/2,0,10)[1:]:
        p.append((rb*0.86+(half(915)-rb*0.86)*math.cos(a), zb+0.42+0.42*math.sin(a)))
    for y in np.linspace(910,84,110): p.append((half(y),Z(y)))
    # 말린 입술
    cr=half(68)-0.045; cz=Z(66); m=0.135
    for a in np.linspace(-0.6*pi,pi,24): p.append((cr+m*math.cos(a),cz+m*math.sin(a)))
    t=0.125
    for y in np.linspace(92,866,100): p.append((half(y)-t,Z(y)))
    zf=Z(908); rf=half(866)-t
    for a in np.linspace(0,pi/2,10)[1:]:
        p.append((rf-0.5+0.5*math.cos(a), Z(866)-(Z(866)-zf)*math.sin(a)))
    p+=[(rf*0.5,zf+0.015),(0,zf+0.04)]
    return p

def setup(w=640,h=1000,samples=56):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    s=bpy.context.scene; s.render.engine='CYCLES'; s.cycles.samples=samples; s.cycles.use_denoising=True
    s.view_settings.view_transform='Standard'; s.render.resolution_x=w; s.render.resolution_y=h
    s.cycles.max_bounces=16; s.cycles.transmission_bounces=16; s.cycles.glossy_bounces=8
    c=bpy.data.cameras.new('c'); c.type='ORTHO'; c.ortho_scale=10.0
    o=bpy.data.objects.new('c',c); o.location=(0,-20*CT,20*math.sin(TH)); o.rotation_euler=(pi/2-TH,0,0); bpy.context.collection.objects.link(o); s.camera=o
    return s

def area(loc,sx,sy,power,color=(1,1,1),target=(0,0,0),cam=False):
    l=bpy.data.lights.new('a','AREA'); l.shape='RECTANGLE'; l.size=sx; l.size_y=sy; l.energy=power; l.color=color
    o=bpy.data.objects.new('a',l); o.location=loc; o.rotation_euler=(Vector(target)-Vector(loc)).to_track_quat('-Z','Y').to_euler(); o.visible_camera=cam
    o.visible_transmission=False
    bpy.context.collection.objects.link(o); return o

def world(back):
    """카메라와 유리를 지나는 빛은 back 색, 비치는 빛은 방(위는 밝고 아래는 어둡다)"""
    w=bpy.data.worlds.new('w'); bpy.context.scene.world=w; w.use_nodes=True; nt=w.node_tree; nt.nodes.clear()
    out=nt.nodes.new('ShaderNodeOutputWorld'); mix=nt.nodes.new('ShaderNodeMixShader')
    lp=nt.nodes.new('ShaderNodeLightPath'); mx=nt.nodes.new('ShaderNodeMath'); mx.operation='MAXIMUM'
    nt.links.new(lp.outputs['Is Camera Ray'],mx.inputs[0]); nt.links.new(lp.outputs['Is Transmission Ray'],mx.inputs[1])
    env=room(nt)
    flat=nt.nodes.new('ShaderNodeBackground'); flat.inputs[0].default_value=(back,back,back,1)
    nt.links.new(mx.outputs[0],mix.inputs[0]); nt.links.new(env.outputs[0],mix.inputs[1]); nt.links.new(flat.outputs[0],mix.inputs[2]); nt.links.new(mix.outputs[0],out.inputs[0])

def room(nt):
    """유리에 비치는 방"""
    env=nt.nodes.new('ShaderNodeBackground'); tc=nt.nodes.new('ShaderNodeTexCoord'); sx=nt.nodes.new('ShaderNodeSeparateXYZ')
    nt.links.new(tc.outputs['Generated'],sx.inputs[0])
    mr=nt.nodes.new('ShaderNodeMapRange'); mr.inputs['From Min'].default_value=-1; mr.inputs['From Max'].default_value=1
    nt.links.new(sx.outputs['Z'],mr.inputs['Value'])
    ramp=nt.nodes.new('ShaderNodeValToRGB'); e=ramp.color_ramp.elements
    e[0].position=0.0; e[0].color=(0.14,0.11,0.085,1); e[1].position=1.0; e[1].color=(0.85,0.82,0.78,1)
    a=ramp.color_ramp.elements.new(0.47); a.color=(0.30,0.26,0.22,1); b=ramp.color_ramp.elements.new(0.60); b.color=(0.62,0.59,0.55,1)
    nt.links.new(mr.outputs[0],ramp.inputs[0]); nt.links.new(ramp.outputs[0],env.inputs[0])
    return env

def glass_mat():
    m=bpy.data.materials.new('glass'); m.use_nodes=True; p=m.node_tree.nodes['Principled BSDF']
    p.inputs['Base Color'].default_value=(0.975,0.992,0.985,1); p.inputs['Roughness'].default_value=0.015
    p.inputs['IOR'].default_value=1.5; p.inputs['Transmission Weight'].default_value=1.0
    nt=m.node_tree; tc=nt.nodes.new('ShaderNodeTexCoord'); no=nt.nodes.new('ShaderNodeTexNoise'); no.inputs['Scale'].default_value=0.9; no.inputs['Detail'].default_value=1
    bm=nt.nodes.new('ShaderNodeBump'); bm.inputs['Strength'].default_value=0.12; bm.inputs['Distance'].default_value=0.08
    nt.links.new(tc.outputs['Object'],no.inputs['Vector']); nt.links.new(no.outputs['Fac'],bm.inputs['Height']); nt.links.new(bm.outputs[0],p.inputs['Normal'])
    return m

def windows():
    return [
        area((-7.5,-5.5,2.5),1.3,8.5,520,(1,0.97,0.93)),
        area((-6.0,-8.5,1.0),0.22,7.0,90),
        area((8.0,-3.0,0.8),0.7,7.5,190,(0.97,0.98,1.0)),
        area((1.5,-3.0,9.0),5.0,3.0,120),
        area((5.0,7.0,3.0),3.0,6.0,160,(1,0.95,0.88)),
    ]

def render_glass():
    for name,back in (('black',0.0),('white',1.0)):
        s=setup(); world(back); windows(); revolve(glass_profile(),glass_mat())
        s.render.filepath=str(TMP/f'glass_{name}.png'); bpy.ops.render.render(write_still=True); print('ok',name,flush=True)


def silhouette(a):
    """병 둘레 밖에 흩어진 잡티를 지우는 마스크: 가장 큰 덩어리만 남긴다"""
    n,lab,st,_=cv2.connectedComponentsWithStats(cv2.morphologyEx((a>0.06).astype(np.uint8),cv2.MORPH_OPEN,np.ones((3,3),np.uint8)))
    big=1+int(np.argmax(st[1:,cv2.CC_STAT_AREA]))
    return cv2.dilate((lab==big).astype(np.uint8),np.ones((5,5),np.uint8))>0


def save(rgb_premul,al,name):
    rgb=np.where(al[...,None]>0,rgb_premul/np.maximum(al[...,None],1e-4),0)
    im=Image.fromarray((np.dstack([np.clip(rgb,0,1),al])*255+.5).astype(np.uint8),'RGBA')
    return im


def glass_layers():
    B=np.asarray(Image.open(TMP/'glass_black.png').convert('RGB'),float)/255
    W=np.asarray(Image.open(TMP/'glass_white.png').convert('RGB'),float)/255
    a=np.clip(1-(W-B).mean(-1),0,1); a=np.maximum(a,B.max(-1)); a[a<0.012]=0
    keep_mask=silhouette(a); a=a*keep_mask; B=B*keep_mask[...,None]
    sil=a>0.03; inside=np.zeros_like(a); x=np.arange(a.shape[1])
    for y in range(a.shape[0]):
        xs=np.where(sil[y])[0]
        if len(xs): inside[y]=np.clip((np.minimum(x-xs.min(),xs.max()-x)-26)/30,0,1)
    hi=np.clip((B@np.array([.299,.587,.114])-0.30)/0.35,0,1)
    yy=np.arange(a.shape[0])[:,None]
    # 몸통의 옅은 막은 절반으로, 바닥 유리의 어두운 줄은 조금 옅게
    veil=1-inside*(1-hi)*0.55*np.clip((915-yy)/30,0,1)
    base=1-0.30*np.clip((yy-900)/30,0,1)*(1-hi)
    B=B*(veil*base)[...,None]; a=np.maximum(a*veil*base,B.max(-1))
    back=save(B,a,'back')
    # 구슬 앞의 유리: 옆벽과 비친 빛은 남기고 가운데의 옅은 막은 덜어낸다
    keep=1-inside*(1-hi)*0.75; soft=1-0.45*inside*hi
    Ff=B*(keep*soft)[...,None]; front=save(Ff,np.maximum(a*keep*soft,Ff.max(-1)),'front')
    # 빈 병은 두 장을 겹친 것이라 구슬이 없는 곳이 담긴 병과 똑같다
    empty=back.copy(); empty.alpha_composite(front)
    for name,im in (('jar_glass',empty),('jar_glass_back',back),('jar_glass_front',front)):
        im.save(RES/f'{name}.webp',lossless=True,method=6)


def cork_mat():
    m=bpy.data.materials.new('cork'); m.use_nodes=True; nt=m.node_tree; p=nt.nodes['Principled BSDF']
    p.inputs['Roughness'].default_value=0.7; p.inputs['Specular IOR Level'].default_value=0.25
    L=nt.links.new
    def N(kind,**inp):
        n=nt.nodes.new(kind)
        for k,v in inp.items(): n.inputs[k.replace('_',' ')].default_value=v
        return n
    co=nt.nodes.new('ShaderNodeTexCoord').outputs['Object']
    def vmath(op,a,b):
        n=nt.nodes.new('ShaderNodeVectorMath'); n.operation=op
        for i,v in enumerate((a,b)):
            if hasattr(v,'is_output'): L(v,n.inputs[i])
            else: n.inputs[i].default_value=v
        return n.outputs[0]
    def math_(op,a,b):
        n=nt.nodes.new('ShaderNodeMath'); n.operation=op
        for i,v in enumerate((a,b)):
            if hasattr(v,'is_output'): L(v,n.inputs[i])
            else: n.inputs[i].default_value=v
        return n.outputs[0]
    # 알갱이 테두리가 반듯하지 않게 좌표를 흔든다
    wob=N('ShaderNodeTexNoise',Scale=4.0,Detail=3.0); L(co,wob.inputs['Vector'])
    warped=vmath('ADD',co,vmath('MULTIPLY',vmath('SUBTRACT',wob.outputs['Color'],(0.5,0.5,0.5)),(0.22,0.22,0.22)))
    def vor(scale,feature='F1',vec=warped):
        n=N('ShaderNodeTexVoronoi',Scale=scale); n.feature=feature; L(vec,n.inputs['Vector']); return n
    def ramp(src,stops):
        r=nt.nodes.new('ShaderNodeValToRGB'); e=r.color_ramp.elements; e[0].position,e[0].color=stops[0][0],stops[0][1]+(1,); e[1].position,e[1].color=stops[-1][0],stops[-1][1]+(1,)
        for pos,col in stops[1:-1]: x=e.new(pos); x.color=col+(1,)
        L(src,r.inputs[0]); return r.outputs[0]
    def mix(a,b,f,kind='MIX'):
        n=nt.nodes.new('ShaderNodeMix'); n.data_type='RGBA'; n.blend_type=kind
        if hasattr(f,'is_output'): L(f,n.inputs['Factor'])
        else: n.inputs['Factor'].default_value=f
        for i,v in ((6,a),(7,b)):
            if hasattr(v,'is_output'): L(v,n.inputs[i])
            else: n.inputs[i].default_value=v+(1,)
        return n.outputs[2]
    def gray(v):
        n=nt.nodes.new('ShaderNodeSeparateColor'); L(v.outputs['Color'],n.inputs[0]); return n.outputs[0]
    tones=[(0.0,(0.41,0.255,0.135)),(0.25,(0.49,0.32,0.175)),(0.6,(0.55,0.37,0.21)),(1.0,(0.63,0.45,0.27))]
    big=ramp(gray(vor(6.5)),tones); small=ramp(gray(vor(17.0)),tones)
    col=mix(big,small,0.5)
    cloud=N('ShaderNodeTexNoise',Scale=1.3,Detail=5.0); L(co,cloud.inputs['Vector'])
    col=mix(col,(0.40,0.235,0.11),math_('MULTIPLY',ramp(cloud.outputs['Fac'],[(0.45,(0,0,0)),(0.7,(1,1,1))]),0.35))
    # 알갱이 사이의 가는 틈
    seam=ramp(vor(6.5,'DISTANCE_TO_EDGE').outputs['Distance'],[(0.0,(0.62,0.55,0.48)),(0.07,(1,1,1))])
    col=mix(col,seam,0.45,'MULTIPLY')
    # 옆으로 길게 난 숨구멍
    flat=vmath('MULTIPLY',warped,(1.0,1.0,3.6))
    pit=N('ShaderNodeTexNoise',Scale=3.4,Detail=2.0); L(flat,pit.inputs['Vector'])
    pits=ramp(pit.outputs['Fac'],[(0.645,(0,0,0)),(0.69,(1,1,1))])
    col=mix(col,(0.15,0.075,0.032),math_('MULTIPLY',pits,0.72))
    L(col,p.inputs['Base Color'])
    fine=N('ShaderNodeTexNoise',Scale=30.0,Detail=3.0); L(co,fine.inputs['Vector'])
    h=math_('ADD',math_('MULTIPLY',vor(6.5,'DISTANCE_TO_EDGE').outputs['Distance'],0.7),math_('MULTIPLY',fine.outputs['Fac'],0.35))
    h=math_('SUBTRACT',h,math_('MULTIPLY',pits,0.9))
    b=N('ShaderNodeBump',Strength=0.4,Distance=0.05); L(h,b.inputs['Height']); L(b.outputs[0],p.inputs['Normal'])
    return m

def dense(pts,step=0.02):
    out=[pts[0]]
    for (r0,z0),(r1,z1) in zip(pts,pts[1:]):
        n=max(1,int(math.hypot(r1-r0,z1-z0)/step))
        out+=[(r0+(r1-r0)*k/n,z0+(z1-z0)*k/n) for k in range(1,n+1)]
    return out

def rounded_top(r0,z0,r1,z1,e):
    """아래 (r0,z0) 에서 위 (r1,z1) 로 오르고 윗모서리를 반지름 e 로 둥글린다"""
    side=[(r0+(r1-r0)*u, z0+(z1-e-z0)*u) for u in (0,1)]
    arc=[(r1-e+e*math.cos(a), z1-e+e*math.sin(a)) for a in np.linspace(0,math.pi/2,14)[1:]]
    return side+arc+[(r1*0.55,z1+0.018),(0,z1+0.025)]

def cork_shape():
    """입구에 꽂는 통마개: 아래가 좁고 위가 조금 넓다"""
    zb=Z(140); zt=Z(-6)
    return [(0,zb),(1.50,zb),(1.58,zb+0.03),(1.62,zb+0.10)]+rounded_top(1.64,zb+0.14,1.86,zt,0.16)[1:]


# 마개 그림이 병 그림 좌표에서 차지하는 자리. JarCanvas.kt 의 CORK_LEFT·CORK_TOP 과 같아야 한다.
CORK_BOX = (120, -40, 520, 170)
LIFTED = 120  # 마개는 병보다 이만큼 아래에 오게 찍는다 (그림 위가 잘리지 않게)


def cork_lights():
    return [
        area((-6,-5,6),2.2,2.2,720,(1,0.955,0.89)),
        area((7,-3,1),3,4,90,(0.95,0.97,1)),
        area((3,6,4),3,2,260,(1,0.93,0.82)),
    ]

CORK_AMBIENT = ((1,0.95,0.90,1), 0.42)

def add_cork():
    o=revolve(dense(cork_shape()),cork_mat(),n=720,name='cork')
    me=o.data
    normals=[v.normal.copy() for v in me.vertices]
    for v,nm in zip(me.vertices,normals):     # 손으로 깎은 것처럼 아주 조금 울퉁불퉁하게
        v.co=v.co+nm*(noise.noise(v.co*2.1)*0.016+noise.noise(v.co*7.0)*0.007)
    return o

def cork_scene():
    s=setup(1280,2000,96); s.render.film_transparent=True; s.camera.location.z+=LIFTED/100/CT
    s.render.use_border=True; s.render.border_min_x=0.08; s.render.border_max_x=0.92; s.render.border_min_y=0.60; s.render.border_max_y=1.0
    return s

def render_cork():
    s=cork_scene()
    w=bpy.data.worlds.new('w'); s.world=w; w.use_nodes=True; bg=w.node_tree.nodes['Background']
    bg.inputs[0].default_value=CORK_AMBIENT[0]; bg.inputs[1].default_value=CORK_AMBIENT[1]
    cork_lights(); add_cork()
    s.render.filepath=str(TMP/'cork.png'); bpy.ops.render.render(write_still=True); print('ok cork',flush=True)


def seated_world():
    """코르크를 밝히는 빛은 마개를 따로 찍을 때와 같고, 유리에 비치는 것은 방이다"""
    w=bpy.data.worlds.new('w'); bpy.context.scene.world=w; w.use_nodes=True; nt=w.node_tree; nt.nodes.clear()
    out=nt.nodes.new('ShaderNodeOutputWorld'); mix=nt.nodes.new('ShaderNodeMixShader'); lp=nt.nodes.new('ShaderNodeLightPath')
    env=room(nt)
    ambient=nt.nodes.new('ShaderNodeBackground'); ambient.inputs[0].default_value=CORK_AMBIENT[0]; ambient.inputs[1].default_value=CORK_AMBIENT[1]
    nt.links.new(lp.outputs['Is Diffuse Ray'],mix.inputs[0]); nt.links.new(env.outputs[0],mix.inputs[1]); nt.links.new(ambient.outputs[0],mix.inputs[2]); nt.links.new(mix.outputs[0],out.inputs[0])


def seated_glass():
    """마개를 꽂은 유리: 그림자 광선은 지나가게 해 속의 코르크가 어두워지지 않게 한다"""
    m=glass_mat(); nt=m.node_tree; p=nt.nodes['Principled BSDF']; out=nt.nodes['Material Output']
    mix=nt.nodes.new('ShaderNodeMixShader'); through=nt.nodes.new('ShaderNodeBsdfTransparent'); lp=nt.nodes.new('ShaderNodeLightPath')
    nt.links.new(lp.outputs['Is Shadow Ray'],mix.inputs[0]); nt.links.new(p.outputs[0],mix.inputs[1]); nt.links.new(through.outputs[0],mix.inputs[2])
    nt.links.new(mix.outputs[0],out.inputs['Surface'])
    return m


def light_only(lights,obj):
    c=bpy.data.collections.new(obj.name); c.objects.link(obj)
    for l in lights: l.light_linking.receiver_collection=c


def render_seated():
    """마개를 꽂은 병 입구를 함께 찍는다: 앞쪽 테두리 너머로 코르크가 휘어 비친다"""
    s=cork_scene(); seated_world()
    glass=revolve(glass_profile(),seated_glass(),name='glass'); cork=add_cork()
    light_only(cork_lights(),cork); light_only(windows(),glass)
    s.render.filepath=str(TMP/'seated.png'); bpy.ops.render.render(write_still=True); print('ok seated',flush=True)


def jar_size(name):
    return Image.open(TMP/name).convert('RGBA').convert('RGBa').resize((640,1000),Image.LANCZOS).convert('RGBA')


def cork_layers():
    x0,y0,x1,y1=CORK_BOX
    body=jar_size('cork.png').crop((x0,y0+LIFTED,x1,y1+LIFTED))
    body.save(RES/'jar_cork.webp',lossless=True,method=6)
    # 입구 테두리 타원의 앞쪽 가장자리보다 위만 남긴다
    yy,xx=np.mgrid[y0:y1,x0:x1]
    edge=54+23*np.sqrt(np.clip(1-((xx-320)/188)**2,0,1))+2
    a=np.asarray(body).copy(); a[...,3]=(a[...,3]*np.clip(edge-yy+0.5,0,1)).astype(np.uint8)
    Image.fromarray(a,'RGBA').save(RES/'jar_cork_head.webp',lossless=True,method=6)


def seated_layer():
    """마개 모양 안쪽만 남긴다. 그 바깥의 유리는 앞 유리 그림이 이어 그린다."""
    x0,y0,x1,y1=CORK_BOX
    a=np.asarray(jar_size('seated.png').crop((x0,y0+LIFTED,x1,y1+LIFTED))).copy()
    cork=np.asarray(Image.open(RES/'jar_cork.webp').convert('RGBA'),float)[...,3]/255
    a[...,3]=(a[...,3]*cork).astype(np.uint8)
    Image.fromarray(a,'RGBA').save(RES/'jar_cork_seated.webp',lossless=True,method=6)


if __name__=='__main__':
    render_glass(); glass_layers(); render_cork(); cork_layers(); render_seated(); seated_layer()
