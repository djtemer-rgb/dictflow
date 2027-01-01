# Сборка DictFlow

Нужны JDK 17 или совместимая версия, Android SDK Platform 36 и Build Tools 36.0.0. Задайте ANDROID_HOME или sdk.dir в local.properties. Из корня репозитория выполните

```sh
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```

Debug устанавливается отдельно с суффиксом .test. Результаты лежат в app/build/outputs/apk/. Release без подписи, для собственной сборки используйте свой ключ. Скрипт release.sh предназначен для владельца ключа. Для обновления официальной версии нужна исходная подпись.

В проект входит готовая ARM64-библиотека. Для замены используйте native.sh на macOS с NDK 28.2.13676358, исходниками TinyASR c2e03f2 и собранной для Android ARM64 libtinyasr.a. Веса в Git не входят.

## Основные файлы в app/src/main

- assets/model.json и java/app/recflow/Pack.java — загрузка и проверка файлов.
- cpp/tiny.c, TinyAsr.java и PhraseDecoder.java — JNI, распознавание и разделение фраз.
- Home.java и Art.java — экраны, история и графика.
- FloatMic.java и Writer.java — микрофон, панель и активный редактор.
- Vault.java и Profiles.java — ключи и провайдеры.

Для теста checks/live-edit.sh нужен отдельный эмулятор API 36, ANDROID_SERIAL вида emulator-5554 и собственный речевой образец в files/qa.pcm отладочной версии (mono PCM16 LE, 16 кГц). Дополнительные условия указаны в начале скрипта. Это ручной сценарий с фиксированными координатами.

Ролик и обложки можно пересобрать из docs/media командой python3 render.py на macOS с Pillow, Arial и FFmpeg.
