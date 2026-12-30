# 구독 서버 확인 (2026-12-10)

## 어떻게 구독자를 가려내는가

1. 로그인한 사용자가 구독을 사면 Play Billing 이 구매 토큰을 준다. 구매 창을 띄울 때 `setObfuscatedAccountId(uid)` 로 **이 구매가 누구 것인지** 남긴다.
2. 앱은 앱을 켤 때·로그인할 때·설정을 열 때·구매 직후 Play 구매 내역에서 `bitra_plus` 구독의 구매 토큰을 꺼내 Cloud Function `verifySubscription`(서울 리전)에 보낸다.
3. 함수는 Google Play Developer API(`purchases.subscriptionsv2.get`)로 구독을 조회해 다음을 돌려준다.
   - `expiresAtMillis`: 만료 시각 (Google 이 정한 값)
   - `serverNowMillis`: **서버의 지금 시각** — 앱이 시각을 따질 때의 기준
   - `autoRenewing`: 자동 갱신 여부
   - 이용권이 없는 상태(만료·결제 보류·일시정지)면 `expiresAtMillis` 를 서버 지금 시각 이하로 내려 보낸다.
   - 구매에 남긴 uid 가 호출한 사용자의 uid 와 다르면(남의 토큰) `PERMISSION_DENIED` 로 거절한다.
4. 앱은 응답을 기기에 둔다(`SubscriptionCache`, 계정 uid 와 함께). `Active` 는 **서버 시각 추정값 < 서버가 준 만료 시각**일 때만이다.
5. 권한(`UNLIMITED_HABITS`)은 "로그인 + `SubscriptionStatus.Active`" 일 때만 준다 (`PlayEntitlementRepository`).

## 기기 시간을 바꿔도 안 속는 이유

앱은 기기의 날짜·시각(`System.currentTimeMillis`)을 읽지 않는다. 서버가 준 "지금"(`serverNow`)을 받은 순간을 기준점으로 삼고, 그 뒤 지난 시간은 **부팅 후 경과 시간**(`SystemClock.elapsedRealtime`, 사용자가 날짜를 바꿔도 변하지 않는 단조 시계)으로 더한다 (`ServerClock`).

한계:
- **재부팅하면** 단조 시계가 0 으로 돌아가 지난 시간을 알 수 없다. 서버에 다시 닿기 전까지는 시각을 마지막 기준점에 멈춰 둔다. 오프라인으로 계속 재부팅하면 만료를 미룰 수 있지만, 온라인이 되어 확인하는 순간 바로잡힌다.
- 오프라인에서 처음 설치한 기기는 확인이 끝나기 전까지 `Unverified` 이고 권한을 주지 않는다.
- 루팅·후킹으로 앱 코드를 바꾸는 공격은 막지 못한다. 서버가 권한을 내려 주는 구조(Firestore 에 권한 문서를 쓰고 서버 규칙으로 제한)는 매출이 커지면 검토한다.
- 구독 해지·환불은 앱이 다음에 서버에 확인할 때 반영된다 (실시간 알림 RTDN 은 아직 붙이지 않았다).

## 출시 전에 사람이 해야 하는 일 (서버)

- [ ] Firebase 프로젝트를 **Blaze(종량제)** 로 올린다 (Cloud Functions 배포에 필요).
- [ ] Play Console → 설정 → **API 액세스**에서 Google Cloud 프로젝트를 연결하고, Functions 가 쓰는 서비스 계정(2세대 함수라 `<프로젝트 번호>-compute@developer.gserviceaccount.com`. 배포 뒤 Google Cloud › Cloud Run › `verifysubscription` 의 보안 탭에서 확인한다. 콘솔에 "API 액세스" 메뉴가 없으면 "사용자 및 권한"에서 이 주소를 초대한다)에 "재무 데이터 보기" + "주문 및 구독 관리" 권한을 준다.
- [ ] Google Cloud 콘솔에서 **Google Play Android Developer API** 를 사용 설정한다.
- [ ] `firebase deploy --only functions` (루트에서). 리전은 `asia-northeast3`.
- [ ] Play Console 에서 구독 상품 `bitra_plus` 를 만들고 테스트 트랙 + 라이선스 테스터로 구매→설정 화면 상태→해지 순서를 확인한다.
