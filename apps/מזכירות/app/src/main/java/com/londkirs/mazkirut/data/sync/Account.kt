package com.londkirs.mazkirut.data.sync

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** "כניסה עם Google": the Google account on the phone, one tap, into Firebase. */
object Account {
    private const val TAG = "Account"

    data class User(val uid: String, val name: String, val email: String)

    /**
     * The web client id that google-services.json brings once Google sign-in is turned on in Firebase.
     * Looked up by name, so the app still builds (and says what is missing) before that.
     */
    fun webClientId(context: Context): String? {
        val id = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (id == 0) null else context.getString(id).takeIf { it.isNotBlank() }
    }

    fun configured(context: Context) = webClientId(context) != null

    fun current(): User? = FirebaseAuth.getInstance().currentUser?.let { User(it.uid, it.displayName.orEmpty(), it.email.orEmpty()) }

    fun observe(context: Context): Flow<User?> = callbackFlow {
        if (!configured(context)) { trySend(null); awaitClose { }; return@callbackFlow }
        val listener = FirebaseAuth.AuthStateListener { trySend(current()) }
        FirebaseAuth.getInstance().addAuthStateListener(listener)
        awaitClose { FirebaseAuth.getInstance().removeAuthStateListener(listener) }
    }

    sealed interface Result {
        data object Ok : Result
        data object Cancelled : Result
        data class Failed(val message: String) : Result
    }

    /** Must be called with an Activity (the account picker is shown over it). */
    suspend fun signIn(activity: Activity): Result {
        val clientId = webClientId(activity) ?: return Result.Failed("הכניסה עם Google עוד לא הוגדרה ב-Firebase.")
        return try {
            val option = GetGoogleIdOption.Builder()
                .setServerClientId(clientId)
                .setFilterByAuthorizedAccounts(false)
                .setAutoSelectEnabled(true)
                .build()
            val response = CredentialManager.create(activity)
                .getCredential(activity, GetCredentialRequest.Builder().addCredentialOption(option).build())
            val credential = response.credential
            if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                return Result.Failed("התקבל סוג כניסה לא צפוי.")
            }
            val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
            FirebaseAuth.getInstance().signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
            Result.Ok
        } catch (e: GetCredentialCancellationException) {
            Result.Cancelled
        } catch (e: NoCredentialException) {
            Result.Failed("לא נמצא חשבון Google בטלפון. אפשר להוסיף חשבון בהגדרות הטלפון.")
        } catch (e: Exception) {
            Log.e(TAG, "Sign-in failed", e)
            Result.Failed(e.message ?: e.javaClass.simpleName)
        }
    }

    suspend fun signOut(context: Context) {
        FirebaseAuth.getInstance().signOut()
        runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
    }
}
