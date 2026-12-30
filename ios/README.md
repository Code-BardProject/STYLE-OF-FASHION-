# iOS-приложения (`стиль-мод/iOS/`)

Папка предназначена для двух отдельных iOS-приложений **«Стиль Моды»**:

- **`стиль-мод/iOS/стиль-мода.IPA`** — приложение покупателя (`com.aistudio.kronamebel.xqvrkm`)
- **`стиль-мод/iOS/ADMIN-стиль-мод.IPA`** — приложение администратора (`com.aistudio.stilmody.admin`)

## Как получить готовые `.IPA`

Сборка iOS-приложений требует **macOS + Xcode** (в облачном Linux-контейнере сборка `.IPA` физически невозможна, поэтому здесь нет фиктивных файлов).

1. **Через GitHub Actions**: запустите workflow `.github/workflows/build-ios-ipa.yml` (выполняется на `macos-latest`). Готовые `стиль-мода.IPA` и `ADMIN-стиль-мод.IPA` будут сохранены в `стиль-мод/iOS/` и загружены в артефакты сборки.
2. **Локально на macOS**: используйте готовую Capacitor-конфигурацию в `стиль-мод/ios/`:
   ```bash
   cd стиль-мод
   npm install && npm run build
   cd ios
   npm install
   npx cap add ios
   npm run sync:user    # или npm run sync:admin
   npm run open:ios     # Xcode: Product → Archive → Distribute App
   ```
   Экспортированные `.IPA` поместите в `стиль-мод/iOS/` как `стиль-мода.IPA` и `ADMIN-стиль-мод.IPA`.
