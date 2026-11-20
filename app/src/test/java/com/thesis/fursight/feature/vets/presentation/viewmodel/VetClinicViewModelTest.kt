package com.thesis.fursight.feature.vets.presentation.viewmodel

import com.thesis.fursight.feature.vets.domain.model.VetClinic
import com.thesis.fursight.feature.vets.domain.repository.VetClinicRepository
import com.thesis.fursight.test.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VetClinicViewModelTest {
    @get:Rule val dispatcherRule = MainDispatcherRule()

    @Test
    fun `nearby clinics are ordered by real distance and cleared on exit`() = runTest {
        val far = VetClinic("far", "Far clinic", "Address", 14.6, 121.0, 2500)
        val near = far.copy(placeId = "near", name = "Near clinic", distanceMeters = 600)
        val repository = FakeVetRepository(Result.success(listOf(far, near)))
        val viewModel = VetClinicViewModel(repository)

        viewModel.search(14.6, 121.0, 5_000)
        advanceUntilIdle()

        assertEquals(listOf("near", "far"), viewModel.state.value.clinics.map { it.placeId })
        assertEquals(5_000, repository.radius)
        assertFalse(viewModel.state.value.isLoading)

        viewModel.clear()
        assertTrue(viewModel.state.value.clinics.isEmpty())
    }

    @Test
    fun `search failure shows safe retry message without sample clinics`() = runTest {
        val repository = FakeVetRepository(Result.failure(IllegalStateException("provider secret")))
        val viewModel = VetClinicViewModel(repository)

        viewModel.search(14.6, 121.0, 5_000)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.clinics.isEmpty())
        assertTrue(viewModel.state.value.errorMessage?.contains("try again") == true)
        assertFalse(viewModel.state.value.errorMessage?.contains("provider secret") == true)
    }

    @Test
    fun `chat can reuse location search without storing clinics in map state`() = runTest {
        val far = VetClinic("far", "Far clinic", "Address", 14.6, 121.0, 2_500)
        val near = far.copy(placeId = "near", name = "Near clinic", distanceMeters = 599)
        val repository = FakeVetRepository(Result.success(listOf(far, near)))
        val viewModel = VetClinicViewModel(repository)

        val result = viewModel.findNearby(14.6, 121.0, 20_000).getOrThrow()

        assertEquals(listOf("near", "far"), result.map { it.placeId })
        assertEquals(20_000, repository.radius)
        assertEquals(VetClinicUiState(), viewModel.state.value)
    }
}

private class FakeVetRepository(private val result: Result<List<VetClinic>>) : VetClinicRepository {
    var radius: Int? = null
    override suspend fun nearby(latitude: Double, longitude: Double, radiusMeters: Int):
        Result<List<VetClinic>> {
        radius = radiusMeters
        return result
    }
}
