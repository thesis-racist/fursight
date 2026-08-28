package com.thesis.fursight.core.network

import android.content.Context
import com.thesis.fursight.BuildConfig
import com.thesis.fursight.feature.auth.data.local.SessionStore
import io.github.jan.supabase.SupabaseClient as SupabaseKtClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemoryCodeVerifierCache
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.storage

object SupabaseClient {
    val supabaseKey: String = BuildConfig.SUPABASE_ANON_KEY
    val supabaseUrl: String = BuildConfig.SUPABASE_URL

    private lateinit var secureSessionStore: SessionStore
    private lateinit var supabaseClient: SupabaseKtClient

    fun initialize(context: Context) {
        if (::supabaseClient.isInitialized) return

        secureSessionStore = SessionStore(
            context = context.applicationContext,
            supabaseUrl = supabaseUrl
        )

        supabaseClient = createSupabaseClient(
            supabaseUrl = supabaseUrl,
            supabaseKey = supabaseKey
        ) {
            install(Auth) {
                alwaysAutoRefresh = true
                autoLoadFromStorage = false
                autoSaveToStorage = true
                enableLifecycleCallbacks = true
                sessionManager = secureSessionStore
                codeVerifierCache = MemoryCodeVerifierCache()
            }
            install(Postgrest)
            install(Storage)
        }
    }

    val client: SupabaseKtClient
        get() {
            check(::supabaseClient.isInitialized) {
                "SupabaseClient.initialize(context) must be called before use."
            }
            return supabaseClient
        }

    val sessionStore: SessionStore
        get() {
            check(::secureSessionStore.isInitialized) {
                "SupabaseClient.initialize(context) must be called before use."
            }
            return secureSessionStore
        }

    val auth: Auth
        get() = client.auth

    val postgrest: Postgrest
        get() = client.postgrest

    val storage: Storage
        get() = client.storage
}
