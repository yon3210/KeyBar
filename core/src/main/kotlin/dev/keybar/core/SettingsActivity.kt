package dev.keybar.core

import android.annotation.SuppressLint
import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.text.InputType
import android.view.DragEvent
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowInsets
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs

/**
 * 両方のアプリに共通の設定画面。ボタンの並べ替え、フローティング表示、入力テスト（入力内容は保存しない）。
 * アプリごとに違うカードは keyboardCard で足し、状態の表示は showStatus で更新する。
 */
abstract class SettingsActivity(private val appIcon: Int) : Activity() {
    private lateinit var upper: LinearLayout
    private lateinit var lower: LinearLayout

    /** 一番上に出す、アプリの有効化と状態のカード */
    protected abstract fun keyboardCard(): View

    /** 画面に戻ったときに呼ぶ */
    protected abstract fun showStatus()

    /** 画面の末尾の余白（dp） */
    protected open val bottomSpace get() = 24

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val test = testCard()
        val page = column().apply {
            setPadding(dp(16), dp(20), dp(16), dp(bottomSpace))
            addView(header())
            addView(keyboardCard())
            addView(orderCard())
            addView(floatingCard())
            addView(test)
        }
        setContentView(FrameLayout(this).apply {
            addView(ScrollView(context).apply {
                addView(page)
                // キーボードが出たら、入力テストを上端に合わせて見えるようにする
                addOnLayoutChangeListener { _, _, top, _, bottom, _, oldTop, _, oldBottom ->
                    if (bottom - top < oldBottom - oldTop && page.findFocus() is EditText) post { smoothScrollTo(0, test.top) }
                }
            })
            // キーボードの分だけスクロール領域を縮め、入力テストの欄が隠れないようにする
            setOnApplyWindowInsetsListener { v, insets ->
                if (Build.VERSION.SDK_INT >= 30) {
                    val i = insets.getInsets(
                        WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout() or WindowInsets.Type.ime()
                    )
                    v.setPadding(i.left, i.top, i.right, i.bottom)
                } else @Suppress("DEPRECATION") v.setPadding(
                    insets.systemWindowInsetLeft, insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight, insets.systemWindowInsetBottom,
                )
                insets
            }
        })
        showOrder()
    }

    override fun onStart() {
        super.onStart()
        showStatus()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) showStatus()
    }

    // ---- ヘッダー ----

    private fun header() = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(8), dp(4), dp(8), dp(8))
        addView(ImageView(context).apply { setImageResource(appIcon) }, LinearLayout.LayoutParams(dp(56), dp(56)))
        addView(column().apply {
            setPadding(dp(16), 0, 0, 0)
            addView(label(applicationInfo.loadLabel(packageManager).toString(), 22f, R.color.title, bold = true))
            addView(label(packageManager.getPackageInfo(packageName, 0).versionName.orEmpty(), 14f, R.color.subtle))
        })
    }

    // ---- ボタンの配置 ----

    private fun orderCard() = card("Button layout") {
        addView(label("Drag to reorder, tap to hide or show", 14f, R.color.subtle).apply { setPadding(dp(4), 0, 0, 0) })
        upper = previewRow("Extra row")
        lower = previewRow("Main row")
        addView(button("Reset to default") { KeyOrder.reset(context); showOrder() }, spaced(16).apply { width = WRAP_CONTENT; gravity = Gravity.END })
    }

    private fun LinearLayout.previewRow(title: String): LinearLayout {
        addView(label(title, 13f, R.color.subtle).apply { setPadding(dp(4), 0, 0, 0) }, spaced(14))
        return LinearLayout(context).also {
            it.background = rounded(R.color.field, 14)
            addView(it, spaced(6))
        }
    }

    private fun showOrder() {
        val order = KeyOrder.load(this)
        val hidden = KeyOrder.hidden(this)
        upper.removeAllViews()
        lower.removeAllViews()
        order.forEachIndexed { i, key -> addCell(if (i < KeyOrder.ROW) lower else upper, movableCell(i, key, key in hidden)) }
        // 右端の設定と展開・収納は固定で、非表示にもできない
        addCell(upper, icon(R.drawable.ic_settings, R.string.settings))
        addCell(lower, icon(R.drawable.ic_ellipsis, R.string.expand))
    }

    private fun addCell(row: LinearLayout, cell: ImageView) = row.addView(cell, LinearLayout.LayoutParams(0, dp(48), 1f))

    private fun icon(icon: Int, label: Int) = ImageView(this).apply {
        setImageResource(icon)
        imageTintList = ColorStateList.valueOf(getColor(R.color.icon))
        scaleType = ImageView.ScaleType.CENTER
        contentDescription = getString(label)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun movableCell(index: Int, key: Key, hidden: Boolean) = icon(key.icon, key.label).apply {
        if (hidden) {
            imageAlpha = 64
            contentDescription = "${getString(key.label)}, hidden"
        }
        setOnClickListener {
            KeyOrder.toggleHidden(context, key)
            post(::showOrder)
        }
        // localState に元の位置を入れて渡す。他のアプリには何も渡さない
        val startDrag = Runnable { startDragAndDrop(null, View.DragShadowBuilder(this), index, 0) }
        var downX = 0f
        var downTime = 0L
        var moved = false   // 指がこのボタンの外に出たか
        // すぐ縦に払ったときは画面のスクロール（ACTION_CANCEL が届く）、少し止めるか横に動かしたときは並べ替え
        setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { downX = e.x; downTime = e.eventTime; moved = false; v.postDelayed(startDrag, DRAG_HOLD_MS) }
                MotionEvent.ACTION_MOVE -> if (abs(e.x - downX) > dp(8)) { moved = true; v.removeCallbacks(startDrag); startDrag.run() }
                MotionEvent.ACTION_UP -> { v.removeCallbacks(startDrag); v.performClick() }
                MotionEvent.ACTION_CANCEL -> v.removeCallbacks(startDrag)
            }
            true
        }
        setOnDragListener { v, e ->
            val from = e.localState as? Int ?: return@setOnDragListener false
            when (e.action) {
                DragEvent.ACTION_DRAG_STARTED -> if (from == index) v.alpha = 0.2f
                DragEvent.ACTION_DRAG_ENTERED -> v.setBackgroundResource(R.drawable.drop_target)
                DragEvent.ACTION_DRAG_EXITED -> { v.background = null; if (from == index) moved = true }
                DragEvent.ACTION_DRAG_ENDED -> { v.alpha = 1f; v.background = null }
                DragEvent.ACTION_DROP -> if (from != index) {
                    KeyOrder.save(context, KeyOrder.move(KeyOrder.load(context), from, index))
                    // ドラッグの処理が終わってから作り直す
                    v.post(::showOrder)
                } else if (!moved && SystemClock.uptimeMillis() - downTime < TAP_MS) {
                    v.performClick()   // 少しゆっくりしたタップ。ドラッグが始まっていても、動かしていなければタップとして扱う
                }
            }
            true
        }
    }

    // ---- フローティング表示 ----

    private fun floatingCard() = card("Floating mode") {
        val prefs = BarSettings.prefs(context)
        fun LinearLayout.sizeSlider(size: FloatingSize) =
            addView(slider(size.label, " dp", size.range, size.step, size.load(prefs)) { size.save(prefs, it) }, spaced(8))
        // 横と縦で別々に調整する項目。選んでいるほうだけを出す
        val horizontalOptions = column().apply {
            sizeSlider(FloatingSize.WIDTH)
            sizeSlider(FloatingSize.HEIGHT)
        }
        val verticalOptions = column().apply {
            addView(choiceRow("Extra column", ExtraSide.entries.map { it.label }, BarSettings.extraSide(prefs).ordinal) {
                BarSettings.saveExtraSide(context, ExtraSide.entries[it])
            }, spaced(4).apply { bottomMargin = dp(8) })
            sizeSlider(FloatingSize.VERTICAL_WIDTH)
            sizeSlider(FloatingSize.VERTICAL_HEIGHT)
        }
        fun showOptions(vertical: Boolean) {
            horizontalOptions.visibility = if (vertical) View.GONE else View.VISIBLE
            verticalOptions.visibility = if (vertical) View.VISIBLE else View.GONE
        }
        addView(switch("Vertical layout", BarSettings.vertical(prefs)) {
            BarSettings.saveVertical(context, it)
            showOptions(it)
        }, spaced(0))
        showOptions(BarSettings.vertical(prefs))
        addView(horizontalOptions)
        addView(verticalOptions)
        sizeSlider(FloatingSize.ICON)
        addView(slider("Background transparency", "%", 0..100, 5, BarSettings.transparency(prefs)) {
            BarSettings.saveTransparency(context, it)
        }, spaced(8))
    }

    // ---- 入力テスト ----

    private fun testCard() = card("Input test") {
        val input = EditText(context).apply {
            hint = "Enter text"
            textSize = 16f
            setTextColor(getColor(R.color.title))
            setHintTextColor(getColor(R.color.subtle))
            background = null
            setPadding(dp(16), dp(14), dp(16), dp(4))
            gravity = Gravity.TOP
            isSaveEnabled = false
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 2
            maxLines = 6
            // 送信ボタンが届いたことを確かめられるようにする。処理しないと Android が改行に置き換える
            imeOptions = EditorInfo.IME_ACTION_SEND
            setOnEditorActionListener { _, id, _ ->
                if (id == EditorInfo.IME_ACTION_SEND) Toast.makeText(context, "Send", Toast.LENGTH_SHORT).show()
                id == EditorInfo.IME_ACTION_SEND
            }
        }
        addView(column().apply {
            background = rounded(R.color.field, 16)
            addView(input)
            addView(button("Clear") { input.text.clear() }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
                gravity = Gravity.END
                setMargins(0, 0, dp(10), dp(10))
            })
        }, spaced(8))
    }

    // ---- 部品 ----

    /** 項目名・現在の値・右向き矢印の行を足し、値の TextView を返す */
    protected fun LinearLayout.item(title: String, onClick: () -> Unit): TextView {
        val value = label("", 14f, R.color.subtle)
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(64)
            setPadding(dp(16), dp(10), dp(12), dp(10))
            background = rounded(R.color.field, 16, ripple = true)
            addView(column().apply {
                addView(label(title, 16f, R.color.title))
                addView(value)
            }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            addView(ImageView(context).apply {
                setImageResource(R.drawable.ic_chevron_right)
                imageTintList = ColorStateList.valueOf(getColor(R.color.subtle))
            }, LinearLayout.LayoutParams(dp(20), dp(20)))
            setOnClickListener { onClick() }
        }, spaced(8))
        return value
    }

    protected fun switch(title: String, checked: Boolean, onChange: (Boolean) -> Unit) = Switch(this).apply {
        text = title
        textSize = 16f
        setTextColor(getColor(R.color.title))
        setPadding(dp(4), 0, dp(4), 0)
        minHeight = dp(48)
        isChecked = checked
        val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        thumbTintList = ColorStateList(states, intArrayOf(getColor(R.color.title), getColor(R.color.button)))
        trackTintList = ColorStateList(states, intArrayOf(getColor(R.color.subtle), getColor(R.color.subtle)))
        setOnCheckedChangeListener { _, new -> onChange(new) }
    }

    /** 項目名と現在の値の下にスライダーを置く */
    private fun slider(title: String, unit: String, range: IntRange, step: Int, current: Int, onChange: (Int) -> Unit) = column().apply {
        val value = label("$current$unit", 14f, R.color.subtle)
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), 0, dp(4), 0)
            addView(label(title, 16f, R.color.title), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            addView(value)
        })
        addView(SeekBar(context).apply {
            max = (range.last - range.first) / step
            progress = (current - range.first) / step
            contentDescription = title
            val tint = ColorStateList.valueOf(getColor(R.color.title))
            progressTintList = tint
            thumbTintList = tint
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                    val new = range.first + progress * step
                    value.text = "$new$unit"
                    if (fromUser) onChange(new)
                }
                override fun onStartTrackingTouch(bar: SeekBar) = Unit
                override fun onStopTrackingTouch(bar: SeekBar) = Unit
            })
        }, spaced(8).apply { height = dp(40) })
    }

    /** 項目名の右に、1 つだけ選べる選択肢を並べる */
    protected fun choiceRow(title: String, labels: List<String>, current: Int, onChange: (Int) -> Unit) = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(4), 0, 0, 0)
        addView(label(title, 16f, R.color.title), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        val choices = LinearLayout(context).apply { background = rounded(R.color.field, 18) }
        fun show(selected: Int) {
            for (i in labels.indices) choices.getChildAt(i).apply {
                background = if (i == selected) rounded(R.color.button, 18) else null
                isSelected = i == selected
            }
        }
        labels.forEachIndexed { i, text ->
            choices.addView(label(text, 14f, R.color.title).apply {
                gravity = Gravity.CENTER
                setPadding(dp(14), 0, dp(14), 0)
                setOnClickListener { onChange(i); show(i) }
            }, LinearLayout.LayoutParams(WRAP_CONTENT, dp(40)))
        }
        show(current)
        addView(choices)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    protected fun spaced(top: Int) = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(top) }

    protected fun card(title: String, content: LinearLayout.() -> Unit) = column().apply {
        background = rounded(R.color.card, 24)
        setPadding(dp(16), dp(18), dp(16), dp(18))
        layoutParams = spaced(16)
        addView(label(title, 16f, R.color.title, bold = true).apply { setPadding(dp(4), 0, 0, dp(4)) })
        content()
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(getColor(color))
        if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }

    private fun button(title: String, onClick: () -> Unit) = label(title, 14f, R.color.title).apply {
        gravity = Gravity.CENTER
        minHeight = dp(40)
        setPadding(dp(18), 0, dp(18), 0)
        background = rounded(R.color.button, 20, ripple = true)
        setOnClickListener { onClick() }
    }

    private fun rounded(color: Int, radius: Int, ripple: Boolean = false) = GradientDrawable().run {
        setColor(getColor(color))
        cornerRadius = dp(radius).toFloat()
        if (ripple) RippleDrawable(ColorStateList.valueOf(getColor(R.color.key_pressed)), this, null) else this
    }

    private companion object {
        const val DRAG_HOLD_MS = 150L
        const val TAP_MS = 500L
    }
}
