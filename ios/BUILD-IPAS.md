# Сборка IPA для iOS (требуется macOS + Xcode + CocoaPods)

В проекте два Xcode-проекта:

| Папка | Приложение | Bundle ID |
|---|---|---|
| `ios/App` | Стиль Моды (пользователи) | `com.aistudio.kronamebel.xqvrkm` |
| `ios/AppAdmin` | ADMIN-стиль-мода | `com.aistudio.stilmody.admin` |

## Шаги для каждого приложения

```bash
# 1. Установить поды (из корня репозитория один раз: npm install)
cd ios/App        # или ios/AppAdmin
pod install

# 2. Открыть в Xcode
open App.xcworkspace

# 3. В Xcode: выберите Target → Signing & Capabilities → укажите Team
#    (нужен Apple Developer аккаунт для подписи)

# 4. Product → Archive → Distribute App → App Store Connect / Ad Hoc / Development
#    Полученный .ipa положите в корень репозитория:
#      стиль-мода.IPA        (из ios/App)
#      ADMIN-стиль-мод.IPA   (из ios/AppAdmin)
```

> На Windows IPA собрать нельзя — только на Mac. Web-сборка (`dist/`) уже лежит
> в `ios/App/App/public` и `ios/AppAdmin/App/public`.
