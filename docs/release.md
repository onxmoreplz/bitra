# 출시 가이드 (release)

bitra 를 Google Play 에 내기까지의 전 과정을 순서대로 적은 문서다. 마지막 정리: 2026-12-10.
- 사람이 해야 하는 일은 **[사람]**, 에이전트(Claude)가 대신하거나 도울 수 있는 일은 **[에이전트]** 로 표시한다.
- 콘솔 화면의 메뉴 이름은 Google·Firebase 가 자주 바꾼다. 메뉴가 다르게 보이면 이름이 아니라 **하려는 일**을 기준으로 찾는다.
- 짧은 체크박스 요약은 `docs/release-checklist.md`, 코드 쪽 남은 일은 `docs/todo.md`.

---

## 0. 먼저 알아둘 것 (막히기 쉬운 곳)

1. **제일 오래 걸리는 건 비공개 테스트다.** 개인 개발자 계정이 2023-11-13 이후에 만들어졌다면, 프로덕션을 신청하기 전에
   **테스터 12명이 14일 연속** 비공개 테스트에 참여해야 한다 (Google 안내 기준, 2026-12-10 확인).
   12명이 14일 동안 *계속* 가입돼 있어야 하므로 12명보다 넉넉히(20명 안팎) 모으는 편이 안전하다. 조직 계정이면 해당 없음.
   **그래서 아래 순서에서 1~4단계를 하루라도 빨리 끝내 첫 빌드를 올리는 게 일정을 정한다.**
2. **Play 에 올릴 aab 는 진짜 Firebase 설정으로 빌드해야 한다.** `app/google-services.json` 은 저장소에 없고,
   CI 는 Secrets 에 `GOOGLE_SERVICES_JSON_BASE64` 가 없으면 **가짜 설정**(`.github/ci/google-services.json`)으로 빌드한다.
   가짜 설정으로 만든 앱은 설치와 실행은 되지만 **Google 로그인·동기화·구독 확인이 전부 동작하지 않는다.**
   → 3단계에서 Secrets 를 등록한 뒤에 만든 aab 만 올린다.
3. **앱 서명 키 SHA 는 첫 업로드 뒤에야 알 수 있다.** Play 는 업로드한 앱을 자기 키로 다시 서명한다.
   이 키의 SHA-1/SHA-256 을 Firebase 와 `assetlinks.json` 에 넣어야 스토어에서 받은 앱의 로그인·초대 링크가 동작한다.
   → 그래서 "첫 업로드 → SHA 등록 → `google-services.json` 다시 받기 → 다시 빌드" 한 바퀴가 필요하다 (6단계).
4. **출시 키(keystore)를 잃어버리면 업데이트가 막힌다.** Play 앱 서명을 쓰면 업로드 키는 Play 에 재설정을 요청할 수 있지만 번거롭다. 두 곳 이상에 보관한다.
5. **구독은 로그인한 사용자만** 살 수 있고, 서버 확인(Cloud Function)이 배포되지 않으면 구독해도 권한이 안 열린다 (`Unverified`). Blaze(종량제) 요금제가 필요하다.

---

## 1. 전체 순서 한눈에

| 단계 | 내용 | 누가 | 걸리는 시간 | 막으면 |
|---|---|---|---|---|
| 1 | Play Console 개발자 계정 준비 · 테스터 모으기 시작 | 사람 | 계정 승인 며칠 + 테스터는 계속 | 14일 시계가 시작 안 됨 |
| 2 | 출시 키 만들기 | 사람 | 10분 | 서명된 aab 없음 |
| 3 | Firebase 설정(인증·Firestore·규칙) + `google-services.json` → GitHub Secrets | 사람 | 1~2시간 | 로그인 불가 빌드 |
| 4 | 법적 고지 페이지 올리기 (Hosting) | 사람 | 30분 | 스토어 등록 불가 (처리방침 URL) |
| 5 | Play 앱 만들기 · 스토어 등록정보 · 앱 콘텐츠 설문 | 사람 + 에이전트(문구) | 반나절 | 심사 제출 불가 |
| 6 | 첫 aab 업로드(비공개 테스트) → **앱 서명 SHA 등록** → 다시 빌드·업로드 | 사람 | 1시간 | 스토어판 로그인·초대 링크 실패 |
| 7 | 구독 상품 + 서버 확인(Cloud Function) | 사람 | 1~2시간 | 구독이 안 열림 |
| 8 | 실기기 검증 | 사람 | 반나절 | 숨은 크래시 |
| 9 | 14일 비공개 테스트 → 프로덕션 신청 | 사람 | 14일+ | |
| 10 | 출시 후 운영 | 사람 | 계속 | |

권장: **1단계를 오늘 시작**하고, 2·3·4를 이어서 해 6단계의 첫 업로드를 가능한 한 빨리 한다. 5·7은 테스트 기간 중에 병행할 수 있다.

---

## 2. 준비물

- Google 계정 (운영자용. **2단계 인증을 켠다** — 처리방침에 적어 둔 약속이다).
- 개발자 등록비 (Play Console, 1회 결제), 신용카드, 본인 확인용 신분증.
- 노트북 + Node.js 20 이상과 **최신** `firebase-tools`(`npm i -g firebase-tools@latest`). Functions 런타임은 Node 24 라 옛 CLI 는 거부한다. JDK 17 (`keytool`).
- 안드로이드 폰 1대 이상 (release APK 시험용), 가능하면 2대 (로그인 병합 시험).
- GitHub 저장소 관리자 권한 (Secrets 등록).
- 현재 값: 패키지명 `com.habittracker.bitra`, Firebase 프로젝트 `bitra-e7025`, 문의 메일 `bitra.help@gmail.com`,
  minSdk 26 / targetSdk 36, 구독 상품 ID `bitra_plus`, Functions 리전 `asia-northeast3`(서울).

---

## 3. 단계별 절차

### 1단계. Play Console 개발자 계정 · 테스터 모집 [사람]

- [ ] https://play.google.com/console 에서 개발자 계정을 만든다. 개인/조직 중 고른다 (개인 계정은 위 14일 규칙 적용, 조직은 D-U-N-S 번호와 확인 절차가 따로 필요).
- [ ] 계정 확인(신분증·결제) 절차를 끝낸다. 승인에 며칠 걸릴 수 있다.
- [ ] 테스터 12명 이상의 **Google 계정 메일**을 모은다. 팁:
  - Google 그룹 하나를 만들어 테스터를 모두 넣고, Play Console 비공개 테스트 트랙에 그 그룹을 등록하면 관리가 쉽다.
  - 테스터는 **opt-in 링크로 가입**해야 하고, 설치만 하는 게 아니라 14일 동안 *계속 가입 상태*여야 한다. 내부 테스트·공개 테스트는 이 조건에 포함되지 않는다.
  - 14일 동안 한 명이라도 빠져 12명 아래가 되면 시계가 다시 시작될 수 있다 → 여유 있게 모은다.

### 2단계. 출시 키 만들기 [사람]

한 번만 만든다. 노트북에서:

```bash
keytool -genkeypair -v -keystore bitra-release.jks -alias bitra -keyalg RSA -keysize 4096 -validity 10000
```

- [ ] 키스토어 비밀번호, 키 비밀번호(같게 해도 된다), 이름·조직 등을 입력한다.
- [ ] `bitra-release.jks` 파일과 비밀번호 두 개를 **비밀번호 관리자와 오프라인 백업(USB 등)** 에 보관한다. 저장소·메신저·클라우드 평문 금지 (`.gitignore` 가 `*.jks`, `*.keystore` 를 막는다).
- [ ] 키 지문을 뽑아 메모해 둔다 (3·6단계에서 쓴다):

```bash
keytool -list -v -keystore bitra-release.jks -alias bitra   # SHA1, SHA256 줄을 복사
```

이 키는 Play 앱 서명을 쓰면 **업로드 키**가 된다 (스토어에서 사용자가 받는 앱은 Play 가 관리하는 별도 *앱 서명 키*로 서명된다. 6단계).

### 3단계. Firebase 설정 + GitHub Secrets [사람]

Firebase 콘솔(https://console.firebase.google.com) → 프로젝트 `bitra-e7025`.

**3-1. Authentication**
- [ ] 빌드 → Authentication → 시작하기 → Sign-in method → **Google** 을 사용 설정한다. 프로젝트 공개용 이름·지원 이메일을 정한다.
      (이걸 켜야 앱의 Google 로그인이 동작하고 `default_web_client_id` 가 `google-services.json` 에 들어간다. 빠뜨리기 쉽다.)

**3-2. Firestore**
- [ ] 빌드 → Firestore Database 가 **서울(`asia-northeast3`)** 인지 확인한다. 위치는 만든 뒤 바꿀 수 없다. 아직 안 만들었다면 프로덕션 모드로 서울에 만든다.
- [ ] 규칙 탭에 `firebase/firestore.rules` 의 **전체 내용**을 붙여 넣고 게시한다. 안 하면 함께 채우는 병이 전부 거부된다 (2026-12-07 이후 `jars`·`invites` 규칙 추가됨).
- [ ] 규칙 플레이그라운드: 로그인한 사용자 uid 로 `users/다른uid/habits/x` **읽기가 거부**되는지 확인한다.
- [ ] TTL 정책: Firestore → 데이터 → TTL(또는 "TTL 정책") → 컬렉션 그룹 `invites`, 필드 `expiresAt` 에 켠다. 만료된 초대 문서가 계속 쌓이는 걸 막는다.
- [ ] 예산 알림: Google Cloud 콘솔 → 결제 → 예산 및 알림. 무료 한도(하루 읽기 5만·쓰기 2만)를 넘으면 쓰기가 실패한다. 구슬 한 알당 서버 쓰기는 1~2건으로 추정(실측 아님)이니 출시 뒤 실제 사용량을 본다.

**3-3. Android 앱 등록 · 지문**
- [ ] 프로젝트 설정 → 내 앱 → Android 앱 `com.habittracker.bitra` 가 등록돼 있는지 확인한다 (없으면 추가).
- [ ] 디지털 지문에 **업로드 키 SHA-1**(2단계에서 뽑은 것)을 추가한다. (debug 키 지문은 개발용으로 이미 있을 수 있다.)
- [ ] (6단계에서) **앱 서명 키 SHA-1** 도 추가한다. 지금은 못 한다.

**3-4. `google-services.json` 받기 → Secrets 등록**
- [ ] 프로젝트 설정 → 내 앱 → Android 앱 → `google-services.json` 다운로드. **지문을 추가할 때마다 다시 받는다** (지문이 파일 안의 OAuth 클라이언트에 반영된다).
- [ ] GitHub 저장소 → Settings → Secrets and variables → Actions → New repository secret 으로 다섯 개를 등록한다.

| Secret | 값 |
|---|---|
| `BITRA_KEYSTORE_BASE64` | `base64 -w0 bitra-release.jks` 의 출력 (macOS 는 `base64 -i bitra-release.jks`) |
| `BITRA_KEYSTORE_PASSWORD` | 키스토어 비밀번호 |
| `BITRA_KEY_ALIAS` | `bitra` |
| `BITRA_KEY_PASSWORD` | 키 비밀번호 |
| `GOOGLE_SERVICES_JSON_BASE64` | `base64 -w0 google-services.json` 의 출력 |

- 비밀번호에 특수문자가 있으면 따옴표 없이 그대로 붙여 넣는다. **앞뒤에 공백·줄바꿈이 들어가지 않게** 한다.
- 지금 CI 의 `:app:packageRelease` 가 "keystore password was incorrect" 로 실패한다면 `BITRA_KEYSTORE_PASSWORD` / `BITRA_KEY_PASSWORD` 값이 틀렸거나(공백 포함) `BITRA_KEYSTORE_BASE64` 가 깨진 것이다. 로컬에서 `keytool -list -keystore bitra-release.jks` 로 비밀번호가 맞는지 먼저 확인한다.
- 확인: Secrets 등록 뒤 `Android CI` 를 직접 실행하면 release 빌드가 이 키로 서명되고, Artifacts 의 `app-release.aab` 가 **스토어에 올릴 수 있는 파일**이다 (Secrets 가 없으면 debug 키로 서명되어 올릴 수 없다).
- 이 파일에는 Firebase 웹 API 키가 들어 있다. 비밀번호 같은 비밀은 아니지만(앱에도 들어간다) 공개 저장소에 올리지 않는다. Artifacts 는 저장소 권한자만 받을 수 있고 14일 뒤 지워진다.

**3-5. Google Cloud 콘솔 (같은 프로젝트)**
- [ ] API 및 서비스 → OAuth 동의 화면: 앱 이름 `bitra`, 사용자 지원 이메일·개발자 연락처 `bitra.help@gmail.com`, 개인정보처리방침 `https://bitra-e7025.web.app/privacy`(4단계 이후 열린다). 로그인 창에 이 이름이 보인다.
- [ ] 게시 상태가 "테스트"이면 테스트 사용자만 로그인할 수 있다. 기본 범위(이메일·프로필)만 쓰므로 "프로덕션으로 게시"해도 별도 검수가 필요 없는 경우가 보통이다. 게시 전에는 비공개 테스터의 Google 계정이 로그인되는지 꼭 확인한다.

### 4단계. 법적 고지 페이지 올리기 (Firebase Hosting, 무료) [사람]

원본은 `site/public/` (개인정보 처리방침 `privacy.html`, 이용약관 `terms.html`, 계정 삭제 요청 `delete.html`, 초대 `join.html`, 첫 화면 `index.html`).
`firebase.json` 의 `cleanUrls` 로 `/privacy`, `/terms`, `/delete` 주소가 되고, `/j/**` 는 초대 페이지로 간다.

```bash
npm install -g firebase-tools   # 한 번만
firebase login                  # 한 번만, 브라우저로 Google 계정 로그인
cd 저장소_폴더
grep -rn "__" site/public       # 아무것도 안 나와야 한다 (자리표시자가 남았으면 올리지 않는다)
firebase deploy --only hosting  # https://bitra-e7025.web.app 에 올라간다
```

- [ ] 폰 브라우저에서 `https://bitra-e7025.web.app/privacy`, `/terms`, `/delete` 가 열린다.
- [ ] 처리방침의 **시행일(현재 2026-12-20)** 이 출시 전에 이미 지난 날짜인지 확인한다. 시행일이 실제 출시일보다 *늦으면* 날짜를 출시일로 맞춰 다시 deploy 한다 (14일 테스트 때문에 프로덕션은 빨라야 12월 말이다).
- [ ] 처리방침은 개인정보보호위원회 「개인정보 처리방침 작성지침」의 필수 항목을 따른 **초안이며 법률 검토를 받은 문서가 아니다.** 앱의 실제 동작(수집 항목·보관 기간·삭제 순서)이 바뀌면 같은 커밋에서 페이지도 고친다. 처리방침을 바꾸면 시행 7일 전(중요한 변경은 30일 전)에 알린다고 적어 두었다.
- 앱 링크 지문(`assetlinks.json`)은 6단계에서 앱 서명 키 지문을 얻은 뒤 다시 deploy 한다.

### 5단계. Play Console 앱 만들기 · 설문 [사람 + 에이전트]

- [ ] 모든 앱 → 앱 만들기: 이름 `Bitra`, 기본 언어(영어 권장 — 앱 문구 정본이 영어. 앱은 한국어·스페인어·일본어·중국어도 지원하므로 스토어 설명도 그 언어로 더할 수 있다), 앱/무료, 선언 체크.
- [ ] **앱 콘텐츠** (모두 채워야 심사 제출 가능):
  - 개인정보처리방침: `https://bitra-e7025.web.app/privacy`
  - 앱 액세스: 로그인 없이 모든 기능을 볼 수 있음 (두 번째 습관부터만 로그인 필요) → 심사용 계정 불필요
  - 광고: 없음
  - 콘텐츠 등급: 설문 응답 (폭력·성적 내용·도박 없음, 사용자 생성 콘텐츠는 *공유되지 않는 본인 기록* + *함께 채우는 병의 상대 1명과 메모 공유*)
  - 타겟층: 만 13세 이상(처리방침은 만 14세 이상 대상) — 아동 대상 아님
  - 데이터 보안(아래 표)
  - 정부 앱·금융 기능·건강 앱 등 해당 없음 항목 "아니요"
  - 계정 삭제: 앱 내 삭제(설정 → 계정 삭제) + 웹 삭제 요청 `https://bitra-e7025.web.app/delete`
- [ ] **스토어 등록정보**: 앱 이름, 짧은 설명(80자), 긴 설명(4000자), 아이콘 512×512 (`docs/store/icon-512.png`), 그래픽 이미지 1024×500, 휴대전화 스크린샷 2장 이상(권장 4~8장, 1080×1920 안팎), 카테고리(생산성 또는 라이프스타일), 연락처 이메일 `bitra.help@gmail.com`.
  - [에이전트] 영/한 설명문 초안, 스크린샷 구성안(첫 장은 병이 차오르는 상세 화면), 그래픽 이미지 시안을 만들어 줄 수 있다. 스크린샷은 실기기에서 직접 찍는 게 가장 깨끗하다.
- [ ] 무료 앱이지만 **구독이 있으므로** 결제 프로필(판매자 정보)을 만든다. 구독 상품은 7단계에서 만든다.

**포그라운드 서비스 신고 (모래시계 타이머, 2026-12-27)**

aab 를 올리면 Play Console › 앱 콘텐츠에 "포그라운드 서비스 권한" 신고가 생긴다. 하지 않으면 심사에 올릴 수 없다.

- 유형: **특수 용도**(`FOREGROUND_SERVICE_SPECIAL_USE`). 쓰는 곳은 모래시계 타이머(`HourglassService`) 하나다.
- 설명(영문 초안): "The user turns over an on-screen hourglass to start a countdown of 1 to 60 minutes. The service keeps the countdown on time while the screen is off, shows the time left in an ongoing notification with a Stop action, and rings when it ends. It never starts by itself and stops when the countdown ends."
- 미뤄지거나 중단되면: 타이머가 제때 울리지 않는다. 앱은 정확한 알람 권한(`SCHEDULE_EXACT_ALARM`)을 쓰지 않는다.
- **시연 영상 링크**가 필요하다: 모래시계를 뒤집고 → 홈으로 나가 진행 알림을 보이고 → 끝나 울리는 것까지 (1분으로 맞추면 짧다).

**데이터 보안 설문 입력값 (앱 동작 기준 초안 — 제출 전에 앱과 다시 맞춰 본다)**

| 항목 | 입력 |
|---|---|
| 데이터 수집·공유 | 수집함 / 제3자 공유 안 함 / 전송 중 암호화됨 / 사용자가 삭제 요청 가능 (웹 주소 `…/delete`) |
| 개인 정보 › 이메일 주소, 이름, 사용자 ID | 수집, 목적 "앱 기능"·"계정 관리". 필수 아님(로그인은 선택) |
| 앱 활동 › 기타 사용자 생성 콘텐츠 (습관 이름·다짐·구슬 기록·구슬 메모) | 수집, 목적 "앱 기능". 선택 |
| 금융 정보 › 구매 내역 | **검토 필요**: 구독 구매 토큰을 우리 서버(Cloud Function)로 보내 확인한다. Play 가 처리하는 결제 정보와 별개로 "수집"으로 적어야 하는지 설문 안내를 읽고 정한다 |
| 기기 또는 기타 ID | 수집(이용 통계의 앱 인스턴스 ID), 목적 "분석". 선택(설정에서 끌 수 있음). 계정과 연결하지 않음 |
| 앱 정보 및 성능 › 비정상 종료 로그 | 수집(앱이 멈출 때의 스택 트레이스·기기 모델·OS·앱 버전), 목적 "분석"(앱 안정성). 선택(설정의 이용 통계를 끄면 함께 꺼짐). 계정과 연결하지 않음 |
| 앱 활동 › 앱 상호작용 | 수집(본 화면의 종류, 습관 만들기·구슬 담기·병 봉인·일기 작성·모래시계 뒤집기·한도 도달·결제 시트 열림·결제 시작과 결과의 횟수), 목적 "분석". 선택(설정에서 끌 수 있음) |
| 위치 › 대략적인 위치 | **검토 필요**: 접속 IP 로 국가·지역을 추정해 통계에 쓴다. Firebase 의 Play 데이터 보안 안내를 읽고 "수집"으로 적을지 정한다 |
| 광고 ID·정확한 위치·연락처·사진·마이크 | 수집 안 함 (광고 ID 권한은 합쳐진 매니페스트에서 뺐다) |

이용 통계 SDK 가 합쳐 넣는 광고 ID 권한(`com.google.android.gms.permission.AD_ID`)은 매니페스트에서 `tools:node="remove"` 로 뺐다. 제출 전에 받은 aab 로 권한 목록에 없는지 확인한다.

앱이 요청하는 권한: 알림(`POST_NOTIFICATIONS`), 재부팅 후 알림 다시 예약(`RECEIVE_BOOT_COMPLETED`), 결제 라이브러리가 더하는 `com.android.vending.BILLING`. 위험 권한 선언 양식은 필요 없다.
OpenGL ES 3.0 미만 기기에는 스토어가 앱을 보여주지 않는다 (`uses-feature`).

### 6단계. 첫 업로드 → 앱 서명 키 등록 → 다시 빌드 [사람]

1. [ ] GitHub 저장소 → Actions → `Android CI` → **Run workflow** (develop) 로 출시 빌드를 돌린다 (하루 한 번과 직접 실행할 때만 만들고, 5일 뒤 지워지니 받아 둔다) → 그 실행의 Artifacts 의 `habittracker-release-…` 를 내려 받는다 → `app-release.aab` (같은 폴더의 `mapping.txt` 는 크래시 분석용으로 보관).
   - **이 aab 는 3-4 의 Secrets 를 등록한 *뒤*에 돈 CI 실행이어야 한다.** 이전 실행의 aab 는 가짜 Firebase 설정이다.
   - `versionCode` 는 CI 실행 번호라 매번 오른다 (Play 는 같은 versionCode 를 다시 받지 않는다). `versionName` 은 `app/build.gradle.kts` 의 `"1.0"`.
2. [ ] Play Console → 테스트 → **비공개 테스트** → 트랙 만들기 → 테스터(1단계의 그룹) 등록 → 새 버전 만들기 → aab 업로드 → 출시 노트 → 검토 → 출시.
   - 처음 올릴 때 "Play 앱 서명" 사용에 동의한다 (권장 기본값). 비공개 테스트도 심사를 거치며 몇 시간~며칠 걸릴 수 있다.
3. [ ] **앱 서명 키 지문 확인**: Play Console → 테스트 및 출시 → 앱 무결성 → 앱 서명 → "앱 서명 키 인증서"의 **SHA-1, SHA-256**, 그리고 "업로드 키 인증서" 지문을 복사한다.
4. [ ] **Firebase**: 프로젝트 설정 → Android 앱 → 디지털 지문에 **앱 서명 키 SHA-1** 과 업로드 키 SHA-1 을 모두 추가한다 → `google-services.json` 을 **다시 받는다**.
5. [ ] **GitHub Secrets** 의 `GOOGLE_SERVICES_JSON_BASE64` 를 새 파일 값으로 **갱신**한다.
6. [ ] **앱 링크**: `site/public/.well-known/assetlinks.json` 의 `sha256_cert_fingerprints` 배열에 **앱 서명 키 SHA-256** 을 추가한다 (기존 지문은 남긴다. 형식 `AB:CD:…` 대문자·콜론. 잘못 넣으면 오류 없이 확인만 실패한다) → `firebase deploy --only hosting`.
7. [ ] 코드 변경이 있었거나 Secrets 를 갱신했으니 푸시해 CI 를 다시 돌리고, 새 `app-release.aab` 를 비공개 테스트에 새 버전으로 올린다.
8. [ ] 스토어에서 받은 빌드를 폰에 설치해 확인한다:
   - Google 로그인이 된다 (실패하면 SHA 누락 — 아래 "막혔을 때").
   - `adb shell pm get-app-links com.habittracker.bitra` 에서 `bitra-e7025.web.app: verified` (스토어에서 받은 빌드로만 확인된다).
   - 초대 링크 `https://bitra-e7025.web.app/j/{코드}` 를 누르면 앱이 바로 열린다. 설치 전에 눌렀다면 스토어 링크의 `referrer=invite={코드}` 로 설치 후 첫 실행에 참여 화면이 열린다.

### 7단계. 구독과 서버 확인 [사람]

자세한 구조·한계는 `docs/subscription-verification.md`. 순서:

- [ ] **Play Console 구독 상품 만들기**: 수익 창출 → 제품 → 정기 결제 → 상품 ID **`bitra_plus`**(코드의 `PlaySubscriptionStore.PRODUCT_ID`) 하나 → 그 안에 **기본 요금제**(월·연 등)와 가격을 만들고 활성화한다. 가격·요금제 구성은 코드에 없고 Play 가 준 목록을 그대로 보여 주므로 콘솔에서만 정한다 (가격은 아직 미정). 프로모션(offerId 있는 요금제)은 앱에서 보여주지 않는다.
  - 상품을 만들려면 앱이 한 번 이상 업로드돼 있어야 하고 결제 프로필이 필요하다.
- [ ] **Firebase 요금제를 Blaze(종량제)로 올린다**. Cloud Functions 배포에 필요하다. 사용량이 적으면 무료 한도 안에 들지만 카드 등록이 필요하다. 5단계 예산 알림을 꼭 켜 둔다.
- [ ] **Google Play Developer API 사용 설정**: Google Cloud 콘솔 → API 및 서비스 → 라이브러리 → "Google Play Android Developer API" → 사용.
- [ ] **함수 배포** (저장소 루트에서):

```bash
firebase deploy --only functions   # predeploy 가 npm install·tsc 를 돌린다. 리전 asia-northeast3
```

- [ ] **Play Console 이 함수의 서비스 계정을 알게 한다.** 함수가 Play 에 구독 조회를 하려면 함수가 쓰는 서비스 계정에 권한이 있어야 한다.
  1. 배포된 `verifySubscription` 이 실제로 쓰는 서비스 계정을 확인한다: Google Cloud 콘솔 → Cloud Run(2세대 함수) → `verifysubscription` 서비스 → 보안 탭의 서비스 계정. 기본값은 `<프로젝트 번호>-compute@developer.gserviceaccount.com` 일 수 있다 (예전 문서의 `…@appspot.gserviceaccount.com` 은 1세대 함수 기준이라 이 프로젝트에선 다를 수 있다 — **콘솔에 실제로 적힌 주소를 쓴다**).
  2. Play Console → (설정의) API 액세스에서 Google Cloud 프로젝트를 연결한다.
  3. Play Console → 사용자 및 권한 → 사용자 초대 → 위 서비스 계정 메일 → 권한 **"재무 데이터 보기"** 와 **"주문 및 구독 관리"**.
  4. 반영에 몇 시간 걸릴 수 있다.
- [ ] **라이선스 테스터**: Play Console → 설정 → 라이선스 테스트에 테스트 계정을 넣는다 (테스트 구매는 실제 결제가 되지 않는다).
- [ ] **시험**: 비공개 테스트 빌드로 ① 로그인 → ② 설정 화면의 구독 줄 → ③ 결제 시트에서 구매 → ④ 구독 상태가 "구독 중"으로 바뀌고 두 번째 습관이 만들어지는지 → ⑤ Play 에서 해지 → 상태가 "종료일 표시"로 → ⑥ 기기 날짜를 바꿔도 상태가 안 바뀌는지.
  - 실패하면 Firebase 콘솔 → Functions → 로그에서 `verifySubscription` 오류를 본다. `PERMISSION_DENIED`/`unavailable` 이면 서비스 계정 권한(위 3), `invalid-argument` 이면 상품 ID 불일치.
- 아직 없는 것: 구독 변경 실시간 알림(RTDN, 해지·환불은 앱이 다음에 확인할 때 반영), 함께 채우는 병 참여 화면의 "업그레이드" 버튼(안내 문구만).
- 구독 가격이 확정되기 전에는 프로덕션에서 구독을 켜지 않는 것도 방법이다 (결제 시트는 Play 가 준 요금제가 없으면 "불러올 수 없음"을 보인다).

### 8단계. 실기기 검증 (코드로 못 본 것) [사람]

release APK(R8)로 확인한다. CI Artifacts 의 `app-release.apk` 를 설치하거나 스토어 비공개 빌드를 쓴다.

- [ ] **R8 후 동작**: 병(2D 그림 + 물리)이 떨어지고 쌓이는지, 온보딩 3장, 저장(Room), 위젯, 알림, 소리·진동. 크래시가 나면 `mapping.txt` 로 스택을 되돌려 읽는다. (R8 규칙은 `app/proguard-rules.pro`.)
- [ ] **구슬이 유리 바닥을 뚫어 보이지 않는지** (`BEAD_LIFT` 56 으로 올림 — 실기기 확인 전).
- [ ] **메인 화면**: 화분이 판자 위에 제대로 서 있는지, 오늘 담은 병의 이름표, 병 20개 이상일 때 스크롤 성능.
- [ ] **상세 화면**: 선반의 완성 병(사진 병)이 보이는지, 메모 남기기 창(종이 창) 위치가 키보드 위에 오는지.
- [ ] **두 기기 로그인**: 두 기기(또는 삭제 후 재설치)로 로그인해 기록이 합쳐지는지, 로그아웃(이 기기 기록 삭제)·계정 삭제 뒤 Firebase 콘솔에 사용자 기록이 남지 않는지.
- [ ] **함께 채우는 병**: 초대 → 참여 → 상대 구슬 실시간 반영 → 떠나기.
- [ ] **알림**: 시각에 맞춰 오는지(몇 분 오차 허용), 그날 이미 담았으면 안 오는지, 재부팅 뒤에도 예약되는지. 제조사 절전 기능이 강한 기기(삼성·샤오미 등)에서 시험한다.
- [ ] **다양한 기기**: 작은 화면, 큰 글자(글꼴 크기 최대), 태블릿·폴더블(targetSdk 36 에서는 큰 화면에서 세로 고정이 무시될 수 있다 — `docs/todo.md` D), Google Play 서비스 없는 기기.
- [ ] 16KB 페이지 정렬은 CI 가 매번 확인한다 (`scripts/check-16kb-alignment.py`).
- [ ] 설정 → 오픈소스 라이선스 목록(`LicensesScreen.kt`)이 실제 의존성과 맞는지.
- [ ] 올리브 화분 이미지(`olive_plant.webp`)의 **사용 권한**을 확인한다. 시안 이미지에서 오려 낸 것이라 스토어 출시 전에 권한이 없으면 직접 그리거나 라이선스 있는 그림으로 바꾼다.

### 9단계. 14일 테스트 → 프로덕션 [사람]

- [ ] 6단계 2번에서 12명 이상이 가입하고 나서부터 14일을 센다. Play Console 의 비공개 테스트 화면에서 가입 테스터 수를 매일 확인한다.
- [ ] 기간 동안 피드백을 받고 크래시(Play Console → 품질 → Android vitals)를 확인한다. 고치면 새 aab 를 같은 비공개 트랙에 올린다 (테스터는 유지된다).
- [ ] 14일이 지나면 Play Console 의 **프로덕션 액세스 신청** 질문지에 답한다 (테스트 방법, 앱 설명, 출시 준비 상태). 승인까지 며칠 걸릴 수 있다. 질문은 "테스트에서 무엇을 배워 무엇을 고쳤는가" 처럼 실제 테스트 내용을 구체적으로 적을수록 좋다.
- [ ] 승인되면 프로덕션 트랙에 같은 aab(또는 새 버전)를 올리고, 국가·지역(대한민국 우선)을 정하고, 단계적 출시(예: 20% → 100%)를 고른다.
- [ ] 출시 직전 **targetSdk** 요구 수준을 확인한다 (현재 36). Play 는 신규 앱·업데이트의 목표 API 수준을 해마다 올린다 — Console 의 "목표 API 수준" 안내와 `docs/todo.md` 를 대조한다.

### 10단계. 출시 후 운영 [사람]

- [ ] **계정 삭제 요청 메일** (`bitra.help@gmail.com`)은 **10일 안에** 처리한다 (아래 "계정 삭제 요청 처리").
- [ ] 운영자 Google 계정 2단계 인증 유지 (처리방침의 약속).
- [ ] 업데이트 때마다: 코드 푸시 → `Android CI` 직접 실행 → 성공 → Artifacts 의 새 aab → Play Console 에 새 버전 (versionCode 는 CI 실행 번호라 자동 증가, 사용자에게 보이는 `versionName` 을 바꾸려면 `app/build.gradle.kts`).
- [ ] 매 릴리스의 `mapping.txt` 를 보관한다 (크래시 스택 해독용). Play Console 에 업로드하면 Android vitals 가 자동으로 해독해 준다.
- [ ] 크래시율·ANR·리뷰를 주 1회 확인한다. 별점 낮은 리뷰의 원인은 대부분 로그인 실패(SHA 누락)나 알림 미도착(제조사 절전)이다.
- [ ] Firebase 사용량(Firestore 읽기·쓰기, Functions 호출)을 예산 알림과 함께 본다.

---

## 4. 참고

### CI 와 빌드

- CI 는 하루 한 번과 직접 실행할 때 detekt·lint·단위 테스트·화면 캡처 비교 → debug APK → release(R8) `assembleRelease bundleRelease` → 16KB 정렬 확인을 돌린다.
- Secrets 가 모두 있으면 release 빌드가 출시 키 + 진짜 Firebase 설정으로 만들어진다. 없으면 debug 키 + 가짜 설정이라 **스토어에 올릴 수 없다** (R8 빌드가 깨지지 않는지 시험하는 용도).
- 로컬에서 서명 빌드를 만들려면 환경 변수 네 개를 쓴다 (그리고 `app/google-services.json` 에 진짜 파일을 둔다):

```bash
export BITRA_KEYSTORE_FILE=/abs/path/bitra-release.jks
export BITRA_KEYSTORE_PASSWORD=...
export BITRA_KEY_ALIAS=bitra
export BITRA_KEY_PASSWORD=...
BITRA_VERSION_CODE=10 ./gradlew bundleRelease   # app/build/outputs/bundle/release/app-release.aab
```

- CI 가 일시적으로 Maven 429(너무 많은 요청)나 Robolectric jar 다운로드 오류로 실패하면 코드 문제가 아니다. 실행 화면의 "Re-run failed jobs" 로 다시 돌린다.
- 화면을 일부러 바꿨으면 커밋 메시지에 `[record screenshots]` 를 넣는다. CI 가 기준 이미지를 다시 찍어 같은 브랜치에 커밋하므로, 그 뒤에는 `git pull` 로 받는다.

### 출시 키를 잃어버렸을 때

- Play 앱 서명을 쓰고 있다면 Play Console → 앱 무결성 → 앱 서명 → "업로드 키 재설정 요청". 새 업로드 키를 만들어 인증서(.pem)를 올리고 Google 의 승인을 기다린다 (며칠). 승인 전에는 업데이트를 올릴 수 없다.
- Play 앱 서명을 쓰지 않았다면 복구할 수 없다 (새 앱으로 다시 올려야 한다). 그래서 첫 업로드 때 반드시 Play 앱 서명에 동의한다.

### 계정 삭제 요청 처리 (메일로 온 것, 사람이 직접)

`delete.html` 은 앱을 쓸 수 없는 사람에게 메일 요청을 안내한다. 받으면 10일 안에:

1. 요청 메일의 발신 주소가 Firebase 콘솔 → Authentication → 사용자 목록의 이메일과 같은지 확인한다. 다르면 본인 확인을 추가로 요청한다.
2. 그 사용자의 UID 를 복사한다.
3. Firestore Database → `users/{UID}` 문서의 `habits`, `beads` 하위 컬렉션을 삭제한다 (콘솔의 "컬렉션 삭제").
4. 그 사용자가 함께 채우는 병(`jars`)에 참여 중이면, 병에서 이 사용자의 구슬 `ownerUid` 를 `"deleted"` 로 바꾸고 메모·이름을 지운다 (앱의 계정 삭제가 하는 것과 같은 처리). 마지막 사람이면 병과 구슬을 지운다.
5. Authentication → 그 사용자 → "계정 삭제".
6. 삭제했다고 회신한다. 요청 메일은 처리 후 1년 보관 뒤 지운다 (처리방침 2항).

순서가 중요하다: 계정을 먼저 지우면 UID 를 찾기 어려워 Firestore 기록이 남는다.

### 막혔을 때 (증상 → 원인)

| 증상 | 가장 흔한 원인 |
|---|---|
| 스토어에서 받은 앱만 Google 로그인 실패, 폰에 직접 설치한 앱은 됨 | Firebase 에 **앱 서명 키 SHA-1** 이 없다 (6단계 4). 추가 후 `google-services.json` 을 다시 받아 Secrets 갱신 → 재빌드 |
| 모든 빌드에서 로그인 실패 | Authentication 의 Google 공급자가 꺼져 있다 / aab 가 가짜 `google-services.json` 으로 빌드됐다 (`GOOGLE_SERVICES_JSON_BASE64` 없음) |
| 로그인 창에 "access blocked / 앱이 확인되지 않음" | OAuth 동의 화면이 "테스트" 상태이고 그 계정이 테스트 사용자가 아니다 |
| 함께 채우는 병이 전부 "권한 없음" | Firestore 규칙을 게시하지 않았거나 옛 규칙이다 (3-2) |
| 초대 링크가 앱 대신 브라우저로 열림 | `assetlinks.json` 에 앱 서명 키 SHA-256 이 없다 / 아직 `verified` 가 아니다 (6단계 6·8) |
| 구독했는데 권한이 안 열리고 설정에 "확인 중" | 함수 미배포, Blaze 아님, 서비스 계정에 Play 권한 없음, 또는 로그인하지 않은 채로 구매 (7단계) |
| Play 가 aab 를 거부: "versionCode 가 이미 사용됨" | 같은 CI 실행의 aab 를 두 번 올렸다. 새 푸시로 새 실행 번호를 받는다 |
| Play 가 aab 를 거부: "debug 키로 서명됨" | Secrets 가 없거나 이름이 틀렸다 (3-4). CI 로그의 "Restore release keystore" 단계를 본다 |
| CI `packageRelease` 에서 "keystore password was incorrect" | `BITRA_KEYSTORE_PASSWORD`/`BITRA_KEY_PASSWORD` 가 틀렸거나 공백이 섞였다 (3-4 안내) |
| 알림이 안 옴 | 앱을 강제 종료하면 예약이 지워진다 / 제조사 절전 / 알림 권한 거부. OS 동작이라 막을 수 없다 |

### 에이전트(Claude)에게 시킬 수 있는 일

- 스토어 설명문(영/한)·출시 노트·스크린샷 구성안·그래픽 이미지 시안 작성
- 처리방침/데이터 보안 답변과 앱 동작이 맞는지 코드 대조
- Firestore 규칙·Functions·CI 변경과 설명, 로그를 붙여 주면 원인 분석
- **할 수 없는 일**: 개발자 계정 생성·결제·신분 확인, 비밀번호 입력, 약관 동의, 키스토어 생성·보관, 구독 가격 결정

---

## 5. 출시 전 최종 점검표

- [ ] 1~9단계 체크박스를 모두 확인했다
- [ ] 스토어판 빌드로 로그인 · 초대 링크 · 구독 · 알림 · 위젯이 실기기에서 동작한다
- [ ] 처리방침·이용약관·삭제 페이지가 최신이고 시행일이 맞다
- [ ] 키스토어와 비밀번호가 두 곳 이상에 있다
- [ ] 예산 알림과 2단계 인증이 켜져 있다
- [ ] 올리브 이미지 사용 권한을 확인했다
