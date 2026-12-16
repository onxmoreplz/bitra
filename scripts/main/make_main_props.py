#!/usr/bin/env python3
"""메인 화면(벽 선반) 소품 그림을 만든다 (2026-12-16 시안 "실물 같은 벽 선반").

만드는 그림 (모두 투명 webp, 1dp = 4px):
- core/designsystem/.../wall_sunlight.webp : 창으로 들어온 아침 햇살과 창살 그림자 (흰 벽 위에 얹는 옅은 회색 그늘)
- feature/habit-list/.../jar_coaster.webp  : 병 아래 깐 둥근 황마(주트) 코스터, 비스듬히 본 모양
- feature/habit-list/.../jar_wall_shadow.webp : 병 그림 윤곽을 흐린 벽 그림자 (빛이 왼쪽 위에서 온다)
- feature/habit-list/.../shelf_vase.webp   : 점박이 크림색 도자기 꽃병
- feature/habit-list/.../shelf_leaf.webp   : 선반에 떨어진 올리브 잎 한 장
- core/designsystem/.../shelf_bracket.webp : 판자 아래 놋쇠 브래킷 (이 그림만 1dp = 8px)

사용: python3 scripts/main/make_main_props.py [미리보기폴더]   (저장소 루트에서. pycairo, numpy, opencv-python, pillow)
"""
import math
import os
import sys

import cairo
import cv2
import numpy as np
from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
DS = os.path.join(ROOT, "core/designsystem/src/main/res/drawable-nodpi")
HL = os.path.join(ROOT, "feature/habit-list/src/main/res/drawable-nodpi")
JAR = os.path.join(ROOT, "core/jarscene/src/main/res/drawable-nodpi/jar_glass.webp")
RNG = np.random.default_rng(16)
PX = 4  # 1dp


def surface(w, h):
    s = cairo.ImageSurface(cairo.FORMAT_ARGB32, w, h)
    return s, cairo.Context(s)


def to_rgba(s):
    """cairo(미리 곱한 BGRA) → 곧은 RGBA float 0..1."""
    s.flush()
    a = np.frombuffer(s.get_data(), np.uint8).reshape(s.get_height(), s.get_width(), 4).astype(np.float32) / 255
    rgb = a[..., [2, 1, 0]]
    al = a[..., 3:4]
    rgb = np.where(al > 0, rgb / np.maximum(al, 1e-6), 0)
    return np.concatenate([np.clip(rgb, 0, 1), al], axis=2)


def save(rgba, path, quality=92, lossless=False):
    im = Image.fromarray((np.clip(rgba, 0, 1) * 255 + 0.5).astype(np.uint8), "RGBA")
    im.save(path, "WEBP", quality=quality, method=6, lossless=lossless)
    print("saved", os.path.relpath(path, ROOT), im.size, os.path.getsize(path) // 1024, "KB")
    return im


def over(dst, src):
    a = src[..., 3:4]
    out_a = a + dst[..., 3:4] * (1 - a)
    rgb = (src[..., :3] * a + dst[..., :3] * dst[..., 3:4] * (1 - a)) / np.maximum(out_a, 1e-6)
    return np.concatenate([rgb, out_a], axis=2)


def shadow_of(alpha, blur, dx, dy, strength, color=(0.10, 0.09, 0.08)):
    sh = cv2.GaussianBlur(alpha, (0, 0), blur)
    sh = cv2.warpAffine(sh, np.float32([[1, 0, dx], [0, 1, dy]]), (alpha.shape[1], alpha.shape[0]))
    out = np.zeros(alpha.shape + (4,), np.float32)
    out[..., :3] = color
    out[..., 3] = np.clip(sh * strength, 0, 1)
    return out


# ---------------------------------------------------------------- 벽 햇살
def wall_sunlight():
    """왼쪽 위 창에서 비스듬히 들어온 햇살. 빛이 닿지 않는 곳만 옅은 회색으로 덮는다 (흰 벽은 그대로 흰색).

    창은 세로 창살 둘·가로 창살 둘로 나뉜 9칸이고, 벽에 비친 모양은 가로 창살이 오른쪽 아래로 기운 평행사변형이다.
    전체를 크게 흐려 햇살 가장자리가 부드럽게 번지게 한다. 화면 비율(약 9:19.5)에 맞춰 세로로 길다.
    """
    W, H = 540, 1170
    s, c = surface(W, H)
    slope = 0.62  # 가로 창살이 오른쪽으로 갈수록 내려가는 기울기
    cols = [(-40, 150), (175, 350), (375, 600)]   # 세로 칸 (창살 사이 틈 25px)
    rows = [(-260, 60), (88, 380), (408, 720)]     # 가로 칸 (x=0 에서의 높이)

    def pane(x0, x1, y0, y1):
        c.move_to(x0, y0 + slope * x0)
        c.line_to(x1, y0 + slope * x1)
        c.line_to(x1, y1 + slope * x1)
        c.line_to(x0, y1 + slope * x0)
        c.close_path()

    c.set_source_rgba(1, 1, 1, 1)
    for x0, x1 in cols:
        for y0, y1 in rows:
            pane(x0, x1, y0, y1)
    c.fill()
    light = to_rgba(s)[..., 3]
    # 창에서 멀수록(아래로) 빛 가장자리가 더 번진다: 두 가지 흐림을 높이에 따라 섞는다
    near = cv2.GaussianBlur(light, (0, 0), 9)
    far = cv2.GaussianBlur(light, (0, 0), 22)
    t = np.clip(np.linspace(0, 1, H), 0, 1)[:, None]
    light = near * (1 - t) + far * t
    # 아래쪽은 햇살이 약해진다
    light *= (1 - 0.35 * t)
    # 큰 잎사귀 결 같은 아주 낮은 얼룩 (평평한 회색이 아니게)
    blotch = cv2.GaussianBlur(RNG.normal(0, 1, (H // 8, W // 8)).astype(np.float32), (0, 0), 3)
    blotch = cv2.resize(blotch, (W, H), interpolation=cv2.INTER_CUBIC)
    blotch = blotch / (np.abs(blotch).max() + 1e-6)
    shade = (1 - light) * 0.085 + 0.010 + blotch * 0.006
    out = np.zeros((H, W, 4), np.float32)
    out[..., :3] = (0.30, 0.29, 0.27)
    out[..., 3] = np.clip(shade, 0, 1)
    return out


# ---------------------------------------------------------------- 코스터
def coaster():
    """비스듬히 본 둥근 황마 코스터: 나선으로 감은 굵은 끈의 결, 앞쪽 두께, 아래 그림자.
    그림 범위 60dp × 14dp, 코스터 윗면 타원 중심은 그림 위에서 5.5dp."""
    W, H = 60 * PX, 14 * PX
    cx, cy = W / 2, 5.5 * PX
    rx, ry = 27 * PX, 4.6 * PX
    thick = 1.6 * PX
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    # 윗면 위 점 → 코스터 위 (원 좌표) 반지름·각도
    u = (xx - cx) / rx
    v = (yy - cy) / ry
    r = np.sqrt(u * u + v * v)
    ang = np.arctan2(v, u)
    top = (r <= 1.0).astype(np.float32)
    # 앞쪽 옆면: 윗면 타원을 thick 만큼 아래로 민 것과의 사이
    v2 = (yy - cy - thick) / ry
    side = ((np.sqrt(u * u + v2 * v2) <= 1.0) & (r > 1.0)).astype(np.float32)
    # 나선 끈: 반지름 방향으로 약 11바퀴, 각 바퀴는 둥글게 솟은 끈
    turns = 11.0
    phase = r * turns + ang / (2 * math.pi)
    cord = 0.5 + 0.5 * np.cos(phase * 2 * math.pi)          # 끈 가운데 밝고 사이 어둡게
    twist = 0.5 + 0.5 * np.cos(ang * 90 + phase * 9)         # 끈의 꼬임 결
    base = np.array([0.84, 0.74, 0.58], np.float32)
    tone = 0.86 + 0.10 * cord + 0.06 * twist
    tone *= 1 - 0.10 * np.clip(-v, 0, 1)                      # 뒤쪽 살짝 어둡게
    tone *= 1 + 0.05 * np.clip(-u, 0, 1)                      # 왼쪽 빛
    noise = cv2.GaussianBlur(RNG.normal(0, 1, (H, W)).astype(np.float32), (0, 0), 0.8)
    tone *= 1 + 0.05 * noise
    rgb = base[None, None, :] * tone[..., None]
    # 옆면: 짙은 끈 단면 (세로 결)
    side_tone = 0.70 + 0.08 * (0.5 + 0.5 * np.cos(xx / (1.3 * PX) * 2 * math.pi)) + 0.03 * noise
    rgb = np.where(side[..., None] > 0, base * side_tone[..., None], rgb)
    alpha = np.clip(top + side, 0, 1)
    alpha = cv2.GaussianBlur(alpha, (0, 0), 0.6)
    out = np.zeros((H, W, 4), np.float32)
    out[..., :3] = rgb
    out[..., 3] = alpha
    # 선반 위 그림자: 오른쪽으로 살짝
    s, cx_ = surface(W, H)
    cx_.save(); cx_.translate(cx + 1.2 * PX, cy + thick + 0.8 * PX); cx_.scale(rx * 1.01, ry * 1.05)
    cx_.arc(0, 0, 1, 0, 2 * math.pi); cx_.restore()
    cx_.set_source_rgba(0, 0, 0, 1); cx_.fill()
    sh = shadow_of(to_rgba(s)[..., 3], 1.4 * PX, 0, 0, 0.28)
    return over(sh, out)


# ---------------------------------------------------------------- 병 벽 그림자
def jar_wall_shadow():
    """병 그림(jar_glass.webp) 윤곽을 채워 크게 흐린 그림자. 그림 범위·비율은 병 그림과 같다 (640×1000 → 절반)."""
    img = np.array(Image.open(JAR)).astype(np.float32) / 255
    a = (img[..., 3] > 0.08).astype(np.uint8)
    # 윤곽 안쪽(유리 너머 투명한 곳)까지 채운다
    cnts, _ = cv2.findContours(a, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_NONE)
    fill = np.zeros_like(a)
    cv2.drawContours(fill, cnts, -1, 1, thickness=-1)
    fill = cv2.resize(fill.astype(np.float32), (img.shape[1] // 2, img.shape[0] // 2), interpolation=cv2.INTER_AREA)
    # 유리라 그림자도 옅고, 가장자리(유리 두께)가 조금 더 짙다
    edge = cv2.morphologyEx((fill > 0.5).astype(np.uint8), cv2.MORPH_GRADIENT, np.ones((9, 9), np.uint8)).astype(np.float32)
    sh = fill * 0.55 + edge * 0.45
    sh = cv2.GaussianBlur(sh, (0, 0), 7)
    out = np.zeros(sh.shape + (4,), np.float32)
    out[..., :3] = (0.28, 0.27, 0.25)
    out[..., 3] = np.clip(sh, 0, 1)
    return out


# ---------------------------------------------------------------- 도자기 꽃병
def vase():
    """크림색 무광 도자기 꽃병 (몸통 둥글고 목이 짧다), 검은 점박이 유약. 그림 34dp × 46dp, 바닥 가운데는 아래에서 3dp."""
    W, H = 34 * PX, 46 * PX
    cx, floor = W / 2, H - 3 * PX
    s, c = surface(W, H)
    # 옆모습 반폭 프로파일 (바닥 → 입구, dp). Catmull-Rom 으로 촘촘히 이어 매끈한 윤곽을 만든다
    prof = [(0.0, 10.4), (0.07, 13.3), (0.30, 15.4), (0.50, 14.5), (0.68, 10.1), (0.79, 5.5),
            (0.89, 4.6), (0.96, 5.2), (1.0, 5.6)]
    height = 36 * PX
    ts = np.linspace(0, 1, 400)
    ks = [t for t, _ in prof]
    ws = [w for _, w in prof]

    def catmull(t):
        i = max(0, min(len(ks) - 2, int(np.searchsorted(ks, t, side="right")) - 1))
        p0, p1 = ws[max(i - 1, 0)], ws[i]
        p2, p3 = ws[i + 1], ws[min(i + 2, len(ws) - 1)]
        u = (t - ks[i]) / (ks[i + 1] - ks[i])
        return 0.5 * (2 * p1 + (-p0 + p2) * u + (2 * p0 - 5 * p1 + 4 * p2 - p3) * u * u + (-p0 + 3 * p1 - 3 * p2 + p3) * u ** 3)

    dense = [(t, catmull(t)) for t in ts]
    prof = dense
    c.move_to(cx + dense[0][1] * PX, floor)
    for t, w in dense:
        c.line_to(cx + w * PX, floor - t * height)
    for t, w in reversed(dense):
        c.line_to(cx - w * PX, floor - t * height)
    c.close_path()
    c.set_source_rgb(1, 1, 1)
    c.fill()
    shape = to_rgba(s)[..., 3]
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    # 원통 음영: 왼쪽 위 빛
    half = np.interp(floor - yy, [t * height for t, _ in prof], [w * PX for _, w in prof])
    nx = np.clip((xx - cx) / np.maximum(half, 1), -1, 1)
    nz = np.sqrt(np.clip(1 - nx * nx, 0, 1))
    light = np.clip(0.55 * nz - 0.45 * nx + 0.25, 0, 1.2)
    shade = 0.84 + 0.18 * light
    shade *= 1 - 0.12 * np.clip((yy - (floor - 6 * PX)) / (6 * PX), 0, 1)  # 바닥 쪽 어둡게
    base = np.array([0.95, 0.93, 0.88], np.float32)
    rgb = base * shade[..., None]
    # 부드러운 하이라이트
    hl = np.exp(-(((xx - (cx - 6.5 * PX)) / (2.6 * PX)) ** 2 + ((yy - (floor - 13 * PX)) / (7 * PX)) ** 2))
    rgb += 0.08 * hl[..., None]
    # 점박이
    spk = np.zeros((H, W), np.float32)
    for _ in range(70):
        x, y = RNG.uniform(cx - 15 * PX, cx + 15 * PX), RNG.uniform(floor - height, floor)
        spk[int(y), int(x)] = float(RNG.uniform(4, 9))
    spk = np.clip(cv2.GaussianBlur(spk, (0, 0), 0.7), 0, 0.6)
    rgb = rgb * (1 - 0.55 * spk[..., None]) + np.array([0.33, 0.28, 0.22]) * 0.55 * spk[..., None]
    # 입구 안쪽 어두운 타원
    mouth_y = floor - height
    s2, c2 = surface(W, H)
    c2.save(); c2.translate(cx, mouth_y + 0.6 * PX); c2.scale(3.9 * PX, 1.2 * PX); c2.arc(0, 0, 1, 0, 2 * math.pi); c2.restore()
    c2.set_source_rgb(1, 1, 1); c2.fill()
    m = to_rgba(s2)[..., 3]
    rgb = rgb * (1 - m[..., None]) + np.array([0.42, 0.37, 0.31]) * m[..., None]
    noise = cv2.GaussianBlur(RNG.normal(0, 1, (H, W)).astype(np.float32), (0, 0), 0.9)
    rgb *= (1 + 0.015 * noise)[..., None]
    body = np.dstack([np.clip(rgb, 0, 1), shape])
    # 닿는 그림자
    s3, c3 = surface(W, H)
    c3.save(); c3.translate(cx + 1.0 * PX, floor); c3.scale(11 * PX, 2.0 * PX); c3.arc(0, 0, 1, 0, 2 * math.pi); c3.restore()
    c3.set_source_rgb(0, 0, 0); c3.fill()
    sh = shadow_of(to_rgba(s3)[..., 3], 1.2 * PX, 0, 0, 0.45)
    return over(sh, body)


# ---------------------------------------------------------------- 놋쇠 브래킷
BRACKET_PX = 8  # 브래킷 그림만 1dp = 8px (작아서 더 촘촘히)


def bracket():
    """판자 아래에 붙은 작은 놋쇠 브래킷 (2026-12-16): 위는 판자에 붙어 각지고 아래는 둥근 납작한 판, 접시머리 나사 하나.
    헤어라인(세로 결) 무광 놋쇠, 둥글린 모서리의 밝은 테와 어두운 테, 나사 구멍 둘레의 그늘, 오른쪽 아래 벽 그림자.
    그림 10dp × 17dp, 판은 그림 왼쪽 1.5dp·위 0 에서 시작해 5.5dp × 12dp."""
    P = BRACKET_PX
    W, H = 10 * P, 17 * P
    x0, w, h = 1.5 * P, 5.5 * P, 12 * P
    r = w / 2
    s, c = surface(W, H)
    c.move_to(x0, 0)
    c.line_to(x0 + w, 0)
    c.line_to(x0 + w, h - r)
    c.arc(x0 + r, h - r, r, 0, math.pi)
    c.close_path()
    c.set_source_rgb(1, 1, 1)
    c.fill()
    shape = to_rgba(s)[..., 3]
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    dist = cv2.distanceTransform((shape > 0.5).astype(np.uint8), cv2.DIST_L2, 5)
    # 판 가운데가 살짝 볼록: 가장자리 1dp 안에서 둥글게 깎인 면
    bevel = np.clip(dist / (1.0 * P), 0, 1)
    gy, gx = np.gradient(cv2.GaussianBlur(bevel, (0, 0), 0.8))
    lightdir = -(gx * 0.7 + gy * 0.7) * P  # 왼쪽 위 빛
    base = np.array([0.80, 0.66, 0.40], np.float32)
    u = (xx - x0) / w
    tone = 0.78 + 0.22 * np.exp(-((u - 0.32) / 0.22) ** 2) - 0.10 * np.clip(u - 0.6, 0, 1)  # 세로 반사 띠
    tone -= 0.10 * np.clip(yy / h, 0, 1)                                                     # 아래로 조금 어둡게
    brush = cv2.GaussianBlur(RNG.normal(0, 1, (H, W)).astype(np.float32), (0, 0), sigmaX=0.4, sigmaY=6)
    tone *= 1 + 0.035 * brush
    tone += 0.35 * np.clip(lightdir, -1, 1)
    rgb = base * tone[..., None]
    # 판자에 붙은 위 가장자리: 판자 그늘
    rgb *= (1 - 0.35 * np.exp(-yy / (0.8 * P)))[..., None]
    # 접시머리 나사: 구멍 그늘 → 둥근 머리 → 일자 홈
    sx, sy, sr = x0 + r, h - r, 1.55 * P
    d = np.hypot(xx - sx, yy - sy)
    ring = np.clip(1 - np.abs(d - sr) / (0.35 * P), 0, 1)
    rgb *= (1 - 0.45 * ring)[..., None]
    head = d < sr * 0.92
    hn = np.clip(d / (sr * 0.92), 0, 1)
    head_tone = 0.95 - 0.35 * hn + 0.25 * np.clip(-((xx - sx) + (yy - sy)) / sr, -1, 1)
    rgb = np.where(head[..., None], np.array([0.78, 0.65, 0.42]) * head_tone[..., None], rgb)
    ang = math.radians(-35)
    along = (xx - sx) * math.cos(ang) + (yy - sy) * math.sin(ang)
    across = -(xx - sx) * math.sin(ang) + (yy - sy) * math.cos(ang)
    slot = head & (np.abs(across) < 0.15 * P) & (np.abs(along) < sr * 0.8)
    rgb = np.where(slot[..., None], np.array([0.40, 0.31, 0.18]), rgb)
    slot_lip = head & (np.abs(across - 0.3 * P) < 0.12 * P) & (np.abs(along) < sr * 0.75)
    rgb = np.where(slot_lip[..., None], rgb * 1.15, rgb)
    body = np.dstack([np.clip(rgb, 0, 1), cv2.GaussianBlur(shape, (0, 0), 0.5)])
    sh = shadow_of(shape, 1.0 * P, 1.1 * P, 1.3 * P, 0.30)
    sh[..., 3] *= np.clip(yy / (2.5 * P), 0, 1)  # 판자 바로 아래에서는 판자 그림자와 겹치므로 서서히 시작
    return over(sh, body)


# ---------------------------------------------------------------- 올리브 잎
def leaf():
    """선반 위에 누운 올리브 잎 한 장 (윗면은 회녹색, 살짝 휘었다). 그림 20dp × 8dp."""
    W, H = 20 * PX, 8 * PX
    s, c = surface(W, H)
    c.translate(W / 2, H / 2 + 0.5 * PX)
    c.rotate(-0.22)
    L, w = 8.6 * PX, 1.8 * PX
    c.move_to(-L, 0)
    c.curve_to(-L * 0.5, -w * 1.25, L * 0.45, -w * 1.15, L, -0.4 * PX)
    c.curve_to(L * 0.45, w * 0.95, -L * 0.5, w * 1.05, -L, 0)
    c.close_path()
    g = cairo.LinearGradient(0, -w, 0, w)
    g.add_color_stop_rgb(0, 0.58, 0.63, 0.50)
    g.add_color_stop_rgb(1, 0.45, 0.50, 0.38)
    c.set_source(g)
    c.fill_preserve()
    shape_path = c.copy_path()
    c.set_line_width(0.6 * PX)
    c.set_source_rgba(0.80, 0.84, 0.72, 0.55)
    c.move_to(-L * 0.95, 0)
    c.curve_to(-L * 0.3, -0.5 * PX, L * 0.3, -0.5 * PX, L * 0.95, -0.4 * PX)
    c.stroke()
    body = to_rgba(s)
    sh = shadow_of(body[..., 3], 0.8 * PX, 0.6 * PX, 1.0 * PX, 0.35)
    return over(sh, body)


def preview(rgba, path, bg=(250, 249, 246)):
    im = Image.fromarray((np.clip(rgba, 0, 1) * 255).astype(np.uint8), "RGBA")
    b = Image.new("RGBA", im.size, bg + (255,))
    b.alpha_composite(im)
    b.convert("RGB").save(path)


def main():
    outs = {
        os.path.join(DS, "wall_sunlight.webp"): (wall_sunlight(), dict(quality=90)),
        os.path.join(HL, "jar_coaster.webp"): (coaster(), dict(quality=94)),
        os.path.join(HL, "jar_wall_shadow.webp"): (jar_wall_shadow(), dict(quality=88)),
        os.path.join(HL, "shelf_vase.webp"): (vase(), dict(quality=94)),
        os.path.join(HL, "shelf_leaf.webp"): (leaf(), dict(quality=94)),
        os.path.join(DS, "shelf_bracket.webp"): (bracket(), dict(quality=95)),
    }
    for path, (rgba, kw) in outs.items():
        save(rgba, path, **kw)
        if len(sys.argv) > 1:
            os.makedirs(sys.argv[1], exist_ok=True)
            preview(rgba, os.path.join(sys.argv[1], os.path.basename(path).replace(".webp", ".png")))


if __name__ == "__main__":
    main()
