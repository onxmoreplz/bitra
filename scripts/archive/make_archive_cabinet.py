"""완성한 병 보관함(목록 맨 아래, 2026-12-17 시안: 플루티드 유리문 오크 장) 그림을 만든다.

  archive_cabinet_back.webp   장 안쪽 뒷판과 안쪽 바닥판 (유리 열린 곳 안)
  archive_jar_{wood,white,mixed}_{left,right}.webp   유리 줄무늬에 굴절된 병 (자리 left/right/center 마다 따로, 같은 크기 한 장)
  archive_cabinet_front.webp  오크 틀·다리·놋쇠 손잡이·줄무늬 유리·바닥 그림자

모든 장이 같은 크기라 겹쳐 놓기만 하면 된다 (4px = 1dp). 병 원본은 src/ 의 봉인한 병 그림이다.
나뭇결은 코드로 만든 결 질감이다 (사진 아님).
"""
import math
import os

import cairo
import cv2
import numpy as np

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
OUT = os.path.join(ROOT, "feature/habit-list/src/main/res/drawable-nodpi")
SRC = os.path.join(os.path.dirname(__file__), "src")

S = 4  # px per dp
CW, BH, LH = 960, 424, 132          # 몸통 폭·높이, 다리 높이
PAD_X, PAD_TOP, PAD_BOT = 70, 70, 70
W = CW + 2 * PAD_X
H = PAD_TOP + BH + LH + PAD_BOT
X0, Y0 = PAD_X, PAD_TOP
RNG = np.random.default_rng(17)

FRAME = 34          # 문틀 폭
RABBET = 10         # 유리 둘레 안쪽 턱
GX, GY = X0 + FRAME + RABBET, Y0 + FRAME + RABBET - 4
GW, GH = CW - 2 * (FRAME + RABBET), BH - 2 * (FRAME + RABBET) + 6
PERIOD = 20         # 유리 줄무늬 한 칸 폭


def noise(h, w, cells_y, cells_x, seed):
    g = np.random.default_rng(seed).normal(0, 1, (cells_y, cells_x)).astype(np.float32)
    return cv2.resize(g, (w, h), interpolation=cv2.INTER_CUBIC)


def oak(h, w, vertical, seed, tone=0.0):
    """오크 결 한 장. 결이 가로로 흐르게 만든 뒤 세로 부품이면 돌린다. tone>0 은 짙게."""
    if vertical:
        h, w = w, h
    yy = np.arange(h, dtype=np.float32)[:, None] * np.ones((1, w), np.float32)
    warp = 5.0 * noise(h, w, max(2, h // 120), max(2, w // 260), seed) + 2.0 * noise(h, w, h // 40 + 2, w // 90 + 2, seed + 1)
    rings = 0.5 + 0.5 * np.sin((yy * 0.11 + warp) * 2 * math.pi / 6.0)
    streak = cv2.GaussianBlur(np.random.default_rng(seed + 2).normal(0, 1, (h, w)).astype(np.float32), (0, 0), sigmaX=60, sigmaY=0.9)
    streak = streak / (np.abs(streak).max() + 1e-6)
    fine = cv2.GaussianBlur(np.random.default_rng(seed + 3).normal(0, 1, (h, w)).astype(np.float32), (0, 0), sigmaX=18, sigmaY=0.5)
    fine = fine / (np.abs(fine).max() + 1e-6)
    pores = (cv2.GaussianBlur(np.random.default_rng(seed + 4).normal(0, 1, (h, w)).astype(np.float32), (0, 0), sigmaX=7, sigmaY=0.5) > 1.15 * 0.08).astype(np.float32)
    pores = cv2.GaussianBlur(pores, (0, 0), 0.6)
    t = np.clip(0.16 * rings ** 1.6 + 0.30 * streak + 0.22 * fine + 0.05 * pores + tone, 0, 1)[..., None]
    light = np.array([0.87, 0.73, 0.54], np.float32)
    dark = np.array([0.73, 0.56, 0.36], np.float32)
    tex = light * (1 - t) + dark * t
    tex = tex * (1 - 0.05 * pores[..., None])
    # 넓게 번지는 은은한 반사(새틴 마감): 부품마다 위치가 다른 완만한 밝기 변화
    sat = cv2.GaussianBlur(np.random.default_rng(seed + 9).normal(0, 1, (h, w)).astype(np.float32), (0, 0), sigmaX=90, sigmaY=14)
    sat = sat / (np.abs(sat).max() + 1e-6)
    tex = tex * (1.0 + 0.05 * sat[..., None])
    return np.rot90(tex).copy() if vertical else tex


def new_surface(w=W, h=H):
    surf = cairo.ImageSurface(cairo.FORMAT_ARGB32, w, h)
    return surf, cairo.Context(surf)


def mask_of(draw):
    surf, c = new_surface()
    c.set_source_rgba(1, 1, 1, 1)
    draw(c)
    c.fill()
    surf.flush()
    a = np.frombuffer(surf.get_data(), np.uint8).reshape(H, W, 4)[..., 3].astype(np.float32) / 255
    return a


def rect(x, y, w, h, r=0):
    def draw(c):
        c.new_path()
        if r <= 0:
            c.rectangle(x, y, w, h)
            return
        c.arc(x + w - r, y + r, r, -math.pi / 2, 0)
        c.arc(x + w - r, y + h - r, r, 0, math.pi / 2)
        c.arc(x + r, y + h - r, r, math.pi / 2, math.pi)
        c.arc(x + r, y + r, r, math.pi, 1.5 * math.pi)
        c.close_path()
    return draw


class Canvas:
    """straight-alpha 합성판 (float RGB, 알파)."""
    def __init__(self):
        self.rgb = np.zeros((H, W, 3), np.float32)
        self.a = np.zeros((H, W), np.float32)

    def over(self, rgb, a):
        a = a[..., None] if a.ndim == 2 else a
        out_a = a + self.a[..., None] * (1 - a)
        self.rgb = np.where(out_a > 1e-6, (rgb * a + self.rgb * self.a[..., None] * (1 - a)) / np.maximum(out_a, 1e-6), 0)
        self.a = out_a[..., 0]

    def paint(self, mask, tex_full):
        self.over(tex_full, mask)

    def shade(self, mask, color, alpha):
        self.over(np.ones((H, W, 3), np.float32) * np.array(color, np.float32), mask * alpha)


def full_tex(x, y, w, h, vertical, seed, tone=0.0):
    t = np.zeros((H, W, 3), np.float32)
    part = oak(h, w, vertical, seed, tone)
    t[y:y + h, x:x + w] = part
    return t


def edge_light(mask, dx, dy, strength, blur=1.2):
    """마스크 윗·왼쪽 모서리(빛 쪽)는 밝게, 아래·오른쪽은 어둡게."""
    m = cv2.GaussianBlur(mask, (0, 0), blur)
    sh = np.roll(np.roll(m, dy, 0), dx, 1)
    lit = np.clip(mask - sh, 0, 1)
    dark = np.clip(sh - mask, 0, 1)
    return lit, dark


def build_front():
    cv = Canvas()
    # --- 다리 (앞 둘, 뒤 둘은 작고 어둡게) ---
    def leg(x, top, bottom, w_top, w_bot, seed, dim):
        def draw(c):
            c.move_to(x, top); c.line_to(x + w_top, top)
            c.line_to(x + w_top - (w_top - w_bot) / 2, bottom)
            c.line_to(x + (w_top - w_bot) / 2, bottom); c.close_path()
        m = mask_of(draw)
        tex = full_tex(int(x) - 4, int(top), int(w_top) + 8, int(bottom - top), True, seed, tone=0.12)
        gx_ = np.linspace(0, 1, W, dtype=np.float32)[None, :, None]
        cyl = 0.80 + 0.30 * np.abs(np.sin(np.clip((gx_ - x / W) / (w_top / W), 0, 1) * math.pi)) ** 1.2
        cv.paint(m, np.clip(tex * cyl * dim, 0, 1))
    leg(X0 + 74, Y0 + BH - 6, Y0 + BH + LH * 0.74, 26, 17, 31, 0.78)
    leg(X0 + CW - 74 - 26, Y0 + BH - 6, Y0 + BH + LH * 0.74, 26, 17, 32, 0.78)
    leg(X0 + 44, Y0 + BH - 6, Y0 + BH + LH, 34, 20, 33, 1.0)
    leg(X0 + CW - 44 - 34, Y0 + BH - 6, Y0 + BH + LH, 34, 20, 34, 1.0)
    # 앞 다리 아래 받침 폭(마루에 닿는 선)은 그림자로 처리한다
    # --- 아랫가로대 ---
    m = mask_of(rect(X0 + 70, Y0 + BH - 4, CW - 140, 20, 2))
    cv.paint(m, full_tex(X0 + 70, Y0 + BH - 4, CW - 140, 20, False, 41, 0.05) * 0.92)
    lit, dark = edge_light(m, 0, 2, 1)
    cv.shade(lit, (1, 0.95, 0.82), 0.35); cv.shade(dark, (0.2, 0.12, 0.05), 0.35)
    # --- 몸통(문틀) ---
    body = mask_of(rect(X0, Y0, CW, BH, 4))
    cv.paint(body, full_tex(X0, Y0, CW, BH, False, 51))
    # 문틀 세로 기둥(결 세로)과 가로 레일(결 가로)
    for (x, y, w, h, vert, sd) in (
        (X0, Y0, FRAME, BH, True, 52), (X0 + CW - FRAME, Y0, FRAME, BH, True, 53),
        (X0 + FRAME, Y0, CW - 2 * FRAME, FRAME, False, 54), (X0 + FRAME, Y0 + BH - FRAME, CW - 2 * FRAME, FRAME, False, 55),
    ):
        cv.paint(mask_of(rect(x, y, w, h)), full_tex(x, y, w, h, vert, sd, 0.02))
    # 이음선(기둥-레일 만나는 곳)
    seam = mask_of(lambda c: [c.rectangle(X0 + FRAME - 1, Y0, 2, BH), c.rectangle(X0 + CW - FRAME - 1, Y0, 2, BH)])
    cv.shade(seam, (0.25, 0.15, 0.06), 0.35)
    lit, dark = edge_light(body, 2, 2, 1, 1.6)
    cv.shade(lit, (1, 0.96, 0.84), 0.55); cv.shade(dark, (0.18, 0.11, 0.05), 0.45)
    # --- 윗판 ---
    slab = mask_of(rect(X0 - 16, Y0 - 30, CW + 32, 40, 5))
    cv.paint(slab, full_tex(X0 - 16, Y0 - 30, CW + 32, 40, False, 61, -0.05) * 1.04)
    face = mask_of(rect(X0 - 16, Y0 - 6, CW + 32, 16, 3))
    cv.shade(face, (0.3, 0.2, 0.1), 0.18)
    lit, dark = edge_light(slab, 0, 3, 1, 1.4)
    cv.shade(lit, (1, 0.97, 0.88), 0.7); cv.shade(dark, (0.2, 0.12, 0.05), 0.5)
    under = mask_of(rect(X0, Y0 + 8, CW, 26)) * (1 - slab)
    under = cv2.GaussianBlur(under, (0, 0), 7) * body
    cv.shade(under, (0.1, 0.06, 0.02), 0.45)
    # --- 유리 둘레 안쪽 턱(rabbet): 안으로 들어간 면, 위·왼쪽이 그림자 ---
    outer = mask_of(rect(GX - RABBET, GY - RABBET, GW + 2 * RABBET, GH + 2 * RABBET, 2))
    inner = mask_of(rect(GX, GY, GW, GH))
    ring = np.clip(outer - inner, 0, 1)
    cv.paint(ring, full_tex(GX - RABBET, GY - RABBET, GW + 2 * RABBET, GH + 2 * RABBET, False, 71, 0.10) * 0.82)
    lit, dark = edge_light(outer, 2, 2, 1, 1.0)
    cv.shade(dark * outer, (1, 0.95, 0.85), 0.35)
    cv.shade(np.clip(cv2.GaussianBlur(inner, (0, 0), 6) * ring, 0, 1), (0.1, 0.06, 0.02), 0.35)
    # --- 유리 구멍: 몸통 알파를 뚫는다 (뒤 그림은 뒤에 깔린다) ---
    hole = inner
    cv.a = cv.a * (1 - hole)
    # --- 줄무늬 유리 (반투명) ---
    xs = np.arange(W, dtype=np.float32)
    ph = ((xs - GX) % PERIOD) / PERIOD
    prof = np.cos(ph * 2 * math.pi)                       # -1..1 : 줄마다 볼록 렌즈
    rib_dark = np.clip(-prof, 0, 1) ** 1.3 * 0.15
    rib_lit = np.clip(prof, 0, 1) ** 3 * 0.22
    tint = 0.05
    gl_rgb = np.ones((H, W, 3), np.float32) * np.array([0.88, 0.92, 0.90], np.float32)
    gl_a = (tint + rib_dark[None, :]) * hole
    lit_a = (rib_lit[None, :]) * hole
    cv.over(gl_rgb * 0.30, gl_a)                           # 그늘진 골
    cv.over(np.ones((H, W, 3), np.float32), lit_a)         # 밝은 능선
    # 줄 사이 골에 생기는 가는 하이라이트 선 (유리 단면이 빛을 받는 모양)
    seam_hi = np.exp(-(((ph - 0.5) / 0.045) ** 2)) * 0.30
    cv.over(np.ones((H, W, 3), np.float32), seam_hi[None, :] * hole)
    frost = cv2.GaussianBlur(np.random.default_rng(5).normal(0, 1, (H, W)).astype(np.float32), (0, 0), 1.2)
    cv.over(np.ones((H, W, 3), np.float32), np.clip(frost * 0.35, 0, 1) * 0.05 * hole)
    # 비스듬한 빛 띠 두 줄 + 위쪽 안쪽 그림자 + 왼쪽 안쪽 그림자
    sheen = np.zeros((H, W), np.float32)
    for sx, wd, aa in ((GX + GW * 0.16, 90, 0.20), (GX + GW * 0.30, 26, 0.14), (GX + GW * 0.68, 40, 0.07)):
        pts = np.array([[sx, GY], [sx + wd, GY], [sx + wd - GH * 0.55, GY + GH], [sx - GH * 0.55, GY + GH]], np.int32)
        cv2.fillPoly(sheen, [pts], aa)
    sheen = cv2.GaussianBlur(sheen, (0, 0), 3) * hole
    cv.over(np.ones((H, W, 3), np.float32), sheen)
    topsh = np.zeros((H, W), np.float32)
    ys = np.arange(H, dtype=np.float32)[:, None]
    topsh = np.clip(1 - (ys - GY) / 46.0, 0, 1) ** 1.5 * hole * 0.22
    cv.over(np.ones((H, W, 3), np.float32) * np.array([0.12, 0.07, 0.03], np.float32), topsh)
    glass_edge = cv2.GaussianBlur(hole, (0, 0), 1.1)
    cv.over(np.ones((H, W, 3), np.float32), np.clip(glass_edge - hole, 0, 1) * 0.0)
    # --- 놋쇠 손잡이 ---
    kx, ky = X0 + CW - FRAME / 2 - 1, Y0 + BH / 2
    surf, c = new_surface()
    g = cairo.RadialGradient(kx - 3, ky - 4, 1, kx, ky, 13)
    g.add_color_stop_rgb(0, 1.0, 0.93, 0.70); g.add_color_stop_rgb(0.45, 0.80, 0.62, 0.30); g.add_color_stop_rgb(1, 0.46, 0.33, 0.14)
    c.arc(kx, ky, 12, 0, 2 * math.pi); c.set_source(g); c.fill()
    surf.flush()
    arr = np.frombuffer(surf.get_data(), np.uint8).reshape(H, W, 4).astype(np.float32) / 255
    ka = arr[..., 3]; krgb = arr[..., [2, 1, 0]] / np.maximum(arr[..., 3:4], 1e-6)
    kshadow = cv2.GaussianBlur(np.roll(np.roll(ka, 5, 0), 4, 1), (0, 0), 3.0)
    cv.over(np.zeros((H, W, 3), np.float32), kshadow * 0.5)
    cv.over(krgb, ka)
    # --- 바닥 접촉 그림자 + 벽 그림자 ---
    shadow = np.zeros((H, W), np.float32)
    floor_y = Y0 + BH + LH
    # 다리 밑 접지 그림자(ambient occlusion): 다리 끝에 바짝 붙은 짙고 좁은 그림자 + 장 아래로 넓게 퍼지는 옅은 그림자
    tight = np.zeros((H, W), np.float32)
    for lx, lw in ((X0 + 44, 20), (X0 + CW - 44 - 34, 20)):
        cv2.ellipse(tight, (int(lx + 17), floor_y + 1), (int(lw * 1.1), 6), 0, 0, 360, 0.45, -1)
    for lx, lw in ((X0 + 74, 17), (X0 + CW - 74 - 26, 17)):
        cv2.ellipse(tight, (int(lx + 13), int(Y0 + BH + LH * 0.74) + 1), (int(lw * 1.0), 4), 0, 0, 360, 0.25, -1)
    tight = cv2.GaussianBlur(tight, (0, 0), 3.2)
    soft = np.zeros((H, W), np.float32)
    cv2.ellipse(soft, (X0 + CW // 2 + 10, floor_y - 4), (int(CW * 0.46), 20), 0, 0, 360, 0.18, -1)
    soft = cv2.GaussianBlur(soft, (0, 0), 12)
    shadow = np.clip(tight + soft, 0, 0.9)
    wall = np.zeros((H, W), np.float32)
    cv2.rectangle(wall, (X0 + 26, Y0 - 12), (X0 + CW + 12, int(Y0 + BH + LH * 0.5)), 0.30, -1)
    wall = cv2.GaussianBlur(wall, (0, 0), 16)
    behind = Canvas()
    behind.over(np.zeros((H, W, 3), np.float32), np.clip(wall + shadow, 0, 0.7))
    # 그림자는 장 뒤에 깐다
    final = Canvas()
    final.over(behind.rgb, behind.a)
    final.over(cv.rgb, cv.a)
    return final



def draw_books(cv, shelf_top):
    """선반 양끝에 세워 둔 책들 (리넨 톤 표지, 책등 띠). 가운데는 병 자리라 비운다 (2026-12-19 사진 시안)."""
    groups = (
        (GX + 22, [(30, 0.80, (0.80, 0.74, 0.64)), (24, 0.70, (0.46, 0.50, 0.44)), (34, 0.86, (0.62, 0.45, 0.34)), (22, 0.64, (0.86, 0.82, 0.72))]),
        (GX + GW - 22 - 104, [(26, 0.66, (0.72, 0.64, 0.52)), (32, 0.78, (0.40, 0.34, 0.28)), (28, 0.70, (0.82, 0.77, 0.66))]),
    )
    maxh = shelf_top - GY - 40
    for x, items in groups:
        for (bw, hr, col) in items:
            bh = int(maxh * hr)
            top = shelf_top + 6 - bh
            m = mask_of(rect(x, top, bw, bh, 2))
            tex = np.ones((H, W, 3), np.float32) * np.array(col, np.float32)
            xs_ = np.arange(W, dtype=np.float32)[None, :]
            cyl = 0.86 + 0.16 * np.clip((xs_ - x) / bw, 0, 1)            # 왼쪽(빛 쪽)이 밝은 책등
            tex = tex * cyl[..., None]
            lin = np.random.default_rng(int(x) + bw).normal(0, 1, (H, W)).astype(np.float32)
            lin = cv2.GaussianBlur(lin, (0, 0), sigmaX=0.7, sigmaY=2.4)
            tex = tex * (1 + 0.05 * lin / (np.abs(lin).max() + 1e-6) * 4)[..., None]
            cv.paint(m, np.clip(tex, 0, 1))
            for fy in (0.16, 0.22, 0.78):
                band = mask_of(rect(x, top + int(bh * fy), bw, 3))
                cv.shade(band, (0.22, 0.17, 0.12), 0.45)
            lit, dark = edge_light(m, 1, 1, 1, 0.9)
            cv.shade(lit, (1, 0.97, 0.9), 0.35); cv.shade(dark, (0.1, 0.07, 0.04), 0.4)
            x += bw
        sh = np.zeros((H, W), np.float32)
        cv2.rectangle(sh, (int(items and (x - sum(i[0] for i in items))) , shelf_top - 2), (x + 4, shelf_top + 8), 0.5, -1)
        cv.shade(cv2.GaussianBlur(sh, (0, 0), 5), (0.1, 0.06, 0.02), 0.5)


def build_back():
    cv = Canvas()
    inner = mask_of(rect(GX, GY, GW, GH))
    tex = full_tex(GX, GY, GW, GH, True, 81, -0.02) * 0.93
    ys = np.arange(H, dtype=np.float32)[:, None]
    xs = np.arange(W, dtype=np.float32)[None, :]
    grad = (1.12 - 0.16 * np.clip((ys - GY) / GH, 0, 1))[..., None]
    tex = tex * grad
    # 가운데 은은한 빛, 가장자리 어두움
    vig = 1 - 0.22 * np.clip(np.abs(xs - (GX + GW / 2)) / (GW / 2), 0, 1) ** 2
    tex = tex * vig[..., None]
    cv.paint(inner, tex)
    # 안쪽 바닥판 (앞이 밝은 윗면)
    shelf_top = GY + GH - 56
    shelf = mask_of(rect(GX, shelf_top, GW, 56))
    cv.paint(shelf, full_tex(GX, shelf_top, GW, 56, False, 91, -0.05) * 0.98)
    front_edge = mask_of(rect(GX, GY + GH - 14, GW, 14))
    cv.shade(front_edge, (0.35, 0.24, 0.12), 0.35)
    line = mask_of(rect(GX, shelf_top, GW, 3))
    cv.shade(line, (0.15, 0.08, 0.02), 0.5)
    draw_books(cv, shelf_top)
    # 윗쪽 안쪽 그림자 · 옆 그림자
    topsh = np.clip(1 - (ys - GY) / 70.0, 0, 1) ** 1.6 * inner * 0.30
    cv.shade(topsh, (0.1, 0.06, 0.02), 1.0)
    sides = (np.clip(1 - (xs - GX) / 60.0, 0, 1) + np.clip(1 - (GX + GW - xs) / 60.0, 0, 1)) * inner * 0.28
    cv.shade(sides, (0.1, 0.06, 0.02), 1.0)
    return cv, shelf_top


def refract(img, x_offset):
    """줄무늬 유리 뒤 물체: 줄마다 가로로 엿가락처럼 휘고 흐려진다. x_offset 은 줄무늬 위상 맞춤용 글로벌 x."""
    h, w = img.shape[:2]
    xs = np.arange(w, dtype=np.float32) + x_offset
    ph = ((xs - GX) % PERIOD) / PERIOD
    shift = (ph - 0.5) * PERIOD * 0.7
    mapx = np.tile((np.arange(w, dtype=np.float32) + shift)[None, :], (h, 1)).astype(np.float32)
    mapy = np.tile(np.arange(h, dtype=np.float32)[:, None], (1, w))
    out = cv2.remap(img, mapx, mapy, cv2.INTER_LINEAR, borderMode=cv2.BORDER_CONSTANT, borderValue=(0, 0, 0, 0))
    return cv2.GaussianBlur(out, (5, 1), 0)


def jar_layer(style, side, shelf_top):
    src = cv2.imread(os.path.join(SRC, f"jar_{style}.png"), cv2.IMREAD_UNCHANGED).astype(np.float32) / 255
    ys, xs = np.where(src[..., 3] > 0.01)
    src = src[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
    jh = shelf_top - GY - 38
    k = jh / src.shape[0]
    src = cv2.resize(src, (int(src.shape[1] * k), jh), interpolation=cv2.INTER_AREA)
    jw = src.shape[1]
    cx = GX + GW * {"left": 0.30, "right": 0.70, "center": 0.50}[side]
    px, py = int(cx - jw / 2), shelf_top + 8 - jh
    layer = np.zeros((H, W, 4), np.float32)
    # 바닥판 위 그림자
    sh = np.zeros((H, W), np.float32)
    cv2.ellipse(sh, (int(cx), shelf_top + 10), (int(jw * 0.5), 9), 0, 0, 360, 0.55, -1)
    sh = cv2.GaussianBlur(sh, (0, 0), 6)
    layer[..., 3] = sh
    # 병 (BGRA 로 읽힌 값을 RGB 순서로)
    rgb = src[..., [2, 1, 0]]
    a = src[..., 3]
    region = layer[py:py + src.shape[0], px:px + jw]
    out_a = a + region[..., 3] * (1 - a)
    region[..., :3] = np.where(out_a[..., None] > 1e-6, rgb * a[..., None] / np.maximum(out_a[..., None], 1e-6), 0)
    region[..., 3] = out_a
    # 병목에 감은 삼끈과 크래프트 꼬리표 (2026-12-19 사진 시안)
    ny = py + int(src.shape[0] * 0.17)
    nx0, nx1 = px + int(jw * 0.34), px + int(jw * 0.66)
    surf, cc = new_surface()
    cc.set_source_rgba(0.80, 0.68, 0.46, 1); cc.set_line_width(3)
    cc.move_to(nx0, ny); cc.curve_to(nx0 + 14, ny + 7, nx1 - 14, ny + 7, nx1, ny); cc.stroke()
    cc.save(); cc.translate(nx1 + 6, ny + 20); cc.rotate(0.22)
    cc.rectangle(-17, 0, 34, 46); cc.set_source_rgba(0.74, 0.58, 0.38, 1); cc.fill()
    cc.arc(0, 8, 3.2, 0, 2 * math.pi); cc.set_source_rgba(0.2, 0.14, 0.08, 1); cc.fill()
    cc.set_source_rgba(0.35, 0.25, 0.14, 0.9); cc.set_line_width(2.2)
    cc.move_to(-7, 28); cc.line_to(-2, 35); cc.line_to(9, 21); cc.stroke()
    cc.restore()
    cc.set_source_rgba(0.74, 0.58, 0.38, 1); cc.set_line_width(2)
    cc.move_to(nx1, ny); cc.line_to(nx1 + 5, ny + 20); cc.stroke()
    surf.flush()
    tg = np.frombuffer(surf.get_data(), np.uint8).reshape(H, W, 4).astype(np.float32) / 255
    ta = tg[..., 3]; trgb = tg[..., [2, 1, 0]] / np.maximum(ta[..., None], 1e-6)
    out_a = ta + layer[..., 3] * (1 - ta)
    layer[..., :3] = np.where(out_a[..., None] > 1e-6, (trgb * ta[..., None] + layer[..., :3] * layer[..., 3:4] * (1 - ta[..., None])) / np.maximum(out_a[..., None], 1e-6), 0)
    layer[..., 3] = out_a
    # 유리 뒤라 한 단계 어둡고 따뜻하게
    layer[..., :3] = np.clip(layer[..., :3] * np.array([1.0, 0.97, 0.92], np.float32), 0, 1)
    layer = refract(layer, 0)
    # 유리 안쪽 가장자리 밖은 잘라낸다
    inner = mask_of(rect(GX, GY, GW, GH))
    layer[..., 3] *= inner
    return layer


def save_webp(name, rgb, a, q=94):
    bgra = np.dstack([np.clip(rgb[..., [2, 1, 0]], 0, 1), np.clip(a, 0, 1)])
    cv2.imwrite(os.path.join(OUT, name), (bgra * 255).astype(np.uint8), [cv2.IMWRITE_WEBP_QUALITY, q])
    print(name, os.path.getsize(os.path.join(OUT, name)) // 1024, "KB")


def main():
    front = build_front()
    save_webp("archive_cabinet_front.webp", front.rgb, front.a)
    back, shelf_top = build_back()
    save_webp("archive_cabinet_back.webp", back.rgb, back.a)
    for style in ("wood", "white", "mixed"):
        for side in ("left", "right", "center"):
            layer = jar_layer(style, side, shelf_top)
            save_webp(f"archive_jar_{style}_{side}.webp", layer[..., :3], layer[..., 3])
    print("canvas", W, H, "dp", W / S, H / S)


if __name__ == "__main__":
    main()
