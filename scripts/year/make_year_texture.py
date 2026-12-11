"""한 해 보기 판의 밝은 물푸레(애시) 나무 그림을 만든다 (2026-12-11, 시안 "연 보기").

세로 결의 아주 밝고 차분한 판이다. 월 보기 판(오크)과 같은 방식으로 만들되 대비를 낮췄다.
결과는 feature/habit-detail/src/main/res/drawable-nodpi/year_ash_board.webp (700x1484, 판 비율 350:742).
실행: python3 scripts/year/make_year_texture.py
"""
import importlib.util
import os

import numpy as np

HERE = os.path.dirname(__file__)
spec = importlib.util.spec_from_file_location("month_textures", os.path.join(HERE, "..", "month", "make_month_textures.py"))
month = importlib.util.module_from_spec(spec)
spec.loader.exec_module(month)

ASH_BASE = np.array([243.0, 233.0, 214.0])
ASH_DARK = np.array([212.0, 194.0, 163.0])


def main():
    month.save(
        month.oak(1484, 700, seed=113, rings=7.0, base=ASH_BASE, dark=ASH_DARK, contrast=0.8),
        "year_ash_board.webp",
        rotate=True,
    )


if __name__ == "__main__":
    main()
