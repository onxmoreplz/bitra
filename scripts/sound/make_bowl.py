"""모래가 다 흘렀을 때 울리는 소리: 놋그릇을 부드럽게 한 번 친 소리를 식으로 만든다 (녹음을 쓰지 않는다, 2026-12-27).

음마다 아주 조금 어긋난 짝을 두어 천천히 맥놀이치고, 높은 음부터 먼저 사라진다.
사용: python3 scripts/sound/make_bowl.py   (저장소 루트에서, ffmpeg 필요) → feature/hourglass/src/main/res/raw/hourglass_bowl.ogg
"""
import os
import subprocess

import numpy as np

RATE, SECONDS = 44100, 6.5
OUT = "feature/hourglass/src/main/res/raw/hourglass_bowl.ogg"
# (높이 Hz, 크기, 사라지는 시간 s, 짝과의 차이 Hz)
PARTIALS = ((262, 1.00, 2.6, 0.7), (724, 0.46, 1.7, 1.1), (1362, 0.17, 0.9, 1.6), (2130, 0.06, 0.45, 2.3))

if __name__ == "__main__":
    t = np.arange(int(RATE * SECONDS)) / RATE
    wave = sum(a * np.exp(-t / d) * (np.sin(2 * np.pi * f * t) + 0.7 * np.sin(2 * np.pi * (f + b) * t)) for f, a, d, b in PARTIALS)
    # 채로 치는 순간이 딱딱하지 않게 서서히 커지고, 끝은 0 으로 잦아든다
    wave *= (1 - np.exp(-t / 0.012)) * np.clip((SECONDS - t) / 1.2, 0, 1)
    pcm = (wave / np.abs(wave).max() * 0.62 * 32767).astype("<i2").tobytes()
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "s16le", "-ar", str(RATE), "-ac", "1", "-i", "-",
                    "-c:a", "libvorbis", "-q:a", "3", OUT], input=pcm, check=True)
    print(OUT, os.path.getsize(OUT) // 1024, "KB")
