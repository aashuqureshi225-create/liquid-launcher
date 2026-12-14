package com.example.liquidlauncher

import android.service.notification.NotificationListenerService

// Empty on purpose: having this service enabled gives the launcher
// permission to read the active media session (song title, play/pause).
class MediaListener : NotificationListenerService()
