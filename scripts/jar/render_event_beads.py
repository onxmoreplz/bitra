"""기념일 구슬 그림: 그날의 물건을 모형으로 만들어 Blender Cycles 로 찍는다 (2026-12-29).

`pip install bpy==5.3.1 pillow numpy` 뒤 `python3 scripts/jar/render_event_beads.py [이름 …]`.
빛은 다른 구슬처럼 왼쪽 위에서 온다. 귀처럼 튀어나온 것이 있으면 SCALE 로 줄여 그림 안에 넣는다.
사진이나 AI 그림을 재료로 쓰지 않는다. 모양은 `EventBead` 의 이름과 같다.

지구와 붓글씨에는 재료가 더 필요하다: `RES` 폴더에 npm `world-atlas` 의 land-50m.json 과
데비안 `fonts-unfonts-core` 의 UnGungseo.ttf 를 둔다.
"""
import os
RES = os.environ.get("BEAD_RES", "/tmp/bead-res")
PX = 480
import math, sys
import numpy as np, bpy
from mathutils import Matrix, Vector
def lin(c):
    c=np.asarray(c,float); return np.where(c>0.04045,((c+0.055)/1.055)**2.4,c/12.92)

def hx(s): return np.array([int(s[i:i+2],16)/255 for i in (0,2,4)])

def ss(a,b,x):
    t=np.clip((x-a)/(b-a),0,1); return t*t*(3-2*t)

def mix(a,b,t): return a*(1-t[:,None])+b*t[:,None]

AA=0.012
def inside(d): return ss(AA,-AA,d)   # 부호 거리 → 덮임

import os
NU,NV=(560,280) if os.environ.get('LOW') else (960,480)
def sphere(tilt=0.0, spin=0.0):
    u=np.linspace(0,2*np.pi,NU,endpoint=False); v=np.linspace(0,np.pi,NV+1)
    V,U=np.meshgrid(v,u,indexing='ij')
    d=np.stack([np.sin(V)*np.sin(U),-np.sin(V)*np.cos(U),np.cos(V)],-1).reshape(-1,3)
    i=np.arange(NV)[:,None]*NU+np.arange(NU)[None]; j=np.arange(NV)[:,None]*NU+(np.arange(NU)[None]+1)%NU
    faces=np.stack([i,i+NU,j+NU,j],-1).reshape(-1,4)
    return d,faces,V.reshape(-1),U.reshape(-1)

D,F,TH,PH=sphere()
PHI=(PH+np.pi)%(2*np.pi)-np.pi     # 0 이 정면
def rx(a): return np.array(Matrix.Rotation(a,3,'X'))

def ry(a): return np.array(Matrix.Rotation(a,3,'Y'))

def material(name, rough=0.35, coat=0.0, metal=0.0, sss=0.0, color=None, coat_rough=0.08, grain=0.0, emit=None):
    m=bpy.data.materials.new(name); m.use_nodes=True; nt=m.node_tree; p=nt.nodes["Principled BSDF"]
    if color is None:
        a=nt.nodes.new("ShaderNodeVertexColor"); a.layer_name="Col"; nt.links.new(a.outputs["Color"],p.inputs["Base Color"])
        r=nt.nodes.new("ShaderNodeAttribute"); r.attribute_name="rough"; nt.links.new(r.outputs["Fac"],p.inputs["Roughness"])
    else:
        p.inputs["Base Color"].default_value=(*lin(color),1); p.inputs["Roughness"].default_value=rough
    p.inputs["Coat Weight"].default_value=coat; p.inputs["Coat Roughness"].default_value=coat_rough
    p.inputs["Metallic"].default_value=metal
    if sss:
        p.inputs["Subsurface Weight"].default_value=sss; p.inputs["Subsurface Radius"].default_value=(0.25,0.12,0.08); p.inputs["Subsurface Scale"].default_value=0.25
    if emit is not None:
        p.inputs["Emission Color"].default_value=(*lin(emit),1); p.inputs["Emission Strength"].default_value=1.0
    if grain:
        co=nt.nodes.new("ShaderNodeTexCoord"); n=nt.nodes.new("ShaderNodeTexNoise"); n.inputs["Scale"].default_value=7; n.inputs["Detail"].default_value=6
        b=nt.nodes.new("ShaderNodeBump"); b.inputs["Strength"].default_value=grain; b.inputs["Distance"].default_value=0.03
        nt.links.new(co.outputs["Object"],n.inputs["Vector"]); nt.links.new(n.outputs["Fac"],b.inputs["Height"]); nt.links.new(b.outputs[0],p.inputs["Normal"])
    return m

def ball(col, h=0.0, rough=0.35, mat=None, rot=None, **kw):
    """col: 점마다 색(sRGB), h: 반지름에 더할 높이"""
    P=D*(1+np.broadcast_to(h,(len(D),)))[:,None]
    if rot is not None: P=P@rot.T
    me=bpy.data.meshes.new("b"); me.from_pydata(P.tolist(),[],F.tolist())
    a=me.color_attributes.new("Col",'FLOAT_COLOR','POINT')
    a.data.foreach_set("color",np.c_[lin(np.clip(col,0,1)),np.ones(len(D))].astype(np.float32).ravel())
    r=me.attributes.new("rough",'FLOAT','POINT'); r.data.foreach_set("value",np.broadcast_to(rough,(len(D),)).astype(np.float32).copy())
    me.polygons.foreach_set("use_smooth",np.ones(len(F),bool)); me.update()
    o=bpy.data.objects.new("b",me); bpy.context.collection.objects.link(o)
    me.materials.append(mat or material("paint",**kw)); return o

def lathe(profile, mat, M4, ridges=0, depth=0.0):
    n=240; vs=[];fs=[]
    for r,z in profile:
        for k in range(n):
            a=2*np.pi*k/n; q=r*(1+depth*math.cos(ridges*a)) if ridges else r
            vs.append(tuple(M4@Vector((q*math.cos(a),q*math.sin(a),z))))
    for i in range(len(profile)-1):
        for k in range(n): fs.append((i*n+k,i*n+(k+1)%n,(i+1)*n+(k+1)%n,(i+1)*n+k))
    me=bpy.data.meshes.new("l"); me.from_pydata(vs,[],fs); me.polygons.foreach_set("use_smooth",[True]*len(fs)); me.materials.append(mat)
    o=bpy.data.objects.new("l",me); bpy.context.collection.objects.link(o)
    return o

def torus(R,r,mat,M4):
    bpy.ops.mesh.primitive_torus_add(major_radius=R,minor_radius=r,major_segments=96,minor_segments=24)
    o=bpy.context.object; bpy.ops.object.shade_smooth(); o.matrix_world=M4; o.data.materials.append(mat); return o

def light(loc,size,power,color=(1,1,1),h=None):
    l=bpy.data.lights.new("a",'AREA'); l.energy=power; l.specular_factor=1.0 if power>100 else 0.0; l.size=size; l.shape='DISK'; l.color=color
    if False: pass
    o=bpy.data.objects.new("a",l); o.location=loc; o.rotation_euler=(-Vector(loc)).to_track_quat('-Z','Y').to_euler()
    o.visible_glossy=power>100
    bpy.context.collection.objects.link(o)

def scene():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    s=bpy.context.scene; s.render.engine="CYCLES"; s.cycles.samples=72; s.cycles.use_denoising=True
    s.render.film_transparent=True; s.view_settings.view_transform="Standard"; s.render.resolution_x=s.render.resolution_y=PX
    w=bpy.data.worlds.new("w"); s.world=w; w.use_nodes=True
    w.node_tree.nodes["Background"].inputs[0].default_value=(1.0,0.965,0.93,1); w.node_tree.nodes["Background"].inputs[1].default_value=0.42
    light((-3.6,-4.6,4.4),2.6,360,(1,0.965,0.92))
    light((4,-2,-1.5),4,26,(1,0.9,0.82))
    c=bpy.data.cameras.new("c"); c.type,c.ortho_scale="ORTHO",2.0*160/157
    o=bpy.data.objects.new("c",c); o.location=(0,-10,0); o.rotation_euler=(math.pi/2,0,0); bpy.context.collection.objects.link(o); s.camera=o

def T(rot3, z): return Matrix(rot3.tolist()).to_4x4() @ Matrix.Translation((0,0,z))

def ball_noise(freq, seed):
    g=np.random.default_rng(seed); s=0
    for k in range(14):
        n=g.normal(size=3); n/=np.linalg.norm(n); s=s+np.sin(D@n*freq*g.uniform(.6,1.4)+g.uniform(0,6.28))
    return s/3.7

def ornament():
    R=ry(math.radians(12))@rx(math.radians(34))
    red=hx('9E0713'); white=hx('FBF3E6'); gold=hx('D9A441')
    lat=np.pi/2-TH; col=np.tile(red,(len(D),1)); h=np.zeros(len(D)); ro=np.full(len(D),0.16)
    # 흰 띠 두 줄 사이에 눈꽃
    c0=-0.02
    line=np.maximum(inside(np.abs(lat-c0-0.36)-0.026),inside(np.abs(lat-c0+0.36)-0.026))
    k=8; step=2*np.pi/k; a=((PHI+step/2)%step-step/2)*np.cos(lat); y=lat-c0
    r=np.hypot(a,y); t=np.arctan2(y,a)
    s=np.full(len(D),9.0)
    for j in range(6):
        g=j*np.pi/3+np.pi/2; p=a*np.cos(g)+y*np.sin(g); q=-a*np.sin(g)+y*np.cos(g)
        s=np.minimum(s,np.hypot(p-np.clip(p,0,0.235),q)-0.021)
        for b in (0.135,):
            for sg in (1,-1):
                e=np.array([math.cos(0.95),sg*math.sin(0.95)]); m=np.clip((p-b)*e[0]+q*e[1],0,0.085)
                s=np.minimum(s,np.hypot(p-b-m*e[0],q-m*e[1])-0.018)
    dots=np.hypot(((PHI)%step-step/2)*np.cos(lat),y)-0.034
    paint=np.maximum(np.maximum(line,inside(s)),inside(dots))
    col=mix(col,white,paint); h=h+paint*0.008; ro=ro+paint*0.3
    ball(col,h,ro,rot=R,coat=1.0,coat_rough=0.04)
    g=material("gold",0.22,metal=1.0,color=gold)
    lathe([(0.255,-0.05),(0.262,-0.02),(0.255,0.0),(0.235,0.01),(0.232,0.11),(0.215,0.135),(0.0,0.14)],g,T(R,0.965),ridges=24,depth=0.03)
    torus(0.085,0.022,g,T(R,1.15)@Matrix.Rotation(math.pi/2,4,'X'))

def pumpkin():
    R=ry(math.radians(8))@rx(math.radians(26))
    ribs=10; q=np.abs(np.sin(PHI*ribs/2+np.pi/2*0)); q=np.abs(np.cos(PHI*ribs/2))
    groove=(1-q)**2.2; fade=np.sin(TH)**0.6
    h=-0.13*groove*fade-0.16*np.exp(-(TH/0.34)**2)
    o1,o2=hx('E8954A'),hx('B4582A')
    n=ball_noise(9,3)
    col=mix(np.tile(o1,(len(D),1)),o2,np.clip(groove*0.95+0.10*n,0,1))
    # 얼굴은 보는 쪽에서 잰다
    v=D@R.T; x,z=v[:,0],v[:,2]; front=v[:,1]<0
    x=x-0.0; z=z+0.12
    def tri(cx,cz,w,hh,fl=1):
        X=np.abs(x-cx); Z=(z-cz); return np.maximum(-Z-hh/2,(X*hh+ (Z-hh/2)*w/2)/math.hypot(hh,w/2))
    eyes=np.minimum(tri(-0.33,0.27,0.36,0.34),tri(0.33,0.27,0.36,0.34))
    top=-0.17+0.50*x*x; bot=-0.56+1.45*x*x
    mouth=np.maximum(top*0+z-top,bot-z)*0.75
    tooth=lambda c,edge,up: np.maximum(np.abs(x-c)-0.075,(edge-z) if up else (z-edge))
    mouth=np.maximum(mouth,-tooth(-0.20,top-0.12,True)); mouth=np.maximum(mouth,-tooth(0.14,bot+0.13,False))
    f=np.where(front,np.minimum(eyes,mouth),9)
    cut=inside(f); rim=inside(f-0.028)*(1-cut)
    col=mix(col,hx('FBD79A'),rim*0.75); deep=ss(-0.0,-0.09,f)
    col=mix(col,hx('4A2413'),cut); 
    h=h-0.10*ss(0.01,-0.03,f)
    ball(col,h,0.38+0.3*cut,rot=R,coat=0.35,coat_rough=0.2,grain=0.12)
    g=material("stem",0.6,color=hx('5E6B2C'),grain=0.4)
    lathe([(0.23,-0.12),(0.17,-0.05),(0.115,0.04),(0.10,0.14),(0.125,0.22),(0.11,0.235),(0.0,0.225)],g,T(R,0.86)@Matrix.Rotation(0.16,4,'Y'),ridges=6,depth=0.14)

def curve(pts,r,mat,M4=None,flat=None):
    cv=bpy.data.curves.new("s",'CURVE'); cv.dimensions='3D'; cv.bevel_depth=r; cv.bevel_resolution=8
    sp=cv.splines.new('BEZIER'); sp.bezier_points.add(len(pts)-1)
    for p,q in zip(sp.bezier_points,pts): p.co=q; p.handle_left_type=p.handle_right_type='AUTO'
    o=bpy.data.objects.new("s",cv); bpy.context.collection.objects.link(o); cv.materials.append(mat)
    if M4: o.matrix_world=M4
    return o

def ribbon():
    x,z=D[:,0],D[:,2]; f=D[:,1]<0
    col=np.tile(hx('F6EEE2'),(len(D),1)); red=hx('A3182B'); h=np.zeros(len(D)); ro=np.full(len(D),0.3)
    def lay(d,height,c=red,fold=0):
        nonlocal col,h,ro
        m=inside(d); col=mix(col,c,m); ro=ro*(1-m)+0.42*m; u=ss(0.01,-0.03,d); h=h*(1-u)+(height+fold)*u
    lay(np.abs(z-0.02)-0.115,0.022); 
    # 꼬리
    for sg in (-1,1):
        t=np.clip((0.02-z)/0.74,0,1); cx=sg*(0.06+0.34*t**0.85); wd=0.07+0.075*t
        X=x-cx; d=np.maximum(np.abs(X)-wd,-(z-(-0.70+0.9*np.abs(X)*1.0*(-1)+0.10)) ); d=np.maximum(d,z-0.02)
        cut=(-0.70+0.13)-1.0*(np.abs(X)) ; d=np.maximum(np.maximum(np.abs(X)-wd,z-0.02),(cut-z)*0.8)
        lay(np.where(f,d,9),0.05,mix(np.tile(red,(len(D),1)),hx('7E0F20'),0.7*np.exp(-(X/0.045)**2)),0.018*np.cos(X/wd*2.6))
    # 고리
    for sg in (-1,1):
        X=sg*x; a=np.clip((X-0.02)/0.62,0,1); half=0.075+0.16*np.sin(np.clip(a,0,1)*np.pi*0.62)**1.1; c=0.05+0.13*a
        d=np.maximum((np.abs(z-c)-half)*0.8,-X); e=np.hypot(X-0.47,z-0.17)-0.232; d=np.minimum(np.maximum(d,X-0.47),e); d=np.where(f,d,9)
        ang=np.arctan2(z-0.06,np.maximum(X,1e-3)); fold=0.022*np.cos(ang*17)*np.clip(1.15-a*1.3,0,1)
        inner=np.hypot((X-0.42)/1.5,(z-0.155))-0.085
        shade=mix(np.tile(red,(len(D),1)),hx('7E0F20'),np.clip(0.55*(0.5-0.5*np.cos(ang*17))*np.clip(1.1-a*1.2,0,1),0,1)); shade=mix(shade,hx('6B0C1B'),0.85*inside(inner))
        lay(d,0.07+0.075*np.sin(np.clip(a,0,1)*np.pi*0.8),shade,fold-0.06*ss(0.02,-0.05,inner))
    k=np.maximum(np.abs(x)-0.085,np.abs(z-0.05)-0.11)-0.03; lay(np.where(f,k,9),0.15,red,0.014*np.cos(x*42)-0.6*(x*x+(z-.05)**2))
    ball(col,h-0.03,ro,coat=0.12,coat_rough=0.3)

def snowman():
    x,z=D[:,0],D[:,2]; f=D[:,1]<0; n=ball_noise(16,6); n2=ball_noise(34,7)
    col=np.tile(hx('FBFAF8'),(len(D),1)); h=0.006*n+0.004*n2
    ch=np.where(f,np.minimum(np.hypot(x+0.52,(z+0.13)*1.25),np.hypot(x-0.52,(z+0.13)*1.25)),9); col=mix(col,hx('F3A3A0'),0.75*ss(0.19,0.06,ch))
    ball(col,h,0.6,sss=0.25,grain=0.35)
    coal=material("coal",0.3,color=hx('2A2322'),coat=0.4)
    def dot(px,pz,r,sq=0.6):
        y=-math.sqrt(1-px*px-pz*pz); bpy.ops.mesh.primitive_uv_sphere_add(radius=r,segments=48,ring_count=24,location=(px,y,pz)); bpy.ops.object.shade_smooth(); bpy.context.object.data.materials.append(coal)
    dot(-0.31,0.20,0.088); dot(0.31,0.20,0.088)
    for k in range(5):
        a=(k-2)*0.26; dot(math.sin(a)*0.52,-0.42+0.52*(1-math.cos(a))*1.15,0.042)
    band=material("band",0.4,color=hx('E9DCC8')); fluff=material("fluff",0.9,color=hx('C2404A'),grain=1.0)
    curve([(-0.93*math.cos(t)*-1,-0.42,0.93*math.sin(t)) for t in np.linspace(0.18,math.pi-0.18,9)],0.035,band)
    for sg in (-1,1):
        g=np.random.default_rng(3+sg)
        for k in range(150):
            v=g.normal(size=3); v/=np.linalg.norm(v); p=np.array([sg*0.80,-0.56,0.10])+v*np.array([0.17,0.13,0.20])
            bpy.ops.mesh.primitive_ico_sphere_add(radius=0.045,subdivisions=2,location=tuple(p)); bpy.ops.object.shade_smooth(); bpy.context.object.data.materials.append(fluff)
    c=material("carrot",0.45,color=hx('EE7A22'))
    q=Matrix.Translation((0.02,-0.96,-0.03))@Vector((0.62,-0.75,-0.16)).to_track_quat('Z','Y').to_matrix().to_4x4()
    lathe([(0.0,-0.05),(0.115,-0.04),(0.112,0.03),(0.085,0.18),(0.05,0.36),(0.02,0.47),(0.0,0.49)],c,q)

X,Y0,Z=D[:,0],D[:,1],D[:,2]; FR=Y0<0; N_=len(D); pi=np.pi
X,Y0,Z=D[:,0],D[:,1],D[:,2]; FR=Y0<0; N_=len(D); pi=np.pi
X,Y0,Z=D[:,0],D[:,1],D[:,2]; FR=Y0<0; N_=len(D); pi=np.pi
X,Y0,Z=D[:,0],D[:,1],D[:,2]; FR=Y0<0; N_=len(D); pi=np.pi
def rot(a,b): return ry(math.radians(a))@rx(math.radians(b))

def paint_mat(coat,cr,grain,sss=0):
    m=material("p",coat=coat,coat_rough=cr,grain=grain,sss=sss); nt=m.node_tree
    a=nt.nodes.new("ShaderNodeAttribute"); a.attribute_name="met"; nt.links.new(a.outputs["Fac"],nt.nodes["Principled BSDF"].inputs["Metallic"]); return m

class P:
    def __init__(s,base,r=0.35):
        s.c=np.tile(hx(base),(N_,1)) if isinstance(base,str) else base.copy(); s.h=np.zeros(N_); s.r=np.full(N_,float(r)); s.m=np.zeros(N_)
    def lay(s,d,H=0.03,c='FFFFFF',r=0.3,m=0.0,soft=0.02,front=False,add=False):
        if front: d=np.where(FR,d,9.0)
        a=inside(d); c=hx(c) if isinstance(c,str) else c; s.c=mix(s.c,c,a); s.r=s.r*(1-a)+r*a; s.m=s.m*(1-a)+m*a
        u=ss(0.008,-soft,d); s.h=(s.h+H*u) if add else s.h*(1-u)+H*u
    def done(s,R=None,coat=0.5,cr=0.1,grain=0,shift=None,k=1.0):
        sh=max(0,np.percentile(s.h,99.5))*0.85 if shift is None else shift
        o=ball(s.c,(s.h-sh)*k,s.r,rot=R,mat=paint_mat(coat,cr,grain)); a=o.data.attributes.new("met",'FLOAT','POINT'); a.data.foreach_set("value",s.m.astype(np.float32)); return o

def loc(cx,cz,ro=0.0):
    """보는 쪽 (cx,cz) 에서 접한 평면의 좌표"""
    n=np.array([cx,-math.sqrt(max(0.0,1-cx*cx-cz*cz)),cz]); n/=np.linalg.norm(n); e=np.cross(n,[0,0,1.0]); e/=np.linalg.norm(e); f=np.cross(e,n); e=-e if e[0]<0 else e
    a,b=D@e,D@f; w=np.where(D@n>0,0,9); c,s=math.cos(ro),math.sin(ro); return a*c+b*s+w,-a*s+b*c,np.arccos(np.clip(D@n,-1,1))

def fib(n,ro=0.0):
    i=np.arange(n)+.5; z=1-2*i/n; t=i*2.399963+ro; r=np.sqrt(1-z*z); return np.stack([r*np.cos(t),r*np.sin(t),z],-1)

def seg(a,b,p,q):
    p,q=np.array(p,float),np.array(q,float); e=q-p; t=np.clip(((a-p[0])*e[0]+(b-p[1])*e[1])/(e@e),0,1); return np.hypot(a-p[0]-t*e[0],b-p[1]-t*e[1])

def path(a,b,pts):
    d=np.full(N_,9.0)
    for p,q in zip(pts,pts[1:]): d=np.minimum(d,seg(a,b,p,q))
    return d

def bez(p,c,q,n=18): return [tuple((1-t)**2*np.array(p)+2*t*(1-t)*np.array(c)+t*t*np.array(q)) for t in np.linspace(0,1,n)]

def leafd(a,b,cx,cz,ang,L,w,p=1.0):
    x=(a-cx)*math.cos(ang)+(b-cz)*math.sin(ang)-L; y=-(a-cx)*math.sin(ang)+(b-cz)*math.cos(ang)
    return np.maximum((np.abs(y)-w*np.clip(1-(x/L)**2,0,1)**p)*0.8,np.abs(x)-L),x,y

def leaf(p,a,b,cx,cz,ang,L,w,c,v,H=0.035):
    d,x,y=leafd(a,b,cx,cz,ang,L,w); k=np.exp(-(y/0.012)**2); p.lay(d,H-0.012*k,mix(np.tile(hx(c),(N_,1)),hx(v),k*0.8),0.4)

def petals(rings,cols,axis=None,frill=0.0,point=0.0,seed=1,H=0.03,dark='5A0B18',lip=0.02,amp=0.20,tip=None):
    """바깥에서 안으로 겹치는 꽃잎"""
    ax=np.array([0,-1,0.0]) if axis is None else np.array(axis,float); ax/=np.linalg.norm(ax); r=np.arccos(np.clip(D@ax,-1,1))
    e=np.cross(ax,[0.1,0.2,1.0]); e/=np.linalg.norm(e); f=np.cross(ax,e); t=np.arctan2(D@f,D@e); g=np.random.default_rng(seed)
    p=P(cols[0]); fr=sum(np.sin(t*k+g.uniform(0,6))*1.0 for k in (31,47,67))/3 if frill else 0
    for i,(R0,n) in enumerate(rings):
        ph=g.uniform(0,6.28); w=2*pi/n; q=((t+ph)%w)/w-0.5
        prof=np.sqrt(np.clip(1-(1.9*q)**2,0,1)) if not point else np.clip(1-np.abs(2*q)**1.5,0,1)
        rad=R0*(1-amp+amp*prof) if not point else R0*(1-point+point*prof)
        d=r-rad-frill*fr*min(1,R0); base=np.tile(hx(cols[min(i+1,len(cols)-1)]),(N_,1))
        shade=np.exp(-np.clip(d,0,None)/0.05)*(d>0); p.c=mix(p.c,hx(dark),0.42*shade)
        edge=np.exp(-np.clip(-d,0,None)/0.05); c=mix(base,hx(tip) if tip else np.clip(base+0.10,0,1),edge) ; c=mix(c,hx(dark),0.25*np.exp(-((np.abs(q)-0.5)/0.05)**2))
        p.lay(d,H*(i+1)+lip*edge+0.012*np.cos(q*pi),c,0.5,soft=0.03)
    p.rr=r; p.t=t; return p

def ell(l,rad,mat,R=None,rz=(0,0,0)):
    bpy.ops.mesh.primitive_uv_sphere_add(segments=64,ring_count=32); o=bpy.context.object; bpy.ops.object.shade_smooth(); o.data.materials.append(mat)
    M=Matrix.Translation(l)@Matrix.Rotation(rz[2],4,'Z')@Matrix.Rotation(rz[1],4,'Y')@Matrix.Rotation(rz[0],4,'X')@Matrix.Diagonal((*rad,1)); o.matrix_world=(Matrix(R.tolist()).to_4x4()@M) if R is not None else M; return o

def on(px,pz,k=1.0): return (px*k,-math.sqrt(max(0,1-px*px-pz*pz))*k,pz*k)

GOLD='D9A650'
def dots(p,pts,r,H,c,rough=0.3,m=0): 
    d=np.arccos(np.clip(D@np.array(pts).T,-1,1)).min(1)-r; p.lay(d,H*np.sqrt(np.clip(-d/r,0,1)),c,rough,m)

def full_moon():
    p=P('24324F',0.4); a,b,r=loc(0.10,0.20); n=ball_noise(7,3)
    p.c=mix(p.c,hx('6C7391'),0.75*np.exp(-np.clip(r-0.5,0,None)/0.16)); p.lay(r-0.52,0.04,mix(np.tile(hx('FFF3CF'),(N_,1)),hx('EBCF90'),np.clip(0.2+0.5*n,0,1)),0.5)
    for cx,cz,L in ((-0.42,-0.16,0.36),(0.45,-0.36,0.40),(-0.28,-0.56,0.34)):
        d=np.minimum(np.minimum(seg(X,Z,(cx-L,cz),(cx+L,cz))-0.036,seg(X,Z,(cx-L*.45,cz+0.085),(cx+L*.55,cz+0.085))-0.036),seg(X,Z,(cx-L*.7,cz-0.08),(cx+L*.2,cz-.08))-0.03); p.lay(d,0.06,'F4E4C4',0.35,0,front=True)
    p.done()

def smile():
    p=P('F6CF57',0.3)
    for s in (-1,1): p.lay((np.hypot((X-s*0.24)/0.62,Z-0.22)-0.155)*0.7,-0.03,'3B2A22',0.2,front=True)
    p.lay(path(X,Z,bez((-0.50,-0.10),(0,-0.86),(0.50,-0.10),30))-0.042,-0.03,'3B2A22',0.2,front=True)
    p.done(coat=1,cr=0.04,shift=0)

def rose():
    ax=np.array([0,-1,0.28]); p=petals([(2.3,5),(2.0,5),(1.72,5),(1.45,5),(1.18,4),(0.93,4),(0.70,3),(0.50,3),(0.30,2)],['8E1527','9B182B','A81B2F','B41F34','BE253A','C62C41','CC3448','D23D50','D84859','DE5564'],axis=ax,H=0.030,lip=0.05,dark='2E020A',seed=5,amp=0.42,tip='C73544'); p.done(coat=0.15,cr=0.3)

def sprout():
    p=P('F4EFE3',0.4); x=X+np.where(FR,0,9)
    p.lay(path(x,Z,bez((0.0,0.02),(0.03,-0.25),(0,-0.50)))-0.034,0.05,'7FA05C')
    leaf(p,x,Z,0,0.0,0.62,0.36,0.20,'6B9B57','B6D08F',0.09); leaf(p,x,Z,0,0.0,pi-0.75,0.30,0.17,'86B269','C8DDA1',0.08)
    g=np.maximum((Z+0.46-0.10*np.cos(X*2.2)),-9); p.lay(g,0.03+0.01*ball_noise(25,3),'7A5238',0.8); p.done(coat=0.4)

def checkerboard():
    k=16; rr=8; z=(TH/pi*rr); c=(np.floor((PHI+pi)*k/(2*pi))+np.floor(z))%2; p=P(np.array([hx('F7F0E2'),hx('2A2426')])[c.astype(int)],0.25); p.done(rot(22,34),coat=1,cr=0.04)

def face(p,eyes=0.33,ez=0.08,r=0.075,cheek=None):
    if cheek: 
        for s in(-1,1): d=np.where(FR,np.hypot(X-s*0.56,(Z+0.16)*1.25),9); p.c=mix(p.c,hx(cheek),0.7*ss(0.18,0.05,d))

def eyesballs(e,z,r,col='2A2020'):
    m=material("eye",0.12,color=hx(col),coat=1)
    for s in(-1,1): ell(on(s*e,z,0.985),(r,r*0.6,r*1.1),m)

def cat():
    p=P('FAF4EA',0.6); n=ball_noise(3,4)
    p.lay(np.where(FR,np.hypot((X+0.50)/0.9,(Z-0.62)/0.9)-0.44+0.03*n,9),0,'E3A15F',0.6); p.lay(np.where(FR,np.hypot((X-0.56)/0.8,(Z-0.60))-0.36+0.03*n,9),0,'5A4A44',0.6); face(p,cheek='F2A9A4')
    for s in(-1,1):
        for k in (-1,0,1): p.lay(seg(X,Z,(s*0.50,-0.17+k*0.05),(s*0.84,-0.15+k*0.13))-0.011,0.012,'8B7568',front=True)
        p.lay(path(X,Z,bez((0,-0.20),(s*0.03,-0.33),(s*0.17,-0.26)))-0.017,0.01,'6B4A42',front=True)
    p.lay(np.maximum(np.abs(X)*0.85+(-(Z+0.13))*0.6-0.045,(Z+0.12))-0.018,0.04,'E88E92',front=True); p.done(coat=0.1,cr=0.3); eyesballs(0.34,0.06,0.088)
    for s,c in((-1,'E3A15F'),(1,'5A4A44')):
        M=Matrix.Translation((s*0.56,-0.12,0.74))@Matrix.Rotation(s*0.52,4,'Y')@Matrix.Rotation(0.22,4,'X')
        lathe([(0.30,-0.10),(0.27,0.02),(0.17,0.20),(0.06,0.36),(0.0,0.39)],material("ear",0.6,color=hx(c)),M); M2=M@Matrix.Translation((0,-0.09,-0.01))@Matrix.Scale(0.72,4); lathe([(0.30,-0.10),(0.27,0.02),(0.17,0.20),(0.06,0.36),(0.0,0.39)],material("ear2",0.6,color=hx('F2B9B3')),M2)

def hibiscus():
    p=P('EEE9DF',0.4); a,b,_=loc(0,0.02,0.3); r=np.hypot(a,b); w=2*pi/5
    for k in range(5):
        t=(np.arctan2(b,a)-k*w+pi)%(2*pi)-pi; x,y=r*np.cos(t),r*np.sin(t); d=np.hypot((x-0.46)/1.12,y+0.03)-0.345-0.012*np.sin(t*40); c=mix(np.tile(hx('A92A55'),(N_,1)),hx('EFAFC4'),ss(0.14,0.42,r)); c=mix(c,hx('D983A2'),0.35*np.abs(np.sin(t*26))*ss(0.2,0.6,r)); p.lay(d,0.05+0.04*np.clip(y/0.3,-1,1)+0.05*r,c,0.55,soft=0.03)
    p.done(coat=0.1,cr=0.3); m=material("st",0.6,color=hx('F6E3A0')); g=np.random.default_rng(1); curve([(0,-0.95,0.02),(0.03,-1.08,0.05),(0.05,-1.2,0.10)],0.05,m)
    for k in range(40): u=g.uniform(0,1); v=g.normal(size=3); v/=np.linalg.norm(v); ell((0.05*u+v[0]*0.075,-0.97-0.2*u+v[1]*0.05,0.02+0.08*u+v[2]*0.075),(0.022,)*3,m)

def puppy():
    p=P('F3E3CB',0.7); p.lay(np.where(FR,np.hypot((X-0.42)/0.9,(Z-0.28)/1.15)-0.34,9),0,'C08A57',0.7); n=ball_noise(30,3); p.h+=0.004*n; p.done(coat=0)
    ell((0,-0.80,-0.24),(0.36,0.30,0.27),material("mz",0.7,color=hx('FCF4E6'))); eyesballs(0.36,0.12,0.095); ell((0,-1.09,-0.11),(0.115,0.07,0.085),material("n",0.15,color=hx('2A2020'),coat=1)); d=material("m",0.6,color=hx('6B4A3C'))
    for s in(-1,1): curve([(0,-1.10,-0.24),(s*0.07,-1.08,-0.32),(s*0.17,-1.02,-0.29)],0.016,d); ell((s*0.86,-0.18,0.14),(0.20,0.26,0.52),material("ear",0.75,color=hx('9A6236')),rz=(0.1,s*-0.22,0))
    ell((0,-1.02,-0.40),(0.085,0.05,0.085),material("t",0.35,color=hx('E98C8F')))

def persimmon():
    R=rot(10,36); n=ball_noise(3,2); p=P(mix(np.tile(hx('EE8436'),(N_,1)),hx('D9602A'),np.clip(0.4+0.4*n,0,1)),0.22); p.h=-0.05*np.abs(np.sin(PHI*2))**6*np.sin(TH)*-1*0.4-0.10*np.exp(-(TH/0.4)**2)
    t=(PHI)%(pi/2)-pi/4; rad=0.30+0.40*np.clip(1-np.abs(t/(pi/4))**1.6,0,1); d=(TH-rad)*0.8; p.lay(d,-0.01+0.05*(TH/0.7),mix(np.tile(hx('7B8A4C'),(N_,1)),hx('A98B57'),ss(0.3,0.7,TH)),0.6); p.done(R,coat=0.7,cr=0.07,shift=0.02); lathe([(0.12,-0.05),(0.10,0.02),(0.07,0.12),(0.085,0.18),(0,0.19)],material("s",0.7,color=hx('6B5236')),T(R,0.90))

def olive():
    p=P('F5EEDF',0.42); x=X+np.where(FR,0,9); pts=bez((-0.62,-0.52),(-0.1,-0.35),(0.42,0.66),30); p.lay(path(x,Z,pts)-0.018,0.03,'7C6B45')
    for k in range(3,30,4):
        q=np.array(pts[k]); u=np.array(pts[min(k+1,29)])-np.array(pts[k-1]); an=math.atan2(u[1],u[0])
        for s in(1,-1): leaf(p,x,Z,q[0],q[1],an+s*0.75,0.19,0.062,'77895A' if (k+s)%3 else '98A67E','C5CDA6',0.045)
    for cx,cz in ((-0.18,-0.42),(0.36,0.02),(-0.05,0.30)): d=np.hypot((x-cx)/0.85,Z-cz)-0.095; p.lay(d,0.10*np.sqrt(np.clip(-d/0.09,0,1))+.02,'5D6B35',0.2)
    p.done(coat=0.4)

from PIL import Image,ImageDraw,ImageFont
def mask(draw,n=1200):
    """보는 쪽 원판(-1~1)에 그린 그림을 점마다의 덮임으로"""
    im=Image.new('L',(n,n),0); draw(ImageDraw.Draw(im),n,im); a=np.asarray(im,float)/255
    u=np.clip(((X+1)/2*n).astype(int),0,n-1); v=np.clip(((1-Z)/2*n).astype(int),0,n-1); return np.where(FR,a[v,u],0)

MT=lambda c,r=0.6,coat=0.0,g=0.0,e=None: material("m",r,color=hx(c),coat=coat,grain=g,emit=e)
def patch(p,cx,cz,a,b,c,ro=0.0,r=0.6,H=0.0,soft=0):
    x=(X-cx)*math.cos(ro)+(Z-cz)*math.sin(ro); y=-(X-cx)*math.sin(ro)+(Z-cz)*math.cos(ro); p.lay((np.hypot(x/a,y/b)-1)*min(a,b),H,c,r,front=True)

def fur(p,a=0.004): p.h=p.h+a*ball_noise(36,3)

CREAM='F5EEDF'
def taegeuk():
    p=P('FBFAF6',0.35); th=math.radians(33.69); a=X*math.cos(th)-Z*math.sin(th); b=X*math.sin(th)+Z*math.cos(th); R=0.42; r=np.hypot(a,b)
    red=(b>0); red=np.where(np.hypot(a+R/2,b)<R/2,True,red); red=np.where(np.hypot(a-R/2,b)<R/2,False,red); im=lambda: None
    def tg(d,n,i):
        S=n/2; c=(S,S); q=lambda x,z:(S+x*S,S-z*S)
        d.ellipse([S-R*S,S-R*S,S+R*S,S+R*S],fill=255)
    cr=mask(tg); n=1600; img=np.zeros((n,n)); gx,gz=np.meshgrid(np.linspace(-1,1,n),np.linspace(1,-1,n)); ga=gx*math.cos(th)-gz*math.sin(th); gb=gx*math.sin(th)+gz*math.cos(th); g=gb>0; g=np.where(np.hypot(ga+R/2,gb)<R/2,True,g); g=np.where(np.hypot(ga-R/2,gb)<R/2,False,g)
    from PIL import ImageFilter
    im=Image.fromarray((g*255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(3)); gm=np.asarray(im,float)/255; u=np.clip(((X+1)/2*n).astype(int),0,n-1); v=np.clip(((1-Z)/2*n).astype(int),0,n-1); k=gm[v,u]
    p.lay(r-R,0.035,mix(np.tile(hx('1F4E9C'),(N_,1)),hx('CD2E3A'),k),0.22,front=True)
    K='1E1E22'
    for sx,sz,bars in ((-1,1,(1,1,1)),(1,-1,(0,0,0)),(1,1,(0,1,0)),(-1,-1,(1,0,1))):
        e=np.array([sx*math.cos(th),sz*math.sin(th)]); f=np.array([-e[1],e[0]]); x=X*e[0]+Z*e[1]; y=X*f[0]+Z*f[1]
        for i,full in enumerate(bars):
            d=np.maximum(np.abs(x-(0.60+i*0.088))-0.030,np.abs(y)-0.165)
            if not full: d=np.maximum(d,0.020-np.abs(y))
            p.lay(d,0.022,K,0.3,front=True)
    p.done(coat=0.6,cr=0.07)

def earth():
    import json; t=json.load(open(RES+"/land-50m.json")); sx,sy=t['transform']['scale']; tx,ty=t['transform']['translate']; W,Hh=4096,2048; im=Image.new('L',(W,Hh),0); d=ImageDraw.Draw(im); arcs=[]
    for a in t['arcs']:
        x=y=0; q=[]
        for dx,dy in a: x+=dx; y+=dy; q.append((x*sx+tx,y*sy+ty))
        arcs.append(q)
    def ring(ids):
        o=[]
        for i in ids: q=arcs[i] if i>=0 else arcs[~i][::-1]; o+=q if not o else q[1:]
        return [((x+180)/360*W,(90-y)/180*Hh) for x,y in o]
    for g in t['objects']['land']['geometries']:
        for poly in (g['arcs'] if g['type']=='MultiPolygon' else [g['arcs']]):
            d.polygon(ring(poly[0]),fill=255)
            for h in poly[1:]: d.polygon(ring(h),fill=0)
    from PIL import ImageFilter
    m=np.asarray(im.filter(ImageFilter.GaussianBlur(5)),float)/255; far=np.asarray(im.filter(ImageFilter.GaussianBlur(26)),float)/255
    lon=(PHI+math.radians(118))%(2*pi); lon=np.where(lon>pi,lon-2*pi,lon); lat=pi/2-TH; u=((lon+pi)/(2*pi)*W).astype(int)%W; v=np.clip(((pi/2-lat)/pi*Hh).astype(int),0,Hh-1); L=ss(0.40,0.60,m[v,u]); sea=far[v,u]; n=ball_noise(9,3)
    c=mix(np.tile(hx('1F5F9E'),(N_,1)),hx('5FB3D3'),ss(0.05,0.5,sea)); west=ss(math.radians(116),math.radians(96),lon); dry=np.exp(-((lat-math.radians(27))/0.20)**2)*west+0.9*np.exp(-((lat+math.radians(25))/0.15)**2)*ss(1.85,2.05,lon)*ss(2.65,2.45,lon)+0.6*np.exp(-((lat-math.radians(42))/0.13)**2)*west; land=mix(np.tile(hx('5E9C55'),(N_,1)),hx('DDBB7C'),np.clip(dry+0.15*n,0,1)); land=mix(land,hx('F4F4EF'),ss(1.12,1.28,lat+0.03*n))
    c=c*(1-L[:,None])+land*L[:,None]; c=mix(c,hx('F7F9FA'),ss(-1.15,-1.25,lat)); w=ball_noise(6,31)+0.8*ball_noise(13,8)+0.4*ball_noise(27,4)+0.5*np.sin(lat*8+n); cl=ss(1.25,1.75,w)
    p=P(c,0.18); p.r=0.15+0.45*L; p.h=0.028*L; p.c=mix(p.c,hx('FFFFFF'),0.92*cl); p.h=p.h+0.03*cl; p.r=np.maximum(p.r,0.7*cl); p.done(rot(-14,16),coat=0.5,cr=0.05)

def carnation():
    p=P('FBEFE6',0.45); x=X+np.where(FR,0,9)
    p.lay(path(x,Z,bez((0.0,0.0),(0.03,-0.35),(-0.02,-0.80)))-0.028,0.04,'6F9A5B')
    for s,cz,L in((-1,-0.42,0.20),(1,-0.50,0.20)): leaf(p,x,Z,0,cz,pi/2-s*0.95,L,0.045,'6F9A5B','A8C78E',0.045)
    p.lay(np.maximum(np.abs(x)-(0.07+0.35*np.clip(Z+0.22,0,1)),np.abs(Z+0.13)-0.12)-0.01,0.09,'7FA868')
    a,b=x,Z-0.20
    r=np.hypot(a,b); t=np.arctan2(a,b); g=np.random.default_rng(4)
    for i,(R0,w,c) in enumerate(((0.53,2.15,'C5283C'),(0.47,2.0,'D23A4B'),(0.40,1.85,'DC4C5A'),(0.31,1.7,'E5636C'),(0.21,3.2,'EC7C80'))):
        fr=0.030*np.abs(((t*13/w+i*0.37)%1)-.5)*2+0.030*np.cos(t*7/w+i*1.7); d=np.maximum(r-R0-fr,(np.abs(t)-w)*r*0.8) if w<3 else r-R0-fr; p.c=mix(p.c,hx('6E0E1C'),0.35*np.exp(-np.clip(d,0,None)/0.03)*(d>0)*(r<1)); p.lay(np.where(r<2,d,9),0.05+0.030*i+0.014*np.cos(t*26/w+i),mix(np.tile(hx(c),(N_,1)),hx('F6A9A8'),0.6*np.exp(-np.clip(-d,0,None)/0.03)),0.6,soft=0.03)
    # 리본
    for s in(-1,1): d,_,_=leafd(x,Z,0,-0.33,pi/2-s*1.25,0.15,0.085,0.7); p.lay(d,0.10,'F4C7CB',0.35); q=seg(x,Z,(0,-0.33),(s*0.15,-0.62))-0.032; p.lay(q,0.075,'F0B4BA',0.35)
    p.lay(np.hypot(x,Z+0.33)-0.05,0.13,'E59AA4',0.35); p.done(coat=0.2,cr=0.25)

def hangeul():
    F=ImageFont.truetype(RES+"/UnGungseo.ttf",560)
    p=P('F3EAD6',0.75); p.c=np.clip(p.c*(1+0.012*ball_noise(40,2)[:,None]+0.010*ball_noise(17,5)[:,None]),0,1)
    m=mask(lambda d,n,i:(d.text((n/2,n*0.335),'한',font=F,fill=255,anchor='mm',stroke_width=5),d.text((n/2,n*0.695),'글',font=F,fill=255,anchor='mm',stroke_width=5))); p.c=mix(p.c,hx('1B1917'),np.clip(m*1.02,0,1)); p.r=p.r*(1-m)+0.45*m; p.h=0.010*m
    p.lay(np.maximum(np.abs(X-0.66),np.abs(Z+0.42))-0.075,0.012,'BC3B2E',0.5,front=True); s=ImageFont.truetype(RES+"/UnGungseo.ttf",78); w=mask(lambda d,n,i:d.text((n*0.83,n*0.71),'正',font=s,fill=255,anchor='mm')) ; p.c=mix(p.c,hx('F3EAD6'),w); p.done(coat=0)

def lucky_pouch():
    R=rot(0,10); f=np.cos(PHI*11); neck=np.exp(-((TH-0.62)/0.13)**2); p=P('C22F3A',0.45); p.h=-0.02+0.018*f*ss(1.5,0.5,TH)-0.30*neck-0.10*ss(0.6,0,TH); p.c=mix(p.c,hx('8E1C28'),0.5*ss(0.5,-1,f)*ss(1.4,0.5,TH))
    x=X+np.where(FR,0,9); a,b=x,Z+0.24; r=np.hypot(a,b); p.lay(np.abs(r-0.36)-0.022,p.h+0.025,'E9BE62',0.25,0.9)
    p=p; F=ImageFont.truetype(RES+"/UnGungseo.ttf",400); m=mask(lambda d,n,i:d.text((n/2,n*0.615),'福',font=F,fill=255,anchor='mm',stroke_width=6)); p.c=mix(p.c,hx('E9BE62'),m); p.m=np.maximum(p.m,0.9*m); p.r=p.r*(1-m)+0.25*m; p.h=p.h+0.02*m; p.done(R,coat=0.15,cr=0.3,shift=0)
    g=MT('E9BE62',0.4,.3); bpy.ops.mesh.primitive_torus_add(major_radius=0.43,minor_radius=0.045,major_segments=90); o=bpy.context.object; bpy.ops.object.shade_smooth(); o.data.materials.append(g); o.matrix_world=T(R,0.62)
    for s in(-1,1): curve([(s*0.02,-0.60,0.52),(s*0.20,-0.80,0.62),(s*0.26,-0.88,0.46),(s*0.03,-0.66,0.50)],0.030,g); curve([(s*0.02,-0.62,0.52),(s*0.07,-0.93,0.36),(s*0.12,-1.02,0.22)],0.026,g); ell((s*0.12,-1.03,0.17),(0.05,0.05,0.07),MT('3F7F78' if s<0 else 'F3E3C0',0.4))

def bearface(base,muz,inn,nz='2A2020',eye=0.32):
    p=P(base,0.75); fur(p); p.done(coat=0); 
    for s in(-1,1): ell((s*0.66,-0.10,0.70),(0.25,0.15,0.25),MT(base,0.8)); ell((s*0.66,-0.20,0.70),(0.15,0.08,0.15),MT(inn,0.7))
    ell((0,-0.82,-0.22),(0.36,0.24,0.27),MT(muz,0.75)); eyesballs(eye,0.10,0.072); ell((0,-1.06,-0.10),(0.115,0.06,0.075),MT(nz,0.15,1)); mm=MT('4A4040')
    for s in(-1,1): curve([(0,-1.075,-0.16),(s*0.07,-1.06,-0.29),(s*0.16,-1.01,-0.26)],0.014,mm)

def polar_bear(): 
    bearface('F8F6F1','FFFFFF','E6DCD2'); sc=MT('5B8DB0',0.8,0,0.5); bpy.ops.mesh.primitive_torus_add(major_radius=0.77,minor_radius=0.135,major_segments=90); o=bpy.context.object; bpy.ops.object.shade_smooth(); o.data.materials.append(sc); o.location=(0,0,-0.62); o.rotation_euler=(0.10,0,0); ell((0.36,-0.80,-0.78),(0.12,0.07,0.22),sc,rz=(0,-0.2,0))

def astronaut():
    p=P('F4F1EA',0.35); x=X+np.where(FR,0,9); q=np.hypot(x/1.0,(Z-0.02)/0.80); d=(q-0.70)*0.9; p.lay(np.abs(d-0.03)-0.045,0.05,'D9DCE0',0.3); p.lay(np.abs(d-0.03)-0.018,0.06,'E2853E',0.3)
    n=ball_noise(5,3); v=mix(np.tile(hx('161C3A'),(N_,1)),hx('5A4C93'),np.clip(0.35+0.4*n+0.5*Z,0,1)); p.lay(d,-0.03+0.07*np.sqrt(np.clip(1-(q/0.7)**2,0,1)),v,0.04); g=np.random.default_rng(4)
    for _ in range(26): a,b=g.uniform(-0.5,0.5),g.uniform(-0.35,0.45); p.c=mix(p.c,hx('FFF7DA'),inside(np.hypot(x-a,Z-b)-g.uniform(0.007,0.016)))
    pl=np.hypot(x-0.20,Z-0.10); p.c=mix(p.c,hx('F0B878'),inside(pl-0.13)); rg=np.abs(np.hypot((x-0.20)*0.95+(Z-0.10)*0.3,((Z-0.10)*0.95-(x-0.20)*0.3)*3.6)-0.22)-0.022; p.c=mix(p.c,hx('FBE3BE'),inside(rg)*(1-inside(pl-0.13)*(Z>0.10+(x-0.2)*0.3)))
    p.done(coat=1,cr=0.03)
    for s in(-1,1): ell((s*0.93,-0.16,0.0),(0.11,0.22,0.24),MT('E2853E',0.35,.5))
    curve([(0.45,-0.10,0.86),(0.47,-0.12,1.02),(0.47,-0.12,1.06)],0.022,MT('C9CDD2',0.3)); ell((0.47,-0.12,1.09),(0.055,)*3,MT('D8453C',0.2,1))

def alien():
    p=P('9CCB6B',0.4); face(p,cheek='D9E27A'); p.done(coat=0.6,cr=0.08); e=MT('15131C',0.05,1)
    for s in(-1,1):
        o=ell(on(s*0.37,0.10,0.95),(0.155,0.09,0.25),e,rz=(0,s*0.50,0)); ell(on(s*0.37-0.05,0.21,1.055),(0.035,0.015,0.045),MT('FFFFFF',0.2)); curve([(s*0.28,-0.12,0.90),(s*0.36,-0.14,1.08),(s*0.42,-0.14,1.16)],0.028,MT('8ABB5B',0.4)); ell((s*0.43,-0.14,1.20),(0.075,)*3,MT('F2D35C',0.25,1))
    curve([on(-0.12,-0.34,1.0),on(0,-0.40,1.0),on(0.12,-0.34,1.0)],0.020,MT('3F5E2A'))

def donut():
    p=P('F9EDDC',0.45); p.done(coat=0.4,cr=0.12); M=Matrix.Translation((0,-0.86,0))@Matrix.Rotation(pi/2,4,'X')
    def tor(R0,r,mat,y,sq=1.0): bpy.ops.mesh.primitive_torus_add(major_radius=R0,minor_radius=r,major_segments=120,minor_segments=40); o=bpy.context.object; bpy.ops.object.shade_smooth(); o.data.materials.append(mat); o.matrix_world=Matrix.Translation((0,y,0))@Matrix.Rotation(pi/2,4,'X')@Matrix.Diagonal((1,1,sq,1)); return o
    tor(0.43,0.235,MT('DDA25C',0.6,0.1,0.2),-0.86,0.8); o=tor(0.43,0.228,MT('F29DAE',0.12,1),-0.94,0.85)
    for v in o.data.vertices: t=math.atan2(v.co.y,v.co.x); r=math.hypot(v.co.x,v.co.y); k=1+(0.05*math.sin(t*7)+0.03*math.sin(t*11+1))*(1 if r>0.43 else -0.6)*min(1,abs(r-0.43)/0.15); v.co.x*=k; v.co.y*=k
    cs=[MT(c,0.3,.6) for c in('FFFFFF','F7D36A','8CC5C0','C8323F','8FA9D6')]; g=np.random.default_rng(5); done=[]
    while len(done)<44:
        t=g.uniform(0,2*pi); r=0.43+g.uniform(-0.13,0.13); q=np.array([r*math.cos(t),r*math.sin(t)])
        if any(np.linalg.norm(q-w)<0.095 for w in done): continue
        done.append(q); y=-0.94-0.228*0.85*math.sqrt(1-((r-0.43)/0.228)**2)-0.008; a=g.uniform(0,pi); e=(0.040*math.cos(a),0.040*math.sin(a)); curve([(q[0]-e[0],y,q[1]-e[1]),(q[0]+e[0],y,q[1]+e[1])],0.017,cs[len(done)%5]).data.use_fill_caps=True

def santa():
    p=P('F6CDB2',0.55); face(p,cheek='EE8E84'); p.done(coat=0.1,cr=0.3); eyesballs(0.27,0.06,0.062); w=MT('FFFDF8',0.95,0,0.4); r=MT('C1272F',0.7,0,0.3)
    for v in fib(300,0.1):
        if v[1]<0.25 and v[2]<-0.22-0.16*math.cos(v[0]*3.2)+0.10*abs(v[0]) : ell(tuple(v*0.95),(0.135,0.12,0.13),w)
    for s in(-1,1): ell((s*0.17,-1.02,-0.21),(0.20,0.09,0.085),w,rz=(0,s*0.30,0))
    ell((0,-1.04,-0.07),(0.095,0.08,0.085),MT('EE9C86',0.35,.5)); bpy.ops.mesh.primitive_torus_add(major_radius=0.80,minor_radius=0.15,major_segments=90); o=bpy.context.object; bpy.ops.object.shade_smooth(); o.data.materials.append(w); o.location=(0,-0.06,0.46); o.rotation_euler=(-0.10,0,0)
    lathe([(0.80,0.46),(0.76,0.62),(0.62,0.86),(0.44,1.06),(0.28,1.20),(0.12,1.28),(0,1.30)],r,Matrix.Identity(4)); c=curve([(0.0,-0.10,1.18),(0.34,-0.30,1.16),(0.66,-0.42,0.92),(0.74,-0.46,0.70)],0.15,r)
    for q,a in zip(c.data.splines[0].bezier_points,(1.5,1.1,0.75,0.45)): q.radius=a
    ell((0.75,-0.48,0.60),(0.155,)*3,w)

def penguin():
    p=P('2F3B52',0.45); x=X+np.where(FR,0,9)
    for s in(-1,1): patch(p,s*0.26,0.10,0.36,0.40,'FBF8F1',H=0.01)
    patch(p,0,-0.42,0.62,0.52,'FBF8F1',H=0.01); face(p,cheek='F4A7A0'); p.done(coat=0.4,cr=0.12); eyesballs(0.30,0.10,0.074); b=MT('F09A35',0.3,.7); ell((0,-1.04,-0.06),(0.13,0.13,0.06),b); 
    for s in(-1,1): ell((s*0.96,-0.18,-0.18),(0.10,0.22,0.38),MT('2F3B52',0.5,.2),rz=(0,-s*0.30,0))

FACE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../core/designsystem/src/main/res/font/maruburi_bold.ttf")

def numerals(text,size,at,mat,depth=0.03,M=None):
    cu=bpy.data.curves.new("n",'FONT'); cu.body=text; cu.font=bpy.data.fonts.load(FACE); cu.size=size; cu.extrude=depth; cu.bevel_depth=0.012; cu.bevel_resolution=3; cu.align_x='CENTER'; cu.align_y='CENTER'; cu.space_character=1.02; cu.materials.append(mat)
    o=bpy.data.objects.new("n",cu); bpy.context.collection.objects.link(o); o.matrix_world=(M or Matrix.Identity(4))@Matrix.Translation(at)@Matrix.Rotation(pi/2,4,'X'); return o

def sunbody(R0=0.75):
    g=mix(np.tile(hx('FFC94A'),(N_,1)),hx('F48A2A'),ss(0.35,1.0,np.hypot(X,Z))); p=P(g,0.35); p.h=np.full(N_,R0-1); face(p,cheek='F2703F'); p.done(coat=0.6,cr=0.08,shift=0)
    a,b=MT('F9B233',0.35,.6),MT('F27E2B',0.35,.6)
    for k in range(16):
        t=2*pi*k/16; L=0.30 if k%2==0 else 0.20; M=Matrix.Rotation(-t,4,'Y')@Matrix.Translation((0,0.05,0.74)); lathe([(0.135,-0.06),(0.13,0.0),(0.085,L*0.5),(0.03,L*0.88),(0,L*0.93)],a if k%2==0 else b,M)

def heart(x,z,s):
    x=np.abs(x)/s; z=z/s+0.5
    a=np.hypot(x-0.25,z-0.75)-math.sqrt(2)/4
    m=np.maximum(x+z,0)*0.5; b=np.minimum(np.hypot(x,z-1),np.hypot(x-m,z-m))*np.sign(x-z)
    return np.where(x+z>1,a,b)*s

def mouth(z,w=0.17,d=0.09,r=0.016,c='4A3026',y=0.985,mid=True):
    m=MT(c,0.5)
    for s in(-1,1): curve([on(0,z,y+.012),on(s*w*0.45,z-d,y+.012),on(s*w,z-d*0.35,y+.012)],r,m)

def new_year_sun():
    sunbody(); eye=MT('4A2413',0.15,1)
    for s in(-1,1): curve([(s*0.34,-0.68,0.17),(s*0.23,-0.70,0.26),(s*0.12,-0.72,0.17)],0.026,eye)
    curve([(-0.09,-0.745,0.09),(0,-0.75,0.03),(0.09,-0.745,0.09)],0.022,eye)
    numerals('2027',0.42,(0,-0.80,-0.25),MT('FFF9EA',0.3,.6),0.05)

def choco_sticks():
    p=P('F7D7CF',0.4); p.done(coat=0.5,cr=0.12); bis=MT('E3B271',0.65,0.1,0.25); ch=MT('4A2517',0.22,0.7); alm=MT('E9C48E',0.6); rr=np.random.default_rng(3)
    cap=lambda r,a,b:[(0,a),(r*0.6,a+r*0.10),(r*0.9,a+r*0.3),(r,a+r*0.6)]+[(r,a+r*0.6+(b-a-r*1.2)*q/24) for q in range(1,24)]+[(r,b-r*0.6),(r*0.9,b-r*0.3),(r*0.6,b-r*0.10),(0,b)]
    for k in range(4):
        x=-0.45+0.30*k; e=0.10*abs(k-1.5)/1.5; M=Matrix.Translation((x,-0.99+0.16*abs(x),0)); lathe(cap(0.090,-0.72+e,0.60-e),bis,M); lathe(cap(0.115,-0.26,0.70-e),ch,M)
        if k==1:
            for _ in range(44): t=rr.uniform(-pi*0.95,pi*0.05); z=rr.uniform(-0.20,0.62); ell(tuple(M@Vector((0.115*math.cos(t),0.115*math.sin(t),z))),(0.028,0.022,0.022),alm)
        if k==2: curve([tuple(M@Vector((0.118*math.sin(t),-0.118*abs(math.cos(t))-0.004,-0.18+0.76*t/(7*pi)))) for t in np.linspace(0,7*pi,60)],0.017,MT('F6D9D2',0.3,.5))
        if k==3: 
            c5=[MT(c,0.3,.5) for c in('F2A0AC','F6D36E','9CCBC4','FFFFFF')]
            for j in range(34): t=rr.uniform(-pi*0.95,pi*0.05); z=rr.uniform(-0.20,0.56); ell(tuple(M@Vector((0.115*math.cos(t),0.115*math.sin(t),z))),(0.018,0.018,0.032),c5[j%4],rz=(rr.uniform(0,3),rr.uniform(0,3),0))

def love_letter():
    p=P('F4CFCB',0.45); x=X+np.where(FR,0,9); c,s=math.cos(0.10),math.sin(0.10); u=x*c+Z*s; v=-x*s+Z*c+0.02; w,h=0.66,0.45
    d=np.maximum(np.abs(u)-w,np.abs(v)-h)-0.02; p.lay(d,0.06,'FFFAF0',0.6); q=np.maximum(np.maximum(-v-h,np.abs(u)-w),np.abs(np.abs(u)*(h*0.95/w)-(-v-0.02))-0.008); p.lay(np.where(v<0,q,9),0.05,'D9C9B2',0.6)
    fl=np.maximum(np.maximum((np.abs(u)*(h*1.12/w)-(v+0.09))*0.85,v-h),np.abs(u)-w); p.c=mix(p.c,hx('9A7F68'),0.35*np.exp(-np.clip(fl,0,None)/0.03)*(fl>0)*(d<0)); p.lay(fl-0.01,0.085,'FBEFDD',0.6)
    k=heart(u,v+0.03,0.60)-0.05; dome=0.10+0.15*np.sqrt(np.clip(-k/0.26,0,1)); p.lay(k,dome,'5A2C1A',0.14)
    zz=np.abs(((u*0.9+v*0.5+0.02*np.sin(v*16))%0.17)-0.085)-0.018; p.lay(np.maximum(zz,k+0.035),dome+0.022,'F3A3AE',0.25,soft=0.015); p.done(coat=0.8,cr=0.05)

def hard_hat():
    p=P('F6CDB2',0.5); face(p,cheek='F2A295'); p.done(coat=0.2,cr=0.25); eyesballs(0.30,-0.10,0.075); mouth(-0.34,0.15,0.08,0.018)
    y=MT('F6BE2C',0.22,.9); y2=MT('E2A413',0.25,.8)
    lathe([(1.06,0.14),(1.065,0.18),(1.06,0.22)]+[(1.055*math.cos(t),0.20+0.92*math.sin(t)) for t in np.linspace(0.03,pi/2,24)],y,Matrix.Rotation(0.10,4,'X'))
    o=ell((0,-0.72,0.17),(0.80,0.52,0.055),y,rz=(0.22,0,0))
    for x in(-0.26,0,0.26): curve([(x,-1.02*math.cos(t)*math.sqrt(1-(x*0.9)**2)-0.0,0.22+(0.97-0.35*x*x)*math.sin(t)) for t in np.linspace(0.12,2.2,14)],0.060 if x==0 else 0.045,y2 if x==0 else y)
    ell((0,-1.04,0.46),(0.15,0.04,0.13),MT('FFFFFF',0.3,.6)); g=MT('3F8A5B',0.35); bpy.ops.mesh.primitive_cube_add(size=1,location=(0,-1.085,0.46)); q=bpy.context.object; q.scale=(0.16,0.02,0.05); q.data.materials.append(g); bpy.ops.mesh.primitive_cube_add(size=1,location=(0,-1.085,0.46)); q=bpy.context.object; q.scale=(0.05,0.02,0.16); q.data.materials.append(g)

def pinwheel():
    p=P('A9D3E2',0.45); x=X+np.where(FR,0,9)
    def cloud(cx,cz,s):
        d=np.minimum.reduce([np.hypot(x-cx-a*s,Z-cz-b*s)-r*s for a,b,r in((-0.22,0,0.13),(0,0.07,0.19),(0.22,0,0.14),(0.05,-0.03,0.16))]); p.lay(np.maximum(d,cz-0.11*s-Z),0.04,'FFFFFF',0.7)
    cloud(-0.60,-0.46,0.75); cloud(0.60,-0.62,0.6); p.done(coat=0.5,cr=0.1)
    curve([(0.0,-1.02,0.12),(0.01,-1.0,-0.35),(0.02,-0.72,-0.86)],0.035,MT('FFF6E6',0.4,.4)); C=[('E8574B','F7B5A6'),('F5C13F','FCE6A4'),('4F9FCB','B9DDF0'),('66AE6B','C4E4BE')]; M0=Matrix.Translation((0,-1.10,0.14))@Matrix.Rotation(0.20,4,'Y')
    for k in range(4):
        vs=[];n=26;m=14; T=M0@Matrix.Rotation(-k*pi/2,4,'Y')
        # 접힌 날개: 모서리 한쪽이 가운데로 말려 온다
        for i in range(n+1):
            a=i/n; P0=Vector((0.66*a,0,0.0)); P1=Vector((0.66*a,0,0.66*a)) 
            for j in range(m+1):
                b=j/m; q=P0.lerp(P1,b); lift=0.24*(b**2)*a; 
                q=Vector((q.x*(1-0.30*b*b),-lift-0.01,q.z*(1-0.05*b))); vs.append(tuple(T@q))
        fs=[(i*(m+1)+j,i*(m+1)+j+1,(i+1)*(m+1)+j+1,(i+1)*(m+1)+j) for i in range(n) for j in range(m)]; me=bpy.data.meshes.new("w"); me.from_pydata(vs,[],fs); me.polygons.foreach_set("use_smooth",[True]*len(fs)); me.materials.append(MT(C[k][0],0.35,.5)); o=bpy.data.objects.new("w",me); bpy.context.collection.objects.link(o); so=o.modifiers.new("s",'SOLIDIFY'); so.thickness=0.014
        vs=[tuple(T@Vector(q)) for q in((0.0,-0.02,0.0),(0.46,-0.25,0.62),(0.10,-0.16,0.30))]; me=bpy.data.meshes.new("t"); me.from_pydata(vs,[],[(0,1,2)]); me.materials.append(MT(C[k][1],0.4,.4)); o=bpy.data.objects.new("t",me); bpy.context.collection.objects.link(o); so=o.modifiers.new("s",'SOLIDIFY'); so.thickness=0.014
    ell(tuple(M0@Vector((0,-0.17,0))),(0.085,0.06,0.085),MT('FFF9EC',0.2,1))

def birthday_cake():
    R=rot(0,24); p=P('F7C9CC',0.4); d=TH-(1.12+0.13*np.sin(PHI*6)+0.05*np.sin(PHI*11+1)); p.lay(d,0.055*np.sqrt(np.clip(-d/0.09,0,1)),'FFFAF1',0.3); p.done(R,coat=0.5,cr=0.12)
    g=[material("s",0.3,color=hx(c),coat=.6) for c in 'E98C97 F6CF6E 8FC1B5 8FA9D6'.split()]; rr=np.random.default_rng(3); pts=[]
    while len(pts)<34:
        v=rr.normal(size=3); v/=np.linalg.norm(v)
        if 0.42<v[2]<0.92 and all(np.linalg.norm(v-q)>0.17 for q in pts): pts.append(v); ell(tuple(R@v*1.0),(0.034,)*3,g[len(pts)%4])
    cream=material("cr",0.4,color=hx('FFF6EA'),coat=.3)
    for k in range(18):
        a=2*pi*k/18; lat=-0.42; q=np.array([math.cos(lat)*math.sin(a),-math.cos(lat)*math.cos(a),math.sin(lat)]); ell(tuple(R@q*0.97),(0.125,0.125,0.105),cream)
    M=T(R,0.95); lathe([(0.062,-0.05),(0.062,0.30),(0.05,0.32),(0,0.32)],material("cd",0.35,color=hx('E98C97'),coat=.5),M); lathe([(0,0.33),(0.045,0.39),(0.05,0.43),(0.025,0.52),(0,0.57)],material("fl",0.5,color=hx('F9C04D'),emit=hx('F6A93B')),M)

SCALE = dict(birthday_cake=0.80, cat=0.86, puppy=0.88, lucky_pouch=0.95, polar_bear=0.88, astronaut=0.88, alien=0.80, santa=0.77, penguin=0.90, new_year_sun=0.95, hard_hat=0.86)
# 위로 솟은 것은 조금 내려 찍는다
RAISE = dict(birthday_cake=0.12, santa=0.14, alien=0.08, astronaut=0.03, hard_hat=0.06)
NAMES = """snowman full_moon ribbon smile rose sprout checkerboard cat hibiscus puppy persimmon olive pumpkin ornament taegeuk earth carnation hangeul lucky_pouch polar_bear astronaut penguin donut alien santa new_year_sun choco_sticks love_letter hard_hat pinwheel birthday_cake""".split()
SIDE = 480   # 받은 순간에는 크게 보인다. 병과 장식장에서는 앱이 줄여 읽는다


def main():
    import tempfile
    from PIL import Image
    res = os.path.join(os.path.dirname(__file__), "../../core/jarscene/src/main/res/drawable-nodpi")
    for name in sys.argv[1:] or NAMES:
        scene()
        shot = bpy.context.scene
        globals()[name]()
        shot.camera.data.ortho_scale /= SCALE.get(name, 1.0)
        shot.camera.location.z = RAISE.get(name, 0)
        shot.render.filepath = os.path.join(tempfile.gettempdir(), name + ".png")
        bpy.ops.render.render(write_still=True)
        image = Image.open(shot.render.filepath).convert("RGBA").resize((SIDE, SIDE), Image.LANCZOS)
        # 생일 구슬은 아직 장식장의 빈자리에만 보인다
        path = os.path.join(res, f"event_bead_{name}.webp") if name != "birthday_cake" else os.path.join(
            os.path.dirname(__file__), "../../feature/archive/src/main/res/drawable-nodpi/bead_birthday_cake.webp")
        image.save(path, quality=88, method=6)


if __name__ == "__main__":
    main()
