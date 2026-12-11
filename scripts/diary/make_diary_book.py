#!/usr/bin/env python3
"""메인 화면 선반 위에 놓는 가죽 다이어리 그림 `diary_book.webp` 를 만든다 (2026-12-12).

비스듬히 내려다본 모양: 갈색 가죽 표지(왼쪽이 책등), 오른쪽과 앞쪽에 쪽 가장자리, 아래로 늘어진 금빛 책갈피 끈,
표지 왼쪽 아래의 금박 "2026". 그림자까지 한 장에 담는다 (아래 가운데가 선반에 닿는 자리).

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

W, H = 640, 300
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
    # 1) 그림자 (선반에 닿는 부분이 진하고 멀어질수록 옅다)
    sh_s, sh = new_surface()
    base = [p(0.0, 1.0), p(1.0, 1.0), p(1.0, 1.0), p(0.0, 1.0)]
    hull = [shifted(p(0, 0), THICK), shifted(p(1, 0), THICK), shifted(p(1, 1), THICK), shifted(p(0, 1), THICK)]
    poly(sh, [(x - 8, y + 6) for x, y in hull])
    sh.set_source_rgba(0.16, 0.10, 0.05, 1)
    sh.fill()
    shadow = to_np(sh_s)[..., 3]
    shadow = cv2.GaussianBlur(shadow, (0, 0), 11) * 0.42
    tight_s, tight = new_surface()
    poly(tight, [(x - 2, y + 2.5) for x, y in hull])
    tight.set_source_rgba(0.12, 0.07, 0.03, 1)
    tight.fill()
    shadow = np.maximum(shadow, cv2.GaussianBlur(to_np(tight_s)[..., 3], (0, 0), 3) * 0.55)

    surf, c = new_surface()
    mask_s, m = new_surface()  # 가죽인 곳 (결 무늬를 얹는다)

    # 2) 옆면: 오른쪽(바깥 가장자리)과 앞쪽
    def side(u0, v0, u1, v1, top_dark):
        a, b = p(u0, v0), p(u1, v1)
        # 위 판, 쪽, 아래 판
        layers = [
            (0.0, BOARD, "board"),
            (BOARD, THICK - BOARD, "pages"),
            (THICK - BOARD, THICK, "board"),
        ]
        for y0, y1, kind in layers:
            poly(c, [shifted(a, y0), shifted(b, y0), shifted(b, y1), shifted(a, y1)])
            if kind == "board":
                c.set_source_rgb(*(0.30, 0.19, 0.12) if top_dark else (0.36, 0.23, 0.15))
                c.fill_preserve()
                poly(m, [shifted(a, y0), shifted(b, y0), shifted(b, y1), shifted(a, y1)])
                m.set_source_rgba(1, 1, 1, 1)
                m.fill()
                c.new_path()
            else:
                g = cairo.LinearGradient(a[0], 0, b[0], 0)
                g.add_color_stop_rgb(0, 0.93, 0.89, 0.80)
                g.add_color_stop_rgb(1, 0.83, 0.78, 0.67)
                c.set_source(g)
                c.fill()
        # 쪽 가는 줄
        c.set_line_width(0.7)
        c.set_source_rgba(0.55, 0.48, 0.38, 0.45)
        n = 9
        for i in range(n):
            y = BOARD + 3 + i * (THICK - 2 * BOARD - 6) / (n - 1)
            c.move_to(*shifted(a, y))
            c.line_to(*shifted(b, y))
            c.stroke()

    side(0.0, 1.0, 1.0, 1.0, top_dark=False)   # 앞쪽 (아래 가장자리)
    side(1.0, 0.0, 1.0, 1.0, top_dark=True)    # 오른쪽 가장자리

    # 3) 책갈피 끈: 앞쪽 쪽 사이에서 늘어져 선반으로 내려온다
    rx, ry = p(0.80, 1.0)
    ry += BOARD + 10
    rib = [(rx - 9, ry), (rx + 9, ry), (rx + 11, ry + 62), (rx + 1, ry + 52), (rx - 11, ry + 66)]
    poly(c, rib)
    g = cairo.LinearGradient(rx - 10, 0, rx + 12, 0)
    g.add_color_stop_rgb(0, 0.70, 0.55, 0.30)
    g.add_color_stop_rgb(0.5, 0.86, 0.72, 0.44)
    g.add_color_stop_rgb(1, 0.66, 0.51, 0.27)
    c.set_source(g)
    c.fill()

    # 4) 표지 윗면 (책등 쪽이 조금 낮게 접히는 홈이 있다)
    top = [p(0, 0), p(1, 0), p(1, 1), p(0, 1)]
    poly(c, top)
    g = cairo.LinearGradient(*p(0.1, 0.0), *p(0.9, 1.0))
    g.add_color_stop_rgb(0, 0.52, 0.35, 0.24)
    g.add_color_stop_rgb(0.55, 0.44, 0.28, 0.18)
    g.add_color_stop_rgb(1, 0.34, 0.21, 0.13)
    c.set_source(g)
    c.fill()
    poly(m, top)
    m.set_source_rgba(1, 1, 1, 1)
    m.fill()
    # 책등 홈
    c.set_line_width(2.2)
    c.set_source_rgba(0.14, 0.08, 0.04, 0.55)
    c.move_to(*p(0.075, 0.0)); c.line_to(*p(0.075, 1.0)); c.stroke()
    c.set_line_width(1.2)
    c.set_source_rgba(1, 0.86, 0.68, 0.22)
    c.move_to(*p(0.088, 0.0)); c.line_to(*p(0.088, 1.0)); c.stroke()
    # 표지 가장자리 둘레의 어두운 선과 윗면 모서리 빛
    c.set_line_width(1.6)
    c.set_source_rgba(0.12, 0.07, 0.04, 0.6)
    poly(c, top)
    c.stroke()
    c.set_line_width(1.1)
    c.set_source_rgba(1, 0.88, 0.7, 0.30)
    c.move_to(*p(0.01, 0.015)); c.line_to(*p(0.99, 0.015)); c.stroke()

    # 5) 금박: "2026" (왼쪽 아래)과 작은 화살 장식
    def gold_text(txt, u, v, size, alpha=1.0):
        c.save()
        c.translate(*p(u, v))
        c.transform(cairo.Matrix(U[0] / W, U[1] / W, V[0] / H, V[1] / H, 0, 0))
        c.select_font_face("DejaVu Serif", cairo.FONT_SLANT_NORMAL, cairo.FONT_WEIGHT_BOLD)
        c.set_font_size(size)
        c.move_to(1.2, 1.6)
        c.set_source_rgba(0.08, 0.04, 0.02, 0.55 * alpha)
        c.show_text(txt)
        gg = cairo.LinearGradient(0, -size, 0, 0)
        gg.add_color_stop_rgba(0, 0.98, 0.86, 0.55, alpha)
        gg.add_color_stop_rgba(1, 0.74, 0.55, 0.26, alpha)
        c.move_to(0, 0)
        c.set_source(gg)
        c.show_text(txt)
        c.restore()

    gold_text("2026", 0.16, 0.86, 44)

    # 화살 두 개 (→→) 장식, 금박
    c.set_line_width(2.0)
    c.set_line_cap(cairo.LINE_CAP_ROUND)
    c.set_line_join(cairo.LINE_JOIN_ROUND)
    for k, (u0, u1) in enumerate([(0.52, 0.595), (0.60, 0.665)]):
        for color, dy in (((0.08, 0.04, 0.02, 0.5), 1.4), ((0.88, 0.70, 0.40, 1.0), 0.0)):
            c.set_source_rgba(*color)
            a, b = p(u0, 0.865), p(u1, 0.865)
            c.move_to(a[0], a[1] + dy); c.line_to(b[0], b[1] + dy)
            hx, hy = b
            c.move_to(hx - 7, hy - 5 + dy); c.line_to(hx, hy + dy); c.line_to(hx - 7, hy + 5 + dy)
            c.stroke()

    # 6) 가죽 결: 잔 알갱이 + 큰 얼룩
    img = to_np(surf)
    mask = to_np(mask_s)[..., 3:4] / 255.0
    fine = cv2.GaussianBlur(RNG.normal(0, 1, (H, W)).astype(np.float32), (0, 0), 0.8)
    blot = cv2.GaussianBlur(RNG.normal(0, 1, (H, W)).astype(np.float32), (0, 0), 14)
    tex = (1 + 0.075 * fine + 0.45 * blot / max(blot.std(), 1e-6) * 0.06)[..., None]
    rgb = img[..., :3] * np.where(mask > 0.5, tex, 1.0)
    # 7) 빛: 왼쪽 위에서 오른쪽 아래로
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    light = 1.06 - 0.0003 * (xx - 60) - 0.0010 * (yy - 40)
    rgb = rgb * np.clip(light, 0.86, 1.1)[..., None]
    # 8) 그림자 합성
    alpha = img[..., 3:4] / 255.0
    sh = np.clip(shadow, 0, 255)[..., None] / 255.0
    sh_rgb = np.array([20, 30, 40], np.float32)  # BGR
    out_rgb = rgb + sh_rgb * sh * (1 - alpha)
    out_a = np.clip(alpha + sh * (1 - alpha), 0, 1)
    out = np.concatenate([out_rgb, out_a * 255.0], axis=2)
    # 미리 곱한 값 → 곱하지 않은 값
    a = np.maximum(out[..., 3:4] / 255.0, 1e-4)
    straight = np.concatenate([np.clip(out[..., :3] / a, 0, 255), out[..., 3:4]], axis=2)
    return straight.astype(np.uint8)  # BGRA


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
