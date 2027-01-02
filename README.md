English · **[Русский](README.ru.md)**

# DictFlow · Offline voice typing for Android

[![DictFlow — Speak. Your words appear.](docs/media/cover-en.png)](https://github.com/djtemer-rgb/dictflow/releases/download/v0.2.5/DictFlow-en.mp4)

**[Download APK · 1.16 MB](https://github.com/djtemer-rgb/dictflow/releases/download/v0.2.5/DictFlow-0.2.5-arm64.apk)** · [Watch the 25-second demo](https://github.com/djtemer-rgb/dictflow/releases/download/v0.2.5/DictFlow-en.mp4) · [All releases](https://github.com/djtemer-rgb/dictflow/releases)

Free · Android 10+ · ARM64 · Dictate in English, Russian or Ukrainian

**Your first words appear before you finish the sentence.** Place the cursor in a note or chat, tap the floating waveform and speak. DictFlow types right where you would use the keyboard.

![Voice typing, a correction during a pause, moving the cursor and floating controls](docs/media/demo-en.gif)

*This animation illustrates how dictation works. Speed depends on your phone, language and background noise. The first words may take about a second to appear.*

## What you can do

- **Keep the last 50 dictations by default.** Choose **50**, **100** or **Custom** in Settings → Dictation history. The oldest automatic entries expire first. Manual notes, saved edits and entries from earlier versions are kept separately from this limit.
- **Lost the cursor?** By default, DictFlow copies the full transcript to the clipboard when you stop, even if the text field loses focus. Tap the field again and choose **Paste**. To turn off automatic copying, go to **Settings → Text input → Copy after stopping**.
- **Dictate offline, even on a budget phone.** The compact TinyASR INT4 model runs on your device. Once downloaded, it works on a plane, underground or away from coverage. No account, subscription or API key required.
- **Pause to refine a phrase.** Live text is a draft. DictFlow may rewrite the last few words or adjust punctuation as you pause. Let it finish before sending your message.
- **Pick up at the cursor.** Move the cursor, edit a word or select text to replace. Clear the selection and keep speaking in the same field.
- **Move the controls out of the way.** Choose a button size and drag the icon or the recording timer. Pause, resume or stop at any time. Each recording supports up to three minutes of speech, excluding pauses.
- **Switch languages.** Choose English, Russian or Ukrainian. For automatic English and Russian detection, use TinyLID and pause briefly between languages.
- **Edit notes and copy in one tap.** Control history, copying after recording, live insertion and previews independently. The clipboard gets the transcript without edits made in another app.

![DictFlow on Android — Notes, Model and Settings](docs/media/screens-en.png)

## Where your audio goes

| Mode | How it works |
| --- | --- |
| **TinyASR only** | Your voice stays on your phone. DictFlow neither uploads the recording nor saves an audio file. |
| **Groq** | Add your API key under **Model → Providers and keys**. After you stop, Groq receives the recording to refine the text. |
| **Custom provider** | Enter a full HTTPS URL for an OpenAI-compatible transcription endpoint, a model name and your API key. The server you select processes the recording. |

Live typing always runs locally. If you enable cloud refinement, DictFlow sends the audio, language code and prompt after you stop. Provider terms and fees may apply. If the request fails, you keep the local transcript. Choose **TinyASR only** to disable uploads.

## Get started

1. [Install the signed APK](https://github.com/djtemer-rgb/dictflow/releases/tag/v0.2.5). Choose **English** or **Русский**. On a fresh install this also sets your initial dictation language. The **EN / RU** switch at the top changes only the interface. Use **Settings → Dictation language** to change speech recognition.
2. Open **Model → Download**. The APK includes the engine. The base model downloads separately (about 36 MB, 41.3 MB installed). TinyLID adds about 3.9 MB to the download, bringing installed model storage to 45.7 MB. Wait for **Installed**.
3. In **Settings**, tap **Enable dictation**, allow microphone access and enable **DictFlow · Text input** under Android Accessibility. If Android restricts access, check the APK source and app permissions.
4. Tap a text field, then the waveform. Try **All editors** for custom fields. Password fields are excluded. Compatibility varies by editor, and rich text may lose formatting.

> The accessibility service has broad access to the interface to find the active field and insert text. The keyboard and destination app may see what you dictate. For sensitive notes, turn off history and copying after recording. Delete existing notes manually.

<details>
<summary>If the model download fails</summary>

Try the Hugging Face mirror in the app or download the [weights](https://raw.githubusercontent.com/dkaraush/tinyasr/c2e03f26442ab2e4b9e14c3919a85eede2f86d84/models/en-ru-uk.tzf.gz), [voice detector](https://raw.githubusercontent.com/dkaraush/tinyasr/c2e03f26442ab2e4b9e14c3919a85eede2f86d84/models/silero_vad.onnx.gz) and [paragraph model](https://raw.githubusercontent.com/dkaraush/tinyasr/c2e03f26442ab2e4b9e14c3919a85eede2f86d84/models/tinypar.tpar.gz). Tap **Select three files** and select them together. Import [TinyLID](https://raw.githubusercontent.com/dkaraush/tinyasr/c2e03f26442ab2e4b9e14c3919a85eede2f86d84/models/tinylid.bin.gz) separately. DictFlow accepts gzip and uncompressed files and verifies SHA-256 checksums. Version 0.2.5 supports this specific local model bundle.

</details>

## Developers

Build with JDK 17, Android SDK 36 and `./gradlew :app:assembleDebug`. See the [build guide in Russian](docs/BUILD.md) for the project layout and native build instructions.

[Report an issue](https://github.com/djtemer-rgb/dictflow/issues) with your phone model, Android version and editor. Leave out API keys and private recordings.

[TinyASR and its official models](https://github.com/dkaraush/tinyasr/tree/c2e03f26442ab2e4b9e14c3919a85eede2f86d84) use [Apache 2.0](app/src/main/assets/tinyasr/LICENSE). Silero VAD uses [MIT](app/src/main/assets/tinyasr/SILERO-LICENSE). See [credits and data sources](app/src/main/assets/tinyasr/ATTRIBUTION.txt). These licenses cover their respective third-party components.
