package io.burba.betapass.ui.qrcode

import io.burba.betapass.NetworkMonitor
import io.burba.betapass.QrCodeResult
import io.burba.betapass.SessionStore
import io.burba.betapass.TouchstoneClient
import io.burba.betapass.UserPresenceMonitor
import io.burba.betapass.UserSession
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QrCodeViewModelTest {

    private val touchstoneClient = mockk<TouchstoneClient>()
    private val sessionStore = mockk<SessionStore>(relaxed = true)
    private val networkMonitor = mockk<NetworkMonitor>()
    private val userPresenceMonitor = mockk<UserPresenceMonitor>()
    private val isOnlineFlow = MutableStateFlow(true)
    private val isUserPresentFlow = MutableStateFlow(true)
    private val qrCodeFlow = MutableStateFlow<String?>(null)

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var viewModel: QrCodeViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { networkMonitor.isOnline } returns isOnlineFlow
        every { userPresenceMonitor.isUserPresent } returns isUserPresentFlow
        every { sessionStore.qrCode } returns qrCodeFlow
        viewModel = QrCodeViewModel(touchstoneClient, sessionStore, networkMonitor, userPresenceMonitor)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is Loading`() = runTest {
        assertEquals(QrCodeUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `startRefreshing fetches QR code and saves to store`() = runTest {
        val session = UserSession("s", "p")
        val qrCode = "svg-content"
        coEvery { touchstoneClient.fetchQrCode(session) } returns QrCodeResult(qrCode, null)

        viewModel.startRefreshing(session)
        advanceUntilIdle()

        assertEquals(QrCodeUiState.Success(qrCode), viewModel.uiState.value)
        coVerify { sessionStore.saveQrCode(qrCode, null) }
    }

    @Test
    fun `viewModel updates session cookie if returned`() = runTest {
        val session = UserSession("s", "p")
        val qrCode = "svg-content"
        val newSessionId = "new-session"
        coEvery { touchstoneClient.fetchQrCode(session) } returns QrCodeResult(qrCode, newSessionId)

        viewModel.startRefreshing()
        advanceUntilIdle()

        coVerify { sessionStore.saveQrCode(qrCode, newSessionId) }
    }

    @Test
    fun `viewModel uses preloaded QR code if available`() = runTest {
        val session = UserSession("s", "p")
        val preloadedQr = "preloaded-svg"
        qrCodeFlow.value = preloadedQr
        coEvery { touchstoneClient.fetchQrCode(session) } coAnswers {
            delay(1000)
            QrCodeResult("new-svg", null)
        }

        viewModel.startRefreshing()
        runCurrent()

        assertEquals(QrCodeUiState.Success(preloadedQr), viewModel.uiState.value)
        
        testDispatcher.scheduler.advanceTimeBy(1001)
        runCurrent()
        assertEquals(QrCodeUiState.Success("new-svg"), viewModel.uiState.value)
    }

    @Test
    fun `offline state updates UI state`() = runTest {
        val session = UserSession("s", "p")
        coEvery { touchstoneClient.fetchQrCode(session) } coAnswers {
            delay(5000)
            QrCodeResult("some-qr", null)
        }
        
        isOnlineFlow.value = true
        viewModel.startRefreshing()
        runCurrent()
        
        isOnlineFlow.value = false
        runCurrent()

        assertEquals(QrCodeUiState.AwaitingInternet, viewModel.uiState.value)
    }

    @Test
    fun `not present state pauses QR refresh`() = runTest {
        val session = UserSession("s", "p")
        coEvery { touchstoneClient.fetchQrCode(session) } returns QrCodeResult("some-qr", null)
        
        isUserPresentFlow.value = false
        viewModel.startRefreshing()
        runCurrent()

        coVerify(exactly = 0) { touchstoneClient.fetchQrCode(any()) }
        
        isUserPresentFlow.value = true
        runCurrent()
        advanceUntilIdle()

        coVerify(exactly = 1) { touchstoneClient.fetchQrCode(session) }
    }

    @Test
    fun `generic Exception during QR refresh updates state to Error`() = runTest {
        val session = UserSession("s", "p")
        val errorMsg = "API Error"
        coEvery { touchstoneClient.fetchQrCode(session) } throws Exception(errorMsg)

        viewModel.startRefreshing(session)
        runCurrent()

        assertTrue("Expected Error, was ${viewModel.uiState.value}", viewModel.uiState.value is QrCodeUiState.Error)
        val state = viewModel.uiState.value as QrCodeUiState.Error
        assertEquals(errorMsg, state.message)
    }

}
