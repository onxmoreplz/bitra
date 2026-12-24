#!/usr/bin/env python3
"""앱에 넣는 글꼴을 필요한 글자만 남겨 줄인다 (2026-12-09).

원본(모두 SIL OFL 1.1):
  Pretendard  https://github.com/orioncactus/pretendard  (packages/pretendard/dist/public/static/*.otf)
  마루부리    https://github.com/fonts-archive/MaruBuri  (MaruBuri-SemiBold.ttf, MaruBuri-Bold.ttf, 네이버 나눔 글꼴)
  고운돋움    https://github.com/google/fonts  (ofl/gowundodum/GowunDodum-Regular.ttf) — 다이어리 본문 (2026-12-12)
남기는 글자: 원본의 한글 음절 11,172자와 기호 모두 (2026-12-23). 전에는 완성형 2,350자(KS X 1001)만 남겨, 습관 이름·일기·메모·일정에
사용자가 적은 "꿧" 같은 음절만 기기 글꼴로 보였다. 이모지·한자처럼 원본에 없는 글자는 기기 글꼴로 대신 그려진다.
마루부리 원본은 음절 11,172자가 목록에는 다 있지만 6,806자는 그림이 비어 있다. 그대로 두면 빈칸으로 보이므로 빼서 기기 글꼴이 그리게 한다.
Pretendard 는 숫자 폭을 맞추는 tnum 기능을 남긴다 (시간·구슬 수가 흔들리지 않게).

사용: python3 scripts/fonts/subset_fonts.py <원본 글꼴을 둔 폴더>   (저장소 루트에서. fonttools, brotli 필요)
"""
import os
import sys

from fontTools import subset
from fontTools.pens.boundsPen import ControlBoundsPen
from fontTools.ttLib import TTFont

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
OUT = os.path.join(ROOT, "core/designsystem/src/main/res/font")


# 기기가 컬러 이모지로 그리는 글자 (Unicode Emoji_Presentation 가운데 U+FFFF 이하). 글꼴에 있으면 흑백으로 바뀌어 뺀다
EMOJI = (
    {0x23F0, 0x23F3, 0x267F, 0x2693, 0x26A1, 0x26CE, 0x26D4, 0x26EA, 0x26F5, 0x26FA, 0x26FD, 0x2705, 0x2728, 0x274C, 0x274E}
    | {0x2757, 0x27B0, 0x27BF, 0x2B50, 0x2B55, 0x231A, 0x231B, 0x25FD, 0x25FE, 0x2614, 0x2615, 0x26AA, 0x26AB}
    | {0x26BD, 0x26BE, 0x26C4, 0x26C5, 0x26F2, 0x26F3, 0x270A, 0x270B, 0x2B1B, 0x2B1C}
    | set(range(0x23E9, 0x23ED)) | set(range(0x2648, 0x2654)) | set(range(0x2753, 0x2756)) | set(range(0x2795, 0x2798))
)


def blank_syllables(font):
    """목록에는 있는데 그림이 빈 한글 음절."""
    glyphs, blank = font.getGlyphSet(), set()
    for code, name in font.getBestCmap().items():
        if 0xAC00 <= code <= 0xD7A3:
            pen = ControlBoundsPen(glyphs)
            glyphs[name].draw(pen)
            if pen.bounds is None:
                blank.add(code)
    return blank


def wanted(src):
    """원본의 글자 전부 (이모지와 U+FFFF 를 넘는 글자, 그림이 빈 음절은 뺀다). 한글 음절이 하나라도 없으면 멈춘다."""
    font = TTFont(src)
    codes = {c for c in font.getBestCmap() if c <= 0xFFFF} - EMOJI
    missing = [c for c in range(0xAC00, 0xD7A4) if c not in codes]
    if missing:
        raise SystemExit(f"{os.path.basename(src)}: 한글 음절 {len(missing)}자가 원본에 없다")
    blank = blank_syllables(font)
    if blank:
        print(f"{os.path.basename(src)}: 그림이 빈 음절 {len(blank)}자를 뺀다 (기기 글꼴이 그린다)")
    return codes - blank


def deepen_descent(font):
    """
    마루부리는 글자 아래쪽 높이를 0.2em 으로 적어 두었는데 g·j·p·q·y·Q 는 0.285em 까지 내려간다. Compose 는 말줄임된 글을
    적힌 높이에서 잘라, 영어 이름이 길면 꼬리가 잘렸다 (2026-12-24). 실제 꼬리 길이로 고쳐 적는다. 글자 그림과 밑선은 그대로다.
    """
    depth = -round(font["head"].unitsPerEm * MARU_DESCENT)
    font["hhea"].descent = depth
    font["OS/2"].sTypoDescender = depth


MARU_DESCENT = 0.29


def run(src, dst, features, adjust=None):
    opts = subset.Options()
    opts.layout_features = features
    opts.name_IDs = [0, 1, 2, 3, 4, 5, 6, 13, 14]
    opts.notdef_outline = True
    opts.glyph_names = False
    font = subset.load_font(src, opts)
    sub = subset.Subsetter(opts)
    sub.populate(unicodes=sorted(wanted(src)))
    sub.subset(font)
    if adjust:
        adjust(font)
    subset.save_font(font, dst, opts)
    print(f"{os.path.basename(dst)}: {os.path.getsize(dst) // 1024} KB")


def main():
    folder = sys.argv[1]
    os.makedirs(OUT, exist_ok=True)
    for weight in ("Regular", "Medium", "SemiBold"):
        run(os.path.join(folder, f"Pretendard-{weight}.otf"), os.path.join(OUT, f"pretendard_{weight.lower()}.otf"),
            ["tnum", "kern", "ccmp", "locl"])
    run(os.path.join(folder, "MaruBuri-SemiBold.ttf"), os.path.join(OUT, "maruburi_semibold.ttf"),
        ["kern", "ccmp", "locl"], deepen_descent)
    bold = os.path.join(folder, "MaruBuri-Bold.ttf")  # 습관 이름용 굵은 글씨 (2026-12-17)
    if os.path.exists(bold):
        run(bold, os.path.join(OUT, "maruburi_bold.ttf"), ["kern", "ccmp", "locl"], deepen_descent)
    gowun = os.path.join(folder, "GowunDodum-Regular.ttf")
    if os.path.exists(gowun):
        run(gowun, os.path.join(OUT, "gowun_dodum_regular.ttf"), ["kern", "ccmp", "locl"])


if __name__ == "__main__":
    main()
