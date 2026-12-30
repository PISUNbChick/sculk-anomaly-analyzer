# Sculk Anomaly Analyzer 2.0.0

Fabric • Minecraft Java Edition • Русский / English

| Minecraft | Мод / Mod | JDK | Fabric Loader | Fabric API | Gradle |
| --- | --- | --- | --- | --- | --- |
| 1.20.1 | 2.0.0+1.20.1 | 17 | 0.16.14 | 0.92.1+1.20.1 | 8.8 |
| 26.3 | 2.0.0+26.3 | 25 | 0.20.1 | 0.170.0+26.3 | 9.6.0 |

## Установка

Сделайте резервную копию мира. Уберите прежний JAR из папки mods, установите Fabric API и один JAR мода для вашей версии Minecraft. На клиенте и сервере используйте одну сборку. Существующие ID сохранены. Перенос старых миров вручную не проверялся.

[Рецепты](CRAFTING_RECIPES.md) · [Что изменилось](CHANGELOG.md) · [Проверка](VERIFICATION.md) · [Замена моделей](MODELS.md)

## Первое исследование

1. Соберите ПК на верстаке или установите в одну клетку монитор, системный блок, мышь и клавиатуру. ПКМ пустой рукой открывает станцию. Радиусы сканирования — 5 и 10 блоков. Радар показывает срезы по высоте. Портативный детектор включается ПКМ в воздухе, если держать его в основной руке.
2. Возьмите журнал во вторую руку. ПК сохраняет замеры. На вкладке журнала можно читать наблюдения и редактировать собственные заметки. Доступна также команда `/sculk_note текст`. Журнал хранит последние 24 страницы, запись вручную ограничена 120 символами.
3. Откройте микроскоп и поместите в слот один образец. Подходят скалк, жила, оба сенсора, катализатор и крикун. Схема и вывод меняются сразу. Если журнал в руке, новая запись появляется и в нём. Повторы пропускаются, пока запись хранится в журнале. Если вставили образец без журнала, откройте прибор с журналом в руке. Заберите образец после исследования или оставьте его в микроскопе.
4. Разместите дистанционные датчики и станцию мониторинга в одном измерении. ПКМ по датчику показывает график 24 последних сигналов в радиусе 10 блоков. ПКМ по станции открывает сводку до восьми ближайших доступных датчиков в радиусе 64 блоков, по одному на страницу. Откройте сводку снова для обновления. Выгруженные чанки пропускаются.
5. Поставьте подавитель рядом с прибором или очагом. Он сразу включён. ПКМ переключает состояние. Если источник вибрации или принимающий прибор находится в пределах восьми блоков, сейсмограф и дистанционный датчик пропускают сигнал. Защита также распространяется на обе точки дополнительного роста. Ванильные сенсоры, крикуны, катализаторы и поведение Хранителя работают как обычно.

## Настройка роста

Сервер создаёт `config/sculk_analyzer.properties`. В одиночной игре используется папка config профиля. Измените файл при выключенной игре или сервере и запустите снова.

| Параметр | По умолчанию | Назначение |
| --- | --- | --- |
| enabled | true | false отключает только дополнительный рост |
| startDay | 10 | Индекс дня от 0 до 1 000 000 |
| dailyGrowth | 0.04 | Доля ежедневного прироста от 0 до 1 |
| intervalTicks | 100 | Тиков на одну базовую попытку, от 20 до 72 000 |
| maxMultiplier | 8 | Предел множителя от 1 до 20 |
| checksPerTick | 4 | Бюджет проверяемых позиций-кандидатов за тик, от 1 до 16 |

День равен целой части времени обычного мира, делённого на 24 000. До тика 240 000 действуют только ванильные правила. Затем базовая частота попыток умножается на `min(8, 1.04^(день − 10))`. При 20 TPS это одна попытка примерно раз в пять секунд в день 10 и до 1,6 попытки в секунду после достижения предела. Успех зависит от наличия свободных мест. При переводе часов назад частота пересчитывается. Некорректный формат числа отключает дополнительный рост до исправления и перезапуска.

Механика работает в обычном мире при наличии игроков. Сервер запоминает до 512 очагов в памяти, получает их при загрузке скалковых блоков с данными и выборочно проверяет несколько позиций около игроков. Один тик допускает не более одной попытки роста на мир. Проверяются только уже загруженные чанки. Жила появляется в воздухе поверх камня, глубинного сланца, туфа или капельникового блока. Исходная порода, постройки и содержимое контейнеров сохраняются. Жила может появиться и на камне, поставленном игроком. Отключение механики оставляет ранее выросшие жилы на месте.

## Build and play

Back up your world and install the matching Fabric Loader, Fabric API and gameplay JAR on both client and server. Remove older versions of the mod first. The research tab contains the equipment. Use the same game version and JDK as the row above.

- Craft the four workstation parts or place them together. Right-click with an empty hand to scan at radius 5 or 10 and browse radar layers. Toggle the handheld detector in the air with the main hand.
- Keep a journal in your off hand to save scans and microscope findings. Examine one of six sculk specimens, then retrieve it or leave it in the instrument. A journal keeps 24 pages. Observations are read-only and unique while retained. Personal notes are editable.
- Place sensors within 64 blocks of a monitoring station. Right-click a sensor for its last 24 vibration readings within 10 blocks. Reopen the station to refresh up to eight loaded sensors. An enabled suppressor blocks mod instrument events and extra growth within eight blocks. Right-click to toggle it.
- In the Overworld, day index 10 starts additive vein growth in empty space above stone, deepslate, tuff or dripstone blocks. The base attempt rate of once per 100 ticks increases by 4% per in-game day up to 8×. Only loaded chunks are used. Existing blocks remain in place. Set `enabled=false` in `config/sculk_analyzer.properties` and restart to disable extra growth.

Run the commands from the extracted source directory. Use `gradlew.bat` on Windows. The game tests use a separate temporary world, with test code excluded from the gameplay build.

| Minecraft | Build | GameTest |
| --- | --- | --- |
| 1.20.1 | `./gradlew build` | `./gradlew -PgameTest runGameTest` |
| 26.3 | `./gradlew build` | `./gradlew -PportTest runGameTest` |

The gameplay JAR is in `build/libs`. Run `python3 verify_release.py` from the source directory to validate its resources and metadata.

Copyright © 2026 Insuryx. [All Rights Reserved](LICENSE).
