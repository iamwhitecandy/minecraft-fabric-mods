# Candy First Person

Клиентский Fabric-мод для Minecraft 1.21.1, жёстко фиксирующий камеру в режиме от первого лица (First Person) для хардкорных PvP/DayZ-серверов.

## Принцип работы

Миксин `GameOptionsMixin` перехватывает `setPerspective` (отменяет переключение на вид от третьего лица спереди и сзади) и `getPerspective` (всегда возвращает `FIRST_PERSON`).

## Сборка

Мод компилируется против intermediary-маппингов Fabric через `build_mod.py` (Python 3 + JDK 21):

```bash
MC_GAME_DIR=/path/to/.minecraft python build_mod.py
```

При необходимости задайте `MC_CLIENT_JAR` и `FABRIC_API_JAR`. Собранный JAR появляется в `build/libs/candy-firstperson-1.0.0.jar`.
