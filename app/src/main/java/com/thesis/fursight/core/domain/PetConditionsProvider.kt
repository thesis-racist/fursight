package com.thesis.fursight.core.domain

/** One active special condition, as other features show it (for example on the pet profile). */
data class ActiveConditionSummary(
    val name: String,
    val isAllergy: Boolean,
    val isSevere: Boolean,
    val avoid: String
)

/**
 * Read-only access to a pet's active special conditions for features outside pets. The pets
 * feature owns the data and implements this; callers never touch its repository directly.
 */
interface PetConditionsProvider {
    suspend fun activeConditions(petId: String): Result<List<ActiveConditionSummary>>
}
