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

W, H = 500, 170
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
    x0, x1 = 60.0, 430.0           # 책등 왼쪽·오른쪽
    yt, yb = 78.0, 138.0           # 책등 위·아래
    dx, dy = 36.0, -28.0           # 뒤쪽(윗면·옆면)으로 물러나는 방향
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

    def rounded(x_a, y_a, x_b, y_b, r):
        c.new_path()
        c.arc(x_b - r, y_a + r, r, -math.pi / 2, 0)
        c.arc(x_b - r, y_b - r, r, 0, math.pi / 2)
        c.arc(x_a + r, y_b - r, r, math.pi / 2, math.pi)
        c.arc(x_a + r, y_a + r, r, math.pi, 1.5 * math.pi)
        c.close_path()

    # 오른쪽 끝: 쪽 단면 (위아래 표지 판 + 가운데 종이)
    board = 7.0
    for y0, y1, kind in ((yt, yt + board, "b"), (yt + board, yb - board, "p"), (yb - board, yb, "b")):
        poly(c, [(x1, y0), (x1 + dx, y0 + dy), (x1 + dx, y1 + dy), (x1, y1)])
        if kind == "b":
            c.set_source_rgb(0.50, 0.38, 0.31)
        else:
            g = cairo.LinearGradient(x1, 0, x1 + dx, 0)
            g.add_color_stop_rgb(0, 0.88, 0.84, 0.76)
            g.add_color_stop_rgb(1, 0.95, 0.92, 0.85)
            c.set_source(g)
        c.fill()
    c.set_line_width(0.6)
    c.set_source_rgba(0.6, 0.54, 0.45, 0.35)
    for i in range(4):
        y = yt + board + 5 + i * (yb - yt - 2 * board - 10) / 3
        c.move_to(x1, y); c.line_to(x1 + dx, y + dy); c.stroke()

    # 윗면 (표지 위판)
    poly(c, [(x0, yt), (x1, yt), (x1 + dx, yt + dy), (x0 + dx, yt + dy)])
    g = cairo.LinearGradient(x0, yt, x1 + dx, yt + dy)
    g.add_color_stop_rgb(0, 0.66, 0.53, 0.45)
    g.add_color_stop_rgb(1, 0.60, 0.47, 0.40)
    c.set_source(g)
    c.fill()
    poly(m, [(x0, yt), (x1, yt), (x1 + dx, yt + dy), (x0 + dx, yt + dy)])
    m.set_source_rgba(1, 1, 1, 1)
    m.fill()

    # 책등 (앞면): 둥근 모서리의 매트한 면, 위쪽이 살짝 밝다
    rounded(x0, yt, x1, yb, 6)
    g = cairo.LinearGradient(0, yt, 0, yb)
    g.add_color_stop_rgb(0, 0.62, 0.48, 0.41)
    g.add_color_stop_rgb(1, 0.54, 0.41, 0.34)
    c.set_source(g)
    c.fill()
    rounded(x0, yt, x1, yb, 6)
    m.set_source_rgba(1, 1, 1, 1)
    m.fill()
    c.set_line_width(1.0)
    c.set_source_rgba(1, 0.95, 0.88, 0.22)
    c.move_to(x0 + 6, yt + 1); c.line_to(x1 - 6, yt + 1); c.stroke()

    # 왼쪽의 작은 "2026" (옅은 금빛 글자)와 오른쪽의 잎 장식
    c.select_font_face("DejaVu Serif", cairo.FONT_SLANT_NORMAL, cairo.FONT_WEIGHT_BOLD)
    c.set_font_size(19)
    ty = (yt + yb) / 2 + 7
    c.move_to(x0 + 22, ty)
    c.set_source_rgb(0.93, 0.85, 0.72)
    c.show_text("2026")
    c.set_line_width(1.8)
    c.set_line_cap(cairo.LINE_CAP_ROUND)
    c.set_line_join(cairo.LINE_JOIN_ROUND)
    c.set_source_rgb(0.93, 0.85, 0.72)
    ax0, ax1, ay = x1 - 78, x1 - 30, (yt + yb) / 2
    c.move_to(ax0, ay); c.line_to(ax1, ay)
    c.move_to(ax1 - 8, ay - 7); c.line_to(ax1, ay); c.line_to(ax1 - 8, ay + 7)
    c.move_to(ax1 - 22, ay - 7); c.line_to(ax1 - 14, ay)
    c.move_to(ax1 - 22, ay + 7); c.line_to(ax1 - 14, ay)
    c.stroke()

    # 책갈피 끈: 쪽 단면의 아래 모서리(비스듬한 선)에서 나와 곧게 늘어진다. 윗끝이 그 선을 따라가 잘려 보이지 않는다.
    rx, rw, t0 = x1 + 12, 11.0, 12.0
    top_l = yb + dy * (rx - x1) / dx
    top_r = yb + dy * (rx + rw - x1) / dx
    end_y = yb + 30
    c.new_path()
    c.move_to(rx, top_l - 3); c.line_to(rx + rw, top_r - 3)
    c.line_to(rx + rw, end_y); c.line_to(rx + rw / 2, end_y - 8); c.line_to(rx, end_y)
    c.close_path()
    g = cairo.LinearGradient(rx, 0, rx + rw, 0)
    g.add_color_stop_rgb(0, 0.84, 0.75, 0.58)
    g.add_color_stop_rgb(1, 0.92, 0.85, 0.70)
    c.set_source(g)
    c.fill()
    c.set_line_width(0.7)
    c.set_source_rgba(0.45, 0.33, 0.20, 0.3)
    c.move_to(rx, top_l - 3); c.line_to(rx, end_y); c.stroke()

    img = to_np(surf)
    mask = to_np(mask_s)[..., 3:4] / 255.0
    fine = cv2.GaussianBlur(RNG.normal(0, 1, (H, W)).astype(np.float32), (0, 0), 0.8)
    blot = cv2.GaussianBlur(RNG.normal(0, 1, (H, W)).astype(np.float32), (0, 0), 14)
    tex = (1 + 0.03 * fine + 0.45 * blot / max(blot.std(), 1e-6) * 0.025)[..., None]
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
