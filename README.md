# AlphaApplications

Стартовый каркас интеграции Discord и Minecraft для AlphaGrief.

## Состав
- `discord-bot` — Discord-бот на JDA.
- `minecraft-plugin` — плагин Paper с интеграцией LuckPerms.
- `shared` — общие заметки по проекту.

## Требования
- Java 21
- Maven
- Paper 1.21.11
- Discord Bot Token
- LuckPerms

## Сборка
В корне проекта выполните:

```bash
mvn clean package
```

> Важно: это начальный каркас, а не законченная система. Двусторонняя синхронизация Discord ↔ LuckPerms, полноценная привязка аккаунтов, обработка заявок и жалоб требуют дальнейшей реализации и тестирования. Не используйте его на рабочем сервере без проверки.
