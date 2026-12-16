package dev.keybar

import android.content.Intent
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.TextView
import dev.keybar.core.SettingsActivity

/** 設定画面。IME の有効化と選択を、共通の設定に足す */
class SetupActivity : SettingsActivity(R.drawable.ic_app) {
    private val imm by lazy { getSystemService(InputMethodManager::class.java) }
    private lateinit var enabledValue: TextView
    private lateinit var currentValue: TextView

    private val imeObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = showStatus()
    }

    override fun onStart() {
        super.onStart()
        for (name in listOf(Settings.Secure.DEFAULT_INPUT_METHOD, Settings.Secure.ENABLED_INPUT_METHODS))
            contentResolver.registerContentObserver(Settings.Secure.getUriFor(name), false, imeObserver)
    }

    override fun onStop() {
        contentResolver.unregisterContentObserver(imeObserver)
        super.onStop()
    }

    override fun keyboardCard() = card("Keyboard") {
        enabledValue = item("Enable KeyBar") { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }
        currentValue = item("Current keyboard") { imm.showInputMethodPicker() }
    }

    override fun showStatus() {
        val enabled = imm.enabledInputMethodList
        enabledValue.text = if (enabled.any { it.packageName == packageName }) "Enabled" else "Disabled"
        val currentId = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        currentValue.text = enabled.find { it.id == currentId }?.loadLabel(packageManager) ?: "Unknown"
    }
}
