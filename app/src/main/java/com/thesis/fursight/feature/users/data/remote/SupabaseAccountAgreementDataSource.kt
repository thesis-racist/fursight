package com.thesis.fursight.feature.users.data.remote

import com.thesis.fursight.feature.users.data.local.UserPreferencesStore
import com.thesis.fursight.feature.users.domain.repository.AccountAgreement
import com.thesis.fursight.feature.users.domain.repository.AccountAgreementRepository
import com.thesis.fursight.feature.users.domain.repository.CURRENT_FURI_CONSENT_VERSION
import com.thesis.fursight.feature.users.domain.repository.CURRENT_TERMS_VERSION
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.postgrest.Postgrest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.IOException

internal class SupabaseAccountAgreementDataSource(
    private val auth: Auth,
    private val postgrest: Postgrest,
    private val preferences: UserPreferencesStore
) : AccountAgreementRepository {
    override suspend fun load(): AccountAgreement? {
        val userId = checkNotNull(auth.currentUserOrNull()).id
        val agreement = try {
            postgrest.from("account_agreements").select {
                filter { eq("user_id", userId) }
            }.decodeList<AgreementRow>().singleOrNull()?.toAgreement()
        } catch (error: HttpRequestException) {
            return preferences.cachedAgreement(userId) ?: throw error
        }
        cache(userId, agreement)
        return agreement
    }

    override suspend fun acceptTerms(): AccountAgreement = save(buildJsonObject {
        put("p_terms_version", CURRENT_TERMS_VERSION)
    })

    override suspend fun saveFuriChoice(enabled: Boolean): AccountAgreement = save(buildJsonObject {
        put("p_furi_consent_version", CURRENT_FURI_CONSENT_VERSION)
        put("p_automatic_furi", enabled)
    })

    private suspend fun save(parameters: JsonObject): AccountAgreement {
        val userId = checkNotNull(auth.currentUserOrNull()).id
        val agreement = postgrest.rpc("save_account_agreement", parameters).decodeAs<AgreementRow>().toAgreement()
        cache(userId, agreement)
        return agreement
    }

    private suspend fun cache(userId: String, agreement: AccountAgreement?) {
        try {
            preferences.cacheAgreement(userId, agreement)
        } catch (_: IOException) {
            // The account row is authoritative. An unavailable device cache affects offline access only.
        }
    }

    @Serializable
    private data class AgreementRow(
        @SerialName("terms_version") val termsVersion: Int,
        @SerialName("furi_consent_version") val furiConsentVersion: Int? = null,
        @SerialName("automatic_furi") val automaticFuri: Boolean
    ) {
        fun toAgreement() = AccountAgreement(termsVersion, furiConsentVersion, automaticFuri)
    }
}
