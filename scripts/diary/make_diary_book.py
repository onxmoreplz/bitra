#!/usr/bin/env python3
"""메인 화면 선반 위에 놓는 가죽 다이어리 그림 `diary_book.webp` 를 만든다 (2026-12-12).

눕혀 놓은 책을 책등이 보이게 그린다: 앞면이 가죽 책등(마디 세 줄, 금박 띠와 "2026"), 위쪽에 표지 윗면, 오른쪽 끝에 쪽 단면.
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

W, H = 640, 170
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
    """눕혀 놓은 책의 책등: 앞면이 책등(가죽, 금박 띠), 위쪽에 표지 윗면이 얇게, 오른쪽 끝에 쪽 단면."""
    x0, x1 = 60.0, 540.0           # 책등 왼쪽·오른쪽
    yt, yb = 78.0, 138.0           # 책등 위·아래
    dx, dy = 44.0, -34.0           # 뒤쪽(윗면·옆면)으로 물러나는 방향
    surf, c = new_surface()
    mask_s, m = new_surface()

    # 그림자
    sh_s, sh = new_surface()
    poly(sh, [(x0 - 6, yb + 2), (x1 + 6, yb + 2), (x1 + dx + 6, yb + dy + 6), (x0 + dx, yb + dy + 6)])
    sh.set_source_rgba(0.12, 0.07, 0.03, 1)
    sh.fill()
    shadow = cv2.GaussianBlur(to_np(sh_s)[..., 3], (0, 0), 7) * 0.5
    tight_s, tight = new_surface()
    poly(tight, [(x0 - 3, yb + 1), (x1 + 3, yb + 1), (x1 + 3, yb + 5), (x0 - 3, yb + 5)])
    tight.set_source_rgba(0.1, 0.06, 0.03, 1)
    tight.fill()
    shadow = np.maximum(shadow, cv2.GaussianBlur(to_np(tight_s)[..., 3], (0, 0), 2.5) * 0.6)

    # 오른쪽 끝: 쪽 단면 (위아래 표지 판 + 가운데 종이)
    board = 8.0
    for y0, y1, kind in ((yt, yt + board, "b"), (yt + board, yb - board, "p"), (yb - board, yb, "b")):
        q = [(x1, y0), (x1 + dx, y0 + dy), (x1 + dx, y1 + dy), (x1, y1)]
        poly(c, q)
        if kind == "b":
            c.set_source_rgb(0.27, 0.17, 0.10)
        else:
            g = cairo.LinearGradient(x1, 0, x1 + dx, 0)
            g.add_color_stop_rgb(0, 0.84, 0.79, 0.68)
            g.add_color_stop_rgb(1, 0.93, 0.89, 0.80)
            c.set_source(g)
        c.fill()
    c.set_line_width(0.7)
    c.set_source_rgba(0.5, 0.43, 0.33, 0.45)
    for i in range(6):
        y = yt + board + 4 + i * (yb - yt - 2 * board - 8) / 5
        c.move_to(x1, y); c.line_to(x1 + dx, y + dy); c.stroke()

    # 윗면 (표지 위판): 얇은 평행사변형
    top = [(x0, yt), (x1, yt), (x1 + dx, yt + dy), (x0 + dx, yt + dy)]
    poly(c, top)
    g = cairo.LinearGradient(x0, yt, x0 + dx, yt + dy)
    g.add_color_stop_rgb(0, 0.50, 0.33, 0.22)
    g.add_color_stop_rgb(1, 0.40, 0.25, 0.16)
    c.set_source(g)
    c.fill()
    poly(m, top)
    m.set_source_rgba(1, 1, 1, 1)
    m.fill()

    # 책등 (앞면)
    front = [(x0, yt), (x1, yt), (x1, yb), (x0, yb)]
    poly(c, front)
    g = cairo.LinearGradient(0, yt, 0, yb)
    g.add_color_stop_rgb(0, 0.50, 0.33, 0.22)
    g.add_color_stop_rgb(0.5, 0.42, 0.27, 0.17)
    g.add_color_stop_rgb(1, 0.30, 0.19, 0.12)
    c.set_source(g)
    c.fill()
    poly(m, front)
    m.set_source_rgba(1, 1, 1, 1)
    m.fill()
    # 책등의 볼록한 마디(띠) 세 줄: 빛 받는 위쪽 선과 그늘 아래쪽 선
    for bx in (150.0, 300.0, 450.0):
        c.set_line_width(2.4); c.set_source_rgba(0.12, 0.07, 0.04, 0.55)
        c.move_to(bx, yt + 1); c.line_to(bx, yb - 1); c.stroke()
        c.set_line_width(1.2); c.set_source_rgba(1, 0.86, 0.68, 0.22)
        c.move_to(bx + 2, yt + 1); c.line_to(bx + 2, yb - 1); c.stroke()
    # 금박 띠(위·아래)와 "2026" 글자
    c.set_line_width(2.0)
    for y in (yt + 9, yb - 9):
        for color, o in (((0.08, 0.04, 0.02, 0.5), 1.2), ((0.88, 0.70, 0.40, 1.0), 0.0)):
            c.set_source_rgba(*color)
            c.move_to(x0 + 8, y + o); c.line_to(x1 - 8, y + o); c.stroke()
    c.select_font_face("DejaVu Serif", cairo.FONT_SLANT_NORMAL, cairo.FONT_WEIGHT_BOLD)
    c.set_font_size(30)
    x_bearing, _, t_width, t_height = c.text_extents("2026")[:4]
    tx, ty = (x0 + x1) / 2 - t_width / 2 - x_bearing, (yt + yb) / 2 + t_height / 2
    c.move_to(tx + 1.2, ty + 1.5)
    c.set_source_rgba(0.08, 0.04, 0.02, 0.55)
    c.show_text("2026")
    gg = cairo.LinearGradient(0, ty - 30, 0, ty)
    gg.add_color_stop_rgba(0, 0.98, 0.86, 0.55, 1)
    gg.add_color_stop_rgba(1, 0.74, 0.55, 0.26, 1)
    c.move_to(tx, ty)
    c.set_source(gg)
    c.show_text("2026")
    # 윤곽선과 윗면 모서리 빛
    c.set_line_width(1.4)
    c.set_source_rgba(0.12, 0.07, 0.04, 0.6)
    poly(c, front); c.stroke()
    c.set_line_width(1.1)
    c.set_source_rgba(1, 0.88, 0.7, 0.30)
    c.move_to(x0 + 2, yt + 1.5); c.line_to(x1 - 2, yt + 1.5); c.stroke()

    img = to_np(surf)
    mask = to_np(mask_s)[..., 3:4] / 255.0
    fine = cv2.GaussianBlur(RNG.normal(0, 1, (H, W)).astype(np.float32), (0, 0), 0.8)
    blot = cv2.GaussianBlur(RNG.normal(0, 1, (H, W)).astype(np.float32), (0, 0), 14)
    tex = (1 + 0.075 * fine + 0.45 * blot / max(blot.std(), 1e-6) * 0.06)[..., None]
    rgb = img[..., :3] * np.where(mask > 0.5, tex, 1.0)
    alpha = img[..., 3:4] / 255.0
    shd = np.clip(shadow, 0, 255)[..., None] / 255.0
    sh_rgb = np.array([20, 30, 40], np.float32)
    out_rgb = rgb + sh_rgb * shd * (1 - alpha)
    out_a = np.clip(alpha + shd * (1 - alpha), 0, 1)
    out = np.concatenate([out_rgb, out_a * 255.0], axis=2)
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
