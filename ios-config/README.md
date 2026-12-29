# iOS-приложения (`.ipa`)

Папка содержит готовую **Capacitor**-конфигурацию для сборки двух отдельных iOS-приложений:
- **`стиль-мода.ipa`** — покупательское приложение (`com.aistudio.kronamebel.xqvrkm`)
- **`ADMIN-стиль-мода.ipa`** — приложение администратора (`com.aistudio.stilmody.admin`)

## Как собрать `.ipa` (требуется macOS + Xcode)

```bash
cd стиль-мод
npm run build

cd ios
npm install
npx cap add ios
npm run sync:user    # или npm run sync:admin
npm run open:ios     # Далее в Xcode: Product → Archive → Distribute App
```

> В облачном Linux-контейнере нет macOS и Xcode, поэтому файлы `.ipa` здесь не скомпилированы.
