package com.thesis.fursight.core.network

import com.thesis.fursight.BuildConfig
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.storage

/**
 * Singleton object that provides a single, shared instance of the Supabase client.
 * This follows the singleton pattern to ensure all parts of the app use the same
 * authenticated session and connection pool.
 *
 * The client is initialized lazily with the Supabase URL and anon key from BuildConfig,
 * and includes the Auth module for user authentication operations.
 */
object SupabaseClient {

    /**
     * The Supabase anon key used for API authentication.
     */
    val supabaseKey: String = BuildConfig.SUPABASE_ANON_KEY

    /**
     * The Supabase URL used for API calls.
     */
    val supabaseUrl: String = BuildConfig.SUPABASE_URL

    /**
     * The lazily-initialized Supabase client instance.
     * Configured with the project's URL, anon key, and Auth module.
     * This client handles all communication with the Supabase backend.
     */
    val client = createSupabaseClient(
        supabaseUrl = supabaseUrl,
        supabaseKey = BuildConfig.SUPABASE_ANON_KEY
    ) {
        install(Auth)
        install(Postgrest)
        install(Storage)
    }

    /**
     * The Auth module from the Supabase client.
     * Provides access to authentication operations like signIn, signUp, and signOut.
     */
    val auth: Auth
        get() = client.auth

    /**
     * The Postgrest module from the Supabase client.
     * Provides access to database operations for user profiles and other tables.
     */
    val postgrest: Postgrest
        get() = client.postgrest

    /**
     * The Storage module from the Supabase client.
     * Provides access to file storage for avatar uploads.
     */
    val storage: Storage
        get() = client.storage
}
