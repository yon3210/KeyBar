<div align="center">

<img src="docs/images/icon.svg" width="96" alt="KeyBar"> <img src="docs/images/icon-cover.svg" width="96" alt="KeyBar Cover">

# KeyBar

**Your voice typing companion.**

English | [日本語](README.ja.md)

</div>

Android apps that provide only editing buttons, for fixing, breaking, pasting and sending text you dictated with a voice input app. They have no letter keys and no speech recognition. This repository contains two apps.

| | KeyBar | KeyBar Cover |
|---|---|---|
| Use | An auxiliary keyboard for everyday use | An editing bar for the cover screen of a closed Galaxy Z Flip7 |
| How it works | A standard Android keyboard (IME) | An accessibility service and [Shizuku](https://shizuku.rikka.app/) |
| Android | 10 or later | 13 or later |
| Permissions | None | Needs the accessibility service and Shizuku access |
| Details | [keybar/README.md](keybar/README.md) | [cover/README.md](cover/README.md) |

Neither app has the internet permission, and neither stores or sends what you type. If you are unsure, start with KeyBar, which is easier to set up.

Download the APKs from [Releases](../../releases).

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
