# Готовые APK (`Стиль-Мода.apk` и `ADMIN-стиль-мода.apk`)

**Важно:** платформа **AI Studio** может скрывать или удалять бинарные файлы `*.apk` при сохранении/перезапуске контейнера и синхронизации с браузерным проводником.

Оба Android-модуля (`:app` и `:admin`) полностью рабочие и компилируются без ошибок.

## Способ 1 — Скачать прямо из GitHub (самый надёжный для ОБОИХ APK)
1. В AI Studio нажмите кнопку **GitHub** и синхронизируйте проект в репозиторий.
2. Откройте вкладку **Actions** → **Build Android APKs** (файл `.github/workflows/build-apk.yml` уже добавлен).
3. Дождитесь завершения (~2–4 минуты) и скачайте архив **`stil-mody-apks`**: внутри будут:
   - `Стиль-Мода.apk` (приложение покупателя, `com.aistudio.kronamebel.xqvrkm`)
   - `ADMIN-стиль-мода.apk` (приложение администратора, `com.aistudio.stilmody.admin`)

## Способ 2 — Через меню настроек AI Studio
Используйте **Настройки → Сгенерировать APK / AAB** в верхней панели AI Studio (для основного приложения `:app`).

## Способ 3 — Локально на компьютере
Распакуйте **Export ZIP** и выполните:
```bash
./gradlew :app:assembleDebug :admin:assembleDebug
cp app/build/outputs/apk/debug/app-debug.apk "stal-apk/Стиль-Мода.apk"
cp admin/build/outputs/apk/debug/admin-debug.apk "stal-apk/ADMIN-стиль-мода.apk"
```
