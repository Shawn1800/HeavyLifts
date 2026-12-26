package com.ghostbug.heavyliftsapp.presentation.screens.root

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ghostbug.heavyliftsapp.domain.repository.AuthRepository
import com.ghostbug.heavyliftsapp.domain.repository.UserProfileRepository
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.status.SessionSource
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RootViewModel(
    sessionStatus: StateFlow<SessionStatus>,
    private val userProfileRepository: UserProfileRepository,
    private val signOut: suspend () -> Unit,
) : ViewModel() {

    private val _gate = MutableStateFlow<AuthGate>(AuthGate.Loading)
    val gate: StateFlow<AuthGate> = _gate.asStateFlow()
    private val profileRetry = MutableStateFlow(0)
    private var hasAuthenticatedSession = false
    // The process can outlive a dismissed task. Its session may still have a SignIn source.
    private var restoredSession = sessionStatus.value is SessionStatus.Authenticated
    private var checkedUserId: String? = null

    init {
        viewModelScope.launch {
            combine(sessionStatus, profileRetry) { status, _ -> status }.collectLatest { status ->
                // Wait for credential provider cleanup as well as the SDK's sign-out event.
                if (_gate.value == AuthGate.SigningOut) return@collectLatest
                when (status) {
                    SessionStatus.Initializing -> Unit
                    is SessionStatus.RefreshFailure -> {
                        if (_gate.value == AuthGate.Loading) {
                            _gate.value = AuthGate.RestoringSession
                        }
                    }
                    is SessionStatus.NotAuthenticated -> {
                        // SDK 3.4.1 can report a false sign-out while resuming an expired session.
                        if (status.isSignOut || !hasAuthenticatedSession) {
                            showSignIn()
                        }
                    }
                    is SessionStatus.Authenticated -> {
                        // A token refresh during setup must not turn a fresh sign-in into a restore.
                        if (!hasAuthenticatedSession) {
                            restoredSession = restoredSession || status.source == SessionSource.Storage ||
                                status.source is SessionSource.Refresh
                        }
                        hasAuthenticatedSession = true
                        val userId = status.session.user?.id
                        val profileResolved = _gate.value == AuthGate.Ready || _gate.value == AuthGate.NeedsOnboarding
                        if (checkedUserId != userId || !profileResolved) {
                            checkProfile(userId)
                        }
                    }
                }
            }
        }
    }

    fun retryProfile() {
        profileRetry.update { it + 1 }
    }

    fun switchAccount() {
        when (_gate.value) {
            AuthGate.NeedsOnboarding, AuthGate.ProfileUnavailable,
            AuthGate.RestoringSession, AuthGate.SignOutFailed -> signOutToSignIn()
            else -> Unit
        }
    }

    private fun signOutToSignIn() {
        _gate.value = AuthGate.SigningOut
        viewModelScope.launch {
            try {
                signOut()
                showSignIn()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _gate.value = AuthGate.SignOutFailed
            }
        }
    }

    private fun showSignIn() {
        hasAuthenticatedSession = false
        restoredSession = false
        checkedUserId = null
        _gate.value = AuthGate.SignedOut
    }

    fun onProfileCompleted() {
        if (_gate.value == AuthGate.NeedsOnboarding) {
            _gate.value = AuthGate.Ready
        }
    }

    private suspend fun checkProfile(userId: String?) {
        _gate.value = AuthGate.Loading
        try {
            val complete = userProfileRepository.isProfileComplete()
            currentCoroutineContext().ensureActive()
            checkedUserId = userId
            when {
                complete -> _gate.value = AuthGate.Ready
                restoredSession -> signOutToSignIn()
                else -> _gate.value = AuthGate.NeedsOnboarding
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            currentCoroutineContext().ensureActive()
            _gate.value = AuthGate.ProfileUnavailable
        }
    }
}

class RootViewModelFactory(
    private val auth: Auth,
    private val userProfileRepository: UserProfileRepository,
    private val authRepository: AuthRepository,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (!modelClass.isAssignableFrom(RootViewModel::class.java)) {
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }

        @Suppress("UNCHECKED_CAST")
        return RootViewModel(auth.sessionStatus, userProfileRepository, authRepository::switchAccount) as T
    }
}
