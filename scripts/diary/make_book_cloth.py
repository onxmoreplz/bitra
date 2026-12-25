"""펼친 노트 그림에서 표지 천만 떼어 무채색으로 만든다 (2026-12-25): diary_book_cloth.webp, diary_book_spread_cloth.webp (펼친 화면).

표지 색은 해마다 다르다. 앱이 이 그림을 그해 색(DiaryCover.cloth)으로 물들여 diary_book_page.webp 위에 겹치므로,
해마다 노트 그림을 따로 두지 않아도 된다. render_diary_desk.py 로 노트를 다시 찍으면 이 스크립트도 다시 돌린다.

    python3 scripts/diary/make_book_cloth.py
"""
import os

import cv2
import numpy as np

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "feature/diary/src/main/res/drawable-nodpi")

for name in ("diary_book_page", "diary_book_spread"):
    page = cv2.imread(os.path.join(OUT, f"{name}.webp"), -1).astype(np.float32)
    b, g, r, a = [page[..., i] for i in range(4)]
    # 종이는 거의 무채색이고 표지만 짙은 갈색이라, 채도와 밝기로 가른다
    brown = np.clip(((r - b) / np.maximum(r, 1) - 0.28) / 0.16, 0, 1) * np.clip((150 - r) / 30, 0, 1)
    mask = cv2.GaussianBlur(brown * (a > 200), (0, 0), 0.8) * (a / 255)
    light = 0.299 * r + 0.587 * g + 0.114 * b
    top = np.percentile(light[mask > 0.9], 90)
    grey = np.clip(light / top, 0, 1) * 255
    cloth = np.dstack([grey, grey, grey, mask * 255]).astype(np.uint8)
    path = os.path.join(OUT, "diary_book_cloth.webp" if name == "diary_book_page" else f"{name}_cloth.webp")
    cv2.imwrite(path, cloth, [cv2.IMWRITE_WEBP_QUALITY, 90])
    print(os.path.basename(path), cloth.shape, os.path.getsize(path) // 1024, "KB")
