package com.example

import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.VentaEsportsTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AuthScreenRobolectricTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun username_password_auth_screen_renders_and_switches_modes() {
        composeRule.setContent {
            VentaEsportsTheme {
                AuthScreen(onAuthSuccess = {}, enableAutoSignIn = false)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Create Your Player Account").assertExists()
        composeRule.onNodeWithTag("username_field").assertExists()
        composeRule.onNodeWithTag("password_field").assertExists()
        composeRule.onNodeWithTag("username_auth_submit").assertIsEnabled()
        composeRule.onNodeWithText("Google login ki zaroorat nahi. Apna username aur password use karein.").assertExists()

        composeRule.onNodeWithText("Already registered? Login").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Welcome Back").assertExists()
        composeRule.onNodeWithText("LOGIN & OPEN APP").assertExists()
    }
}
