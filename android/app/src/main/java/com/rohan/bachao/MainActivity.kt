package com.rohan.bachao

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.rohan.bachao.auth.AuthViewModel
import com.rohan.bachao.ui.theme.BachaoTheme

class MainActivity : ComponentActivity() {
    private val authViewModel: AuthViewModel by viewModels { AuthViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BachaoTheme {
                BachaoApp(authViewModel)
            }
        }
    }
}
