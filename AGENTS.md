# AGENTS.md — HabitTracker 정본 지침

이 문서는 이 저장소에서 일하는 모든 AI 에이전트(Claude Code, Gemini in Android Studio 등)와 사람이 따르는 **단일 정본**이다.
세부 규칙은 `docs/rules/` 에 있고, 각 규칙은 `ID / Rule / Why / Verified by / Origin` 형식을 따른다.
**검증 수단(Verified by)이 없는 규칙은 지켜지는지 알 수 없으므로, 규칙을 추가할 때 검증 수단을 함께 정한다.**

## 1. 제품

- 앱 이름: **bitra** (ha**bitra**cker에서 따옴). 스토어 패키지명(`applicationId`)은 `com.habittracker.bitra`. 코드의 Kotlin 패키지도 `com.habittracker.bitra.*` 로 맞췄다.
- 유리병에 습관을 행할 때마다 구슬이 하나씩 떨어져 쌓이는 경험을 주는 습관 트래커.
- 핵심 가치: 구슬이 떨어지고, 부딪히고, 쌓이는 **물리적인 감성**. 기능은 단순하게 유지한다.
- **앱 아이콘** (2026-12-09): 앱 안의 병 그림과 구슬 그림으로 그린 실물 사진 같은 병 + 어두운 호두나무 탁상. `scripts/icon/make_launcher_icon.py` 가 `drawable-*dpi/ic_launcher_{foreground,background}.webp`, 구형 `mipmap-*`, 스토어용 `docs/store/icon-512.png` 를 만든다. 테마 아이콘(monochrome)은 이전 벡터 그대로다. **스플래시 아이콘**(2026-12-10)도 같은 스크립트가 같은 병 그림으로 `drawable-nodpi/ic_splash_jar.webp` 를 만든다 (이전 납작한 벡터 병을 바꿈). 브랜딩 워드마크(`ic_splash_branding`)는 그대로다.
- 목표: Google Play 출시. 포트폴리오로서 설계 결정의 이유를 설명할 수 있어야 한다.
- **화면 문구는 영어가 기본이다** (2026-12-02, 글로벌 출시 고려). `values/strings.xml` 이 영어 정본이고, 다른 언어는 나중에 `values-ko/` 처럼 언어팩으로 더한다. 화면에 보이는 글자를 코드에 직접 쓰지 않는다. 날짜·월 이름은 기기 언어(`Locale.getDefault()`)로 만든다.

### 확정된 제품 규칙 (2026-11-30)

- 습관 하나 = 유리병 하나. 상세 화면에는 **구슬이 쌓이는 병 하나**만 둔다.
- **병 크기는 3단계다: 14 / 30 / 100알** (2026-12-09 확정, 14알 추가. 문서에 100알만 적혀 있던 것을 현실에 맞춤 — 코드는 이미 30/100 을 골랐다). 습관 만들 때 고르고(기본은 100알), 수정 창에서는 **키우기만** 되고 줄일 수 없다 (`JarSize`). 구슬 크기는 같고 병만 작아지며 가득 차면 85% 높이쯤이다 (`BeadWorld.tumbler`, TinyJarTest·SmallJarTest). 아래 "100알" 서술은 큰 병 기준이다.
- 병 하나의 용량은 큰 병 기준 **구슬 100알**. 100알이 차면 "Seal the jar" 로 원목 뚜껑을 닫고, 병이 상세 화면 시트의 **선반**으로 옮겨간 뒤 새 병이 시작된다 (2026-12-03 A안 확정, 나무 트레이는 2026-12-02 제거). 선반은 개수 제한 없이 가로로 넘긴다.
- **하루 횟수는 습관마다 한도를 고른다.** 한 번 행할 때마다 한 알을 담는다 (하루 10번 하는 습관도 있다). 습관을 만들 때 하루 최대 구슬 수(1/3/5/10)를 고르고, 한도에 닿으면 그날은 담기가 막힌다 (2026-12-02). **"제한 없음"은 없앴다** (2026-12-09): 습관 만들기 화면은 값을 미리 고르지 않아 직접 고를 때까지 만들 수 없고, 옛 "제한 없음"(null)과 서버에 값이 없는 기록은 읽을 때 10으로 본다 (`DailyLimits.FALLBACK`, 첫 실행 안내로 만드는 첫 습관도 10). 마지막 한 알은 되돌릴 수 있다.
- 습관 정보: 이름(필수), 한 줄 다짐(선택), 시작 날짜. 상세 화면에 시작 날짜와 오늘 날짜를 함께 보여준다.
- **봉인은 저장한다** (2026-12-07). 습관에 봉인할 때의 구슬 수(`sealedAtBeads`)를 남겨, 다시 열거나 위젯·다른 기기에서도 새 병이 이어진다. 전에는 화면에서만 기억해 "Seal the jar" 가 다시 나왔다.
- **구슬 메모** (2026-12-07): 구슬마다 한 줄(60자, `BeadDrop.NOTE_MAX_LENGTH`)을 남길 수 있다. 담은 직후 안내의 "Add a note" 나 한 해 보기의 날짜 카드에서 쓰고 고친다. 글자만, 사진 없음. 위젯에서 담은 구슬은 메모 없이 담긴다.
- **연 보기 (2026-12-11 시안 "연 보기"로 개편)**: 위쪽 줄(`BoardTopBar`)은 왼쪽 뒤로 가기, **가운데 "연 | 월" 전환**(Material 3 `SegmentedButton`, 월 보기와 같은 자리 — 2026-12-11), 오른쪽 ⋯(기록 요약). 그 아래 가는 구분선, "‹ 2026년 ›"(아래 짧은 줄, `YearTitle`). 판(`YearBoard`)은 세로 결의 밝은 물푸레(`year_ash_board.webp`, 곧은 세로 결 — 물결 결은 어수선해 되돌림, `scripts/year/make_year_texture.py`)에 둥근 모서리 24, 가장자리 모따기(왼쪽 위 밝고 오른쪽 아래 어두운 베벨 + 가는 바깥선)와 깊고 부드러운 그림자(2026-12-11). 위에 12달, 왼쪽에 1~31일, 날짜 5줄마다 양 끝이 서서히 사라지는 아주 가는 줄(`drawGroupLines`). 판 아래 "bitra" 각인은 뺐다(2026-12-11). 기록 카드 머리의 "구슬 N알" 라벨도 뺐다.
  - 지나간 날은 모두 오목한 홈이고 담은 날은 홈에 앉은 흰 원목 구슬(`PegSprite`, 상아빛 바탕에 가는 나뭇결이 비치는 새틴 마감·큰 지름(2026-12-11 "고급화", 호두색은 구려서 흰 원목으로 바꿈), 구 모양을 픽셀마다 음영·결을 계산해 미리 그림 — 막대 모양은 2026-12-11 시안대로 바꿈)이 놓인다. 오늘은 둘레에 짙은 테. 앞으로 올 날은 홈 없이 작은 점만 찍는다.
  - 판 아래에 그날의 기록 카드(`DayCard`)가 처음부터 펼쳐져 있다 (2026-12-13, "터치하여 기록 확인" 줄과 펼침 토글을 없앰). 구슬 줄 앞 번호는 없고, 메모가 없는 줄은 시각만 보인다(줄을 누르면 메모를 쓴다). 요약 네 칸은 시안에 없어 판 위에서 빼고, ⋯ 메뉴의 "기록 요약"(`BoardStatsDialog`)으로 옮겼다. 연 보기에선 그 해, 월 보기에선 그 달 값이다.
- **한 해 보기의 월 단위 달력 (2026-12-08, 2026-12-11 시안 "월별 조회"로 전면 개편)**: 한 해 보기 위쪽의 "연 / 월" 전환으로 들어간다 (`boardMonth`, `BoardMonthReducer`). 월 보기는 한 해 보기와 다른 페이지다 (`MonthBoardPage`).
  - 위쪽 줄은 연 보기와 같은 `BoardTopBar` 다: 뒤로 가기, 가운데 "연 | 월" 전환, ⋯(기록 요약). 월 보기에서도 전환이 그대로 보여 연 보기로 바로 돌아간다 (2026-12-11, 전환이 사라져 어색하다는 요청. ⋯ 의 "연 보기/월 보기" 항목은 없앴다). 그 아래 "‹ 2026년 12월 ›"(`MonthTitle`, 위쪽 여백은 시안보다 좁게 — 2026-12-11 요청). 한 해 보기의 요약 네 칸은 월 보기에 없다.
  - 판(`MonthBoard`)은 화면 너비 74% 의 세로 결 오크(`month_oak_board.webp`, `scripts/month/make_month_textures.py`)이고, 요일 머리줄은 판에 새긴 듯한 짙은 갈색 글자다. 칸마다 둥근 칩(`DayChip`)이 있고 위에 황동 핀이 박혀 있다. 칩은 `ChipSprites`(`MonthChipSprite.kt`)가 픽셀마다 계산해 미리 그린 그림이다(2026-12-11 실사화): 가운데는 평평하고 가장자리가 둥글게 솟은 원판에 왼쪽 위 빛, 매끈한 반사, 가장자리 그늘, 아래 오른쪽 반사광, 옆면 두께, 이중 그림자, 황동 핀. 담은 날은 호두색 나무(`month_oak_chip.webp` 을 날짜마다 다른 자리로 씀), 담지 않은 지난 날은 상아색. **시작 전·앞으로 올 날은 칩을 그리지 않고 흐린 숫자만** 둔다. 오늘은 칩 바깥에 진한 테, **지금 보는 날은 구리색 테와 후광**(`drawSelectedMark`). 담은 날만 누를 수 있다.
  - 판 아래에 더 넓고 얇은 오크 선반(`MonthLedge`, 메인·상세의 `oak_shelf_*` 그림)이 받친다. 화분·연필·황동 판 같은 소품은 2026-12-11 에 뺐다 (새 시안에 없음). 판 아랫부분은 짧은 여백뿐이다.
  - 맨 아래 시트(`MonthDaySheet`, 2026-12-11 시안): 손잡이, "12월 9일 수요일 · 구슬 2알", 구분선, 그 아래에 구슬마다 줄(`DayBeadList`: 몇 번째 동그라미·시각·메모(없으면 흐린 "메모 남기기")·꺾쇠)이 처음부터 펼쳐져 있다. 줄을 누르면 메모를 쓰고 고친다. 목록이 길면 한도 높이에서 스크롤한다. 고른 날이 없으면 안내 글줄만 둔다. (이전의 "터치하여 상세 보기"와 한 줄 요약·펼침 토글은 없앴다.)
  - 한 주의 첫 요일은 기기 지역 설정을 따른다. 달은 시작한 달부터 이번 달까지 넘긴다.
- **메인 화면은 벽 선반 (2026-12-10 시안, 2026-12-08 책장을 바꿈)**: 크림색 벽(`WallBackdrop`, 비스듬한 빛줄기) 위에 기둥 없이 떠 있는 오크 선반(`WallShelf`, 판자 아래 오른쪽으로 비스듬한 그림자). 맨 위 선반에 큰 화분, 아래로 선반 줄(한 줄에 병 3개)이 이어진다. 마지막 병 바로 뒤의 간유리 빈 병(코르크 받침)이 새 병을 만드는 자리다 (`[+]` 버튼 없음).
  - 머리줄은 아이보리 + 아래 선, 오른쪽에 편지 아이콘(코드로 참여하기 — 아래쪽 버튼을 옮김)과 설정. 병 이름·담은 수는 세리프 "34 / 100".
  - **2026-12-10 시안 갱신**: 벽은 더 흰색(`WallBackdrop(bright = true)`, 상세 화면은 크림색 그대로), 머리줄은 바탕·구분선 없이 벽 위에 얹고 설정 아이콘은 톱니바퀴, 선반 판자는 둥근 모서리 없는 밝은 평판(`WallPlank`), 오늘 담은 병은 **병목에 끈을 두르고 체크 표시가 든 종이 이름표를 건다**(`JarTag`, 체크 = 오늘 했다는 뜻, 2026-12-09 "뚜껑 닫기"를 바꿈, 빛은 뺐다. **2026-12-11 실사화**: 벡터 그림을 버리고 `scripts/tag/make_jar_tag.py` 가 만든 `jar_tag.webp`(크래프트지 꼬리표 + 삼끈, 붓으로 쓴 체크)를 병목에 맞춰 그린다. 화분은 밑동을 위 테두리와 같은 원근의 깊은 호로 깎아 판자 윗면에 선다 (얕은 호는 평평하게 잘라 낸 것처럼 보였다, 2026-12-10). 병 모양은 `jar_glass.webp` 사진이라 시안의 잔 모양으로는 못 바꿈).
  - **"오늘 +1 / 오늘은 아직" 글줄은 없앴다** (시안에 없음). 오늘 담았는지는 병의 이름표·밝기로 보이고 접근성 설명(`stateDescription`)으로 읽힌다.
  - 책장 시절의 `ShelfRow`·`BookcaseLegs`(기둥 선반)는 어디에서도 쓰지 않는다 (온보딩 2장도 벽 선반으로 바꿈, 2026-12-10). 목록에서는 Filament 를 쓰지 않는다.
  - 화분은 작은 올리브나무이고 판자 윗면 가장자리에 선다. 빛줄기(`SunBeams`)와 화분 그림자·받침은 2026-12-09 에 뺐다 (누런 느낌, 판자 위 갈색 찌꺼기).
  - **이스터에그 (2026-12-08, 기준 변경 2026-12-09)**: 올리브나무는 앱을 연 **서로 다른 시간대 수**(1시간 단위, 같은 시간에 여러 번 열어도 1 — `ActiveHours`)에 따라 자라 1000시간째에 15% 커진 채 멈춘다 (`OliveGrowth`). 며칠 쉬어도 시들거나 줄지 않는다(그런 연출은 하지 않기로 함). 사용자가 알아채지 못하는 것이 의도이므로 화면에 설명·표시를 달지 않는다. 올리브는 메인 화면에서만 다루고 상세 화면에는 두지 않는다.
- **선반의 완성 병을 누르면 그 병에 남긴 메모를 읽을 수 있다** (2026-12-09 확정). 메모는 포춘쿠키 속 종이 조각처럼 한 장씩 보이고 (`FortuneSlipsSheet`), 메모가 없는 구슬은 조각이 없다. 읽기만 하고 고치지 않는다(고치기는 한 해 보기). 병 안 구슬은 담은 순서대로 `drops` 를 병 용량씩 끊어 정한다. 병을 다시 "열어" 구슬을 쏟아 보는 연출은 하지 않는다.
- 화면의 큰 숫자는 "담은 구슬 수 / 100" 이다. 날짜 기반 DAY 표기는 쓰지 않는다 (하루 여러 알이 가능하므로).
- **병 렌더러는 2D 그림 방식이다 (2026-12-09, Filament 3D 결정을 바꿈).** 병 유리 그림(`jar_glass.webp`) 위에 나무·흰색 두 가지 구슬 그림을 겹쳐 그린다 (`JarCanvas.kt`).
  구슬 위치는 지금처럼 3D 물리(x, y, z)를 그대로 쓰고, 화면에는 비스듬히 내려다본 모양으로 옮겨 그린다 (뒤쪽 구슬부터 그리고 멀수록 조금 어둡게). 떨어짐·소리·진동은 렌더러와 무관해 그대로다.
  구슬 색은 **나무색·흰색 두 가지뿐**이다 (`BeadColor`). 구슬 그림은 빛이 왼쪽 위에서 오는 사진이라 돌리거나 뒤집지 않는다.
  물리 병의 크기는 그림의 비율에 맞췄다 (`BeadWorld.TUMBLER_*`, 부피는 이전과 거의 같음). Filament 코드(`FilamentJarSceneView` 등)는 실기기 확인 전까지 되돌릴 수 있게 남겨 두었다.
  물리·데이터는 렌더러와 분리해 유지한다 (ARCH-02, ARCH-03, ARCH-05, PHY-01).
  구슬 그림은 물리 좌표보다 `BEAD_LIFT`(그림 픽셀 34, 20 에서 올림) 만큼 위에 그린다 (2026-12-09, 앞쪽 구슬이 병 바닥 타원의 앞 가장자리 아래로 내려가 유리 바닥을 뚫어 보였음).

- **다이어리 (2026-12-12)**: 메인 화면 맨 위 선반 오른쪽에 가죽 다이어리 그림(`diary_book.webp`, `scripts/diary/make_diary_book.py`)을 놓고, 누르면 `feature:diary` 로 간다. 머리줄 오른쪽 편지·설정 아이콘은 손그림 선 느낌으로 다시 그렸다.
  - 하루에 한 편(`DiaryEntry`, id = 날짜), **오늘 날짜만 쓰고 고친다**(`DiaryEntry.canEdit`). 지난 날은 읽기만. 최대 5000자, 비우면 지운 것으로 본다(소프트 삭제, ARCH-05 와 같은 이유).
  - **목록은 월 달력이다 (2026-12-13 시안)**: 위쪽 줄(뒤로, 가운데 "2026 다이어리", 오른쪽 + = 오늘 글 열기), "‹ 2026년 12월 ›"(글이 있는 첫 달~이번 달), 요일 머리줄(첫 요일은 기기 지역 설정), 날짜 칸(오늘은 가는 갈색 테, 고른 날은 주색 바탕, 글이 있는 날은 숫자 아래 점, 오지 않은 날은 흐리고 못 누름), 그 아래 고른 날 패널(날짜, 글이 있으면 쓴 시각, 본문 최대 4줄 또는 안내)과 주색 버튼. 버튼: 오늘 글 없음 "일기 쓰기", 오늘 글 있음 "일기 수정하기", 지난 글 "일기 보기"(빈 지난 날은 버튼 없음). 시안의 "작성 중(임시 저장)" 상태는 두지 않았다 — 글은 입력하면 자동 저장되어 임시 저장이라는 상태가 데이터에 없다.
  - **목표 카드 (2026-12-14, 시안 B)**: 목록 맨 위(머리줄 아래)에 평생 목표 한 줄과 "N월 목표" 한 줄을 늘 보여 준다(`GoalCard`, 윗변에 걸린 갈색 책갈피). 줄을 누르면 한 줄 입력 창(60자, `DiaryGoals.MAX_LENGTH`)이 열리고 빈 글로 저장하면 지운다. 월 목표는 달력이 보여 주는 달에 묶인다. **이 기기에만 저장한다**(`DiaryGoalRepository`, SharedPreferences — 서버 동기화 없음, DB 버전을 올리지 않으려는 선택). 로그아웃·계정 삭제 때 기기 기록과 함께 지운다(`DeviceSyncState.eraseAll`). 서버 동기화는 미정.
  - 목록 → 글 화면. 입력은 0.7초 모아 자동 저장, 화면을 떠나거나 앱이 멈추면 바로 저장. 신규 화면은 흰 바탕 + 오크 판자 띠, 본문 글꼴은 고운돋움(OFL, `scripts/fonts/subset_fonts.py`).
  - **로그인하면 서버에 올린다** (사용자 결정): `users/{uid}/diaries/{date}` (본인만 읽고 쓰기, `firestore.rules`). 일기 본문이 서버로 가므로 개인정보 처리방침(`site/public/privacy.html`)에 적었다. 로그아웃 때 기기 기록을 지우는 규칙은 다이어리에도 같다. Room DB 7.

### 계정·저장 규칙 (2026-12-01)

- **비로그인으로 바로 시작한다.** 기록은 기기(Room)에만 저장하고, 앱을 다시 켜도 그대로 남는다.
- **비로그인은 습관 1개까지.** 두 번째 습관을 만들려 하면 로그인을 요구한다 (`HabitLimitPolicy`).
- **로그인하면 기기의 기록을 계정으로 올리고 이후 동기화한다.** 재설치·기기 변경 시 복원은 로그인 사용자만 가능하다.
  로그인 수단은 Firebase Auth + Credential Manager(Google), 저장소는 Firestore.
- **안드로이드 자동 백업·기기 간 이전은 끈다** (2026-12-03). DB·설정 모두 옮기지 않는다 (`allowBackup=false` + `data_extraction_rules`). 비로그인 사용자가 기기를 바꾸면 기록은 남지 않는다.
- 화면은 로그인 여부와 무관하게 항상 Room만 읽는다. 서버는 백업·동기화 대상이지 화면의 데이터 출처가 아니다.
- 기능 제한은 상품 ID가 아니라 `Entitlements`(무엇을 할 수 있는가)로 판단한다. 유료 기능은 같은 경로에 권한만 추가한다.
- **습관 알림은 모든 사용자에게 무료다** (2026-12-06, 2026-12-02 "유료 로그인 회원 전용" 결정을 바꿈). 서버 푸시(FCM)가 아니라 기기 안에서 예약하는 알림이라 비용이 들지 않기 때문이다.
  정확한 시각 알람 권한(`SCHEDULE_EXACT_ALARM`)은 쓰지 않는다 (Android 14부터 기본 거부). 몇 분 오차를 허용하는 예약으로 보낸다.
  **그날 이미 구슬을 담았으면 보내지 않는다** (2026-12-06 확정, `ReminderRule`). 알림 설정(켜기·시각·요일)은 습관 만들기 화면과 습관 고치기 창에서 하고,
  이 기기에만 저장한다(`ReminderRepository`, SharedPreferences — 서버로 동기화하지 않음). 로그아웃·계정 삭제 때 함께 지운다.
- 계정을 만들 수 있으므로 **앱 내 계정 삭제 + 웹 삭제 요청 링크가 출시 필수**다 (Google Play 사용자 데이터 정책).
- **로그아웃하면 이 기기의 기록을 지운다** (2026-12-03, 에이전트 제안 — 사람 확인 대기). 기록은 서버 백업에 남고 다시 로그인하면 돌아온다. 다음에 쓰는 사람이 보지 않게 하고, 비로그인 1개 제한과 어긋나지 않게 하려는 것.
- **계정·동기화 구현 (2026-12-06)**: `FirebaseAccountRepository`(Firebase Auth) + `CredentialManagerGoogleRequester`(Google 계정 선택 창). 동기화는 `core:data` 의 `sync` 패키지가 맡는다.
  - 서버 경로: `users/{uid}/habits/{id}`, `users/{uid}/beads/{id}`. 보안 규칙 정본은 `firebase/firestore.rules` (콘솔에 붙여 넣어 게시).
  - 저장소가 바꾼 기록을 변경 목록(`SyncOutbox`)에 남기고, `SyncManager` 가 로그인한 동안 앱 시작·변경 시(2초 모아서) `Synchronizer` 로 받기 → 합치기(`SyncMerger`) → 올리기를 한다. 실패하면 간격을 늘려 다시 시도한다.
  - 받기 기준은 서버가 찍는 `syncedAt` 이다 (기기 시계 차이로 기록을 놓치지 않게). 이 계정으로 처음 동기화하면 양쪽 전체를 합친다.
  - 로그아웃은 남은 기록을 먼저 올리고, 못 올렸으면 로그아웃하지 않는다. 계정 삭제는 Google 계정을 다시 골라 본인 확인한 뒤 서버 기록 → 계정 → 기기 기록 순으로 지운다.
  - 다른 기기의 변경은 앱을 다시 켜거나 이 기기에서 기록을 바꿀 때 받는다 (개인 병은 실시간 구독 없음).
  - **함께 채우는 병 (2026-12-07, 구현 중)**: 서버 경로 `jars/{jarId}`, `jars/{jarId}/beads/{id}`, `invites/{code}`. 이 기기에서 습관 id = 병 id.
    변경 목록은 `SyncKind.SHARED_*` 로 따로 남기고 `SharedJarSynchronizer` 가 개인 병 다음에 맞춘다. 올리는 것은 내 구슬뿐(규칙이 상대 구슬 쓰기를 막는다).
    병 안의 순서는 이 기기에 들어온 순서(`BeadDrop.receivedAt`, `JAR_ORDER`). 앱이 화면에 있는 동안 `SharedJarWatcher` 가 실시간으로 받는다.
    떠나기(`SharedJarLeaving`): 남은 내 구슬을 먼저 올리고(못 올리면 떠나지 않음) 서버에서 나간 뒤, 내 구슬만 담은 개인 병(`SharedJar.personalCopy`, 새 id·위치 비움)을 만들고 함께 채우던 병을 이 기기에서 내린다. 마지막 사람이면 서버의 병과 구슬을 지운다.
    다른 기기에서 떠난 병은 다음 동기화가 "이미 떠난 병"으로 내린다. 계정 삭제는 먼저 모든 병에서 떠나며 내 구슬의 주인을 `"deleted"` 로 바꾸고 메모·이름을 지운다(구슬은 상대 병에 남고 "Deleted account").
  - `app/google-services.json` 은 저장소에 없다. CI 는 `.github/ci/google-services.json`(가짜 값)으로 빌드만 한다.
- **홈 화면 위젯 (2026-12-06, A안 확정)**: 위젯 버튼은 앱을 열지 않고 바로 구슬을 담는다. 떨어지는 모습은 다음에 앱에서 그 병을 열 때 보인다.
  담을 수 있는지는 상세 화면과 같은 규칙(`BeadDropRule`, core:domain)으로 누른 순간 다시 판단한다. 꽉 찬 병은 봉인을 앱에서만 하므로 위젯은 앱을 연다.
- **법적 고지 페이지 (2026-12-06)**: 개인정보 처리방침·이용약관·계정 삭제 요청 페이지의 원본은 `site/public/`, Firebase Hosting(`bitra-e7025.web.app`)에 올린다 (docs/release.md).
  수집 항목·보관 기간·삭제 순서처럼 처리방침에 적힌 동작을 바꾸면 같은 작업에서 페이지도 고친다.

### 결제·등급 규칙 (2026-12-09 논의, 구독제 방향)

- **방향**: 정기 결제(구독)로 간다. 상품 구성(월·연·평생)과 가격은 미정.
- **비회원**: 습관 1개, 기기에만 저장, 알림 무료.
- **무료 회원**: 직접 만드는 습관 1개(함께 채우는 병을 만들어도 이 1개에 센다) + 다른 사람이 만든 함께 채우는 병 참여 최대 1개. 동기화·복원은 무료.
- **구독자**: 습관 무제한, 함께 채우는 병 만들기·참여 확대, 테마·오브제 컬렉션 (범위는 좁게 시작할지 미정).
- **함께 채우는 병**: 참여는 무료. **병당 인원 상한은 2명으로 유지한다** (`JarMember.MAX_MEMBERS`, 구슬 색이 두 가지뿐이라 3명을 구분할 수 없다. 2026-12-09, 3명 논의를 되돌림).
- **함께 채우는 병에는 소유자가 있다** (2026-12-09, "소유자 없음"을 바꿈): 만든 사람의 uid 를 서버 병 문서(`ownerUid`)와 이 기기 습관(`Habit.sharedOwnerUid`, DB 6)에 남기고, 만들 때 한 번만 쓴다(보안 규칙이 바꾸기를 막는다). 소유자는 한도를 세는 기준일 뿐, 병 안에서는 둘 다 같은 멤버다. 소유자 필드가 없는 옛 병은 가장 먼저 참여한 멤버를 소유자로 본다.
- **한도 구현** (`HabitLimitPolicy`): 무료 회원은 직접 만든 습관 1개(개인 병 + 내가 만든 함께 채우는 병) + 다른 사람 병 참여 1개. 두 수는 따로 센다. 구독자는 제한 없음(구독자의 참여 한도는 미정이라 제한을 두지 않았다). 한도를 넘으면 결제 시트(`feature:paywall`)가 열린다.
- **결제 구현 (2026-12-09)**: `SubscriptionStore`(core:data, `PlaySubscriptionStore`)가 Play Billing 8 로 상품 조회·구매·복원·구매 확인(acknowledge)을 맡고, `PlayEntitlementRepository` 가 "로그인 + 유효한 구독"일 때만 `UNLIMITED_HABITS` 를 준다. 결제 시트는 `feature:paywall`(MVI, 대화상자 목적지)이고 습관 만들기·목록에서 한도에 닿으면 열린다.
  - **Play Console 에서 만들어야 하는 것**: 구독 상품 ID `bitra_plus`(`PlaySubscriptionStore.PRODUCT_ID`) 하나, 그 안의 **기본 요금제**(월·연 등)와 가격. 요금제 구성·가격은 코드에 없고 Play 가 준 목록을 그대로 보여 주므로 정해지는 대로 콘솔에서 바꾼다. 프로모션(offerId 있는 것)은 보여 주지 않는다.
  - **서버 시각 기준 판정 (2026-12-10, "서버 검증은 매출 뒤"를 바꿈)**: 구매 토큰을 Cloud Function `verifySubscription`(`firebase/functions`, 서울)이 Play Developer API 로 확인하고, 만료는 서버가 준 시각으로만 따진다. 기기 날짜를 바꿔도 안 속도록 지난 시간은 부팅 후 경과 시간으로 잰다 (`ServerClock`, `SubscriptionJudge`). 자세한 구조·한계·배포 절차는 `docs/subscription-verification.md`.
  - 상태는 `SubscriptionStatus`(NotSubscribed / Unverified / Active / Expired). 서버에 못 닿으면 마지막 확인값을 같은 계정(uid)일 때만 이어 쓰고, 확인값이 없으면 `Unverified` 로 권한을 주지 않는다.
  - **설정 화면에 구독 줄**: 구독 중/갱신일·종료일/만료일/확인 중/구독 안 함. 누르면 구독 중은 Play 구독 관리, 아니면 결제 시트, 비로그인은 로그인.
  - Play 서비스가 없는 기기에서는 시트가 "불러올 수 없음"을 보인다.
  - 아직 없는 것: 함께 채우는 병 참여 화면의 "업그레이드" 버튼(지금은 안내 문구만), 구독 변경 실시간 알림(RTDN).
- **구독을 끊어도** 이미 만든 습관·함께 채우는 병은 계속 쓴다. 새로 만들기만 막는다 (같이 쓰는 사람이 피해를 보지 않게).
- **구독은 로그인 뒤에만** 살 수 있다 (구독을 계정에 묶어 기기를 바꿔도 잇는다).
- **구현 순서**: 권한은 처음엔 Play 구매 내역을 앱에서 직접 조회해 판정하고, 서버 검증은 매출이 생긴 뒤에 붙인다.
- **WF-03 (2026-12-09)**: Play Billing 7은 2026-08-31 이후 새 앱·업데이트에 쓸 수 없고 8 이상이 필요하다 (8은 2027-08-31까지, 9는 2026-05 출시). `billing-ktx` 8.3.0 은 Kotlin 2.2 메타데이터(stdlib 2.2.10 을 끌어옴)라 Kotlin 2.0.21 에서 컴파일되지 않는 것을 CI 로 확인했다. Java 본체 `billing` 8.3.0 은 Kotlin 메타데이터가 없어 쓰고, 콜백→코루틴 래퍼는 직접 둔다. 9도 ktx 는 같은 문제가 예상되어 쓰지 않는다. 툴체인(Kotlin·detekt·KSP·Hilt) 업그레이드는 하지 않았다.

- **글꼴 (2026-12-09, 시안 "Font Pairing & Typography Spec")**: 제목·습관 이름은 마루부리 SemiBold(세리프), 화면 글·숫자·짧은 안내는 Pretendard(`tnum` 숫자 폭 고정). 둘 다 `scripts/fonts/subset_fonts.py` 로 영문+KS X 1001 한글만 남긴 파일이 `core/designsystem/res/font/` 에 있다. 영문 제목용 Newreader 는 이 환경에서 원본을 받지 못해 담지 못했다 (큰 숫자는 기존 Fraunces 유지). Hahmlet 은 뺐다. 색 시안: #F7F4EE · #EFECE6 · #CBB193 · #C07E5C · #2D2926.
- **새 병 만들기 화면 (2026-12-10 시안)**: 아이보리 바탕, 머리줄 한 줄 제목 + 가로선, 입력은 아이보리 상자(`bitraCard`)로 묶는다. 구슬 색은 빛 받는 구슬 모양, 병 크기는 한 상자 안 구분선 목록.
- **상세 화면 시안 (2026-12-10, 밤 시안으로 개편)**: 바탕은 크림색 벽(`WallBackdrop`) 위에 벽에 걸린 오크 선반 하나(`DetailWall`, 병 바닥이 선반 윗면 가운데에 옴). 선반은 밝고 가는 가로 결의 오크 그림(`oak_shelf_top/front`, `scripts/shelf/make_shelf_textures.py`)이고 명암은 아주 약하게만 덮는다. 예전 창턱 사진은 상세 화면에서 쓰지 않는다(안내 화면은 `JarSceneBackdrop` 유지).
  시트(바탕 `#F9F7F2`)는 왼쪽에 이름(·한 줄 다짐), 오른쪽에 "52 / 100" 과 그 아래 "기록 보기 ›" 글자 링크, 그 아래 선반(`ShelfRow`: "선반 · N병" 글줄·시작일 정보 줄·구분선은 없앴다), 맨 아래 넓은 "구슬 담기" 버튼 하나.
  **선반이 비어 있으면** 첫 병 자리에 병의 옅은 잔상(`GHOST_ALPHA`)을, 선반 가운데에 "100알을 모으면 이곳에 보관됩니다" 글줄(병 크기에 맞춰 14/30/100)을 둔다. 버튼 바탕은 원목 구슬 중 가장 밝은 구슬의 평균색(주색 #E2D3BF, 2026-12-13 에 한 단계씩 두 번 밝게), 글자는 짙은 갈색(`BitraButton` 의 `containerColor`/`contentColor`).
- **봉인한 병의 마개는 코르크다 (2026-12-10, 원목 뚜껑을 바꿈)**: 병 입구에 얹는 넓은 윗판과 입구 안으로 들어가는 몸통을 한 장(`jar_cork.webp`)으로 그린다 (`JarCanvas.drawLid`). 그림은 사진이 아니라 `scripts/cork/make_cork.py` 가 코드로 만든 질감이다. Filament 쪽 `JarLid` 는 옛 원목 뚜껑 그대로다(쓰지 않음).
- **설정 화면 시안 (2026-12-10)**: 로그인 상태면 맨 위에 계정·멤버십 카드(`MembershipCard`): 이름·메일·상태 배지, 설명, 다음 결제일(해지 예약이면 종료일)·"구독 관리 ›", 감사 문구. 만료·확인 중·무료는 문구가 다르다. 가격은 Play 가 준 목록에만 있어 카드에 쓰지 않는다. 비로그인은 로그인 카드와 구독 줄.
- **상세 화면 (2026-12-09)**: 선반은 글줄 없이 오크 사진 판자(`Plank`)만 둔다. 판자·기둥 나무결 그림은 `scripts/shelf/make_shelf_textures.py` 가 만든다 (2026-12-10, 277px 원본을 늘려 뭉개지던 것을 1400px 로 교체, 윗판 그림자·앞 모서리 선 추가). 하단 시트 배경은 흰색. 선반에 놓인 완성 병은 메인·안내 화면과 같은 사진 병(`JarStill`, 미리 쌓은 더미)으로 그린다 (납작한 벡터 `JarThumbnail` 은 어색해 바꿈, 2026-12-10). 우측 위 메뉴(`BitraMenu`)는 아이보리 종이색 카드 + 윗단 오크 띠.

## 2. 기술 스택과 확정된 결정

| 영역 | 결정 |
|---|---|
| UI | Jetpack Compose (Material 3) |
| 아키텍처 | MVI (화면별 State / Intent / SideEffect) |
| DI | Hilt 2.57.x (KSP) — 버전 제약은 WF-03 |
| 구조 | 멀티모듈 + `build-logic` convention plugin (아래 모듈 맵) |
| 물리 | 순수 Kotlin 3D 시뮬레이션 (`core:physics`), 렌더러와 분리 |
| 렌더링 | 2D 그림 병 + 3D 물리 (Compose Canvas, 2026-12-09). 이전 Filament 1.74 3D 렌더러는 실기기 확인 전까지 코드만 남김. SceneView는 툴체인 비호환으로 미사용 (WF-03) |
| 정적 분석 | detekt 1.23.8 + compose-rules 0.4.23, Android Lint |

### 모듈 맵

| 모듈 | 종류 (convention plugin) | 역할 |
|---|---|---|
| `app` | `habittracker.android.application(.compose)`, `habittracker.hilt` | 진입점, 화면 조립, DI 루트 |
| `feature:habit-list` | `habittracker.android.library(.compose)`, `habittracker.hilt` | 습관 목록 화면 (MVI) |
| `feature:habit-create` | 같음 | 습관 만들기 화면 (MVI). 시작 날짜는 오늘 고정 |
| `feature:habit-detail` | 같음 | 상세 화면 (MVI): 담기·되돌리기·봉인·선반, 한 해 보기(세로 나무 기록판, 막대는 `PegSprite` 로 미리 그려 돌려 씀) |
| `feature:onboarding` | 같음 | 첫 실행 안내 3장 (MVI). 1·2장은 상세 화면과 같은 2D 병 장면(`JarScene`)에 구슬이 담기는 연출(2026-12-09, Lottie 제거). 2장은 100알이 차면 뚜껑을 닫은 병이 메인 화면과 같은 벽 선반(`WallShelf`, 옆·위를 막지 않음)의 둘째 자리로 날아가 놓인다. 선반에는 완성 병 하나와 올리브 화분(`OlivePlant.kt`, 메인과 공용)이 함께 있다 (2026-12-10). 가득 찬 병의 구슬 위치는 앱을 켜자마자 `settledPositions` 로 미리 계산해 두어(`rememberJarPile`), 2장에서 병들이 비어 있다 한꺼번에 나타나지 않게 한다. 3장은 이름만 받아 첫 습관을 만들고, 남는 자리 가운데에 빈 병(`JarStill`)을 크게 놓아 적은 이름이 유리 위 종이 이름표로 붙는다 (2026-12-10, "함께 채우는 병" 소개 글줄은 토글처럼 보여 뺐다). 2장의 날아가는 병은 선반보다 앞에 그려지고(`zIndex`) 숫자는 날아가기 시작할 때부터 옅어진다. 완료 여부는 `OnboardingRepository`(SharedPreferences) |
| `feature:settings` | 같음 | 설정: 계정(로그인·로그아웃·계정 삭제로 이동), 구독 상태, 소리·진동 켜고 끄기, 앱 버전. 값은 `SettingsRepository`(SharedPreferences), 상세 화면이 `JarSceneState` 로 장면에 넘긴다 |
| `feature:paywall` | 같음 | 결제 시트 (MVI): 요금제 고르기·구독·구매 복원·구독 관리 링크. 가격 글자는 Play 가 준 것. 비회원이면 로그인 시트로 보낸다 |
| `feature:widget` | 같음 | 홈 화면 병 위젯 (Glance): 습관 하나를 골라 2D 병 그림·숫자·"구슬 담기" 버튼. 담기·되돌리기는 위젯에서 바로 한다 (2026-12-06 A안). 저장소는 Hilt 진입점(`WidgetEntryPoint`)으로 꺼내고, 앱에서 기록이 바뀌면 `WidgetRefresher` 가 다시 그린다 |
| `feature:reminder` | `habittracker.android.library`, `habittracker.hilt` | 습관 알림: `ReminderCoordinator` 가 설정·습관 변경을 지켜보며 AlarmManager 로 예약(`setAndAllowWhileIdle`, 정확한 시각 아님), 시각이 되면 `ReminderReceiver` 가 보낼지 판단해 알림을 띄우고 다음 알림을 예약. 재부팅·시각 변경 때 다시 예약. 화면 쪽 설정 UI 는 `core:designsystem` 의 `ReminderEditor` |
| `feature:join-jar` | `habittracker.android.library(.compose)`, `habittracker.hilt` | 함께 채우는 병 참여 (MVI, 시안 27~29): 코드 입력, 초대 확인(만료·이미 씀·자리 없음·내 병·오프라인), 참여. 링크(`join?code=`)로 열리면 바로 확인한다. 목록의 "Join with a code" 로도 연다 |
| `feature:diary` | 같음 | 다이어리 (MVI): 목록(오늘 카드·달별 지난 글)과 글 화면(오늘만 편집, 자동 저장). 저장은 `DiaryRepository`(Room + 로그인 시 동기화) |
| `feature:account` | 같음 | 로그인 시트(대화상자 목적지), 계정 삭제·삭제 완료 화면 (MVI). Google 계정 선택 창은 Activity가 필요해 Route가 `GoogleCredentialRequester` 로 띄운다 |
| `core:designsystem` | `habittracker.android.library(.compose)` | 테마, 공용 UI 컴포넌트 (메인 화면·안내 화면이 함께 쓰는 벽 선반 `WallShelf`과 올리브 화분 그리기 포함) |
| `core:model` | `habittracker.jvm.library` | 습관·구슬 기록 모델, 병 진행도 계산 (ARCH-02) |
| `core:domain` | `habittracker.jvm.library` | 습관 생성 제한·권한, 동기화 병합, 구슬 담기·되돌리기 규칙 (ARCH-02) |
| `core:physics` | `habittracker.jvm.library` | 순수 Kotlin 3D 물리 (ARCH-02) |
| `core:jarscene` | `habittracker.android.library(.compose)` | 2D 그림 병 장면(유리 그림 + 구슬 그림, 3D 물리 투영). 공개 API는 `JarScene(JarSceneState)` 와 뒤에 까는 `JarSceneBackdrop` (ARCH-03). 재질 원본은 `core/jarscene/materials/` |
| `core:data` | `habittracker.android.library`, `habittracker.hilt` | 저장소(오프라인 우선). 습관 생성 시 제한 정책 적용. 계정(Firebase Auth)·동기화(Firestore, `sync` 패키지). 권한은 현재 무료 고정 |
| `core:testing` | `habittracker.android.library` | 테스트 전용: `MainDispatcherRule`, 메모리 저장소(`TestHabitRepository` 등). `testImplementation` 으로만 쓴다 |
| `core:database` | `habittracker.android.library`, `habittracker.hilt` | Room 2.7 (습관·구슬 테이블). 스키마는 `core/database/schemas/` 에 커밋 |
| `build-logic` | included build | convention plugin, 모듈 의존 규칙 검사 (ARCH-01). `habittracker.android.screenshot` 은 화면 캡처 테스트(TEST-05)를 붙인다 |

물리 파라미터(`PhysicsConfig`)를 바꿀 때는 실기기에서 낙하 느낌을 확인한다. (debug 전용 Bead Lab 화면은 2026-12-13 에 없앴다.)

새 모듈은 반드시 convention plugin으로 만든다. 모듈 `build.gradle.kts` 에 SDK 버전·JVM 타깃을 직접 적지 않는다.

### 미정 (결정 전까지 임의로 구현하지 말 것)

- 시작 날짜를 과거로 고른 경우 그 사이 기간의 처리
- 상세 화면 계절 연출의 기준 (오늘 날짜 vs 진행도)
- 로그인 사용자의 무료 습관 한도: 1개로 정했으나(위 결제·등급 규칙) 구현은 아직 (결제 도입 전까지는 제한 없음)
- 유료 상품 구성·가격 (구독제 방향은 정함. Play Billing 8 은 Kotlin 2.0.21 에서 CI 로 확인 중 — WF-03)
- 로그인 시 서버와 기기 양쪽에 기록이 있을 때 사용자에게 묻는지 여부 (현재 설계: 자동 병합)

## 3. 규칙 인덱스

| 파일 | 범위 |
|---|---|
| @./docs/rules/architecture.md | 모듈 경계, 의존 방향, 렌더러 경계 (ARCH-xx) |
| @./docs/rules/mvi.md | 화면 상태 계약 (MVI-xx) |
| @./docs/rules/compose.md | Compose 작성 규칙 (CMP-xx) |
| @./docs/rules/physics.md | 물리 엔진 (PHY-xx) |
| @./docs/rules/testing.md | 테스트 (TEST-xx) |
| @./docs/rules/workflow.md | 작업 방식, 커밋, 검증 게이트, 버전 관리 (WF-xx) |

## 4. 명령어

```bash
./gradlew detekt              # 정적 분석 (compose-rules 포함)
./gradlew lintDebug           # Android Lint
./gradlew testDebugUnitTest   # 단위 테스트 (JVM 모듈 포함)
./gradlew :build-logic:convention:test   # 빌드 규칙(ARCH-01) 테스트
./gradlew verifyRoborazziDebug   # 화면 캡처를 기준 이미지와 비교 (TEST-05)
# 화면을 일부러 바꿨으면 커밋 메시지에 [record screenshots] → CI가 기준 이미지를 다시 찍어 커밋
scripts/agent/quality-gate.sh --manual   # 위 전체를 에이전트 게이트와 같은 방식으로 실행
```

Android CLI가 설치되어 있고 Android Studio에 프로젝트가 열려 있다면:

```bash
android studio analyze-file <path>          # 편집한 파일을 IDE 인스펙션으로 검사
android studio render-compose-preview ...   # UI 변경 시 프리뷰를 렌더링해 확인
```

## 5. 작업 원칙 (요약 — 상세는 workflow.md)

1. 작업은 작게 쪼개고, 한 커밋에는 하나의 관심사만 담는다.
2. 검증 게이트를 통과시키기 위해 **검사를 약화하지 않는다** (설정 완화, `@Suppress`, baseline 추가, 테스트 삭제 금지 — 사람의 명시적 승인 필요).
3. "미정" 항목은 구현으로 결정하지 말고 사람에게 묻는다.
4. 같은 실수가 두 번 나오면 규칙과 검증 수단을 추가한다.

- **주색 (2026-12-13)**: 버튼·선택 칩·스위치 채움은 #E2D3BF, 그 위 글자는 #4A3828. 시스템 내비게이션 바는 투명으로 두어 각 화면 바탕색이 바 뒤까지 보이게 한다 (화면과 바가 같은 색).
