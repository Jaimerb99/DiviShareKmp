package com.jrb.divishare

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.jrb.divishare.platform.NoticeAlarm
import com.jrb.divishare.sync.NoticeNews

/** Without google-services.json there is no Firebase in the app, and it goes on asking by itself. */
class FirebaseAlarm(private val context: Context) : NoticeAlarm {
    override fun address(onResult: (String?) -> Unit) {
        if (FirebaseApp.getApps(context).isEmpty()) return onResult(null)
        FirebaseMessaging.getInstance().token.addOnCompleteListener { onResult(if (it.isSuccessful) it.result else null) }
    }
}

/** The message says nothing: what has happened is asked to our server (NoticeNews). */
class FirebaseNoticeService : FirebaseMessagingService() {
    override fun onMessageReceived(message: RemoteMessage) = NoticeNews.arrived(applicationContext)
    override fun onNewToken(token: String) = NoticeNews.addressChanged()
}
