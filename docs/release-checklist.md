# 출시 준비 체크리스트 (사람이 직접 · 2026-12-09)

콘솔·계정 작업이라 에이전트가 대신할 수 없는 것만 모았다. 위에서부터 순서대로 하면 막히지 않는다.
세부 설명은 `docs/release.md`, 코드 쪽 남은 일은 `docs/todo.md`.

## 0. 출시 전에 꼭 되돌릴 임시 설정 (2026-12-14)

- [ ] **디버그 한도 우회 제거**: `PlayEntitlementRepository` 의 `bypass` (debuggable 빌드에서 구독 없이 `UNLIMITED_HABITS` 를 준다). 지운 뒤 로그인한 무료 계정으로 두 번째 병을 만들 때 결제 시트가 뜨는지 확인한다.
- [ ] **무작위 기념일 제거** (2026-12-31): `TrialEventDayStarter.kt` 와 `EventBeads.trial`(`TrialEventDay`), CI 스크립트의 `bitra_bead`. 올리브의 무작위 단계(`TrialOliveStage.kt`, `PreferencesAppEntryRepository.trialStage`, `bitra_olive`)도 함께 지운다. debug 빌드에서만 돌아 release 에는 영향이 없다.
- [ ] **구독이 끝난 뒤 잠금 확인**: 라이선스 테스터로 구독 → 습관 5개 → 해지 → 기간이 끝난 뒤, 처음 만든 습관만 담기고 나머지 4개는 기록만 보이며 담기 버튼이 결제 시트를 여는지, 다시 구독하면 바로 풀리는지 본다. 위젯과 알림도 함께 본다. (debug 빌드에서 미리 보려면 로그인한 뒤 `adb shell settings put global bitra_free 1`)
- [ ] 위 둘을 지운 빌드로, 비회원 1개 제한 → 로그인 → 무료 회원 1개 제한 → 결제 시트 흐름을 처음부터 다시 본다.

## 0-1. 오늘 바로 시작 (시간이 오래 걸리는 것)

- [ ] **Play Console 개발자 계정 확인.** 개인 계정이면 프로덕션 전에 비공개 테스트를 **테스터 12명 이상, 14일 연속**으로 해야 한다. 가장 오래 걸리니 제일 먼저 시작한다.
- [ ] 테스터 12명 모으기 (Google 그룹 하나를 만들어 Play Console 비공개 테스트 트랙에 등록하면 관리가 쉽다).

## 0-2. 이용 통계 (2026-12-15, 비로그인 포함 — 사용자 결정)

코드는 들어갔고(`AnalyticsTracker`, `docs/rules/analytics.md`), 콘솔에서 할 일이 남았다.

- [ ] **Firebase 콘솔에서 Google Analytics 사용 설정** (프로젝트 설정 › 통합). 켠 뒤 `google-services.json` 을 다시 받아 `GOOGLE_SERVICES_JSON_BASE64` Secret 도 갱신한다. 안 켜면 이벤트가 도착하지 않는다.
- [ ] **데이터 보관 기간을 14개월로** 둔다 (Analytics 관리 › 데이터 설정 › 데이터 보관). 처리방침에 "14개월이 지나면 자동 삭제"라고 적었다. 기본값은 이보다 짧을 수 있다.
- [ ] Analytics 의 **데이터 공유 설정**(Google 신호 포함)을 끈다. 광고 개인화는 앱에서도 꺼 두었다.
- [ ] **실기기로 도착 확인**: `adb shell setprop debug.firebase.analytics.app com.habittracker.bitra` 후 Firebase 콘솔 DebugView 에서 `screen_view`(screen_name)·`habit_created`·`bead_dropped`·`jar_sealed`·`diary_saved`·`hourglass_started`·`paywall_shown`·`purchase_started`·`purchase_finished` 가 오는지 본다. 설정 › 개인정보 › 이용 통계를 끄면 더는 오지 않는지도 본다 (ANALYTICS-02).
- [ ] **맞춤 측정기준 등록** (Analytics 관리 › 맞춤 정의, 이벤트 범위): `source`, `plan`, `result`, `jar_beads`, `daily_limit`, `shared`, `from_widget`, `minutes`. 등록하지 않으면 보고서에서 값을 나눠 볼 수 없다.
- [ ] **크래시 보고 확인 (ANALYTICS-03)**: 앱을 켠 뒤 Firebase 콘솔 Crashlytics 가 앱을 인식하는지 본다(첫 크래시 후 표시). 이용 통계를 끈 채 일부러 낸 크래시는 올라오지 않아야 한다. 릴리스 빌드 mapping 파일이 올라가는지(스택이 읽히는지)도 본다.
- [ ] 처리방침이 바뀌었으니 4단계의 Hosting deploy 를 다시 한다.
- [ ] Play 데이터 보안 양식을 `docs/release.md` 의 표대로 고친다 (기기 ID·앱 상호작용·대략적 위치).
- [ ] **법률 검토가 필요한 것 (제가 정할 수 없다)**: 이용 통계를 "기본 켬 + 설정에서 끄기"로 두었다. 한국 개인정보 보호법상 처리 근거(동의가 필요한지, 정당한 이익으로 충분한지)와, 출시 국가에 유럽(EEA)을 넣으면 첫 실행 동의 화면이 필요한지는 검토한다. 필요하면 기본값을 "끔"으로 바꾸거나 동의 화면을 더한다 (`FirebaseAnalyticsTracker` 의 기본값 한 곳).

## 0-3. 모래시계 타이머 (2026-12-27)

- [ ] **실기기 확인**: 1분으로 맞춰 뒤집고 화면을 끈다 → 1분 뒤 놋그릇 소리와 진동이 제때 오는지(전에 설치한 폰이면 앱 정보 › 알림에 "모래시계 끝"이 하나만 있는지도), 진행 알림의 카운트다운과 "멈추기"가 되는지, 최근 앱에서 앱을 밀어 없애도 끝나는지. 절전이 강한 제조사 폰이면 25분으로도 본다. 흐르는 화면을 5분쯤 켜 두고 발열과 배터리도 본다(줄기와 숨의 빛이 계속 움직인다).
- [ ] **시연 영상**을 찍어 둔다 (Play 포그라운드 서비스 신고에 필요, 내용은 `docs/release.md`).

## 1. 출시 키 만들기 (한 번만, 노트북에서)

```bash
keytool -genkeypair -v -keystore bitra-release.jks -alias bitra -keyalg RSA -keysize 4096 -validity 10000
```

- [ ] `bitra-release.jks` 와 비밀번호 두 개를 **비밀번호 관리자**에 보관한다 (저장소·클라우드 드라이브 평문 금지). 잃으면 업데이트가 막힌다. Play 앱 서명을 쓰면 업로드 키 재설정을 요청할 수 있다.
- [ ] CI 가 이 키로 서명하게 하려면 GitHub 저장소 → Settings → Secrets and variables → Actions 에 다섯을 등록한다.

| Secret | 값 |
|---|---|
| `BITRA_KEYSTORE_BASE64` | `base64 -w0 bitra-release.jks` (macOS 는 `base64 -i bitra-release.jks`) 의 출력 |
| `BITRA_KEYSTORE_PASSWORD` | 키스토어 비밀번호 |
| `BITRA_KEY_ALIAS` | `bitra` |
| `BITRA_KEY_PASSWORD` | 키 비밀번호 |
| `GOOGLE_SERVICES_JSON_BASE64` | `base64 -w0 google-services.json`. 없으면 CI 가 가짜 설정으로 빌드해 **로그인·동기화가 안 되는 aab** 가 나온다 |

  Secrets 가 있으면 CI 의 release 빌드가 이 키로 서명되고, `app-release.aab` 가 Artifacts 에 올라간다 (없으면 debug 키로 서명되어 스토어에 올릴 수 없다).
- [ ] 키 지문을 뽑아 둔다 (아래 2·3 에서 쓴다): `keytool -list -v -keystore bitra-release.jks -alias bitra` → SHA-1, SHA-256

## 2. Firebase 콘솔 (로그인·함께 채우는 병이 동작하려면 필수)

- [ ] **Firestore 규칙 게시**: Firestore Database → 규칙 → `firebase/firestore.rules` 내용을 붙여 넣고 게시(또는 `firebase deploy --only firestore:rules`). 안 하면 함께 채우는 병이 전부 거부되고 월 목표가 백업되지 않는다. **규칙 파일이 바뀔 때마다 다시 게시한다.**
- [ ] 규칙 플레이그라운드에서 **남의 uid 경로(`users/다른uid/habits/x`) 읽기가 거부**되는지 확인.
- [ ] Firestore 위치가 **서울(`asia-northeast3`)** 인지 확인 (만든 뒤 바꿀 수 없다).
- [ ] **TTL 정책**: Firestore → TTL → 컬렉션 그룹 `invites`, 필드 `expiresAt` (만료된 초대 문서가 쌓이지 않게).
- [ ] **Authentication → Sign-in method 에서 Google 을 사용 설정**한다 (안 켜면 로그인이 전부 실패하고 `default_web_client_id` 도 안 생긴다).
- [ ] **요금제를 Blaze 로 바꾼다 (구독을 팔기 전에 필수)**: 구독 확인 함수 `verifySubscription` 과 위의 TTL 정책은 무료 요금제(Spark)에서 쓸 수 없다. 함수가 없으면 결제한 사람도 구독 혜택을 받지 못한다. Blaze 도 무료 한도(하루 읽기 5만·쓰기 2만, 함수 월 200만 번)는 같고 넘은 만큼만 낸다.
- [ ] **예산 알림**: Google Cloud 결제 → 예산 및 알림. 알림일 뿐 요금을 막아 주지는 않는다. (Spark 로 두면 한도를 넘은 날은 동기화가 다음 초기화까지 멈춘다. 기기의 기록은 그대로다.)
- [ ] **SHA-1 등록**: 프로젝트 설정 → 내 앱 → Android 앱 → 디지털 지문에
  1. 업로드 키 SHA-1 (1 단계에서 뽑은 것)
  2. **앱 서명 키 SHA-1** — Play Console → 앱 무결성 → 앱 서명 에서 확인 (앱을 한 번 올린 뒤에 보인다)

  둘 다 넣고 `google-services.json` 을 다시 받아 둔다. 앱 서명 키가 빠지면 **스토어에서 받은 앱만 Google 로그인이 실패**한다.

## 3. Google Cloud 콘솔

- [ ] OAuth 동의 화면: 앱 이름 `bitra`, 지원 메일 `bitra.help@gmail.com`, 개인정보처리방침 링크 `https://bitra-e7025.web.app/privacy`.

## 4. 법적 고지 페이지 · 앱 링크 (Firebase Hosting)

```bash
npm install -g firebase-tools   # 한 번만
firebase login                  # 한 번만
grep -rn "__" site/public       # 비어 있어야 한다
firebase deploy --only hosting
```

- [ ] 시행일(지금 2026-12-20)이 **실제 출시일보다 늦으면** `site/public/privacy.html`, `terms.html` 의 날짜를 출시일로 고치고 다시 deploy.
- [ ] 폰 브라우저에서 `/privacy`, `/terms`, `/delete` 가 열린다.
- [ ] `site/public/.well-known/assetlinks.json` 의 `sha256_cert_fingerprints` 에 **앱 서명 키 SHA-256**(Play Console → 앱 무결성) 을 더하고 다시 deploy. (지금 파일에는 지문 하나만 있다.)
- [ ] 확인: `adb shell pm get-app-links com.habittracker.bitra` 에서 `bitra-e7025.web.app: verified`. 스토어에서 받은 빌드로만 확인된다.

## 5. Play Console

- [ ] 앱 만들기, **구독 상품 `bitra_plus`** 와 그 안의 기본 요금제. **월 요금제 하나만 만든다 (월 단독 — 2026-12-15 결정, 연·평생은 만들지 않는다)**. 코드는 Play 가 준 목록을 그대로 보여 주므로 가격은 콘솔에서만 정한다. (가격은 아직 미정)
- [ ] 구독 **결제 유예 기간·계정 보류**를 켠다 (결제 실패로 구독이 끊기는 것을 줄인다). 실시간 구독 변경 알림(RTDN)은 아직 없다.
- [ ] 앱 콘텐츠: 개인정보처리방침 `https://bitra-e7025.web.app/privacy`, 데이터 보안 설문(`docs/release.md` "Play Console 에 입력할 것"), 광고 없음, 앱 액세스(로그인 없이 사용 가능), 콘텐츠 등급, 타겟 연령(만 13세 이상).
- [ ] 스토어 등록정보: 아이콘 512px (`docs/store/icon-512.png`), 그래픽 이미지 1024×500, 휴대전화 스크린샷 2장 이상, 짧은·긴 설명.
- [ ] Actions → `Android CI` → Run workflow 로 돌린 실행의 Artifacts 에서 `app-release.aab` 를 내려 받아 비공개 테스트 트랙에 올린다.

## 6. 운영 약속 (처리방침에 적어 둔 것)

- [ ] 운영자 Google 계정에 **2단계 인증**.
- [ ] 메일(`bitra.help@gmail.com`)로 온 계정 삭제 요청은 **10일 안에** `docs/release.md` 의 순서대로 처리.
- [ ] 올리브 시안 이미지(`olive_plant.webp`)의 **사용 권한** 확인. 못 받으면 직접 그리거나 라이선스 있는 그림으로 바꾼다.

## 7. 실기기에서 확인 (코드로 못 본 것)

- [ ] release APK(R8)를 폰에 설치해 병·저장·로그인·위젯·알림이 모두 도는지.
- [ ] 두 기기(또는 삭제 후 재설치)로 로그인해 기록이 합쳐지고, 로그아웃·계정 삭제 뒤 콘솔에 기록이 남지 않는지.
- [ ] 이번 변경: 구슬이 유리 바닥을 뚫어 보이는지(`BEAD_LIFT` 34), 안내 2장 선반 날아가기, 메인 책장 병(실제 병 그림)과 오늘 담은 병 뚜껑.
- [ ] 밤 화면(20시~06시): 모든 화면과 시트·창의 밝기와 글자, 시트가 떠 있을 때와 화면을 넘길 때 상태 바 아이콘 색, 구슬이 떨어질 때와 보관함 스크롤이 끊기지 않는지.
- [ ] 로그인이 풀렸을 때: 폰에서 로그인한 채 Firebase 콘솔 › Authentication 에서 테스트 계정을 삭제하고 1시간쯤 뒤 앱을 열면, 기록이 비워지고 안내가 뜨는지. 이어서 다른 계정으로 로그인해 이전 기록이 섞이지 않는지.
- [ ] 비행기 모드: 로그인 시트·계정 삭제의 버튼이 잠기고 까닭이 보이는지, 연결하면 바로 풀리는지. 로그아웃 확인 창의 안내, 로그아웃 뒤 비회원으로 만든 병이 다시 로그인하면 남아 있는지(무료 계정이면 기록만 보임, debug 빌드는 `bitra_free` 설정 필요).
- [ ] 16KB 페이지 정렬은 CI 의 출시 빌드(하루 한 번·직접 실행)가 확인한다 (`scripts/check-16kb-alignment.py`).
