package com.ghostbug.heavyliftsapp.presentation.screens.signin

sealed class SignInEvent {
    data object OnGitHubSignInClick : SignInEvent()

    data class OnGoogleSignInResult(val idToken: String, val rawNonce: String) : SignInEvent()
}
