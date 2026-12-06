package com.nuvio.tv.core.launcher

import android.content.Context
import android.view.KeyEvent

/** The remote's standard "all apps" key opens the launcher's Apps page. Other buttons are set up in Button Mapper. */
object AppsKeyStore {
    private const val PREFS = "apps_key"
    private const val KEY = "key_code"

    fun matches(context: Context, keyCode: Int): Boolean {
        val custom = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY, -1)
        return if (custom > 0) keyCode == custom else keyCode == KeyEvent.KEYCODE_ALL_APPS
    }

    fun set(context: Context, keyCode: Int): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_HOME) return false
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY, keyCode).apply()
        return true
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }
}
