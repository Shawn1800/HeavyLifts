package com.ghostbug.heavyliftsapp.presentation.screens.root

import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ghostbug.heavyliftsapp.domain.model.UserProfileEntity
import com.ghostbug.heavyliftsapp.domain.repository.UserProfileRepository
import io.github.jan.supabase.auth.status.RefreshFailureCause
import io.github.jan.supabase.auth.status.SessionSource
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException
import kotlin.time.Duration.Companion.seconds

@RunWith(AndroidJUnit4::class)
class RootViewModelTest {
    @Test
    fun recoversExpiredSessionAndHonorsRealSignOut() = runBlocking {
        withContext(Dispatchers.Main) {
            val sessionStatus = MutableStateFlow<SessionStatus>(SessionStatus.Initializing)
            val viewModel = RootViewModel(sessionStatus, FakeProfileRepository()) { error("Unexpected sign-out") }
            try {
                val refreshFailure = SessionStatus.RefreshFailure(
                    RefreshFailureCause.NetworkError(IOException("Offline")),
                )
                sessionStatus.value = refreshFailure
                awaitGate(viewModel, AuthGate.RestoringSession)

                sessionStatus.value = authenticatedSession()
                awaitGate(viewModel, AuthGate.Ready)

                sessionStatus.value = refreshFailure
                yield()
                assertEquals(AuthGate.Ready, viewModel.gate.value)

                sessionStatus.value = SessionStatus.NotAuthenticated()
                yield()
                assertEquals(AuthGate.Ready, viewModel.gate.value)

                sessionStatus.value = SessionStatus.NotAuthenticated(isSignOut = true)
                awaitGate(viewModel, AuthGate.SignedOut)
            } finally {
                viewModel.viewModelScope.cancel()
            }
        }
    }

    @Test
    fun failedProfileLookupCanBeRetriedWithoutEnteringOnboarding() = runBlocking {
        withContext(Dispatchers.Main) {
            val repository = FakeProfileRepository(Result.failure(IOException("Offline")))
            val sessionStatus = MutableStateFlow<SessionStatus>(SessionStatus.NotAuthenticated())
            val viewModel = RootViewModel(sessionStatus, repository) { error("Unexpected sign-out") }
            try {
                awaitGate(viewModel, AuthGate.SignedOut)
                sessionStatus.value = authenticatedSession(SessionSource.External)
                awaitGate(viewModel, AuthGate.ProfileUnavailable)

                repository.profileComplete = Result.success(false)
                viewModel.retryProfile()
                awaitGate(viewModel, AuthGate.NeedsOnboarding)

                viewModel.onProfileCompleted()
                assertEquals(AuthGate.Ready, viewModel.gate.value)
            } finally {
                viewModel.viewModelScope.cancel()
            }
        }
    }

    @Test
    fun switchingAccountWaitsForCleanupAndAcceptsTheNextSignIn() = runBlocking {
        withContext(Dispatchers.Main) {
            val sessionStatus = MutableStateFlow<SessionStatus>(SessionStatus.NotAuthenticated())
            val repository = FakeProfileRepository(Result.success(false))
            val cleanup = CompletableDeferred<Unit>()
            var signOuts = 0
            val viewModel = RootViewModel(sessionStatus, repository) {
                signOuts++
                sessionStatus.value = SessionStatus.NotAuthenticated(isSignOut = true)
                cleanup.await()
            }
            try {
                awaitGate(viewModel, AuthGate.SignedOut)
                sessionStatus.value = authenticatedSession(SessionSource.External)
                awaitGate(viewModel, AuthGate.NeedsOnboarding)
                sessionStatus.value = authenticatedSession(SessionSource.Refresh(authenticatedSession().session))
                yield()
                assertEquals(AuthGate.NeedsOnboarding, viewModel.gate.value)

                viewModel.switchAccount()
                viewModel.switchAccount()
                viewModel.onProfileCompleted()
                yield()
                assertEquals(AuthGate.SigningOut, viewModel.gate.value)
                assertEquals(1, signOuts)
                cleanup.complete(Unit)
                awaitGate(viewModel, AuthGate.SignedOut)

                repository.profileComplete = Result.success(true)
                sessionStatus.value = authenticatedSession(SessionSource.External, "other-user")
                awaitGate(viewModel, AuthGate.Ready)
            } finally {
                viewModel.viewModelScope.cancel()
            }
        }
    }

    @Test
    fun restoredSessionReturnsToSignInOnlyAfterMissingProfileIsConfirmed() = runBlocking {
        withContext(Dispatchers.Main) {
            val sessionStatus = MutableStateFlow<SessionStatus>(SessionStatus.Initializing)
            val repository = FakeProfileRepository(Result.failure(IOException("Offline")))
            var signOuts = 0
            val viewModel = RootViewModel(sessionStatus, repository) {
                signOuts++
                sessionStatus.value = SessionStatus.NotAuthenticated(isSignOut = true)
            }
            try {
                sessionStatus.value = authenticatedSession(SessionSource.Storage)
                awaitGate(viewModel, AuthGate.ProfileUnavailable)
                assertEquals(0, signOuts)
                repository.profileComplete = Result.success(false)
                viewModel.retryProfile()
                awaitGate(viewModel, AuthGate.SignedOut)
                assertEquals(1, signOuts)

                // Actively selecting the same account again must allow onboarding.
                sessionStatus.value = authenticatedSession(SessionSource.External)
                awaitGate(viewModel, AuthGate.NeedsOnboarding)
            } finally {
                viewModel.viewModelScope.cancel()
            }
        }
    }

    @Test
    fun completeProfileSurvivesRestoreAndAnExpiredIncompleteSessionCanRetrySignOut() = runBlocking {
        withContext(Dispatchers.Main) {
            val sessionStatus = MutableStateFlow<SessionStatus>(authenticatedSession(SessionSource.Storage))
            val repository = FakeProfileRepository()
            var signOuts = 0
            val viewModel = RootViewModel(sessionStatus, repository) {
                if (++signOuts == 1) throw IOException("Storage unavailable")
                sessionStatus.value = SessionStatus.NotAuthenticated(isSignOut = true)
            }
            try {
                awaitGate(viewModel, AuthGate.Ready)
                assertEquals(0, signOuts)

                sessionStatus.value = SessionStatus.NotAuthenticated(isSignOut = true)
                awaitGate(viewModel, AuthGate.SignedOut)
                repository.profileComplete = Result.success(false)
                sessionStatus.value = authenticatedSession(SessionSource.Refresh(authenticatedSession().session))
                awaitGate(viewModel, AuthGate.SignOutFailed)
                viewModel.switchAccount()
                awaitGate(viewModel, AuthGate.SignedOut)
                assertEquals(2, signOuts)
            } finally {
                viewModel.viewModelScope.cancel()
            }
        }
    }

    @Test
    fun reopeningAnUnfinishedSessionStillInMemoryReturnsToSignIn() = runBlocking {
        withContext(Dispatchers.Main) {
            val sessions = MutableStateFlow<SessionStatus>(authenticatedSession(SessionSource.External))
            val viewModel = RootViewModel(sessions, FakeProfileRepository(Result.success(false))) {
                sessions.value = SessionStatus.NotAuthenticated(isSignOut = true)
            }
            try {
                awaitGate(viewModel, AuthGate.SignedOut)
                assertEquals(SessionStatus.NotAuthenticated(isSignOut = true), sessions.value)
            } finally {
                viewModel.viewModelScope.cancel()
            }
        }
    }

    private suspend fun awaitGate(viewModel: RootViewModel, expected: AuthGate) {
        withTimeout(5.seconds) {
            viewModel.gate.first { it == expected }
        }
    }
}

internal fun authenticatedSession(
    source: SessionSource = SessionSource.Unknown,
    userId: String = "test-user",
) = SessionStatus.Authenticated(
    session = UserSession(
        accessToken = "fake-access-token",
        refreshToken = "fake-refresh-token",
        expiresIn = 3_600,
        tokenType = "bearer",
        user = UserInfo(aud = "authenticated", id = userId),
    ),
    source = source,
)

internal class FakeProfileRepository(
    var profileComplete: Result<Boolean> = Result.success(true),
) : UserProfileRepository {
    override suspend fun isProfileComplete(): Boolean = profileComplete.getOrThrow()
    override suspend fun getOwnProfile(): UserProfileEntity? = error("Unexpected profile fetch")
    override suspend fun upsertProfile(profile: UserProfileEntity): Unit = error("Unexpected profile update")
    override suspend fun deleteOwnProfile(): Unit = error("Unexpected profile deletion")
    override suspend fun isUserNameTaken(userName: String): Boolean = error("Unexpected username check")
    override fun getGoogleProfilePic(): String? = null
}
