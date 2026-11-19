package com.thesis.fursight.feature.auth.presentation.screen

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.thesis.fursight.core.ui.theme.AppTheme
import com.thesis.fursight.feature.auth.domain.model.RememberedAccount
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AccountPickerScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val ann = RememberedAccount("1", "ann@example.com", "Ann")
    private val gina = RememberedAccount("2", "gina@example.com", "Gina", usesGoogle = true)

    private var signedIn: Triple<String, String, Boolean>? = null
    private var googleTaps = 0
    private var otherTaps = 0
    private var removed: RememberedAccount? = null

    private fun setContent() {
        composeRule.setContent {
            AppTheme {
                AccountPickerScreen(
                    accounts = listOf(ann, gina),
                    onPasswordSignIn = { a, p, r -> signedIn = Triple(a.email, p, r) },
                    onGoogleSignIn = { googleTaps++ },
                    onForgotPassword = {},
                    onUseAnotherAccount = { otherTaps++ },
                    onRemoveAccount = { removed = it }
                )
            }
        }
    }

    @Test
    fun shows_every_remembered_profile_and_the_add_tile() {
        setContent()

        composeRule.onNodeWithText("Welcome back").assertIsDisplayed()
        composeRule.onNodeWithText("Ann").assertIsDisplayed()
        composeRule.onNodeWithText("gina@example.com").assertIsDisplayed()
        composeRule.onNodeWithText("Use another account").assertIsDisplayed()
    }

    @Test
    fun use_another_account_tile_continues_to_login() {
        setContent()

        composeRule.onNodeWithText("Use another account").performClick()

        assertEquals(1, otherTaps)
    }

    @Test
    fun tapping_a_profile_asks_for_its_password_and_defaults_remember_me_off() {
        setContent()

        composeRule.onNodeWithText("Ann").performClick()
        composeRule.onNodeWithText("Login").assertIsNotEnabled()
        composeRule.onNode(hasSetTextAction()).performTextInput("hunter22")
        composeRule.onNodeWithText("Login").assertIsEnabled().performScrollTo().performClick()

        composeRule.runOnIdle {
            assertEquals(Triple("ann@example.com", "hunter22", false), signedIn)
        }
    }

    @Test
    fun google_profile_offers_google_instead_of_a_password() {
        setContent()

        composeRule.onNodeWithText("Gina").performClick()
        composeRule.onNodeWithText("Continue with Google").performClick()

        assertEquals(1, googleTaps)
    }

    @Test
    fun removing_a_profile_requires_confirmation() {
        setContent()

        composeRule.onNodeWithContentDescription("Remove Ann from this device").performClick()
        assertEquals(null, removed)
        composeRule.onNodeWithText("Remove").performClick()

        assertEquals(ann, removed)
    }
}
