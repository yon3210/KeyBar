package dev.keybar.core

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout

/**
 * 設定どおりに並べたボタンの列。main は常時表示、extra は「…」で開く追加の列。
 *
 * 押されたときの操作はアプリごとに違うので、外から渡す。ボタンの大きさは、並べる側が決める。
 * fixedMain を渡すと、main をそのボタンに固定し、残りをすべて extra に入れる。
 */
class KeyRows(
    private val context: Context,
    fixedMain: List<Key>? = null,
    private val press: (Key) -> Unit,
    openSettings: () -> Unit,
    onExpandLongPress: () -> Unit,
    private val onExpandedChange: () -> Unit,
) {
    private val handler = Handler(Looper.getMainLooper())
    private var repeating: Runnable? = null
    private val expandKey = button(R.drawable.ic_ellipsis, R.string.expand) { expanded = !expanded }.apply {
        setOnLongClickListener { onExpandLongPress(); true }
    }
    val main: LinearLayout
    val extra: LinearLayout

    init {
        val order = KeyOrder.load(context)
        val hidden = KeyOrder.hidden(context)
        val mainKeys = fixedMain ?: (order.take(KeyOrder.ROW) - hidden)
        val extraKeys = (if (fixedMain != null) order - fixedMain.toSet() else order.drop(KeyOrder.ROW)) - hidden
        main = row(mainKeys.map(::keyButton) + expandKey)
        extra = row(extraKeys.map(::keyButton) + button(R.drawable.ic_settings, R.string.settings, openSettings))
        extra.visibility = View.GONE
    }

    var expanded: Boolean
        get() = extra.visibility == View.VISIBLE
        set(value) {
            extra.visibility = if (value) View.VISIBLE else View.GONE
            expandKey.contentDescription = context.getString(if (value) R.string.collapse else R.string.expand)
            onExpandedChange()
        }

    private fun row(buttons: List<View>) = LinearLayout(context).apply { buttons.forEach(::addView) }

    private fun keyButton(key: Key) = button(key.icon, key.label) { press(key) }.apply {
        if (key in REPEATING) repeatWhilePressed { press(key) }
    }

    private fun button(icon: Int, label: Int, action: () -> Unit) = KeyButton(context, icon).apply {
        contentDescription = context.getString(label)
        setOnClickListener { action() }
    }

    /** 押した瞬間に 1 回、押し続けると連続で実行する */
    @SuppressLint("ClickableViewAccessibility")   // TalkBack からの操作は OnClickListener が受ける
    private fun KeyButton.repeatWhilePressed(action: () -> Unit) = setOnTouchListener { v, e ->
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                v.drawableHotspotChanged(e.x, e.y)
                v.isPressed = true
                startRepeat(action)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                v.isPressed = false
                stopRepeat()
            }
        }
        true
    }

    private fun startRepeat(action: () -> Unit) {
        stopRepeat()
        action()
        repeating = object : Runnable {
            override fun run() {
                action()
                handler.postDelayed(this, REPEAT_INTERVAL_MS)
            }
        }.also { handler.postDelayed(it, REPEAT_DELAY_MS) }
    }

    /** 長押しの途中で入力先が変わったときなどに、外からも止める */
    fun stopRepeat() {
        repeating?.let(handler::removeCallbacks)
        repeating = null
    }

    private companion object {
        val REPEATING = setOf(Key.LEFT, Key.RIGHT, Key.BACKSPACE)
        const val REPEAT_DELAY_MS = 400L
        const val REPEAT_INTERVAL_MS = 50L
    }
}

/** アイコンだけのボタン */
@SuppressLint("ViewConstructor", "AppCompatCustomView")
class KeyButton(context: Context, icon: Int) : ImageButton(context) {
    private var hasShadow = false
    private var shadow: Bitmap? = null
    private val shadowAt = IntArray(2)

    init {
        setImageDrawable(LayerDrawable(arrayOf(context.getDrawable(icon))))   // 大きさを後から変えられるようにする
        imageTintList = ColorStateList.valueOf(context.getColor(R.color.icon))
        scaleType = ScaleType.CENTER
        setBackgroundResource(R.drawable.key_bg)
        isFocusable = false   // 物理キーボードがつながっている間、選択中の色が付かないようにする
    }

    fun setIconSize(size: Int) {
        val icon = drawable as LayerDrawable
        if (icon.getLayerWidth(0) == size) return
        icon.setLayerSize(0, size, size)
        // ImageView は画像の大きさを覚えているので、入れ直して読み直させる
        setImageDrawable(null)
        setImageDrawable(icon)
        shadow = null
    }

    /** 背景なしで、どんな画面の上にも置けるようにする。ぼかした影は黒い画面では見えず、明るい画面でだけ白いアイコンを見分けられるようにする */
    fun useOnAnyBackground() {
        imageTintList = ColorStateList.valueOf(Color.WHITE)
        (background as? RippleDrawable)?.setColor(ColorStateList.valueOf(0x55888888))
        hasShadow = true
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        shadow = null
    }

    override fun onDraw(canvas: Canvas) {
        if (hasShadow) {
            val blurred = shadow ?: createShadow().also { shadow = it }
            // 線が細く、ぼかすと薄くなるので、重ねて濃くする
            repeat(2) { canvas.drawBitmap(blurred, shadowAt[0].toFloat(), shadowAt[1] + dp(SHADOW_DROP_DP), SHADOW_PAINT) }
        }
        super.onDraw(canvas)
    }

    /** アイコンの形をぼかしたもの */
    private fun createShadow(): Bitmap {
        val icon = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        super.onDraw(Canvas(icon))
        val blur = Paint().apply { maskFilter = BlurMaskFilter(dp(SHADOW_BLUR_DP), BlurMaskFilter.Blur.NORMAL) }
        return icon.extractAlpha(blur, shadowAt)
    }

    private fun dp(value: Float) = value * resources.displayMetrics.density

    private companion object {
        const val SHADOW_BLUR_DP = 2.5f
        const val SHADOW_DROP_DP = 0.5f
        val SHADOW_PAINT = Paint().apply { color = Color.BLACK }
    }
}
