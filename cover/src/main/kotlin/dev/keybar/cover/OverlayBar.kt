package dev.keybar.cover

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import dev.keybar.core.FloatingLayout
import dev.keybar.core.KeyRows

/** CoverService から見た、ボタンを出すウィンドウ */
interface BarWindow {
    /** 出ているキーボードの上端（画面の座標）。なければ null */
    var keyboardTop: Int?
    val screenHeight: Int
    fun applyStyle()
    fun show()
    fun hide()
}

/** 他のアプリの上に重ねて出すウィンドウの設定。大きさと位置は出す側が入れる */
fun overlayParams(gravity: Int) = WindowManager.LayoutParams(
    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
    // 入力欄のフォーカスを奪わない。本体の外のタッチはそのまま下のアプリに届く
    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
    PixelFormat.TRANSLUCENT,
).apply {
    this.gravity = gravity
    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
    fitInsetsTypes = 0
    windowAnimations = 0
    title = "KeyBar Cover"
}

/**
 * キーボード本体を、大きさどおりの小さなオーバーレイのウィンドウとして表示し、ウィンドウごと動かす。
 *
 * 固定表示は、画面の下端か、出ているキーボード（変換候補欄）のすぐ上に付く。フローティング中は候補欄の上にも重ねられる。
 */
@SuppressLint("ViewConstructor")
class OverlayBar(context: Context, rows: KeyRows) : FloatingLayout(context, rows), BarWindow {
    private val windowManager = context.getSystemService(WindowManager::class.java)
    private val params = overlayParams(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
    private var shown = false

    override val dockRange get() = 16

    override var keyboardTop: Int? = null
        set(value) {
            if (field == value) return
            field = value
            if (shown) applyStyle()
        }

    override fun show() {
        if (shown) return
        applyStyle()
        windowManager.addView(this, params)
        shown = true
    }

    override fun hide() {
        if (!shown) return
        shown = false
        windowManager.removeViewImmediate(this)
    }

    override fun applyStyle() {
        readScreen()
        super.applyStyle()
    }

    private fun readScreen() {
        val metrics = windowManager.maximumWindowMetrics
        screenWidth = metrics.bounds.width()
        screenHeight = metrics.bounds.height()
        val bars = metrics.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars())
        val cameras = metrics.windowInsets.displayCutout?.boundingRects.orEmpty()
        topInset = maxOf(bars.top, cameras.filter { it.bottom < screenHeight / 2 }.maxOfOrNull { it.bottom } ?: 0)
        bottomInset = bars.bottom
        // 画面幅いっぱいの固定表示は、カバー画面の下側にあるカメラも避ける
        val cameraTop = bottomCameras(windowManager).minOfOrNull { it.top } ?: screenHeight
        dockInset = maxOf(screenHeight - cameraTop, keyboardTop?.let { screenHeight - it } ?: bottomInset)
    }

    /** 大きさと位置をまとめてウィンドウに伝える。別々に変えると、展開したときに一瞬ずれて見える */
    override fun moveTo(x: Int, y: Int) {
        params.width = measuredWidth
        params.height = measuredHeight
        params.x = x
        params.y = y
        if (shown) windowManager.updateViewLayout(this, params)
    }
}
