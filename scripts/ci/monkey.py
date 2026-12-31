#!/usr/bin/env python3
"""켜져 있는 에뮬레이터에서 앱을 무작위로 누르며 괴롭혀, 앱이 죽는지 본다 (.github/workflows/monkey.yml).

한 바퀴마다 앱의 상태(처음 켠 사람, 기록이 있는 사람, 밤, 폴드, 비행기 모드…)를 바꿔 차려 놓고 `adb shell monkey` 를 돌린다.
그 사이에 앱을 내보냈다 되돌리고, 프로세스를 죽이고, 화면을 접었다 편다. 같은 씨앗이면 같은 차례로 괴롭힌다
(기기의 속도에 따라 똑같이 되풀이되지 않을 수는 있다).

실패로 보는 것: 앱의 크래시(자바·네이티브), 괴롭힌 뒤 앱이 다시 켜지지 않음, DB 손상, 하루 최대 수(10알)를 넘은 구슬.
멈춤(ANR)은 적기만 한다: CI 의 에뮬레이터는 느려서 앱 탓이 아닌 멈춤이 섞인다.

사용: python3 scripts/ci/monkey.py <apk> <결과 폴더> [--minutes 50] [--seed 1] [--only 밤]
"""
import argparse
import datetime
import pathlib
import random
import re
import shutil
import sqlite3
import subprocess
import sys
import tempfile
import threading
import time

PKG = "com.habittracker.bitra"
DATA = f"/data/data/{PKG}"
SEEDER = pathlib.Path(__file__).with_name("seed_emulator_db.py")
MOST_BEADS_A_DAY = 10
DAY = 86_400_000
EVENTS = 3000
# 백 단위로 준다. 남는 몫은 monkey 가 나머지 종류에 나눈다
MIX = {"touch": 52, "motion": 22, "nav": 4, "majornav": 4, "syskeys": 4, "appswitch": 3, "anyevent": 11}

# 이름: 기록(None 이면 처음 켠 사람), 기기의 시각, 언어, 덧붙이는 조건
PROFILES = {
    "처음 켠 사람": (None, 12, "ko-KR", ()),
    "기록이 있는 사람": ("few", 12, "ko-KR", ()),
    "밤": ("few", 21, "ko-KR", ()),
    "영어·폴드": ("few", 12, "en-US", ("fold",)),
    "병이 많은 사람": ("many", 12, "ko-KR", ()),
    "화면을 바로 버리는 기기": ("few", 12, "ko-KR", ("forget",)),
    "비행기 모드": ("few", 12, "ko-KR", ("offline",)),
}


def adb(*args, timeout=60, binary=False):
    """실패해도 멈추지 않는다: 에뮬레이터가 살아 있는지는 alive() 로 따로 본다."""
    try:
        done = subprocess.run(["adb", *args], capture_output=True, timeout=timeout, check=False)
    except subprocess.TimeoutExpired:
        return b"" if binary else ""
    return done.stdout if binary else done.stdout.decode("utf-8", "replace").replace("\r", "")


def sh(command, timeout=60):
    return adb("shell", command, timeout=timeout)


def alive():
    return sh("echo ok").strip() == "ok"


def become_root():
    for _ in range(10):
        time.sleep(5)
        adb("wait-for-device")
        adb("root")
        time.sleep(3)
        adb("wait-for-device")
        if sh("id -u").strip() == "0":
            return
    sys.exit("adb root 가 되지 않는다")


def set_hour(hour):
    """기기의 시간대를 옮겨 그 시각으로 보이게 한다. UTC 와의 차이(시간)를 돌려준다."""
    off = (hour - datetime.datetime.now(datetime.timezone.utc).hour + 12) % 24 - 12
    # Etc/GMT 의 부호는 거꾸로다
    zone = "Etc/GMT" if off == 0 else f"Etc/GMT{-off:+d}"
    sh(f"cmd alarm set-timezone {zone}")
    return off


def launch(wait):
    sh(f"am start -W -n {PKG}/.MainActivity", timeout=90)
    time.sleep(wait)


def on_splash():
    """지금 화면이 시작 화면(흰 바탕에 병과 bitra)인지. 병이 놓이기 전 높이의 띠가 온통 흰색이면 그렇다고 본다."""
    raw = adb("exec-out", "screencap", binary=True, timeout=20)
    if len(raw) < 16:
        return False
    width, height = (int.from_bytes(raw[i : i + 4], "little") for i in (0, 4))
    row = width * 4
    start = len(raw) - row * height
    band = raw[start + row * (height * 14 // 100) : start + row * (height * 36 // 100)]
    return bool(band) and band.count(255) == len(band)


def leaves_splash(wait=45):
    """[wait]초 안에 시작 화면이 걷히는지. 에뮬레이터가 느려 넉넉히 기다린다."""
    until = time.time() + wait
    while time.time() < until:
        time.sleep(3)
        if PKG in focus() and not on_splash():
            return True
    return False


def focus():
    return "".join(re.findall(r"mCurrentFocus=.*", sh("dumpsys window")))


def home():
    sh("input keyevent 3")


def from_launcher():
    sh(f"monkey -p {PKG} -c android.intent.category.LAUNCHER 1")


def left_early():
    """켜자마자 홈으로 나갔다가 돌아온다."""
    sh(f"am start -n {PKG}/.MainActivity")
    time.sleep(1)
    home()
    time.sleep(4)
    from_launcher()


def left_and_killed():
    launch(12)
    home()
    time.sleep(2)
    sh(f"am kill {PKG}")
    from_launcher()


def warm_after_finish():
    """프로세스는 살아 있고 화면만 새로 만들어진다."""
    launch(12)
    sh(f"am start -n {PKG}/.MainActivity --activity-clear-task --activity-new-task")


def from_link_while_open():
    launch(12)
    from_link()


def from_launcher_while_open():
    """처음 켠 방법과 달라, 막지 않으면 화면이 하나 더 쌓인다."""
    launch(12)
    from_launcher()


def from_link():
    sh(f"am start -a android.intent.action.VIEW -d https://bitra-e7025.web.app/j/ABCDEF -n {PKG}/.MainActivity")


LAUNCHES = {
    "앱 아이콘으로": from_launcher,
    "다른 앱이나 알림에서": lambda: sh(f"am start -n {PKG}/.MainActivity"),
    "초대 링크로": from_link,
    "켜 둔 채 초대 링크로": from_link_while_open,
    "켜 둔 채 앱 아이콘으로": from_launcher_while_open,
    "켜자마자 나갔다 돌아와서": left_early,
    "시스템이 내린 뒤 돌아와서": left_and_killed,
    "화면만 새로 만들어져서": warm_after_finish,
}


def explain_stuck(folder):
    """시작 화면에 멈춘 순간의 화면·뷰·창·기록과, 나갔다 오면 풀리는지를 남긴다."""
    folder.mkdir(parents=True)
    (folder / "screen.png").write_bytes(adb("exec-out", "screencap", "-p", binary=True, timeout=20))
    for name, command in {
        "views": f"dumpsys activity {PKG}/.MainActivity",
        "windows": "dumpsys window windows",
        "activities": "dumpsys activity activities",
        "log": "logcat -d -v time -t 2500",
    }.items():
        (folder / f"{name}.txt").write_text(sh(command))
    sh(f"kill -3 $(pidof {PKG})")
    home()
    time.sleep(3)
    from_launcher()
    again = "풀림" if leaves_splash(25) else "그대로 멈춤"
    print(f"  나갔다 오면: {again}", flush=True)


def stuck_launches(db_name, seeds, out):
    """켜는 방법마다 시작 화면이 걷히는지 본다. 걷히지 않은 방법의 이름을 돌려준다."""
    set_up("기록이 있는 사람", db_name, seeds)
    stuck = []
    for i, (name, start) in enumerate(LAUNCHES.items()):
        sh(f"am force-stop {PKG}")
        time.sleep(2)
        start()
        ok = leaves_splash()
        print(f"켜기: {name} - {'켜짐' if ok else '시작 화면에 멈춤'}", flush=True)
        if not ok:
            stuck.append(name)
            explain_stuck(out / f"stuck_{i}")
    return stuck


def own():
    user = sh(f"stat -c %U {DATA}").strip()
    sh(f"mkdir -p {DATA}/shared_prefs; chown -R {user}:{user} {DATA}/databases {DATA}/shared_prefs; restorecon -R {DATA}")


def pull_db(name, folder):
    for tail in ("", "-wal"):
        adb("pull", f"{DATA}/databases/{name}{tail}", f"{folder}/{name}{tail}")
    return pathlib.Path(folder, name)


def make_seeds(folder):
    """앱이 만든 빈 DB 에 시험 기록을 넣어 둔다: 조금 있는 것(few)과 병이 마흔 개인 것(many)."""
    adb("logcat", "-c")
    launch(20)
    sh(f"am force-stop {PKG}")
    names = [n for n in sh(f"ls {DATA}/databases").split() if n.endswith(".db") and "habit" in n.lower()]
    if not names:
        sys.exit("앱의 DB 를 찾지 못했다: 앱이 켜지지 않았을 수 있다\n" + adb("logcat", "-d", "-b", "crash"))
    empty = pull_db(names[0], folder)
    db = sqlite3.connect(empty)
    db.execute("PRAGMA wal_checkpoint(TRUNCATE)")
    db.close()
    seeds = {}
    for kind in ("few", "many"):
        seeds[kind] = pathlib.Path(folder, f"{kind}.db")
        shutil.copy(empty, seeds[kind])
        subprocess.run([sys.executable, str(SEEDER), str(seeds[kind])], check=True)
    add_many_jars(seeds["many"])
    return names[0], seeds


def add_many_jars(path):
    db = sqlite3.connect(path)
    now = int(time.time() * 1000)
    today = now // DAY
    for i in range(36):
        size = (14, 30, 100)[i % 3]
        beads, sealed = size * 2 + 5, size * 2
        db.execute(
            "INSERT INTO habits (id,title,start_epoch_day,bead_style,created_at,updated_at,jar_capacity,daily_limit,sealed_at_beads)"
            " VALUES (?,?,?,?,?,?,?,?,?)",
            (f"m{i}", f"습관 {i} 이름이 조금 긴 병", today - 200, ("WOOD", "WHITE")[i % 2], now - 200 * DAY, now, size, 3, sealed),
        )
        for n in range(beads):
            at = now - 60_000 - (beads - n) * DAY // 2
            note = "오래 남기고 싶은 하루" if n % 9 == 0 else None
            db.execute(
                "INSERT INTO bead_drops (id,habit_id,dropped_at,updated_at,note) VALUES (?,?,?,?,?)",
                (f"m{i}-{n:03d}", f"m{i}", at, at, note),
            )
    db.commit()
    db.close()


def set_up(profile, db_name, seeds):
    records, hour, locale, extras = PROFILES[profile]
    sh(f"am force-stop {PKG}")
    sh(f"pm clear {PKG}")
    sh(f"pm grant {PKG} android.permission.POST_NOTIFICATIONS")
    sh(f"cmd locale set-app-locales {PKG} --locales {locale}")
    off = set_hour(hour)
    sh(f"settings put global always_finish_activities {int('forget' in extras)}")
    sh(f"cmd connectivity airplane-mode {'enable' if 'offline' in extras else 'disable'}")
    unfold("fold" in extras)
    if records:
        prefs = "<?xml version='1.0' encoding='utf-8'?><map><boolean name=\"onboarding_completed\" value=\"true\" /></map>"
        with tempfile.NamedTemporaryFile("w", suffix=".xml") as file:
            file.write(prefs)
            file.flush()
            sh(f"mkdir -p {DATA}/shared_prefs {DATA}/databases")
            adb("push", file.name, f"{DATA}/shared_prefs/bitra_app.xml")
        adb("push", str(seeds[records]), f"{DATA}/databases/{db_name}")
        own()
    launch(20)
    return off


def unfold(on):
    sh("wm size 1812x2176; wm density 420" if on else "wm size reset; wm density reset")


class Trouble(threading.Thread):
    """monkey 가 누르는 동안 앱 밖에서 벌어지는 일. 마지막 화면 몇 장도 남긴다."""

    def __init__(self, seed, folder):
        super().__init__(daemon=True)
        self.dice = random.Random(seed)
        self.folder = folder
        self.over = threading.Event()
        self.log = []
        self.looks = 0
        self.in_app = 0

    def look(self):
        """지금 앞에 있는 것이 이 앱인지 세고, 가끔 화면을 남긴다: 엉뚱한 화면만 눌렀다면 "죽지 않음"은 뜻이 없다."""
        self.looks += 1
        self.in_app += PKG in focus() and not on_splash()
        shot = adb("exec-out", "screencap", "-p", binary=True, timeout=20)
        if shot:
            (self.folder / f"last_{self.looks % 3}.png").write_bytes(shot)
            if self.looks % 8 == 4:
                (self.folder / f"seen_{self.looks:02d}.png").write_bytes(shot)

    def run(self):
        turn = 0
        while not self.over.wait(12):
            sh("input keyevent 224")
            self.look()
            turn += 1
            if turn % 5 == 0:
                what = self.dice.choice([self.leave, self.kill, self.fold, self.write, self.stop])
                self.log.append(f"{datetime.datetime.now():%H:%M:%S} {what.__name__}")
                what()

    def leave(self):
        sh("input keyevent 3")
        self.over.wait(3)
        launch(0)

    def kill(self):
        """쓰던 앱을 시스템이 메모리에서 내렸다가 되돌아온 것처럼."""
        sh("input keyevent 3")
        self.over.wait(2)
        sh(f"am kill {PKG}")
        launch(0)

    def stop(self):
        sh(f"am force-stop {PKG}")
        launch(0)

    def fold(self):
        unfold(True)
        self.over.wait(8)
        unfold(False)

    def write(self):
        sh(f"input text {'bead%s' * self.dice.randint(1, 40)}")


def crashes():
    """이 앱의 크래시 기록을 하나씩 나눠 돌려준다."""
    text = adb("logcat", "-d", "-b", "crash", "-v", "raw")
    parts = re.split(r"(?=FATAL EXCEPTION|\*\*\* \*\*\* \*\*\*)", text)
    return [p.strip() for p in parts if f"Process: {PKG}," in p or f">>> {PKG} <<<" in p]


def signature(crash):
    """같은 크래시를 한 번만 세려고, 예외 이름과 앱의 첫 줄로 묶는다."""
    lines = [line.strip() for line in crash.splitlines()]
    causes = [line for line in lines if re.match(r"(Caused by: )?[\w.$]+(Exception|Error)\b", line)]
    ours = [line for line in lines if line.startswith("at com.habittracker")]
    native = [line for line in lines if line.startswith(("signal ", "Abort message"))]
    return " | ".join(((causes[-1:] or native[:1] or lines[:1]) + ours[:1]))[:300]


def broken_records(db_name, folder, off):
    """괴롭힌 뒤의 DB 가 멀쩡한지. 틀린 것을 글로 돌려준다."""
    try:
        db = sqlite3.connect(pull_db(db_name, folder))
        health = db.execute("PRAGMA integrity_check").fetchone()[0]
        too_many = db.execute(
            "SELECT habit_id, COUNT(*) FROM bead_drops WHERE deleted_at IS NULL"
            f" GROUP BY habit_id, (dropped_at + {off * 3_600_000}) / {DAY} HAVING COUNT(*) > {MOST_BEADS_A_DAY}"
        ).fetchall()
        db.close()
    except sqlite3.Error as error:
        return [f"DB 를 읽지 못함: {error}"]
    wrong = [] if health == "ok" else [f"DB 손상: {health[:200]}"]
    return wrong + [f"하루에 {count}알이 담긴 습관 {habit}" for habit, count in too_many]


def check_the_detector():
    """일부러 앱을 죽여 보고 잡아내는지 본다. 못 잡으면 "죽지 않음"을 믿을 수 없다."""
    adb("logcat", "-b", "all", "-c")
    launch(5)
    sh(f"am crash {PKG}")
    time.sleep(5)
    if not crashes():
        sys.exit("일부러 낸 크래시를 잡지 못했다: 크래시 기록을 읽는 방법이 맞지 않는다")
    print("일부러 낸 크래시를 잡았다")


def one_round(number, profile, seed, db_name, seeds, out):
    folder = out / f"round_{number:02d}"
    folder.mkdir(parents=True)
    adb("logcat", "-b", "all", "-c")
    off = set_up(profile, db_name, seeds)
    trouble = Trouble(seed, folder)
    trouble.start()
    mix = " ".join(f"--pct-{kind} {share}" for kind, share in MIX.items())
    log = sh(
        f"monkey -p {PKG} -s {seed} --throttle 100 {mix} --ignore-timeouts --ignore-security-exceptions"
        f" --monitor-native-crashes -v {EVENTS}",
        timeout=900,
    )
    trouble.over.set()
    trouble.join(120)
    unfold(False)
    pressed = re.search(r"Events injected: (\d+)", log)
    # 다 괴롭힌 뒤에도 앱이 켜지는지: 저장된 기록이 앱을 계속 죽게 만들지 않았는지 본다
    sh(f"am force-stop {PKG}")
    launch(15)
    found = crashes()
    problems = [(signature(c), c) for c in found]
    if alive():
        if not found and not sh(f"pidof {PKG}").strip():
            problems.append(("괴롭힌 뒤 앱이 다시 켜지지 않음", ""))
        memory = re.search(r"TOTAL PSS:\s+(\d+)", sh(f"dumpsys meminfo {PKG}"))
        sh(f"am force-stop {PKG}")
        with tempfile.TemporaryDirectory() as temp:
            problems += [(wrong, "") for wrong in broken_records(db_name, temp, off)]
    else:
        memory = None
    anrs = [line for line in adb("logcat", "-d", "-b", "events", "-s", "am_anr").splitlines() if PKG in line]
    if problems or anrs or not pressed or int(pressed.group(1)) < EVENTS:
        (folder / "monkey.txt").write_text(log)
        (folder / "trouble.txt").write_text("\n".join(trouble.log))
        (folder / "crash.txt").write_text("\n\n".join(c for _, c in problems) + "\n\n" + "\n".join(anrs))
        (folder / "logcat.txt").write_text("\n".join(adb("logcat", "-d", "-t", "4000").splitlines()))
    else:
        for last in folder.glob("last_*.png"):
            last.unlink()
    return {
        "profile": profile,
        "seed": seed,
        "pressed": int(pressed.group(1)) if pressed else 0,
        "problems": problems,
        "anrs": len(anrs),
        "in_app": round(100 * trouble.in_app / trouble.looks) if trouble.looks else 0,
        "memory": int(memory.group(1)) // 1024 if memory else None,
    }


def report(rounds, stuck, note, out):
    seen = {f"시작 화면에 멈춤: {name}": ["", ["여러 방법으로 켜 보기"]] for name in stuck}
    for r in rounds:
        for sign, crash in r["problems"]:
            seen.setdefault(sign, [crash, []])[1].append(f"{r['profile']} (씨앗 {r['seed']})")
    lines = [f"# 앱 괴롭히기: {'문제 ' + str(len(seen)) + '가지' if seen else '죽지 않음'}", ""]
    lines += [f"{len(rounds)}바퀴, 모두 {sum(r['pressed'] for r in rounds)}번 누름. {note}", ""]
    lines += ["| 상태 | 씨앗 | 누른 수 | 앱 화면이 보이던 때 | 문제 | 멈춤(ANR) | 끝난 뒤 메모리 |", "|---|---|---|---|---|---|---|"]
    for r in rounds:
        memory = f"{r['memory']}MB" if r["memory"] else "-"
        lines.append(f"| {r['profile']} | {r['seed']} | {r['pressed']} | {r['in_app']}% | {len(r['problems'])} | {r['anrs']} | {memory} |")
    for sign, (crash, where) in seen.items():
        lines += ["", f"## {sign}", "", "나온 곳: " + ", ".join(dict.fromkeys(where))]
        if crash:
            lines += ["", "```", "\n".join(crash.splitlines()[:45]), "```"]
    (out / "summary.md").write_text("\n".join(lines) + "\n")
    print("\n".join(lines))
    return bool(seen)


def main():
    options = argparse.ArgumentParser()
    options.add_argument("apk")
    options.add_argument("out", type=pathlib.Path)
    options.add_argument("--minutes", type=int, default=50)
    options.add_argument("--seed", type=int, default=int(time.time()) // 86_400)
    options.add_argument("--only", default="")
    args = options.parse_args()
    args.out.mkdir(parents=True, exist_ok=True)

    names = [name for name in PROFILES if args.only in name]
    if not names:
        sys.exit(f"그런 상태가 없다: {args.only} ({', '.join(PROFILES)})")
    become_root()
    for setting in ("window_animation_scale 0", "transition_animation_scale 0", "hide_error_dialogs 1", "bitra_bead off", "bitra_olive off"):
        sh(f"settings put global {setting}")
    sh("svc power stayon true")
    # 알림창을 내려 기기 설정을 바꾸지 못하게 한다
    sh("cmd statusbar send-disable-flag statusbar-expansion")
    print(adb("install", "-r", args.apk, timeout=300))

    rounds, note = [], ""
    with tempfile.TemporaryDirectory() as temp:
        db_name, seeds = make_seeds(temp)
        check_the_detector()
        stuck = stuck_launches(db_name, seeds, args.out)
        until = time.time() + args.minutes * 60
        # 하루에 다 돌지 못해도 날마다 다른 상태부터 시작한다
        start = args.seed % len(names)
        while time.time() < until:
            i = len(rounds)
            profile = names[(start + i) % len(names)]
            print(f"--- {i} {profile}", flush=True)
            rounds.append(one_round(i, profile, args.seed * 100 + i, db_name, seeds, args.out))
            if not alive():
                note = "에뮬레이터가 도중에 죽어 일찍 끝났다 (앱 문제가 아닐 수 있다)."
                break
    failed = report(rounds, stuck, note, args.out)
    if args.minutes and not any(r["pressed"] for r in rounds):
        sys.exit("한 번도 누르지 못했다: 괴롭히기 자체가 돌지 않았다")
    if args.minutes and max(r["in_app"] for r in rounds) < 30:
        sys.exit("앱 화면이 거의 보이지 않았다: 시작 화면이나 엉뚱한 화면을 눌렀다")
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()
