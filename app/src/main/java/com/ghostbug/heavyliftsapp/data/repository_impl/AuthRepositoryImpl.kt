package com.ghostbug.heavyliftsapp.data.repository_impl

import android.util.Log
import com.ghostbug.heavyliftsapp.domain.repository.AuthRepository
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.providers.Github
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.postgrest.Postgrest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class AuthRepositoryImpl(
    private val auth: Auth,
    val postgrest: Postgrest
) : AuthRepository {
    private val gitHubSignInScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val gitHubSignInMutex = Mutex()
    private val gitHubSignInFailureChannel = Channel<Unit>(Channel.CONFLATED)
    override val gitHubSignInFailures = gitHubSignInFailureChannel.receiveAsFlow()

    override suspend fun signInWithGoogle(idToken: String, nonce: String?): Boolean {
        return try {
            auth.signInWith(IDToken) {
                this.idToken = idToken
                this.nonce = nonce
                this.provider = Google
            }
            true
        } catch (e: Exception) {
            Log.e("AUTH", "Google Sign-in Error", e)
            false
        }
    }

    override suspend fun signInWithGitHub() {
        gitHubSignInMutex.withLock {
            auth.signInWith(Github)
        }
    }

    override fun completeGitHubSignIn(code: String?) {
        gitHubSignInScope.launch {
            gitHubSignInMutex.withLock {
                auth.awaitInitialization()
                if (auth.currentSessionOrNull() != null) return@withLock

                if (code == null) {
                    gitHubSignInFailureChannel.trySend(Unit)
                    return@withLock
                }

                try {
                    if (auth.codeVerifierCache.loadCodeVerifier().isNullOrBlank()) {
                        Log.w("AUTH", "GitHub callback arrived without a saved PKCE verifier")
                        gitHubSignInFailureChannel.trySend(Unit)
                        return@withLock
                    }
                    auth.exchangeCodeForSession(code)
                    Log.d("AUTH", "GitHub sign-in session established")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("AUTH", "GitHub sign-in exchange failed: ${e.javaClass.simpleName}")
                    gitHubSignInFailureChannel.trySend(Unit)
                }
            }
        }
    }

    override suspend fun signOut() {
        auth.signOut()
    }

    override suspend fun deleteAccount() {
        postgrest.rpc("delete_my_account")
        auth.signOut()
    }

    override fun getCurrentUserId(): String? {
        return auth.currentUserOrNull()?.id
    }

    override fun getCurrentUserEmail(): String? {
        return auth.currentUserOrNull()?.email
    }
}
