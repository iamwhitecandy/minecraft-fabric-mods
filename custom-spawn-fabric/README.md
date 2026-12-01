# Custom Spawn Points

Серверный Fabric-мод для Minecraft 1.21.1, управляющий точками первого появления и возрождения игроков со случайным разбросом в заданном радиусе и проверкой безопасности площадки.

## Возможности

- Множественные точки спавна с координатами, измерением, поворотом камеры (`yaw`/`pitch`) и радиусом случайного разброса.
- Отдельные переключатели для первого входа (`firstJoinEnabled`), возрождения после смерти (`respawnEnabled`) и приоритета над кроватями (`overrideBedSpawn`).
- Поиск безопасной высоты (`safeSpawnCheck`): проверка твёрдого пола, отсутствия лавы, огня, кактусов и свободного пространства в 2 блока.
- Опциональное отключение отбрасывания игроков (`disablePlayerKnockback`).

## Конфигурация (`config/customspawn.json`)

Создаётся при первом запуске сервера:

```json
{
  "enabled": true,
  "overrideBedSpawn": true,
  "firstJoinEnabled": true,
  "respawnEnabled": true,
  "safeSpawnCheck": true,
  "disablePlayerKnockback": true,
  "spawnPoints": [
    {
      "name": "Default Spawn",
      "dimension": "minecraft:overworld",
      "x": 0.0,
      "y": 70.0,
      "z": 0.0,
      "radius": 25,
      "yaw": 0.0,
      "pitch": 0.0,
      "enabled": true
    }
  ]
}
```

## Команды (OP)

- `/customspawn add [radius] [name]` — добавить текущую позицию как точку спавна;
- `/customspawn list` — список точек с кнопкой удаления;
- `/customspawn remove <номер>` — удалить точку по номеру;
- `/customspawn reload` — перезагрузить `config/customspawn.json`;
- `/customspawn toggle` — включить или отключить мод;
- `/customspawn knockback` — переключить отключение отбрасывания;
- `/customspawn test` — протестировать телепортацию на себе.

## Сборка

Требуется Java 21:

```bash
./gradlew build
```
