package dev.keybar.cover

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.InputMethod
import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Rect
import android.graphics.Region
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.InputType
import android.view.Display
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import android.view.inputmethod.EditorInfo
import dev.keybar.core.Key
import dev.keybar.core.KeyOrder
import dev.keybar.core.KeyRows

/** いつ使うか。AUTO = 端末を閉じている間（カバー画面）だけ */
enum class Mode(val label: String) {
    AUTO("Closed"), ALWAYS("Always"), OFF("Off");

    companion object {
        const val KEY = "mode"
        fun prefs(context: Context): SharedPreferences = context.getSharedPreferences("cover", Context.MODE_PRIVATE)
        fun load(context: Context) = entries.find { it.name == prefs(context).getString(KEY, null) } ?: AUTO
        fun save(context: Context, mode: Mode) = prefs(context).edit().putString(KEY, mode.name).apply()
    }
}

/**
 * 端末を閉じている間、仮想キーボードをつないで標準キーボードを変換候補欄だけにし、KeyBar のボタンを重ねて出す。
 *
 * 編集操作は 1 ボタンにつき 1 つの方法だけで行い、入力先が対応していなくても別の方法は試さない。
 * 入力内容の保存・ログ出力・外部送信はしない。
 */
class CoverService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private val refresh = Runnable(::update)
    private val settled = Runnable(::update)
    private val hideBar = Runnable(::removeBar)
    private val displays by lazy { getSystemService(DisplayManager::class.java) }

    private var bar: Bar? = null
    private var lastConfig: Configuration? = null
    private var folded = false
    /** 手で文字を打つために、仮想キーボードを一時的に外しているか。開閉すると戻る */
    private var paused = false
    private var lastKeyboardTop: Int? = null
    /** 標準キーボードを自動で閉じた時刻。すぐ開き直すアプリと押し合いにならないように数える */
    private val closedAt = ArrayDeque<Long>()

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(id: Int) = scheduleUpdate()
        override fun onDisplayRemoved(id: Int) = scheduleUpdate()
        override fun onDisplayChanged(id: Int) = scheduleUpdate()
    }

    private val modeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        paused = false
        rebuildBar()
        scheduleUpdate()
    }

    /** 設定画面で並べ替えや非表示を変えたら、すぐ表示に反映する */
    private val orderListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> rebuildBar() }

    /** つながる前から標準キーボードが出ていたときも、つながった後に閉じられるように調べ直す */
    private val keyboardListener = ::scheduleUpdate

    override fun onServiceConnected() {
        lastConfig = Configuration(resources.configuration)
        VirtualKeyboard.init(this)
        VirtualKeyboard.addListener(keyboardListener)
        displays.registerDisplayListener(displayListener, handler)
        Mode.prefs(this).registerOnSharedPreferenceChangeListener(modeListener)
        KeyOrder.prefs(this).registerOnSharedPreferenceChangeListener(orderListener)
        scheduleUpdate()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) = scheduleUpdate()

    override fun onInterrupt() = Unit

    /** 明暗や文字の大きさが変わったら作り直す。仮想キーボードの接続でも呼ばれるので、それでは作り直さない */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val changed = lastConfig?.diff(newConfig) ?: 0
        lastConfig = Configuration(newConfig)
        if (changed and (ActivityInfo.CONFIG_UI_MODE or ActivityInfo.CONFIG_DENSITY or ActivityInfo.CONFIG_FONT_SCALE) != 0) rebuildBar()
        else bar?.layout?.applyStyle()
        scheduleUpdate()
    }

    override fun onDestroy() {
        displays.unregisterDisplayListener(displayListener)
        Mode.prefs(this).unregisterOnSharedPreferenceChangeListener(modeListener)
        KeyOrder.prefs(this).unregisterOnSharedPreferenceChangeListener(orderListener)
        handler.removeCallbacksAndMessages(null)
        removeBar()
        VirtualKeyboard.removeListener(keyboardListener)
        VirtualKeyboard.wanted = false
        super.onDestroy()
    }

    // ---- 開閉と表示 ----

    /** キーボードなどが動いている途中でも呼ばれるので、すぐ後と、落ち着いた後の 2 回調べる */
    private fun scheduleUpdate() {
        if (!handler.hasCallbacks(refresh)) handler.postDelayed(refresh, 100)
        handler.removeCallbacks(settled)
        handler.postDelayed(settled, 700)
    }

    private fun update() {
        updateFolded()
        val active = when (Mode.load(this)) {
            Mode.AUTO -> folded
            Mode.ALWAYS -> true
            Mode.OFF -> false
        }
        VirtualKeyboard.wanted = active && !paused

        val display = if (folded) coverDisplay() else focusedDisplay()
        val typing = inputMethod?.currentInputStarted == true && inputMethod?.currentInputConnection != null
        // 公開版の KeyBar が出ているときは、ボタンが二重にならないようにする
        if (active && typing && display?.state == Display.STATE_ON && keyboardWindow(display)?.root?.packageName != KEYBAR) {
            handler.removeCallbacks(hideBar)
            if (bar?.displayId != display.displayId) {
                removeBar()
                lastKeyboardTop = keyboardTop(display)
                bar = Bar(display).also { it.layout.keyboardTop = lastKeyboardTop; it.layout.show() }
                handler.postDelayed(settled, 200)
            } else moveToKeyboard(display)
        } else if (bar != null && !handler.hasCallbacks(hideBar)) {
            // 仮想キーボードの着脱で入力先がつながり直す間に、ちらつかないようにする
            handler.postDelayed(hideBar, 400)
        }
    }

    /**
     * メイン画面が点いていれば開いている、カバー画面だけが点いていれば閉じている。
     * 両方とも消えているとき（スリープ中）は分からないので、直前の状態を保つ。
     */
    private fun updateFolded() {
        val main = displays.getDisplay(Display.DEFAULT_DISPLAY)
        val now = when {
            main?.state == Display.STATE_ON -> isCoverShaped(main)   // 閉じるとカバー画面が既定の画面になる場合
            coverDisplay()?.state == Display.STATE_ON -> true
            else -> folded
        }
        if (now != folded) {
            folded = now
            paused = false
        }
    }

    /** いま操作しているアプリがある画面 */
    private fun focusedDisplay(): Display? {
        val all = windowsOnAllDisplays
        for (i in 0 until all.size())
            if (all.valueAt(i).any { it.isFocused && it.type == AccessibilityWindowInfo.TYPE_APPLICATION }) return displays.getDisplay(all.keyAt(i))
        return displays.getDisplay(Display.DEFAULT_DISPLAY)
    }

    private fun coverDisplay() = displays.displays.filter(::isCoverShaped).let { all -> all.find { it.state == Display.STATE_ON } ?: all.firstOrNull() }

    /** Flip のカバー画面はほぼ正方形。画面番号は機種や OS で変わりうるので使わない */
    private fun isCoverShaped(display: Display): Boolean {
        val width = display.mode.physicalWidth
        val height = display.mode.physicalHeight
        return maxOf(width, height) < minOf(width, height) * 1.3f
    }

    /** キーボードが動いている途中の位置には付いていかず、2 回続けて同じだったら動かす */
    private fun moveToKeyboard(display: Display) {
        val top = keyboardTop(display)
        if (top == lastKeyboardTop) {
            bar?.layout?.keyboardTop = top
            if (top != null) closeFullKeyboard(top)
        } else handler.postDelayed(settled, 200)
        lastKeyboardTop = top
    }

    /**
     * 仮想キーボードをつないでいても、標準キーボードが全部のキーを出すアプリがある（Spark など）。
     * 閉じても Aqua Voice のボタンと入力先は残るので、「戻る」で閉じる。候補欄だけのときは何もしない。
     * つないだ直後は標準キーボードが自分で引っ込む途中で、「戻る」がアプリに届いて終了させてしまうので、収まるまで待つ。
     */
    private fun closeFullKeyboard(top: Int) {
        if (paused || !VirtualKeyboard.settled) return
        val screen = bar?.layout?.screenHeight ?: return
        if (screen - top < screen * FULL_KEYBOARD) return
        val now = SystemClock.uptimeMillis()
        while (closedAt.isNotEmpty() && now - closedAt.first() > CLOSE_WINDOW_MS) closedAt.removeFirst()
        if (closedAt.size >= CLOSE_LIMIT || now - (closedAt.lastOrNull() ?: 0) < CLOSE_INTERVAL_MS) return
        closedAt += now
        performGlobalAction(GLOBAL_ACTION_BACK)
    }

    private fun keyboardWindow(display: Display) =
        windowsOnAllDisplays.get(display.displayId)?.find { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD }

    /** 標準キーボード、または変換候補欄の上端。画面の一部だけの小さなものは避けない */
    private fun keyboardTop(display: Display): Int? {
        val keyboard = keyboardWindow(display) ?: return null
        // 画面いっぱいの透明なウィンドウでも、タッチを受け取る範囲は見えている部分だけになる
        val area = Rect()
        val region = Region().also(keyboard::getRegionInScreen)
        if (region.isEmpty) keyboard.getBoundsInScreen(area) else region.getBounds(area)
        val screen = Region(0, 0, display.mode.physicalWidth, display.mode.physicalHeight).bounds
        return area.top.takeIf { area.top > 0 && area.top < maxOf(screen.width(), screen.height()) && area.width() > minOf(screen.width(), screen.height()) / 2 }
    }

    private fun removeBar() {
        handler.removeCallbacks(hideBar)
        bar?.close()
        bar = null
    }

    private fun rebuildBar() {
        val old = bar ?: return
        val display = displays.getDisplay(old.displayId)
        removeBar()
        if (display != null) bar = Bar(display).also {
            it.layout.keyboardTop = lastKeyboardTop
            it.rows.expanded = old.rows.expanded
            it.layout.show()
        }
    }

    // ---- ボタン ----

    private inner class Bar(display: Display) {
        val displayId = display.displayId
        private val context = createDisplayContext(display).createWindowContext(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, null)
        /** カメラ横の小さなバーにするか */
        private val corner = CornerLayout.enabled(context) && CornerLayout.fits(context)
        val rows: KeyRows = KeyRows(
            context,
            fixedMain = if (corner) CornerLayout.KEYS else null,
            press = ::press,
            openSettings = { openSettings(displayId) },
            onExpandLongPress = {
                // 手で打つときだけ標準キーボードを全部出す
                paused = !paused
                scheduleUpdate()
            },
            onExpandedChange = { layout.applyStyle() },
        )
        val layout: BarWindow = if (corner) CornerLayout(context, rows) else OverlayBar(context, rows)

        fun close() {
            rows.stopRepeat()
            layout.hide()
        }
    }

    private fun openSettings(displayId: Int) = startActivity(
        Intent(this, SetupActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        ActivityOptions.makeBasic().setLaunchDisplayId(displayId).toBundle(),
    )

    // ---- 操作 ----

    override fun onCreateInputMethod() = object : InputMethod(this) {
        // 長押し中に入力先が変わったら、別の欄を操作しないように止める
        override fun onStartInput(attribute: EditorInfo, restarting: Boolean) {
            if (!restarting) bar?.rows?.stopRepeat()
            scheduleUpdate()
        }

        override fun onFinishInput() {
            bar?.rows?.stopRepeat()
            scheduleUpdate()
        }
    }

    private fun press(key: Key) {
        val ic = inputMethod?.currentInputConnection ?: return
        when (key) {
            Key.LEFT -> if (!atEdge(ic, KeyEvent.KEYCODE_DPAD_LEFT)) sendKey(ic, KeyEvent.KEYCODE_DPAD_LEFT)
            Key.RIGHT -> if (!atEdge(ic, KeyEvent.KEYCODE_DPAD_RIGHT)) sendKey(ic, KeyEvent.KEYCODE_DPAD_RIGHT)
            Key.SEND -> ic.performEditorAction(EditorInfo.IME_ACTION_SEND)
            Key.NEWLINE -> ic.commitText("\n", 1, null)
            Key.SPACE -> ic.commitText(" ", 1, null)
            // 選択範囲や絵文字などの結合文字は、入力先の標準処理に任せる
            Key.BACKSPACE -> sendKey(ic, KeyEvent.KEYCODE_DEL)
            Key.UNDO -> ic.performContextMenuAction(android.R.id.undo)
            Key.REDO -> ic.performContextMenuAction(android.R.id.redo)
            Key.PASTE -> ic.performContextMenuAction(android.R.id.paste)
            Key.COPY -> ic.performContextMenuAction(android.R.id.copy)
            Key.CUT -> ic.performContextMenuAction(android.R.id.cut)
            Key.SELECT_ALL -> ic.performContextMenuAction(android.R.id.selectAll)
        }
    }

    /** InputMethodService.sendDownUpKeyEvents と同じ内容を送る */
    private fun sendKey(ic: InputMethod.AccessibilityInputConnection, code: Int) {
        val now = SystemClock.uptimeMillis()
        for (action in intArrayOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) ic.sendKeyEvent(
            KeyEvent(
                now, SystemClock.uptimeMillis(), action, code, 0, 0, KeyCharacterMap.VIRTUAL_KEYBOARD, 0,
                KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE,
            )
        )
    }

    /** 文章の端で矢印キーを送ると、隣のボタンなどへフォーカスが移ることがあるため、端では送らない */
    private fun atEdge(ic: InputMethod.AccessibilityInputConnection, code: Int): Boolean {
        // ターミナルなど文章を返さない入力先では判定できないので、そのまま送る
        if (inputMethod?.currentInputEditorInfo?.inputType == InputType.TYPE_NULL) return false
        val around = ic.getSurroundingText(1, 1, 0) ?: return false
        if (around.selectionStart != around.selectionEnd) return false
        return if (code == KeyEvent.KEYCODE_DPAD_LEFT) around.selectionStart == 0 else around.selectionEnd == around.text.length
    }

    private companion object {
        const val KEYBAR = "dev.keybar"
        /** 画面の下からこの割合より高ければ、候補欄ではなく全部のキーが出ているとみなす。カバー画面の下端のカメラ部分も含む */
        const val FULL_KEYBOARD = 0.45f
        const val CLOSE_LIMIT = 3
        const val CLOSE_WINDOW_MS = 5_000L
        const val CLOSE_INTERVAL_MS = 1_000L
    }
}
