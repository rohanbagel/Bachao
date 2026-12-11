package com.rohan.bachao.data.remote

import com.rohan.bachao.BuildConfig
import com.rohan.bachao.auth.SessionStorage
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.ktor.client.engine.okhttp.OkHttp

internal fun createBachaoClient(sessionStorage: SessionStorage): SupabaseClient? {
    if (BuildConfig.SUPABASE_URL.isBlank() || BuildConfig.SUPABASE_PUBLISHABLE_KEY.isBlank()) {
        return null
    }

    return createSupabaseClient(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_PUBLISHABLE_KEY) {
        httpEngine = OkHttp.create()
        install(Auth) {
            sessionManager = sessionStorage
        }
    }
}
