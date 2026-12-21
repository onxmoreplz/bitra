#!/usr/bin/env python3
"""올리브나무 성장 21단계 그림의 잎 질감을 다듬는다 (2026-12-22, 사진 시안 "실사화").

원본(`scripts/olive/src/stages/olive_stage_NN.webp`, make_olive_stages_from_sheet.py 의 결과)을 읽어
  1) 잎 둘레의 흰 테(시안에서 오려 낼 때 바탕색이 섞인 화소)를 안쪽 잎 색으로 메우고 투명도를 낮춰 없앤다.
  2) 화면 크기(xxhdpi 기준 높이)에 맞춰 키운다 (원본의 최대 2배).
  3) 잎맥·가장자리가 또렷하도록 선명하게 하고, 대비·채도를 올려 잎 앞뒤 색 차이(짙은 녹색 / 은빛)를 살리고, 잎 표면에 아주 옅은 결 잡음을 준다.
결과를 core/designsystem/src/main/res/drawable-nodpi/olive_stage_NN.webp 에 쓴다. 원본에서 읽으므로 여러 번 실행해도 겹쳐 쌓이지 않는다.
사용: python3 scripts/olive/enhance_leaf_texture.py [미리보기폴더]   (저장소 루트에서. numpy, scipy, opencv-python, pillow 필요)
"""
import os
import re
import sys

import cv2
import numpy as np
from scipy import ndimage

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
SRC = os.path.join(ROOT, "scripts/olive/src/stages")
OUT = os.path.join(ROOT, "core/designsystem/src/main/res/drawable-nodpi")
KT = os.path.join(ROOT, "core/designsystem/src/main/kotlin/com/habittracker/bitra/core/designsystem/component/OliveStages.kt")
XXHDPI = 3.0
MAX_UP = 2.0


def heights():
    text = open(KT, encoding="utf-8").read()
    block = re.search(r"private val heights = floatArrayOf\((.*?)\)", text, re.S).group(1)
    return [float(x) for x in re.findall(r"[\d.]+(?=f)", block)]


def remove_halo(rgb, a):
    """잎 둘레의 밝은 회백색 테(시안을 오려 낼 때 바탕색이 섞인 화소)를 안쪽 잎 색으로 바꾼다.

    투명한 곳에서 2.5px 안쪽 띠를, 그보다 안쪽(3.5px 이상)의 불투명한 화소 색으로 메운다. 안쪽이 8px 안에 없는 가는 잎은
    색을 살리되 조금 어둡게 해 흰 선으로 보이지 않게 한다.
    """
    # 시안의 흰 바탕이 불투명한 채 남아 잎 사이 틈에 흰 테로 보이는 화소(밝고 채도가 낮음)를 먼저 투명하게 한다
    mx, mn = rgb.max(axis=2), rgb.min(axis=2)
    sat = (mx - mn) / np.maximum(mx, 1)
    bright = rgb.mean(axis=2)
    bg = np.clip((bright - 188) / 20.0, 0, 1) * np.clip((0.15 - sat) / 0.05, 0, 1)
    # 흰 화분은 같은 색이지만 크고 아래쪽에 있다: 아래쪽 60% 의 큰 덩어리는 지우지 않는다
    labels, n = ndimage.label(bg > 0.5)
    if n:
        sizes = ndimage.sum(np.ones_like(bg), labels, range(1, n + 1))
        ys = ndimage.center_of_mass(np.ones_like(bg), labels, range(1, n + 1))
        for k in range(n):
            if sizes[k] > 2500 and ys[k][0] > rgb.shape[0] * 0.6:
                bg[labels == k + 1] = 0
    bg = ndimage.maximum_filter(bg, size=3) * 0.85 + bg * 0.15
    a = a * (1 - np.clip(bg, 0, 1))
    opaque = a > 0.5
    dist = ndimage.distance_transform_edt(opaque)
    band = opaque & (dist <= 2.5)
    solid = (a > 0.9) & (dist > 3.5)
    d2, idx = ndimage.distance_transform_edt(~solid, return_indices=True)
    nearest = rgb[idx[0], idx[1]]
    near_ok = (d2 <= 8.0)[..., None]
    mixed = np.where(near_ok, nearest * 0.94, rgb * 0.86)
    out = np.where(band[..., None], mixed, rgb)
    # 반투명한 가장자리 화소도 같은 색으로 (둘레가 밝게 번지지 않게)
    edge = (a > 0.02) & ~opaque
    out = np.where(edge[..., None], np.where(near_ok, nearest * 0.94, rgb * 0.86), out)
    return out, a


def enhance(path, target_h):
    src = cv2.imread(path, cv2.IMREAD_UNCHANGED)
    bgr, a = src[..., :3].astype(np.float32), src[..., 3].astype(np.float32) / 255.0
    rgb = bgr[..., ::-1].copy()
    rgb, a = remove_halo(rgb, a)
    h0, w0 = a.shape
    scale = min(MAX_UP, max(1.0, target_h / h0))
    if scale > 1.01:
        size = (int(round(w0 * scale)), int(round(h0 * scale)))
        premul = rgb * a[..., None]
        premul = cv2.resize(premul, size, interpolation=cv2.INTER_LANCZOS4)
        a = np.clip(cv2.resize(a, size, interpolation=cv2.INTER_LANCZOS4), 0, 1)
        rgb = premul / np.maximum(a[..., None], 1e-3)
    h, w = a.shape
    leaf = ndimage.gaussian_filter((a > 0.5).astype(np.float32), 1.2)
    # 선명하게: 밝기 성분에만 언샤프 (잎맥·가장자리)
    lab = cv2.cvtColor(np.clip(rgb, 0, 255).astype(np.uint8), cv2.COLOR_RGB2LAB).astype(np.float32)
    L = lab[..., 0]
    blur = cv2.GaussianBlur(L, (0, 0), 1.4)
    L = L + 1.1 * (L - blur)
    # 큰 규모의 명암(잎 뭉치 입체감)을 살리는 국소 대비
    blur_big = cv2.GaussianBlur(L, (0, 0), 7)
    L = L + 0.45 * (L - blur_big)
    # 그늘을 조금 깊게, 밝은 쪽은 눌러 은빛 잎이 하얗게 날지 않게
    Ln = np.clip(L / 255.0, 0, 1)
    Ln = np.where(Ln < 0.5, 0.5 * (2 * Ln) ** 1.12, 1 - 0.5 * (2 * (1 - Ln)) ** 1.0)
    Ln = np.minimum(Ln, 0.9)
    L = Ln * 255.0
    # 잎 표면의 아주 옅은 결 (가로·세로 방향이 섞인 가는 잡음, 잎 위에서만)
    noise = cv2.GaussianBlur(np.random.default_rng(3).normal(0, 1, (h, w)).astype(np.float32), (0, 0), 0.9)
    L = L + 3.2 * noise * leaf
    lab[..., 0] = np.clip(L, 0, 255)
    # 채도: 잎은 더 짙은 녹색으로, 줄기·화분은 거의 그대로 (잎 = 초록이 빨강보다 강한 곳)
    greenish = np.clip(((rgb[..., 1] - rgb[..., 0]) + 6) / 30.0, 0, 1)
    greenish = cv2.GaussianBlur(greenish.astype(np.float32), (0, 0), 1.0)
    lab[..., 1] = 128 + (lab[..., 1] - 128) * (1 + 0.28 * greenish)
    lab[..., 2] = 128 + (lab[..., 2] - 128) * (1 + 0.18 * greenish)
    out_rgb = cv2.cvtColor(np.clip(lab, 0, 255).astype(np.uint8), cv2.COLOR_LAB2RGB)
    a = cv2.GaussianBlur(a.astype(np.float32), (0, 0), 0.7)   # 키운 뒤 계단져 보이는 가장자리를 부드럽게
    rgba = np.dstack([out_rgb[..., ::-1], np.clip(a * 255, 0, 255).astype(np.uint8)])
    return rgba


def main():
    hs = heights()
    preview = sys.argv[1] if len(sys.argv) > 1 else None
    for i in range(len(hs)):
        name = f"olive_stage_{i:02d}.webp"
        rgba = enhance(os.path.join(SRC, name), hs[i] * XXHDPI)
        cv2.imwrite(os.path.join(OUT, name), rgba, [cv2.IMWRITE_WEBP_QUALITY, 92])
        print(name, rgba.shape[1], "x", rgba.shape[0], os.path.getsize(os.path.join(OUT, name)) // 1024, "KB")
        if preview:
            os.makedirs(preview, exist_ok=True)
            bg = np.full(rgba.shape[:2] + (3,), (244, 242, 238), np.float32)
            al = rgba[..., 3:4] / 255.0
            comp = bg * (1 - al) + rgba[..., :3].astype(np.float32) * al
            cv2.imwrite(os.path.join(preview, name.replace(".webp", ".png")), comp.astype(np.uint8))


if __name__ == "__main__":
    main()
