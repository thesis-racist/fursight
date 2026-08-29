package com.thesis.fursight.feature.vets.data.repository

import com.thesis.fursight.feature.vets.data.remote.SupabaseVetDataSource
import com.thesis.fursight.feature.vets.domain.model.VetClinic
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultVetRepositoryTest {

    private val remoteDataSource = mockk<SupabaseVetDataSource>()
    private val repository = DefaultVetRepository(remoteDataSource)

    private val testLatitude = 14.5995
    private val testLongitude = 120.9842
    private val testRadius = 5_000

    private val testClinic = VetClinic(
        placeId = "place-1",
        name = "Paws & Care Veterinary Clinic",
        address = "Quiapo, Manila",
        latitude = 14.6020,
        longitude = 120.9878,
        distanceMeters = 900,
        mapsUri = "https://www.geoapify.com/maps?place_id=place-1",
        businessStatus = null
    )

    @Test
    fun `fetchNearbyClinics returns success from data source`() = runTest {
        coEvery {
            remoteDataSource.fetchNearbyClinics(testLatitude, testLongitude, testRadius)
        } returns Result.success(listOf(testClinic))

        val result = repository.fetchNearbyClinics(testLatitude, testLongitude, testRadius)

        assertTrue(result.isSuccess)
        assertEquals(listOf(testClinic), result.getOrNull())
    }

    @Test
    fun `fetchNearbyClinics returns empty list when data source returns none`() = runTest {
        coEvery {
            remoteDataSource.fetchNearbyClinics(testLatitude, testLongitude, testRadius)
        } returns Result.success(emptyList())

        val result = repository.fetchNearbyClinics(testLatitude, testLongitude, testRadius)

        assertTrue(result.isSuccess)
        assertTrue(result.getOrNull()!!.isEmpty())
    }

    @Test
    fun `fetchNearbyClinics propagates failure from data source`() = runTest {
        val error = IllegalStateException("Unable to load nearby clinics. Please try again.")
        coEvery {
            remoteDataSource.fetchNearbyClinics(testLatitude, testLongitude, testRadius)
        } returns Result.failure(error)

        val result = repository.fetchNearbyClinics(testLatitude, testLongitude, testRadius)

        assertTrue(result.isFailure)
        assertEquals(
            "Unable to load nearby clinics. Please try again.",
            result.exceptionOrNull()?.message
        )
    }

    @Test
    fun `fetchNearbyClinics delegates exact coordinates and radius to data source`() = runTest {
        val customLatitude = 14.6500
        val customLongitude = 121.0350
        val customRadius = 10_000

        coEvery {
            remoteDataSource.fetchNearbyClinics(customLatitude, customLongitude, customRadius)
        } returns Result.success(emptyList())

        repository.fetchNearbyClinics(customLatitude, customLongitude, customRadius)

        coVerify(exactly = 1) {
            remoteDataSource.fetchNearbyClinics(customLatitude, customLongitude, customRadius)
        }
    }

    @Test
    fun `fetchNearbyClinics returns multiple clinics preserving order`() = runTest {
        val secondClinic = testClinic.copy(
            placeId = "place-2",
            name = "Metro Pet Animal Care",
            distanceMeters = 1700
        )

        coEvery {
            remoteDataSource.fetchNearbyClinics(testLatitude, testLongitude, testRadius)
        } returns Result.success(listOf(testClinic, secondClinic))

        val result = repository.fetchNearbyClinics(testLatitude, testLongitude, testRadius)

        assertTrue(result.isSuccess)
        val clinics = result.getOrNull()!!
        assertEquals(2, clinics.size)
        assertEquals("place-1", clinics[0].placeId)
        assertEquals("place-2", clinics[1].placeId)
    }
}