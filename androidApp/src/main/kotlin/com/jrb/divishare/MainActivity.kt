package com.jrb.divishare

import android.app.NotificationManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.jrb.divishare.platform.AppLinks
import com.jrb.divishare.platform.OpenedWith
import com.jrb.divishare.sync.NoticeSettings

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Turning the phone starts it again with the same address: it has already been attended
        if (savedInstanceState == null) opened(intent)
        setContent { App() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        opened(intent)
    }

    override fun onStart() {
        super.onStart()
        NoticeSettings.isAppInFront = true
        // What they said is here
        getSystemService(NotificationManager::class.java).cancelAll()
    }

    override fun onStop() {
        NoticeSettings.isAppInFront = false
        super.onStop()
    }

    private fun opened(intent: Intent?) {
        val address = intent?.dataString ?: return
        OpenedWith.received(address)
        AppLinks.open(address)
    }
}
