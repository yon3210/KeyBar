package dev.keybar.core

import android.content.Context
import android.content.SharedPreferences

/** 縦表示で、追加の列を常時表示の列のどちら側に出すか */
enum class ExtraSide(val label: String) { AUTO("Auto"), LEFT("Left"), RIGHT("Right") }

/** フローティング中に調整できる大きさ（dp）。幅と高さはハンドルを含む本体全体の、展開していないときの寸法 */
enum class FloatingSize(val key: String, val label: String, val range: IntRange, val step: Int, private val default: Int) {
    ICON("iconSize", "Icon size", 16..40, 2, 24),
    WIDTH("width", "Width", 120..480, 10, 360),
    HEIGHT("height", "Height", 50..90, 2, 66),
    VERTICAL_WIDTH("verticalWidth", "Width", 36..80, 2, 52),
    VERTICAL_HEIGHT("verticalHeight", "Height", 120..480, 10, 360);

    fun load(prefs: SharedPreferences) = prefs.getInt(key, default).coerceIn(range)

    fun save(prefs: SharedPreferences, dp: Int) = prefs.edit().putInt(key, dp).apply()
}

/** バーの見た目と位置の設定。端末内にだけ保存する */
object BarSettings {
    private const val TRANSPARENCY = "transparency"
    private const val VERTICAL = "vertical"
    private const val EXTRA_SIDE = "extraSide"

    /** 変わったら表示に反映する項目。ドラッグで変わる位置は含まない */
    val KEYS = setOf(TRANSPARENCY, VERTICAL, EXTRA_SIDE) + FloatingSize.entries.map { it.key }

    fun prefs(context: Context): SharedPreferences = context.getSharedPreferences("position", Context.MODE_PRIVATE)

    /** フローティング中の背景の透明度（%）。0 = 透けない */
    fun transparency(prefs: SharedPreferences) = prefs.getInt(TRANSPARENCY, 0).coerceIn(0, 100)

    fun saveTransparency(context: Context, percent: Int) = prefs(context).edit().putInt(TRANSPARENCY, percent).apply()

    /** フローティング中に縦に並べるか */
    fun vertical(prefs: SharedPreferences) = prefs.getBoolean(VERTICAL, false)

    fun saveVertical(context: Context, vertical: Boolean) = prefs(context).edit().putBoolean(VERTICAL, vertical).apply()

    fun extraSide(prefs: SharedPreferences) =
        ExtraSide.entries.find { it.name == prefs.getString(EXTRA_SIDE, null) } ?: ExtraSide.AUTO

    fun saveExtraSide(context: Context, side: ExtraSide) = prefs(context).edit().putString(EXTRA_SIDE, side.name).apply()
}
