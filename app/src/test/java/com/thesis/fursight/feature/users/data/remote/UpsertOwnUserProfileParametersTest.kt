package com.thesis.fursight.feature.users.data.remote

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class UpsertOwnUserProfileParametersTest {
    @Test
    fun `should serialize only editable profile fields`() {
        val parameters = UpsertOwnUserProfileParameters(
            displayName = "FurSight User",
            avatarUrl = "https://example.test/avatar.jpg"
        )

        val json = Json.encodeToJsonElement(
            UpsertOwnUserProfileParameters.serializer(),
            parameters
        ).jsonObject

        assertEquals(
            setOf("p_display_name", "p_avatar_url"),
            json.keys
        )
        assertEquals(
            "FurSight User",
            json.getValue("p_display_name").jsonPrimitive.content
        )
        assertEquals(
            "https://example.test/avatar.jpg",
            json.getValue("p_avatar_url").jsonPrimitive.content
        )
        assertFalse("id" in json)
        assertFalse("email" in json)
        assertFalse("auth_provider" in json)
    }

    @Test
    fun `should preserve nullable editable fields`() {
        val parameters = UpsertOwnUserProfileParameters(
            displayName = null,
            avatarUrl = null
        )

        val json = Json.encodeToJsonElement(
            UpsertOwnUserProfileParameters.serializer(),
            parameters
        ).jsonObject

        assertEquals(
            setOf("p_display_name", "p_avatar_url"),
            json.keys
        )
        assertNull(
            json.getValue("p_display_name").jsonPrimitive.contentOrNull
        )
        assertNull(
            json.getValue("p_avatar_url").jsonPrimitive.contentOrNull
        )
    }
}
