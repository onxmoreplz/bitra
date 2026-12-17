#!/usr/bin/env python3
"""다이어리 목표 카드에 걸리는 책갈피 그림 `diary_ribbon.webp` 를 만든다 (2026-12-17 실사화).

촘촘히 짠 그로그랭 리본: 가로로 도드라진 이랑, 세로 실결, 가장자리의 단단한 올(셀비지), 가운데 은은한 광택,
끝의 제비꼬리 홈과 접힌 안쪽 그늘, 카드 윗변 뒤로 들어가는 위쪽 그늘, 그리고 오른쪽 아래로 드리운 부드러운 그림자까지 한 장에 담는다.
1dp = 8px. 그림 안 리본은 가로 [PAD_L, PAD_L + RW) 세로 [0, RH) 칸이고 나머지는 그림자 여백이다.

사용: python3 scripts/diary/make_diary_ribbon.py [미리보기.png]   (저장소 루트에서. cairocffi, numpy, opencv-python 필요)
"""
import os
import sys

import cairocffi as cairo
import cv2
import numpy as np

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
OUT = os.path.join(ROOT, "feature/diary/src/main/res/drawable-nodpi/diary_ribbon.webp")

PX = 8                      # 1dp = 8px
TOP = 7 * PX                # 카드 윗변 위로 넘어온 부분 (2026-12-17: 위가 잘려 보이던 것을 고침)
RW, RH = 22 * PX, 34 * PX + TOP   # 리본 몸통 (넘어온 부분 포함)
PAD_L, PAD_R, PAD_B = 2 * PX, 3 * PX, 4 * PX
W, H = PAD_L + RW + PAD_R, RH + PAD_B
NOTCH = int(RH * 0.22)
RNG = np.random.default_rng(11)


def ribbon_mask():
    """리본 모양(제비꼬리) 안티앨리어싱 알파, W×H, 0~1."""
    surf = cairo.ImageSurface(cairo.FORMAT_A8, W, H)
    c = cairo.Context(surf)
    r = TOP * 0.9   # 카드 모서리를 넘어가며 둥글게 접힌 윗부분
    c.move_to(PAD_L, r)
    c.curve_to(PAD_L, r * 0.35, PAD_L + r * 0.35, 0, PAD_L + r, 0)
    c.line_to(PAD_L + RW - r, 0)
    c.curve_to(PAD_L + RW - r * 0.35, 0, PAD_L + RW, r * 0.35, PAD_L + RW, r)
    c.line_to(PAD_L + RW, RH)
    c.line_to(PAD_L + RW / 2, RH - NOTCH)
    c.line_to(PAD_L, RH)
    c.close_path()
    c.set_source_rgba(0, 0, 0, 1)
    c.fill()
    surf.flush()
    buf = np.frombuffer(surf.get_data(), np.uint8).reshape(H, surf.get_stride())[:, :W]
    return buf.astype(np.float32) / 255.0


def weave():
    """직물 질감 -1~1: 가로 이랑 + 세로 실 + 잔 얼룩."""
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    ribs = np.sin(yy / PX * 2 * np.pi * 2.2)                     # 가로로 도드라진 이랑 (그로그랭)
    warp = np.sin(xx / PX * 2 * np.pi * 3.0 + RNG.normal(0, 0.15, (H, W)))  # 세로 실결
    grain = RNG.normal(0, 1, (H, W)).astype(np.float32)
    grain = cv2.GaussianBlur(grain, (0, 0), 0.8)
    return 0.55 * ribs + 0.25 * warp + 0.35 * grain


def main():
    alpha = ribbon_mask()
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    u = np.clip((xx - PAD_L) / RW, 0, 1)   # 0..1 가로 위치
    v = np.clip(yy / RH, 0, 1)             # 0..1 세로 위치

    base = np.array([138, 95, 66], np.float32)      # RGB: 따뜻한 갈색 리본
    dark = np.array([88, 56, 36], np.float32)
    light = np.array([176, 128, 92], np.float32)

    # 가로 둥근 단면: 가운데가 밝고 가장자리가 어둡다 + 왼쪽 위 빛
    bulge = np.clip(np.sin(u * np.pi), 0, 1)                      # 0(가장자리) → 1(가운데)
    tone = 0.30 + 0.70 * bulge ** 0.8
    tone = tone + (0.5 - u) * 0.10                 # 빛이 왼쪽 위에서 온다
    col = dark[None, None, :] * (1 - tone[..., None]) + light[None, None, :] * tone[..., None]
    col = 0.55 * col + 0.45 * base[None, None, :]

    # 직물 결: 이랑·실이 광택에 따라 밝고 어둡게
    tex = weave()
    col *= (1.0 + 0.12 * tex)[..., None]

    # 가장자리 올(셀비지): 양옆 4px 안쪽에 밝은 선 + 바깥은 살짝 어둡게
    edge_in = np.minimum(xx - PAD_L, PAD_L + RW - 1 - xx)
    selvage = np.exp(-((edge_in - 5.0) ** 2) / 6.0)
    col += selvage[..., None] * np.array([22, 18, 14], np.float32)
    col *= (1.0 - 0.18 * np.exp(-edge_in / 2.5))[..., None]

    # 위쪽: 카드 윗변을 넘어 뒤로 감기는 부분. 둥근 접힘 위는 빛을 받아 밝고, 윗변(접힌 선) 바로 아래는 그늘이 진다
    over = yy < TOP
    roll = np.clip(1.0 - yy / TOP, 0, 1)
    col = np.where(over[..., None], col * (1.05 + 0.12 * np.sin(roll * np.pi))[..., None], col)
    crease = np.exp(-((yy - TOP) ** 2) / 10.0)                 # 접힌 선: 가는 밝은 선 + 바로 아래 그늘
    col += (np.exp(-((yy - TOP + 2.5) ** 2) / 2.0) * 30)[..., None]
    col *= (1.0 - 0.30 * crease * (yy >= TOP))[..., None]
    col *= (1.0 - 0.22 * np.exp(-np.clip(yy - TOP, 0, None) / 14.0) * (yy >= TOP))[..., None]

    # 제비꼬리 안쪽 접힌 그늘: 홈 가장자리 따라 어둡게
    cx = PAD_L + RW / 2
    tail_y = RH - NOTCH * (1 - np.abs(xx - cx) / (RW / 2))   # 홈의 아래쪽 선 높이
    near = np.clip((yy - (tail_y - 22)) / 22.0, 0, 1)
    col *= (1.0 - 0.28 * near * (yy > RH - NOTCH - 22))[..., None]

    # 리본이 살짝 휘어 아래쪽이 위쪽보다 앞으로 나옴: 아래로 갈수록 아주 약간 밝다
    col *= (0.97 + 0.06 * v)[..., None]
    col = np.clip(col, 0, 255)

    # 그림자: 리본 모양을 오른쪽 아래로 밀어 번지게 (카드 위에 드리운 그림자)
    shadow = np.roll(np.roll(alpha, 5, axis=1), 9, axis=0)
    shadow = cv2.GaussianBlur(shadow, (0, 0), 6.0) * 0.38
    shadow *= (yy > TOP + 6)  # 카드 윗변 위로는 그림자가 없다 (카드 밖)

    out_a = alpha + shadow * (1 - alpha)
    # 그림자는 검정, 리본은 위 색. 합성(미리곱셈 없이 straight alpha)
    rgb = np.where(alpha[..., None] > 0.001, col, 0.0)
    ca = np.clip(out_a, 1e-6, 1)
    final = (rgb * alpha[..., None]) / ca[..., None]
    final = np.where(alpha[..., None] > 0.001, final, 0.0)
    bgra = np.dstack([final[..., 2], final[..., 1], final[..., 0], np.clip(out_a, 0, 1) * 255]).astype(np.uint8)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    cv2.imwrite(OUT, bgra, [cv2.IMWRITE_WEBP_QUALITY, 95])
    print("wrote", OUT, os.path.getsize(OUT) // 1024, "KB", (W, H))
    if len(sys.argv) > 1:
        card = np.full((H + 40, W + 80, 3), (237, 246, 252), np.uint8)  # 크림 카드색(BGR) 위 미리보기
        patch = card[20:20 + H, 40:40 + W].astype(np.float32)
        a = (bgra[..., 3:4] / 255.0)
        card[20:20 + H, 40:40 + W] = (patch * (1 - a) + bgra[..., :3] * a).astype(np.uint8)
        cv2.imwrite(sys.argv[1], card)


if __name__ == "__main__":
    main()
