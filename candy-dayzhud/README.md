# Candy DayZ HUD

Клиентский мод для Minecraft Fabric 1.21.1, заменяющий ванильные полосы статуса на компактный HUD в стиле DayZ Standalone.

## Возможности

- **Индикаторы выживания**: здоровье, голод, жажда (интеграция с Tough As Nails), броня и температура тела.
- **Цветовая индикация и пульсация**: градиент от белого (>75%) через жёлтый и оранжевый к красному (<25%) с пульсацией при критических значениях (<18%).
- **Динамические шевроны**: стрелки изменения вверх/вниз при восстановлении или потере здоровья, еды и воды.
- **Индикатор кровотечения**: совместим с эффектом кровотечения из `candy-medicine`.
- **Температура**: режимы `AUTO_HIDE` (скрыт при комфортной температуре), `SUBTLE_ALWAYS` и постоянное отображение; скрывает стандартный термометр и капли воды Tough As Nails.
- **Минимализм**: отключает ванильные полосы опыта, сердечек, голода и брони, сохраняя индикатор кислорода под водой.

## Конфигурация (`config/candy_dayzhud.json`)

```json
{
  "orientation": "VERTICAL",
  "hudAnchor": "BOTTOM_RIGHT",
  "xOffset": 0,
  "yOffset": 0,
  "scale": 1.0,
  "showChevrons": true,
  "hideVanillaXp": true,
  "hideVanillaStatusBars": true,
  "showArmorWhenZero": true,
  "enableCriticalPulse": true,
  "showDarkBadgeBackground": true,
  "showTemperature": true,
  "temperatureMode": "AUTO_HIDE"
}
```

## Сборка

Перед сборкой поместите compileOnly-зависимости (`ToughAsNails` и `GlitchCore`) в папку `libs/` — подробнее см. [libs/README.md](libs/README.md).

```bash
./gradlew build
```
