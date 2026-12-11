# Mini Bank Spring

Учебный REST API для счетов, переводов, отчётов и аудита.
Оба профиля работы с базой реализуют одни и те же интерфейсы репозиториев,
поэтому HTTP-контракт сохраняется при переключении между JDBC и Hibernate.

Приложение использует Java 21, Maven, Spring Boot 3.4.1, Spring MVC,
Bean Validation, PostgreSQL, JDBC, Hibernate, Spring Data JPA и Actuator.

## Быстрый запуск

Обязательны JDK 21, Maven и доступ к PostgreSQL.
Для команд ниже понадобятся клиент PostgreSQL (`createdb`, `psql`) и `curl`.
SQL-скрипты можно также выполнить в IntelliJ IDEA или pgAdmin.

### 1. Подготовить базу

Пример рассчитан на новую локальную базу `mini_bank_demo`.
Выполняйте команды из корня проекта. Укажите свою роль PostgreSQL вместо `postgres`.

~~~bash
export DB_USER=postgres
export DB_NAME=mini_bank_demo
export DB_URL="jdbc:postgresql://localhost:5432/$DB_NAME"
read -r -s DB_PASSWORD
export DB_PASSWORD
printf '\n'

PGPASSWORD="$DB_PASSWORD" createdb -h localhost -p 5432 -U "$DB_USER" "$DB_NAME"
PGPASSWORD="$DB_PASSWORD" psql -X -v ON_ERROR_STOP=1 --single-transaction \
  -h localhost -p 5432 -U "$DB_USER" -d "$DB_NAME" \
  -f src/main/resources/schema.sql \
  -f src/main/resources/audit-schema.sql \
  -f src/main/resources/data.sql
~~~

После `read` введите пароль и нажмите Enter. Ввод скрыт.
Если роль не может создавать базы, создайте пустую базу через администратора
PostgreSQL и начните с команды `psql`.

- `schema.sql` создаёт таблицы клиентов, счетов и переводов.
- `audit-schema.sql` создаёт `audit_events`. На существующей базе с уже подготовленными основными таблицами достаточно применить этот скрипт.
- `data.sql` загружает демонстрационные записи. Выполняйте его один раз на новой схеме, поскольку он ссылается на ID из начального набора данных.

При запуске Hibernate проверяет схему через `ddl-auto: validate`.
SQL-скрипты для PostgreSQL выполняются вручную, в том числе при
использовании профиля `jdbc`.

### 2. Запустить приложение

~~~bash
mvn clean compile
mvn spring-boot:run \
  -Dspring-boot.run.main-class=german.dev.MiniBankApplication \
  -Dspring-boot.run.profiles=jdbc
~~~

При первом запуске Maven загружает зависимости из Maven Central.

Для запуска через IntelliJ IDEA выберите `german.dev.MiniBankApplication`,
JDK 21 и задайте переменные окружения `DB_URL`, `DB_USER`, `DB_PASSWORD` в конфигурации
запуска. Профиль задаётся в **Program arguments**,
например `--spring.profiles.active=hibernate`.

| Профиль | Что запускается |
|---|---|
| `jdbc` | JDBC-репозитории для счетов и переводов. Этот профиль выбран по умолчанию. |
| `hibernate` | Hibernate-репозитории для счетов и переводов. Чтобы переключиться, остановите приложение и замените `jdbc` на `hibernate` в команде запуска. |
| `jdbc,demo` или `hibernate,demo` | Один из профилей доступа к данным и демонстрации жизненного цикла Spring-бина, `Aware` и транзакционного прокси. |

Профили `jdbc` и `hibernate` выбираются по одному. Аудит использует
Spring Data JPA в обоих профилях.

## Проверка через curl

Сначала проверьте запуск и операции чтения.
Номера `002` и `004` есть в демонстрационном наборе, оба счёта активны и используют RUB.

~~~bash
BASE_URL=http://localhost:8080
curl -fsS "$BASE_URL/actuator/health"
curl -fsS "$BASE_URL/api/v1/accounts/002"
curl -fsS "$BASE_URL/api/v1/accounts/active"
curl -fsS "$BASE_URL/api/v1/reports/clients/1/accounts"
curl -fsS "$BASE_URL/api/v1/reports/accounts/002/history"
~~~

Ожидается `{"status":"UP"}` от Actuator и `200 OK` от REST-маршрутов.
В истории направления обозначаются `INCOME` и `OUTCOME` относительно запрошенного счёта.

Успешный перевод меняет балансы, поэтому выполните следующий запрос
в демонстрационной базе. Затем прочитайте аудит по номеру отправителя.

~~~bash
curl -i -X POST "$BASE_URL/api/v1/transfers" \
  -H 'Content-Type: application/json' \
  -d '{"fromAccountNumber":"002","toAccountNumber":"004","amount":100.00,"comment":"Проверка REST API"}'
curl -fsS "$BASE_URL/api/v1/audit-events/account/002"
~~~

Ожидается `200 OK` с телом `{"status":"SUCCESS","message":"Transfer completed successfully"}`.
При включённом аудите после фиксации в списке появится `TRANSFER_SUCCESS`.

Для проверки отказа отправьте перевод с одинаковыми номерами счетов.

~~~bash
curl -i -X POST "$BASE_URL/api/v1/transfers" \
  -H 'Content-Type: application/json' \
  -d '{"fromAccountNumber":"002","toAccountNumber":"002","amount":100.00}'
curl -fsS "$BASE_URL/api/v1/audit-events/failed"
~~~

API вернёт `400 Bad Request`, балансы не изменятся, а при включённом аудите появится `TRANSFER_FAILED`. Тело ошибки содержит `timestamp`, `status`, `error`, `message` и `path`. Для ошибок валидации тела запроса дополнительно возвращается массив `errors`.

### Остальные маршруты

Все пути в таблице начинаются с `/api/v1`.

| Раздел | Маршруты |
|---|---|
| Счета | `GET /accounts/{accountNumber}`, `GET /accounts/id/{id}`, `GET /accounts/client/{clientId}`, `GET /accounts/active`, `GET /accounts/blocked`, `GET /accounts?currency=RUB`, `GET /accounts/search?minBalance=100000` |
| Статус счёта | `PATCH /accounts/{id}/status` с телом `{"status":"CLOSED"}`. При успехе возвращает `204 No Content`. Здесь нужен внутренний ID счёта. |
| Переводы | `POST /transfers`, `GET /transfers/account/{accountId}`, `GET /transfers/account/{accountId}/incoming`, `GET /transfers/account/{accountId}/outgoing`, `GET /transfers/successful`, `GET /transfers/without-comment`, `GET /transfers/large?minAmount=100000` |
| Отчёты | `GET /reports/clients/{clientId}/accounts`, `GET /reports/accounts/{accountNumber}/history`, `GET /reports/clients/balance-summary`, `GET /reports/clients/rich?minTotalBalance=500000`, `GET /reports/accounts/with-transfers` |
| Аудит | `GET /audit-events?page=0&size=20`, `GET /audit-events?eventType=TRANSFER_FAILED`, `GET /audit-events/account/{accountNumber}`, `GET /audit-events/failed` |

## Как устроен проект

- **HTTP**. Контроллеры принимают и возвращают DTO. Мапперы преобразуют сущности в ответы. `GlobalExceptionHandler` формирует единый JSON для ошибок.
- **Сервисы**. Spring открывает транзакцию для `DefaultTransferService.transfer()`. Сервис блокирует оба счёта в стабильном порядке, меняет балансы и сохраняет перевод. Ошибка приводит к откату всех этих изменений.
- **Репозитории**. `RepositoryConfig` выбирает реализации `AccountRepository` и `TransferRepository` по профилю. JDBC использует Spring `DataSource` и `DataSourceUtils`, Hibernate получает управляемую сессию через JPA.
- **Аудит**. Успех перевода и смена статуса записываются после фиксации, отказ в переводе — после отката. Spring Data JPA сохраняет запись аудита в отдельной транзакции.
- **Демо**. Профиль `demo` показывает `@PostConstruct`, `@PreDestroy`, `BeanNameAware`, `ApplicationContextAware` и self-invocation. В журнале внутренний вызов `@Transactional` показывает `false`, вызов через прокси — `true`. При штатной остановке срабатывает `@PreDestroy`.

`german.dev.Main` — отдельная консольная точка входа предыдущей версии.
Она вручную собирает компоненты и печатает отчёты.
Для REST и проверки Spring запускайте `german.dev.MiniBankApplication`.
Старое Hibernate-демо можно вызвать из `Main` с аргументами `hibernate --orm-demo`.

## Настройки и границы реализации

| Настройка | По умолчанию | Назначение |
|---|---:|---|
| `bank.transfer.max-amount` | `1000000` | Максимальная сумма одного перевода, включая значение лимита. |
| `bank.transfer.allow-same-currency-only` | `true` | Разрешает переводы только между счетами одной валюты. При `false` проверка отключается, конвертация валют не выполняется. |
| `bank.audit.enabled` | `true` | Управляет записью новых событий в аудит. Логи успешных переводов и смены статуса работают независимо от этой настройки. |

Сводка балансов и отчёт по порогу суммируют значения счетов без пересчёта валют.
Средний баланс округляется до двух знаков одинаково в JDBC и Hibernate.
