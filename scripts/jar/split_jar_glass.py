#!/usr/bin/env python3
"""jar_glass.webp 를 구슬 뒤(back)·앞(front) 두 장으로 나눈다. 저장소 루트에서 실행한다.

구슬이 없는 곳에서는 두 장을 겹치면 원본과 같고, 구슬이 있는 곳에서는 옅은 앞 유리만 남아
바닥 안쪽 테가 구슬을 가리지 않는다. 병 옆벽은 모두 앞에 남긴다 (2026-12-14)."""
from pathlib import Path

import numpy as np
from PIL import Image

RES = Path("core/jarscene/src/main/res/drawable-nodpi")
CLEAR = 0.88  # 구슬 앞에서 덜어내는 유리의 비율
WALL_KEEP, WALL_FADE = 30, 16  # 윤곽에서 이만큼은 옆벽이라 그대로 두고, 이 폭에 걸쳐 바꾼다

glass = Image.open(RES / "jar_glass.webp").convert("RGBA")
alpha = np.array(glass.getchannel("A"), dtype=np.float32) / 255
inside = np.zeros_like(alpha)
x = np.arange(glass.width)
for y in range(glass.height):
    xs = np.where(alpha[y] > 40 / 255)[0]
    if len(xs):
        depth = np.minimum(x - xs.min(), xs.max() - x)
        inside[y] = np.clip((depth - WALL_KEEP) / WALL_FADE, 0, 1)

front = alpha * (1 - CLEAR * inside)
back = (alpha - front) / np.maximum(1 - front, 1e-6)
for name, layer in (("jar_glass_front", front), ("jar_glass_back", back)):
    result = glass.copy()
    result.putalpha(Image.fromarray(np.rint(np.clip(layer, 0, 1) * 255).astype(np.uint8)))
    result.save(RES / f"{name}.webp", lossless=True, method=6)
