package dev.keybar.core

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import kotlin.math.abs
import kotlin.math.hypot

/**
 * キーボード本体。見た目、大きさ、位置の計算とドラッグを受け持つ。画面への出し方はアプリごとに違うので、継承して moveTo を実装する。
 *
 * 固定表示は常に横。フローティング中は設定により、横（左から右）または縦（上から下）に並べる。
 */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
abstract class FloatingLayout(context: Context, rows: KeyRows) : LinearLayout(context) {
    private val prefs = BarSettings.prefs(context)
    private val extra = rows.extra
    private val main = rows.main
    private val body = LinearLayout(context).apply { gravity = Gravity.BOTTOM; addView(extra); addView(main) }
    private val handle: FrameLayout = createHandle()

    private var position = prefs.getFloat("y", 0f)   // 0 = 固定、1 = 画面の上端
    /** 0 = 中央、-1 = 左いっぱい、1 = 右いっぱい（一部が画面の外に出る）。幅が大きく違うので、横と縦で別々に覚える */
    private var positionX = 0f
    private val keyX get() = if (BarSettings.vertical(prefs)) "verticalX" else "x"
    protected val docked get() = position == 0f

    protected var dragging = false
        private set
    private var touchX = 0f
    private var touchY = 0f
    private var dragStartX = 0f
    private var dragStartTop = 0f
    private var dragX = 0f     // 常時表示の列の中心の、画面中央からのずれ
    private var dragTop = 0f   // 本体の上端の、動ける範囲の下端からの高さ

    // 画面の大きさと、バーを置かない上下の幅。継承側が、表示する前と変わったときに入れる
    protected var screenWidth = 0
    var screenHeight = 0
        protected set
    protected var topInset = 0
    protected var bottomInset = 0
    /** 固定表示の下端の、画面の下端からの高さ */
    protected var dockInset = 0
    /** 固定表示のとき、ボタンの下まで背景を伸ばす高さ */
    protected open val dockPadding get() = 0
    /** 固定の位置からこの距離（dp）より近くで離すと、固定に戻る */
    protected abstract val dockRange: Int

    private var bottomY = 0   // 本体の下端の、画面の下端からの高さ

    /** 大きさは measuredWidth・measuredHeight、x は画面中央からのずれ、y は画面の下端からの高さ */
    protected abstract fun moveTo(x: Int, y: Int)

    /** いま縦に並べているか */
    private var vertical = false

    init {
        orientation = LinearLayout.VERTICAL
        addView(handle)
        addView(body)
    }

    /** 設定画面で変えたら、すぐ表示に反映する */
    private val settingsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key in BarSettings.KEYS) applyStyle()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        prefs.registerOnSharedPreferenceChangeListener(settingsListener)
    }

    override fun onDetachedFromWindow() {
        prefs.unregisterOnSharedPreferenceChangeListener(settingsListener)
        super.onDetachedFromWindow()
    }

    // ---- 位置 ----

    private fun verticalWidth() = dp(FloatingSize.VERTICAL_WIDTH.load(prefs))

    private val area get() = screenHeight - topInset - bottomInset

    /** 上下に動かせる幅。展開すると本体が高くなるぶん狭くなる */
    private fun range() = (area - measuredHeight).coerceAtLeast(0).toFloat()

    /** 中央から左右に動かせる幅。画面の外へ出しても、つかんで戻せる分は必ず残す */
    private fun rangeX(): Float {
        val barWidth = if (vertical) verticalWidth() else measuredWidth
        val visible = dp(if (vertical) VERTICAL_MIN_VISIBLE_DP else MIN_VISIBLE_DP)
        return ((screenWidth + barWidth) / 2 - visible).coerceAtLeast(0).toFloat()
    }

    private fun place() {
        if (!dragging && docked) {
            // キーボードが高くて入りきらないときも、画面の外には出さない
            bottomY = minOf(dockInset, (screenHeight - topInset - measuredHeight).coerceAtLeast(0))
            return moveTo(0, bottomY)
        }
        val center = if (dragging) dragX.coerceIn(-rangeX(), rangeX()) else positionX * rangeX()
        // 縦で展開したときは、常時表示の列を動かさず、追加の列だけを横に足す
        val x = when {
            !vertical || extra.visibility != VISIBLE -> center
            // 追加の列が画面の外に出てしまうときだけ、全体を内側へずらす
            body.getChildAt(0) === extra -> (center - extra.measuredWidth / 2f).coerceAtLeast((measuredWidth - screenWidth) / 2f)
            else -> (center + extra.measuredWidth / 2f).coerceAtMost((screenWidth - measuredWidth) / 2f)
        }
        val offset = when {
            // 縦の本体は背が高いので、ドラッグ中は下にはみ出してもハンドルを指に付いていかせる
            dragging -> (dragTop - measuredHeight).coerceIn(if (vertical) dp(VERTICAL_HANDLE_DP) - measuredHeight.toFloat() else 0f, range())
            // 位置は 1 列表示のときの高さを基準に覚えるので、展開しても下段は動かない（上端からはみ出す場合だけ下げる）
            else -> (position * area).coerceIn(0f, range())
        }
        bottomY = (bottomInset + offset).toInt()
        moveTo(x.toInt(), bottomY)
    }

    // ---- 見た目 ----

    /** 固定・フローティング、横・縦の切り替えと、展開・収納のたびに呼ぶ */
    open fun applyStyle() {
        if (screenWidth == 0) return   // まだ画面の大きさが分からない
        val floating = dragging || !docked
        vertical = floating && BarSettings.vertical(prefs)
        if (!dragging) positionX = prefs.getFloat(keyX, 0f)

        handle.layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(if (vertical) VERTICAL_HANDLE_DP else HANDLE_DP))
        body.layoutParams = LayoutParams(if (vertical) LayoutParams.WRAP_CONTENT else LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        body.orientation = if (vertical) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
        for (row in listOf(extra, main)) row.orientation = if (vertical) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
        // 非表示のボタンがあると列ごとに数が違う。数が多いほうの列でも、押せる大きさは残す
        val keyCount = if (extra.visibility == VISIBLE) maxOf(extra.childCount, main.childCount) else main.childCount
        // フローティング中は画面の広さによらず設定した幅にする。画面のほうが狭ければ画面幅に収まる
        val barWidth = if (floating) minOf(dp(maxOf(FloatingSize.WIDTH.load(prefs), keyCount * MIN_KEY_DP)), screenWidth) else screenWidth
        val padding = if (floating) dp(FLOATING_PADDING_DP) else dockPadding

        val keyWidth: Int
        val keyHeight: Int
        if (vertical) {
            // 設定した高さの中に均等に並べる。画面のほうが低ければ、画面に収まる高さにする
            val room = minOf(dp(FloatingSize.VERTICAL_HEIGHT.load(prefs)), area) - dp(VERTICAL_HANDLE_DP) - padding
            for (row in listOf(extra, main)) setKeySize(row, verticalWidth(), maxOf(room / row.childCount, dp(MIN_KEY_DP)))
            keyWidth = verticalWidth()
            keyHeight = maxOf(room / keyCount, dp(MIN_KEY_DP))
        } else {
            keyWidth = barWidth / keyCount
            keyHeight = dp(if (floating) FloatingSize.HEIGHT.load(prefs) - HANDLE_DP - FLOATING_PADDING_DP else KEY_DP)
            for (row in listOf(extra, main)) setKeySize(row, 0, keyHeight)
        }
        // アイコンがボタンからはみ出す組み合わせでは、ボタンに収まる大きさにする
        setIconSize(if (floating) minOf(dp(FloatingSize.ICON.load(prefs)), keyWidth, keyHeight) else dp(ICON_DP))
        if (!dragging) {
            val onRight = when (BarSettings.extraSide(prefs)) {
                ExtraSide.AUTO -> positionX < 0   // 画面の広いほう（中央側）に出す
                ExtraSide.LEFT -> false
                ExtraSide.RIGHT -> true
            }
            val extraIndex = if (vertical && onRight) 1 else 0
            if (body.indexOfChild(extra) != extraIndex) {
                body.removeView(extra)
                body.addView(extra, extraIndex)
            }
        }

        setPadding(0, 0, 0, padding)
        background = GradientDrawable().apply {
            setColor(context.getColor(R.color.bar))
            if (floating) {
                cornerRadius = dp(16).toFloat()
                alpha = 255 * (100 - BarSettings.transparency(prefs)) / 100
            }
        }
        measure(
            if (vertical) MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED) else MeasureSpec.makeMeasureSpec(barWidth, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
        )
        place()
    }

    /** width が 0 なら横に均等配置 */
    private fun setKeySize(row: LinearLayout, width: Int, height: Int) {
        row.layoutParams = LayoutParams(if (width == 0) LayoutParams.MATCH_PARENT else width, LayoutParams.WRAP_CONTENT)
        for (i in 0 until row.childCount)
            row.getChildAt(i).layoutParams = LayoutParams(width, height, if (width == 0) 1f else 0f)
    }

    private fun setIconSize(size: Int) {
        for (row in listOf(extra, main)) for (i in 0 until row.childCount) {
            (row.getChildAt(i) as KeyButton).setIconSize(size)
        }
    }

    // ---- ドラッグ ----

    private fun createHandle(): FrameLayout = FrameLayout(context).apply {
        contentDescription = context.getString(R.string.handle)
        // 画面の端でつかんだときに、戻るジェスチャーにならないようにする
        addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
            v.systemGestureExclusionRects = listOf(Rect(0, 0, v.width, v.height))
        }
        addView(View(context).apply {
            background = GradientDrawable().apply { setColor(context.getColor(R.color.icon)); cornerRadius = dp(2).toFloat() }
            alpha = 0.3f
        }, FrameLayout.LayoutParams(dp(36), dp(4), Gravity.CENTER))
        setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    touchX = e.rawX
                    touchY = e.rawY
                    dragStartX = when {
                        !docked -> positionX * rangeX()
                        BarSettings.vertical(prefs) -> e.rawX - screenWidth / 2f   // 縦に変わる本体を指の下に出す
                        else -> 0f
                    }
                    dragStartTop = (bottomY - bottomInset + this@FloatingLayout.measuredHeight).toFloat()
                }
                MotionEvent.ACTION_MOVE -> {
                    val movedX = e.rawX - touchX
                    val movedUp = touchY - e.rawY
                    dragX = dragStartX + movedX
                    dragTop = dragStartTop + movedUp
                    if (!dragging && hypot(movedX, movedUp) > dp(4)) {
                        dragging = true
                        applyStyle()
                    } else if (dragging) place()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (dragging) drop()
            }
            true
        }
    }

    /** 指を離した位置に置く。固定表示の位置の近くなら固定に戻す。候補欄に重ねられるように、固定の位置より下でも止まる */
    private fun drop() {
        dragging = false
        val offset = (dragTop - measuredHeight).coerceIn(0f, range())
        val dockAt = (dockInset - bottomInset).coerceAtLeast(0).toFloat()
        // 縦は本体の下端ではなく、ハンドルを固定の位置の近くまで下げたかどうかで決める
        val dock = if (vertical) dragTop < dockAt + dp(VERTICAL_DOCK_DP) else abs(offset - dockAt) < dp(dockRange)
        position = if (dock) 0f else (offset / area).coerceAtLeast(0.0001f)
        positionX = if (dock || rangeX() == 0f) 0f else (dragX / rangeX()).coerceIn(-1f, 1f)
        prefs.edit().putFloat(keyX, positionX).putFloat("y", position).apply()
        applyStyle()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        const val KEY_DP = 48
        const val MIN_KEY_DP = 30
        const val ICON_DP = 24
        const val HANDLE_DP = 16
        const val FLOATING_PADDING_DP = 2
        const val MIN_VISIBLE_DP = 96
        const val VERTICAL_HANDLE_DP = 20
        const val VERTICAL_MIN_VISIBLE_DP = 36
        const val VERTICAL_DOCK_DP = 88
    }
}
