package com.thesis.fursight.core.network

import com.thesis.fursight.BuildConfig
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.storage


object SupabaseClient {


    val supabaseKey: String = BuildConfig.SUPABASE_ANON_KEY


    val supabaseUrl: String = BuildConfig.SUPABASE_URL


    val client = createSupabaseClient(
        supabaseUrl = supabaseUrl,
        supabaseKey = BuildConfig.SUPABASE_ANON_KEY
    ) {
        install(Auth)
        install(Postgrest)
        install(Storage)
    }


    val auth: Auth
        get() = client.auth


    val postgrest: Postgrest
        get() = client.postgrest


    val storage: Storage
        get() = client.storage
}
