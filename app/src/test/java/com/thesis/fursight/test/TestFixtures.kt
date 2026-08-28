package com.thesis.fursight.test

import com.thesis.fursight.feature.users.domain.model.AuthProvider
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.feature.users.domain.model.UserProfile
import java.time.LocalDate

fun testPet(
    id: String = "pet-1",
    name: String = "Milo",
    species: Species = Species.DOG
): Pet = Pet(
    id = id,
    species = species,
    name = name,
    breed = "Mixed",
    sex = "Male",
    birthDateMillis = 1_600_000_000_000L,
    weightKg = 8.5,
    vaccinated = true,
    imageUri = null
)

fun testLog(
    id: String = "log-1",
    petId: String = "pet-1",
    date: LocalDate = LocalDate.of(2026, 1, 2),
    type: LogType = LogType.APPETITE,
    categoryCode: String? = "NORMAL",
    numericValue: Double? = 3.0,
    unit: String? = null,
    note: String = "Normal",
    createdAtMillis: Long = 100L
): LogEntry = LogEntry(
    id = id,
    petId = petId,
    date = date,
    type = type,
    categoryCode = categoryCode,
    numericValue = numericValue,
    unit = unit,
    note = note,
    createdAtMillis = createdAtMillis
)

fun testProfile(
    id: String = "user-1",
    displayName: String? = "Tristan",
    email: String? = "tristan@example.com",
    provider: AuthProvider = AuthProvider.EMAIL
): UserProfile = UserProfile(
    id = id,
    displayName = displayName,
    avatarUrl = null,
    email = email,
    authProvider = provider
)
