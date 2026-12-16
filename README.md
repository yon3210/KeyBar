<div align="center">

<img src="docs/images/icon.svg" width="80" alt="KeyBar"> <img src="docs/images/icon-cover.svg" width="80" alt="KeyBar Cover">

# KeyBar

**Your voice typing companion.**

English | [日本語](README.ja.md)

</div>

Dictate with your usual app, then **move the cursor, delete a stray character, add a line break or send**. KeyBar puts those controls in a compact Android keyboard.

<p align="center">
  <img src="docs/images/docked.png" width="31%" alt="Docked at the bottom"> <img src="docs/images/horizontal.png" width="31%" alt="Floating above the text field"> <img src="docs/images/vertical.png" width="31%" alt="Vertical along the right edge">
</p>

<p align="center">
  From left to right — docked, floating horizontally and floating vertically.<br>
Captured on a Galaxy Z Flip7. The round microphone belongs to a separate dictation app.
</p>

## Which app should I download?

Start with **KeyBar** for everyday use. Choose the separate **KeyBar Cover** app to edit on a closed Galaxy Z Flip7.

> **Before installing Cover** — Cover turns off “Show on-screen keyboard” for physical keyboards. This also affects external keyboards and stays off until you turn it back on. [Review the changes](cover/README.md#changes-to-your-phone)

<table>
<thead>
<tr>
  <th width="24%"></th>
  <th width="38%">KeyBar</th>
  <th width="38%">KeyBar Cover</th>
</tr>
</thead>
<tbody>
<tr>
  <td>Screen</td>
  <td>Main display</td>
  <td>Galaxy Z Flip7 cover screen</td>
</tr>
<tr>
  <td>Requires</td>
  <td>Android 10+</td>
  <td>Android 13+ and Samsung Keyboard</td>
</tr>
<tr>
  <td>Setup</td>
  <td>Enable as a keyboard</td>
  <td>Grant accessibility and Shizuku access</td>
</tr>
<tr>
  <td>Download</td>
  <td><a href="https://github.com/yon3210/KeyBar/releases/download/keybar-v1.1.1/KeyBar-1.1.1.apk"><strong>↓ 1.1.1 APK</strong></a></td>
  <td><a href="https://github.com/yon3210/KeyBar/releases/download/cover-v1.0.1/KeyBarCover-1.0.1.apk"><strong>↓ 1.0.1 APK</strong></a></td>
</tr>
<tr>
  <td>Installation</td>
  <td><a href="keybar/README.md#installation">KeyBar</a></td>
  <td><a href="cover/README.md#setup">KeyBar Cover</a></td>
</tr>
</tbody>
</table>

[All releases](https://github.com/yon3210/KeyBar/releases) · Neither app includes letter keys or speech recognition. Neither has internet permission or stores or transmits your text.

## Finish a message with KeyBar

1. Open the APK, install KeyBar and tap **Enable KeyBar** to enable it in Android settings.
2. Select KeyBar under **Current keyboard**, then tap **Input test**.
3. Dictate with your usual app. Use the arrows to move the cursor or tap **…** to reveal a second row with undo, copy and paste.

<p align="center">
  <img src="docs/images/docked-open.png" width="280" alt="KeyBar with the second row open">
</p>

## Edit with the phone closed

Four buttons beside the camera let you send, insert a line break, delete or open the menu. Tap **…** for more tools above the camera, or hold it to type temporarily with the standard keyboard.

<p align="center">
  <img src="docs/images/cover.png" width="43%" alt="Four buttons at bottom left"> <img src="docs/images/cover-open.png" width="48%" alt="Expanded editing controls">
</p>

After installation, start [Shizuku](https://shizuku.rikka.app/). In Cover, enable **Accessibility service** and grant **Shizuku** access. Restart Shizuku after each phone reboot.

## Source layout

```
core/    Shared: button definitions and rows, bar appearance and dragging, common settings screen, icons and colors
keybar/  KeyBar: display and text editing as a keyboard (IME)
cover/   KeyBar Cover: virtual keyboard connection, fold detection, overlay bar and text editing
```

| Looking for | File |
|---|---|
| Button types and order | [Keys.kt](core/src/main/kotlin/dev/keybar/core/Keys.kt) |
| Button rows and key repeat | [KeyRows.kt](core/src/main/kotlin/dev/keybar/core/KeyRows.kt) |
| Bar size, position and dragging | [FloatingLayout.kt](core/src/main/kotlin/dev/keybar/core/FloatingLayout.kt) |
| What each button does | `press` in [KeyBarService.kt](keybar/src/main/kotlin/dev/keybar/KeyBarService.kt) and [CoverService.kt](cover/src/main/kotlin/dev/keybar/cover/CoverService.kt) |

Source comments are in Japanese.

## Building

Requires JDK 17 or later and the Android SDK (platform 37). Set `ANDROID_HOME`, or put `sdk.dir` in `local.properties`.

```bash
./gradlew :keybar:assembleDebug :cover:assembleDebug
```

The APKs are created in `keybar/build/outputs/apk/debug/` and `cover/build/outputs/apk/debug/`.

## License

Copyright 2026 yon3210

The source in this repository is licensed under the [Apache License 2.0](LICENSE).

Button icons are from [Lucide](https://lucide.dev) ([LICENSE-lucide.txt](LICENSE-lucide.txt)). Other third-party libraries are listed in each app's README.
