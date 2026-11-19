package com.thesis.fursight.feature.users.presentation.screen

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.thesis.fursight.core.ui.theme.AppTheme
import com.thesis.fursight.feature.users.domain.repository.AccountAgreement
import com.thesis.fursight.feature.users.presentation.viewmodel.AccountAgreementState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class AccountAgreementScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun termsAcceptanceLeavesAutomaticFuriForASeparateChoice() {
        val state = mutableStateOf(AccountAgreementState(loaded = true))
        var choice: Boolean? = null
        compose.setContent {
            AppTheme {
                AccountAgreementScreen(
                    state = state.value,
                    onRetry = {},
                    onAcceptTerms = {
                        state.value = AccountAgreementState(
                            loaded = true, agreement = AccountAgreement(1, null, false)
                        )
                    },
                    onFuriChoice = { choice = it },
                    onDeclineTerms = {}
                )
            }
        }
        compose.onNodeWithText("Terms and Conditions").performClick()
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithText("Agree and continue").performClick()
        compose.onNodeWithText("Automatic Furi assessments").assertIsDisplayed()
        compose.runOnIdle { assertNull(choice) }
        compose.onNodeWithText("Not now").performClick()
        compose.runOnIdle { assertEquals(false, choice) }
    }
}
