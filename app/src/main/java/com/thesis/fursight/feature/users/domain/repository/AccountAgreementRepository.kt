package com.thesis.fursight.feature.users.domain.repository

internal const val CURRENT_TERMS_VERSION = 1
internal const val CURRENT_FURI_CONSENT_VERSION = 1

internal data class AccountAgreement(
    val termsVersion: Int,
    val furiConsentVersion: Int?,
    val automaticFuri: Boolean
) {
    val acceptedCurrentTerms get() = termsVersion == CURRENT_TERMS_VERSION
    val madeFuriChoice get() = furiConsentVersion == CURRENT_FURI_CONSENT_VERSION
    val allowsAutomaticFuri get() = acceptedCurrentTerms && madeFuriChoice && automaticFuri
}

internal interface AccountAgreementRepository {
    suspend fun load(): AccountAgreement?
    suspend fun acceptTerms(): AccountAgreement
    suspend fun saveFuriChoice(enabled: Boolean): AccountAgreement
}
