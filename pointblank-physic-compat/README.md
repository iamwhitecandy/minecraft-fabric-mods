# PointBlank ItemPhysic Compat

Мод совместимости для Minecraft Fabric 1.21.1, исправляющий поведение оружия из Vic's Point Blank при совместном использовании с ItemPhysic и добавляющий механику разрядки оружия.

## Возможности

- **Исправление рендера на земле (`ItemPhysicClientMixin`)**: приподнимает 3D-модели оружия Point Blank (+0.16 по вертикали), чтобы стволы и магазины не проваливались в блоки, и отключает бесконечное вращение предмета.
- **Защита от краша (`MiscUtilCrashFixMixin`)**: предотвращает `NullPointerException` в `MiscUtil.getTagAndTimestamp` при спавне или выбрасывании лута.
- **Разрядка оружия (`WeaponUnloadManager`)**: позволяет извлекать патроны из оружия в руке обратно в инвентарь и конвертировать повреждённые предметы `ammodefault`.
- **Безопасная загрузка миксинов (`CompatMixinPlugin`)**: применяет патчи только при наличии целевых модов в среде.

## Сборка

Стандартная сборка через Gradle (Java 21):

```bash
./gradlew build
```

Альтернативная быстрая компиляция против локального Fabric-клиента через `build_mod.py` (Python 3 + JDK 21):

```bash
MC_GAME_DIR=/path/to/.minecraft python build_mod.py
```
