#!/usr/bin/env python3
"""병 그림의 각진 밑 모서리를 둥글린다 (2026-12-22). 바닥 가까운 줄을 가운데로 조금씩 좁혀 유리 테두리 선이 끊기지 않게 한다.

한 번만 실행하고, 이어서 scripts/jar/split_jar_glass.py 를 다시 실행한다. 저장소 루트에서 실행한다.
"""
from pathlib import Path

import cv2
import numpy as np

PATH = Path("core/jarscene/src/main/res/drawable-nodpi/jar_glass.webp")
CENTER, TOP, BOTTOM, CUT = 320.0, 908.0, 970.0, 26.0   # 이 줄부터 시작해 BOTTOM 에서 반지름 CUT px 만큼 좁아진다
HALF = 251.0

glass = cv2.imread(str(PATH), cv2.IMREAD_UNCHANGED).astype(np.float32)
glass[..., :3] *= glass[..., 3:4] / 255
h, w = glass.shape[:2]
ys, xs = np.mgrid[0:h, 0:w].astype(np.float32)
t = np.clip((ys - TOP) / (BOTTOM - TOP), 0, 1)
shrink = 1 - CUT * (1 - np.sqrt(1 - t * t)) / HALF
out = cv2.remap(glass, CENTER + (xs - CENTER) / shrink, ys, cv2.INTER_CUBIC, borderValue=(0, 0, 0, 0))
out[..., :3] /= np.maximum(out[..., 3:4] / 255, 1e-3)
cv2.imwrite(str(PATH), np.clip(out, 0, 255).astype(np.uint8), [cv2.IMWRITE_WEBP_QUALITY, 101])
