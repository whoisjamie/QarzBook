package uz.neopulsar.qarzbook.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

/** Finds the hosting activity of the current composition context. */
fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
