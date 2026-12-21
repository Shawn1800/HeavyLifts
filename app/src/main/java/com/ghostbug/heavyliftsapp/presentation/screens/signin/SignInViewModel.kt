package com.ghostbug.heavyliftsapp.presentation.screens.signin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ghostbug.heavyliftsapp.domain.repository.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SignInViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SignInState())
    val state: StateFlow<SignInState> = _state.asStateFlow()

    private val signInErrors = Channel<String>(Channel.BUFFERED)
    val errors = signInErrors.receiveAsFlow()

    init {
        viewModelScope.launch {
            authRepository.gitHubSignInFailures.collect {
                signInErrors.send("GitHub sign-in couldn't be completed. Try again.")
            }
        }
    }

    fun onEvent(event: SignInEvent) {
        when (event) {
            is SignInEvent.OnGoogleSignInResult -> signInWithGoogle(event.idToken, event.rawNonce)
            SignInEvent.OnGitHubSignInClick -> signInWithGitHub()
        }
    }

    private fun signInWithGoogle(idToken: String, rawNonce: String) {
        if (_state.value.isLoading || _state.value.isLaunchingGitHub) return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            try {
                if (!authRepository.signInWithGoogle(idToken, rawNonce)) {
                    signInErrors.send("Google Sign-In Failed")
                }
            } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun signInWithGitHub() {
        if (_state.value.isLoading || _state.value.isLaunchingGitHub) return
        viewModelScope.launch {
            _state.update { it.copy(isLaunchingGitHub = true) }
            try {
                authRepository.signInWithGitHub()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                signInErrors.send("Couldn't open GitHub sign-in. Try again.")
            } finally {
                _state.update { it.copy(isLaunchingGitHub = false) }
            }
        }
    }
}

data class SignInState(
    val isLoading: Boolean = false,
    val isLaunchingGitHub: Boolean = false
)
