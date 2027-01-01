# План переделки моделей DroneAge

Правило: **один элемент = один проход**. Не переделывать всё одним скриптом.
Для каждого элемента: анализ → модель/текстуры → рендер-превью (3/4 + сбоку) → проверка
загрузки/UV/углов/копиланарных граней → `.bbmodel` + экспорт в ресурсы → сборка → коммит.

## Критерии готовности элемента
- Углы поворота только `-45, -22.5, 0, 22.5, 45` (иначе Minecraft не грузит модель — фиолетово-чёрные квадраты).
- Все текстуры существуют в jar; ни одной ссылки на отсутствующий файл/алиас.
- UV: материалы тайлятся по площади грани (1 единица модели = 1 пиксель текстуры), полная UV-развёртка `0..16` только у экранов/декалей/сеток солнечных панелей.
- Модель читаемая в профиль и в 3/4, а не набор одинаковых кубов; цвета и материалы разные.
- 0 coplanar/near/duplicate граней по `find_coplanar_faces.mjs`.
- Обновлены `.bbmodel` в `fpv_assets_research\bbmodels` и экспортированные JSON/OBJ.
- Превью сохранено в `fpv_assets_research\previews\`.
- Зелёные тесты и сборка jar; jar развёрнут в `%APPDATA%\.minecraft\versions\FPV-1.21.1\mods`.

## Этап 0. Аварийные фиолетово-чёрные модели (невалидные углы поворота)
- [x] 0.1 `rover_tracked` — углы ±30 заменить на ±22.5 (JSON + bbmodel + генератор).
- [x] 0.2 `solar_panel` / `solar_panel_active` — 20° заменить на 22.5°.
- [x] 0.3 `field_marker` — 24° заменить на 22.5°.
- [x] 0.4 `dispatch_terminal` — -16° заменить на -22.5°.

## Этап 1. Роботы и роверы на CC0-ассетах (Blender/GLB → OBJ/MTL/JSON)
- [x] 1.1 `robot_dog` — `mint_robot_dog.glb` (текстурированный ассет), нормализовать масштаб/центр, OBJ+MTL+PNG, JSON display для предмета и рендерера.
- [x] 1.2 `humanoid` — `carve_cargo_courier.glb` (вершинные цвета → палитра/атлас), поза стоя, масштаб под 1.8 блока.
- [x] 1.3 `rover_courier` — `carve_parcel_rover.glb` или детализированный ровер + грузовая корзина.
- [x] 1.4 `rover_farmer` — `mint_farm_robot.glb` или ровер + бак/штанги.
- [x] 1.5 `rover_miner` — `mint_tracked_rover_robot.glb` или гусеничный ровер + буровая.
- [x] 1.6 Проверить `RobotRenderer`/`RoverRenderer` масштаб и посадку на землю после замены моделей.

## Этап 2. Блоки (по одному, с нормальным UV и текстурами)
- [x] 2.1 `drone_dock` + `drone_dock_active`
- [x] 2.2 `dispatch_terminal`
- [x] 2.3 `nav_beacon` + `nav_beacon_active`
- [x] 2.4 `solar_panel` + `solar_panel_active`
- [x] 2.5 `parcel_locker`
- [x] 2.6 `field_marker`
- [x] 2.7 `quarry_marker`

## Этап 3. Модули (по одному, разные силуэты и палитры, UV без растяжения)
- [x] 3.1 `module_signal_relay`
- [x] 3.2 `module_ew_jammer`
- [x] 3.3 `module_liquid_tank`
- [x] 3.4 `module_drill`
- [x] 3.5 `module_manipulator`
- [x] 3.6 `module_sprayer`
- [x] 3.7 `module_seeder`
- [x] 3.8 `module_harvester`
- [x] 3.9 `module_weeder`
- [x] 3.10 `module_lumberjack`
- [x] 3.11 `module_aquatic_collector`
- [x] 3.12 `module_ore_scanner`

## Этап 4. Ручные устройства
- [x] 4.1 `route_tablet`
- [x] 4.2 `ore_scanner`
- [x] 4.3 `laser_designator`

## Этап 5. Проверка и упаковка
- [x] 5.1 `firmware_courier/farmer/miner`, `battery_4s_2200/6s_3000` — проверить, что текстуры не сплющены и модели читаемы.
- [x] 5.2 Все `.bbmodel` / OBJ в Blockbench, 0 конфликтов.
- [x] 5.3 Полный прогон тестов, сборка jar, деплой, превью-лист всех переделанных моделей.


## Итог прохода
- Все новые блоки (этап 2), модули (этап 3) и ручные устройства (этап 4) переведены на попиксельное авто-UV (1 единица модели = 1 пиксель текстуры), полные UV оставлены только экранам/сеткам/клавиатурам.
- Роботы и роверы переведены на CC0 GLB-ассеты (Mint.gg: robot_dog, rover_farmer, rover_miner; Carve: humanoid, rover_courier).
- Все 4 фиолетово-чёрные модели из-за невалидных углов поворота исправлены отдельными шагами.
- Превью лежат в fpv_assets_research\previews\.
