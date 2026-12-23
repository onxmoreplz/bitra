#!/usr/bin/env python3
"""앱에 넣는 글꼴을 필요한 글자만 남겨 줄인다 (2026-12-09).

원본(모두 SIL OFL 1.1):
  Pretendard  https://github.com/orioncactus/pretendard  (packages/pretendard/dist/public/static/*.otf)
  마루부리    https://github.com/fonts-archive/MaruBuri  (MaruBuri-SemiBold.ttf, MaruBuri-Bold.ttf, 네이버 나눔 글꼴)
  고운돋움    https://github.com/google/fonts  (ofl/gowundodum/GowunDodum-Regular.ttf) — 다이어리 본문 (2026-12-12)
남기는 글자: 영문·숫자·기호, 완성형 한글 2,350자(KS X 1001), 호환 자모. 그 밖의 글자(드문 한글 음절 등)는 기기 기본 글꼴로 대신 그려진다.
고운돋움만은 원본의 글자를 모두 남긴다 (2026-12-23). 일기·구슬 메모는 사용자가 무엇이든 적는 글이라 "꿧" 같은 음절만 다른 글꼴로 보였다.
Pretendard 는 숫자 폭을 맞추는 tnum 기능을 남긴다 (시간·구슬 수가 흔들리지 않게).

사용: python3 scripts/fonts/subset_fonts.py <원본 글꼴을 둔 폴더>   (저장소 루트에서. fonttools, brotli 필요)
"""
import os
import sys

from fontTools import subset
from fontTools.ttLib import TTFont

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
OUT = os.path.join(ROOT, "core/designsystem/src/main/res/font")


def wanted():
    chars = {chr(c) for c in range(0x20, 0x7F)} | {chr(c) for c in range(0xA0, 0x100)}
    chars |= set("‘’“”–—…•·←→↑↓×÷✓✕○●′″₩€")
    chars |= {chr(c) for c in range(0x3131, 0x3164)}
    for lead in range(0xB0, 0xC9):
        for trail in range(0xA1, 0xFF):
            try:
                chars.add(bytes([lead, trail]).decode("euc-kr"))
            except UnicodeDecodeError:
                pass
    return chars


def everything(src):
    """원본의 모든 글자. 기기가 컬러 이모지로 그리는 글자(❌)는 흑백으로 바뀌지 않게 뺀다."""
    chars = {chr(c) for c in TTFont(src).getBestCmap()} - {"\u274c"}
    missing = [c for c in range(0xAC00, 0xD7A4) if chr(c) not in chars]
    if missing:
        raise SystemExit(f"{os.path.basename(src)}: 한글 음절 {len(missing)}자가 원본에 없다")
    return chars


def run(src, dst, features, chars=None):
    opts = subset.Options()
    opts.layout_features = features
    opts.name_IDs = [0, 1, 2, 3, 4, 5, 6, 13, 14]
    opts.notdef_outline = True
    opts.glyph_names = False
    font = subset.load_font(src, opts)
    sub = subset.Subsetter(opts)
    sub.populate(text="".join(sorted(chars or wanted())))
    sub.subset(font)
    subset.save_font(font, dst, opts)
    print(f"{os.path.basename(dst)}: {os.path.getsize(dst) // 1024} KB")


def main():
    folder = sys.argv[1]
    os.makedirs(OUT, exist_ok=True)
    for weight in ("Regular", "Medium", "SemiBold"):
        run(os.path.join(folder, f"Pretendard-{weight}.otf"), os.path.join(OUT, f"pretendard_{weight.lower()}.otf"),
            ["tnum", "kern", "ccmp", "locl"])
    run(os.path.join(folder, "MaruBuri-SemiBold.ttf"), os.path.join(OUT, "maruburi_semibold.ttf"), ["kern", "ccmp", "locl"])
    bold = os.path.join(folder, "MaruBuri-Bold.ttf")  # 습관 이름용 굵은 글씨 (2026-12-17)
    if os.path.exists(bold):
        run(bold, os.path.join(OUT, "maruburi_bold.ttf"), ["kern", "ccmp", "locl"])
    gowun = os.path.join(folder, "GowunDodum-Regular.ttf")
    if os.path.exists(gowun):
        run(gowun, os.path.join(OUT, "gowun_dodum_regular.ttf"), ["kern", "ccmp", "locl"], everything(gowun))


if __name__ == "__main__":
    main()
