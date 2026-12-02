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
    """꿀색 원목(아카시아·오크 계열) 결. 가로로 흐르는 물결 결 + 잔 섬유 + 도관 자국 + 색 얼룩."""
    rng = np.random.default_rng(11)
    W, H = 1024, 512

    def noise(sx, sy):  # 값 노이즈 (sx, sy 칸을 W×H 로 부드럽게 키운다)
        return cv2.resize(rng.random((sy, sx)).astype(np.float32), (W, H), interpolation=cv2.INTER_CUBIC)

    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    # 나이테: 결이 가로로 흐르되 천천히 굽이쳐 산(山) 모양 무늬가 생긴다
    warp = noise(3, 3) * 38 + noise(8, 5) * 9
    phase = (yy + warp) / 15.0 + noise(2, 30) * 3.0  # 간격을 불규칙하게
    f = phase - np.floor(phase)
    ring = (np.exp(-((f - 0.55) ** 2) / 0.015) * 0.45 + np.exp(-((f - 0.55) ** 2) / 0.12) * 0.25) * (0.4 + 1.2 * noise(2, 9))
    # 잔 섬유: 가로로 아주 길게 늘인 노이즈
    fibre = cv2.resize(rng.random((H, 12)).astype(np.float32), (W, H), interpolation=cv2.INTER_CUBIC)
    fibre = 0.6 * fibre + 0.4 * cv2.resize(rng.random((H // 2, 40)).astype(np.float32), (W, H), interpolation=cv2.INTER_CUBIC)
    # 도관 자국: 짧은 가로 점선
    pore = (cv2.resize(rng.random((H, W // 14)).astype(np.float32), (W, H), interpolation=cv2.INTER_NEAREST) > 0.93)
    pore = pore & (ring > 0.25)
    pore = cv2.GaussianBlur(pore.astype(np.float32), (0, 0), 0.8)
    blotch = noise(5, 3)  # 판 전체의 색 얼룩
    streak = noise(3, 40)  # 곳곳의 어두운 결 줄
    tone = np.clip(0.45 * ring + 0.55 * (fibre - 0.5) + 0.30 * pore + 0.45 * (blotch - 0.5) + 0.35 * (streak - 0.5), 0, 1)
    light, dark = np.array([0.88, 0.70, 0.46]), np.array([0.60, 0.40, 0.22])
    albedo = light * (1 - tone[..., None]) + dark * tone[..., None]
    # 장면 안에서 베이지로 바래 보이지 않게 채도를 조금 높인다
    albedo = np.clip(albedo * np.array([1.0, 0.97, 0.93]), 0, 1)
    rough = np.clip(0.36 + 0.22 * tone + 0.25 * pore + 0.06 * (fibre - 0.5), 0.2, 0.9)
    out = os.path.join(MAIN, "assets/textures")
    os.makedirs(out, exist_ok=True)
    cv2.imwrite(os.path.join(out, "wood_albedo.jpg"), (albedo[..., ::-1] * 255).clip(0, 255).astype(np.uint8),
                [cv2.IMWRITE_JPEG_QUALITY, 88])
    cv2.imwrite(os.path.join(out, "wood_roughness.jpg"), (rough * 255).astype(np.uint8), [cv2.IMWRITE_JPEG_QUALITY, 85])


if __name__ == "__main__":
    if sys.argv[1:] == ["--wood-only"]:  # 트레이 나뭇결만 다시 만든다 (원본 HDR 불필요)
        wood()
        sys.exit(0)
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    ibl(sys.argv[1])
    window_view(sys.argv[2])
    wood()
