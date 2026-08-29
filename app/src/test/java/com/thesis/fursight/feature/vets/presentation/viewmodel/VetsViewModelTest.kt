package com.thesis.fursight.feature.vets.presentation.viewmodel

import com.thesis.fursight.feature.vets.domain.model.VetClinic
import com.thesis.fursight.feature.vets.domain.repository.VetRepository
import com.thesis.fursight.test.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VetsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val vetRepository = mockk<VetRepository>()

    private val testLatitude = 14.5995
    private val testLongitude = 120.9842

    private val testClinic = VetClinic(
        placeId = "place-1",
        name = "Paws & Care Veterinary Clinic",
        address = "Quiapo, Manila",
        latitude = 14.6020,
        longitude = 120.9878,
        distanceMeters = 900,
        googleMapsUri = "https://maps.google.com/?cid=1",
        businessStatus = "OPERATIONAL"
    )

    @Test
    fun `initial state is Loading`() {
        val viewModel = VetsViewModel(vetRepository)

        assertTrue(viewModel.uiState.value is VetsUiState.Loading)
    }

    @Test
    fun `fetchNearbyClinics emits Success with mapped clinics on success`() = runTest {
        coEvery {
            vetRepository.fetchNearbyClinics(
                latitude = testLatitude,
                longitude = testLongitude,
                radiusMeters = any()
            )
        } returns Result.success(listOf(testClinic))

        val viewModel = VetsViewModel(vetRepository)
        viewModel.fetchNearbyClinics(testLatitude, testLongitude)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is VetsUiState.Success)

        val clinics = (state as VetsUiState.Success).clinics
        assertEquals(1, clinics.size)
        assertEquals("place-1", clinics[0].id)
        assertEquals("Paws & Care Veterinary Clinic", clinics[0].name)
        assertEquals("Quiapo, Manila", clinics[0].address)
        assertEquals("900 m away", clinics[0].distanceLabel)
        assertEquals("https://maps.google.com/?cid=1", clinics[0].googleMapsUri)
        assertEquals(testClinic.latitude, clinics[0].position.latitude, 0.0001)
        assertEquals(testClinic.longitude, clinics[0].position.longitude, 0.0001)
    }

    @Test
    fun `fetchNearbyClinics emits Success with empty list when no clinics found`() = runTest {
        coEvery {
            vetRepository.fetchNearbyClinics(
                latitude = testLatitude,
                longitude = testLongitude,
                radiusMeters = any()
            )
        } returns Result.success(emptyList())

        val viewModel = VetsViewModel(vetRepository)
        viewModel.fetchNearbyClinics(testLatitude, testLongitude)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is VetsUiState.Success)
        assertTrue((state as VetsUiState.Success).clinics.isEmpty())
    }

    @Test
    fun `fetchNearbyClinics emits Error with safe message on failure`() = runTest {
        coEvery {
            vetRepository.fetchNearbyClinics(
                latitude = testLatitude,
                longitude = testLongitude,
                radiusMeters = any()
            )
        } returns Result.failure(IllegalStateException("Unable to load nearby clinics. Please try again."))

        val viewModel = VetsViewModel(vetRepository)
        viewModel.fetchNearbyClinics(testLatitude, testLongitude)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is VetsUiState.Error)
        assertEquals(
            "Unable to load nearby clinics. Please try again.",
            (state as VetsUiState.Error).message
        )
    }

    @Test
    fun `fetchNearbyClinics resets to Loading before each fetch`() = runTest {
        coEvery {
            vetRepository.fetchNearbyClinics(any(), any(), any())
        } returns Result.success(listOf(testClinic))

        val viewModel = VetsViewModel(vetRepository)

        // First fetch — goes Loading → Success
        viewModel.fetchNearbyClinics(testLatitude, testLongitude)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value is VetsUiState.Success)

        // Second fetch (retry) — must reset to Loading first
        coEvery {
            vetRepository.fetchNearbyClinics(any(), any(), any())
        } returns Result.failure(IllegalStateException("Unable to load nearby clinics. Please try again."))

        viewModel.fetchNearbyClinics(testLatitude, testLongitude)

        // Before coroutine completes, state must be Loading
        assertTrue(viewModel.uiState.value is VetsUiState.Loading)

        advanceUntilIdle()
        assertTrue(viewModel.uiState.value is VetsUiState.Error)
    }

    @Test
    fun `fetchNearbyClinics formats distance in km when 1000m or more`() = runTest {
        val farClinic = testClinic.copy(distanceMeters = 2400)

        coEvery {
            vetRepository.fetchNearbyClinics(any(), any(), any())
        } returns Result.success(listOf(farClinic))

        val viewModel = VetsViewModel(vetRepository)
        viewModel.fetchNearbyClinics(testLatitude, testLongitude)
        advanceUntilIdle()

        val state = viewModel.uiState.value as VetsUiState.Success
        assertEquals("2.4 km away", state.clinics[0].distanceLabel)
    }

    @Test
    fun `fetchNearbyClinics formats whole km distances without decimal`() = runTest {
        val farClinic = testClinic.copy(distanceMeters = 3000)

        coEvery {
            vetRepository.fetchNearbyClinics(any(), any(), any())
        } returns Result.success(listOf(farClinic))

        val viewModel = VetsViewModel(vetRepository)
        viewModel.fetchNearbyClinics(testLatitude, testLongitude)
        advanceUntilIdle()

        val state = viewModel.uiState.value as VetsUiState.Success
        assertEquals("3 km away", state.clinics[0].distanceLabel)
    }

    @Test
    fun `fetchNearbyClinics passes correct radius to repository`() = runTest {
        coEvery {
            vetRepository.fetchNearbyClinics(
                latitude = testLatitude,
                longitude = testLongitude,
                radiusMeters = 5_000
            )
        } returns Result.success(emptyList())

        val viewModel = VetsViewModel(vetRepository)
        viewModel.fetchNearbyClinics(testLatitude, testLongitude)
        advanceUntilIdle()

        coVerify(exactly = 1) {
            vetRepository.fetchNearbyClinics(
                latitude = testLatitude,
                longitude = testLongitude,
                radiusMeters = 5_000
            )
        }
    }
}