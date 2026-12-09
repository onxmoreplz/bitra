# 출시 빌드 (release)

## 지금 상태 (2026-12-03)
- release 빌드는 R8(코드 축소·난독화, 안 쓰는 리소스 제거)을 켠다. 규칙은 `app/proguard-rules.pro`.
- CI 가 매 푸시마다 `assembleRelease bundleRelease` 를 돌려 R8 빌드가 깨지지 않는지 확인하고,
  release APK 와 `mapping.txt` 를 Artifacts 로 올린다. versionCode 는 CI 실행 번호.
- 출시 키가 없으면 release 빌드를 **debug 키로 서명**한다. 폰에서 R8 빌드를 시험하는 용도이며 스토어에 올릴 수 없다.

## 출시 키 만들기 (사람이 한 번)
```bash
keytool -genkeypair -v -keystore bitra-release.jks -alias bitra -keyalg RSA -keysize 4096 -validity 10000
```
- `bitra-release.jks` 와 비밀번호는 저장소 밖(비밀번호 관리자 등)에 보관한다. 잃어버리면 같은 앱으로 업데이트할 수 없다.
  (Play 앱 서명을 쓰면 이 키는 "업로드 키"가 되고, 잃어버려도 Play 에 재설정을 요청할 수 있다.)
- `.gitignore` 가 `*.jks`, `*.keystore` 를 막는다.

## 키로 서명된 빌드 만들기
환경 변수 네 개가 있으면 release 서명 설정이 생긴다.
```bash
export BITRA_KEYSTORE_FILE=/abs/path/bitra-release.jks
export BITRA_KEYSTORE_PASSWORD=...
export BITRA_KEY_ALIAS=bitra
export BITRA_KEY_PASSWORD=...
./gradlew bundleRelease   # app/build/outputs/bundle/release/app-release.aab
```
CI 에서 서명하려면 저장소 Secrets 에 키 파일(base64)과 비밀번호를 넣고 워크플로에서 풀어 쓰면 된다 (아직 안 함).

## R8 을 켠 뒤 확인할 것
- release APK 를 폰에 설치해 3D 병(Filament), 온보딩 Lottie, 저장(Room)이 모두 동작하는지 본다.
  Filament 는 네이티브 코드가 클래스 이름으로 찾기 때문에 규칙이 빠지면 실행 중에 크래시가 난다.
- 크래시 스택은 `mapping.txt` 로 되돌려 읽는다 (CI Artifacts 에 함께 올라간다).

## 출시 전 반드시 확인 (계정)

- [x] Firebase Auth · Credential Manager 구현으로 교체했다 (2026-12-06, `FirebaseAccountRepository`)
- [x] 계정 삭제가 서버(Firestore 기록 + Auth 계정)를 먼저 지우고, 성공했을 때만 기기 기록을 지운다
- [ ] **Play Console → 앱 무결성 → 앱 서명 키의 SHA-1** 을 Firebase 프로젝트 설정(Android 앱 → 디지털 지문)에 더했다.
      Play 는 앱을 자기 키로 다시 서명하므로, 이게 없으면 스토어에서 받은 앱만 Google 로그인이 실패한다 (debug SHA-1 만으로는 부족). 업로드 키 SHA-1 도 함께 넣는다
- [ ] `firebase/firestore.rules` 를 콘솔에 게시했고, 규칙 플레이그라운드에서 남의 uid 경로 읽기가 거부되는 것을 확인했다
- [ ] Firestore 위치가 `asia-northeast3`(서울)이다 (바꿀 수 없다)
- [ ] Google Cloud 콘솔의 OAuth 동의 화면 앱 이름·지원 메일이 맞다 (로그인 창에 보인다)
- [ ] 두 기기(또는 삭제 후 재설치)로 로그인해 기록이 합쳐지고, 로그아웃·계정 삭제 후 콘솔에 기록이 남지 않는지 확인했다
- [x] 웹 삭제 요청 페이지 주소를 정했다: `https://bitra-e7025.web.app/delete` (앱 삭제 화면에 들어감)
- [x] `site/public/*.html` 의 운영자·문의 메일·시행일을 채웠다 (2026-12-06: 함도영, 시행일 2026-12-20)
- [x] 앱 전용 문의 메일 `bitra.help@gmail.com` (2026-12-06). 바꿀 때는 `site/public/*.html` 과 `AppLinks.CONTACT_EMAIL` 을 함께 바꾸고 페이지를 다시 올린다
- [ ] 시행일(2026-12-20)이 실제 출시보다 늦어지면 페이지의 시행일을 출시일로 맞춘다
- [ ] 아래 "법적 고지 페이지 올리기" 로 페이지를 올렸고, 개인정보처리방침·이용약관·삭제 페이지가 폰 브라우저에서 열린다
- [ ] 처리방침에 적은 대로 운영자 Google 계정에 2단계 인증을 켰다
- [ ] 설정 > 오픈소스 라이선스 목록(`LicensesScreen.kt`)이 실제 의존성과 맞다

## 법적 고지 페이지 올리기 (Firebase Hosting, 무료)

원본은 `site/public/` (개인정보 처리방침 `privacy.html`, 이용약관 `terms.html`, 계정 삭제 요청 `delete.html`).
`firebase.json` 의 `cleanUrls` 로 `/privacy`, `/terms`, `/delete` 주소가 된다.

```bash
npm install -g firebase-tools   # 한 번만
firebase login                  # 한 번만, 브라우저로 Google 계정 로그인
cd ~/HabitTracker
grep -rn "__" site/public       # 비어 있어야 한다 (자리표시자가 남아 있으면 올리지 않는다)
firebase deploy --only hosting  # https://bitra-e7025.web.app 에 올라간다
```

- 처리방침·약관 문구는 개인정보보호위원회 「개인정보 처리방침 작성지침」의 필수 기재 항목을 따라 작성한 초안이다.
  법률 검토를 받은 문서가 아니다. 앱의 실제 동작(수집 항목, 보관 기간, 삭제 순서)이 바뀌면 같은 커밋에서 이 페이지도 고친다.
- 처리방침을 바꾸면 시행 7일 전(중요한 변경은 30일 전)에 알린다고 적어 두었다. 바꿀 때 날짜와 변경 이력을 더한다.

## 함께 채우는 병 초대 링크 (앱 링크, 2026-12-07)

초대 링크 `https://bitra-e7025.web.app/j/{코드}` 를 누르면 앱이 바로 열리려면, Android 가 "이 주소의 주인이 이 앱"임을 확인해야 한다.
확인 파일은 `site/public/.well-known/assetlinks.json` 이다. 지금은 지문 한 개(debug 키로 추정, 2026-12-09 확인)만 들어 있고 **Play 앱 서명 키 지문이 없다**. 스토어에서 받은 앱은 확인에 실패해 링크가 브라우저의 초대 페이지로 열린다 (페이지의 "Open in bitra" 로는 앱이 열린다).

1. debug 키 지문: `./gradlew :app:signingReport` 의 `Variant: debug` → `SHA-256`
2. 스토어 배포 지문: Play Console → 앱 무결성 → 앱 서명 → "앱 서명 키 인증서"의 SHA-256 (업로드 키가 아니다. 스토어에서 받은 앱은 이 키로 서명된다)
3. Play 지문을 `sha256_cert_fingerprints` 배열에 추가하고 (debug 지문은 남긴다) `firebase deploy --only hosting`
4. 확인: `adb shell pm get-app-links com.habittracker.bitra` 에서 `bitra-e7025.web.app: verified`

- 지문 형식은 `AB:CD:…` (대문자, 콜론). 잘못 넣으면 오류 없이 확인만 실패한다.
- 설치 후 이어지기: 초대 페이지의 스토어 링크에 `referrer=invite={코드}` 가 실린다. 스토어에서 설치해야만 확인할 수 있다 (비공개 테스트 트랙에서 시험).

## 메일로 온 계정 삭제 요청 처리 (사람이 직접)

`delete.html` 은 앱을 쓸 수 없는 사람에게 메일 요청을 안내한다. 받으면 10일 안에:

1. 요청 메일의 발신 주소가 Firebase 콘솔 → Authentication → 사용자 목록의 이메일과 같은지 확인한다. 다르면 본인 확인을 추가로 요청한다.
2. 그 사용자의 UID 를 복사한다.
3. Firestore Database → `users/{UID}` 문서의 `habits`, `beads` 하위 컬렉션을 삭제한다 (콘솔의 "컬렉션 삭제").
4. Authentication → 그 사용자 → "계정 삭제".
5. 삭제했다고 회신한다. 요청 메일은 처리 후 1년 보관 뒤 지운다 (처리방침 2항).

순서가 중요하다: 계정을 먼저 지우면 UID 를 찾기 어려워 Firestore 기록이 남는다.

## Play Console 에 입력할 것

- **앱 콘텐츠 → 개인정보처리방침**: `https://bitra-e7025.web.app/privacy`
- **앱 콘텐츠 → 데이터 보안** (앱 동작 기준 초안. 제출 전 앱과 다시 맞춰 본다)
  - 데이터 수집·공유: 수집함 / 제3자 공유 안 함 / 전송 중 암호화됨 / 사용자가 삭제 요청 가능 (웹 주소 `…/delete`)
  - 개인 정보 › 이메일 주소, 이름, 사용자 ID: 수집, 목적 "앱 기능", "계정 관리". 필수가 아님(로그인은 선택)
  - 앱 활동 › 기타 사용자 생성 콘텐츠(습관 이름·다짐·구슬 기록·구슬 메모): 수집, 목적 "앱 기능". 선택
  - 기기 또는 기타 ID: Firebase 가 보안 목적으로 처리하는 정보가 있는지 Firebase 의 데이터 보안 안내를 확인해 맞춘다
  - 광고 ID·위치·연락처·사진·분석: 수집 안 함
- **앱 액세스**: 로그인 없이 모든 기능을 볼 수 있음 (두 번째 습관만 로그인 필요) — 심사용 계정 불필요
- **광고**: 없음 / **타겟 연령층**: 만 13세 이상(처리방침은 만 14세 이상 대상) — 아동 대상 아님
- **콘텐츠 등급** 설문, **스토어 등록정보**(아이콘 512px, 그래픽 이미지 1024×500, 휴대전화 스크린샷 2장 이상, 짧은·긴 설명)
- **새 개인 개발자 계정이면**: 프로덕션 신청 전에 비공개 테스트를 테스터 12명 이상, 14일 연속으로 진행해야 한다

