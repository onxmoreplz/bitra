"""render_olive_stages.py 가 만든 PNG 21장을 앱 그림(webp)으로 자르고 Kotlin 표를 고친다.

화분 가운데가 그림 가로 가운데, 화분 바닥이 그림 아래 끝에 오게 자른다. 그림 높이가 곧 OliveStages 의 나무 높이다.
사용: python scripts/olive/pack_olive_stages.py <PNG 폴더>   (저장소 루트에서. pillow, numpy 필요)
"""
import re
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "core/designsystem/src/main/res/drawable-nodpi"
KT = ROOT / "core/designsystem/src/main/kotlin/com/habittracker/bitra/core/designsystem/component/OliveStages.kt"
FOOT_KT = KT.with_name("OliveSaucer.kt")      # 화분 밑동 표
SHELF_STAGES = 3               # 이 단계까지는 선반에 제 크기(최대 189dp)로 선다
FLOOR_DP = (196.0, 300.0)      # 바닥에 설 때의 화면 키 (OliveFloor.kt)
DENSITY = 3.5


def pack(path, stage, heights):
    im = Image.open(path).convert("RGBA")
    a = np.asarray(im.getchannel("A"))
    rows, cols = np.where(a.max(1) > 40)[0], np.where(a.max(0) > 24)[0]
    top, bottom = rows[0], rows[-1] + 1
    half = int(max(im.width / 2 - cols[0], cols[-1] + 1 - im.width / 2)) + 2
    cx = im.width // 2
    im = im.crop((cx - half, top, cx + half, bottom))
    if stage < SHELF_STAGES:
        dp = heights[stage]
    else:
        lo, hi = heights[SHELF_STAGES], heights[-1]
        dp = FLOOR_DP[0] + (FLOOR_DP[1] - FLOOR_DP[0]) * (heights[stage] - lo) / (hi - lo)
    h = min(im.height, round(dp * DENSITY))
    im = im.resize((round(im.width * h / im.height), h), Image.LANCZOS)
    a = np.asarray(im.getchannel("A")) > 128
    # 화분 폭: 아래쪽 15% 에서 가장 넓은 줄, 밑동 폭: 아래 끝에서 2% 위
    pot = max(np.ptp(np.where(r)[0]) for r in a[int(h * 0.85):] if r.any())
    foot = np.where(a[int(h * 0.98)])[0]
    return im, pot * heights[stage] / h, (foot[0] + foot[-1]) / 2 / im.width, np.ptp(foot) / im.width


def table(text, name, values, fmt):
    rows = [", ".join(fmt.format(v) for v in values[i:i + 7]) for i in range(0, len(values), 7)]
    pattern = re.compile(r"( *)(private val " + name + r" = floatArrayOf\()[^)]*\)")
    found = pattern.search(text)
    pad = found.group(1)
    body = "".join(f"{pad}    {row},\n" for row in rows)
    return text[:found.start()] + f"{pad}{found.group(2)}\n{body}{pad})" + text[found.end():]


def main():
    text = KT.read_text(encoding="utf-8")
    heights = [float(x) for x in re.findall(r"[\d.]+(?=f)", re.search(r"heights = floatArrayOf\(([^)]*)\)", text).group(1))]
    pots, centres, feet = [], [], []
    for stage in range(len(heights)):
        im, pot, centre, foot = pack(Path(sys.argv[1]) / f"olive_{stage:02d}.png", stage, heights)
        out = RES / f"olive_stage_{stage:02d}.webp"
        im.save(out, quality=90, method=6)
        if stage == 0:
            im.save(RES / "olive_plant.webp", quality=90, method=6)
        pots.append(pot)
        centres.append(centre)
        feet.append(foot)
        print(out.name, im.size, out.stat().st_size // 1024, "KB")
    text = table(text, "potWidths", pots, "{:.1f}f")
    KT.write_text(text, encoding="utf-8")
    text = FOOT_KT.read_text(encoding="utf-8")
    text = table(text, "POT_BOTTOM_CENTER", centres, "{:.3f}f")
    text = table(text, "POT_BOTTOM_WIDTH", feet, "{:.3f}f")
    FOOT_KT.write_text(text, encoding="utf-8")


if __name__ == "__main__":
    main()
