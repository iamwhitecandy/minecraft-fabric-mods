# Minecraft Fabric 1.21.1 Mods Collection (DayZ Survival Ecosystem)

[English](#english) | [Русский](#русский)

## English

A monorepo of **20 modular Fabric mods for Minecraft 1.21.1**, engineered as a cohesive DayZ-style hardcore survival ecosystem. Each mod resides in its own self-contained project directory and can be built, tested, and inspected independently.

### Tech Stack

- **Language & platform**: Java 21, Minecraft 1.21.1, Fabric Loader, Fabric API
- **Game instrumentation**: SpongePowered Mixins (both Yarn mappings via Fabric Loom and direct intermediary mappings), Fabric Networking (`CustomPayload`), Brigadier commands, custom `ScreenHandler`s, and client rendering (`DrawContext`, 3D `EntityModel`, `BlockEntityRenderer`)
- **Build & testing**: Gradle (Fabric Loom), JUnit 5 (unit, stress, and E2E test suites in `candy-zones` and `candy-coins`), Python 3 and PowerShell build helpers
- **Integrations**: MariaDB JDBC, Java `HttpClient` (web billing API and Telegram bot), reflection-based soft integrations with LuckPerms, Tough As Nails, Wall-Jump TXF, Vic's Point Blank, and ItemPhysic

### Mod Catalog

#### Gameplay & Survival (DayZ Mechanics)

| Mod | Side | Description |
| :--- | :--- | :--- |
| [candy-car](candy-car/) | Client + Server | 10 ground vehicle variants with 3D models, trunks (9-54 slots), fuel, repairs, headlights, horn, mob ramming, and a garage workbench block for assembling vehicles from parts. |
| [candy-medicine](candy-medicine/) | Client + Server | Medical system featuring broken legs and stacked bleeds, bandages, rags, splints, morphine, field crafting, and configurable metabolism. |
| [candy-stamina](candy-stamina/) | Client + Server | Stamina and exhaustion system governing sprinting, jumping, melee attacks, and parkour (Wall-Jump TXF integration) with an animated client HUD. |
| [candy-flashlight](candy-flashlight/) | Client + Server | Tactical flashlight, night-vision goggles (NVG), swappable batteries with persistent charge, dedicated gear slot, and darkened nights. |
| [fabric-backpack-mod](fabric-backpack-mod/) | Client + Server | Locks 3 main inventory rows unless a backpack is equipped; 3 backpack tiers with 3D back models, a dedicated slot, and safe overflow dropping on unequip. |
| [vicinity-looting-fabric](vicinity-looting-fabric/) | Client + Server | "Vicinity" inventory panel for looting ground items within a 4.5-block radius with line-of-sight validation and resource-pack compatibility. |
| [candy-stack-limits](candy-stack-limits/) | Client + Server | Configurable stack-size caps for food, drinks, and resources with namespace exclusions and per-item overrides. |
| [dayz-zombie-spawner](dayz-zombie-spawner/) | Server | Stealth street zombie spawning with tiered profiles around `admin-loot-spawner-fabric` blocks, 130-degree vision cone, sound detection (stances and gunshots), local pack aggro, and target de-aggro. |

#### Economy, Protection & Server Systems

| Mod | Side | Description |
| :--- | :--- | :--- |
| [candy-coins](candy-coins/) | Client + Server | Server economy and player services: iron/silver/gold coins, trader shops, anti-scam timed P2P trading, rentable Vault storage and Valet garage, kits, teleportation, and donation-balance sync via web API / MariaDB. |
| [candy-zones](candy-zones/) | Server | Safe zones and rule regions (circular and rectangular, with priorities and Y-bounds), 8 protection flags (PvP, shooting, vehicles, zombies, building, spawning), boundary notifications, hot reload, and an extensive JUnit 5 test suite. |
| [dayz-logout](dayz-logout/) | Client + Server | Safe logout with a server-side 20-second timer and anti-combat-log protection: disconnecting early or hitting `Alt+F4` leaves a vulnerable `CombatDummyEntity` holding a copy of the player's inventory for 30 seconds. |

#### UI, HUD & Controls

| Mod | Side | Description |
| :--- | :--- | :--- |
| [candy-dayzhud](candy-dayzhud/) | Client | Compact DayZ Standalone-style survival HUD (health, food, Tough As Nails hydration, armor, temperature, bleeding, dynamic trend chevrons) replacing vanilla bars and XP display. |
| [custom-main-menu-fabric](custom-main-menu-fabric/) | Client | Minimalist main menu and loading screen with direct connect to a configured server, customizable window title, and random background image rotation. |
| [candy-clean-ui](candy-clean-ui/) | Client | Suppresses intrusive client toasts (advancements, recipes, tutorials, unsigned-chat warnings) and the initial accessibility onboarding screen. |
| [candy-firstperson](candy-firstperson/) | Client | Enforces first-person camera perspective by intercepting `GameOptions.setPerspective` and `getPerspective`. |
| [candy-f5-donate](candy-f5-donate/) | Client | Rebinds the perspective-toggle key (`F5`) to immediately open the in-game `/donate` menu. |
| [interact-key-fabric](interact-key-fabric/) | Client | Separates right-click (ADS in firearm mods) from interacting with doors, chests, vehicles, and NPCs via a dedicated interact key (`F`) with crosshair prompts and obstruction checks. |

#### Administration & Compatibility

| Mod | Side | Description |
| :--- | :--- | :--- |
| [admin-loot-spawner-fabric](admin-loot-spawner-fabric/) | Client + Server | Survival-invisible loot spawner blocks driven by deterministic `world.getTime()` schedules, 3D creative holograms, loot profiles, and an in-game GUI editor. |
| [custom-spawn-fabric](custom-spawn-fabric/) | Server | Multi-point first-join and respawn manager with scatter radius, safe-altitude lookup, and optional player knockback suppression. |
| [pointblank-physic-compat](pointblank-physic-compat/) | Client + Server | Compatibility bridge for Vic's Point Blank + ItemPhysic: corrects 3D ground weapon height, disables item spinning, fixes an NPE in `MiscUtil.getTagAndTimestamp`, and supports weapon unloading. |

### Building

**JDK 21** is required (Gradle mods ship with the bundled Gradle Wrapper).

#### Gradle Mods (16 Projects)

Enter any mod directory and run:

```bash
cd <mod-dir>
./gradlew build        # Linux / macOS
.\gradlew.bat build    # Windows
```

For mods with automated test suites (`candy-zones`, `candy-coins`):

```bash
./gradlew test
```

##### External Local Dependencies (`libs/`)

Third-party and compiled binary JARs are excluded from version control. Three mods require placing external JARs into their local `libs/` directory before compiling:

- **`candy-dayzhud/libs/`** — `ToughAsNails-fabric-1.21.1-10.1.0.13.jar` and `GlitchCore-fabric-1.21.1-2.1.0.2.jar` (see [candy-dayzhud/libs/README.md](candy-dayzhud/libs/README.md));
- **`candy-stamina/libs/`** — `walljump-1.21.1-1.3.8-fabric.jar` (see [candy-stamina/libs/README.md](candy-stamina/libs/README.md));
- **`dayz-zombie-spawner/libs/`** — `admin-loot-spawner-1.0.0.jar`, built from `admin-loot-spawner-fabric` (see [dayz-zombie-spawner/libs/README.md](dayz-zombie-spawner/libs/README.md)).

#### Lightweight Intermediary Client Mods

Four client mods (`candy-clean-ui`, `candy-f5-donate`, `candy-firstperson`, `interact-key-fabric`) compile directly against an installed Fabric 1.21.1 client without Gradle (`pointblank-physic-compat` supports both Gradle and `build_mod.py`):

```bash
# Python build (candy-clean-ui, candy-f5-donate, candy-firstperson, pointblank-physic-compat)
MC_GAME_DIR=/path/to/.minecraft python build_mod.py

# PowerShell build (interact-key-fabric)
.\build.ps1 -MinecraftDir "C:\path\to\.minecraft"
```

### Configuration & Assets Notes

- **`candy-coins`**: sample web API and database configs live in [candy-coins/config-examples/](candy-coins/config-examples/). Before running on a server, fill in the real URL, API key, MariaDB credentials, and Telegram bot handle in `config/candy_api.json` and `config/candy_database.json`.
- **`custom-main-menu-fabric`**: large background images are omitted from the repository. When absent, the mod falls back cleanly to a black background; drop custom images into `config/custommenu/images/` on the client or `src/main/resources/assets/custommenu/images/` prior to building.
- **`candy-zones`**: a sample safe-zone configuration is provided at [candy-zones/config/candy_zones.json](candy-zones/config/candy_zones.json).

### Related Ecosystem

- [minecraft-web-portal](https://github.com/iamwhitecandy/minecraft-web-portal) — registration web portal, 3D skin cabinet (`skinview3d`), and transactional billing API (Node.js + MariaDB).
- [minecraft-launcher-infra](https://github.com/iamwhitecandy/minecraft-launcher-infra) — GravitLauncher 5.7 infrastructure, standalone C# bootstrapper, SQL schemas, and MariaDB automation scripts.
- [telegram-donate-bot](https://github.com/iamwhitecandy/telegram-donate-bot) — Telegram payment bot (Telegram Stars + Crypto Pay) wired into the shared database.

---

## Русский

Монорепозиторий из **20 модульных Fabric-модов для Minecraft 1.21.1**, разработанных как единая экосистема хардкорного выживания в стиле DayZ. Каждый мод находится в собственной директории со своей структурой проекта и может собираться и изучаться независимо.

### Стек технологий

- **Язык и платформа**: Java 21, Minecraft 1.21.1, Fabric Loader, Fabric API
- **Модификация игры**: SpongePowered Mixins (как под Yarn-маппинги через Fabric Loom, так и напрямую под intermediary-маппинги), Fabric Networking (`CustomPayload`), Brigadier-команды, кастомные `ScreenHandler` и клиентский рендер (`DrawContext`, 3D `EntityModel`, `BlockEntityRenderer`)
- **Сборка и тестирование**: Gradle (Fabric Loom), JUnit 5 (юнит-, стресс- и E2E-тесты в `candy-zones` и `candy-coins`), вспомогательные скрипты на Python 3 и PowerShell
- **Интеграции**: MariaDB JDBC, Java `HttpClient` (веб-API и Telegram-бот), reflection-интеграция без жёстких зависимостей с LuckPerms, Tough As Nails, Wall-Jump TXF, Vic's Point Blank и ItemPhysic

### Каталог модов

#### Геймплей и выживание (DayZ-механики)

| Мод | Сторона | Описание |
| :--- | :--- | :--- |
| [candy-car](candy-car/) | Client + Server | 10 типов наземного транспорта с 3D-моделями, багажниками (9–54 слота), топливом, ремонтом, фарами, клаксоном, тараном мобов и блоком автомастерской для сборки машин из деталей. |
| [candy-medicine](candy-medicine/) | Client + Server | Медицинская система с переломами ног и множественными кровотечениями, бинтами, тряпками, шинами, морфином, полевым крафтом и настраиваемым метаболизмом. |
| [candy-stamina](candy-stamina/) | Client + Server | Система выносливости и истощения для спринта, прыжков, рукопашных ударов и паркура (интеграция с Wall-Jump TXF) с анимированным клиентским HUD. |
| [candy-flashlight](candy-flashlight/) | Client + Server | Тактический фонарик, прибор ночного видения (ПНВ), сменные батарейки с сохранением заряда, отдельный слот снаряжения и затемнённые ночи. |
| [fabric-backpack-mod](fabric-backpack-mod/) | Client + Server | Блокировка 3 строк основного инвентаря без рюкзака, 3 уровня рюкзаков с 3D-моделью на спине, выделенным слотом и безопасным сбросом излишков при снятии. |
| [vicinity-looting-fabric](vicinity-looting-fabric/) | Client + Server | Панель «Рядом» (Vicinity) в экране инвентаря для подбора предметов с земли в радиусе 4.5 блоков с проверкой прямой видимости (Line of Sight) и совместимостью с ресурспаками. |
| [candy-stack-limits](candy-stack-limits/) | Client + Server | Настраиваемые лимиты размеров стаков для еды, напитков и ресурсов с поддержкой исключений по namespace и точечных переопределений. |
| [dayz-zombie-spawner](dayz-zombie-spawner/) | Server | Уличный скрытый спавн зомби с профилями по тирам вокруг спавнеров `admin-loot-spawner-fabric`, конус зрения (FOV 130°), слух (позы и выстрелы), локальный стайный агро и потеря цели. |

#### Экономика, безопасность и серверные системы

| Мод | Сторона | Описание |
| :--- | :--- | :--- |
| [candy-coins](candy-coins/) | Client + Server | Серверная экономика и сервисы: монеты (железные, серебряные, золотые), магазины торговцев, безопасный P2P-обмен с анти-скам таймером, арендуемые хранилища (Vault) и гараж (Valet), киты, телепортация и синхронизация донат-баланса через веб-API / MariaDB. |
| [candy-zones](candy-zones/) | Server | Безопасные зоны и зоны правил (круговые и прямоугольные, с приоритетами и Y-границами), 8 флагов защиты (PvP, стрельба, транспорт, зомби, строительство, спавн), уведомления при пересечении границ, горячая перезагрузка и обширный набор JUnit 5 тестов. |
| [dayz-logout](dayz-logout/) | Client + Server | Безопасный выход с серверным 20-секундным таймером и защита от комбат-лога: при быстром выходе или `Alt+F4` на сервере на 30 секунд остаётся уязвимый манекен (`CombatDummyEntity`) с копией инвентаря. |

#### Интерфейс, HUD и управление

| Мод | Сторона | Описание |
| :--- | :--- | :--- |
| [candy-dayzhud](candy-dayzhud/) | Client | Компактный HUD выживания в стиле DayZ Standalone (здоровье, еда, вода из Tough As Nails, броня, температура, кровотечение, динамические шевроны) с отключением ванильных полос и опыта. |
| [custom-main-menu-fabric](custom-main-menu-fabric/) | Client | Минималистичное главное меню и экран загрузки с прямым подключением к заданному серверу, настраиваемым заголовком окна и поддержкой случайных фоновых изображений. |
| [candy-clean-ui](candy-clean-ui/) | Client | Подавление навязчивых клиентских уведомлений (достижения, рецепты, туториалы, предупреждение о неподписанном чате) и экрана первичной доступности. |
| [candy-firstperson](candy-firstperson/) | Client | Жёсткая фиксация камеры в режиме от первого лица через перехват `GameOptions.setPerspective` / `getPerspective`. |
| [candy-f5-donate](candy-f5-donate/) | Client | Переназначение клавиши смены перспективы (`F5`) на мгновенное открытие внутриигрового меню `/donate`. |
| [interact-key-fabric](interact-key-fabric/) | Client | Разделение ПКМ (прицеливание в шутерных модах) и взаимодействия с дверьми, сундуками, транспортом и NPC через отдельную клавишу (`F`) с подсказкой под прицелом и проверкой препятствий. |

#### Администрирование и совместимость

| Мод | Сторона | Описание |
| :--- | :--- | :--- |
| [admin-loot-spawner-fabric](admin-loot-spawner-fabric/) | Client + Server | Невидимые в выживании блоки-спавнеры лута с жёстким расписанием по `world.getTime()`, 3D-голограммами в креативе, профилями и внутриигровым GUI-редактором. |
| [custom-spawn-fabric](custom-spawn-fabric/) | Server | Управление множественными точками первого входа и возрождения с радиусом разброса, проверкой безопасной высоты и опциональным отключением отбрасывания игроков. |
| [pointblank-physic-compat](pointblank-physic-compat/) | Client + Server | Мод совместимости Vic's Point Blank + ItemPhysic: корректировка высоты 3D-моделей оружия на земле, отключение вращения, фикс NPE в `MiscUtil.getTagAndTimestamp` и разрядка оружия. |

### Сборка

Требуется **JDK 21** (для Gradle-модов используется встроенный Gradle Wrapper).

#### Gradle-моды (16 проектов)

Перейдите в директорию нужного мода и запустите сборку:

```bash
cd <mod-dir>
./gradlew build        # Linux / macOS
.\gradlew.bat build    # Windows
```

Для модов с тестами (`candy-zones`, `candy-coins`):

```bash
./gradlew test
```

##### Внешние локальные зависимости (`libs/`)

Сторонние и собранные бинарные JAR-файлы исключены из репозитория. Для компиляции трёх модов требуется положить зависимости в их локальную папку `libs/`:

- **`candy-dayzhud/libs/`** — `ToughAsNails-fabric-1.21.1-10.1.0.13.jar` и `GlitchCore-fabric-1.21.1-2.1.0.2.jar` (см. [candy-dayzhud/libs/README.md](candy-dayzhud/libs/README.md));
- **`candy-stamina/libs/`** — `walljump-1.21.1-1.3.8-fabric.jar` (см. [candy-stamina/libs/README.md](candy-stamina/libs/README.md));
- **`dayz-zombie-spawner/libs/`** — `admin-loot-spawner-1.0.0.jar`, собранный из `admin-loot-spawner-fabric` (см. [dayz-zombie-spawner/libs/README.md](dayz-zombie-spawner/libs/README.md)).

#### Лёгкие клиентские моды на intermediary-маппингах

Четыре клиентских мода (`candy-clean-ui`, `candy-f5-donate`, `candy-firstperson`, `interact-key-fabric`) компилируются напрямую против установленного клиента Fabric 1.21.1 без Gradle (`pointblank-physic-compat` поддерживает и Gradle, и `build_mod.py`):

```bash
# Python-сборка (candy-clean-ui, candy-f5-donate, candy-firstperson, pointblank-physic-compat)
MC_GAME_DIR=/path/to/.minecraft python build_mod.py

# PowerShell-сборка (interact-key-fabric)
.\build.ps1 -MinecraftDir "C:\path\to\.minecraft"
```

### Примечания по конфигурации и ресурсам

- **`candy-coins`**: примеры конфигураций веб-API и базы данных находятся в [candy-coins/config-examples/](candy-coins/config-examples/). Перед запуском на сервере заполните реальный URL, API-ключ, реквизиты MariaDB и имя Telegram-бота в файлах `config/candy_api.json` и `config/candy_database.json`.
- **`custom-main-menu-fabric`**: тяжёлые фоновые изображения удалены из репозитория. При их отсутствии мод корректно рендерит чёрный фон; свои изображения можно положить в `config/custommenu/images/` на клиенте или в `src/main/resources/assets/custommenu/images/` перед сборкой.
- **`candy-zones`**: пример конфигурации безопасной зоны приведён в [candy-zones/config/candy_zones.json](candy-zones/config/candy_zones.json).

### Связанные проекты экосистемы

- [minecraft-web-portal](https://github.com/iamwhitecandy/minecraft-web-portal) — веб-портал регистрации, 3D-кабинет скинов (`skinview3d`) и транзакционный API биллинга (Node.js + MariaDB).
- [minecraft-launcher-infra](https://github.com/iamwhitecandy/minecraft-launcher-infra) — инфраструктура GravitLauncher 5.7, C#-бутстраппер, SQL-схемы и скрипты MariaDB.
- [telegram-donate-bot](https://github.com/iamwhitecandy/telegram-donate-bot) — Telegram-бот оплаты (Telegram Stars + Crypto Pay) с интеграцией в общую БД.
