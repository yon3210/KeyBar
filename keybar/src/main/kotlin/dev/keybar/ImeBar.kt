package dev.keybar

import android.annotation.SuppressLint
import android.content.Context
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.view.Gravity
import android.view.WindowInsets
import android.widget.FrameLayout
import dev.keybar.core.BarSettings
import dev.keybar.core.FloatingLayout
import dev.keybar.core.KeyRows

/**
 * キーボード本体（bar）を動かすための入れ物。
 *
 * IME のウィンドウは常に画面いっぱいの透明な領域にしておき、その中で bar だけを動かす。
 * 入力先の表示領域と、タッチを受け取る範囲は computeInsets でシステムに伝える。
 */
@SuppressLint("ViewConstructor")
class ImeBar(context: Context, rows: KeyRows) : FrameLayout(context) {
    private val bar = Bar(context, rows)
    private var dockedTop = 0

    init {
        addView(bar)
        setOnApplyWindowInsetsListener { _, insets ->
            if (Build.VERSION.SDK_INT >= 30) bar.setInsets(
                insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()).top,
                insets.getInsets(WindowInsets.Type.systemBars()).bottom,
            ) else @Suppress("DEPRECATION") bar.setInsets(insets.systemWindowInsetTop, insets.systemWindowInsetBottom)
            insets
        }
    }

    // 表示中に作り直したときは自動では余白が届かないので、取り付け時に要求する
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        requestApplyInsets()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val height = MeasureSpec.getSize(heightMeasureSpec)
        bar.setScreen(MeasureSpec.getSize(widthMeasureSpec), height)
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY))
    }

    fun applyStyle() = bar.applyStyle()

    /** 固定中は本体の上端まで、フローティング中は入力先を縮めない。どちらもタッチを受け取るのは本体の部分だけ */
    fun computeInsets(out: InputMethodService.Insets, windowHeight: Int) {
        val at = IntArray(2).also(::getLocationInWindow)
        // ドラッグ中も固定表示のときの値を保ち、入力先が何度も組み直されないようにする
        if (bar.atDock) dockedTop = at[1] + height - bar.height
        val top = if (bar.keepsDockedSpace) dockedTop else windowHeight
        out.contentTopInsets = top
        out.visibleTopInsets = top
        out.touchableInsets = InputMethodService.Insets.TOUCHABLE_INSETS_REGION
        val barTop = at[1] + bar.top + bar.translationY.toInt()
        val barLeft = at[0] + bar.left + bar.translationX.toInt()
        out.touchableRegion.set(
            barLeft.coerceAtLeast(at[0]), barTop, (barLeft + bar.width).coerceAtMost(at[0] + width), barTop + bar.height
        )
    }

    private class Bar(context: Context, rows: KeyRows) : FloatingLayout(context, rows) {
        val atDock get() = docked && !dragging
        val keepsDockedSpace get() = docked

        override val dockRange get() = 24
        // 固定表示では、標準の IME 切替ボタンなどが出る部分まで背景を伸ばす
        override val dockPadding get() = bottomInset

        fun setScreen(width: Int, height: Int) {
            if (width == screenWidth && height == screenHeight) return
            screenWidth = width
            screenHeight = height
            applyStyle()
        }

        fun setInsets(top: Int, bottom: Int) {
            topInset = top
            bottomInset = bottom
            applyStyle()
        }

        override fun applyStyle() {
            super.applyStyle()
            // 背景が透けるときに影を付けると、影が内側に透けて見えるので付けない
            elevation = if (!atDock && BarSettings.transparency(BarSettings.prefs(context)) == 0) 6 * resources.displayMetrics.density else 0f
        }

        override fun moveTo(x: Int, y: Int) {
            val old = layoutParams
            if (old.width != measuredWidth || old.height != measuredHeight)
                layoutParams = LayoutParams(measuredWidth, measuredHeight, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
            translationX = x.toFloat()
            translationY = -y.toFloat()
        }
    }
}
