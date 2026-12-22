#!/usr/bin/env python3
"""병 수정 화면의 병 크기 그림(크기 3 × 구슬 구성 3 = 9장)을 만든다.

앱과 같은 유리·구슬 그림을 앱과 같은 자리(core:jarscene 의 JarPainter.drawStill 계산)에 겹친다.
구슬 위치 src/jar_piles.json 은 앱의 물리 엔진(core:physics)을 고정 시드로 돌려 얻은 값이다.
세 병은 구슬 크기가 같도록 폭을 줄여 그린다: 병이 작을수록 그림도 작다.
실행: python3 scripts/edit/make_jar_sizes.py
"""
import json
import sys
from pathlib import Path

import numpy as np
from PIL import Image

HERE = Path(__file__).resolve().parent
ROOT = Path(sys.argv[1]) if len(sys.argv) > 1 else HERE.parent.parent
ART = ROOT / "core/jarscene/src/main/res/drawable-nodpi"
OUT = ROOT / "feature/habit-detail/src/main/res/drawable-nodpi"
LARGE_HEIGHT = 380  # 큰 병 그림 높이(px). 화면에서는 104dp
CENTER_X, FLOOR_Y, LIFT, INNER, TILT = 320, 905, 8, 239, 0.12


def load(name):
    return Image.open(ART / f"{name}.webp").convert("RGBA")


def shaded(im, level):
    px = np.asarray(im).astype(np.float32)
    px[..., :3] *= 0.86 + 0.14 * level / 7
    return Image.fromarray(px.astype(np.uint8), "RGBA")


def draw(pile, color_at, wood, white, shadow, back, front):
    im = back.copy()
    k = INNER / pile["widest"]
    r = pile["radius"] * k
    beads = np.array(pile["beads"]).reshape(-1, 3)
    for i in np.argsort(beads[:, 2], kind="stable"):
        x, y, z = beads[i]
        cx, cy = CENTER_X + x * k, FLOOR_Y - LIFT + (z * TILT - y) * k
        level = int(np.clip(round((z / pile["widest"] * 0.5 + 0.5) * 7), 0, 7))
        side = round(r * 2.8)
        sh = Image.new("RGBA", im.size)
        sh.paste(shadow.resize((side, side), Image.LANCZOS), (round(cx + r * 0.14 - side / 2), round(cy + r * 0.2 - side / 2)))
        # SrcAtop: 이미 그린 곳 위에만 그림자를 얹는다
        a = np.minimum(np.asarray(sh.getchannel("A")), np.asarray(im.getchannel("A")))
        sh.putalpha(Image.fromarray(a))
        im.alpha_composite(sh)
        art = (wood if color_at(i) == "wood" else white)
        d = round(r * 2 * 1.04)
        bead = Image.new("RGBA", im.size)
        bead.paste(shaded(art[(i * 7) % len(art)], level).resize((d, d), Image.LANCZOS), (round(cx - d / 2), round(cy - d / 2)))
        im.alpha_composite(bead)
    im.alpha_composite(front)
    return im


def main():
    piles = json.loads((HERE / "src/jar_piles.json").read_text())
    wood = [load(f"bead_wood_{n}") for n in range(1, 7)]
    white = [load(f"bead_white_{n}") for n in range(1, 4)]
    shadow, back, front = load("bead_shadow"), load("jar_glass_back"), load("jar_glass_front")
    styles = {"wood": lambda i: "wood", "white": lambda i: "white", "mixed": lambda i: "wood" if i % 2 == 0 else "white"}
    unit = piles["100"]["radius"] / piles["100"]["widest"]
    for size, pile in piles.items():
        ratio = unit / (pile["radius"] / pile["widest"])
        print(size, "높이 비율", round(ratio, 3))
        for style, color_at in styles.items():
            im = draw(pile, color_at, wood, white, shadow, back, front)
            box = im.getchannel("A").point(lambda a: 255 if a > 12 else 0).getbbox()
            im = im.crop(box)
            h = round(LARGE_HEIGHT * ratio)
            im = im.resize((round(im.width * h / im.height), h), Image.LANCZOS)
            im.save(OUT / f"edit_jar_{size}_{style}.webp", quality=90, method=6)


if __name__ == "__main__":
    main()
