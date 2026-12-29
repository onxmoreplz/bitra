#!/usr/bin/env bash
# Play 포그라운드 서비스 신고용 시연 영상: 모래시계를 1분으로 뒤집고, 진행 알림과 끝 알림까지 녹화한다.
set -euo pipefail
APK=app/build/outputs/apk/debug/app-debug.apk
PKG=com.habittracker.bitra
DATA=/data/data/$PKG
OUT=hourglass-video
mkdir -p "$OUT"
start() { adb shell am start -W -n "$PKG/.MainActivity" | grep -E "Status|TotalTime"; sleep "${1:-12}"; }
tap() {
  adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1 || true
  adb pull /sdcard/ui.xml /tmp/ui.xml > /dev/null
  local at
  at=$(python3 - "$1" <<'PY'
import re, sys
nodes = re.findall(r"<node [^>]*>", open("/tmp/ui.xml", encoding="utf-8").read())
label = lambda node: "".join(re.findall(r'(?:text|content-desc)="([^"]*)"', node))
# 글자가 똑같은 것을 먼저, 없으면 들어 있는 것을 찾는다
for node in sorted(nodes, key=lambda n: label(n) != sys.argv[1]):
    if sys.argv[1] in label(node):
        a, b, c, d = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', node).groups())
        print((a + c) // 2, (b + d) // 2)
        break
PY
)
  if [ -z "$at" ]; then echo "not found: $1"; return 1; fi
  adb shell input tap $at
}
prefs() {
  cat > /tmp/bitra_app.xml <<XML
<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <boolean name="onboarding_completed" value="true" />
    <int name="app_active_hours" value="$1" />
    <int name="app_seen_growth_stage" value="20" />
</map>
XML
  adb push /tmp/bitra_app.xml "$DATA/shared_prefs/bitra_app.xml" > /dev/null
  own
}
local_hour() {
  local off=$(($1 - 10#$(date -u +%H))) zone=Etc/GMT
  [ $off -gt 0 ] && zone="Etc/GMT-$off"
  [ $off -lt 0 ] && zone="Etc/GMT+$((-off))"
  adb shell cmd alarm set-timezone "$zone"; echo "timezone $(adb shell getprop persist.sys.timezone | tr -d '\r') $(adb shell date +%R | tr -d '\r')"
}
own() {
  local user
  user=$(adb shell stat -c %U "$DATA" | tr -d '\r')
  adb shell "chown -R $user:$user $DATA/databases $DATA/shared_prefs && restorecon -R $DATA"
}
# 부팅 직후에는 adb 연결이 잠깐 끊길 수 있어 root 가 될 때까지 되풀이한다
for _ in $(seq 10); do
  sleep 5
  adb wait-for-device
  adb root || true
  sleep 3
  adb wait-for-device
  [ "$(adb shell id -u | tr -d '\r')" = 0 ] && break
done
adb install -r "$APK"
adb shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS
local_hour 12
start 15
adb shell am force-stop "$PKG"
prefs 1
start 40
adb shell screenrecord --time-limit 170 --bit-rate 4000000 /sdcard/hourglass.mp4 &
REC=$!
sleep 3
tap "Open hourglass timer"; sleep 10
adb shell input swipe 400 600 400 2000 700; sleep 5
tap "Turn over"; sleep 10
adb shell input keyevent 3; sleep 3
adb shell cmd statusbar expand-notifications; sleep 10
adb shell cmd statusbar collapse; sleep 40
adb shell cmd statusbar expand-notifications; sleep 8
adb shell dumpsys notification --noredact | grep "android.title=" | head -5 || true
adb shell pkill -INT screenrecord || true
wait $REC || true
sleep 3
adb pull /sdcard/hourglass.mp4 "$OUT/hourglass.mp4"
