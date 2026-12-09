import { initializeApp } from "firebase-admin/app";
import { onCall, HttpsError } from "firebase-functions/v2/https";
import { google } from "googleapis";

initializeApp();

const PACKAGE_NAME = "com.habittracker.bitra";
const PRODUCT_ID = "bitra_plus";

// 이용권이 있는 구독 상태. CANCELED 는 해지했지만 만료일까지는 쓸 수 있다. IN_GRACE_PERIOD 는 결제 실패 유예 기간.
const ENTITLED_STATES = new Set([
  "SUBSCRIPTION_STATE_ACTIVE",
  "SUBSCRIPTION_STATE_CANCELED",
  "SUBSCRIPTION_STATE_IN_GRACE_PERIOD",
]);

/**
 * 앱이 보낸 구매 토큰을 Google Play Developer API 로 조회해, 이 계정의 구독 상태를 서버 시각으로 돌려준다.
 *
 * - 응답의 serverNowMillis 가 "지금" 의 기준이다. 앱은 기기 시계를 쓰지 않는다.
 * - 구매 때 앱이 setObfuscatedAccountId(uid) 로 남긴 값이 호출한 사용자의 uid 와 같아야 한다.
 *   그렇지 않으면 다른 사람의 구매 토큰을 빌려 쓰는 것이므로 PERMISSION_DENIED 로 거절한다.
 * - 이용권이 없으면(만료·보류 등) expiresAtMillis 를 서버 지금 시각 이하로 내려 앱이 "만료" 로 보게 한다.
 */
export const verifySubscription = onCall({ region: "asia-northeast3" }, async (request) => {
  const uid = request.auth?.uid;
  if (!uid) {
    throw new HttpsError("unauthenticated", "Sign in first.");
  }
  const purchaseToken = request.data?.purchaseToken;
  const productId = request.data?.productId;
  if (typeof purchaseToken !== "string" || productId !== PRODUCT_ID) {
    throw new HttpsError("invalid-argument", "Bad purchase token or product.");
  }

  const auth = new google.auth.GoogleAuth({
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const publisher = google.androidpublisher({ version: "v3", auth });
  const serverNow = Date.now();

  let purchase;
  try {
    const response = await publisher.purchases.subscriptionsv2.get({
      packageName: PACKAGE_NAME,
      token: purchaseToken,
    });
    purchase = response.data;
  } catch (e) {
    throw new HttpsError("unavailable", "Could not reach Google Play.");
  }

  if (purchase.externalAccountIdentifiers?.obfuscatedExternalAccountId !== uid) {
    throw new HttpsError("permission-denied", "This purchase belongs to another account.");
  }
  const item = purchase.lineItems?.find((line) => line.productId === PRODUCT_ID);
  const expiry = item?.expiryTime ? Date.parse(item.expiryTime) : NaN;
  if (!item || Number.isNaN(expiry)) {
    throw new HttpsError("permission-denied", "No such subscription.");
  }

  const entitled = ENTITLED_STATES.has(purchase.subscriptionState ?? "");
  return {
    entitled,
    expiresAtMillis: entitled ? expiry : Math.min(expiry, serverNow),
    autoRenewing: purchase.subscriptionState === "SUBSCRIPTION_STATE_ACTIVE" &&
      item.autoRenewingPlan?.autoRenewEnabled === true,
    serverNowMillis: serverNow,
  };
});
