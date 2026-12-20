#!/usr/bin/env python3
"""앱 아이콘을 만든다 (2026-12-09).

앱 안의 병 그림(core/jarscene 의 jar_glass.webp)과 나무·흰 구슬 그림으로 같은 병을 한 번 더 그린다.
구슬은 앱의 물리 병처럼 중력으로 쌓은 3D 더미(수치 모사)를 앱과 같은 비스듬한 시점으로 옮겨 그리고,
뒤에는 어두운 호두나무 탁상과 병 뒤의 부드러운 빛을 깐다. 그래서 아이콘이 앱 안의 병과 같은 물건으로 보인다.

사용: python3 scripts/icon/make_launcher_icon.py   (저장소 루트에서. Pillow, numpy 필요)
결과: app/src/main/res/drawable-*dpi/ic_launcher_{foreground,background}.webp, mipmap-*dpi/ic_launcher*.webp,
      docs/store/icon-512.png, drawable-nodpi/ic_splash_jar.webp (스플래시 아이콘, 2026-12-10)
"""
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageEnhance, ImageFilter

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
ART = os.path.join(ROOT, "core/jarscene/src/main/res/drawable-nodpi")
RES = os.path.join(ROOT, "app/src/main/res")

CANVAS = 1080            # 108dp 의 10배
JAR_H = 630              # 병 그림 높이(픽셀). 안전 영역(지름 660) 안에 든다
BEADS = 46
SEED = 11

# core/jarscene/JarCanvas.kt 와 같은 기준점 (병 그림 픽셀)
IMG_W, IMG_H = 640, 1000
CX, FLOOR_Y, SILL_Y = 320.0, 905.0, 980.0
BEAD_LIFT = 34.0         # 앞쪽 구슬이 바닥 앞 모서리 위에 놓인다
BEAD_R = 54.6
TILT = 0.12
FAR_BRIGHTNESS = 0.86

# 아이콘은 작게 보이고 바탕이 희어서 앱 안보다 또렷해야 한다 (2026-12-14)
GLASS_ALPHA = 1.35       # 유리 윤곽·반사를 진하게
GLASS_SHADE = 0.80       # 옅은 유리 가장자리를 어둡게
BEAD_CONTRAST = 1.14
BEAD_SATURATION = 1.22
CLEAR = 0.88             # 구슬 위에서 지우는 유리의 비율 (반사가 조금 남아야 병 안에 있어 보인다)
WALL_KEEP, WALL_FADE = 30, 16
BEAD_GAMMA = 1.12        # 흰 구슬이 바탕에 묻히지 않게 살짝 가라앉힌다


def load(name):
    return Image.open(os.path.join(ART, name)).convert("RGBA")


def crisp_glass(glass):
    r, g, b, a = glass.split()
    shade = lambda c: c.point(lambda v: int(v * (GLASS_SHADE + (1 - GLASS_SHADE) * (v / 255) ** 2)))
    return Image.merge("RGBA", (shade(r), shade(g), shade(b), a.point(lambda v: min(255, int(v * GLASS_ALPHA)))))


def rich_bead(sprite):
    alpha = sprite.getchannel("A")
    rgb = sprite.convert("RGB").point(lambda v: int(255 * (v / 255) ** BEAD_GAMMA))
    rgb = ImageEnhance.Contrast(rgb).enhance(BEAD_CONTRAST)
    rgb = ImageEnhance.Color(rgb).enhance(BEAD_SATURATION)
    rgb.putalpha(alpha)
    return rgb


def shrink(image, px):
    """무손실 축소 후 작은 크기에서도 유리와 구슬이 읽히도록 색·윤곽을 보강한다."""
    small = image.convert("RGBA").convert("RGBa").resize((px, px), Image.LANCZOS)
    sharp = small.convert("RGBA")
    rgb = ImageEnhance.Contrast(sharp.convert("RGB")).enhance(1.045)
    rgb = ImageEnhance.Color(rgb).enhance(1.04)
    rgb = rgb.filter(ImageFilter.UnsharpMask(radius=1.25, percent=55, threshold=1))
    rgb.putalpha(sharp.getchannel("A"))
    return rgb if image.mode == "RGBA" else rgb.convert("RGB")


def clear_over_beads(glass, beads_layer):
    """유리 바닥의 안쪽 테는 구슬 뒤에 있는 면이므로 구슬이 있는 곳에서는 지운다.
    병 옆벽(윤곽에서 WALL_KEEP 안쪽)은 구슬 앞에 있으므로 그대로 둔다."""
    alpha = np.array(glass.getchannel("A"), dtype=np.float32)
    inside = np.zeros_like(alpha)
    for y in range(IMG_H):
        xs = np.where(alpha[y] > 40)[0]
        if len(xs):
            x = np.arange(IMG_W)
            depth = np.minimum(x - xs.min(), xs.max() - x)
            inside[y] = np.clip((depth - WALL_KEEP) / WALL_FADE, 0, 1)
    covered = beads_layer.getchannel("A").point(lambda v: 255 if v > 200 else 0).filter(ImageFilter.GaussianBlur(2))
    fade = 1 - CLEAR * inside * (np.array(covered, dtype=np.float32) / 255)
    result = glass.copy()
    result.putalpha(Image.fromarray(np.rint(alpha * fade).astype(np.uint8)))
    return result


def inner_radius(glass):
    """병 그림 높이(y)마다 안쪽 반지름: 불투명한 가로 폭의 절반에서 유리 두께를 뺀다."""
    alpha = np.array(glass)[:, :, 3]
    radius = np.zeros(IMG_H)
    for y in range(IMG_H):
        xs = np.where(alpha[y] > 40)[0]
        radius[y] = (xs.max() - xs.min()) / 2 - 17 if len(xs) else 0
    return radius


def pour(radius, count):
    """구슬을 하나씩 떨어뜨려 쌓는다 (위치 보정 방식, 앱의 물리와 같은 계열). 좌표는 (x, 바닥에서의 높이, z)."""
    rng = np.random.default_rng(SEED)
    pos = np.zeros((0, 3))
    floor = BEAD_R

    def wall(y_up):
        y_img = FLOOR_Y - y_up
        return radius[int(np.clip(y_img, 0, IMG_H - 1))] - BEAD_R

    for n in range(count):
        a = rng.uniform(0, 2 * math.pi)
        r = rng.uniform(0, 70)
        pos = np.vstack([pos, [r * math.cos(a), 760.0, r * math.sin(a)]])
        vel = np.zeros_like(pos)
        steps = 90 if n < count - 1 else 500
        for _ in range(steps):
            vel[:, 1] -= 1.6
            vel *= 0.985
            prev = pos.copy()
            pos += vel
            for _ in range(6):
                pos[:, 1] = np.maximum(pos[:, 1], floor)
                for i in range(len(pos)):
                    limit = wall(pos[i, 1])
                    d = math.hypot(pos[i, 0], pos[i, 2])
                    if d > limit > 0:
                        pos[i, 0] *= limit / d
                        pos[i, 2] *= limit / d
                diff = pos[:, None, :] - pos[None, :, :]
                dist = np.linalg.norm(diff, axis=2) + np.eye(len(pos)) * 1e9
                overlap = np.clip(2 * BEAD_R - dist, 0, None)
                push = (diff / dist[:, :, None]) * (overlap[:, :, None] / 2)
                pos += push.sum(axis=1) * 0.5
            vel = (pos - prev) * 0.9
    return pos


def render_jar(glass, beads):
    """병 그림 크기(640×1000) 위에 구슬과 병 바닥 그림자를 그리고 유리를 얹는다."""
    wood = [rich_bead(load(f"bead_wood_{i}.webp")) for i in range(1, 7)]
    white = [rich_bead(load(f"bead_white_{i}.webp")) for i in range(1, 4)]
    layer = Image.new("RGBA", (IMG_W, IMG_H), (0, 0, 0, 0))
    d = int(BEAD_R * 2 * 1.04)
    order = np.argsort(beads[:, 2])
    for rank, i in enumerate(order):
        x, y_up, z = beads[i]
        sx = CX + x
        sy = FLOOR_Y - BEAD_LIFT + z * TILT - y_up
        shade = FAR_BRIGHTNESS + (1 - FAR_BRIGHTNESS) * float(np.clip((z / 258) * 0.5 + 0.5, 0, 1))
        sprites = wood if i % 2 == 0 else white
        sprite = sprites[(i * 7) % len(sprites)].resize((d, d), Image.LANCZOS)
        r, g, b, a = sprite.split()
        tint = lambda c: c.point(lambda v: int(v * shade))
        sprite = Image.merge("RGBA", (tint(r), tint(g), tint(b), a))
        shadow = Image.new("RGBA", (IMG_W, IMG_H), (0, 0, 0, 0))
        ImageDraw.Draw(shadow).ellipse(
            [sx + BEAD_R * 0.12 - BEAD_R * 0.95, sy + BEAD_R * 0.16 - BEAD_R * 0.95,
             sx + BEAD_R * 0.12 + BEAD_R * 0.95, sy + BEAD_R * 0.16 + BEAD_R * 0.95],
            fill=(0, 0, 0, 56),
        )
        layer.alpha_composite(shadow)
        layer.alpha_composite(sprite, (int(round(sx - d / 2)), int(round(sy - d / 2))))
    layer.alpha_composite(clear_over_beads(crisp_glass(glass), layer))
    return layer


def foreground(jar):
    """투명 바탕에 병과 병 밑 그림자. 그림자는 병 뒤 탁상에 닿는 느낌을 위해 여러 겹으로 번지게 한다."""
    scale = JAR_H / IMG_H
    w, h = int(IMG_W * scale), int(IMG_H * scale)
    jar = jar.resize((w, h), Image.LANCZOS)
    canvas = Image.new("RGBA", (CANVAS, CANVAS), (0, 0, 0, 0))
    left = CANVAS // 2 - int(CX * scale)
    top = int(CANVAS * 0.5 - JAR_H * 0.5) + 14
    sill_y = top + SILL_Y * scale
    shadow = Image.new("RGBA", (CANVAS, CANVAS), (0, 0, 0, 0))
    sd = ImageDraw.Draw(shadow)
    for k, (width, alpha) in enumerate([(1.40, 22), (1.15, 34), (0.92, 50)]):
        half = 258 * scale * width
        flat = half * 0.20
        sd.ellipse([CANVAS / 2 - half + 26, sill_y - 8 - flat, CANVAS / 2 + half + 26, sill_y - 8 + flat],
                   fill=(70, 48, 32, alpha))
    shadow = shadow.filter(ImageFilter.GaussianBlur(14))
    canvas.alpha_composite(shadow)
    canvas.alpha_composite(jar, (left, top))
    return canvas


def background():
    """흰 바탕 (2026-12-09, 어두운 호두나무 바탕이 너무 어두워 바꿈). 병 그림자만 바닥 느낌을 낸다."""
    return Image.new("RGB", (CANVAS, CANVAS), (255, 255, 255))


def save_all(fg, bg):
    flat = bg.convert("RGBA")
    flat.alpha_composite(fg)
    for density, px in {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}.items():
        folder = os.path.join(RES, f"drawable-{density}")
        os.makedirs(folder, exist_ok=True)
        shrink(fg, px).save(os.path.join(folder, "ic_launcher_foreground.webp"), lossless=True, method=6)
        bg.resize((px, px), Image.LANCZOS).save(os.path.join(folder, "ic_launcher_background.webp"), quality=92, method=6)
    crop = flat.crop((180, 180, 900, 900))  # 72dp: 어떤 모양 마스크로 잘려도 보이는 가운데 부분
    for density, px in {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}.items():
        square = shrink(crop, px).convert("RGB")
        folder = os.path.join(RES, f"mipmap-{density}")
        square.save(os.path.join(folder, "ic_launcher.webp"), lossless=True, method=6)
        mask = Image.new("L", (px * 4, px * 4), 0)
        ImageDraw.Draw(mask).ellipse([0, 0, px * 4 - 1, px * 4 - 1], fill=255)
        round_icon = square.convert("RGBA")
        round_icon.putalpha(mask.resize((px, px), Image.LANCZOS))
        round_icon.save(os.path.join(folder, "ic_launcher_round.webp"), lossless=True, method=6)
    store = os.path.join(ROOT, "docs/store")
    os.makedirs(store, exist_ok=True)
    shrink(crop.convert("RGB"), 512).save(os.path.join(store, "icon-512.png"))


def save_splash(fg):
    """스플래시 아이콘: 앱 아이콘 앞면과 같은 병 그림을 288dp(3배 해상도 864px) 투명 캔버스로 둔다.
    Android 12 시작 화면은 배경 없는 아이콘을 288dp 안의 지름 192dp 원으로 가리는데, 병은 그 안(안전 영역 61%)에 든다."""
    folder = os.path.join(RES, "drawable-nodpi")
    os.makedirs(folder, exist_ok=True)
    shrink(fg, 864).save(os.path.join(folder, "ic_splash_jar.webp"), lossless=True, method=6)


def main():
    glass = load("jar_glass.webp")
    radius = inner_radius(glass)
    beads = pour(radius, BEADS)
    jar = render_jar(glass, beads)
    fg, bg = foreground(jar), background()
    if "--preview" in sys.argv:
        flat = bg.convert("RGBA")
        flat.alpha_composite(fg)
        os.makedirs("/tmp/v", exist_ok=True)
        flat.convert("RGB").save("/tmp/v/icon_preview.png")
        return
    save_all(fg, bg)
    save_splash(fg)


if __name__ == "__main__":
    main()
