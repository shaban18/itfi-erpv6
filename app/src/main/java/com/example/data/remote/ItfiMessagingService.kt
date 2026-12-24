package com.example.data.remote

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Firebase Cloud Messaging (FCM) receiver.
 * Requires server-side FCM configuration & notification permission prompt on Android 13+
 * before live push delivery can activate; see docs/DEPLOYMENT.md.
 */
class ItfiMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.i("ItfiFCM", "FCM registration token refreshed (length=${token.length}).")
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        Log.i("ItfiFCM", "Received push message id=${message.messageId} title=${message.notification?.title}")
    }
}
