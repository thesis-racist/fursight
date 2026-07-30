package com.thesis.fursight.feature.chatbot.presentation.viewmodel

import com.thesis.fursight.core.domain.PetCareContextProvider
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.chatbot.domain.model.ChatRole
import com.thesis.fursight.feature.chatbot.domain.repository.PhiRepository
import com.thesis.fursight.test.MainDispatcherRule
import com.thesis.fursight.test.testPet
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChatbotViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val pets =
        MutableStateFlow<List<Pet>>(emptyList())

    private val selectedPetId =
        MutableStateFlow<String?>(null)

    private val lastActivePetId =
        MutableStateFlow<String?>(null)

    private val logs =
        MutableStateFlow<List<LogEntry>>(emptyList())

    private val contextProvider =
        object : PetCareContextProvider {
            override val pets =
                this@ChatbotViewModelTest.pets

            override val selectedPetId =
                this@ChatbotViewModelTest.selectedPetId

            override val lastActivePetId =
                this@ChatbotViewModelTest.lastActivePetId

            override val logs =
                this@ChatbotViewModelTest.logs
        }

    private val phiRepository =
        mockk<PhiRepository>()

    @Test
    fun `should ignore blank messages`() =
        runTest {
            val viewModel =
                ChatbotViewModel(
                    contextProvider,
                    phiRepository
                )

            viewModel.sendMessage(
                emptySet(),
                "   "
            )

            advanceUntilIdle()

            assertEquals(
                1,
                viewModel.messages.value.size
            )

            coVerify(exactly = 0) {
                phiRepository
                    .generatePetCareReply(
                        any(),
                        any()
                    )
            }
        }

    @Test
    fun `should send selected pet ids to repository`() =
        runTest {
            val selected =
                testPet(id = "selected")

            val other =
                testPet(id = "other")

            pets.value =
                listOf(selected, other)

            coEvery {
                phiRepository
                    .generatePetCareReply(
                        selectedPetIds =
                            listOf(selected.id),
                        userMessage = "Help"
                    )
            } returns "Advice"

            val viewModel =
                ChatbotViewModel(
                    contextProvider,
                    phiRepository
                )

            viewModel.sendMessage(
                setOf(selected.id),
                " Help "
            )

            advanceUntilIdle()

            assertEquals(
                ChatRole.USER,
                viewModel.messages.value[1].role
            )

            assertEquals(
                "Help",
                viewModel.messages.value[1].text
            )

            assertEquals(
                "Advice",
                viewModel.messages.value
                    .last()
                    .text
            )

            assertFalse(
                viewModel.isLoading.value
            )

            coVerify(exactly = 1) {
                phiRepository
                    .generatePetCareReply(
                        selectedPetIds =
                            listOf(selected.id),
                        userMessage = "Help"
                    )
            }
        }

    @Test
    fun `should send empty pet ids in general mode`() =
        runTest {
            coEvery {
                phiRepository
                    .generatePetCareReply(
                        selectedPetIds =
                            emptyList(),
                        userMessage = "General"
                    )
            } returns "General advice"

            val viewModel =
                ChatbotViewModel(
                    contextProvider,
                    phiRepository
                )

            viewModel.sendMessage(
                emptySet(),
                "General"
            )

            advanceUntilIdle()

            assertEquals(
                "General advice",
                viewModel.messages.value
                    .last()
                    .text
            )

            coVerify(exactly = 1) {
                phiRepository
                    .generatePetCareReply(
                        selectedPetIds =
                            emptyList(),
                        userMessage = "General"
                    )
            }
        }

    @Test
    fun `should append safe error message when repository throws`() =
        runTest {
            coEvery {
                phiRepository
                    .generatePetCareReply(
                        any(),
                        any()
                    )
            } throws
                IllegalStateException("offline")

            val viewModel =
                ChatbotViewModel(
                    contextProvider,
                    phiRepository
                )

            viewModel.sendMessage(
                emptySet(),
                "Question"
            )

            advanceUntilIdle()

            assertEquals(
                "Sorry, I couldn't generate a response right now. Please try again.",
                viewModel.messages.value
                    .last()
                    .text
            )

            assertFalse(
                viewModel.isLoading.value
            )

            viewModel.clearChat()

            assertEquals(
                1,
                viewModel.messages.value.size
            )
        }
}