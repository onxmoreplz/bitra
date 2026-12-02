#!/usr/bin/env python3
"""
유리병 장면의 실사 리소스를 다시 만든다. 결과물은 저장소에 커밋되어 있고, 바꿀 때만 실행한다.

만드는 것 (core/jarscene/src/main/ 아래):
  assets/ibl/room_ibl.ktx           반사·확산광 환경 (cmgen, KTX 1, R11F_G11F_B10F 큐브맵 + SH)

원본 (Poly Haven, CC0):
  실내: "Lebombo" 512px EXR — npm 패키지 @pmndrs/assets 의 hdri/apartment.exr.js (base64)
  (창 너머 배경은 사진 한 장이다. 이 스크립트가 만들지 않는다: res/drawable-nodpi/room_backdrop.jpg)

필요: python3, numpy, opencv-python, OpenEXR, Filament 1.74 cmgen
사용법: CMGEN=/path/to/cmgen scripts/generate-scene-assets.py <apartment.exr>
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


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    ibl(sys.argv[1])
