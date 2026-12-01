# Candy Clean UI

Клиентский Fabric-мод для Minecraft 1.21.1, убирающий навязчивые всплывающие уведомления и лишние системные экраны клиента.

## Возможности

- Скрывает всплывающие уведомления (toasts):
  - предупреждение о неподписанном чате (`UNSECURE_SERVER_WARNING`);
  - уведомления о достижениях (`AdvancementToast`);
  - уведомления об открытии рецептов (`RecipeToast`);
  - обучающие подсказки (`TutorialToast`).
- Пропускает экран первичной настройки доступности (`AccessibilityOnboardingScreen`).
- Управляет видимостью и приоритетом встроенного ресурспака через миксины `PackScreenMixin`, `ResourcePackManagerMixin` и `ResourcePackProfileMixin`.

## Сборка

Мод компилируется напрямую против intermediary-маппингов Fabric с помощью скрипта `build_mod.py` (требуется Python 3 и JDK 21):

```bash
# Укажите путь к клиенту Minecraft с установленным Fabric 1.21.1 (по умолчанию ~/.minecraft или %APPDATA%\.minecraft)
MC_GAME_DIR=/path/to/.minecraft python build_mod.py
```

При необходимости можно явно указать пути через переменные окружения `MC_CLIENT_JAR` и `FABRIC_API_JAR`. Готовый JAR сохраняется в `build/libs/candy-clean-ui-1.0.0.jar`.
