package dev.keybar.cover

import android.content.ComponentName
import android.content.Intent
import android.database.ContentObserver
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.TextView
import android.widget.Toast
import dev.keybar.core.SettingsActivity
import rikka.shizuku.Shizuku

/** 設定画面。ユーザー補助と Shizuku の状態、使うときを、共通の設定に足す */
class SetupActivity : SettingsActivity(R.drawable.ic_app) {
    private lateinit var serviceValue: TextView
    private lateinit var shizukuValue: TextView
    private lateinit var keyboardValue: TextView

    private val serviceObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = showStatus()
    }
    private val keyboardListener = ::showStatus

    /** 末尾のカードが、重なって出る本体に隠れないようにする */
    override val bottomSpace get() = 96

    override fun onCreate(savedInstanceState: Bundle?) {
        VirtualKeyboard.init(this)
        super.onCreate(savedInstanceState)
    }

    override fun onStart() {
        super.onStart()
        contentResolver.registerContentObserver(Settings.Secure.getUriFor(Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES), false, serviceObserver)
        VirtualKeyboard.addListener(keyboardListener)
    }

    override fun onStop() {
        VirtualKeyboard.removeListener(keyboardListener)
        contentResolver.unregisterContentObserver(serviceObserver)
        super.onStop()
    }

    override fun keyboardCard() = card("Keyboard") {
        serviceValue = item("Accessibility service") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        shizukuValue = item("Shizuku") { openShizuku() }
        keyboardValue = item("Virtual keyboard") { VirtualKeyboard.sync() }
        addView(choiceRow("Use when", Mode.entries.map { it.label }, Mode.load(context).ordinal) { Mode.save(context, Mode.entries[it]) }, spaced(12))
        addView(switch("Compact bar beside camera", CornerLayout.enabled(context)) { CornerLayout.save(context, it) }, spaced(8))
    }

    override fun showStatus() {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
            .split(":").any { ComponentName.unflattenFromString(it)?.packageName == packageName }
        serviceValue.text = if (enabled) "Enabled" else "Disabled"
        shizukuValue.text = when (VirtualKeyboard.shizuku) {
            VirtualKeyboard.Access.STOPPED -> "Not running"
            VirtualKeyboard.Access.NOT_ALLOWED -> "Tap to allow"
            VirtualKeyboard.Access.READY -> "Ready"
        }
        keyboardValue.text = when {
            VirtualKeyboard.connected && !VirtualKeyboard.screenKeyboardHidden -> "Connected (couldn't hide on-screen keyboard)"
            VirtualKeyboard.connected -> "Connected"
            VirtualKeyboard.error != null -> "Error: ${VirtualKeyboard.error}"
            else -> "Disconnected"
        }
    }

    /** 起動していれば許可を求め、起動していなければ Shizuku のアプリを開く */
    private fun openShizuku() {
        if (VirtualKeyboard.shizuku == VirtualKeyboard.Access.NOT_ALLOWED && !Shizuku.isPreV11() && !Shizuku.shouldShowRequestPermissionRationale()) {
            Shizuku.requestPermission(0)
            return
        }
        val app = packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
        if (app != null) startActivity(app) else Toast.makeText(this, "Shizuku is not installed", Toast.LENGTH_SHORT).show()
    }
}
