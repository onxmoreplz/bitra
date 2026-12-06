package com.habittracker.bitra.core.data.repository

import android.content.Context
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import javax.inject.Inject

/**
 * Firebase 가 Google 로그인 토큰을 확인할 때 쓰는 "웹 클라이언트 ID".
 * google-services 플러그인이 app 모듈에 만드는 문자열(R.string.default_web_client_id)이라 app 모듈이 넣어 준다.
 */
// Dagger 는 value class 를 주입 타입으로 다루지 못해 일반 클래스로 둔다
data class GoogleWebClientId(val value: String)

/**
 * Credential Manager 의 "Google로 로그인" 창. 사용자가 버튼을 눌렀을 때만 띄우므로,
 * 이전에 쓴 계정만 보여주는 자동 로그인 옵션 대신 계정 선택이 늘 나오는 [GetSignInWithGoogleOption] 을 쓴다.
 */
internal class CredentialManagerGoogleRequester @Inject constructor(
    private val webClientId: GoogleWebClientId,
) : GoogleCredentialRequester {

    override suspend fun request(activity: Context): GoogleCredential? {
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(webClientId.value).build())
            .build()
        val response = try {
            CredentialManager.create(activity).getCredential(activity, request)
        } catch (ignored: GetCredentialCancellationException) {
            // 사용자가 창을 닫았다. 실패가 아니다
            null
        }
        return response?.credential?.let(::toGoogleCredential)
    }

    private fun toGoogleCredential(credential: Credential): GoogleCredential {
        check(
            credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL,
        ) { "unexpected credential: ${credential.type}" }
        val google = GoogleIdTokenCredential.createFrom(credential.data)
        return GoogleCredential(idToken = google.idToken, displayName = google.displayName, email = google.id)
    }
}
