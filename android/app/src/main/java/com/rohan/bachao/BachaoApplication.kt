package com.rohan.bachao

import android.app.Application
import com.rohan.bachao.auth.AuthRepository
import com.rohan.bachao.auth.SessionStorage
import com.rohan.bachao.data.remote.createBachaoClient
import io.github.jan.supabase.auth.auth

class BachaoApplication : Application() {
    internal val authRepository by lazy {
        val storage = SessionStorage(this)
        createBachaoClient(storage)?.let { AuthRepository(it.auth, storage) }
    }
}
