package io.burba.betapass.ui.login

import io.burba.betapass.SessionStore
import io.burba.betapass.TouchstoneClient
import io.burba.betapass.UserSession
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private val touchstoneClient = mockk<TouchstoneClient>()
    private val sessionStore = mockk<SessionStore>(relaxed = true)
    private val testDispatcher = StandardTestDispatcher()

    private lateinit var viewModel: LoginViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        viewModel = LoginViewModel(touchstoneClient, sessionStore)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is AwaitingEmail`() = runTest {
        assertEquals(LoginUiState.AwaitingEmail, viewModel.uiState.value)
    }

    @Test
    fun `login success updates state to AwaitingCode`() = runTest {
        val email = "test@example.com"
        val token = "test-token"
        coEvery { touchstoneClient.loginByEmail(email) } coAnswers {
            delay(100)
            token
        }

        viewModel.login(email)
        
        runCurrent()
        assertEquals(LoginUiState.LoggingIn, viewModel.uiState.value)
        
        testDispatcher.scheduler.advanceTimeBy(101)
        runCurrent()

        assertEquals(LoginUiState.AwaitingCode(token), viewModel.uiState.value)
    }

    @Test
    fun `login failure updates state to LoginError`() = runTest {
        val email = "test@example.com"
        val errorMsg = "Network error"
        coEvery { touchstoneClient.loginByEmail(email) } throws Exception(errorMsg)

        viewModel.login(email)
        advanceUntilIdle()

        assertEquals(LoginUiState.LoginError(errorMsg), viewModel.uiState.value)
    }

    @Test
    fun `verify success saves session`() = runTest {
        val token = "test-token"
        val code = "123456"
        val session = UserSession("session-id", "profile-id")
        
        coEvery { touchstoneClient.loginByEmail(any()) } returns token
        viewModel.login("test@example.com")
        advanceUntilIdle()

        coEvery { touchstoneClient.verifyCode(token, code) } coAnswers {
            delay(100)
            session
        }

        viewModel.verify(code)
        runCurrent()
        
        assertEquals(LoginUiState.Verifying(token), viewModel.uiState.value)

        testDispatcher.scheduler.advanceTimeBy(101)
        runCurrent()

        coVerify { sessionStore.save(session) }
    }

    @Test
    fun `verify failure updates state to VerificationError`() = runTest {
        val token = "test-token"
        val code = "123456"
        val errorMsg = "Invalid code"

        coEvery { touchstoneClient.loginByEmail(any()) } returns token
        viewModel.login("test@example.com")
        advanceUntilIdle()

        coEvery { touchstoneClient.verifyCode(token, code) } throws Exception(errorMsg)

        viewModel.verify(code)
        advanceUntilIdle()

        assertEquals(LoginUiState.VerificationError(errorMsg, token), viewModel.uiState.value)
    }

    @Test
    fun `backToLogin resets state`() = runTest {
        val token = "test-token"
        coEvery { touchstoneClient.loginByEmail(any()) } returns token
        viewModel.login("test@example.com")
        advanceUntilIdle()
        
        assertEquals(LoginUiState.AwaitingCode(token), viewModel.uiState.value)
        
        viewModel.backToLogin()
        assertEquals(LoginUiState.AwaitingEmail, viewModel.uiState.value)
    }
}
