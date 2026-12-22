#!/usr/bin/env python3
"""구슬이 뒤 구슬에 드리우는 부드러운 그림자 그림(bead_shadow.webp)을 만든다 (2026-12-22). 저장소 루트에서 실행한다.

구슬 반지름의 [REACH] 배까지 번지고, 한 장을 모든 구슬이 나눠 쓴다.
"""
import cv2
import numpy as np

SIZE, REACH, PEAK = 96, 1.4, 0.62
ys, xs = np.mgrid[0:SIZE, 0:SIZE].astype(np.float32)
r = np.hypot(xs - (SIZE - 1) / 2, ys - (SIZE - 1) / 2) / (SIZE / 2) * REACH
fall = np.clip((REACH - r) / (REACH - 0.80), 0, 1)
alpha = PEAK * fall * fall * (3 - 2 * fall)
image = np.dstack([np.zeros((SIZE, SIZE, 3), np.uint8), (alpha * 255).astype(np.uint8)])
cv2.imwrite("core/jarscene/src/main/res/drawable-nodpi/bead_shadow.webp", image, [cv2.IMWRITE_WEBP_QUALITY, 101])
