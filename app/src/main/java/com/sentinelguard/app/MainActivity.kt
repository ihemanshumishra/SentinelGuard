package com.sentinelguard.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.sentinelguard.app.ui.SentinelGuardApp
import com.sentinelguard.app.ui.theme.SentinelGuardTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SentinelGuardTheme {
                SentinelGuardApp()
            }
        }
    }
}
