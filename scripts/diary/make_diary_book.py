#!/usr/bin/env python3
"""메인 화면 선반 위에 놓는 다이어리 그림 `diary_book.webp` 를 만든다 (2026-12-12, 2026-12-16 시안: 가죽 → 리넨 천 표지).

눕혀 놓은 책을 책등이 보이게 그린다: 앞면이 베이지 리넨 천 책등(눌러 찍은 "2026"), 위쪽에 표지 윗면과 그 위에 놓인 마른 들꽃 한 줄기,
오른쪽 끝에 쪽 단면과 가죽 끈.
그림자까지 한 장에 담는다 (책등 아래 가장자리가 선반에 닿는 자리).

사용: python3 scripts/diary/make_diary_book.py [미리보기.png]   (저장소 루트에서. cairocffi, numpy, opencv-python 필요)
"""
import math
import os
import sys

import cairocffi as cairo
import cv2
import numpy as np

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
OUT = os.path.join(ROOT, "feature/habit-list/src/main/res/drawable-nodpi/diary_book.webp")

W, H = 490, 190
TL = np.array([96.0, 60.0])
U = np.array([408.0, -16.0])   # 표지 가로 (책등 → 바깥쪽)
V = np.array([30.0, 140.0])    # 표지 세로 (뒤 → 앞)
THICK = 40.0                   # 책 두께
BOARD = 8.0                    # 표지 판의 두께
RNG = np.random.default_rng(7)


def p(u, v):
    q = TL + U * u + V * v
    return float(q[0]), float(q[1])


def poly(ctx, pts):
    ctx.move_to(*pts[0])
    for pt in pts[1:]:
        ctx.line_to(*pt)
    ctx.close_path()


def shifted(pt, dy):
    return pt[0], pt[1] + dy


def new_surface():
    s = cairo.ImageSurface(cairo.FORMAT_ARGB32, W, H)
    return s, cairo.Context(s)


def to_np(surface):
    surface.flush()
    buf = np.frombuffer(surface.get_data(), np.uint8).reshape(H, W, 4).astype(np.float32)
    return buf  # BGRA 미리 곱한 값


def draw():
    """눕혀 놓은 책 (2026-12-12 시안): 둥근 책등, 위로 물러나는 표지, 오른쪽 끝의 종이 단면, 종이 사이에서 나온 가름끈."""
    x0, x1 = 24.0, 430.0      # 책등 왼쪽·오른쪽
    yt, yb = 84.0, 150.0      # 책등 위·아래
    dx, dy = 34.0, -30.0      # 뒤쪽으로 물러나는 방향 (선반 윗면 깊이 안에 들어가게)
    lip = 6.0                 # 표지가 종이보다 튀어나온 두께
    surf, c = new_surface()

    def at(x, y_front):
        """앞 가장자리 (x1, y_front) 에서 뒤로 물러나는 선 위의 점 (x 는 x1~x1+dx)."""
        return x, y_front + dy * (x - x1) / dx

    # 그림자: 책 아래 넓고 옅게, 닿는 선은 진하게
    sh_s, sh = new_surface()
    poly(sh, [(x0 + 10, yb - 4), (x1 + 6, yb - 4), (x1 + dx + 4, yb + dy + 2), (x0 + dx + 10, yb + dy + 2)])
    sh.set_source_rgba(0, 0, 0, 1)
    sh.fill()
    shadow = cv2.GaussianBlur(to_np(sh_s)[..., 3], (0, 0), 7) * 0.32
    tight_s, tight = new_surface()
    tight.rectangle(x0 + 14, yb - 1, x1 - x0 - 10, 4)
    tight.set_source_rgba(0, 0, 0, 1)
    tight.fill()
    shadow = np.maximum(shadow, cv2.GaussianBlur(to_np(tight_s)[..., 3], (0, 0), 2) * 0.45)

    # 오른쪽 끝(마구리): 종이 단면 한 장을 먼저 깔고 위·아래 표지 판 두께를 그 위에 얹는다.
    # 모든 면이 책등 오른쪽 변(x1)과 같은 선을 나눠 쓰므로 면 사이에 틈이 생기지 않는다 (2026-12-15 마감).
    def end_face(ya, yb_):
        return [at(x1, ya), at(x1 + dx, ya), at(x1 + dx, yb_), at(x1, yb_)]

    poly(c, end_face(yt, yb))
    g = cairo.LinearGradient(x1, 0, x1 + dx, 0)
    g.add_color_stop_rgb(0, 0.87, 0.83, 0.74)
    g.add_color_stop_rgb(1, 0.96, 0.93, 0.86)
    c.set_source(g)
    c.fill()
    c.set_line_width(0.5)
    c.set_source_rgba(0.60, 0.53, 0.43, 0.28)
    for i in range(1, 12):
        yf = yt + lip + i * (yb - yt - 2 * lip) / 12
        c.move_to(*at(x1, yf)); c.line_to(*at(x1 + dx, yf)); c.stroke()
    # 윗 표지 판이 종이에 드리우는 그늘
    for i in range(9):
        c.set_line_width(1.0)
        c.set_source_rgba(0.25, 0.17, 0.10, 0.22 * (1 - i / 9))
        yf = yt + lip + 0.5 + i
        c.move_to(*at(x1, yf)); c.line_to(*at(x1 + dx, yf)); c.stroke()
    for ya, yb_ in ((yt, yt + lip), (yb - lip, yb)):
        poly(c, end_face(ya, yb_))
        c.set_source_rgb(0.78, 0.72, 0.62)
        c.fill()
    # 표지 판과 종이가 만나는 선
    c.set_line_width(0.7)
    c.set_source_rgba(0.20, 0.12, 0.08, 0.40)
    for yf in (yt + lip, yb - lip):
        c.move_to(*at(x1, yf)); c.line_to(*at(x1 + dx, yf)); c.stroke()
    # 바깥 가장자리: 가는 어두운 선으로 끝을 또렷하게 (종이 쪽은 옅게)
    c.set_line_width(0.8)
    c.set_source_rgba(0.20, 0.12, 0.08, 0.35)
    c.move_to(*at(x1 + dx, yt)); c.line_to(*at(x1 + dx, yb)); c.stroke()

    # 표지 윗면: 책등 윗변과 마구리 윗변을 그대로 따라가는 평행사변형 (뒤쪽 왼쪽 모서리만 둥글다)
    rr = 7.0
    fl, fr = (x0 + 9, yt + 2), (x1, yt)
    br, bl = (x1 + dx, yt + dy), (x0 + 9 + dx, yt + dy + 2)
    ux, uy = -dx / math.hypot(dx, dy), -dy / math.hypot(dx, dy)
    c.new_path()
    c.move_to(*fl)
    c.line_to(*fr)
    c.line_to(*br)
    c.line_to(bl[0] + rr, bl[1])
    c.curve_to(bl[0], bl[1], bl[0], bl[1], bl[0] + ux * rr, bl[1] + uy * rr)
    c.close_path()
    g = cairo.LinearGradient(0, yt + dy, 0, yt)
    g.add_color_stop_rgb(0, 0.85, 0.80, 0.71)
    g.add_color_stop_rgb(1, 0.89, 0.85, 0.77)
    c.set_source(g)
    c.fill()
    # 윗면의 바깥 가장자리에 아주 옅은 빛 (모서리가 둥글게 닳은 가죽)
    c.set_line_width(0.8)
    c.set_source_rgba(1, 0.92, 0.82, 0.16)
    c.move_to(bl[0] + rr, bl[1] + 0.5); c.line_to(br[0] - 0.5, br[1] + 0.5); c.stroke()

    # 책등 (앞면): 왼쪽 끝은 크게 둥글고 오른쪽 변은 마구리와 맞닿는 곧은 선
    rl = 22.0
    c.new_path()
    c.move_to(x0 + rl, yt)
    c.line_to(x1, yt)
    c.line_to(x1, yb)
    c.line_to(x0 + rl, yb)
    c.curve_to(x0 + 2, yb, x0, yb - 8, x0, (yt + yb) / 2)
    c.curve_to(x0, yt + 8, x0 + 2, yt, x0 + rl, yt)
    c.close_path()
    g = cairo.LinearGradient(0, yt, 0, yb)
    g.add_color_stop_rgb(0.0, 0.89, 0.85, 0.77)
    g.add_color_stop_rgb(0.3, 0.88, 0.84, 0.76)
    g.add_color_stop_rgb(0.8, 0.83, 0.78, 0.69)
    g.add_color_stop_rgb(1.0, 0.77, 0.72, 0.63)
    c.set_source(g)
    c.fill_preserve()
    g = cairo.LinearGradient(x0, 0, x0 + 40, 0)
    g.add_color_stop_rgba(0, 0, 0, 0, 0.12)
    g.add_color_stop_rgba(1, 0, 0, 0, 0)
    c.set_source(g)
    c.fill_preserve()
    # 오른쪽 끝으로 갈수록 등이 뒤로 돌아가며 살짝 어두워진다
    g = cairo.LinearGradient(x1 - 26, 0, x1, 0)
    g.add_color_stop_rgba(0, 0.10, 0.06, 0.04, 0)
    g.add_color_stop_rgba(1, 0.10, 0.06, 0.04, 0.16)
    c.set_source(g)
    c.fill()
    # 책등과 마구리가 만나는 선
    c.set_line_width(0.8)
    c.set_source_rgba(0.14, 0.09, 0.07, 0.35)
    c.move_to(x1, yt); c.line_to(x1, yb); c.stroke()

    # "2026": 천에 눌러 찍은 글자 (2026-12-16 시안 — 금박·화살표 없이 짙은 베이지 글자와 아래 가장자리의 옅은 빛)
    mid = (yt + yb) / 2

    def emblem(source, ox, oy):
        c.save()
        c.translate(ox, oy)
        c.set_source(source)
        c.select_font_face("DejaVu Serif", cairo.FONT_SLANT_NORMAL, cairo.FONT_WEIGHT_NORMAL)
        c.set_font_size(25)
        c.move_to(x0 + 34, mid + 9)
        c.text_path("2026")
        c.fill()
        c.restore()

    emblem(cairo.SolidPattern(1, 0.98, 0.93, 0.55), 0.6, 1.0)        # 눌린 홈 아래 가장자리의 빛
    emblem(cairo.SolidPattern(0.50, 0.43, 0.34, 0.85), 0, 0)

    # 책등과 윗면 사이의 접힌 선
    c.set_line_width(0.8)
    c.set_source_rgba(0.14, 0.09, 0.07, 0.12)
    c.move_to(x0 + rl, yt + 0.6); c.line_to(x1, yt + 0.6); c.stroke()

    # 가름끈: 종이 사이의 틈에서 나와 종이 단면 위로 내려오고, 아래 표지 판을 넘어 선반 위로 늘어진다 (2026-12-15)
    w = 8.0
    sx = x1 + 13
    slit = yb - lip - 17
    sy = at(sx, slit)[1]
    ex, ey = x1 + 23, yb + 26
    # 틈: 종이 사이의 가는 어두운 선과 그 아래의 옅은 그늘
    c.set_line_width(1.0)
    c.set_source_rgba(0.22, 0.15, 0.08, 0.55)
    c.move_to(*at(sx - 3, slit)); c.line_to(*at(sx + w + 3, slit)); c.stroke()
    c.new_path()
    c.move_to(sx, sy)
    c.line_to(sx + w, at(sx + w, slit)[1])
    c.curve_to(sx + w + 1, sy + 26, ex + w - 2, ey - 22, ex + w, ey)
    c.line_to(ex + w / 2, ey - 6)
    c.line_to(ex, ey)
    c.curve_to(ex - 3, ey - 22, sx - 1, sy + 26, sx, sy)
    c.close_path()
    g = cairo.LinearGradient(ex, 0, ex + w, 0)
    g.add_color_stop_rgb(0, 0.55, 0.39, 0.26)
    g.add_color_stop_rgb(0.5, 0.68, 0.51, 0.35)
    g.add_color_stop_rgb(1, 0.56, 0.40, 0.27)
    c.set_source(g)
    c.fill_preserve()
    # 가름끈 직물: 가는 사선 짜임과 가장자리의 그늘
    c.save()
    c.clip_preserve()
    c.set_line_width(0.6)
    c.set_source_rgba(0.45, 0.34, 0.20, 0.16)
    for k in range(-4, 16):
        yy = sy + k * 3.2
        c.move_to(sx - 6, yy); c.line_to(ex + w + 6, yy + 5); c.stroke()
    edge = cairo.LinearGradient(ex, 0, ex + w, 0)
    edge.add_color_stop_rgba(0, 0.25, 0.17, 0.08, 0.35)
    edge.add_color_stop_rgba(0.25, 0.25, 0.17, 0.08, 0)
    edge.add_color_stop_rgba(0.75, 0.25, 0.17, 0.08, 0)
    edge.add_color_stop_rgba(1, 0.25, 0.17, 0.08, 0.35)
    c.set_source(edge)
    c.paint()
    c.restore()

    # 표지 위에 놓인 마른 들꽃 한 줄기 (2026-12-16 시안): 가는 줄기, 작은 크림색 꽃송이, 회녹색 잎 몇 장. 아래에 옅은 그림자
    def sprig(ctx, shade):
        ctx.set_line_cap(cairo.LINE_CAP_ROUND)
        stems = [
            ((x0 + 330, yt - 5), (x0 + 270, yt - 14), (x0 + 215, yt - 18), (x0 + 180, yt - 28)),
            ((x0 + 262, yt - 13), (x0 + 240, yt - 22), (x0 + 222, yt - 34), (x0 + 205, yt - 40)),
            ((x0 + 240, yt - 16), (x0 + 228, yt - 20), (x0 + 200, yt - 18), (x0 + 186, yt - 14)),
        ]
        for i, (p0, p1, p2, p3) in enumerate(stems):
            ctx.set_line_width(1.8 if i == 0 else 1.3)
            ctx.set_source_rgba(0.52 * shade, 0.45 * shade, 0.30 * shade, 1)
            ctx.move_to(*p0); ctx.curve_to(*p1, *p2, *p3); ctx.stroke()
        for lx, ly, ang in ((x0 + 290, yt - 12, -0.5), (x0 + 252, yt - 16, 0.6), (x0 + 232, yt - 25, -0.9)):
            ctx.save(); ctx.translate(lx, ly); ctx.rotate(ang); ctx.scale(7.5, 2.2)
            ctx.arc(0, 0, 1, 0, 2 * math.pi); ctx.restore()
            ctx.set_source_rgba(0.60 * shade, 0.62 * shade, 0.50 * shade, 1); ctx.fill()
        for fx, fy, r in ((x0 + 180, yt - 28, 5.6), (x0 + 205, yt - 40, 6.0), (x0 + 186, yt - 14, 5.0),
                          (x0 + 194, yt - 33, 4.4), (x0 + 213, yt - 46, 4.2), (x0 + 172, yt - 20, 3.8)):
            for k in range(6):
                a_ = k * math.pi / 3
                ctx.save(); ctx.translate(fx + math.cos(a_) * r * 0.55, fy + math.sin(a_) * r * 0.45)
                ctx.rotate(a_); ctx.scale(r * 0.55, r * 0.35); ctx.arc(0, 0, 1, 0, 2 * math.pi); ctx.restore()
                ctx.set_source_rgba(0.95 * shade, 0.90 * shade, 0.78 * shade, 1); ctx.fill()
            ctx.arc(fx, fy, r * 0.32, 0, 2 * math.pi)
            ctx.set_source_rgba(0.80 * shade, 0.64 * shade, 0.34 * shade, 1); ctx.fill()

    fl_s, fl = new_surface()
    fl.translate(2.5, 3.5)
    sprig(fl, 0)
    # 꽃 그림자는 책 윗면에 얹힌 것이라 책 위에 직접 그린다
    fl_np = cv2.GaussianBlur(to_np(fl_s)[..., 3], (0, 0), 1.6) * 0.30 / 255.0
    sprig_surf, sc = new_surface()
    sprig(sc, 1)
    sprig_np = to_np(sprig_surf)

    img = to_np(surf)
    # 면 사이에 이음매가 보이지 않게 색만 아주 살짝 번지게 한다 (알파는 그대로 — 가장자리는 선명하게)
    soft = cv2.GaussianBlur(img[..., :3], (0, 0), 0.9)
    solid = (img[..., 3:4] > 250).astype(np.float32)
    img[..., :3] = img[..., :3] * (1 - 0.6 * solid) + soft * (0.6 * solid)
    # 리넨 결 (2026-12-16): 가로·세로 실이 엇갈린 성긴 평직. 책등·윗면(천)에만 얹고 종이 단면과 가죽 끈은 그대로 둔다
    ys_, xs_ = np.mgrid[0:H, 0:W].astype(np.float32)
    top_line = yt + dy * (xs_ - x1) / dx
    bottom_line = yb + dy * (xs_ - x1) / dx
    end = (xs_ >= x1 - 0.5) & (ys_ >= top_line + lip) & (ys_ <= bottom_line - lip)
    red = img[..., 2]
    cloth = ((img[..., 3] > 250) & ~end & (red > 150)).astype(np.float32)
    cloth = cv2.GaussianBlur(cloth, (0, 0), 0.7)
    warp_ = cv2.GaussianBlur(RNG.normal(0, 1, (1, W)).astype(np.float32), (0, 0), 0.6)
    weft = cv2.GaussianBlur(RNG.normal(0, 1, (H, 1)).astype(np.float32), (0, 0), 0.6)
    threads = 0.5 * np.sin(xs_ * 2.2) * np.sin(ys_ * 2.2) + 0.6 * warp_ + 0.6 * weft
    slub = cv2.GaussianBlur(RNG.normal(0, 1, (H, W)).astype(np.float32), (0, 0), 1.4)
    weave = 1 + 0.035 * threads + 0.02 * slub
    for ch in range(3):
        base = img[..., ch]
        img[..., ch] = base * (1 - cloth) + base * weave * cloth
    fine = cv2.GaussianBlur(RNG.normal(0, 1, (H, W)).astype(np.float32), (0, 0), 0.8)
    img[..., :3] = img[..., :3] * (1 + 0.012 * fine)[..., None]
    rgb = img[..., :3]
    alpha = img[..., 3:4] / 255.0
    shd = np.clip(shadow, 0, 255)[..., None] / 255.0
    sh_rgb = np.array([24, 34, 44], np.float32)
    out_rgb = rgb + sh_rgb * shd * (1 - alpha)
    out_a = np.clip(alpha + shd * (1 - alpha), 0, 1)
    out = np.concatenate([out_rgb, out_a * 255.0], axis=2)
    # 책 위의 꽃 그림자와 꽃 (미리 곱한 값끼리 겹친다)
    fa = fl_np[..., None]
    out[..., :3] = out[..., :3] * (1 - fa)
    out[..., 3:4] = out[..., 3:4] + fa * 255.0 * (1 - out[..., 3:4] / 255.0)
    sa = sprig_np[..., 3:4] / 255.0
    out[..., :3] = sprig_np[..., :3] + out[..., :3] * (1 - sa)
    out[..., 3:4] = sprig_np[..., 3:4] + out[..., 3:4] * (1 - sa)
    a = np.maximum(out[..., 3:4] / 255.0, 1e-4)
    straight = np.concatenate([np.clip(out[..., :3] / a, 0, 255), out[..., 3:4]], axis=2)
    return straight.astype(np.uint8)


def main():
    bgra = draw()
    cv2.imwrite(OUT, bgra, [cv2.IMWRITE_WEBP_QUALITY, 92])
    if len(sys.argv) > 1:
        bg = np.full((H, W, 3), (226, 207, 170), np.uint8)
        a = bgra[..., 3:4] / 255.0
        prev = (bgra[..., :3] * a + bg * (1 - a)).astype(np.uint8)
        cv2.imwrite(sys.argv[1], prev)
    print("wrote", OUT, os.path.getsize(OUT) // 1024, "KB", (W, H))


if __name__ == "__main__":
    main()
