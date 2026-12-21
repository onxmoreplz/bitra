"""메인 화면 병에 거는 "오늘 했다" 이름표를 그린다 (2026-12-11, 크래프트지 이름표 + 삼끈 사진 느낌).

병목을 두 바퀴 감은 삼끈, 매듭, 끈에 달린 크래프트지 이름표(구멍·가장자리 두께·섬유 결·잉크로 쓴 체크)를 한 장의 투명 그림으로 만든다.
좌표 단위는 병 칸 너비 1 이고, 원점은 병목 중심이다 (코드 `JarTag.kt` 의 상수와 같아야 한다).
결과: feature/habit-list/src/main/res/drawable-nodpi/jar_tag.webp (2026-12-16 시안: 나비 매듭 + 꼬리에 꿴 이름표)
실행: python3 scripts/tag/make_jar_tag.py [미리보기.png]
"""
import math
import os
import sys

import cairo
import cv2
import numpy as np
from PIL import Image

S = 700  # 1 단위 = 700 px
X0, X1, Y0, Y1 = -0.21, 0.52, -0.08, 0.52  # 그림이 덮는 범위 (JarTag.kt 의 ASSET_*)
W, H = int(round((X1 - X0) * S)), int(round((Y1 - Y0) * S))

# 이름표 (병 칸 단위)
HOLE = (0.128, 0.115)
TAG_W, TAG_H, TAG_CUT, TAG_TILT = 0.165, 0.28, 0.24, -22.0  # 음수 = 반시계(아래쪽이 오른쪽으로), 2026-12-16 시안
HOLE_FROM_TOP, HOLE_R = 0.125, 0.012
TWINE_W = 0.0105
NECK_RX, NECK_RY = 0.130, 0.018  # 병목(시안 병의 잘록한 곳)을 감는 끈 타원

rng = np.random.default_rng(11)


def P(x, y):
    return ((x - X0) * S, (y - Y0) * S)


def to_np(surface):
    data = np.frombuffer(surface.get_data(), np.uint8).reshape(surface.get_height(), surface.get_width(), 4)
    out = data[..., [2, 1, 0, 3]].astype(np.float32) / 255.0  # premultiplied RGBA
    return out


def from_np(arr):
    bgra = np.ascontiguousarray((np.clip(arr, 0, 1)[..., [2, 1, 0, 3]] * 255).astype(np.uint8))
    return cairo.ImageSurface.create_for_data(bytearray(bgra.tobytes()), cairo.FORMAT_ARGB32, arr.shape[1], arr.shape[0])


def over(dst, src):
    return src + dst * (1 - src[..., 3:4])


def new_ctx(w=W, h=H):
    surf = cairo.ImageSurface(cairo.FORMAT_ARGB32, w, h)
    ctx = cairo.Context(surf)
    ctx.set_antialias(cairo.ANTIALIAS_BEST)
    return surf, ctx


def poly(ctx, pts):
    ctx.move_to(*pts[0])
    for p in pts[1:]:
        ctx.line_to(*p)


def resample(points, step):
    pts = np.array(points, float)
    seg = np.hypot(*np.diff(pts, axis=0).T)
    dist = np.concatenate([[0], np.cumsum(seg)])
    t = np.arange(0, dist[-1], step)
    return np.stack([np.interp(t, dist, pts[:, 0]), np.interp(t, dist, pts[:, 1])], axis=1)


def bezier(p0, p1, p2, n=80):
    return [((1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * p1[0] + t * t * p2[0],
             (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * p1[1] + t * t * p2[1]) for t in np.linspace(0, 1, n)]


def rope(ctx, pts, width, tone=1.0, alpha=1.0):
    """꼰 삼끈 한 가닥: 원통 음영(어두운 가장자리 → 밝은 가운데) + 비스듬한 꼬임 + 삐져나온 잔털."""
    wpx = width * S
    pts = resample([P(*p) for p in pts], 0.6)
    ctx.push_group()
    ctx.set_line_cap(cairo.LINE_CAP_ROUND)
    ctx.set_line_join(cairo.LINE_JOIN_ROUND)
    base = np.array([(156, 128, 92), (192, 164, 122), (216, 192, 152), (236, 218, 184)]) / 255.0 * tone  # 시안의 밝은 삼끈
    for color, share, shift in zip(base, (1.0, 0.8, 0.5, 0.22), (0.0, 0.0, -0.12, -0.2)):
        ctx.set_source_rgb(*np.clip(color, 0, 1))
        ctx.set_line_width(wpx * share)
        shifted = pts + np.array([shift, shift * 1.2]) * wpx * 0.5
        poly(ctx, shifted)
        ctx.stroke()
    tang = np.gradient(pts, axis=0)
    tang /= np.maximum(np.hypot(tang[:, 0], tang[:, 1]), 1e-6)[:, None]
    norm = np.stack([-tang[:, 1], tang[:, 0]], axis=1)
    pitch = max(2, int(wpx * 0.42))
    for i in range(0, len(pts) - 3, pitch):
        c, n_, t_ = pts[i], norm[i], tang[i]
        a = c - n_ * wpx * 0.5 - t_ * wpx * 0.34
        b = c + n_ * wpx * 0.5 + t_ * wpx * 0.34
        ctx.set_source_rgba(0.26, 0.17, 0.08, 0.62)
        ctx.set_line_width(wpx * 0.15)
        ctx.move_to(*a)
        ctx.line_to(*b)
        ctx.stroke()
        ctx.set_source_rgba(0.98, 0.9, 0.68, 0.5)
        ctx.set_line_width(wpx * 0.09)
        ctx.move_to(*(a + t_ * wpx * 0.2))
        ctx.line_to(*(b + t_ * wpx * 0.2))
        ctx.stroke()
    # 가닥 사이의 긴 섬유 결: 끈 방향으로 아주 가는 어두운·밝은 선
    for k in range(5):
        off = (k - 2) * wpx * 0.17
        ctx.set_source_rgba(0.24, 0.16, 0.08, 0.22)
        ctx.set_line_width(max(0.6, wpx * 0.03))
        poly(ctx, pts + norm * off)
        ctx.stroke()
    # 잔털
    for i in rng.integers(0, len(pts), size=int(len(pts) / max(1.0, wpx * 0.6))):
        side = rng.choice([-1, 1])
        start = pts[i] + norm[i] * side * wpx * rng.uniform(0.3, 0.5)
        ang = math.atan2(tang[i][1], tang[i][0]) + side * rng.uniform(0.5, 1.4)
        length = wpx * rng.uniform(0.25, 0.8)
        ctx.set_source_rgba(0.86, 0.7, 0.44, 0.75)
        ctx.set_line_width(max(0.7, wpx * 0.045))
        ctx.move_to(*start)
        ctx.line_to(start[0] + math.cos(ang) * length, start[1] + math.sin(ang) * length)
        ctx.stroke()
    ctx.pop_group_to_source()
    ctx.paint_with_alpha(alpha)


def shadow_layer(draw, dx, dy, blur, strength):
    surf, ctx = new_ctx()
    draw(ctx)
    a = to_np(surf)[..., 3]
    a = cv2.GaussianBlur(a, (0, 0), blur * S)
    M = np.float32([[1, 0, dx * S], [0, 1, dy * S]])
    a = cv2.warpAffine(a, M, (W, H))
    out = np.zeros((H, W, 4), np.float32)
    out[..., 0], out[..., 1], out[..., 2] = 0.12 * a * strength, 0.08 * a * strength, 0.04 * a * strength
    out[..., 3] = a * strength
    return out


def ellipse_pts(cx, cy, rx, ry, a0, a1, n=160):
    return [(cx + rx * math.cos(t), cy + ry * math.sin(t)) for t in np.linspace(a0, a1, n)]


def paper_tag():
    """이름표 한 장(세로로 똑바로 선 상태)의 RGBA 와 구멍 위치를 만든다."""
    pw, ph = int(TAG_W * S), int(TAG_H * S)
    pad = int(0.03 * S)
    lw, lh = pw + pad * 2, ph + pad * 2
    surf, ctx = new_ctx(lw, lh)
    cut = TAG_CUT * TAG_W * S
    r = 0.012 * S
    pts = [(pad + cut, pad), (pad + pw - cut, pad), (pad + pw, pad + cut), (pad + pw, pad + ph), (pad, pad + ph), (pad, pad + cut)]
    ctx.set_line_join(cairo.LINE_JOIN_ROUND)
    ctx.set_source_rgb(1, 1, 1)
    poly(ctx, pts)
    ctx.close_path()
    ctx.set_line_width(2 * r)
    ctx.stroke_preserve()
    ctx.fill()
    hole = (pad + pw / 2, pad + HOLE_FROM_TOP * ph)
    ctx.set_operator(cairo.OPERATOR_CLEAR)
    ctx.arc(*hole, HOLE_R * S, 0, 2 * math.pi)
    ctx.fill()
    mask = to_np(surf)[..., 3]
    # 가장자리에서의 거리(픽셀): 가장자리 두께와 종이 단면 표현에 쓴다
    dist = cv2.distanceTransform((mask > 0.5).astype(np.uint8), cv2.DIST_L2, 5)
    yy, xx = np.mgrid[0:lh, 0:lw].astype(np.float32)
    # 종이 바탕: 가는 섬유 결(가로)과 낟알, 넓은 얼룩
    streak = cv2.GaussianBlur(rng.normal(size=(lh, lw)).astype(np.float32), (0, 0), sigmaX=16, sigmaY=0.8)
    streak /= streak.std()
    grain = rng.normal(size=(lh, lw)).astype(np.float32)
    cloud = cv2.GaussianBlur(rng.normal(size=(lh, lw)).astype(np.float32), (0, 0), 45)
    cloud /= cloud.std()
    tone = 1 + 0.018 * streak + 0.012 * grain + 0.014 * cloud
    light = 1.0 + 0.05 * (1 - (xx / lw + yy / lh))  # 왼쪽 위에서 빛
    base = np.array([0.80, 0.69, 0.54])  # 크래프트 갈색 (2026-12-16 시안)
    img = base[None, None, :] * (tone * light)[..., None]
    # 가장자리 두께: 안쪽으로 살짝 어두워지는 띠 + 아주 가장자리의 밝은 단면
    edge = np.exp(-dist / (0.0045 * S))
    img *= (1 - 0.1 * edge)[..., None]
    lip = np.clip(1 - dist / 1.6, 0, 1)
    img = img * (1 - 0.35 * lip[..., None]) + np.array([0.97, 0.94, 0.88]) * 0.35 * lip[..., None]
    # 오른쪽·아래 가장자리는 조금 더 그늘진다
    shade = np.clip((xx / lw + yy / lh - 1.0), 0, 1) * 0.5
    img *= (1 - 0.06 * shade * edge * 3)[..., None]
    # 얼룩과 점
    # 잉크 체크 (붓으로 쓴 느낌: 굵기가 변하는 두 획)
    ink = np.zeros((lh, lw), np.float32)
    def stroke(points, w0, w1, bulge):
        pts_ = resample(points, 1.0)
        for i, (x, y) in enumerate(pts_):
            t = i / max(1, len(pts_) - 1)
            width = w0 + (w1 - w0) * t + bulge * math.sin(math.pi * t)
            cv2.circle(ink, (int(round(x)), int(round(y))), max(1, int(width)), 1.0, -1, cv2.LINE_AA)
    cx, cy = pad + pw * 0.5, pad + ph * 0.62
    s = pw * 0.30
    # 펜으로 쓴 체크 (2026-12-16 시안, 2026-12-21 너무 얇아 굵게: 획 반지름 약 1.6배): 짧은 첫 획 + 길게 올라가는 둘째 획
    stroke(bezier((cx - s * 0.80, cy + s * 0.10), (cx - s * 0.55, cy + s * 0.45), (cx - s * 0.30, cy + s * 0.80), 40), 4.0, 4.6, 0.6)
    stroke(bezier((cx - s * 0.30, cy + s * 0.80), (cx + s * 0.25, cy - s * 0.05), (cx + s * 0.85, cy - s * 0.95), 60), 4.8, 3.2, 0.9)
    ink = cv2.GaussianBlur(ink, (0, 0), 0.6)
    dry = np.clip(0.9 + 0.2 * cv2.GaussianBlur(rng.normal(size=(lh, lw)).astype(np.float32), (0, 0), 1.4) * 3, 0.88, 1.0)
    ink_a = np.clip(ink * 0.93 * dry, 0, 1)
    inkc = np.array([0.30, 0.21, 0.13])
    img = img * (1 - ink_a[..., None]) + inkc * ink_a[..., None] * (tone[..., None] * 0.9 + 0.1)
    rgba = np.dstack([np.clip(img, 0, 1), mask])
    rgba[..., :3] *= mask[..., None]  # premultiply
    return rgba.astype(np.float32), hole, (lw, lh)


def main():
    """병목을 두 바퀴 감은 삼끈, 앞 오른쪽의 나비 매듭(고리 둘·꼬리 둘), 한 꼬리에 꿴 크래프트지 이름표 (2026-12-16 시안)."""
    out = np.zeros((H, W, 4), np.float32)
    hx, hy = HOLE
    knot = (0.068, 0.020)

    tag_rgba, hole_local, _ = paper_tag()
    hpx = P(hx, hy)
    M = cv2.getRotationMatrix2D(hole_local, -TAG_TILT, 1.0)
    M[0, 2] += hpx[0] - hole_local[0]
    M[1, 2] += hpx[1] - hole_local[1]
    tag_world = np.clip(cv2.warpAffine(tag_rgba, M, (W, H), flags=cv2.INTER_CUBIC, borderValue=(0, 0, 0, 0)), 0, 1)
    tag_alpha = tag_world[..., 3]
    sh = cv2.GaussianBlur(tag_alpha, (0, 0), 0.008 * S)
    sh = cv2.warpAffine(sh, np.float32([[1, 0, 0.012 * S], [0, 1, 0.016 * S]]), (W, H))
    shadow = np.zeros((H, W, 4), np.float32)
    shadow[..., :3] = np.array([0.1, 0.07, 0.04]) * (sh * 0.28)[..., None]
    shadow[..., 3] = sh * 0.28

    kx, ky = knot

    def loop(cx, cy, rx, ry, rot, start):
        """한 바퀴 도는 고리: start 각도에서 시작해 같은 자리로 돌아온다 (매듭에서 나가 매듭으로 들어온다)."""
        pts = []
        for t in np.linspace(start, start + 2 * math.pi, 120):
            x, y = rx * math.cos(t), ry * math.sin(t)
            pts.append((cx + x * math.cos(rot) - y * math.sin(rot), cy + x * math.sin(rot) + y * math.cos(rot)))
        return pts

    # 나비 매듭 (시안): 매듭에서 오른쪽 위·왼쪽 위로 둥근 고리 둘, 아래로 꼬리 둘 (오른쪽 꼬리는 이름표 구멍으로)
    right_loop = loop(kx + 0.058, ky - 0.020, 0.060, 0.026, -0.35, math.pi)
    left_loop = loop(kx - 0.050, ky - 0.018, 0.051, 0.023, 0.35, 0.0)
    tail_left = bezier((kx, ky), (kx - 0.010, ky + 0.060), (kx - 0.040, ky + 0.125))
    tail_tag = bezier((kx, ky), (kx + 0.060, ky + 0.020), (hx, hy - 0.004))

    def draw_wraps(ctx, tone=1.0):
        for cy in (0.0, 0.015):
            rope(ctx, ellipse_pts(0.0, cy, NECK_RX, NECK_RY, math.pi, 2 * math.pi), TWINE_W, tone * 0.75, 0.38)
        for cy in (0.0, 0.015):
            rope(ctx, ellipse_pts(0.0, cy, NECK_RX, NECK_RY, -0.06, math.pi + 0.06), TWINE_W, tone)

    def draw_bow(ctx):
        rope(ctx, tail_tag, TWINE_W * 0.9, 0.95)
        rope(ctx, tail_left, TWINE_W * 0.9)
        rope(ctx, left_loop, TWINE_W * 0.9, 0.95)
        rope(ctx, right_loop, TWINE_W * 0.9)
        rope(ctx, ellipse_pts(kx, ky, 0.011, 0.009, 0.0, 2 * math.pi, 40), TWINE_W * 1.15, 1.0)

    wraps_surf, wctx = new_ctx()
    draw_wraps(wctx)
    wraps_np = to_np(wraps_surf)
    bow_surf, bctx = new_ctx()
    draw_bow(bctx)
    bow_np = to_np(bow_surf)
    rope_shadow = shadow_layer(lambda c: (draw_wraps(c), draw_bow(c)), 0.004, 0.009, 0.0045, 0.32)

    out = over(out, shadow)
    out = over(out, rope_shadow)
    out = over(out, wraps_np)
    out = over(out, tag_world)
    bow_sh = shadow_layer(lambda c: draw_bow(c), 0.003, 0.007, 0.003, 0.4)
    bow_sh *= tag_alpha[..., None]
    out = over(out, bow_sh)
    out = over(out, bow_np)

    rgba = np.clip(out, 0, 1)
    a = rgba[..., 3:4]
    rgb = np.where(a > 0, rgba[..., :3] / np.maximum(a, 1e-6), 0)
    img = np.dstack([np.clip(rgb, 0, 1), a])
    im = Image.fromarray((img * 255 + 0.5).astype(np.uint8), "RGBA")
    dest = os.path.join(os.path.dirname(__file__), "..", "..", "feature", "habit-list", "src", "main", "res", "drawable-nodpi", "jar_tag.webp")
    im.save(dest, "WEBP", quality=94, method=6)
    print("saved", os.path.getsize(dest) // 1024, "KB", im.size)
    if len(sys.argv) > 1:
        bg = Image.new("RGBA", im.size, (245, 241, 232, 255))
        bg.alpha_composite(im)
        bg.convert("RGB").save(sys.argv[1])


if __name__ == "__main__":
    main()
