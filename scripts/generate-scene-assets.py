#!/usr/bin/env python3
"""
유리병 장면의 실사 리소스를 다시 만든다. 결과물은 저장소에 커밋되어 있고, 바꿀 때만 실행한다.

만드는 것 (core/jarscene/src/main/ 아래):
  assets/ibl/room_ibl.ktx           반사·확산광 환경 (cmgen, KTX 1, R11F_G11F_B10F 큐브맵 + SH)
  res/drawable-nodpi/window_view.jpg 창 너머 흐린 풍경 사진
  assets/textures/wood_albedo.jpg    오크 나뭇결 색 (절차 생성)
  assets/textures/wood_roughness.jpg 나뭇결 거칠기 (절차 생성)

원본 (모두 Poly Haven, CC0):
  실내: "Lebombo" 512px EXR — npm 패키지 @pmndrs/assets 의 hdri/apartment.exr.js (base64)
  창밖: "Spruit Sunrise" 1K HDR — three.js 저장소 examples/textures/equirectangular/spruit_sunrise_1k.hdr

필요: python3, numpy, opencv-python, OpenEXR, Filament 1.74 cmgen
사용법: CMGEN=/path/to/cmgen scripts/generate-scene-assets.py <apartment.exr> <spruit_sunrise_1k.hdr>
"""
import os, subprocess, sys, tempfile
import numpy as np, cv2, OpenEXR

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MAIN = os.path.join(ROOT, "core/jarscene/src/main")

# cmgen 규약: u = 0.5 → +z, u = 0.75 → -x (단일 광원 테스트로 확인).
# 실내 HDRI의 창(u ≈ 0.586)을 병 뒤 약간 왼쪽(u = 0.957, 방향 ≈ (-0.31, ·, -0.95))으로 돌린다.
WINDOW_U_SOURCE = 0.586
WINDOW_U_TARGET = 0.957


def ibl(exr_path):
    with OpenEXR.File(exr_path) as f:
        ch = f.channels()
        img = ch["RGB"].pixels if "RGB" in ch else np.dstack([ch[c].pixels for c in "RGB"])
    img = img.astype(np.float32)
    img = np.roll(img, int(round((WINDOW_U_TARGET - WINDOW_U_SOURCE) * img.shape[1])), axis=1)
    with tempfile.TemporaryDirectory() as tmp:
        hdr = os.path.join(tmp, "room.hdr")
        cv2.imwrite(hdr, img[:, :, ::-1])
        out = os.path.join(tmp, "room")  # cmgen은 출력 폴더 이름으로 파일 이름을 짓는다 → room_ibl.ktx
        subprocess.run([os.environ.get("CMGEN", "cmgen"), "-q", "-x", out, "--format=ktx", "--size=256", hdr], check=True)
        dst = os.path.join(MAIN, "assets/ibl/room_ibl.ktx")
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        with open(os.path.join(out, "room_ibl.ktx"), "rb") as src, open(dst, "wb") as o:
            o.write(src.read())


def perspective(eq, yaw, pitch, hfov, width, height):
    h, w, _ = eq.shape
    f = (width / 2) / np.tan(np.radians(hfov) / 2)
    xs, ys = np.meshgrid(np.arange(width) - width / 2, np.arange(height) - height / 2)
    d = np.stack([xs, -ys, np.full_like(xs, f)], -1).astype(np.float32)
    d /= np.linalg.norm(d, axis=-1, keepdims=True)
    cp, sp = np.cos(pitch), np.sin(pitch)
    y = d[..., 1] * cp + d[..., 2] * sp
    z = -d[..., 1] * sp + d[..., 2] * cp
    lon = np.arctan2(d[..., 0], z) + yaw
    lat = np.arcsin(np.clip(y, -1, 1))
    u = ((lon / (2 * np.pi) + 0.5) % 1) * (w - 1)
    v = (0.5 - lat / np.pi) * (h - 1)
    return cv2.remap(eq, u.astype(np.float32), v.astype(np.float32), cv2.INTER_CUBIC)


def window_view(hdr_path):
    eq = cv2.imread(hdr_path, cv2.IMREAD_ANYDEPTH | cv2.IMREAD_COLOR).astype(np.float32)
    x = perspective(eq, yaw=-0.45, pitch=np.radians(-14), hfov=62, width=720, height=1040) * 1.6
    x = np.power(np.clip(x / (1 + x * 0.9), 0, 1), 1 / 2.2)
    x = 0.8 * x + 0.2  # 대비를 낮춰 실내에서 본 밝은 창밖처럼
    img = cv2.GaussianBlur((x * 255).clip(0, 255).astype(np.uint8), (0, 0), 10)  # 심도 흐림
    dst = os.path.join(MAIN, "res/drawable-nodpi/window_view.jpg")
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    cv2.imwrite(dst, cv2.resize(img, (540, 780), interpolation=cv2.INTER_AREA), [cv2.IMWRITE_JPEG_QUALITY, 82])


def wood():
    rng = np.random.default_rng(11)
    W, H = 1024, 512

    def noise(sx, sy):  # 가로로 길게 늘린 값 노이즈
        return cv2.resize(rng.random((sy, sx)).astype(np.float32), (W, H), interpolation=cv2.INTER_CUBIC)

    y, _ = np.mgrid[0:H, 0:W].astype(np.float32)
    drift = noise(3, 4) * 55 + noise(6, 8) * 12
    phase = (y + drift) / 17.0 + noise(2, 24) * 2.2
    f = phase - np.floor(phase)
    late = np.exp(-((f - 0.5) ** 2) / 0.012)  # 가는 늦재(어두운 선)
    early = np.exp(-((f - 0.5) ** 2) / 0.08) * 0.35
    streak = noise(16, 256) * 0.6 + noise(48, 512) * 0.4
    pore_mask = cv2.resize(rng.random((H, W // 10)).astype(np.float32), (W, H), interpolation=cv2.INTER_NEAREST) > 0.9
    pore = pore_mask * (late + early > 0.25)
    tone = np.clip(0.55 * late + 0.2 * early + 0.35 * (streak - 0.5) + 0.15 * pore, 0, 1)
    light, dark = np.array([0.82, 0.68, 0.50]), np.array([0.55, 0.40, 0.26])
    albedo = light * (1 - tone[..., None]) + dark * tone[..., None]
    albedo *= (0.94 + 0.06 * noise(4, 3))[..., None]
    out = os.path.join(MAIN, "assets/textures")
    os.makedirs(out, exist_ok=True)
    cv2.imwrite(os.path.join(out, "wood_albedo.jpg"), (albedo[..., ::-1] * 255).clip(0, 255).astype(np.uint8),
                [cv2.IMWRITE_JPEG_QUALITY, 85])
    cv2.imwrite(os.path.join(out, "wood_roughness.jpg"), (np.clip(0.5 + 0.25 * tone, 0, 1) * 255).astype(np.uint8),
                [cv2.IMWRITE_JPEG_QUALITY, 80])


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    ibl(sys.argv[1])
    window_view(sys.argv[2])
    wood()
