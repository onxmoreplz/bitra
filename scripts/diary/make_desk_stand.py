"""탁상 달력의 오크 받침 그림을 만든다 (2026-12-21 시안 "일기 작성").

가로로 긴 오크 토막의 앞면·윗면과 바닥에 드리운 그림자를 한 장(1200x300, 투명 바탕)에 담는다.
- 결: 앞면은 가로 결(긴 잡음 + 나이테 물결 + 잔 기공), 윗면은 더 밝고 결이 이어진다.
- 모서리: 윗 모서리·좌우 모서리에 작은 모따기 하이라이트, 아랫 모서리는 어둡게(빛은 왼쪽 위).
- 그림자: 접촉 그림자(촘촘·진함) + 오른쪽 아래로 번지는 넓은 그늘 두 겹.
카드가 끼이는 홈은 윗면 뒤쪽의 가는 어두운 줄로 나타낸다.
결과: feature/diary/src/main/res/drawable-nodpi/diary_desk_stand.webp
실행: python3 scripts/diary/make_desk_stand.py
"""
import os

import cv2
import numpy as np
from PIL import Image

OUT = os.path.join(
    os.path.dirname(__file__), "..", "..", "feature", "diary", "src", "main", "res", "drawable-nodpi", "diary_desk_stand.webp"
)
W, H = 1200, 300
BLOCK_X0, BLOCK_X1 = 70, 1110
TOP_Y0, TOP_Y1 = 46, 84  # 윗면 (뒤 → 앞)
FRONT_Y0, FRONT_Y1 = 84, 214  # 앞면
CORNER = 7

LIGHT = np.array([233.0, 211.0, 177.0])
DARK = np.array([196.0, 163.0, 122.0])


def smooth_noise(shape, sigma_long, sigma_cross, rng):
    h, w = shape
    noise = rng.standard_normal((h, w))
    fy = np.fft.fftfreq(h)[:, None]
    fx = np.fft.fftfreq(w)[None, :]
    gauss = np.exp(-2 * (np.pi ** 2) * ((fy * sigma_cross) ** 2 + (fx * sigma_long) ** 2))
    out = np.fft.ifft2(np.fft.fft2(noise) * gauss).real
    return (out - out.mean()) / (out.std() + 1e-9)


def wood(width, height, seed, rings, contrast):
    rng = np.random.default_rng(seed)
    yy = np.linspace(0, 1, height)[:, None] * np.ones((1, width))
    warp = smooth_noise((height, width), width / 5, height / 2.5, rng)
    ring = (np.sin((yy * rings + warp * 0.4) * 2 * np.pi) + 1) / 2
    fiber = smooth_noise((height, width), width / 2.2, 0.7, rng)
    pore = smooth_noise((height, width), 10, 0.5, rng)
    streak = smooth_noise((height, width), width / 1.5, 2.2, rng)
    tone = 0.38 * ring + 0.26 * np.clip(fiber * 0.5 + 0.5, 0, 1) + 0.18 * np.clip(pore * 0.5 + 0.5, 0, 1)
    tone += 0.18 * np.clip(streak * 0.5 + 0.5, 0, 1)
    tone = np.clip(tone, 0, 1)[..., None]
    img = LIGHT * (1 - tone * contrast) + DARK * (tone * contrast)
    # 아주 가는 어두운 결선 몇 줄
    lines = (smooth_noise((height, width), width / 1.2, 0.35, rng) > 1.9).astype(np.float32)[..., None]
    img = img * (1 - 0.16 * lines)
    return img


def rounded_mask(x0, y0, x1, y1, r):
    mask = np.zeros((H, W), np.uint8)
    cv2.rectangle(mask, (x0 + r, y0), (x1 - r, y1), 255, -1)
    cv2.rectangle(mask, (x0, y0 + r), (x1, y1 - r), 255, -1)
    for cx, cy in ((x0 + r, y0 + r), (x1 - r, y0 + r), (x0 + r, y1 - r), (x1 - r, y1 - r)):
        cv2.circle(mask, (cx, cy), r, 255, -1, cv2.LINE_AA)
    return cv2.GaussianBlur(mask, (0, 0), 0.8).astype(np.float32) / 255.0


def main():
    canvas = np.zeros((H, W, 4), np.float32)

    block = rounded_mask(BLOCK_X0, TOP_Y0, BLOCK_X1, FRONT_Y1, CORNER)

    # --- 그림자 (블록보다 먼저, 알파만) ---
    shadow = np.zeros((H, W), np.float32)
    contact = np.zeros((H, W), np.uint8)
    cv2.rectangle(contact, (BLOCK_X0 + 6, FRONT_Y1 - 6), (BLOCK_X1 - 2, FRONT_Y1 + 10), 255, -1)
    shadow += cv2.GaussianBlur(contact, (0, 0), 5).astype(np.float32) / 255.0 * 0.55
    wide = np.zeros((H, W), np.uint8)
    cv2.rectangle(wide, (BLOCK_X0 + 40, FRONT_Y1 - 10), (BLOCK_X1 + 24, FRONT_Y1 + 26), 255, -1)
    shadow += cv2.GaussianBlur(wide, (0, 0), 16).astype(np.float32) / 255.0 * 0.30
    shadow = np.clip(shadow, 0, 0.8) * (1 - block)
    canvas[..., 3] = shadow
    canvas[..., :3] = np.array([40.0, 28.0, 18.0])

    # --- 앞면 + 윗면 나무 ---
    front = wood(W, FRONT_Y1 - FRONT_Y0, seed=5, rings=2.6, contrast=0.85)
    top = wood(W, TOP_Y1 - TOP_Y0, seed=9, rings=1.4, contrast=0.7) * 1.05 + 6
    wood_img = np.zeros((H, W, 3), np.float32)
    wood_img[FRONT_Y0:FRONT_Y1] = front
    wood_img[TOP_Y0:TOP_Y1] = np.clip(top, 0, 255)

    # 앞면: 위에서 아래로 살짝 어두워지는 명암, 왼쪽이 밝고 오른쪽이 어둡다
    yy = np.linspace(0, 1, H)[:, None]
    xx = np.linspace(0, 1, W)[None, :]
    shade = 1.0 - 0.12 * np.clip((yy * H - FRONT_Y0) / (FRONT_Y1 - FRONT_Y0), 0, 1) - 0.05 * xx
    wood_img[FRONT_Y0:FRONT_Y1] *= shade[FRONT_Y0:FRONT_Y1, :, None]

    # 윗면과 앞면의 경계: 밝은 모따기 선, 윗면 뒤쪽 홈(어두운 줄)
    wood_img[TOP_Y1 - 2:TOP_Y1 + 1] = np.clip(wood_img[TOP_Y1 - 2:TOP_Y1 + 1] * 1.10 + 10, 0, 255)
    wood_img[TOP_Y1 + 1:TOP_Y1 + 3] *= 0.86
    groove = np.zeros((H, W), np.float32)
    cv2.line(groove, (BLOCK_X0 + 14, TOP_Y0 + 11), (BLOCK_X1 - 14, TOP_Y0 + 11), 1.0, 3, cv2.LINE_AA)
    groove = cv2.GaussianBlur(groove, (0, 0), 1.2)
    wood_img *= (1 - 0.55 * groove)[..., None]
    # 홈 바로 앞의 밝은 입술
    lip = np.zeros((H, W), np.float32)
    cv2.line(lip, (BLOCK_X0 + 14, TOP_Y0 + 15), (BLOCK_X1 - 14, TOP_Y0 + 15), 1.0, 2, cv2.LINE_AA)
    lip = cv2.GaussianBlur(lip, (0, 0), 1.0)
    wood_img = np.clip(wood_img + 22 * lip[..., None], 0, 255)

    # 가장자리: 둥근 모서리 안쪽으로 어두워지는 띠(두께감) + 왼쪽 위 하이라이트
    inner = cv2.GaussianBlur(block, (0, 0), 7)
    edge_dark = np.clip(1.0 - inner, 0, 1) * block
    wood_img *= (1 - 0.40 * edge_dark)[..., None]
    left_edge = np.clip(1.0 - (np.arange(W)[None, :] - BLOCK_X0) / 24.0, 0, 1) * block
    wood_img = np.clip(wood_img + 20 * left_edge[..., None], 0, 255)
    bottom_edge = np.clip(1.0 - (FRONT_Y1 - np.arange(H)[:, None]) / 14.0, 0, 1) * block
    wood_img *= (1 - 0.22 * bottom_edge)[..., None]
    top_edge = np.clip(1.0 - (np.arange(H)[:, None] - TOP_Y0) / 5.0, 0, 1) * block
    wood_img = np.clip(wood_img + 26 * top_edge[..., None], 0, 255)

    # 미세 입자 잡음
    grain = np.random.default_rng(3).standard_normal((H, W)).astype(np.float32) * 2.2
    wood_img = np.clip(wood_img + grain[..., None], 0, 255)

    # 합성 (블록 알파로)
    a = block[..., None]
    out_rgb = wood_img * a + canvas[..., :3] * (1 - a)
    out_a = np.clip(block + canvas[..., 3] * (1 - block), 0, 1)
    rgba = np.dstack([out_rgb, out_a * 255]).clip(0, 255).astype(np.uint8)
    Image.fromarray(rgba, "RGBA").save(OUT, "WEBP", quality=92, method=6)
    print("wrote", os.path.abspath(OUT))


if __name__ == "__main__":
    main()
