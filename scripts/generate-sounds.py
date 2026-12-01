#!/usr/bin/env python3
# 구슬 병 효과음 합성 (core/jarscene/src/main/assets/sounds). 실행: scripts/generate-sounds.py core/jarscene/src/main/assets/sounds
import numpy as np, wave, sys
SR=44100
def save(name, x):
    x = x/np.max(np.abs(x))*0.9
    d=(x*32767).astype('<i2')
    with wave.open(name,'wb') as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(d.tobytes())
rng=np.random.default_rng(3)
def glass(dur=0.45):
    t=np.arange(int(SR*dur))/SR
    # 얇은 유리잔을 손톱으로 친 소리: 비조화 배음 + 빠른 어택, 높은 배음일수록 빨리 사라짐
    parts=[(2350,1.0,5.5),(3810,0.55,8),(5620,0.35,12),(7900,0.18,18)]
    x=sum(a*np.sin(2*np.pi*f*t+rng.uniform(0,6))*np.exp(-d*t) for f,a,d in parts)
    click=rng.normal(0,1,len(t))*np.exp(-t*900)*0.4
    return (x+click)*(1-np.exp(-t*4000))
def bead(dur=0.12):
    t=np.arange(int(SR*dur))/SR
    # 매트한 구슬끼리 부딪는 짧고 둔한 '톡'
    parts=[(1650,1.0,45),(2900,0.4,70),(4400,0.2,110)]
    x=sum(a*np.sin(2*np.pi*f*t+rng.uniform(0,6))*np.exp(-d*t) for f,a,d in parts)
    noise=np.convolve(rng.normal(0,1,len(t)),np.ones(6)/6,'same')*np.exp(-t*400)*0.5
    return (x+noise)*(1-np.exp(-t*3000))
save(sys.argv[1]+'/glass.wav', glass())
save(sys.argv[1]+'/bead.wav', bead())
