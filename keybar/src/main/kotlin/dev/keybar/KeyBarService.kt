package dev.keybar

import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.WindowInsetsController
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import dev.keybar.core.Key
import dev.keybar.core.KeyOrder
import dev.keybar.core.KeyRows

/**
 * 音声入力と併用する、1 列（展開時 2 列）の補助キーボード。
 *
 * 編集操作は Android 標準 API だけで行い、入力先が対応していなくても別の方法は試さない。
 * 入力内容の保存・ログ出力・外部送信はしない。
 */
class KeyBarService : InputMethodService() {
    private var rows: KeyRows? = null
    private var bar: ImeBar? = null

    /** 設定画面で並べ替えや非表示を変えたら、すぐ表示に反映する */
    private val orderListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        rows?.let { old ->
            setInputView(onCreateInputView())
            rows?.expanded = old.expanded
        }
    }

    override fun onCreate() {
        super.onCreate()
        KeyOrder.prefs(this).registerOnSharedPreferenceChangeListener(orderListener)
    }

    // ---- 表示 ----

    override fun onCreateInputView(): View {
        rows?.stopRepeat()
        // 本体は下端を基準に置かれるので、上の列を出し入れしても常時表示の列は動かない
        val rows = KeyRows(
            this,
            press = ::press,
            openSettings = ::openSettings,
            onExpandLongPress = { getSystemService(InputMethodManager::class.java).showInputMethodPicker() },
            onExpandedChange = { bar?.applyStyle() },
        )
        this.rows = rows
        useReadableNavigationIcons()
        return ImeBar(this, rows).also { bar = it }
    }

    private fun openSettings() = startActivity(Intent(this, SetupActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    /** 下に出る標準の IME 切替ボタンなどを、明るい背景でも見えるようにする */
    private fun useReadableNavigationIcons() {
        if (Build.VERSION.SDK_INT < 30) return
        val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        val light = WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
        window.window?.insetsController?.setSystemBarsAppearance(if (night) 0 else light, light)
    }

    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        bar?.takeIf { it.isAttachedToWindow }?.computeInsets(outInsets, window.window!!.decorView.height)
    }

    /** 横画面でも入力先を隠さない */
    override fun onEvaluateFullscreenMode() = false

    /** 物理キーボードがつながっていても表示する */
    override fun onEvaluateInputViewShown(): Boolean {
        super.onEvaluateInputViewShown()
        return true
    }

    // 長押し中に入力先が変わったら、別の欄を操作しないように止める
    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        if (!restarting) rows?.stopRepeat()
    }

    override fun onWindowHidden() {
        rows?.stopRepeat()
        rows?.expanded = false
        super.onWindowHidden()
    }

    override fun onDestroy() {
        KeyOrder.prefs(this).unregisterOnSharedPreferenceChangeListener(orderListener)
        rows?.stopRepeat()
        super.onDestroy()
    }

    // ---- 操作 ----

    private fun press(key: Key) {
        val ic = currentInputConnection ?: return
        when (key) {
            Key.LEFT -> moveCursor(ic, KeyEvent.KEYCODE_DPAD_LEFT)
            Key.RIGHT -> moveCursor(ic, KeyEvent.KEYCODE_DPAD_RIGHT)
            Key.SEND -> ic.performEditorAction(EditorInfo.IME_ACTION_SEND)
            Key.NEWLINE -> ic.commitText("\n", 1)
            Key.SPACE -> ic.commitText(" ", 1)
            // 選択範囲や絵文字などの結合文字は、入力先の標準処理に任せる
            Key.BACKSPACE -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
            Key.UNDO -> ic.performContextMenuAction(android.R.id.undo)
            Key.REDO -> ic.performContextMenuAction(android.R.id.redo)
            Key.PASTE -> ic.performContextMenuAction(android.R.id.paste)
            Key.COPY -> ic.performContextMenuAction(android.R.id.copy)
            Key.CUT -> ic.performContextMenuAction(android.R.id.cut)
            Key.SELECT_ALL -> ic.performContextMenuAction(android.R.id.selectAll)
        }
    }

    /** 文章の端で矢印キーを送ると、隣のボタンなどへフォーカスが移ることがあるため、端では送らない */
    private fun moveCursor(ic: InputConnection, code: Int) {
        if (!atEdge(ic, code)) sendDownUpKeyEvents(code)
    }

    private fun atEdge(ic: InputConnection, code: Int): Boolean {
        // ターミナルなど文章を返さない入力先では判定できないので、そのまま送る
        if (currentInputEditorInfo?.inputType == InputType.TYPE_NULL) return false
        val next = if (code == KeyEvent.KEYCODE_DPAD_LEFT) ic.getTextBeforeCursor(1, 0) else ic.getTextAfterCursor(1, 0)
        return next != null && next.isEmpty() && ic.getSelectedText(0).isNullOrEmpty()
    }
}
