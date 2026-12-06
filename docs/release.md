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
- [ ] 웹 삭제 요청 페이지 주소를 정하고 Play Console 데이터 보안 양식과 앱(삭제 화면)에 넣었다
- [ ] `AppLinks`(core:model)의 개인정보처리방침·이용약관·웹 삭제 요청 주소와 문의 메일이 실제로 열린다 (지금은 시안의 bitra.app 값이고 준비되지 않았다)
- [ ] 설정 > 오픈소스 라이선스 목록(`LicensesScreen.kt`)이 실제 의존성과 맞다
