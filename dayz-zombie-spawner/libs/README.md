# Зависимости сборки

Для сборки `dayz-zombie-spawner` в эту папку необходимо поместить собранный JAR-файл мода `admin-loot-spawner-fabric`:

- `admin-loot-spawner-1.0.0.jar`

Его можно собрать непосредственно из соседней директории этого репозитория:

```bash
cd ../admin-loot-spawner-fabric
./gradlew build
cp build/libs/admin-loot-spawner-1.0.0.jar ../dayz-zombie-spawner/libs/
```
