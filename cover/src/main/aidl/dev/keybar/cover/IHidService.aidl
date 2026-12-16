package dev.keybar.cover;

interface IHidService {
    // Shizuku がサービスを終わらせるときに呼ぶ、決められた番号
    void destroy() = 16777114;
    // 新しくつないだら true、つながったままなら false
    boolean connect() = 1;
    void disconnect() = 2;
    void hideScreenKeyboard() = 3;
}
