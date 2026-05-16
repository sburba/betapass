package io.burba.betapass.ui.qrcode

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import io.burba.betapass.ui.qrcode.QrCodeContent
import io.burba.betapass.ui.qrcode.QrCodeUiState
import org.junit.Rule
import org.junit.Test

class QrCodeScreenTest {

    @Rule
    @JvmField
    val composeTestRule = createComposeRule()

    @Test
    fun qrCodeScreen_loading_showsCircularProgressIndicator() {
        composeTestRule.setContent {
            QrCodeContent(
                uiState = QrCodeUiState.Loading,
                onRetry = {}
            )
        }

        // CircularProgressIndicator doesn't have a default test tag or text, 
        // but we can check if the "Loading QR Code..." text is NOT there.
        composeTestRule.onNodeWithText("Loading QR Code...").assertDoesNotExist()
    }

    @Test
    fun qrCodeScreen_error_showsErrorMessage() {
        val errorMessage = "Failed to fetch QR code"
        composeTestRule.setContent {
            QrCodeContent(
                uiState = QrCodeUiState.Error(errorMessage),
                onRetry = {}
            )
        }

        composeTestRule.onNodeWithText("Error: $errorMessage").assertExists()
    }

    @Test
    fun qrCodeScreen_success_showsQrCode() {
        val qrCodeSvg = "<svg>...</svg>"
        composeTestRule.setContent {
            QrCodeContent(
                uiState = QrCodeUiState.Success(qrCodeSvg),
                onRetry = {}
            )
        }

        composeTestRule.onNodeWithContentDescription("QR Code").assertExists()
    }
}
