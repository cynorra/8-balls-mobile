package com.rork.ballsurge.ui.components

import android.app.Activity
import java.lang.ref.WeakReference

object CurrentActivity {
    @Volatile
    private var ref: WeakReference<Activity>? = null

    fun set(activity: Activity?) {
        ref = activity?.let { WeakReference(it) }
    }

    fun get(): Activity? = ref?.get()
}
