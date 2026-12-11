# Mini Bank Spring

Базовое Spring Boot приложение на Java 21 и Maven.

## Запуск

В IntelliJ IDEA запустите `german.dev.MiniBankApplication` с JDK 21.
Если Maven доступен в терминале, можно запустить приложение командой:

```bash
mvn spring-boot:run
```

## Проверка

```bash
curl -i http://localhost:8080/actuator/health
```

Ожидается HTTP 200 и `{"status":"UP"}`. Подключение к PostgreSQL не требуется.