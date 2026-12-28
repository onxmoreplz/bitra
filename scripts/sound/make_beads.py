"""구슬이 부딪히는 소리를 식으로 만든다 (녹음을 쓰지 않는다, 2026-12-28).

나무 구슬이 닿는 짧은 순간(hard 0.2ms, soft 0.6ms)이 나무와 유리병을 울린다고 본다. 살살 닿으면 닿는 시간이 길어 높은 음이 덜 난다.
- wood: 쌓인 구슬에 닿는 소리. 짧고 따뜻한 "톡".
- glass: 유리 바닥·벽에 닿는 소리. 같은 나무 소리에 병 속 공기의 낮은 울림과 맑은 유리 음이 얹힌다.
사용: python3 scripts/sound/make_beads.py [유리 울림 배수] [내보낼 폴더]   (저장소 루트에서, ffmpeg 필요)
"""
import os
import subprocess
import sys

import numpy as np

RATE, SECONDS = 48000, 0.32
OUT = "core/jarscene/src/main/assets/sounds"
# (높이 Hz, 크기, 사라지는 시간 s)
WOOD = ((430, 0.30, 0.013), (980, 0.62, 0.011), (1670, 1.00, 0.015), (2560, 0.60, 0.009), (3940, 0.36, 0.0055), (6150, 0.18, 0.003))
AIR = ((680, 0.38, 0.030),)
GLASS = ((2090, 0.30, 0.030), (3380, 0.17, 0.024), (4910, 0.08, 0.016), (7320, 0.035, 0.010))
# 유리 음을 키우고 늘이는 배수. 1 이면 거의 나무 소리만 난다 (2026-12-28 사용자가 들어 보고 2.6 을 골랐다)
GLASS_RING = 2.6
CONTACT = {"hard": 0.0002, "soft": 0.0006}


def ring(t, modes, rng, detune):
    return sum(
        a * rng.uniform(0.85, 1.15) * np.exp(-t / d) * np.sin(2 * np.pi * f * rng.uniform(1 - detune, 1 + detune) * t)
        for f, a, d in modes
    )


def bead(surface, touch, seed, glass=1.0):
    rng = np.random.default_rng(seed)
    t = np.arange(int(RATE * SECONDS)) / RATE
    wave = ring(t, WOOD, rng, 0.025)
    if surface == "glass":
        # 울림 배수를 키우면 유리 음이 커지고 오래간다
        glassy = tuple((f, a * glass, d * (0.5 + 0.5 * glass)) for f, a, d in GLASS)
        wave = 0.8 * wave + ring(t, AIR, rng, 0.02) + ring(t, glassy, rng, 0.004)
    # 나무 겉면이 스치는 까슬한 결
    grain = np.convolve(rng.normal(0, 1, t.size), np.ones(5) / 5, "same") * np.exp(-t / 0.0016)
    wave = wave + 0.55 * grain
    n = max(int(CONTACT[touch] * RATE), 3)
    push = np.sin(np.pi * (np.arange(n) + 0.5) / n)
    wave = np.convolve(wave, push / push.sum())[: t.size]
    # 방 안에서 듣는 듯한 아주 옅은 꼬리
    tail = rng.normal(0, 1, t.size) * np.exp(-t / 0.055) * (1 - np.exp(-t / 0.004))
    tail = np.convolve(tail, np.hanning(24) / np.hanning(24).sum(), "same")
    room = np.fft.irfft(np.fft.rfft(wave, 2 * t.size) * np.fft.rfft(tail, 2 * t.size))[: t.size]
    wave = wave / np.abs(wave).max() + 0.05 * room / np.abs(room).max()
    wave *= np.clip((SECONDS - t) / 0.08, 0, 1)
    return wave / np.abs(wave).max() * 0.9


def save(wave, path):
    pcm = (wave * 32767).astype("<i2").tobytes()
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "s16le", "-ar", str(RATE), "-ac", "1", "-i", "-",
                    "-c:a", "libvorbis", "-q:a", "5", path], input=pcm, check=True)


if __name__ == "__main__":
    amount = float(sys.argv[1]) if len(sys.argv) > 1 else GLASS_RING
    out = sys.argv[2] if len(sys.argv) > 2 else OUT
    os.makedirs(out, exist_ok=True)
    for s, surface in enumerate(("wood", "glass")):
        for h, (touch, variants) in enumerate((("hard", 3), ("soft", 2))):
            for v in range(variants):
                save(bead(surface, touch, 100 * s + 10 * h + v, amount), f"{out}/{surface}_{touch}_{v + 1}.ogg")
