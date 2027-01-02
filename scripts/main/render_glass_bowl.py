"""맨 위 선반에서 오늘의 구슬이 떨어지는 작은 유리 그릇 (2027-01-03 사용자 요청, 나무 그릇을 바꿈).

  shelf_bowl.webp        52×24dp. 구슬 뒤에 그리는 것
  shelf_bowl_front.webp  같은 크기. 앞쪽 테 아래의 유리로, 구슬 위에 그려 구슬이 유리 너머로 비친다

무늬 없는 맑은 유리에 손으로 누른 듯 조금 물결치는 테를 두른 흔한 접시 모양이고, 특정 제품의 모양을 옮기지 않았다.
유리는 모래시계처럼 흰 벽과 검은 벽 앞에서 한 번씩 찍어 투과와 반사를 따로 얻는다(render_hourglass.py).
사용: python3 scripts/main/render_glass_bowl.py <임시폴더>   (저장소 루트에서)
"""
import math
import os
import sys

import cv2
import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from render_hourglass import clear_picture, glow, window_light  # noqa: E402
from render_props import CM, LIST, camera, save, shade_only, unseen  # noqa: E402
from render_room import box, catcher, glass, light, mesh_object, plain, reset, shoot, world  # noqa: E402

SCALE = 6                  # 1dp = 6px
W_DP, H_DP, BASE_DP = 52, 24, 5     # 그림 크기와, 바닥(z=0)이 그림 아래에서 떨어진 거리. EventShelfBead.kt 와 같아야 한다
DIST, HEIGHT = 640, 118
# 옆선 (반지름, 높이) cm: 바깥 바닥 → 두툼한 테 → 안쪽 바닥
PROFILE = [
    (0.001, 0.0), (4.4, 0.0), (5.4, 0.12), (7.2, 1.1), (8.5, 2.7), (9.05, 3.85), (9.12, 4.25), (8.92, 4.52),
    (8.62, 4.50), (8.42, 4.22), (7.85, 3.0), (6.6, 1.65), (4.9, 0.95), (2.4, 0.74), (0.001, 0.72),
]
SEGMENTS = 160


def wave(angle, height):
    """손으로 만든 유리처럼 테가 조금 물결친다. 바닥은 반듯하다. (반지름 배율, 높이 더하기)."""
    k = min(1.0, max(0.0, height - 0.4) / 3.6)
    return (1 + k * (0.022 * math.sin(3 * angle + 0.7) + 0.012 * math.sin(7 * angle + 2.1)),
            k * k * (0.16 * math.sin(4 * angle + 1.3) + 0.08 * math.sin(9 * angle)))


def point(r, z, angle):
    grow, lift = wave(angle, z)
    return r * grow * math.cos(angle), r * grow * math.sin(angle), z + lift


def bowl(mat):
    n = SEGMENTS
    verts = [point(r, z, 2 * math.pi * i / n) for r, z in PROFILE for i in range(n)]
    faces = [(a * n + i, a * n + (i + 1) % n, (a + 1) * n + (i + 1) % n, (a + 1) * n + i)
             for a in range(len(PROFILE) - 1) for i in range(n)]
    return mesh_object("bowl", verts, faces, mat)


def layer(tmp, kind, w, h, k):
    sc = reset()
    sc.cycles.max_bounces = sc.cycles.transmission_bounces = 24
    sc.cycles.seed = 3
    camera(sc, w, h, k, DIST, HEIGHT, h - BASE_DP * SCALE)
    ob = bowl(glass("glass", tint=(0.975, 0.990, 0.982)))
    if kind == "shadow":
        ob.visible_camera = False
        catcher((-60, -16, -1), (60, 16, -0.02))
        world(0.62)
    else:
        shelf = unseen(box("shelf", (-60, -16, -3), (60, 16, -0.03), plain("shelf", (0.62, 0.44, 0.27), 0.6), 0))
        shelf.visible_transmission = False      # 유리 바닥 너머로는 앱의 선반이 비친다
        box("wall", (-11.5, 16.9, -60), (11.5, 17.0, 12), glow(1.0 if kind == "white" else 0.0), 0)
        window_light()
    light("AREA", (-250, -230, 330), (0, 0, 0), 330000, 90)
    return shoot(sc, f"{tmp}/glass_bowl_{kind}.png", 64 if kind == "shadow" else 200).astype(np.float32)


def front_mask(w, h, k):
    """앞쪽 테 아래: 구슬보다 앞에 있는 유리. 테 선부터 아래가 1 이다."""
    focal = k * DIST
    horizon = h - BASE_DP * SCALE - k * HEIGHT
    rim_r, rim_z = max(PROFILE, key=lambda p: p[0])
    line = []
    for angle in np.linspace(math.pi, 2 * math.pi, 240):
        x, y, z = point(rim_r, rim_z + 0.27, angle)
        line.append((w / 2 + focal * x / (y + DIST), horizon - focal * (z - HEIGHT) / (y + DIST)))
    polygon = np.array(line + [(line[-1][0] + 4, h), (line[0][0] - 4, h)], np.int32)
    mask = np.zeros((h, w), np.uint8)
    cv2.fillPoly(mask, [polygon], 255, cv2.LINE_AA)
    return mask.astype(np.float32) / 255


def main(tmp):
    os.makedirs(tmp, exist_ok=True)
    w, h, k = W_DP * SCALE, H_DP * SCALE, SCALE * CM
    kinds = ("white", "black", "shadow")
    # "compose" 를 붙여 부르면 앞서 찍은 석 장을 다시 쓰고 겹치기만 한다
    again = "compose" in sys.argv
    white, black, shadow = (cv2.imread(f"{tmp}/glass_bowl_{kind}.png", cv2.IMREAD_UNCHANGED).astype(np.float32) if again
                            else layer(tmp, kind, w, h, k) for kind in kinds)
    shade = shade_only(shadow.astype(np.uint8), 0.70, 0.10, (40, 12))[..., 3:].astype(np.float32) / 255
    half = PROFILE[6][0] * 1.06 * k
    picture = clear_picture(white, black, shade, half, SCALE).astype(np.float32)
    # 옆선이 먹으로 그은 것처럼 보이지 않게, 어두운 곳일수록 조금 더 비치게 한다
    light_part = picture[..., :3].mean(2) / 255
    picture[..., 3] *= 0.70 + 0.30 * light_part
    mask = front_mask(w, h, k)
    back, front = picture.copy(), picture.copy()
    back[..., 3] *= 1 - mask
    front[..., 3] *= mask
    save(LIST, "shelf_bowl.webp", (back + 0.5).astype(np.uint8), 95)
    save(LIST, "shelf_bowl_front.webp", (front + 0.5).astype(np.uint8), 95)


if __name__ == "__main__":
    main(sys.argv[1])
