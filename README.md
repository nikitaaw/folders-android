# Папки (folders)

Android-приложение, которое повторяет виджет `folders` из [omalauncher](https://github.com/SimonSchubert/omalauncher):
берёт **установленные приложения** телефона и раскладывает их по **дереву папок** — автоматически по
ключевым словам, а дальше как угодно вручную.

<img src="dist/icon.png" width="120" alt="иконка">

**APK:** [`dist/folders.apk`](dist/folders.apk) · 61 КБ · версия 1.1 · minSdk 26 · targetSdk 34

## Что умеет

- **28 категорий, 540 ключевых слов, 31 папка** по умолчанию: работа, разработка, AI, почта, сообщения,
  медиа, музыка, фото, видео, инструменты, браузеры, система, VPN, игры, книги, финансы, маркет,
  транспорт, дом и быт, магазины, прочее. Первое совпадение по имени/пакету выигрывает, остальное — в «прочее».
- **Три вида**: дерево (📁/📂, счётчики с вложенными, превью иконок), значки, список.
- **Переносы**: долгое нажатие на ярлыке → выбрать папку; «вернуть в авто» отменяет ручной перенос.
- **Папки**: создать (до 3 уровней), переименовать, переместить, удалить с содержимым; сортировка ↑/↓
  среди соседей в режиме «изменить».
- **Поиск** внутри папки, хлебные крошки, счётчики.
- **Конфигурации** — снимки дерева: сохранить, заменить по имени, вернуть с подтверждением.
- Список обновляется сам при установке/удалении приложений, раскладка хранится в `folders.json` приложения.
- Тёмная и светлая тема (Material DeviceDefault), русский интерфейс.

<table>
<tr>
<td><img src="dist/preview-light.png" alt="иконка на светлом фоне"></td>
</tr>
</table>

## Установка

1. Скачать [`dist/folders.apk`](dist/folders.apk) на телефон.
2. Открыть файл в «Файлах»/проводнике, разрешить установку из этого источника.
3. Если Play Protect предупредит — «Всё равно установить» (APK подписан самодельным ключом).

Обновления ставятся поверх: ключ тот же, данные сохраняются.

## Сборка

Gradle и `aapt2` **не нужны**: под arm64 Linux готового `aapt2` нет, поэтому всё делается напрямую.

```sh
./build.sh            # -> build/folders.apk
```

Нужно: JDK 17, `android.jar` (platform 35) и `d8.jar`/`apksigner.jar` (build-tools 34) в `$SDK`
(по умолчанию `/root/android-sdk`).

Как это работает:

1. `javac` — Java 8, без AndroidX/Compose, UI на классических `View`.
2. `d8` — dex.
3. `tools/axml.py` — компилятор `AndroidManifest.xml` в бинарный XML (с `resources.arsc`-ссылками).
4. `tools/arsc.py` — сборка `resources.arsc` (один `drawable: icon`); кладётся в APK без сжатия и с
   выравниванием 4 байта, как требует targetSdk 30+.
5. `tools/icon.py` — иконка 432×432 (папка с деревом), Pillow, суперсэмплинг ×4.
6. `apksigner` — подпись v2/v3.

Проверка:

```sh
sh $SDK/cmdline-tools/latest/bin/apkanalyzer apk summary build/folders.apk
sh $SDK/cmdline-tools/latest/bin/apkanalyzer manifest print build/folders.apk
sh $SDK/cmdline-tools/latest/bin/apkanalyzer resources value --config default \
   --type drawable --name icon build/folders.apk
```

## Структура

| Путь | Назначение |
|---|---|
| `src/app/folders/MainActivity.java` | весь UI: дерево, значки, список, переносы, диалоги, снимки |
| `src/app/folders/data/FoldersData.java` | 28 категорий, 540 ключевых слов, дерево по умолчанию, `classify()` |
| `src/app/folders/data/Store.java` | JSON-хранилище `filesDir/folders.json` |
| `src/app/folders/data/Model.java` | `Folder`, `AppRef`, `Snapshot` |
| `src/app/folders/ui/Ui.java` | dp, палитра, скругления, ripple |
| `tools/axml.py` | манифест → бинарный XML + дамп |
| `tools/arsc.py` | `resources.arsc` + дамп |
| `tools/icon.py` | генерация иконки |
| `docs/TZ.md` | техническое задание (подробно) |
| `docs/PROMPT.md` | промпт для сборки того же приложения в Android Studio/агентом |
| `docs/categories.json` | категории и ключевые слова в JSON |

## Ограничения

- Иконка legacy PNG, без adaptive-icon: на лаунчерах с маскировкой может оказаться на светлой подложке.
- «Развернуть всё» грузит все иконки синхронно — на 300+ приложениях возможна пауза.
- Подпись отладочным ключом (`build/debug.keystore`, пароль `android`, в репозиторий не входит).
- Нет виджетов, ярлыков на домашний экран и drag & drop — только само приложение.

## Лицензия

MIT — см. [LICENSE](LICENSE).
