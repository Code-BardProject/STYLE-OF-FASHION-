# Готовые мобильные приложения (`стиль-мод/apk/` и `стиль-мод/iOS/`)

Раздельные сборки по платформам и ролям:

## Android (`.apk`)
- **`стиль-мод/apk/Стиль-Мода.apk`** — приложение покупателя (`com.aistudio.kronamebel.xqvrkm`)
- **`стиль-мод/apk/ADMIN-стиль-мода.apk`** — приложение администратора (`com.aistudio.stilmody.admin`)

## iOS (`.IPA`)
- **`стиль-мод/iOS/стиль-мода.IPA`** — приложение покупателя (`com.aistudio.kronamebel.xqvrkm`)
- **`стиль-мод/iOS/ADMIN-стиль-мод.IPA`** — приложение администратора (`com.aistudio.stilmody.admin`)

## Сборка

- **Android**: собираются командой `./gradlew :app:assembleDebug :admin:assembleDebug` или автоматически через `.github/workflows/build-apk.yml`.
- **iOS**: требуют macOS + Xcode — собираются через `.github/workflows/build-ios-ipa.yml` на раннере `macos-latest` или локально из `стиль-мод/ios/` с выгрузкой в `стиль-мод/iOS/`.

> **Примечание:** платформа **AI Studio** может удалять бинарные файлы `*.apk` / `*.ipa` при перезапуске контейнера или синхронизации. Для постоянного хранения готовых релизов используйте GitHub Actions Artifacts / Releases или ваш сервер `fashionstylee.duckdns.org`.
