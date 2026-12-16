<div align="center">

<img src="../docs/images/icon.svg" width="112" alt="KeyBar">

# KeyBar

**Your voice typing companion.**

English | [日本語](README.ja.md)

[Compare apps](../README.md) · [Setup](#installation)

</div>

KeyBar is a compact Android keyboard that works alongside your voice input app. It does not replace that app: you keep dictating with it, and KeyBar helps with what comes next, such as fixing a word, adding a line break, pasting or sending.

It has no letter keys and **no speech recognition**. It does not record audio, and it does not connect to or control any voice input app. You need a voice input app of your own.

<table align="center">
  <tr>
    <th>Docked</th>
    <th>Horizontal floating</th>
    <th>Vertical floating</th>
  </tr>
  <tr>
    <td><img src="../docs/images/docked.png" width="240" alt="KeyBar docked at the bottom of the screen"></td>
    <td><img src="../docs/images/horizontal.png" width="240" alt="KeyBar floating as a horizontal bar"></td>
    <td><img src="../docs/images/vertical.png" width="240" alt="KeyBar floating as a vertical bar"></td>
  </tr>
</table>

<p align="center"><sub>Screenshots from a Galaxy Z Flip 7. The round microphone button belongs to a separate voice input app, not to KeyBar.</sub></p>

## Features

- **Editing keys in one row:** cursor, backspace, new line, space and Send, with undo, redo, clipboard actions and select all in a second row that opens on demand
- **Three layouts:** docked at the bottom, floating horizontally, or floating vertically for one-handed use
- **Your own arrangement:** reorder buttons and hide the ones you do not need
- **Adjustable floating bar:** width, height, icon size and background transparency
- **Light and dark colors** that follow the system theme
- **Private by design:** no Android permissions requested, and nothing you enter is stored or sent

Send and some editing actions depend on the app you are writing in. See [Known limitations](#known-limitations).

## Installation

KeyBar requires Android 10 or later.

1. On your phone, download [KeyBar-1.1.1.apk](https://github.com/yon3210/KeyBar/releases/download/keybar-v1.1.1/KeyBar-1.1.1.apk).
2. Open the downloaded file. If Android asks, allow your browser or file manager to install unknown apps.
3. Tap **Install**.

To build KeyBar yourself, see [Building from source](#building-from-source).

## Getting started

1. Open **KeyBar** from the app list.
2. Tap **Enable KeyBar** and turn KeyBar on in the Android keyboard settings. Android shows a general warning that a keyboard may be able to collect what you type. It does this for third-party keyboards; see [Privacy](#privacy) for what KeyBar does.
3. Back in KeyBar, tap **Current keyboard** and choose KeyBar.
4. Try the buttons in the **Input test** field at the bottom of the settings screen.
5. Tap a text field in any app, dictate with your voice input app, and use KeyBar to correct the result.

To go back to another keyboard, long-press **…** and pick it from the list.

How well this works together with a voice input app depends on that app. Android shows only one keyboard at a time, so if your voice input app is itself a keyboard, you have to switch between the two.

---

The sections below describe KeyBar 1.1.1 in detail.

## Buttons

Default layout:

| Row | Buttons, left to right |
|---|---|
| Main row (always visible) | Move cursor left, Move cursor right, Send, New line, Backspace, Space, **…** |
| Extra row (opened with **…**) | Undo, Redo, Paste, Copy, Cut, Select all, Settings |

<img src="../docs/images/docked-open.png" width="280" alt="KeyBar with the extra row open">

| Button | What it does |
|---|---|
| Move cursor left / right | Sends a left or right arrow key. Repeats while held. Does nothing at the start or end of the text, so that focus does not jump to another control. |
| Send | Sends the standard Android "Send" editor action (`IME_ACTION_SEND`) |
| New line | Inserts a line break |
| Backspace | Sends the backspace key. Repeats while held. |
| Space | Inserts a space |
| Undo, Redo, Paste, Copy, Cut, Select all | Asks the current app to perform its own standard editing action |
| Settings (gear) | Opens the KeyBar settings screen |
| **…** | Tap to open or close the extra row. Long-press to open the Android keyboard picker. |

Each button does exactly one thing. If the current app does not support an action, KeyBar does not try another method.

## Display modes

### Docked

The default. KeyBar sits at the bottom of the screen across its full width, and the app above it is resized as with any other keyboard. The docked bar is always horizontal, and its size is fixed.

### Floating

Drag the handle at the top of the bar to lift it off the bottom edge and place it where you like.

- The app underneath is not resized, and touches outside the bar go to the app.
- The bar can be pushed partly off the left or right edge. Enough of it stays on screen to pull it back.
- To dock it again, drag it down to the bottom edge.
- The position is remembered.

### Vertical floating

Turn on **Vertical layout** in the settings. The floating bar then becomes a column: the leftmost button is at the top and the rightmost at the bottom. Icons stay upright.

- The extra buttons open as a second column beside the first. **Extra column** sets the side: **Auto** opens toward the center of the screen, **Left** and **Right** always use that side. If the column would leave the screen, the bar is shifted inward.
- To dock the bar, drag its handle down to the bottom of the screen.
- The horizontal position is remembered separately for the horizontal and vertical layouts.

## Customization

Open the settings with the gear button, or by launching KeyBar from the app list.

### Reorder and hide buttons

Under **Button layout**:

- **Drag** a button to move it. Within a row it is inserted at the new place; between rows it swaps places with the button you drop it on.
- **Tap** a button to hide it. Hidden buttons are dimmed in the settings and removed from the bar, and the remaining ones spread out evenly. Tap again to bring the button back to the same place.
- The **…** and settings buttons cannot be moved or hidden.
- **Reset to default** restores the original order and shows all buttons.

These changes apply to both the docked and the floating bar.

### Size and transparency

Under **Floating mode**. These settings apply only while the bar is floating.

| Setting | Horizontal | Vertical |
|---|---|---|
| Width | 120–480 dp (default 360) | 36–80 dp per column (default 52) |
| Height | 50–90 dp (default 66) | 120–480 dp (default 360) |
| Icon size | 16–40 dp (default 24) | shared with horizontal |
| Background transparency | 0–100 % (default 0) | shared with horizontal |

- Width and height are for the whole bar, including the handle, while the extra buttons are closed. Horizontal and vertical values are stored separately.
- The bar is kept within the screen. It is also kept long enough to give each button at least 30 dp, and icons are limited to the size of their buttons, so a very small or large setting may not be applied exactly.
- Transparency affects only the background. The icons stay opaque.

## Supported Android versions

KeyBar requires Android 10 (API level 29) or later and targets API level 37.

It has been tested on an Android 17 emulator and used on a Samsung Galaxy Z Flip 7. Other devices and older Android versions have not been tested.

## Permissions

KeyBar requests no Android permissions. In particular, it has no internet, microphone or accessibility service access, and it does not use the "display over other apps" permission for floating mode.

Two entries in the manifest may look like permissions:

- `BIND_INPUT_METHOD` protects the keyboard service so that only the Android system can connect to it. Every Android keyboard declares it.
- A `<queries>` entry lets the settings screen see other installed keyboards, so that it can show the name of the current one.

## Privacy

- KeyBar does not store, log or transmit the text you enter. Without the internet permission it has no direct network access.
- When you press a cursor button, KeyBar checks whether there is a character next to the cursor and whether text is selected. The result is used only to decide whether to send the arrow key.
- Copy, cut and paste are carried out by the app you are editing in. KeyBar does not read the clipboard itself.
- Text in the **Input test** field is not saved.
- KeyBar stores only its own settings on the device: button order, hidden buttons, position, layout, sizes and transparency. Android app backup is turned off for KeyBar (`allowBackup="false"`).

This covers KeyBar only. Your voice input app and the apps you write in have their own policies.

## Known limitations

- **Send does not work in every app.** Some apps ignore the standard Send action. In the Claude app for Android, for example, it had no effect when tested in December 2026, and the app's own send button is needed.
- Undo, redo and the other editing actions work only where the current app supports them. The effect of New line can also differ between apps, for example in single-line fields.
- At the start or end of the text, the cursor buttons rely on what the app reports about its text. In apps that do not report it, the arrow key is sent anyway and may move focus.
- There are no letter, number or symbol keys. Keep another keyboard enabled for typing, for example for passwords.
- On devices with gesture navigation, dragging a floating bar at the very edge of the screen may conflict with the back gesture. KeyBar asks Android to exclude the handle, but this has not been confirmed on all devices.
- The settings screen is in English only.
- Use with TalkBack has not been tested. The buttons do have text labels.

## Building from source

Requirements: JDK 17 or later and the Android SDK (platform 37). Set `ANDROID_HOME`, or put `sdk.dir` in `local.properties`.

```bash
# Run from the repository root
./gradlew :keybar:assembleDebug
adb install -r keybar/build/outputs/apk/debug/keybar-debug.apk
```

This creates a debug-signed APK. Android does not install an APK over one that was signed with a different key, so to switch between your own build and a release, uninstall KeyBar first. Uninstalling also deletes its settings.

## Third-party software and licenses

KeyBar uses no third-party libraries beyond the Kotlin standard library.

| Component | Use | License |
|---|---|---|
| [Kotlin standard library](https://github.com/JetBrains/kotlin) 2.2.10 | Included in the app by the Kotlin build tools | Apache License 2.0 |
| [JetBrains annotations](https://github.com/JetBrains/java-annotations) 13.0 | Dependency of the Kotlin standard library | Apache License 2.0 |
| [Lucide](https://lucide.dev) 1.92.0 | Button icons, converted from the official SVG files to Android vector drawables | ISC License; some icons derive from Feather (MIT License). See [LICENSE-lucide.txt](../LICENSE-lucide.txt). |
