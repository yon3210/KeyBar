<div align="center">

<img src="docs/images/icon.svg" width="96" alt="KeyBar"> <img src="docs/images/icon-cover.svg" width="96" alt="KeyBar Cover">

# KeyBar

**音声入力のお供に。**

[English](README.md) | 日本語

</div>

音声入力アプリで書いた文章の修正、改行、貼り付け、送信などを補助する、編集ボタンだけのAndroidアプリです。文字キーと音声認識機能はありません。このリポジトリには2つのアプリが入っています。

| | KeyBar | KeyBar Cover |
|---|---|---|
| 用途 | ふだんの画面で使う補助キーボード | Galaxy Z Flip7を閉じたまま、カバー画面で使う編集バー |
| しくみ | Androidの標準的なキーボード（IME） | ユーザー補助サービスと[Shizuku](https://shizuku.rikka.app/) |
| Android | 10以降 | 13以降 |
| 権限 | なし | ユーザー補助サービスとShizukuの許可が必要 |
| 説明 | [keybar/README.ja.md](keybar/README.ja.md) | [cover/README.ja.md](cover/README.ja.md) |

どちらもインターネットの権限を持たず、入力内容の保存や送信はしません。迷ったら、準備が簡単なKeyBarから試してください。

APKは[Releases](../../releases)からダウンロードできます。

## ソースの構成

```
core/    共通部分: ボタンの定義と並び、バーの見た目とドラッグ、設定画面の共通部分、アイコンと色
keybar/  KeyBar: キーボード（IME）としての表示と文字の操作
cover/   KeyBar Cover: 仮想キーボードの接続、開閉の判定、重ねて表示するバーと文字の操作
```

| 見たいもの | ファイル |
|---|---|
| ボタンの種類と並び順 | [Keys.kt](core/src/main/kotlin/dev/keybar/core/Keys.kt) |
| ボタンの列と長押しの連続入力 | [KeyRows.kt](core/src/main/kotlin/dev/keybar/core/KeyRows.kt) |
| バーの大きさ、位置、ドラッグ | [FloatingLayout.kt](core/src/main/kotlin/dev/keybar/core/FloatingLayout.kt) |
| 各ボタンの操作 | [KeyBarService.kt](keybar/src/main/kotlin/dev/keybar/KeyBarService.kt)、[CoverService.kt](cover/src/main/kotlin/dev/keybar/cover/CoverService.kt) の `press` |

## ビルド

JDK 17以降と、Android SDK（プラットフォーム37）が必要です。`ANDROID_HOME` を設定するか、`local.properties` に `sdk.dir` を書いてください。

```bash
./gradlew :keybar:assembleDebug :cover:assembleDebug
```

APKは `keybar/build/outputs/apk/debug/` と `cover/build/outputs/apk/debug/` にできます。

## ライセンス

Copyright 2026 yon3210

このリポジトリのソースは、[Apache License 2.0](LICENSE)で公開しています。

ボタンのアイコンは[Lucide](https://lucide.dev)です（[LICENSE-lucide.txt](LICENSE-lucide.txt)）。ほかの外部ライブラリは、各アプリの説明に載せています。
