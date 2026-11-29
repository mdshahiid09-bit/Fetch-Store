package com.fetchstore.shahid.app.data.remote

import com.fetchstore.shahid.app.BuildConfig
import com.fetchstore.shahid.app.domain.UserAccount
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAuthService @Inject constructor() {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val database: FirebaseDatabase by lazy {
        FirebaseDatabase.getInstance(BuildConfig.FIREBASE_RTDB_URL)
    }

    fun currentUser(): UserAccount? = auth.currentUser?.toAccount()

    fun observeCurrentUser(): Flow<UserAccount?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.toAccount())
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser?.toAccount())
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun signInWithGoogleIdToken(idToken: String): Result<UserAccount> = runCatching {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        val result = auth.signInWithCredential(credential).await()
        val user = result.user ?: throw IllegalStateException("Google Sign-In returned empty user")
        syncUserProfileToRtdb(user)
        user.toAccount()
    }

    suspend fun signInWithEmail(email: String, password: String): Result<UserAccount> = runCatching {
        val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: throw IllegalStateException("Login failed")
        syncUserProfileToRtdb(user)
        user.toAccount()
    }

    suspend fun registerWithEmail(name: String, email: String, password: String): Result<UserAccount> = runCatching {
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: throw IllegalStateException("Registration failed")
        val cleanName = name.trim().ifBlank { email.substringBefore("@") }
        val profileUpdates = UserProfileChangeRequest.Builder()
            .setDisplayName(cleanName)
            .build()
        runCatching { user.updateProfile(profileUpdates).await() }
        syncUserProfileToRtdb(user, overrideName = cleanName)
        user.toAccount().copy(name = cleanName)
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> = runCatching {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    suspend fun updateDisplayName(newName: String): Result<Unit> = runCatching {
        val user = auth.currentUser ?: throw IllegalStateException("Not signed in")
        val clean = newName.trim()
        require(clean.length >= 2) { "Name must be at least 2 characters" }
        val req = UserProfileChangeRequest.Builder().setDisplayName(clean).build()
        user.updateProfile(req).await()
        database.getReference("users").child(user.uid).child("name").setValue(clean).await()
    }

    fun signOut() {
        auth.signOut()
    }

    suspend fun deleteAccount(): Result<Unit> = runCatching {
        val user = auth.currentUser ?: throw IllegalStateException("Not signed in")
        val uid = user.uid
        runCatching { database.getReference("users").child(uid).removeValue().await() }
        user.delete().await()
    }

    private suspend fun syncUserProfileToRtdb(user: FirebaseUser, overrideName: String? = null) {
        runCatching {
            val payload = mapOf(
                "uid" to user.uid,
                "name" to (overrideName ?: user.displayName.orEmpty().ifBlank { user.email?.substringBefore("@") ?: "User" }),
                "email" to user.email.orEmpty(),
                "photoUrl" to (user.photoUrl?.toString().orEmpty()),
                "emailVerified" to user.isEmailVerified,
                "lastSeenAt" to ServerValue.TIMESTAMP
            )
            database.getReference("users").child(user.uid).updateChildren(payload).await()
        }
    }

    private fun FirebaseUser.toAccount(): UserAccount = UserAccount(
        uid = uid,
        name = displayName?.takeIf { it.isNotBlank() } ?: email?.substringBefore("@") ?: "Fetch User",
        email = email.orEmpty(),
        photoUrl = photoUrl?.toString().orEmpty(),
        isEmailVerified = isEmailVerified,
        joinedAt = metadata?.creationTimestamp ?: 0L
    )
}
