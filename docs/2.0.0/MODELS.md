# Замена моделей в Blockbench

Новые приборы используют обычные JSON-модели блока и отдельные PNG 16×16. Никакой код менять не нужно, если сохранить имена и состояния. Корень всех путей ниже — `src/main/resources/assets/sculk_analyzer/`. Обе ветки используют одинаковые новые модели и текстуры.

| ID после sculk_analyzer | JSON в models/block | Рабочая область в единицах 0–16 |
| --- | --- | --- |
| microscope | microscope.json | от (2,0,2) до (14,15,14) |
| remote_sensor | remote_sensor.json, remote_sensor_active.json | от (3,0,3) до (13,15,13) |
| monitoring_station | monitoring_station.json | от (0,0,0) до (16,14,16) |
| vibration_suppressor | vibration_suppressor.json, vibration_suppressor_active.json | от (2,0,2) до (14,13,14) |

1. Откройте JSON блока в Blockbench как Java Block/Item. Лицевая сторона смотрит на север, к отрицательной оси Z. Сохраните редактируемый проект отдельно как .bbmodel.
2. Экспортируйте Java Block/Item JSON на место соответствующей модели. Оставьте базовый блок в пределах указанных координат, чтобы модель совпадала с выделением. Изменение формы коллизии требует правки Java.
3. Храните PNG в `textures/block/<id>/`. Пример ссылки на текстуру без расширения — `sculk_analyzer:block/microscope/lens`. Сохраните ссылку particle в модели.
4. Вариант active используется при lit=true. У датчика это краткий сигнал, у подавителя — включённое питание. Ориентацию задают варианты facing в `blockstates/<id>.json`. Станция использует одну модель независимо от lit.
5. Инвентарь использует `models/item/<id>.json` со ссылкой на модель блока. В 26.3 также сохраните `items/<id>.json`. Изображения срезов в окне микроскопа задаются в ChamberScreen и не зависят от геометрии прибора.
6. Повторите замену в обеих ветках, соберите каждую и проверьте четыре направления, вид в руке и освещение в клиенте. Для публикации исправленных моделей обновите номер сборки в build.gradle и fabric.mod.json, сохранив ID.

The four new models are replaceable placeholders. Keep the block IDs, north-facing orientation, blockstate variants and body bounds above. The existing user-supplied Blockbench projects for older equipment remain in each source export.
