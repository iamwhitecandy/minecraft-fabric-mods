# Candy F5 Donate

Лёгкий клиентский Fabric-мод для Minecraft 1.21.1, переназначающий клавишу переключения камеры (`F5` / `togglePerspectiveKey`) на открытие серверного меню `/donate`.

## Принцип работы

Миксин `MinecraftClientMixin` перехватывает `handleInputEvents` в начале тика, поглощает нажатие клавиши переключения перспективы (при закрытых экранах) и отправляет на сервер команду `/donate`. Мод рассчитан на совместную работу с `candy-firstperson` и `candy-coins`.

## Сборка

Мод компилируется против intermediary-маппингов Fabric через `build_mod.py` (Python 3 + JDK 21):

```bash
MC_GAME_DIR=/path/to/.minecraft python build_mod.py
```

При необходимости задайте `MC_CLIENT_JAR` и `FABRIC_API_JAR`. Собранный JAR появляется в `build/libs/candy-f5-donate-1.0.0.jar`.
