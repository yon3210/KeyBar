<div align="center">

<img src="../docs/images/icon-cover.svg" width="112" alt="KeyBar Cover">

# KeyBar Cover

**Your voice typing companion on the cover screen.**

English | [日本語](README.ja.md)

[Compare apps](../README.md) · [Setup](#setup)

</div>

A small bar for editing text on the cover screen of a closed Galaxy Z Flip7, meant to be used together with a voice input app. It has no letter keys and no speech recognition.

On the cover screen, the standard keyboard hides most of the display. While the phone is closed, KeyBar Cover connects a virtual hardware keyboard to it. Samsung Keyboard then shrinks to its suggestion strip, and the editing buttons appear in the free space beside the cameras.

<img src="../docs/images/cover.png" width="360" alt="KeyBar Cover showing the Send, New line, Backspace and … buttons at the bottom left of the cover screen">

The cover screen of a Z Flip7. The four buttons at the bottom left are KeyBar Cover. The round microphone button belongs to a separate voice input app.

> [!IMPORTANT]
> This app changes settings on your phone through [Shizuku](https://shizuku.rikka.app/). Read [Changes to your phone](#changes-to-your-phone) before you use it.

## Supported devices

Tested on a Galaxy Z Flip7 (One UI, Android 17) with Samsung Keyboard. The button positions are made for the cameras of this model. Other devices have not been tested. Android 13 or later is required.

## Setup

1. On your phone, download [KeyBarCover-1.0.1.apk](https://github.com/yon3210/KeyBar/releases/download/cover-v1.0.1/KeyBarCover-1.0.1.apk). Open the file and tap **Install**.
2. Install and start [Shizuku](https://shizuku.rikka.app/). It has to be started again after every reboot.
3. Open KeyBar Cover, tap **Accessibility service** and turn it on. If Android blocks this as a restricted setting, allow it from the menu at the top right of the app info screen.
4. Tap **Shizuku** and allow access.
5. Close the phone and tap a text field on the cover screen. The bar appears.

## Usage

- **Compact bar:** Send, New line, Backspace and **…** appear to the left of the cameras. **…** opens the other buttons in one row above the cameras.

  <img src="../docs/images/cover-open.png" width="360" alt="KeyBar Cover with the other buttons open">

- **Typing by hand:** Long-press **…** to disconnect the virtual keyboard for a while and use the standard keyboard. Long-press again, or open or close the phone, to go back.
- **Use when:** Closed, Always or Off.
- **Compact bar beside camera:** Turn this off to use a bar shaped like KeyBar instead. You can drag it to make it float.
- Button order, hidden buttons, sizes and transparency work as in [KeyBar](../keybar/README.md#customization).

While KeyBar is shown as the keyboard, this bar is hidden so that you do not see two.

## Changes to your phone

While the virtual keyboard is connected, the app does the following with Shizuku's privileges.

| Change | Reason | Undone |
|---|---|---|
| Connects one virtual USB keyboard. It never sends key presses | To shrink the standard keyboard to its suggestion strip | When you open the phone or the app ends |
| Turns off the on-screen keyboard option in the physical keyboard settings | To keep the standard keyboard from opening on every tap | **Not undone automatically.** It also affects real external keyboards. Turn it back on in the phone's settings if you need it |
| Keeps motion sensor data from Samsung Keyboard | Samsung Keyboard shows all its keys after it detects motion | When the virtual keyboard is disconnected. After a crash, at the next disconnect or reboot |

If the standard keyboard still shows all its keys, the app closes it with the Back action, at most three times in five seconds.

## Privacy

- The app does not store, log or transmit the text you enter, and it has no internet permission.
- The accessibility service is used to edit the text field and to find where the keyboard is shown.
- When you press a cursor button, the app checks one character on each side of the cursor, only to decide whether it is at the edge of the text.
- Only the app's own settings are stored on the device.

## Known limitations

- After a reboot, the app does not work until Shizuku is started again. Starting it through wireless debugging needs a Wi-Fi connection.
- Send and some editing actions depend on the app you are writing in.
- The bar is drawn over the app and may cover part of it.
- The floating button of a voice input app has disappeared from the cover screen in some cases. The cause is under investigation. Turning that app off and on again in the phone's accessibility settings brought it back.
- The settings screen is in English only.

## How it works

- [HidService.kt](src/main/kotlin/dev/keybar/cover/HidService.kt): runs with Shizuku's privileges and registers the virtual keyboard through `/dev/uhid`
- [VirtualKeyboard.kt](src/main/kotlin/dev/keybar/cover/VirtualKeyboard.kt): connects and disconnects it as Shizuku starts, stops or grants access
- [CoverService.kt](src/main/kotlin/dev/keybar/cover/CoverService.kt): detects folding, shows the bar while you are in a text field, and edits the field
- [CornerLayout.kt](src/main/kotlin/dev/keybar/cover/CornerLayout.kt), [OverlayBar.kt](src/main/kotlin/dev/keybar/cover/OverlayBar.kt): the compact bar beside the cameras and the KeyBar-shaped bar

To build it, see the [repository README](../README.md#building).

## Third-party software and licenses

| Component | License |
|---|---|
| [Shizuku API](https://github.com/RikkaApps/Shizuku-API) 13.1.5 | MIT License |
| [AndroidX Annotation](https://developer.android.com/jetpack/androidx/releases/annotation) 1.3.0 (used by Shizuku API) | Apache License 2.0 |
| [Kotlin standard library](https://github.com/JetBrains/kotlin) 2.2.10, [JetBrains annotations](https://github.com/JetBrains/java-annotations) 13.0 | Apache License 2.0 |
| [Lucide](https://lucide.dev) 1.92.0 (icons) | ISC License, partly MIT License. See [LICENSE-lucide.txt](../LICENSE-lucide.txt) |
