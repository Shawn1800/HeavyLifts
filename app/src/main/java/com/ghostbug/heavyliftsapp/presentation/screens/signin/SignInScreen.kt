package com.ghostbug.heavyliftsapp.presentation.screens.signin

import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ghostbug.heavyLifts.R
import com.ghostbug.heavyliftsapp.presentation.ui.components.ExpressiveLoadingIndicator
import com.ghostbug.heavyliftsapp.presentation.ui.theme.HeavyLiftsColors
import com.ghostbug.heavyliftsapp.presentation.ui.theme.HeavyLiftsType
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Composable
fun SignInScreen(
    state: SignInState,
    onEvent: (SignInEvent) -> Unit,
    errors: Flow<String>,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(errors) {
        errors.collect { message ->
            coroutineScope.launch { snackbarHostState.showSnackbar(message) }
        }
    }

    Scaffold(
        containerColor = HeavyLiftsColors.Bg,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(HeavyLiftsColors.Bg)
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(72.dp))
            BrandMark()

            Spacer(Modifier.height(28.dp))
            Text(
                text = "HeavyLifts",
                color = HeavyLiftsColors.Fg1,
                fontFamily = HeavyLiftsType.Display,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Welcome back. Ready to lift?",
                color = HeavyLiftsColors.Fg3,
                fontFamily = HeavyLiftsType.Body,
                fontSize = 14.sp
            )

            Spacer(Modifier.height(56.dp))

            GoogleSignInPill(
                isLoading = state.isLoading,
                enabled = !state.isLaunchingGitHub,
                onTokenReceived = { token, nonce ->
                    onEvent(SignInEvent.OnGoogleSignInResult(token, nonce))
                },
                onError = { msg ->
                    coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                }
            )

            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = { onEvent(SignInEvent.OnGitHubSignInClick) },
                enabled = !state.isLoading && !state.isLaunchingGitHub,
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = HeavyLiftsColors.BgElevated,
                    contentColor = HeavyLiftsColors.Fg1,
                ),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Text(
                    text = stringResource(
                        if (state.isLaunchingGitHub) R.string.auth_opening_github
                        else R.string.auth_continue_with_github
                    ),
                    fontFamily = HeavyLiftsType.Display,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(48.dp))
        }
    }
}

@Composable
private fun BrandMark() {
    Image(
        painter = painterResource(R.mipmap.heavylifts_logo),
        contentDescription = null,
        modifier = Modifier.size(80.dp)
    )
}

// ─── Google sign-in (orange pill) ──────────────────────────────────────────

@Composable
private fun GoogleSignInPill(
    isLoading: Boolean,
    enabled: Boolean,
    onTokenReceived: (String, String) -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val webClientId = stringResource(R.string.google_web_client_id)
    val scope = rememberCoroutineScope()

    Button(
        onClick = {
            val rawNonce = java.util.UUID.randomUUID().toString()
            val hashedNonce = hashNonce(rawNonce)
            val credentialManager = CredentialManager.create(context)
            val googleSignInOption = GetSignInWithGoogleOption.Builder(
                serverClientId = webClientId
            )
                .setNonce(hashedNonce)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleSignInOption)
                .build()

            scope.launch {
                try {
                    val result = credentialManager.getCredential(context = context, request = request)
                    val credential = result.credential
                    if (credential is CustomCredential &&
                        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                    ) {
                        val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                        onTokenReceived(googleIdTokenCredential.idToken, rawNonce)
                    }
                } catch (e: GetCredentialException) {
                    onError(e.message ?: "Sign-in didn't go through. Try again?")
                } catch (e: Exception) {
                    onError(e.message ?: "Something went wrong. Try again?")
                }
            }
        },
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = HeavyLiftsColors.Accent,
            contentColor = HeavyLiftsColors.OnAccent,
            disabledContainerColor = HeavyLiftsColors.BgChip,
            disabledContentColor = HeavyLiftsColors.Fg3
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            disabledElevation = 0.dp
        ),
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                drawRoundRect(
                    color = Color(0x38000000),
                    topLeft = Offset(0f, 6.dp.toPx()),
                    cornerRadius = CornerRadius(28.dp.toPx())
                )
            }
            .height(56.dp)
    ) {
        if (isLoading) {
            ExpressiveLoadingIndicator(
                modifier = Modifier.size(20.dp),
                color = HeavyLiftsColors.Fg1,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = "Signing in…",
                fontFamily = HeavyLiftsType.Display,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        } else {
            Text(
                text = "Continue with Google",
                fontFamily = HeavyLiftsType.Display,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun hashNonce(nonce: String): String {
    val md = java.security.MessageDigest.getInstance("SHA-256")
    val digest = md.digest(nonce.toByteArray())
    return digest.fold("") { str, it -> str + "%02x".format(it) }
}
