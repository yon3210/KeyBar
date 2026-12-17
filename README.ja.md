<div align="center">

<img src="docs/images/icon.svg" width="80" alt="KeyBar"> <img src="docs/images/icon-cover.svg" width="80" alt="KeyBar Cover">

# KeyBar

**音声入力のお供に。**

[English](README.md) | 日本語

</div>

いつもの音声入力アプリで話したあと、**カーソルを戻す、余分な一文字を消す、改行して送る**。KeyBarは、そのためのボタンを小さなバーにまとめたAndroidキーボードです。

<p align="center">
  <img src="docs/images/docked.png" width="31%" alt="画面下に固定"> <img src="docs/images/horizontal.png" width="31%" alt="入力欄の上に横置き"> <img src="docs/images/vertical.png" width="31%" alt="右端に縦置き">
</p>

<p align="center">
  左から、下部に固定・横型フローティング・縦型フローティング。<br>
Galaxy Z Flip7で撮影。丸いマイクは別の音声入力アプリのボタンです。
</p>

## どちらを使う？

迷ったら **KeyBar（通常版）** から。Galaxy Z Flip7を閉じたまま使う場合は、別アプリの **KeyBar Cover** を選んでください。

> **Coverを入れる前に** — Coverは「物理キーボード」の「画面キーボードを表示」をオフにします。外付けキーボードにも影響し、自動では元に戻りません。 [端末に加える変更](cover/README.ja.md#端末に加える変更)

<table>
<thead>
<tr>
  <th width="24%"></th>
  <th width="38%">KeyBar（通常版）</th>
  <th width="38%">KeyBar Cover</th>
</tr>
</thead>
<tbody>
<tr>
  <td>使う画面</td>
  <td>スマホのメイン画面</td>
  <td>Galaxy Z Flip7のカバー画面</td>
</tr>
<tr>
  <td>必要な環境</td>
  <td>Android 10以上</td>
  <td>Android 13以上・Samsungキーボード</td>
</tr>
<tr>
  <td>初期設定</td>
  <td>キーボードとして有効化</td>
  <td>ユーザー補助とShizukuの許可</td>
</tr>
<tr>
  <td>ダウンロード</td>
  <td><a href="https://github.com/yon3210/KeyBar/releases/download/keybar-v1.1.1/KeyBar-1.1.1.apk"><strong>↓ 1.1.1 APK</strong></a></td>
  <td><a href="https://github.com/yon3210/KeyBar/releases/download/cover-v1.0.3/KeyBarCover-1.0.3.apk"><strong>↓ 1.0.3 APK</strong></a></td>
</tr>
<tr>
  <td>インストール方法</td>
  <td><a href="keybar/README.ja.md#インストール方法">KeyBar</a></td>
  <td><a href="cover/README.ja.md#準備">KeyBar Cover</a></td>
</tr>
</tbody>
</table>

[すべてのリリース](https://github.com/yon3210/KeyBar/releases) · 両アプリとも文字キーや音声認識機能はありません。インターネット権限を持たず、入力内容を保存・送信しません。

## KeyBarで文章を仕上げる

1. APKを開いてインストールし、KeyBarの **Enable KeyBar** で有効にします。
2. **Current keyboard** でKeyBarを選び、**Input test** をタップします。
3. いつものアプリで音声入力し、矢印でカーソルを移動します。**…** をタップすると、元に戻す、コピー、貼り付けなどのボタンが2段目に開きます。

<p align="center">
  <img src="docs/images/docked-open.png" width="280" alt="2段目を開いたKeyBar">
</p>

## KeyBar Coverで端末を閉じたまま編集する

カメラ横の4つのボタンで、送信、改行、削除、メニューの展開ができます。**…** をタップするとカメラの上に編集ボタンが並び、長押しすると一時的に標準キーボードで文字を打てます。

<p align="center">
  <img src="docs/images/cover.png" width="43%" alt="カバー画面の左下に4つのボタン"> <img src="docs/images/cover-open.png" width="48%" alt="展開した編集ボタン">
</p>

インストール後は[Shizuku](https://shizuku.rikka.app/)を起動し、Coverで **Accessibility service** を有効にして **Shizuku** を許可します。端末の再起動後はShizukuを起動し直してください。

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
