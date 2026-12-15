#!/usr/bin/env python3
"""올리브나무 '거대 성장' 시안 (2026-12-14 요청): 기존 시안의 19번째 그림을 처음으로 두고, 뒤로 갈수록 사진 속 큰 인조 올리브나무처럼
긴 줄기 위에 잎이 풍성한 키 큰 나무로 키운다. 앱 코드는 아직 바꾸지 않는 시안 전용 스크립트다.

  python3 scripts/olive/make_olive_giant_mock.py OUT_DIR   # 시안 그림 시트와 화면 비교 그림을 OUT_DIR 에 저장
  python3 scripts/olive/make_olive_giant_mock.py --emit --from 17   # 17번째 그림부터만 다시 저장
  python3 scripts/olive/make_olive_giant_mock.py --emit    # 앱용 22장(olive_stage_00..21.webp)을 저장하고 높이 표를 출력

--emit 은 각 그림의 위쪽 투명 여백을 잘라 낸다 (메인 화면 위 여백을 24dp 로 맞추려고). 첫 그림의 높이를 FIRST_HEIGHT_DP 로 두고
나머지는 같은 배율로 dp 를 구해, OliveStages.kt 의 표(HEIGHTS_DP, POT_WIDTHS_DP)에 붙여 넣을 값을 출력한다.
"""
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, str(Path(__file__).parent))
import make_olive_stages as m  # noqa: E402

FRAMES = 22                   # 새 시안의 단계 수 (기존 19~40번째 그림에 해당하는 구간을 늘려 쓴다)
FIRST_N = 19                  # 기존 시안의 19번째 그림 = 새 시안의 첫 그림
LAST_N = 40
S_FIRST = m.scale_of(FIRST_N - 1)
S_LAST = 2.8                  # 마지막 그림은 첫 그림의 약 2.6배 높이 (앱 화면 높이의 80% 안팎)
m.MAX_PX = 1700
m.POT_GROWTH = 0.62


RAMP_FROM, RAMP_LEN = 11, 10  # 이 단계부터 끝까지 '키 크고 성근' 모양으로 서서히 바뀐다 (앞 단계 그림은 그대로 둔다)
S_EXTRA = 3.3 / 2.8           # 마지막 그림은 원래 곡선보다 이만큼 더 크다


def ramp(i):
    w = min(1.0, max(0.0, (i - RAMP_FROM) / RAMP_LEN))
    return w * w * (3 - 2 * w)


def scale_at(i):
    t = i / (FRAMES - 1)
    e = t * t * (3 - 2 * t) * 0.35 + t * 0.65
    return S_FIRST * (S_LAST / S_FIRST) ** e * (1 + (S_EXTRA - 1) * ramp(i))


def frame(i):
    t = i / (FRAMES - 1)
    e = t * t * (3 - 2 * t) * 0.35 + t * 0.65
    w = ramp(i)
    n = FIRST_N + (LAST_N - FIRST_N) * t
    m.X_SQUEEZE = 0.70 - 0.20 * w                  # 끝으로 갈수록 좁고 길쭉한 수관
    return m.make_stage(0, n=round(n * 4) / 4, s=scale_at(i), trunk_len=0.25 + 0.30 * e - 0.13 * w,
                        leaf_share=0.135 - 0.070 * e + 0.040 * w, gap_scale=1.0 - 0.58 * e + 0.80 * e * w,
                        spread_scale=1.0 - 0.38 * w, aspect_scale=1.0 - 0.25 * w,
                        top_pad=0.55 + 0.75 * e, cream=i >= FRAMES - m.CREAM_POT_STAGES)


FIRST_HEIGHT_DP = 163.0       # 첫 그림 높이(dp): 예전 안내 화면 올리브(높이 163dp)와 같은 크기


def emit(first=0):
    """first > 0 이면 그 단계부터만 다시 저장한다 (표는 출력하지 않는다)."""
    res = Path(__file__).resolve().parents[2] / "core/designsystem/src/main/res/drawable-nodpi"
    if first == 0:
        for old in res.glob("olive_stage_*.webp"):
            old.unlink()
    rows = []
    for i in range(first, FRAMES):
        im = frame(i)
        s = scale_at(i)
        k = min(1.0, m.MAX_PX / (m.BASE_HEIGHT_PX * s))
        top = im.getchannel("A").point(lambda v: 255 if v > 8 else 0).getbbox()[1]
        im = im.crop((0, top, im.width, im.height))
        im.save(res / f"olive_stage_{i:02d}.webp", "WEBP", quality=90, method=6)
        rows.append((im.height / k, m.POT_BODY_PX * s ** m.POT_GROWTH, im.size))
        print(i, im.size, flush=True)
    if first:
        return
    kdp = FIRST_HEIGHT_DP / rows[0][0]
    print("HEIGHTS_DP =", [round(r[0] * kdp, 1) for r in rows])
    print("POT_WIDTHS_DP =", [round(r[1] * kdp, 1) for r in rows])


def main(out):
    out = Path(out)
    out.mkdir(parents=True, exist_ok=True)
    imgs = [frame(i) for i in range(FRAMES)]
    for i, im in enumerate(imgs):
        im.save(out / f"giant_{i:02d}.png")
    # 높이 비교 시트: 모든 그림을 같은 배율로 줄여 키 차이가 그대로 보이게 한다
    cell_w, gap = 330, 20
    k = 1000.0 / imgs[-1].height * 0.62
    pick = [0, 5, 10, 15, 21]
    h = int(imgs[-1].height * k) + 80
    sheet = Image.new("RGB", (len(pick) * cell_w + gap, h), (252, 250, 245))
    d = ImageDraw.Draw(sheet)
    for j, i in enumerate(pick):
        tile = imgs[i].resize((max(1, int(imgs[i].width * k)), max(1, int(imgs[i].height * k))), Image.LANCZOS)
        x = gap + j * cell_w + (cell_w - tile.width) // 2
        sheet.paste(tile, (x, h - 30 - tile.height), tile)
        d.text((gap + j * cell_w + 10, h - 22), f"{i + 1}", fill=(120, 110, 100))
    sheet.save(out / "giant_height_compare.png")
    print(len(imgs), [im.size for im in (imgs[0], imgs[10], imgs[-1])])


if __name__ == "__main__":
    if "--pot" in sys.argv:
        m.POT_STYLE = sys.argv[sys.argv.index("--pot") + 1]
    if sys.argv[1] == "--preview":                 # 마지막 그림 한 장만 /tmp 에
        frame(FRAMES - 1).save(f"/tmp/olive_last_{m.POT_STYLE}.png")
    elif sys.argv[1] == "--emit":
        emit(int(sys.argv[sys.argv.index("--from") + 1]) if "--from" in sys.argv else 0)
    else:
        main(sys.argv[1])
