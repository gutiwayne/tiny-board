# Tiny Board

**A private Android keyboard with voice typing powered by [TinyASR](https://github.com/dkaraush/tinyasr), Telegram's open-source speech recognition. Everything runs on your phone.**

Speak in Spanish or English and the text is written on the device. The keyboard cannot send your voice or what you type anywhere: it **does not have the Internet permission**, so Android does not let it connect.

[<img src="https://raw.githubusercontent.com/Kunzisoft/Github-badge/main/get-it-on-github.png" alt="Get it on GitHub" height="54">](https://github.com/gutiwayne/tiny-board/releases/latest)
[<img src="https://raw.githubusercontent.com/ImranR98/Obtainium/main/assets/graphics/badge_obtainium.png" alt="Get it on Obtainium" height="54">](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/gutiwayne/tiny-board)

## Privacy

- **No connection.** There is no Internet permission in the app. You can check it in the Android settings or in the APK.
- **No third parties.** No servers, accounts, ads, analytics or trackers.
- **Voice stays on the phone.** The TinyASR model, from [Telegram's page on Hugging Face](https://huggingface.co/TelegramMessenger/TinyASR), is inside the APK, so dictation works from the first minute, even in airplane mode.
- **Public code.** You can read it, change it and build it yourself. Releases are built from this repository by GitHub Actions and come with a checksum.

Some buttons, such as the ones to get more dictionaries or to pay FUTO, open a web page in your browser. Nothing is opened unless you tap them.

## Where it comes from

Tiny Board is an **unofficial, modified version of [FUTO Keyboard](https://github.com/futo-org/android-keyboard)**. It is not made, endorsed or supported by FUTO or Telegram. Please report problems with Tiny Board [here](https://github.com/gutiwayne/tiny-board/issues), not to them.

## What is different

- **Voice input uses TinyASR, by Telegram, instead of Whisper.** This is the main difference.
- Dictation works in **Spanish** or **English**. It starts with the language of the keyboard, and the ES / EN buttons change it while you speak. English words inside a Spanish sentence are recognized less reliably. Other languages can still be typed, but not dictated.
- Swipe typing uses the older algorithm already present in FUTO Keyboard. The current one depends on a GPL-3.0 library, which cannot be combined with the license of this project.
- Its own name, icon and application ID, so it can be installed next to FUTO Keyboard.

Everything else comes from FUTO Keyboard, including the option to pay FUTO for their work.

## Install

Download `tiny-board-X.Y.Z.apk` from the [latest release](https://github.com/gutiwayne/tiny-board/releases/latest) (under **Assets**) and open it on your phone, or add this repo to [Obtainium](https://obtainium.imranr.dev) to get updates automatically. Android 7.0 or later is needed. Check the file against the `.sha256` next to it.

Releases are signed with this certificate (SHA-256):

```
79b2ed61158b7272dd2b9bf0ee310d70d926d4dbb56a9e2e4ce1ae509b92e588
```

## Build

You need JDK 21, the Android SDK with NDK 28.2.13676358, and [rustup](https://rustup.rs).

```
git clone --recursive https://github.com/gutiwayne/tiny-board.git
cd tiny-board
./tools/tinyasr/fetch.sh    # TinyASR sources and models, pinned and checked by hash
./tools/tinyasr/build.sh    # TinyASR library for each Android ABI
./gradlew assembleUnstableDebug
```

## Branches

- `tiny`: Tiny Board.
- `master`: an unmodified copy of FUTO Keyboard, used to merge its updates.

## License

FUTO Keyboard and the changes made here are under the [FUTO Source First License 1.1](LICENSE.md), which only allows non-commercial use and distribution. The source is public, but this is not an open-source license. TinyASR is open source, under Apache-2.0. The original AOSP keyboard code is under Apache-2.0, see [NOTICE](NOTICE). Other components are listed in [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md) and in the credits screen of the app.

FUTO is a trademark of its owner. It is only used here to say where the code comes from.
