package com.asmodeus.deusxread.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class DownloadReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_PAUSE = "com.asmodeus.deusxread.PAUSE_DOWNLOAD"
        const val ACTION_RESUME = "com.asmodeus.deusxread.RESUME_DOWNLOAD"
        const val ACTION_CANCEL = "com.asmodeus.deusxread.CANCEL_DOWNLOAD"
        
        var onPause: (() -> Unit)? = null
        var onResume: (() -> Unit)? = null
        var onCancel: (() -> Unit)? = null
    }

    override fun onReceive(context: Context?, intent: Intent?) {
        when (intent?.action) {
            ACTION_PAUSE -> onPause?.invoke()
            ACTION_RESUME -> onResume?.invoke()
            ACTION_CANCEL -> onCancel?.invoke()
        }
    }
}
