package com.hemocloud.app.ui.auth

import android.content.Context
import android.content.Intent
import android.content.IntentSender
import com.google.android.gms.auth.api.identity.BeginSignInRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Status
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.hemocloud.app.R
import kotlinx.coroutines.tasks.await

internal class GoogleAuthHelper(private val context: Context) {

    private val oneTapClient = Identity.getSignInClient(context)

    private val signInRequest = BeginSignInRequest.builder()
        .setGoogleIdTokenRequestOptions(
            BeginSignInRequest.GoogleIdTokenRequestOptions.builder()
                .setSupported(true)
                .setServerClientId(context.getString(R.string.default_web_client_id))
                .setFilterByAuthorizedAccounts(false)
                .build()
        )
        .build()

    suspend fun oneTapSignInIntentSender(): IntentSender {
        val result = oneTapClient.beginSignIn(signInRequest).await()
        return result.pendingIntent.intentSender
    }

    fun getSignInCredentialFromIntent(data: Intent?): String {
        val credential = oneTapClient.getSignInCredentialFromIntent(data)
        return credential.googleIdToken ?: throw ApiException(Status.RESULT_INTERNAL_ERROR)
    }

    suspend fun signInWithGoogle(idToken: String): AuthResult =
        FirebaseAuth.getInstance()
            .signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
            .await()
}
