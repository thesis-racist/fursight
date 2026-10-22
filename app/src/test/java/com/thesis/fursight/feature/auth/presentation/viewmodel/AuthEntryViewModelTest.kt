package com.thesis.fursight.feature.auth.presentation.viewmodel

import com.thesis.fursight.feature.auth.data.local.AuthEntryStore
import com.thesis.fursight.feature.auth.domain.model.RememberedAccount
import com.thesis.fursight.test.MainDispatcherRule
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthEntryViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun store(
        introSeen: Boolean = false,
        accounts: List<RememberedAccount> = emptyList()
    ): AuthEntryStore = mockk(relaxed = true) {
        every { this@mockk.introSeen } returns MutableStateFlow(introSeen)
        every { this@mockk.accounts } returns MutableStateFlow(accounts)
    }

    @Test
    fun `entry state combines intro flag and remembered accounts`() = runTest {
        val account = RememberedAccount("1", "a@example.com")
        val viewModel = AuthEntryViewModel(store(true, listOf(account)), { true })
        advanceUntilIdle()

        val state = viewModel.entryState.value
        assertEquals(true, state?.introSeen)
        assertEquals(listOf(account), state?.accounts)
    }

    @Test
    fun `remembers the account only when the session is persisted`() = runTest {
        val store = store()
        val persisted = AuthEntryViewModel(store, { true })
        persisted.rememberAccount("1", "a@example.com", "Ann", null, false)
        advanceUntilIdle()
        coVerify(exactly = 1) { store.upsertAccount(match { it.userId == "1" && it.displayName == "Ann" }) }

        val store2 = store()
        val notPersisted = AuthEntryViewModel(store2, { false })
        notPersisted.rememberAccount("2", "b@example.com", null, null, false)
        advanceUntilIdle()
        coVerify(exactly = 0) { store2.upsertAccount(any()) }
    }

    @Test
    fun `does not remember an account without an email`() = runTest {
        val store = store()
        val viewModel = AuthEntryViewModel(store, { true })

        viewModel.rememberAccount("1", null, "Ann", null, false)
        viewModel.rememberAccount("1", "  ", "Ann", null, false)
        advanceUntilIdle()

        coVerify(exactly = 0) { store.upsertAccount(any()) }
    }

    @Test
    fun `forget removes the account and marking intro seen is stored`() = runTest {
        val store = store()
        val viewModel = AuthEntryViewModel(store, { true })

        viewModel.forgetAccount("1")
        viewModel.markIntroSeen()
        advanceUntilIdle()

        coVerify { store.removeAccount("1") }
        coVerify { store.markIntroSeen() }
    }
}
