<div align="center">

<img src="../docs/images/icon-cover.svg" width="112" alt="KeyBar Cover">

# KeyBar Cover

**音声入力のお供に。カバー画面でも。**

[English](README.md) | 日本語

[2つのアプリを比較](../README.ja.md) · [セットアップ](#準備)

</div>

Galaxy Z Flip7を閉じたまま、カバー画面で文章を編集するための小さなバーです。音声入力アプリと一緒に使うことを想定しています。文字キーと音声認識機能はありません。

カバー画面では、標準キーボードを開くと画面の大半が隠れます。KeyBar Coverは、閉じている間だけ仮想の物理キーボードを端末につなぎます。Samsungキーボードは変換候補欄だけになり、空いたカメラの横に編集ボタンを出します。

<img src="../docs/images/cover.png" width="360" alt="カバー画面の左下に、送信、改行、バックスペース、「…」のボタンを出したKeyBar Cover">

Z Flip7のカバー画面です。左下の4つのボタンがKeyBar Coverで、丸いマイクは別の音声入力アプリのボタンです。

> [!IMPORTANT]
> このアプリは、[Shizuku](https://shizuku.rikka.app/)を通して端末の設定を変えます。使う前に[端末に加える変更](#端末に加える変更)を読んでください。

## 対応機種

Galaxy Z Flip7（One UI、Android 17）で、Samsungキーボードと一緒に使って確認しています。ボタンの位置はこの機種のカメラに合わせています。ほかの機種では確認していません。Android 13以降が必要です。

## 準備

1. 端末で[KeyBarCover-1.0.3.apk](https://github.com/yon3210/KeyBar/releases/download/cover-v1.0.3/KeyBarCover-1.0.3.apk)をダウンロードします。 ファイルを開き、インストールします。
2. [Shizuku](https://shizuku.rikka.app/)を入れて起動します。端末を再起動するたびに、Shizukuの起動が必要です。
3. KeyBar Coverを開き、**Accessibility service** をタップして有効にします。「制限付き設定」と表示されて有効にできないときは、アプリ情報の右上のメニューから許可します。
4. **Shizuku** をタップして許可します。
5. 端末を閉じ、カバー画面で入力欄をタップすると、バーが出ます。

## 使い方

- **小さなバー:** 送信、改行、バックスペース、**…** がカメラの左に出ます。**…** を押すと、残りのボタンがカメラの上に1行で開きます。

  <img src="../docs/images/cover-open.png" width="360" alt="残りのボタンを開いたKeyBar Cover">

- **手で文字を打つとき:** **…** を長押しすると、仮想キーボードを一時的に外し、標準キーボードを使えます。もう一度長押しするか、端末を開閉すると戻ります。
- **Use when:** Closed（閉じている間だけ）、Always（常に）、Off（使わない）から選びます。
- **Compact bar beside camera:** オフにすると、小さなバーの代わりに、KeyBarと同じ形のバーを使います。ドラッグして浮かせることもできます。
- ボタンの並べ替え、非表示、大きさ、透明度の設定は[KeyBar](../keybar/README.ja.md#カスタマイズ)と同じです。

KeyBarをキーボードとして表示している間は、バーが二重にならないように、こちらのバーを隠します。

## 端末に加える変更

仮想キーボードをつないでいる間、Shizukuの権限で次のことをします。

| 変更 | 理由 | 元に戻るとき |
|---|---|---|
| 仮想のUSBキーボードを1台つなぐ。キー入力は送らない | 標準キーボードを候補欄だけにするため | 端末を開いたとき、またはアプリが終わったとき |
| 「物理キーボード」の「画面キーボードを表示」をオフにする | 入力欄をタップするたびに標準キーボードが出るのを防ぐため | **自動では戻りません。** 本物の外付けキーボードにも効くので、必要なら端末の設定でオンに戻してください |
| Samsungキーボードに動きのセンサーが届かないようにする | 端末の動きを感知すると、標準キーボードが全部のキーを出すため | 仮想キーボードを外したとき。異常終了したときは、次に外したときか端末の再起動で戻ります |

標準キーボードが全部のキーを出したときは、「戻る」の操作で自動的に閉じます（5秒間に3回まで）。

## プライバシー

- 入力した文章の保存、ログへの記録、外部への送信は行いません。インターネットの権限もありません。
- ユーザー補助サービスは、入力欄の編集と、キーボードが出ている位置の確認に使います。
- カーソル移動のボタンを押したときに、カーソルの両隣の1文字を確認し、文章の端かどうかの判断だけに使います。
- 端末に保存するのは、このアプリの設定だけです。

## 既知の制約

- 端末を再起動すると、Shizukuをもう一度起動するまで使えません。ワイヤレスデバッグで起動する場合は、Wi-Fiへの接続が必要です。
- 送信と一部の編集操作が動くかどうかは、入力先のアプリによります。
- バーはアプリの上に重なるので、下にあるものが隠れることがあります。
- 音声入力アプリの浮いたボタンが、カバー画面で消えることがありました。原因は調査中です。端末のユーザー補助の設定で、その音声入力アプリをオフにして、もう一度オンにすると戻りました。
- 設定画面は英語だけです。

## しくみ

- [HidService.kt](src/main/kotlin/dev/keybar/cover/HidService.kt): Shizukuの権限で動き、`/dev/uhid` に仮想キーボードを登録する
- [VirtualKeyboard.kt](src/main/kotlin/dev/keybar/cover/VirtualKeyboard.kt): Shizukuの起動、許可、切断に合わせて、仮想キーボードをつなぐ・外す
- [CoverService.kt](src/main/kotlin/dev/keybar/cover/CoverService.kt): 開閉を判定し、入力中だけバーを出して、入力欄を編集する
- [CornerLayout.kt](src/main/kotlin/dev/keybar/cover/CornerLayout.kt)、[OverlayBar.kt](src/main/kotlin/dev/keybar/cover/OverlayBar.kt): カメラ横の小さなバーと、KeyBarと同じ形のバー

ビルド方法は[リポジトリの説明](../README.ja.md#ビルド)をご覧ください。

## 使用している外部ライブラリとライセンス

| 名称 | ライセンス |
|---|---|
| [Shizuku API](https://github.com/RikkaApps/Shizuku-API) 13.1.5 | MIT License |
| [AndroidX Annotation](https://developer.android.com/jetpack/androidx/releases/annotation) 1.3.0（Shizuku APIの依存ライブラリ） | Apache License 2.0 |
| [Kotlin標準ライブラリ](https://github.com/JetBrains/kotlin) 2.2.10、[JetBrains annotations](https://github.com/JetBrains/java-annotations) 13.0 | Apache License 2.0 |
| [Lucide](https://lucide.dev) 1.92.0（アイコン） | ISC License、一部MIT License。[LICENSE-lucide.txt](../LICENSE-lucide.txt)を参照 |
