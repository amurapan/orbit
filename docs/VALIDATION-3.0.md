# Тихо 3.0.0 · Проверка «Орбиты»

Пакет `app.tiho.launcher`, код версии 7 (`versionName 3.0.0`). Минимальный API 26, целевой API 36.

## Сборка и подпись

- На JDK 17 выполнены `:app:assembleRelease`, `:app:assembleDebug`, `:app:assembleDebugAndroidTest`, `:widget-fixture:assembleDebug`, `:app:testDebugUnitTest` и `:app:lintRelease` (0 ошибок). В выпускном APK включены R8 (`minifyEnabled true`) и удаление лишних ресурсов (`shrinkResources true`).
- Выравнивание `zipalign` и подпись `apksigner` выполнены для [tiho-3.0.0.apk](../artifacts/tiho-3.0.0.apk). Отпечаток сертификата SHA-256 совпадает с версиями 1.4.0 и 2.0.0. Контрольная сумма APK записана в [SHA256SUMS](../artifacts/SHA256SUMS).
- На эмуляторе `Tiho_API35` (Android 15) проверено обновление `tiho-3.0.0.apk` (код версии 7) поверх установленной версии `2.0.0` (код версии 6) без очистки данных, а также запуск `MainActivity`.

Отпечаток сертификата SHA-256:

```text
5b2fc871bec0ce5abadd88a85f5d1199e9bedb691f1b89dd7c6335678a4706f2
```

Контрольная сумма `artifacts/tiho-3.0.0.apk`:

```text
986dfab53d250cacc39542fae6588daa27c03fa03148d46c3a004f6968d55858
```

## Автоматические проверки

- 18 модульных тестов JUnit (`:app:testDebugUnitTest`):
  - 11 тестов поиска ([SearchTest](../app/src/test/java/app/tiho/launcher/SearchTest.java)): точное совпадение, префикс, исходное имя после переименования, диакритика, кириллица, транслитерация и раскладка.
  - 7 тестов орбиты ([OrbitTest](../app/src/test/java/app/tiho/launcher/OrbitTest.java)): распознавание 6 направлений, отмена в центре, гистерезис у границ секторов, сохранение позиций при удалении и добавлении, схлопывание пустых страниц, обмен мест и рандомизированное тестирование инвариантов.
- Все 69 инструментальных проверок [StateChecks](../app/src/androidTest/java/app/tiho/launcher/StateChecks.java) прошли на эмуляторе Android 15 (`Tiho_API35`) в изолированных настройках: начальный подбор избранного, пустое избранное, порядок, рабочий профиль, миграция и восстановление JSON (включая `orbitSlots`), отказ от повреждённого файла без частичной записи, привязки виджетов, EXIF-поворот фото, отложенное обновление и проверка типографики подписей.

## Как повторить

```bash
export JAVA_HOME=/path/to/jdk-17
./gradlew "-Dorg.gradle.java.home=$JAVA_HOME" :app:testDebugUnitTest :app:lintRelease :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w app.tiho.launcher.test/app.tiho.launcher.StateChecks
```

Для выпуска подписанного APK:

```bash
JAVA_HOME=/path/to/jdk-17 bash scripts/build-release.sh
```

## Границы проверки

- На физическом устройстве, в сценариях рабочего профиля с администратором и на Android 8.0 (`Tiho_API26`) сборка 3.0.0 в этой сессии не запускалась.
- Отдельные автоматизированные UI-сценарии для «Орбиты» (`scripts/orbit-*.py`) не создавались; ранее сделанные снимки экрана версии 3.0.0 сохранены в `artifacts/orbit-*.png`.
