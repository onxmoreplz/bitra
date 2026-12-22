"""에뮬레이터 화면을 찍기 전에 앱 DB 사본에 시험 기록을 넣는다 (emulator-shots.sh 가 부른다).

완성해 봉인한 병 두 개(원목·흰색), 오늘 담은 병, 아직 안 담은 병이 한 화면에 보이게 한다.
사용: python3 scripts/ci/seed_emulator_db.py <db 파일>
"""
import datetime
import sqlite3
import sys
import time

DAY = 86_400_000
now = int(time.time() * 1000)
today = (datetime.date.today() - datetime.date(1970, 1, 1)).days
# id, 이름, 구슬 모양, 병 크기, 담은 수, 봉인한 수, 오늘 담았는지
HABITS = [
    ("h1", "물 마시기", "WOOD", 30, 52, 30, True),
    ("h2", "스트레칭", "WHITE", 30, 41, 30, True),
    ("h3", "책 읽기", "WOOD", 100, 34, None, False),
    ("h4", "일찍 자기", "WHITE", 100, 12, None, True),
]

db = sqlite3.connect(sys.argv[1])
for i, (key, title, style, size, beads, sealed, done) in enumerate(HABITS):
    created = now - 60 * DAY + i
    db.execute(
        "INSERT OR REPLACE INTO habits (id,title,start_epoch_day,bead_style,created_at,updated_at,jar_capacity,daily_limit,sealed_at_beads)"
        " VALUES (?,?,?,?,?,?,?,?,?)",
        (key, title, today - 60, style, created, created, size, 3, sealed),
    )
    for n in range(beads):
        # 마지막 한 알이 오늘(또는 어제), 나머지는 하루 두 알씩 거슬러 간다
        at = now - 60_000 - ((beads - 1 - n) // 2) * DAY - (0 if done else DAY)
        db.execute(
            "INSERT OR REPLACE INTO bead_drops (id,habit_id,dropped_at,updated_at) VALUES (?,?,?,?)",
            (f"{key}-{n:03d}", key, at + n, at + n),
        )
for back, body in ((0, "아침에 일어나 스트레칭을 하고 책을 조금 읽었다. 저녁에는 근처 공원을 걸었다."), (2, "점심에 오래 걸었다."), (5, "집 정리를 했다.")):
    day = today - back
    key = (datetime.date(1970, 1, 1) + datetime.timedelta(day)).isoformat()
    at = now - back * DAY
    db.execute("INSERT OR REPLACE INTO diary_entries (id,date_epoch_day,body,created_at,updated_at) VALUES (?,?,?,?,?)", (key, day, body, at, at))
SCHEDULES = [
    # 며칠 뒤, 시각(분), 이름, 종류
    (-18, None, "첫돌", "BABY"),
    (-12, None, "나비 데려온 날", "CAT"),
    (-7, 720, "팀 점심", "EVENT"),
    (-5, None, "우리 결혼기념일", "WEDDING"),
    (0, None, "케이크 사기", "EVENT"),
    (2, None, "엄마 생신", "BIRTHDAY"),
    (2, 1140, "민아랑 저녁", "EVENT"),
    (3, None, "외할머니 생신", "BIRTHDAY"),
    (6, None, "코코 생일", "DOG"),
]
for i, (ahead, minute, title, kind) in enumerate(SCHEDULES):
    db.execute(
        "INSERT OR REPLACE INTO schedules (id,date_epoch_day,minute_of_day,title,created_at,updated_at,kind,yearly) VALUES (?,?,?,?,?,?,?,?)",
        (f"s{i}", today + ahead, minute, title, now, now, kind, int(kind != "EVENT")),
    )
db.commit()
db.execute("PRAGMA wal_checkpoint(TRUNCATE)")
db.close()
