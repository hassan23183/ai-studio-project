package com.example.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.UUID

data class UserProfile(
    val uid: String,
    val displayName: String?,
    val email: String?,
    val photoUrl: String?
)

fun FirebaseUser.toUserProfile(): UserProfile {
    return UserProfile(
        uid = uid,
        displayName = displayName ?: email?.substringBefore('@') ?: "AI Creator",
        email = email,
        photoUrl = photoUrl?.toString()
    )
}

class AuthManager(private val context: Context) {
    private val auth: FirebaseAuth? by lazy {
        try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                val options = FirebaseOptions.Builder()
                    .setApplicationId("1:816364500469:android:f7d13b16574ebe92845cbc")
                    .setProjectId("prompterra-ai")
                    .setApiKey("AIzaSyCYKAa0Bf0W06tz39IhxWoK6u_wW3DZQ64")
                    .build()
                FirebaseApp.initializeApp(context, options)
            }
            FirebaseAuth.getInstance()
        } catch (e: Exception) {
            null
        }
    }
    private val credentialManager by lazy { CredentialManager.create(context) }

    companion object {
        const val WEB_CLIENT_ID = "816364500469-6nlhdd5lm8dveeo8a4usq54s8a00fncj.apps.googleusercontent.com"
    }

    val currentUser: UserProfile?
        get() = auth?.currentUser?.toUserProfile()

    val authStateFlow: Flow<UserProfile?> = callbackFlow {
        val authInstance = auth
        if (authInstance == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.toUserProfile())
        }
        authInstance.addAuthStateListener(listener)
        awaitClose { authInstance.removeAuthStateListener(listener) }
    }

    suspend fun signInWithGoogle(): Result<UserProfile> {
        val authInstance = auth ?: return Result.failure(Exception("Firebase not initialized"))
        return try {
            val rawNonce = UUID.randomUUID().toString()
            val bytes = rawNonce.toByteArray()
            val md = MessageDigest.getInstance("SHA-256")
            val digest = md.digest(bytes)
            val hashedNonce = digest.fold("") { str, it -> str + "%02x".format(it) }

            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(WEB_CLIENT_ID)
                .setAutoSelectEnabled(false)
                .setNonce(hashedNonce)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val result = credentialManager.getCredential(context, request)
            val credential = result.credential

            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val idToken = googleIdTokenCredential.idToken

            val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
            val authResult = authInstance.signInWithCredential(firebaseCredential).await()
            val user = authResult.user ?: throw Exception("User is null after sign in")
            Result.success(user.toUserProfile())
        } catch (e: GetCredentialCancellationException) {
            Result.failure(Exception("Sign in was cancelled"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun signOut() {
        auth?.signOut()
    }
}
