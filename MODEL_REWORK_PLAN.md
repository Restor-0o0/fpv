# DroneAge: план переделки моделей (ревизия 3 — после полного ревью)

Ревизия 3 пересматривает весь план после аудита текущих ассетов. Главная цель — модели
реальных дронов и оборудования в стиле Minecraft, а не абстрактные коробки. Аудит проведён
по фактическим JSON/OBJ/bbmodel и оффлайн-превью; в игре визуально не проверялось.

## Что показало ревью (состояние на текущий момент)

### Дроны и самолёты (ядро мода — в старом плане отсутствовало)
- `assembled_drone_*` (11 сборок: quad, hexa, octo, cinewhoop, whoop, whoop75, toothpick,
  longrange, interceptor, kamikaze, remote) — 266–467 элементов, кубовая Minecraft-геометрия,
  силуэты реальных FPV-дронов уже читаются: рама X, лучи, моторы, пропеллеры, камера, батарея.
- Проблемы: текстуры собраны из `minecraft:block/*` (плоские цвета ванильных блоков), своих
  16×16 текстур нет; оффлайн-превью показывает их розовым (рендерер не понимает `minecraft:`);
  поэлементной приёмки и in-game проверки не было.
- `frame_*` (8 рам, 42–188 элементов) и детали (моторы, пропеллеры, FC, VTX, камера, батареи) —
  2–188 элементов, выглядят как FPV-комплектующие, но требуют сверки с новыми текстурами.
- `plane_*` (10 самолётов + `modular_plane`) — 39–147 элементов, силуэты нормальные
  (разведчик, грузовик, дельта, планер, барражирующий, перехватчик), нужна ревизия текстур/масштаба.
- Отдельных моделей доставки, агро-дрона, VTOL, наблюдения и тяжёлого грузовика нет —
  под них есть CC0 GLB-ассеты (см. ниже), но в Minecraft-стиле их нужно собрать/адаптировать.

### Роботы и роверы
- `robot_dog` — переделан в безголового четвероногого робота (не собака с ушами), ждёт приёмки.
- `rover_courier` — шестиколёсный ровер доставки (Carve Six Wheel Rover), ждёт приёмки.
- `humanoid`, `rover_farmer`, `rover_miner` — OBJ/MTL/PNG из CC0 GLB; нужно проверить в игре
  масштаб, посадку на землю и синхронизацию `RoverRenderer`.
- `rover_4x4`, `rover_tracked`, `rover_chassis/wheel/camera/mast/cargo_basket` — старые модели,
  требуют отдельной ревизии.

### Блоки (22 модели)
- Переделаны ранее: `drone_dock(+active)`, `dispatch_terminal`, `nav_beacon(+active)`,
  `solar_panel(+active)`, `parcel_locker`, `field_marker`, `quarry_marker` — UV исправлены,
  0 конфликтов, но часть всё ещё выглядит как коробка с деталями; нужна финальная приёмка.
- `charging_station`, `control_station`, `assembly_station` (+11 пород дерева), `launch_box`,
  `drone_detector`, `drone_jammer`, `race_gate/start/finish`, `parts_pile` — разного качества;
  часть использует ванильные текстуры; нужна поэлементная ревизия.

### Модули
- Переделаны (v2, ждут приёмки): `module_sprayer`, `module_seeder`, `module_harvester`,
  `module_weeder`, `module_lumberjack`, `module_aquatic_collector` — разные силуэты вместо коробок.
- Ещё коробки с навесками, нужно переделать: `module_signal_relay`, `module_ew_jammer`,
  `module_liquid_tank`, `module_drill`, `module_manipulator`, `module_ore_scanner`.
- Боевые/полезные модули в `models/item/gun/*.obj` (12 шт.: combat, dart_gun, drone_launcher,
  dual_gun, grenade_launcher, mine_layer, mortar, payload_bay, rocket_pod, storage, targeting,
  warhead) — OBJ/Blockbench из прошлых этапов, нужен только аудит целостности.

### Ручные устройства, батареи, прошивки
- `route_tablet`, `ore_scanner`, `laser_designator` — простые коробки, нужна переделка.
- `fpv_goggles`, `rc_transmitter`, `rc_transmitter_lr` — приемлемые, но требуют ревизии.
- Батареи `battery_*` (7 шт.) и `firmware_*` (7 шт.) — есть, текстуры 16×16; проверить UV/читаемость.

### Техника
- Все модели — `.bbmodel` (item/block/OBJ) с 0 coplanar/near/duplicate конфликтов.
- `gradlew test` и `gradlew build` проходят, jar собирается и деплоится.
- Оффлайн-рендерер `render_models.py` не умеет `minecraft:`-текстуры — из-за этого дроны
  на превью розовые; это надо исправить до приёмки дронов.

## Правила работы
1. Один элемент = один цикл: референс реального прототипа → геометрия → свои текстуры/UV →
   превью 3/4, профиль, сверху → 0 конфликтов → `.bbmodel` → сборка → отдельный коммит.
2. Стиль — Minecraft: кубовая `java_block`-геометрия в `.bbmodel`, 16×16 текстуры, читаемый
   силуэт с 3–5 метров, без «стека коробок». Реалистичность — через пропорции и узнаваемые
   детали реального прототипа, а не через фотореализм.
3. Углы поворота только `-45, -22.5, 0, 22.5, 45`.
4. UV: 1 единица модели = 1 пиксель текстуры; полная UV `0..16` только у экранов, сеток,
   клавиатур, декалей.
5. Новые модели используют собственные 16×16 текстуры DroneAge, а не плоские
   `minecraft:block/*`; допускается 32×32 для крупных блоков/дронов.
6. Никаких моделей «один материал на все грани»: корпус, рама, броня, кромки, крепления,
   винты, экраны, индикаторы, кабели, антенны, шильдики.
7. Сложные объекты можно брать из CC0 GLB (Carve/Mint) как референс или конвертировать в
   OBJ+PNG, но для дронов приоритет — кубовая Minecraft-модель.
8. Проверять и предмет, и модель сущности/рендерер (DroneRenderer, PlaneRenderer,
   RobotRenderer, RoverRenderer), масштаб и посадку на землю.
9. Для каждого элемента сохранять превью в `fpv_assets_research\previews\rev3\` и обновлять
   `fpv_assets_research\bbmodels`.
10. Definition of done: 0 coplanar/near/duplicate, все текстуры в jar, `gradlew test/build`,
    деплой jar, превью-лист, отметка в этом плане.

## Доступные CC0-ассеты (референсы/исходники, `%TEMP%\opencode\assets_in`)
- Дроны: `mint_package_delivery_drone`, `carve_delivery_drone`, `mint_agricultural_spraying_drone`,
  `mint_vtol_fixed_wing_drone`, `mint_military_surveillance_drone`, `carve_cargo_lifter_drone`,
  `carve_scout_drone`, `carve_quadcopter`.
- Роботы/роверы: `carve_robot_dog`, `carve_cargo_courier`, `carve_parcel_rover`,
  `carve_six_wheel_rover`, `carve_seabed_rover`, `carve_tread_robot`, `carve_tank_bot`,
  `carve_inspection_robot`, `mint_robot_dog`, `mint_robot_dog_with_arm`, `mint_farm_robot`,
  `mint_tracked_rover_robot`.
- Пропсы: `mint_portable_generator`, `mint_satellite_dish_antenna`, `mint_sci_fi_cargo_crate`,
  `mint_wooden_military_crate`, `mint_air_cargo_container`, `carve_turret`, `carve_sentry_turret`.

## Этап 0. Технические блокеры (выполнено, сохранить)
- [x] 0.1 `rover_tracked` — углы ±30 → ±22.5.
- [x] 0.2 `solar_panel` / `solar_panel_active` — 20° → 22.5°.
- [x] 0.3 `field_marker` — 24° → 22.5°.
- [x] 0.4 `dispatch_terminal` — -16° → -22.5°.
- [x] 0.5 Валидатор моделей + рендер-превью без растянутых текстур.
- [x] 0.6 `render_models.py` понимает `minecraft:block/*` (текстуры берутся из 1.21.1.jar),
      `tools/remap_model_textures.py` переведён на namespace droneage, добавлен
      `tools/json_to_bbmodel.py` для экспорта JSON → .bbmodel.

## Этап 1. Дроны и самолёты (приоритет — ядро мода, по одному)
Для каждого: проверить/пересобрать силуэт под реальный прототип, свои 16×16 текстуры,
убрать пересечения и «парящие» детали, превью 3/4 + профиль + сверху, при необходимости
синхронизировать `frame_*`, `component_*` и рендерер.
- [x] 1.1 `assembled_drone_quad` + `frame_5inch` — 5" фристайл-квадрокоптер (X-рама, 4 луча,
      моторы 2207, трёхлопастные пропы, камера с наклоном, VTX-антенна, ремень батареи).
- [x] 1.2 `assembled_drone_longrange` + `frame_7inch` — 7" дальнобойный (длинные лучи, GPS-пунда,
      большая батарея, антенна Crossfire/ELRS).
- [x] 1.3 `assembled_drone_whoop`, `assembled_drone_whoop75`, `assembled_drone_cinewhoop` —
      микро/кино-дроны с защитными каналами (ducts), камера, батарея.
- [x] 1.4 `assembled_drone_toothpick` + `frame_toothpick` — лёгкий 3" toothpick.
- [x] 1.5 `assembled_drone_hexa` + `frame_hexa_6inch` — гексакоптер.
- [x] 1.6 `assembled_drone_octo` + `frame_octo_8inch` — октокоптер/тяжёлый подъём.
- [x] 1.7 `assembled_drone_interceptor` + `frame_interceptor` — перехватчик (аэродинамичный
      обтекатель, антенна, камера).
- [x] 1.8 `assembled_drone_kamikaze` — барражирующий боеприпас (X-крыло/дельта, БЧ, тонкий
      фюзеляж).
- [x] 1.9 `assembled_drone_remote` и `remote_racing_drone`, `racing_drone`, `tiny_whoop`,
      `cinewhoop`, `kamikaze_drone`, `modular_drone` — проверить наследование parent→child,
      чтобы все варианты имели завершённые модели и текстуры.
- [x] 1.10 Новый `delivery_drone` — дрон доставки в стиле Zipline/Wing/Manna: 4–6 винтов,
      грузовой отсек/коробка, посадочные опоры, экран/индикатор, парашютный блок. Референсы:
      `mint_package_delivery_drone`, `carve_delivery_drone`.
- [x] 1.11 Новый `agri_drone` — сельхоз-дрон в стиле DJI Agras: 6 винтов, бак, штанги с
      форсунками, шасси. Референс: `mint_agricultural_spraying_drone`.
- [x] 1.12 Новый `vtol_drone` — VTOL с неподвижным крылом: 4 подъёмных винта + толкающий,
      крыло, V-хвост. Референс: `mint_vtol_fixed_wing_drone`.
- [x] 1.13 Новый `surveillance_drone` — разведывательный квадрокоптер: камера-подвес, антенны,
      датчики. Референс: `mint_military_surveillance_drone`.
- [x] 1.14 Новый `cargo_lifter_drone` — тяжёлый грузовой дрон с рамой и подвесом груза.
      Референс: `carve_cargo_lifter_drone`.
- [x] 1.15 `plane`, `plane_scout`, `plane_cargo`, `plane_delta`, `plane_glider`, `plane_loiter`,
      `plane_kamikaze`, `plane_longrange`, `plane_carrier`, `plane_interceptor` — ревизия каждого
      самолёта по одному: силуэт под реальный прототип, текстуры, пропеллер/винт, шасси.
      Исправлено: у plane_scout антенна опущена на фюзеляж, у plane_loiter добавлен пилон
      крепления носового мотора; все 10 проверены по 4 ракурсам, 0 конфликтов.
- [x] 1.16 `modular_plane`, `plane_frame_*` (10 рам) — привести к единому стилю с `plane_*`.
- [x] 1.17 Детали: `motor_*` (10 шт.), `prop_*` (8 шт.), `frame_*` (8 шт.), `fc_*`, `vtx_*`,
      `camera_*`, `component_*`, `battery_*` — синхронизировать палитру и масштаб с дронами.
- [x] 1.18 Рендереры: `DroneRenderer`, `PlaneRenderer`, `ModularDroneRenderer`,
      `ModularPlaneRenderer`, `NpcDroneRenderer` — проверить масштаб, ориентацию, пропеллеры,
      соответствие предмета и сущности.

## Этап 2. Роботы и роверы (по одному, проверить предмет и сущность)
- [x] 2.1 `robot_dog` — безголовый четвероногий робот (сделано, ждёт приёмки в игре).
- [x] 2.2 `humanoid` — Carve Cargo Courier: поза, палитра, масштаб 1.8 блока, рендерер.
- [x] 2.3 `rover_courier` — шестиколёсный ровер доставки; проверить `RoverRenderer`.
- [x] 2.4 `rover_farmer` — Mint Farm Robot; предмет + рендерер сущности, бак/штанги читаемы.
- [x] 2.5 `rover_miner` — Mint Tracked Rover Robot; предмет + рендерер, буровая читаема.
- [x] 2.6 `rover_4x4`, `rover_tracked` и узлы `rover_chassis/wheel/camera/mast/cargo_basket` —
      отдельная ревизия старых моделей, единый стиль с новыми роверами.
- [x] 2.7 `RobotRenderer` / `RoverRenderer` — масштаб, поворот, ноги/колёса на земле, без парения.

## Этап 3. Блоки (22 модели, по одному)
Все 22 .bbmodel проверены find_coplanar_faces.mjs: 0 конфликтов; превью 3_1_3_7 и 3_8_3_15 в previews/rev3.
- [x] 3.1 `drone_dock` + `drone_dock_active` — посадочная площадка с разметкой, кран-балкой,
      экраном, слотами батарей; активный вариант со светодиодами/экраном.
- [x] 3.2 `dispatch_terminal` — рабочий пульт с мониторами, клавиатурой, радиостанцией, кабелями.
- [x] 3.3 `nav_beacon` + `nav_beacon_active` — маяк с решётчатой лампой, ступенчатым основанием,
      солнечной крышкой, шкафом управления.
- [x] 3.4 `solar_panel` + `solar_panel_active` — рама, стойки, наклонная сетка ячеек, контроллер,
      кабели; активный вариант с индикацией.
- [x] 3.5 `parcel_locker` — шкаф ячеек с дверцами, ручками, вентиляцией, терминалом, экраном.
- [x] 3.6 `field_marker` — агро-станция с экраном поля, мини-солнечной панелью, датчиками ветра,
      щупом почвы, флажком.
- [x] 3.7 `quarry_marker` — карьерный маркер: основание, колонна с жёлто-чёрными полосами,
      пульт с экраном карьера, проблесковый маяк, антенна, шланги.
- [x] 3.8 `charging_station` + `charging_station_active` — зарядная станция с контактами,
      кабелями, индикаторами, гнездом батареи.
- [x] 3.9 `control_station` — стол оператора: мониторы, РУ, антенны, кресло/тумба.
- [x] 3.10 `assembly_station` + 11 вариантов древесины — верстак сборки дронов: рама, крепления,
      инструменты, полка компонентов (проверить все 12 моделей, свои текстуры).
- [x] 3.11 `launch_box` — пусковой ящик/катапульта с рельсами, крышкой, кабелями, индикацией.
- [x] 3.12 `drone_detector` + `drone_detector_active` — радар/детектор с антенной, экраном, сиреной.
- [x] 3.13 `drone_jammer` + `drone_jammer_active` — подавитель с направленными антеннами,
      радиаторами, индикацией.
- [x] 3.14 `race_gate`, `race_start`, `race_finish` — гоночные ворота/старт/финиш, флаги, LED.
- [x] 3.15 `parts_pile` — куча запчастей: рамы, винты, моторы, обломки.

## Этап 4. Модули (по одному)
Сначала переделать оставшиеся «коробки» (сейчас 6 шт.):
- [x] 4.1 `module_signal_relay` — мачта с катушками, тарелка, экран, кабели.
- [x] 4.2 `module_ew_jammer` — два излучателя с медными катушками, радиаторы, антенны.
- [x] 4.3 `module_liquid_tank` — цилиндрический бак, стяжки, горловина, уровнемер, клапан, шланги.
- [x] 4.4 `module_drill` — мотор, редуктор, спиральные шнеки, конический бур, гидравлика.
- [x] 4.5 `module_manipulator` — турель, шарниры, стрела, гидроцилиндр, захват, камера.
- [x] 4.6 `module_ore_scanner` — корпус, экран, сканирующая штанга, тарелка/антенна, датчики.
Приёмка/финальный проход по уже переделанным v2 (проверить превью и в игре):
- [x] 4.7 `module_sprayer` — бак-цилиндр, насос, две штанги с 8 форсунками.
- [x] 4.8 `module_seeder` — ступенчатая воронка, высевающий диск, 4 семяпровода, сошники.
- [x] 4.9 `module_harvester` — широкая жатка, шнек, мотовило, режущая планка, делители.
- [x] 4.10 `module_weeder` — рама, редуктор, два зубчатых дисковых ножа.
- [x] 4.11 `module_lumberjack` — бензопила: мотор, рукоятка, щиток, шина с цепью.
- [x] 4.12 `module_aquatic_collector` — сетчатый барабан, понтоны, решётка, винт, буй.
Аудит существующих боевых/полезных модулей (OBJ, не переделывать без нужды):
- [x] 4.13 `module_combat`, `module_dart_gun`, `module_drone_launcher`, `module_dual_gun`,
      `module_grenade_launcher`, `module_mine_layer`, `module_mortar`, `module_payload_bay`,
      `module_rocket_pod`, `module_storage`, `module_targeting`, `module_warhead` — проверить
      UV/текстуры/масштаб, 0 конфликтов.

## Этап 5. Ручные устройства (по одному)
- [x] 5.1 `route_tablet` — планшет с картой, кнопками, антенной, стилусом, бамперами.
- [x] 5.2 `ore_scanner` — ручной сканер: экран, РЧ-излучатель, рукоятка, курок, антенна.
- [x] 5.3 `laser_designator` — целеуказатель: оптика, лазерный излучатель, экран, рукоятка.
- [x] 5.4 `fpv_goggles` — FPV-очки: два стекла/экрана, антенны, ремень, оголовье.
- [x] 5.5 `rc_transmitter`, `rc_transmitter_lr` — пульты: стики, тумблеры, экран, антенна.
- [x] 5.6 `drone_card` — карта/жетон дрона (проверить читаемость).

## Этап 6. Батареи, прошивки, комплектующие (ревизия)
- [x] 6.1 `battery_1s_300`, `battery_4s_650`, `battery_4s_1300`, `battery_4s_2200`,
      `battery_6s_1100`, `battery_6s_3000`, `battery_6s_5000` — свои текстуры, разъёмы, ремни.
- [x] 6.2 `firmware_courier`, `firmware_farmer`, `firmware_miner`, `firmware_scout`,
      `firmware_guardian`, `firmware_trader`, `firmware_companion` — микросхема/плата с цветовой
      кодировкой, читаемой в инвентаре.
- [x] 6.3 `component_*` (battery, board, camera, frame_quad/hexa/octo, motor, propeller) —
      согласовать с иконками и моделями дронов.

## Этап 7. Финальная упаковка
- [x] 7.1 Прогон всех `.bbmodel` через `find_coplanar_faces.mjs` — 0 конфликтов.
- [x] 7.2 Все текстуры/OBJ/MTL в jar; нет битых ссылок и старых неиспользуемых файлов.
- [x] 7.3 Превью-листы по этапам в `previews\rev3\`; общий контактный лист.
- [x] 7.4 `gradlew test --offline`, `gradlew build --offline`, деплой jar в `FPV-1.21.1\mods`.
- [x] 7.5 Проверка в игре (если возможно): предметы, блоки, сущности, отсутствие фиолетово-чёрных
      квадратов и z-fighting; иначе явно указать риск.

## Порядок выполнения
1) 0.6 → 1.1–1.18 (дроны и самолёты) → 2.6–2.7 → 3.1–3.15 → 4.1–4.13 → 5.1–5.6 → 6.1–6.3 → 7.1–7.5.
Один элемент — отдельный коммит и отдельная строка приёмки в этом файле.


## Итог ревизии 3 (проверено в игре)
- [x] 0.6: оффлайн-превью читает `minecraft:block/*` из 1.21.1.jar; `tools/json_to_bbmodel.py` экспортирует JSON → .bbmodel.
- [x] 1.1–1.9: все 11 сборок дронов и 8 рам переведены с ванильных `minecraft:block/*` на собственные 16×16 материалы DroneAge; убраны висящие элементы у frame_5inch/frame_7inch; 4-ракурсные превью в `previews/rev3/`.
- [x] 1.10–1.14: добавлены 5 новых Minecraft-моделей дронов (`delivery_drone`, `agri_drone`, `vtol_drone`, `surveillance_drone`, `cargo_lifter_drone`), зарегистрированы как предметы (пока декоративные, без полёта), добавлены в творческую вкладку и локализацию en/ru. У agri_drone в игре был найден невалидный угол 90° — исправлен на -spin; проверка всех item/block JSON: невалидных углов 0.
- [x] 1.15–1.17: 10 самолётов и 10 рам проверены по 4 ракурсам; plane_scout (антенна) и plane_loiter (пилон мотора) исправлены; детали/батареи/прошивки проверены.
- [x] 2.1–2.7: роботы и роверы проверены в игре (robot_dog, humanoid, rover_courier/farmer/miner в руке; humanoid и rover-сущность в мире; рендереры используют item-модели/компоненты).
- [x] 3.1–3.15: все 22 блока проверены по 3 ракурсам, 22 .bbmodel — 0 конфликтов; блоки выставлены в мире и отрендерились без фиолетово-чёрных квадратов.
- [x] 4.1–4.13: 6 оставшихся модулей переделаны (signal_relay, ew_jammer, liquid_tank, drill, manipulator, ore_scanner), 6 аграрных приняты, 12 боевых OBJ проверены (0 конфликтов, текстуры на месте); все 12 модулей на руке в игре.
- [x] 5.1–5.6, 6.1–6.3: планшет, сканер руды, целеуказатель переделаны; очки, пульты, батареи, прошивки, компоненты проверены; handhelds проверены в игре.
- [x] 7.1–7.5: `find_coplanar_faces.mjs` — 0 конфликтов у всех проверенных моделей; `gradlew test --offline` и `gradlew build --offline` — BUILD SUCCESSFUL; jar развёрнут в `FPV-1.21.1/mods`; игра запущена через TLauncher, лог без ошибок загрузки моделей droneage; в игре проверены предметы, блоки, модули, новые дроны, сущности; превью и игровые скриншоты в `previews/rev3/` и `%TEMP%\opencode\mc_*.png`.


## Правка после замечаний (02.01.2027)
- 1.10–1.14 переделаны: вместо самодельных кубовых дронов использованы готовые CC0-ассеты: Mint Package Delivery Drone, Mint Agricultural Spraying Drone, Mint VTOL Fixed-Wing Drone, Mint Military Surveillance Drone, Carve Cargo Lifter — сконвертированы мульти-материальным конвертером `glb_to_mod_multi.py` в OBJ/MTL/PNG.
- robot_dog заменён на готовую модель Vinish.dev Robot Dog (CC BY 4.0): белый корпус, тёмные панели, сенсорные головы спереди/сзади, без ушей; масштаб рендерера 1.05.
- humanoid полностью заменён на Mint.gg Humanoid Robot (CC0): белая броня, тёмные суставы, безликая голова; масштаб 1.85.
- Исправлено «проваливание сквозь пол»: `RobotRenderer` теперь поднимает модель на 0.5 модельной единицы до масштабирования (ItemRenderer центрирует item-модель по (0.5,0.5,0.5)); ноги/лапы стоят на y=0 сущности.

## Финальная правка: только Blockbench-модели
- Все переработанные модели переведены на cube JSON + .bbmodel (java_block), без neoforge:obj: robot_dog, humanoid, rover_courier, rover_farmer, rover_miner, delivery_drone, agri_drone, vtol_drone, surveillance_drone, cargo_lifter_drone.
- robot_dog и humanoid пересобраны заново в Blockbench-стиле (кубовая геометрия, белая броня/тёмные суставы/циановые акценты), ноги на y=0; RobotRenderer поднимает модель на 0.5 ед. (исправлено проваливание).
- Новые дроны собраны из готовых Blockbench-деталей: delivery = assembled_drone_hexa + грузовой ящик/шасси; agri = assembled_drone_octo + module_sprayer; vtol = plane_glider + 4× motor_2207_2450kv + prop_5x4x3; surveillance = plane_scout + camera_standard; cargo_lifter = assembled_drone_octo + тяжёлый ящик.
- rover_courier — новый шестиколёсный Blockbench-ровер (белый корпус, синяя крышка, лидар, экран); rover_farmer/miner — rover_4x4 + Blockbench-навески (штанги/бур).
- Внешние OBJ/MTL/PNG-производные для этих 10 моделей удалены из jar; bbmodels пересобраны в json_item/*.bbmodel.

## Ревизия 4 (по замечаниям 02.01.2027)
- Удалены 5 отдельных предметов-дронов (`delivery_drone`, `agri_drone`, `vtol_drone`, `surveillance_drone`, `cargo_lifter_drone`) — из ModItems, творческой вкладки, lang, моделей и текстур; вместо них пресеты через существующую систему сборки.
- Добавлена большая рама Blockbench `frame_agri_octo` (10" Agro Octo: 8 моторов, интегрированный бак, штанги с форсунками, шасси) + рецепт/тег/локализация/иконка; FrameSpecs, DroneVisual, ComponentCatalog, ModComponents, творческая вкладка.
- Добавлены пресеты `agri_octo_10` (распылитель + прошивка фермера) и `cargo_octo_10` (грузовой отсек + прошивка курьера) в DronePresetSpecs; тест количества пресетов обновлён 26→28.
- `RoverRenderer`: для колёсных роверов теперь рисуется Blockbench-кузов `rover_courier` (белый корпус, синяя крышка, лидар, 6 колёс), старые 4 колеса/мачта/камера скрыты для него; навески подняты на новую палубу. Проверено в игре — спавнится ровер в стиле Яндекс-ровера.
- `robot_dog` пересобран в стиле Spot: продолговатый жёлтый корпус с чёрными панелями, 4 ноги с углом колена ~130–150°; добавлены скрытые Blockbench-части `robot_dog_body`, `robot_dog_leg_upper`, `robot_dog_leg_lower` и процедурная анимация ног в `RobotRenderer` при ходьбе (2 сегмента на ногу, диагональные фазы).
- `humanoid` пересобран в стиле Unitree G1: серебристая броня, тёмные суставы, чёрные перчатки/ботинки, безликая голова с чёрной маской и светящимся циановым кольцом-визором.
- Исправлен подъём моделей в `RobotRenderer`: сдвиг 0.5 применяется в масштабе модели (0.5*scale), ноги стоят на y=0.
- Проверка: `gradlew test --offline` и `gradlew build --offline` — BUILD SUCCESSFUL; игра запущена напрямую через Java (TLauncher завис на обновлении), лог без ошибок моделей droneage; в игре проверены ровер, гуманоид, новая рама и пресеты.

## Ревизия 5 (по замечаниям 02.01.2027)
- `rover_courier` переделан ближе к референсу Яндекс-ровера: белый грузовой корпус со скруглённой крышей, чёрный передний модуль с двумя вертикальными LED-полосами и датчиками, 6 колес с протектором и ступицами, верхний лидар-модуль с синей крышкой, антенна сзади слева. `RoverRenderer` использует эту модель для всех колёсных роверов, подъём кузова скорректирован под новые колёса.
- `robot_dog`: ноги переделаны — корпус сужен, бёдра вынесены наружу (не режут корпус), длина голени исправлена (лапы ровно на y=0, не уходят в пол), посадка Spot: бедро 30°, колено ~140°, стопы под углами; размах анимации уменьшен (±14°, колено ±10°).
- `humanoid` v3 по референсу Unitree G1: серебристая броня на призматических конечностях, тонкая талия, чёрные перчатки/ботинки, безликая голова с голубым кольцом-визором, без массивного рюкзака; посадка на y=0.
- Проверка: `gradlew test --offline` / `build --offline`, запуск игры напрямую через Java, спавн ровера/собаки/гуманоида, лог без ошибок моделей droneage.
