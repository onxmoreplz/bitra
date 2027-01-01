"""고른 날의 숫자에 쓰는 굵은 Fraunces 를 만든다 (core/designsystem/res/font/fraunces_bold.ttf).

fraunces_light.ttf 와 같은 원본(OFL)의 같은 광학 크기(opsz 72)에서 굵기만 올려, 나란한 숫자가 한 벌로 보이게 한다.
원본은 npm 의 @fontsource-variable/fraunces 안 files/fraunces-latin-full-normal.woff2 이다.

  npm pack @fontsource-variable/fraunces   # 받아서 푼다
  python3 scripts/fonts/make_fraunces_bold.py <fraunces-latin-full-normal.woff2>
"""
import sys
from pathlib import Path

from fontTools import subset
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont

FONTS = Path(__file__).resolve().parents[2] / "core/designsystem/src/main/res/font"

font = instantiateVariableFont(TTFont(sys.argv[1]), {"opsz": 72, "wght": 700, "SOFT": 0, "WONK": 0})
options = subset.Options(layout_features=["kern", "mark", "ccmp"], name_IDs=["*"])
options.flavor = None
subsetter = subset.Subsetter(options)
subsetter.populate(unicodes=TTFont(FONTS / "fraunces_light.ttf").getBestCmap().keys())
subsetter.subset(font)
font.flavor = None
font["OS/2"].usWeightClass = 700
font.save(FONTS / "fraunces_bold.ttf")
