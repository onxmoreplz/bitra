"""올리브나무 성장 현황에 늘어놓는 작은 나무 일곱 그루를 한 장으로 만든다 (2026-12-26): olive_timeline.webp.

olive_stage_*.webp 에서 이름이 바뀌는 단계(OliveStatus.kt 의 STAGE_NAMES)만 골라 줄인다. 칸 하나 52×64dp, 1dp = 3px, 나무 밑동은 칸 아래 가운데.
올리브 그림을 다시 만들면 이 스크립트도 다시 돌린다.

    python3 scripts/olive/make_olive_timeline.py
"""
import os

import cv2
import numpy as np

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
STAGES = os.path.join(ROOT, "core/designsystem/src/main/res/drawable-nodpi")
OUT = os.path.join(ROOT, "feature/habit-list/src/main/res/drawable-nodpi/olive_timeline.webp")
NAMED, HEIGHTS = (0, 3, 6, 9, 12, 16, 20), (30, 35, 40, 45, 50, 56, 63)
CELL_W, CELL_H, PX = 52, 64, 3

strip = np.zeros((CELL_H * PX, CELL_W * PX * len(NAMED), 4), np.float32)
for i, (stage, tall) in enumerate(zip(NAMED, HEIGHTS)):
    img = cv2.imread(os.path.join(STAGES, f"olive_stage_{stage:02d}.webp"), cv2.IMREAD_UNCHANGED).astype(np.float32)
    img[..., :3] *= img[..., 3:] / 255                      # 투명한 곳의 검정이 번지지 않게 알파를 곱해 줄인다
    h = tall * PX
    img = cv2.resize(img, (round(img.shape[1] * h / img.shape[0]), h), interpolation=cv2.INTER_AREA)
    x = CELL_W * PX * i + (CELL_W * PX - img.shape[1]) // 2
    strip[-h:, x:x + img.shape[1]] = img
strip[..., :3] /= np.maximum(strip[..., 3:], 1) / 255
cv2.imwrite(OUT, np.clip(strip, 0, 255).astype(np.uint8), [cv2.IMWRITE_WEBP_QUALITY, 92])
print(strip.shape, os.path.getsize(OUT) // 1024, "KB")
