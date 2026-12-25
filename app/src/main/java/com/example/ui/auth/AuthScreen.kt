package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.firebase.Firebase
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException

fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

suspend fun signInWithGoogle(
    context: Context,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    onLoading: (Boolean) -> Unit
) {
    onLoading(true)
    val activity = context.findActivity()
    if (activity == null) {
        onLoading(false)
        onError("Activity context not found")
        return
    }

    try {
        val webClientId = context.getString(R.string.default_web_client_id)
        val googleIdOption = GetSignInWithGoogleOption.Builder(webClientId)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        val credentialManager = CredentialManager.create(context)
        val result = credentialManager.getCredential(activity, request)
        val credential = result.credential

        val googleIdTokenCredential = com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.createFrom(credential.data)
        val googleCredential: AuthCredential = GoogleAuthProvider.getCredential(
            googleIdTokenCredential.idToken,
            null
        )

        Firebase.auth.signInWithCredential(googleCredential).addOnCompleteListener { task ->
            onLoading(false)
            if (task.isSuccessful) {
                onSuccess()
            } else {
                onError(task.exception?.localizedMessage ?: "Authentication failed")
            }
        }
    } catch (e: GetCredentialCancellationException) {
        onLoading(false)
        Log.w("Auth", "Sign in cancelled by user", e)
    } catch (e: CancellationException) {
        onLoading(false)
        throw e
    } catch (e: GetCredentialException) {
        onLoading(false)
        Log.e("Auth", "Credential error", e)
        onError(e.localizedMessage ?: "Credential error")
    } catch (e: Exception) {
        onLoading(false)
        Log.e("Auth", "Unknown sign in error", e)
        onError(e.localizedMessage ?: "Unknown error")
    }
}
