# Готовые APK (`стиль-мод/apk/`)

**Важно:** платформа **AI Studio** автоматически не сохраняет бинарные файлы `*.apk` при перезапуске контейнера и синхронизации проекта с браузером.

Чтобы получить оба готовых APK (`стиль-мода.apk` и `ADMIN-стиль-мода.apk`):
1. Синхронизируйте проект в **GitHub** — workflow `.github/workflows/build-apk.yml` автоматически соберёт оба файла и выложит их в **Actions → Artifacts**.
2. Либо скачайте **Export ZIP** и соберите локально:
```bash
./gradlew :app:assembleDebug :admin:assembleDebug
```
