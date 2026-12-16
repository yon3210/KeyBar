package dev.keybar.core

import android.content.Context
import android.content.SharedPreferences

/** 並べ替えできる 12 種類のボタン */
enum class Key(val icon: Int, val label: Int) {
    LEFT(R.drawable.ic_chevron_left, R.string.left),
    RIGHT(R.drawable.ic_chevron_right, R.string.right),
    SEND(R.drawable.ic_send, R.string.send),
    NEWLINE(R.drawable.ic_corner_down_left, R.string.newline),
    BACKSPACE(R.drawable.ic_delete, R.string.backspace),
    SPACE(R.drawable.ic_space, R.string.space),
    UNDO(R.drawable.ic_undo_2, R.string.undo),
    REDO(R.drawable.ic_redo_2, R.string.redo),
    PASTE(R.drawable.ic_clipboard_paste, R.string.paste),
    COPY(R.drawable.ic_copy, R.string.copy),
    CUT(R.drawable.ic_scissors, R.string.cut),
    SELECT_ALL(R.drawable.ic_square_dashed_text, R.string.select_all),
}

/** ボタンの並び順と、非表示にしたボタン。先頭 6 個が常時表示（下段）、残り 6 個が追加表示（上段）。端末内にだけ保存する */
object KeyOrder {
    const val ROW = 6
    private const val PREF = "order"
    private const val HIDDEN = "hidden"

    fun prefs(context: Context): SharedPreferences = context.getSharedPreferences("keys", Context.MODE_PRIVATE)

    fun load(context: Context): List<Key> {
        val saved = prefs(context).getString(PREF, null)?.split(",")?.mapNotNull { name -> Key.entries.find { it.name == name } }
        // 12 種類がちょうど 1 つずつ揃っていなければ初期配置にする
        return if (saved != null && saved.size == Key.entries.size && saved.toSet().size == saved.size) saved else Key.entries
    }

    fun save(context: Context, order: List<Key>) = prefs(context).edit().putString(PREF, order.joinToString(",") { it.name }).apply()

    /** 非表示にしたボタン。並び順の中の場所は残るので、戻すと元の場所に出る */
    fun hidden(context: Context): Set<Key> {
        val saved = prefs(context).getString(HIDDEN, null)?.split(",").orEmpty()
        return Key.entries.filter { it.name in saved }.toSet()
    }

    fun toggleHidden(context: Context, key: Key) {
        val hidden = hidden(context).let { if (key in it) it - key else it + key }
        prefs(context).edit().putString(HIDDEN, hidden.joinToString(",") { it.name }).apply()
    }

    fun reset(context: Context) = prefs(context).edit().remove(PREF).remove(HIDDEN).apply()

    /** 同じ段の中では間に差し込み、段をまたぐときは入れ替える（どちらの段も常に 6 個のまま） */
    fun move(order: List<Key>, from: Int, to: Int): List<Key> = order.toMutableList().apply {
        if (from / ROW == to / ROW) add(to, removeAt(from))
        else { val key = this[from]; this[from] = this[to]; this[to] = key }
    }
}
