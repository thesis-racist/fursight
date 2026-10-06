package com.thesis.fursight.di

import com.thesis.fursight.feature.chatbot.di.PHI_CLIENT
import com.thesis.fursight.feature.chatbot.di.chatbotModule
import com.thesis.fursight.feature.users.di.ACCOUNT_DELETION_CLIENT
import com.thesis.fursight.feature.users.di.userModule
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Before
import org.junit.Test
import org.koin.core.Koin
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin

/**
 * `chatbotModule` and `userModule` each register an `OkHttpClient` with a very
 * different read timeout (135s for Phi vs 30s for account deletion). Koin keeps
 * a single winner per key, and for an unqualified duplicate the later module
 * wins — so registering either client without its qualifier silently shortens
 * Phi's timeout and makes slow AI responses fail. This locks in both
 * qualifiers and asserts they resolve to genuinely distinct instances.
 */
class HttpClientQualifiersTest {

    private lateinit var koin: Koin

    @Before
    fun setUp() {
        stopKoin()
        koin = startKoin { modules(chatbotModule, userModule) }.koin
    }

    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun `phi client keeps its long read timeout`() {
        assertEquals(135, koin.get<OkHttpClient>(PHI_CLIENT).readTimeoutMillis / 1000)
    }

    @Test
    fun `account deletion client keeps its short read timeout`() {
        assertEquals(30, koin.get<OkHttpClient>(ACCOUNT_DELETION_CLIENT).readTimeoutMillis / 1000)
    }

    @Test
    fun `phi and account deletion clients are distinct instances`() {
        assertNotSame(
            koin.get<OkHttpClient>(PHI_CLIENT),
            koin.get<OkHttpClient>(ACCOUNT_DELETION_CLIENT)
        )
    }
}