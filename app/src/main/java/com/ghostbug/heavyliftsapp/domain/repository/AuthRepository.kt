package com.ghostbug.heavyliftsapp.domain.repository

import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val gitHubSignInFailures: Flow<Unit>

    suspend fun signInWithGoogle(idToken: String, nonce: String?): Boolean

    suspend fun signInWithGitHub()

    fun completeGitHubSignIn(code: String?)

    suspend fun signOut()

    suspend fun switchAccount()

    suspend fun deleteAccount()

    fun getCurrentUserId(): String?

    fun getCurrentUserEmail(): String?
}
