package io.burba.betapass.ui.login

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test

class LoginScreenTest {

    @Rule
    @JvmField
    val composeTestRule = createComposeRule()

    @Test
    fun loginScreen_initialState_showsEmailInput() {
        composeTestRule.setContent {
            LoginContent(
                uiState = LoginUiState.AwaitingEmail,
                onLogin = {},
                onVerify = {},
                onBackToLogin = {}
            )
        }

        composeTestRule.onNodeWithText("Log in with Email").assertExists()
        composeTestRule.onNodeWithText("Email").assertExists()
        composeTestRule.onNodeWithText("Send Code").assertIsNotEnabled()
    }

    @Test
    fun loginScreen_emailEntered_enablesSendCodeButton() {
        composeTestRule.setContent {
            LoginContent(
                uiState = LoginUiState.AwaitingEmail,
                onLogin = {},
                onVerify = {},
                onBackToLogin = {}
            )
        }

        composeTestRule.onNodeWithText("Email").performTextInput("test@example.com")
        composeTestRule.onNodeWithText("Send Code").assertIsEnabled()
    }

    @Test
    fun loginScreen_waitingForCode_showsCodeInput() {
        composeTestRule.setContent {
            LoginContent(
                uiState = LoginUiState.AwaitingCode("token"),
                onLogin = {},
                onVerify = {},
                onBackToLogin = {}
            )
        }

        composeTestRule.onNodeWithText("Enter Verification Code").assertExists()
        composeTestRule.onNodeWithText("Code").assertExists()
        composeTestRule.onNodeWithText("Verify Code").assertIsNotEnabled()
    }

    @Test
    fun loginScreen_codeEntered_enablesVerifyButton() {
        composeTestRule.setContent {
            LoginContent(
                uiState = LoginUiState.AwaitingCode("token"),
                onLogin = {},
                onVerify = {},
                onBackToLogin = {}
            )
        }

        composeTestRule.onNodeWithText("Code").performTextInput("123456")
        composeTestRule.onNodeWithText("Verify Code").assertIsEnabled()
    }

    @Test
    fun loginScreen_errorProvided_showsErrorMessage() {
        val errorMessage = "Invalid email"
        composeTestRule.setContent {
            LoginContent(
                uiState = LoginUiState.LoginError(errorMessage),
                onLogin = {},
                onVerify = {},
                onBackToLogin = {}
            )
        }

        composeTestRule.onNodeWithText(errorMessage).assertExists()
    }

    @Test
    fun loginScreen_onLoginCalled_withCorrectEmail() {
        var capturedEmail = ""
        composeTestRule.setContent {
            LoginContent(
                uiState = LoginUiState.AwaitingEmail,
                onLogin = { capturedEmail = it },
                onVerify = {},
                onBackToLogin = {}
            )
        }

        val email = "test@example.com"
        composeTestRule.onNodeWithText("Email").performTextInput(email)
        composeTestRule.onNodeWithText("Send Code").performClick()

        assert(capturedEmail == email)
    }
}
