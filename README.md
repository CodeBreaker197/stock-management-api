# Stock Management API (Spring Boot + Spring Data JPA + PostgreSQL)

REST API для учёта складских остатков.

## Что реализовано

- `POST /products` — создаёт товар с нулевым остатком.
- `GET /products` — возвращает список товаров и текущие остатки.
- `POST /products/{sku}/receive` — принимает положительное количество.
- `POST /products/{sku}/ship` — списывает количество, только если остатка достаточно.
- **Первый бонус:** `GET /products/{sku}/history` — возвращает историю приёмок и списаний.

## Требования

- JDK 21;
- Maven 3.9+;
- PostgreSQL 14+ (или совместимая актуальная версия);
- доступ к Maven Central при первой сборке.

Проект использует Spring Boot 4.2.0, Spring MVC, Spring Data JPA/Hibernate и драйвер PostgreSQL.

## 1. Создание PostgreSQL базы

Hibernate умеет создавать и обновлять **таблицы внутри уже существующей базы**, 
но `ddl-auto=update` не создаёт саму базу данных.

Подключитесь к PostgreSQL под суперпользователем (обычно `postgres`) и выполните:

```sql
CREATE USER inventory WITH PASSWORD 'change-this-password';
CREATE DATABASE inventory OWNER inventory;
```

Если база и пользователь уже есть, этот шаг повторно выполнять не нужно. При необходимости смените пароль на свой.

## 2. Настройка подключения

Параметры хранятся в `src/main/resources/application.properties`. 
Значения по умолчанию подходят для локальной разработки:

```properties
spring.config.import=optional:file:.env[.properties]
spring.datasource.url=jdbc:postgresql://localhost:5432/${POSTGRES_DB}
spring.datasource.username=${POSTGRES_USER}
spring.datasource.password=${POSTGRES_PASSWORD}
spring.datasource.driver-class-name=org.postgresql.Driver
spring.jpa.hibernate.ddl-auto=update
spring.jpa.open-in-view=false
server.port=${PORT}
```

Приложение считывает настройки из переменных окружения, а также автоматически подхватывает файл .env 
из корня проекта благодаря директиве `spring.config.import=optional:file:.env[.properties]`

Для запуска на другом сервере создайте файл .env (по образцу .env.example) или задайте следующие переменные окружения:
- `POSTGRES_DB` — имя базы данных PostgreSQL;
- `POSTGRES_USER` — имя пользователя БД;
- `POSTGRES_PASSWORD` — пароль пользователя БД;
- `PORT` — порт, на котором запустится приложение.


## Работа со схемой базы данных

Параметр `spring.jpa.hibernate.ddl-auto=update` автоматически создаёт отсутствующие таблицы (products и movements) 
и применяет совместимые изменения схемы без удаления существующих данных.
- Не используйте режимы `create` или `create-drop` на базе, данные которой необходимо сохранить.
- Режим `update` не заменяет полноценные инструменты версионирования сложных миграций (Flyway / Liquibase);
  в рамках данного проекта отдельный migration framework не подключался.

## 3. Сборка, тесты и запуск

Из корня проекта:

```bash
mvn clean test
mvn package
java -jar target/inventory-api-1.0.0.jar
```

Либо запускайте через Maven:

```bash
mvn spring-boot:run
```

Сервер слушает порт `8080` по умолчанию. Чтобы использовать другой порт, задайте `PORT=8081`.
Тесты сервиса используют mocks и не требуют доступной PostgreSQL базы. Для проверки полного старта и
генерации таблиц нужен работающий PostgreSQL и фактический запуск приложения.

## 4. Примеры запросов

Создать товар:

```bash
curl -i -X POST http://localhost:8080/products \
  -H 'Content-Type: application/json' \
  -d '{"sku":"COFFEE-1","name":"Кофе"}'
```

Ожидаемый ответ: `201 Created` и JSON с `sku`, `name`, `stock: 0`.

Получить товары:

```bash
curl -i http://localhost:8080/products
```

Принять 5 единиц:

```bash
curl -i -X POST http://localhost:8080/products/COFFEE-1/receive \
  -H 'Content-Type: application/json' \
  -d '{"qty":5}'
```

Списать 3 единицы:

```bash
curl -i -X POST http://localhost:8080/products/COFFEE-1/ship \
  -H 'Content-Type: application/json' \
  -d '{"qty":3}'
```

Посмотреть историю:

```bash
curl -i http://localhost:8080/products/COFFEE-1/history
```

После приёмки 5 и списания 3 конечный остаток равен 2. История содержит тип движения (`RECEIVE` или `SHIP`),
количество (`qty`) и время (`createdAt`) в ISO-8601 формате.

## 5. Ответы с ошибками

Ошибка возвращается единым объектом `{"error":"понятное сообщение"}`:

- `400 Bad Request` — некорректный JSON, пустой `sku`/`name`, или `qty` не является целым положительным числом;
- `404 Not Found` — товар или маршрут не найден;
- `409 Conflict` — повторный `sku`, нехватка остатка или переполнение допустимого диапазона остатка;
- `405 Method Not Allowed` — метод HTTP не поддерживается для маршрута.

Попытка списать больше доступного количества не изменяет остаток и не записывает движение.
Если ошибка сохранения произойдёт при операции приёмки/списания, транзакция откатит обе записи: 
изменение остатка и историю.

## Структура проекта

```text
src/main/java/com/dionysos/inventory/
├── InventoryApplication.java       # точка входа Spring Boot
├── api/                             # REST-контроллер и преобразование ошибок
├── dto/                             # JSON-контракты запросов и ответов
├── exception/                       # ошибка бизнес-уровня с HTTP-кодом
├── model/                           # JPA сущности Product и Movement
├── repository/                      # Spring Data JPA репозитории
└── service/                         # бизнес-правила и транзакции
src/main/resources/application.properties
src/test/java/com/dionysos/inventory/service/ProductServiceTest.java
```

Все классы находятся в базовом пакете `com.dionysos.inventory` или его подпакетах, поэтому Spring Boot 
автоматически обнаруживает сервисы, контроллеры, сущности и репозитории.
