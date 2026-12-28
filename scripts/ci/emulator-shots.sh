#!/usr/bin/env bash
# 켜져 있는 에뮬레이터에 debug APK 를 설치해 실제로 실행하고 화면을 찍는다 (.github/workflows/emulator-shots.yml).
# adb root 가 되는 이미지(google_apis)가 필요하다. 시험 기록은 앱 DB 에 직접 넣는다.
set -euo pipefail
APK=app/build/outputs/apk/debug/app-debug.apk
PKG=com.habittracker.bitra
OUT=${1:-emulator-shots}
DATA=/data/data/$PKG
mkdir -p "$OUT"

# 에뮬레이터가 통째로 죽을 때가 있어, 그때 러너의 메모리가 모자랐는지 볼 수 있게 5초마다 적어 둔다
(while sleep 5; do echo "$(date +%T) $(free -m | awk '/Mem/ {print "used " $3 " of " $2}') emulator $(ps -eo rss,comm | awk '/qemu-system/ {print int($1 / 1024)}')"; done > "$OUT/host.txt") &
WATCH=$!
trap 'kill $WATCH; tail -3 "$OUT/host.txt"; sudo dmesg | tail -8 || true' EXIT

# ONLY=detail,fold 처럼 주면 그 구간만 찍는다. 비우면 모두 찍는다
part() { [ -z "${ONLY:-}" ] || [[ ",$ONLY," == *",$1,"* ]]; }
gpu() { adb shell dumpsys gfxinfo "$PKG" | grep -E -A1 "Janky frames:|50th percentile|90th percentile|Total GPU memory usage" > "$OUT/$1.txt" || true; }
shot() { adb exec-out screencap -p > "$OUT/$1.png"; echo "shot $1"; }
start() { adb shell am start -W -n "$PKG/.MainActivity" | grep -E "Status|TotalTime"; sleep "${1:-12}"; }
bottom() { for _ in 1 2 3 4 5; do adb shell input swipe 540 1700 540 500 250; sleep 1; done; sleep 15; }
# 화면에서 글자나 설명으로 찾아 누른다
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
# 화면의 빛은 시간대를 따르므로, 언제 돌려도 같은 시각으로 보이게 기기의 시간대를 옮긴다. 날짜는 UTC 와 같게 둔다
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
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb install -r "$APK"
adb shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS || true
adb shell cmd locale set-app-locales "$PKG" --locales ko-KR || true
adb logcat -c
local_hour 12
start 15
shot 00_first_run

adb shell am force-stop "$PKG"
rm -rf /tmp/db && mkdir /tmp/db
DB=$(adb shell "ls $DATA/databases" | tr -d '\r' | grep '\.db$' | grep -i habit | head -1)
echo "db: $DB"
adb pull "$DATA/databases/$DB" /tmp/db/ > /dev/null
adb pull "$DATA/databases/$DB-wal" /tmp/db/ > /dev/null 2>&1 || true
python3 scripts/ci/seed_emulator_db.py "/tmp/db/$DB"
adb shell "rm -f $DATA/databases/$DB-wal $DATA/databases/$DB-shm"
adb push "/tmp/db/$DB" "$DATA/databases/$DB" > /dev/null

prefs 2000
if part room; then
start 45
shot 01_main_top
bottom
shot 02_main_room_tree
gpu gpu_day
tap "올리브나무, 21단계" && sleep 6 && shot 36_olive_status && adb shell input keyevent 4 && sleep 4 || true
tap "보관함" && sleep 25 && shot 03_archive || true
adb shell am force-stop "$PKG"
start 30
tap "다이어리 열기" && sleep 12 && shot 11_diary_list || true
tap "모아보기" && sleep 6 && shot 14_diary_feed || true
# 새벽(UTC)에 돌면 목록이 어제를 골라 두므로 모아보기에서 글을 연다
tap "아침에 일어나" && sleep 8 && shot 12_diary_editor || true
tap "이전 일기" && sleep 4 && shot 24_diary_older || true
tap "수정" && sleep 6 || true
shot 13_diary_editor_keyboard
adb shell am force-stop "$PKG"
fi
prefs 1
if part room; then
start 45
shot 04_main_top_small_tree
bottom
shot 05_main_room_cabinet
adb shell am force-stop "$PKG"
fi
if part hourglass; then
# 모래시계: 1분으로 맞춰 뒤집고, 도는 순간·흐르는 동안·진행 알림·다 흐른 알림을 본다. 끝을 기다리는 동안 화면은 끈다
start 30
tap "모래시계 타이머 열기" && sleep 10 && shot 80_hourglass || true
adb shell input swipe 400 1200 400 700 500; sleep 3; shot 81_hourglass_more
adb shell input swipe 400 600 400 2000 700; sleep 3; shot 82_hourglass_one_minute
tap "뒤집기" && sleep 6 && shot 83_hourglass_running || true
tap "계속" && sleep 4 && tap "허용" && sleep 3 || true
adb shell cmd statusbar expand-notifications; sleep 3; shot 84_hourglass_notification; adb shell cmd statusbar collapse; sleep 2
shot 85_hourglass_running_later
adb shell input keyevent 4; sleep 5; shot 86_main_hourglass_running
adb shell input keyevent 3; adb shell input keyevent 26; sleep 65
adb shell dumpsys notification --noredact | grep -E "android.title=.*(모래|흐)" | head -3 || true
adb shell input keyevent 224; adb shell input keyevent 82; sleep 3
adb shell cmd statusbar expand-notifications; sleep 3; shot 87_hourglass_finished_notification
tap "모래가 다 흘렀어요" && sleep 10 && shot 88_hourglass_done || true
adb shell am force-stop "$PKG"
fi
if part detail; then
start 30
tap "책 읽기" && sleep 30 && shot 06_detail || true
# 한 알 담으면 돌 위의 구슬이 하나 줄고 안내가 내려온다. 되돌려 두어 뒤 장면의 기록은 그대로 둔다
tap "구슬 담기" && sleep 10 && shot 33_detail_added && tap "되돌리기" && sleep 5 || true
tap "기록 보기" && sleep 12 && shot 10_record_year || true
# 기록 화면을 내려 달·요일·메모까지 보고, 메모를 눌러 쓰는 시트를 연다
adb shell input swipe 540 1700 540 700 400; sleep 4; shot 10_record_year_2
adb shell input swipe 540 1700 540 500 400; sleep 4; shot 10_record_year_3
bottom; shot 10_record_year_4
adb shell am force-stop "$PKG"
start 30
tap "물 마시기" && sleep 30 && shot 34_detail_small_jar || true
tap "완성한 병" && sleep 8 && shot 35_jar_notes || true
adb shell am force-stop "$PKG"
fi
if part calendar; then
start 30
tap "달력 열기" && sleep 12 && shot 09_calendar || true
tap "일정 추가" && sleep 8 && tap "달력에 아이콘 붙이기" && sleep 5 && tap "생일" && sleep 5 && shot 14_schedule_new || true
adb shell input keyevent 4; sleep 4
tap "케이크 사기" && sleep 8 && tap "시간 정하기" && sleep 6 && shot 15_schedule_edit || true
adb shell input keyevent 4; sleep 4
tap "다음 달" && sleep 3 && tap "다음 달" && sleep 6 && tap "2월 7일" && sleep 8 && shot 17_day_sheet || true
# 키보드가 올라와도 적는 칸과 저장 버튼이 보이는지
adb shell settings put secure show_ime_with_hard_keyboard 1 || true
tap "어떤 일정인가요?" && sleep 10 && shot 18_day_sheet_keyboard && adb shell input keyevent 4 && sleep 4 || true
adb shell input keyevent 4; sleep 5
shot 16_calendar_seollal || true
adb shell am force-stop "$PKG"
fi
if part diary; then
# 저녁 일기 알림: 오늘 글을 지운 상태로 만들고 알림 시각이 된 것처럼 깨워, 알림이 오고 누르면 다이어리가 열리는지 본다
adb shell "sqlite3 $DATA/databases/$DB 'UPDATE diary_entries SET deleted_at = 1 WHERE date_epoch_day = (SELECT MAX(date_epoch_day) FROM diary_entries)'" || true
start 30
tap "설정" && sleep 6 && tap "일기 알림" && sleep 6 && shot 30_settings_diary_reminder || true
adb shell am broadcast -n "$PKG/com.habittracker.bitra.feature.reminder.DiaryReminderReceiver" || true
sleep 5
adb shell cmd statusbar expand-notifications && sleep 4 && shot 31_diary_notification || true
tap "오늘 하루는 어땠나요?" && sleep 10 && shot 32_diary_from_notification || true
adb shell am force-stop "$PKG"
# 다이어리 잠금: PIN 을 만들고 설정에서 켠 뒤, 다이어리가 물어보는지와 앱을 나갔다 오면 다시 잠기는지 본다
adb shell locksettings set-pin 1234 || true
start 30
tap "설정" && sleep 6 && tap "다이어리 잠금" && sleep 6 && adb shell input text 1234 && adb shell input keyevent 66 && sleep 6 || true
shot 25_settings_diary_lock
adb shell input keyevent 4; sleep 6
tap "다이어리 열기" && sleep 6 && shot 26_diary_lock_ask && adb shell input keyevent 4 && sleep 4 && shot 27_diary_locked || true
tap "잠금 풀기" && sleep 6 && adb shell input text 1234 && adb shell input keyevent 66 && sleep 8 && shot 28_diary_unlocked || true
adb shell input keyevent 3; sleep 4
start 8
shot 29_diary_locked_again
# PIN 창이 떠 있으면 다음 화면을 가리므로 닫고 나간다
adb shell input keyevent 4; adb shell input keyevent 3; sleep 2
adb shell locksettings clear --old 1234 || true
adb shell am force-stop "$PKG"
fi
if part fold; then
# 폴드: 접은 채 상세 화면을 열어 두고 펼친다 (Galaxy Z Fold 안쪽 화면 690×829dp). 펼쳐도 보던 화면이 이어지고 끝까지 차는지 본다
start 30
tap "책 읽기" && sleep 25 || true
adb shell wm size 1812x2176; adb shell wm density 420; sleep 25
shot 40_fold_detail
tap "기록 보기" && sleep 12 && shot 41_fold_record || true
adb shell am force-stop "$PKG"
start 40
shot 42_fold_main
tap "달력 열기" && sleep 12 && shot 43_fold_calendar && adb shell input keyevent 4 && sleep 5 || true
tap "다이어리 열기" && sleep 12 && shot 45_fold_diary && adb shell input keyevent 4 && sleep 5 || true
tap "설정" && sleep 8 && shot 46_fold_settings && adb shell input keyevent 4 && sleep 5 || true
tap "물 마시기" && sleep 25 && shot 47_fold_detail_small_jar || true
adb shell am force-stop "$PKG"
adb shell wm size reset; adb shell wm density reset; sleep 5
fi
if part popup; then
# 기기 글꼴을 가장 크게 하고 옆으로 눕혀도 팝업 글자가 커지지 않고 화면이 돌지 않는지 본다
adb shell settings put system font_scale 2.0
adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1; sleep 5
start 30
shot 50_big_font_rotated_main
tap "물 마시기" && sleep 20 && tap "완성한 병" && sleep 8 && shot 51_big_font_jar_notes || true
adb shell am force-stop "$PKG"
start 25
tap "설정" && sleep 6 && tap "Google로 로그인" && sleep 8 && shot 52_big_font_sign_in || true
# 시트를 닫으면 상태 바가 그대로인지
tap "나중에" && sleep 4 && shot 53_sign_in_closed || true
adb shell am force-stop "$PKG"
adb shell settings put system user_rotation 0; adb shell settings put system font_scale 1.0; sleep 4
# 다크 모드로 바꾸고 밝은 앱을 강제로 뒤집는 설정까지 켜도 화면이 그대로인지, 켜 둔 화면이 이어지는지 본다
start 25
tap "책 읽기" && sleep 25 || true
adb shell cmd uimode night yes; adb shell setprop debug.hwui.force_dark true; sleep 12
shot 60_dark_detail_kept
adb shell am force-stop "$PKG"
adb shell am start -n "$PKG/.MainActivity" > /dev/null; sleep 1; shot 61_dark_splash; sleep 30
shot 62_dark_main
tap "설정" && sleep 6 && shot 63_dark_settings || true
adb shell setprop debug.hwui.force_dark false; adb shell cmd uimode night no
adb shell am force-stop "$PKG"
fi
if part year; then
# 해가 바뀐 모습: 지난해(2025) 글을 넣으면 새해 안내가 뜨고, 보관함에 다이어리가 꽂히고, 꺼내면 그해 다이어리가 열린다
adb shell "sqlite3 $DATA/databases/$DB \"INSERT OR REPLACE INTO diary_entries (id,date_epoch_day,body,created_at,updated_at) VALUES ('2025-12-30',20452,'한 해의 끝에서 두 번째 날. 오래 걸었다.',1767052800000,1767052800000),('2025-11-02',20394,'가을 산책을 했다.',1762041600000,1762041600000)\"" || true
start 40
shot 70_new_year_notice
tap "보관함" && sleep 20 && shot 71_archive_diary || true
tap "2025년" && sleep 10 && shot 72_shelved_diary || true
tap "모아보기" && sleep 6 && shot 73_shelved_feed || true
adb shell am force-stop "$PKG"
start 30
shot 74_notice_gone
adb shell am force-stop "$PKG"
fi
if part offline; then
# 네트워크 없이: 켜지고, 담고, 로그인은 실패를 알려 주는지 본다
adb shell cmd connectivity airplane-mode enable; sleep 6
start 30
shot 64_offline_main
tap "물 마시기" && sleep 20 && tap "구슬 담기" && sleep 8 && shot 65_offline_added && tap "되돌리기" && sleep 4 || true
adb shell am force-stop "$PKG"
start 25
# 뒤로를 연달아 눌러도 빈 화면이 남지 않는지
tap "설정" && sleep 5 && adb shell "input tap 70 200 & input tap 70 200 & wait" && sleep 5 && shot 66_double_back || true
adb shell am force-stop "$PKG"
adb shell cmd connectivity airplane-mode disable; sleep 6
fi
if part tall; then
# 카메라 구멍이 커서 상태 바가 높은 기기 (겹침·간격 확인용)
adb shell cmd overlay enable-exclusive --category com.android.internal.display.cutout.emulation.tall || true
# 이미 떠 있는 시스템은 상태 바 높이를 바로 바꾸지 않아, 안드로이드 화면 계층을 다시 띄운다
adb shell stop; adb shell setprop sys.boot_completed 0; adb shell start
until [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ]; do sleep 3; done
sleep 30
adb shell input keyevent 82
adb shell dumpsys window | grep -m2 "type=statusBars frame" || true
local_hour 12
start 45
shot 07_main_tall_status_bar
tap "책 읽기" && sleep 30 && shot 08_detail_tall_status_bar || true
adb shell am force-stop "$PKG"
fi
if part night; then
# 밤의 화면
if [ "$((10#$(date -u +%H)))" -lt 7 ]; then local_hour 4; else local_hour 21; fi
start 40
shot 90_night_main
gpu gpu_night
tap "책 읽기" && sleep 25 && shot 91_night_detail || true
tap "구슬 담기" && sleep 10 && shot 92_night_detail_added && tap "되돌리기" && sleep 5 || true
adb shell am force-stop "$PKG"
start 30
tap "보관함" && sleep 25 && shot 93_night_archive || true
fi
if part delete; then
# 병을 삭제하면 메인으로 돌아가며 끝났다고 알리는지. 확인을 누른 뒤 잇달아 찍는다
start 30
tap "책 읽기" && sleep 25 && tap "더보기" && sleep 4 && tap "병 삭제" && sleep 4 && shot 95_delete_ask || true
tap "삭제" && shot 96_deleted_1 && sleep 1 && shot 96_deleted_2 && sleep 5 && shot 96_deleted_3 || true
adb shell am force-stop "$PKG"
fi
adb logcat -d -b crash > "$OUT/crash.txt" || true
ls -la "$OUT"

