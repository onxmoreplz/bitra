#!/usr/bin/env python3
"""앱에 넣는 글꼴을 필요한 글자만 남겨 줄인다 (2026-12-09).

원본(모두 SIL OFL 1.1):
  Pretendard  https://github.com/orioncactus/pretendard  (packages/pretendard/dist/public/static/*.otf)
  마루부리    https://github.com/fonts-archive/MaruBuri  (MaruBuri-SemiBold.ttf, MaruBuri-Bold.ttf, 네이버 나눔 글꼴)
  고운돋움    https://github.com/google/fonts  (ofl/gowundodum/GowunDodum-Regular.ttf) — 다이어리 본문 (2026-12-12)
  Shippori Mincho  https://github.com/google/fonts  (ofl/shipporimincho/ShipporiMincho-SemiBold.ttf) — 일본어 제목 (2026-12-29)
  Noto Serif SC·TC https://github.com/google/fonts  (ofl/notoserifsc, ofl/notoseriftc 의 [wght].ttf) — 중국어 제목 (2026-12-29)
  Pretendard JP    https://github.com/orioncactus/pretendard  (packages/pretendard-jp/dist/public/static/*.otf) — 일본어 화면 글 (2026-12-29)
일본어·중국어 글꼴은 `font-ja`, `font-zh`, `font-b+zh+Hant` 에 한국어 글꼴과 **같은 이름**으로 둔다. 코드는 그대로이고 기기 언어가 고른다.
Play 는 언어마다 나눠 내려 주므로 다른 언어를 쓰는 사람의 다운로드는 커지지 않는다. 사용법은 `--cjk`.
남기는 글자: 원본의 한글 음절 11,172자와 기호 모두 (2026-12-23). 전에는 완성형 2,350자(KS X 1001)만 남겨, 습관 이름·일기·메모·일정에
사용자가 적은 "꿧" 같은 음절만 기기 글꼴로 보였다. 이모지·한자처럼 원본에 없는 글자는 기기 글꼴로 대신 그려진다.
마루부리 원본은 음절 11,172자가 목록에는 다 있지만 6,806자는 그림이 비어 있다. 그대로 두면 빈칸으로 보이므로 빼서 기기 글꼴이 그리게 한다.
Pretendard 는 숫자 폭을 맞추는 tnum 기능을 남긴다 (시간·구슬 수가 흔들리지 않게).

사용: python3 scripts/fonts/subset_fonts.py <원본 글꼴을 둔 폴더> [--cjk]   (저장소 루트에서. fonttools, brotli 필요. --cjk 는 일본어·중국어만)
"""
import os
import sys

from fontTools import subset
from fontTools.pens.boundsPen import ControlBoundsPen
from fontTools.ttLib import TTFont
from fontTools.varLib import instancer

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


RES = os.path.join(ROOT, "core/designsystem/src/main/res")
LATIN = set(range(0x20, 0x250)) | set(range(0x2010, 0x2070)) | set(range(0x20A0, 0x20C0)) | set(range(0x2190, 0x2200))
CJK_MARKS = set(range(0x3000, 0x3100)) | set(range(0xFF00, 0xFFF0))


def encodable(codec, lead=(0x00, 0xFF)):
    """옛 문자 집합에 든 두 바이트 글자. [lead] 는 앞 바이트의 범위다 (Big5 는 자주 쓰는 5,401자만 담는다)."""
    found = set()
    for code in list(range(0x2E80, 0xD800)) + list(range(0xF900, 0xFFFF)):
        try:
            raw = chr(code).encode(codec)
        except UnicodeEncodeError:
            continue
        if len(raw) > 1 and lead[0] <= raw[0] <= lead[1]:
            found.add(code)
    return found


def even_metrics(font):
    """한 줄의 높이를 마루부리와 맞춘다. 원본은 글 상자가 1.4em 이라 같은 화면에서 글이 아래로 밀린다. 한자는 위로 0.88em 까지 온다."""
    em = font["head"].unitsPerEm
    top, bottom = round(em * 0.88), -round(em * MARU_DESCENT)
    font["hhea"].ascent = font["OS/2"].sTypoAscender = top
    font["hhea"].descent = font["OS/2"].sTypoDescender = bottom
    font["hhea"].lineGap = font["OS/2"].sTypoLineGap = 0


def save_only(src, folder, name, codes, features, weight=None, adjust=None):
    """[codes] 만 남겨 언어 폴더에 [name] 으로 둔다. [weight] 는 가변 글꼴에서 굳힐 굵기."""
    font = TTFont(src)
    if weight:
        font = instancer.instantiateVariableFont(font, {"wght": weight})
    opts = subset.Options()
    opts.layout_features = features
    opts.name_IDs = [0, 1, 2, 3, 4, 5, 6, 13, 14]
    opts.notdef_outline = True
    opts.glyph_names = False
    sub = subset.Subsetter(opts)
    sub.populate(unicodes=sorted(codes & set(font.getBestCmap())))
    sub.subset(font)
    if adjust:
        adjust(font)
    os.makedirs(os.path.join(RES, folder), exist_ok=True)
    dst = os.path.join(RES, folder, name)
    font.save(dst)
    print(f"{folder}/{name}: {os.path.getsize(dst) // 1024} KB")


# 굵은 제목(12dp 습관 이름)도 SemiBold 하나로 쓴다: 굵기마다 3MB 를 더 담지 않으려고
BOLD_ALIAS = """<?xml version="1.0" encoding="utf-8"?>
<!-- scripts/fonts/subset_fonts.py 가 만든다: 이 언어는 굵은 제목도 SemiBold 글꼴로 그린다 -->
<font-family xmlns:android="http://schemas.android.com/apk/res/android">
    <font
        android:font="@font/maruburi_semibold"
        android:fontStyle="normal"
        android:fontWeight="700" />
</font-family>
"""


def cjk(folder):
    serif = ["kern", "ccmp", "locl"]
    sans = ["tnum", "kern", "ccmp", "locl"]
    japanese = LATIN | CJK_MARKS | encodable("shift_jis")
    save_only(os.path.join(folder, "ShipporiMincho-SemiBold.ttf"), "font-ja", "maruburi_semibold.ttf", japanese, serif, adjust=even_metrics)
    for name, place, chars in (
        ("NotoSerifSC[wght].ttf", "font-zh", encodable("gb2312")),
        ("NotoSerifTC[wght].ttf", "font-b+zh+Hant", encodable("big5", lead=(0xA1, 0xC6))),
    ):
        save_only(os.path.join(folder, name), place, "maruburi_semibold.ttf", LATIN | CJK_MARKS | chars, serif, 600, even_metrics)
    for weight in ("Regular", "Medium", "SemiBold"):
        name = f"pretendard_{weight.lower()}.otf"
        save_only(os.path.join(folder, f"PretendardJP-{weight}.otf"), "font-ja", name, japanese, sans)
        # 중국어 화면 글은 기기 글꼴(Noto Sans CJK)이 그린다. 문장부호까지 기기에 맡겨 한 글꼴로 보이게 라틴 글자만 남긴다
        for place in ("font-zh", "font-b+zh+Hant"):
            save_only(os.path.join(folder, f"Pretendard-{weight}.otf"), place, name, LATIN, sans)
    # 다이어리 본문: 고운돋움에는 가나·한자가 없다. 문장부호만 고운돋움으로 섞이지 않게 라틴 글자만 남긴다
    for place in ("font-ja", "font-zh", "font-b+zh+Hant"):
        save_only(os.path.join(folder, "GowunDodum-Regular.ttf"), place, "gowun_dodum_regular.ttf", LATIN, serif)
        with open(os.path.join(RES, place, "maruburi_bold.xml"), "w", encoding="utf-8") as alias:
            alias.write(BOLD_ALIAS)


def main():
    folder = sys.argv[1]
    if "--cjk" in sys.argv:
        cjk(folder)
        return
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
