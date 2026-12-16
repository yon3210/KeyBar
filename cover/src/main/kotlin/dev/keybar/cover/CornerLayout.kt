package dev.keybar.cover

import android.content.Context
import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import dev.keybar.core.BarSettings
import dev.keybar.core.Key
import dev.keybar.core.KeyButton
import dev.keybar.core.KeyRows
import dev.keybar.core.R as CoreR

/** 画面の下側にあるカメラ。カバー画面では右下にある */
fun bottomCameras(windowManager: WindowManager): List<Rect> {
    val metrics = windowManager.maximumWindowMetrics
    return metrics.windowInsets.displayCutout?.boundingRects.orEmpty().filter { it.top > metrics.bounds.height() / 2 }
}

/**
 * カメラの左の、アプリが使わない部分に固定する小さなバー。背景は付けず、アイコンだけを出す。
 * 残りのボタン（panel）は別のウィンドウで、開いている間だけカメラのすぐ上に出す。
 */
class CornerLayout(private val context: Context, rows: KeyRows) : BarWindow {
    private val keys = rows.main
    private val panel = rows.extra
    private val windowManager = context.getSystemService(WindowManager::class.java)
    private val keysWindow = Window(keys)
    private val panelWindow = Window(panel)
    private var shown = false

    init {
        for (i in 0 until keys.childCount) (keys.getChildAt(i) as KeyButton).useOnAnyBackground()
    }

    override val screenHeight get() = windowManager.maximumWindowMetrics.bounds.height()

    override var keyboardTop: Int? = null
        set(value) {
            if (field == value) return
            field = value
            if (shown) applyStyle()
        }

    override fun show() {
        shown = true
        applyStyle()
    }

    override fun hide() {
        shown = false
        keysWindow.remove()
        panelWindow.remove()
    }

    override fun applyStyle() {
        if (!shown) return
        val screen = windowManager.maximumWindowMetrics.bounds
        val camera = bottomCameras(windowManager).reduceOrNull { a, b -> Rect(a).apply { union(b) } } ?: return hide()
        val background = BarSettings.transparency(BarSettings.prefs(context)).let { 255 * (100 - it) / 100 }

        // 下端の「ホームに戻る」操作の線にはかからない高さにする
        sizeKeys(keys)
        // 間隔は開いた行と同じにして、画面の左端とフラッシュの間の中央に置く
        val width = screen.width() * keys.childCount / COLUMNS
        val flash = camera.left + dp(FLASH_DP)
        keysWindow.place(((flash - width) / 2).coerceAtLeast(0), camera.top + dp(TOP_DP), width, dp(KEY_DP))

        if (panel.visibility == View.VISIBLE) {
            panel.background = ColorDrawable(context.getColor(CoreR.color.bar)).apply { alpha = background }
            sizeKeys(panel)
            panel.weightSum = maxOf(panel.childCount, COLUMNS).toFloat()   // ボタンを隠しても列の幅を変えない
            val height = dp(KEY_DP)
            val bottom = minOf(camera.top, keyboardTop ?: camera.top)
            panelWindow.place(0, (bottom - height).coerceAtLeast(0), screen.width(), height)
        } else panelWindow.remove()
    }

    private fun sizeKeys(row: LinearLayout) {
        for (i in 0 until row.childCount) (row.getChildAt(i) as KeyButton).let { key ->
            key.layoutParams = LinearLayout.LayoutParams(0, dp(KEY_DP), 1f)
            key.setIconSize(dp(ICON_DP))
        }
    }

    private fun dp(value: Int) = (value * context.resources.displayMetrics.density).toInt()

    private inner class Window(private val view: View) {
        private var added = false
        private val params = overlayParams(Gravity.TOP or Gravity.LEFT)

        fun place(x: Int, y: Int, width: Int, height: Int) {
            params.x = x
            params.y = y
            params.width = width
            params.height = height
            if (added) windowManager.updateViewLayout(view, params) else windowManager.addView(view, params)
            added = true
        }

        fun remove() {
            if (added) windowManager.removeViewImmediate(view)
            added = false
        }
    }

    companion object {
        private const val KEY_DP = 40
        private const val ICON_DP = 20
        private const val COLUMNS = 10
        /** カメラ部分の左端からフラッシュの左端まで。端末からは取れないので、Z Flip7 の実機の画像から決めた */
        private const val FLASH_DP = 11
        // アプリの下端と「ホームに戻る」の線の間
        private const val TOP_DP = 10
        private const val MIN_WIDTH_DP = 140
        private const val PREF = "corner"

        /** 小さなバーに出すボタン。右端に「…」が付く */
        val KEYS = listOf(Key.SEND, Key.NEWLINE, Key.BACKSPACE)

        fun enabled(context: Context) = Mode.prefs(context).getBoolean(PREF, true)

        fun save(context: Context, enabled: Boolean) = Mode.prefs(context).edit().putBoolean(PREF, enabled).apply()

        /** カメラの左に、小さなバーを置ける空きがあるか */
        fun fits(context: Context): Boolean {
            val left = bottomCameras(context.getSystemService(WindowManager::class.java)).minOfOrNull { it.left } ?: return false
            return left >= MIN_WIDTH_DP * context.resources.displayMetrics.density
        }
    }
}
