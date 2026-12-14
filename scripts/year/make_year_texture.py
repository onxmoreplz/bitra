"""한 해 보기 판의 밝은 물푸레(애시) 나무 그림을 만든다 (2026-12-11, 시안 "연 보기").

세로 결의 밝고 차분한 판이다 (2026-12-11 물결 결은 어수선해 곧은 세로 결로 되돌리고 색은 아주 조금 진하게). 월 보기 판(오크)과 같은 방식으로 만들되 대비를 낮췄다.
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

# 2026-12-14: 월 보기 판(내추럴 오크)과 같은 색·결로 맞췄다 (사용자 요청)
ASH_BASE = month.BOARD_BASE
ASH_DARK = month.BOARD_DARK


def main():
    month.save(
        month.oak(1484, 700, seed=71, rings=3.5, base=ASH_BASE, dark=ASH_DARK, contrast=0.6),
        "year_ash_board.webp",
        rotate=True,
    )


if __name__ == "__main__":
    main()
