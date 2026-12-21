#!/usr/bin/env python3
"""성장 시안(src/olive_sheet.png)에서 올리브나무 21단계 그림을 만든다.

시안에 있는 1·4·7·10·13·17·21단계는 그대로 오려 내고, 사이 단계는 아래 기준 그림을 키운 뒤
잎 뭉치·꽃·열매(모두 시안에서 오린 조각)를 조금씩 더한다. 실행: python3 scripts/olive/make_olive_stages_from_sheet.py
Kotlin 표(높이·화분 폭·화분 밑동)도 함께 출력한다.
"""
import random
from pathlib import Path

import numpy as np
from PIL import Image, ImageFilter
from scipy import ndimage

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent.parent
RES = ROOT / "core/designsystem/src/main/res/drawable-nodpi"
ANCHORS = {1: (80, 345), 4: (400, 660), 7: (700, 1000), 10: (1010, 1375),
           13: (1375, 1740), 17: (1700, 2135), 21: (2085, 2546)}
TOP, BOTTOM = 160, 1262
DP_PER_PX = 0.5  # 시안 1px → 화면 dp


def cut(sheet, x0, x1):
    rgb = np.asarray(sheet.crop((x0, TOP, x1, BOTTOM)).convert("RGB")).astype(np.float32)
    bg = np.median(rgb[:40, :40].reshape(-1, 3), axis=0)
    dist = np.sqrt(((rgb - bg) ** 2).sum(axis=2))
    labels, n = ndimage.label(ndimage.binary_closing(dist > 16, iterations=2))
    sizes = ndimage.sum(np.ones_like(dist), labels, range(1, n + 1))
    keep = ndimage.binary_fill_holes(labels == 1 + int(np.argmax(sizes)))
    # 가장자리만 거리값으로 부드럽게, 화분처럼 안쪽은 불투명
    inner = ndimage.binary_erosion(keep, iterations=2)
    alpha = np.where(inner, np.clip((dist - 6) / 22, 0, 1), np.clip((dist - 10) / 30, 0, 1)) * keep
    pot = np.zeros_like(keep)
    pot[int(keep.shape[0] * 0.55):] = True
    solid = ndimage.binary_opening(keep, structure=np.ones((25, 25))) & pot
    # 가지 사이의 바탕색 틈은 메우지 않는다 (화분 안만 불투명)
    alpha[ndimage.binary_erosion(solid, iterations=2) & (dist > 10)] = 1
    # 잎 둘레(위쪽 60%)는 바탕색이 섞인 만큼 투명하게 하고 색에서 바탕을 빼, 겹쳐도 흰 테가 생기지 않게 한다
    top = int(keep.shape[0] * 0.7)
    soft = np.clip((dist[:top] - 14) / 46, 0, 1) * keep[:top]
    alpha[:top] = soft
    a3 = np.maximum(soft, 0.25)[..., None]
    rgb[:top] = np.clip((rgb[:top] - bg * (1 - a3)) / a3, 0, 255)
    # 화분 둘레의 바탕색이 섞인 화소를 깎아 흰 테를 없앤다
    trimmed = ndimage.gaussian_filter(ndimage.binary_erosion(keep, iterations=2).astype(np.float32), 0.7)
    alpha[top:] = np.minimum(alpha[top:], trimmed[top:])
    out = Image.fromarray(np.dstack([rgb, alpha * 255]).astype(np.uint8), "RGBA")
    return out.crop(out.getchannel("A").point(lambda a: 255 if a > 40 else 0).getbbox())


def pot_bottom(im):
    a = np.asarray(im.getchannel("A"))
    xs = np.where(a[int(im.height * 0.98) - 1] > 128)[0]
    return (xs[0] + xs[-1]) / 2 / im.width, (xs[-1] - xs[0]) / im.width


def pot_top_width(im):
    """화분 윗테두리 폭(px): 아래쪽 22% 영역에서 가장 넓은 줄."""
    a = np.asarray(im.getchannel("A"))[int(im.height * 0.8):] > 128
    best = 0
    for row in a:
        xs = np.where(row)[0]
        if len(xs):
            best = max(best, xs[-1] - xs[0])
    return best


def fix_sparkle(im):
    """바구니 오른쪽 아래에 겹친 반짝이 표시는 왼쪽 절반을 뒤집어 덮는다."""
    cx = int(round(pot_bottom(im)[0] * im.width))
    w, h = int(im.width * 0.2), int(im.height * 0.17)
    y0 = im.height - h
    half = int(pot_top_width(im) / 2) + 4
    mirror = im.crop((cx - half, y0, cx, im.height)).transpose(Image.FLIP_LEFT_RIGHT)
    before = im.crop((cx + half - w, y0, cx + half, im.height))
    patch = mirror.crop((half - w, 0, half, h))
    # 덮은 조각의 왼쪽 경계가 세로줄로 보이지 않게 서서히 섞는다
    ramp = np.tile(np.clip(np.arange(w) / (w * 0.45), 0, 1), (h, 1))
    mixed = Image.composite(patch, before, Image.fromarray((ramp * 255).astype(np.uint8)))
    im.paste((0, 0, 0, 0), (cx + half - w, y0, im.width, im.height))
    im.paste(mixed, (cx + half - w, y0))
    return im


def whiten_pot(im):
    """화분을 무광 흰색으로 다시 칠한다. 바탕 그림의 질감(토분 얼룩·바구니 짜임)은 지우고 외곽선은 그대로 둔다."""
    px = np.array(im).astype(np.float32)
    a = px[..., 3]
    h, w = a.shape
    cx = pot_bottom(im)[0] * w
    half = pot_top_width(im) / 2
    wide = (a > 128).sum(axis=1)
    top = h - 1
    while top > 0 and wide[top] <= half * 1.2:  # 둥근 밑동은 좁으니 몸통까지 올라간다
        top -= 1
    while top > 0 and wide[top - 1] > half * 1.2:
        top -= 1
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    rx, ry = half * 0.88, half * 0.17
    cy = top + ry * 1.25
    opening = ((xx - cx) / rx) ** 2 + ((yy - cy) / ry) ** 2 <= 1
    lum = px[..., :3].mean(axis=2)
    trunk = (np.abs(xx - cx) < half * 0.22) & (yy < cy) & (lum < 160)
    pot = (a > 0) & (yy >= top) & (np.abs(xx - cx) <= half + 3) & ~opening & ~trunk
    # 원래 명암은 흐리게 해 아주 약하게만 남기고, 원통 음영을 새로 준다(빛은 왼쪽 위)
    weight = ndimage.gaussian_filter(pot.astype(np.float32), 3)
    soft = ndimage.gaussian_filter(lum * pot, 3) / np.maximum(weight, 1e-3)
    u = np.clip((xx - cx) / half, -1, 1)
    value = 232 - 34 * np.clip(u + 0.15, 0, None) ** 2 - 12 * np.clip(-u - 0.55, 0, None)
    value += (soft - np.median(lum[pot])) * 0.12
    value -= 16 * np.clip((yy - (h - half * 0.3)) / (half * 0.3), 0, 1)
    # 윗테두리 아래 그늘 한 줄
    lip = cy + ry * np.sqrt(np.clip(1 - u ** 2, 0, 1)) + half * 0.16
    value -= 14 * np.exp(-((yy - lip) / 2.2) ** 2)
    value += np.random.default_rng(7).normal(0, 1.3, value.shape)
    white = np.dstack([value + 2, value, value - 5])
    mix = ndimage.gaussian_filter(pot.astype(np.float32), 0.6)[..., None] * pot[..., None]
    mix = np.where(pot[..., None], np.maximum(mix, 0.85), 0)
    px[..., :3] = px[..., :3] * (1 - mix) + white * mix
    # 입구 안쪽에 남은 밝은 테는 흰 화분의 안벽 색으로, 흙은 한 톤 어둡게 한다
    inside = opening & (a > 0) & ~((np.abs(xx - cx) < half * 0.22) & (yy < cy + ry * 0.5))
    lip_inner = inside & (lum > 125)
    px[lip_inner, :3] = (205, 201, 194)
    px[inside & ~lip_inner, :3] *= 0.8
    # 흰 벽 앞에서도 형태가 보이게 외곽선을 옅게 긋는다
    solid = a > 128
    edge = pot & solid & ~ndimage.binary_erosion(solid, iterations=2)
    px[edge, :3] *= 0.86
    return Image.fromarray(np.clip(px, 0, 255).astype(np.uint8), "RGBA")


def blobs(im, rule, lo, hi, pad):
    """색 조건에 맞는 작은 덩어리(꽃·열매)를 조각으로 오린다."""
    px = np.asarray(im).astype(np.int16)
    r, g, b, a = (px[..., i] for i in range(4))
    mask = rule(r, g, b) & (a > 200)
    mask[int(im.height * 0.62):] = False
    mask = ndimage.binary_opening(mask, iterations=1)
    labels, _ = ndimage.label(mask)
    out = []
    for i, sl in enumerate(ndimage.find_objects(labels), 1):
        area = int((labels[sl] == i).sum())
        if not lo <= area <= hi:
            continue
        ys, xs = sl
        box = (max(xs.start - pad, 0), max(ys.start - pad, 0), xs.stop + pad, ys.stop + pad)
        piece = im.crop(box).copy()
        m = Image.fromarray((ndimage.binary_dilation(labels == i, iterations=pad) * 255).astype(np.uint8))
        m = m.crop(box).filter(ImageFilter.GaussianBlur(0.8))
        piece.putalpha(Image.fromarray(np.minimum(np.asarray(m), np.asarray(piece.getchannel("A")))))
        out.append(piece)
    return out


def sprigs(im, rng, count):
    """수관 가장자리의 잎 뭉치를 조각으로 오린다."""
    a = np.asarray(im.getchannel("A"))
    limit = int(im.height * 0.5)
    edge = (a > 200) & ~ndimage.binary_erosion(a > 60, iterations=10)
    ys, xs = np.where(edge[:limit])
    r = max(int(im.width * 0.11), 14)
    yy, xx = np.mgrid[-r:r, -r:r]
    soft = np.clip((r - np.hypot(xx, yy)) / (r * 0.35), 0, 1)
    out = []
    for _ in range(count):
        k = rng.randrange(len(xs))
        x, y = int(xs[k]), int(ys[k])
        piece = im.crop((x - r, y - r, x + r, y + r))
        piece.putalpha(Image.fromarray((np.asarray(piece.getchannel("A")) * soft).astype(np.uint8)))
        out.append((piece, x / im.width, y / im.height))
    return out


def canopy_points(im, rng, n):
    a = np.asarray(im.getchannel("A"))
    rgb = np.asarray(im).astype(np.int16)
    leaf = (a > 220) & (rgb[..., 1] >= rgb[..., 0] - 4)
    leaf[int(im.height * 0.55):] = False
    leaf = ndimage.binary_erosion(leaf, iterations=2)
    ys, xs = np.where(leaf)
    picked, gap = [], im.width * 0.07
    for _ in range(4000):
        if len(picked) >= n:
            break
        k = rng.randrange(len(xs))
        p = (xs[k] / im.width, ys[k] / im.height)
        if all(np.hypot((p[0] - q[0]) * im.width, (p[1] - q[1]) * im.height) > gap for q in picked):
            picked.append(p)
    return picked


def stamp(im, piece, fx, fy):
    im.alpha_composite(piece, (max(int(fx * im.width - piece.width / 2), 0),
                               max(int(fy * im.height - piece.height / 2), 0)))


# 잎 양이 앞 단계보다 줄어 보이지 않게 맞추는 목표(잎 화소 수). 4~9단계는 3단계에서, 21단계는 20단계에서 이어진다.
LEAF_TARGET = {4: 23000, 5: 27000, 6: 31500, 7: 36000, 8: 39500, 9: 43000, 21: 153000}


def leaf_mask(a):
    r, g, b, al = (a[..., i].astype(np.int16) for i in range(4))
    m = (al > 128) & (g >= r - 4) & (r < 215)
    m[int(len(m) * 0.68):] = False
    return m


def thicken(im, target):
    """수관의 잎만 뒤에 겹쳐 깔아(좌우 뒤집기·크기·위치를 바꿔) 잎 양을 target 까지 늘린다."""
    px = np.array(im)
    # 옅은 테두리 화소가 섞이면 겹친 잎에 흰 윤곽이 생겨, 진한 화소만 쓰고 조금 어둡게 해 뒤쪽 잎으로 보이게 한다
    keep = leaf_mask(px) & (px[..., 0] < 190) & (px[..., 3] > 200)
    keep[int(im.height * 0.6):] = False
    px[..., :3] = (px[..., :3] * 0.92).astype(np.uint8)
    px[..., 3] = np.where(keep, 255, 0)
    leaves = Image.fromarray(px)
    box = leaves.getchannel("A").point(lambda a: 255 if a > 40 else 0).getbbox()
    leaves = leaves.crop(box)
    cx = pot_bottom(im)[0] * im.width
    mid = box[1] + leaves.height * 0.5
    pad = int(im.width * 0.15)
    out = Image.new("RGBA", (im.width + pad * 2, im.height))
    out.paste(im, (pad, 0))
    # (좌우 뒤집기, 크기, 가로 밀기, 세로 밀기)
    layers = [(True, 0.94, 0.00, 0.01), (False, 0.78, -0.14, 0.03), (True, 0.78, 0.14, 0.04),
              (False, 0.70, 0.03, -0.10), (True, 0.64, -0.06, 0.10), (False, 0.64, 0.08, -0.02),
              (True, 0.70, -0.20, -0.04), (False, 0.70, 0.20, -0.03), (True, 0.60, 0.00, 0.14)]
    for flip, scale, dx, dy in layers:
        if leaf_mask(np.asarray(out)).sum() >= target:
            break
        piece = leaves.transpose(Image.FLIP_LEFT_RIGHT) if flip else leaves
        piece = piece.resize((round(piece.width * scale), round(piece.height * scale)), Image.LANCZOS)
        back = Image.new("RGBA", out.size)
        back.paste(piece, (round(pad + cx + dx * leaves.width - piece.width / 2),
                           max(round(mid + dy * leaves.height - piece.height / 2), 0)))
        back.alpha_composite(out)
        out = back
    return out


def main():
    sheet = Image.open(HERE / "src/olive_sheet.png")
    base = {s: cut(sheet, *xs) for s, xs in ANCHORS.items()}
    base[21] = fix_sparkle(base[21])
    # 성목·완성 단계(17~21)는 무광 흰 화분 (2026-12-21)
    base[17] = whiten_pot(base[17])
    base[21] = whiten_pot(base[21])

    flower = blobs(base[10], lambda r, g, b: (r > 185) & (g > 175) & (b < 185) & (r - b > 30), 25, 700, 2)
    green = blobs(base[13], lambda r, g, b: (g > 115) & (g - b > 45) & (r > 95) & (g >= r - 5), 150, 1500, 2)
    dark = blobs(base[17], lambda r, g, b: (r < 110) & (g < 95) & (b >= g - 6), 150, 1500, 2)
    for name, pieces in (("flower", flower), ("green", green), ("dark", dark)):
        assert len(pieces) >= 4, (name, len(pieces))

    # 단계: (잎 뭉치, 꽃, 초록 열매, 검은 열매) — 기준 그림 위에 더하는 양
    extra = {2: (3, 0, 0, 0), 3: (7, 0, 0, 0), 5: (4, 0, 0, 0), 6: (9, 0, 0, 0),
             8: (6, 4, 0, 0), 9: (10, 12, 0, 0), 11: (5, 16, 0, 0), 12: (8, 10, 6, 0),
             14: (4, 0, 9, 2), 15: (7, 0, 14, 6), 16: (10, 0, 16, 12),
             18: (4, 0, 0, 8), 19: (7, 0, 0, 16), 20: (10, 0, 0, 24)}
    keys = sorted(base)
    heights = {s: float(np.interp(s, keys, [base[k].height for k in keys])) for s in range(1, 22)}
    table = []
    for stage in range(1, 22):
        anchor = max(k for k in keys if k <= stage)
        src = base[anchor]
        scale = heights[stage] / src.height
        im = src.resize((round(src.width * scale), round(heights[stage])), Image.LANCZOS)
        if stage in extra:
            rng = random.Random(stage * 101)
            leaves, nf, ng, nd = extra[stage]
            pad = int(im.width * 0.1)
            wide = Image.new("RGBA", (im.width + pad * 2, im.height))
            for piece, fx, fy in sprigs(im, rng, leaves):
                out_x = fx + (0.04 if fx > 0.5 else -0.04)
                stamp(wide, piece.rotate(rng.uniform(-18, 18), Image.BICUBIC, expand=True),
                      (out_x * im.width + pad) / wide.width, max(fy - 0.015, 0.02))
            wide.alpha_composite(im, (pad, 0))
            points = canopy_points(im, rng, nf + ng + nd)
            kinds = [flower] * nf + [green] * ng + [dark] * nd
            for (fx, fy), pieces in zip(points, kinds):
                stamp(wide, rng.choice(pieces), (fx * im.width + pad) / wide.width, fy)
            im = wide
        if stage in LEAF_TARGET:
            im = thicken(im, LEAF_TARGET[stage])
        # 화분 밑동이 그림 가로 가운데에 오게 여백을 맞춘다
        cx = pot_bottom(im)[0] * im.width
        x0, _, x1, _ = im.getchannel("A").point(lambda a: 255 if a > 20 else 0).getbbox()
        half = int(np.ceil(max(cx - x0, x1 - cx)))
        canvas = Image.new("RGBA", (half * 2, im.height))
        canvas.paste(im, (half - round(cx), 0))
        canvas.save(RES / f"olive_stage_{stage - 1:02d}.webp", quality=92, method=6)
        center, width = pot_bottom(canvas)
        table.append((heights[stage] * DP_PER_PX, pot_top_width(canvas) * DP_PER_PX * heights[stage] / canvas.height, center, width))
        if stage == 1:
            canvas.save(RES / "olive_plant.webp", quality=92, method=6)
            print("plant", canvas.size, "bottom", width)
    for name, i, fmt in (("heights", 0, "{:.1f}f"), ("potWidths", 1, "{:.1f}f"),
                         ("POT_BOTTOM_CENTER", 2, "{:.3f}f"), ("POT_BOTTOM_WIDTH", 3, "{:.3f}f")):
        print(name, ", ".join(fmt.format(row[i]) for row in table))


if __name__ == "__main__":
    main()
