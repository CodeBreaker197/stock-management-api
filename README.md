# Stock Management API

REST API для учёта складских остатков. Проект реализован на Java 21, Spring Boot, Spring MVC, Spring Data JPA/Hibernate и PostgreSQL. API проверяется командами `curl` или Postman.

## 1. Что понадобится

Установите и проверьте:

- **JDK 21**;
- **Maven 3.9 или новее**;
- **PostgreSQL 14 или новее**, запущенный и доступный на `localhost:5432`;
- `psql` — клиент командной строки PostgreSQL;
- `curl` (на Windows используйте `curl.exe` в PowerShell);
- доступ к Maven Central при первой сборке, чтобы Maven скачал зависимости.

Проверьте версии:

```bash
java -version
mvn -version
psql --version
curl --version
```

Если команды `java`, `mvn` или `psql` не найдены, установите соответствующий инструмент и откройте новый терминал. До продолжения убедитесь, что JDK именно версии 21 и Maven доступен.

### Запуск службы PostgreSQL

PostgreSQL должен быть не просто установлен, а запущен.

- **Ubuntu/Debian:** `sudo systemctl enable --now postgresql`
- **macOS с Homebrew:** посмотрите установленное имя пакета командой `brew services list`, затем запустите соответствующий пакет PostgreSQL, например `brew services start postgresql@16` (номер зависит от установленной версии).
- **Windows:** откройте PowerShell от имени администратора, выполните `Get-Service *postgres*` и запустите найденную службу командой `Start-Service <имя-службы>`; подставьте точное имя из вывода.

Если PostgreSQL настроен на порт, отличный от `5432`, измените `DB_URL` по инструкции в разделе 3.

## 2. Создание базы PostgreSQL

Hibernate может автоматически создать и обновить **таблицы в существующей базе**, но не создаёт саму базу PostgreSQL. Базу и пользователя нужно подготовить один раз.

### 2.1. Подключитесь администратором PostgreSQL

В терминале выполните:

```bash
psql -h localhost -p 5432 -U postgres -d postgres
```

Введите пароль администратора, если клиент его запросит. В открывшейся консоли `psql` выполните следующие SQL-команды:

```sql
CREATE ROLE inventory WITH LOGIN PASSWORD 'inventory';
CREATE DATABASE inventory OWNER inventory;
\q
```

Это команды для **первичного создания**. Если роль или база уже существуют, не создавайте их повторно: проверьте текущие
настройки. Для установки ожидаемого пароля существующей роли выполните из административной консоли `ALTER ROLE inventory WITH PASSWORD 'inventory';`. Если база уже есть, но у неё другой владелец, выполните `ALTER DATABASE inventory OWNER TO inventory;`. Убедитесь, что роль и база существуют и владелец базы `inventory` — роль `inventory`.

> Учётные данные `inventory` / `inventory` предназначены только для локальной разработки и демонстрации. Не используйте этот пароль на публичном или производственном сервере.

### 2.2. Проверьте подключение от имени приложения

```bash
psql -h localhost -p 5432 -U inventory -d inventory -c "SELECT 1;"
```

При запросе введите пароль `inventory`. Ожидаемый результат — одна строка со значением `1`. Если подключение не удалось,
до запуска приложения проверьте службу PostgreSQL, порт, пароль, имя базы и права пользователя.

## 3. Настройки приложения

Настройки находятся в `src/main/resources/application.properties`:

Приложение считывает настройки из переменных окружения, а также автоматически подхватывает файл .env
из корня проекта благодаря директиве `spring.config.import=optional:file:.env[.properties]`

Файл .env.example — это шаблон конфигурации, который Spring Boot не загружает автоматически. Чтобы использовать его 
локально, скопируйте его в .env и при необходимости измените значения. Также можно задавать настройки через переменные 
окружения или конфигурацию запуска IDE.

```properties
spring.config.import=optional:file:.env[.properties]
spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/inventory}
spring.datasource.username=${DB_USERNAME:inventory}
spring.datasource.password=${DB_PASSWORD:inventory}
spring.datasource.driver-class-name=org.postgresql.Driver
spring.jpa.hibernate.ddl-auto=update
spring.jpa.open-in-view=false
server.port=${PORT:8080}
```

Если база и пользователь созданы по командам выше, значения по умолчанию подходят — для первого локального запуска дополнительные переменные не обязательны.

Для другой конфигурации задайте переменные окружения **до запуска приложения**.

**macOS / Linux (Bash/Zsh):**

```bash
export DB_URL='jdbc:postgresql://localhost:5432/inventory'
export DB_USERNAME='inventory'
export DB_PASSWORD='inventory'
export PORT='8080'
```

**Windows (PowerShell):**

```powershell
$env:DB_URL = 'jdbc:postgresql://localhost:5432/inventory'
$env:DB_USERNAME = 'inventory'
$env:DB_PASSWORD = 'inventory'
$env:PORT = '8080'
```

`DB_URL` — JDBC URL; `DB_USERNAME` и `DB_PASSWORD` — учётные данные; `PORT` — порт HTTP-сервера. Если порт изменить, замените `8080` на новое значение и в командах `curl`.

**Важно про `.env.example`:** это образец значений для справки. В текущем коде Spring Boot не загружает файл `.env` автоматически. Простое создание `.env` не применит переменные. Используйте переменные окружения из примеров выше или настройте их в конфигурации запуска IDE. Не коммитьте реальные пароли.

### Автоматическое создание таблиц и сохранность данных

При первом успешном подключении к базе Hibernate создаёт таблицы, описанные JPA-сущностями (`products` и `movements`). `spring.jpa.hibernate.ddl-auto=update` применяется к таблицам внутри существующей базы и не предназначен для создания самой базы. Режим `update` не является полноценной системой версионированных миграций, но в рамках этого задания отдельная зависимость Flyway/Liquibase не добавлена.

Не переключайте `ddl-auto` на `create` или `create-drop`, если нужно сохранить существующие записи. При нормальном перезапуске приложения строки товаров и движений остаются в PostgreSQL.

## 4. Получить код, запустить тесты и собрать проект

Если репозиторий уже склонирован, перейдите в его корневую папку. Если ещё нет — используйте адрес своего репозитория:

```bash
git clone <URL-вашего-репозитория>
cd <папка-проекта>
```

Папка, в которой выполняются следующие команды, должна содержать `pom.xml`.

### 4.1. Запустить все автотесты

```bash
mvn clean test
```

Ожидаемый результат: `BUILD SUCCESS`. Текущий класс ProductServiceTest содержит 3 юнит-теста: приёмка товара, списание и отказ при попытке списать больше доступного остатка.

Отчёты Surefire создаются в `target/surefire-reports/`. На macOS/Linux кратко посмотреть итог можно так:

```bash
grep -h "Tests run:" target/surefire-reports/*.txt
```

Если тесты упали, сначала прочитайте сообщение ошибки и stack trace; не переходите к демонстрации API, пока `mvn clean test` не проходит.

### 4.2. Собрать JAR

```bash
mvn clean package
```

Ожидаемый файл: `target/stock-management-api-1.0.0.jar`. Команда `package` также запускает тесты. Поэтому отдельно выполнять `mvn clean test` нужно для явной проверки тестов, а затем `mvn clean package` — для создания JAR.

### 4.3. Запустить приложение

Можно запустить через Maven:

```bash
mvn spring-boot:run
```

Или сначала собрать JAR по шагу 4.2, затем запустить его:

```bash
java -jar target/stock-management-api-1.0.0.jar
```

Оставьте этот процесс работающим. Первый запуск должен завершиться без ошибки подключения к PostgreSQL; встроенный HTTP-сервер по умолчанию доступен на `http://localhost:8080`.

## 5. Проверка API через curl

Команды ниже — последовательный сценарий для **macOS/Linux (Bash/Zsh)**. Запускайте их во втором терминале, пока приложение работает в первом. SKU создаётся уникальным, поэтому сценарий можно повторять, не удаляя старые данные.

### 5.1. Создать товар

```bash
SKU="DEMO-COFFEE-$(date +%s)"
echo "Используем SKU: $SKU"

curl -i -X POST http://localhost:8080/products \
  -H 'Content-Type: application/json' \
  -d "{\"sku\":\"${SKU}\",\"name\":\"Coffee\"}"
```

Ожидается `201 Created`; в JSON должно быть `"stock":0`.

### 5.2. Получить весь список

```bash
curl -i http://localhost:8080/products
```

Ожидается `200 OK` и массив товаров. В нём должна быть созданная запись.

### 5.3. Приёмка 5 единиц

```bash
curl -i -X POST "http://localhost:8080/products/${SKU}/receive" \
  -H 'Content-Type: application/json' \
  -d '{"qty":5}'
```

Ожидается `200 OK` и остаток `5`.

### 5.4. Списание 3 единиц

```bash
curl -i -X POST "http://localhost:8080/products/${SKU}/ship" \
  -H 'Content-Type: application/json' \
  -d '{"qty":3}'
```

Ожидается `200 OK` и остаток `2`.

### 5.5. Проверить запрет отрицательного остатка

```bash
curl -i -X POST "http://localhost:8080/products/${SKU}/ship" \
  -H 'Content-Type: application/json' \
  -d '{"qty":3}'
```

Ожидается `409 Conflict` с понятным текстом об остатке. Затем повторите `GET /products` и убедитесь, что остаток остался `2`, а не изменился.

### 5.6. Проверить ошибочные входные данные

`qty = 0` — ожидается `400 Bad Request`:

```bash
curl -i -X POST "http://localhost:8080/products/${SKU}/receive" \
  -H 'Content-Type: application/json' \
  -d '{"qty":0}'
```

Пустое название товара — ожидается `400 Bad Request`:

```bash
curl -i -X POST http://localhost:8080/products \
  -H 'Content-Type: application/json' \
  -d '{"sku":"BAD-INPUT","name":" "}'
```

Повторное создание того же SKU — ожидается `409 Conflict`:

```bash
curl -i -X POST http://localhost:8080/products \
  -H 'Content-Type: application/json' \
  -d "{\"sku\":\"${SKU}\",\"name\":\"Duplicate\"}"
```

Несуществующий товар — ожидается `404 Not Found`:

```bash
curl -i -X POST http://localhost:8080/products/NO-SUCH-SKU/ship \
  -H 'Content-Type: application/json' \
  -d '{"qty":1}'
```

### 5.7. Проверить первый бонус — историю движений

```bash
curl -i "http://localhost:8080/products/${SKU}/history"
```

Ожидается `200 OK` и две записи: `RECEIVE` с `qty: 5` и `SHIP` с `qty: 3`, у каждой есть `createdAt` в ISO-8601. Неудачная попытка списать ещё 3 единицы не должна добавить запись в историю.

### Сценарий PowerShell для Windows

В PowerShell используйте `curl.exe`, а не псевдоним `curl`. Перед началом задайте уникальный SKU:

```powershell
$sku = "DEMO-COFFEE-$([DateTimeOffset]::UtcNow.ToUnixTimeSeconds())"
Write-Host "Используем SKU: $sku"

curl.exe -i -X POST "http://localhost:8080/products" `
  -H "Content-Type: application/json" `
  -d "{`"sku`":`"$sku`",`"name`":`"Coffee`"}"

curl.exe -i "http://localhost:8080/products"

curl.exe -i -X POST "http://localhost:8080/products/$sku/receive" `
  -H "Content-Type: application/json" `
  -d "{`"qty`":5}"

curl.exe -i -X POST "http://localhost:8080/products/$sku/ship" `
  -H "Content-Type: application/json" `
  -d "{`"qty`":3}"

# Ожидается 409 Conflict; остаток остаётся равным 2.
curl.exe -i -X POST "http://localhost:8080/products/$sku/ship" `
  -H "Content-Type: application/json" `
  -d "{`"qty`":3}"

# Ожидается 400 Bad Request.
curl.exe -i -X POST "http://localhost:8080/products/$sku/receive" `
  -H "Content-Type: application/json" `
  -d "{`"qty`":0}"

# Ожидается 409 Conflict: SKU уже существует.
curl.exe -i -X POST "http://localhost:8080/products" `
  -H "Content-Type: application/json" `
  -d "{`"sku`":`"$sku`",`"name`":`"Duplicate`"}"

# Ожидается 404 Not Found.
curl.exe -i -X POST "http://localhost:8080/products/NO-SUCH-SKU/ship" `
  -H "Content-Type: application/json" `
  -d "{`"qty`":1}"

curl.exe -i "http://localhost:8080/products/$sku/history"
```

## 6. Проверка таблиц PostgreSQL и сохранности данных

После первого успешного запуска Hibernate должен создать таблицы. В новом терминале выполните:

```bash
psql -h localhost -p 5432 -U inventory -d inventory -c "\dt"
psql -h localhost -p 5432 -U inventory -d inventory -c "SELECT sku, name, stock FROM products ORDER BY sku;"
psql -h localhost -p 5432 -U inventory -d inventory -c "SELECT product_sku, type, qty, created_at FROM movements ORDER BY created_at, id;"
```

В таблице `products` видны товары и их остатки, а в `movements` — успешные приёмки и списания. Таблицы и строки должны существовать в базе и без работающего Java-процесса.

### Проверка сохранения после перезапуска приложения

1. Создайте товар и выполните приёмку/списание из раздела 6.
2. Остановите приложение в терминале, где оно запущено, нажатием `Ctrl+C`.
3. Запустите его повторно той же командой: `mvn spring-boot:run` (или `java -jar target/inventory-api-1.0.0.jar`).
4. В терминале с сохранённой переменной `SKU` вызовите:

```bash
curl -i http://localhost:8080/products
curl -i "http://localhost:8080/products/${SKU}/history"
```

В PowerShell используйте соответствующие команды:

```powershell
curl.exe -i http://localhost:8080/products
curl.exe -i "http://localhost:8080/products/$sku/history"
```

Товар должен остаться в списке с остатком `2`, история должна сохраниться. Важно не удалять базу `inventory` между шагами.

## 7. HTTP-коды и ожидаемые ошибки

| Сценарий | Ожидаемый код |
|---|---:|
| Успешное создание товара | `201 Created` |
| Успешное чтение, приёмка, списание или история | `200 OK` |
| Пустой обязательный параметр, `qty <= 0`, некорректный JSON | `400 Bad Request` |
| Неизвестный товар или маршрут | `404 Not Found` |
| Повторный `sku`, недостаточный остаток или переполнение `int` | `409 Conflict` |
| Неподдерживаемый HTTP-метод | `405 Method Not Allowed` |

Тело ответа об ошибке содержит поле `error` с понятным сообщением. При неуспешном списании ни остаток, ни история движений не должны изменяться. При успешной приёмке/списании изменение остатка и запись истории выполняются в одной транзакции.

## 8. Маршруты API

| Метод | Маршрут | Тело запроса | Назначение |
|---|---|---|---|
| `POST` | `/products` | `{"sku":"COFFEE-1","name":"Coffee"}` | Создать товар с остатком 0 |
| `GET` | `/products` | — | Получить товары и остатки |
| `POST` | `/products/{sku}/receive` | `{"qty":5}` | Увеличить остаток и записать движение |
| `POST` | `/products/{sku}/ship` | `{"qty":3}` | Списать, если остатка достаточно |
| `GET` | `/products/{sku}/history` | — | Получить историю успешных движений; первый бонус |

## 9. Структура исходников

```text
src/main/java/com/dionysos/inventory/
├── StockManagementApiApplication.java       # запуск Spring Boot
├── api/                             # REST-маршруты и единая обработка ошибок
├── dto/                             # JSON-запросы и ответы
├── exception/                       # бизнес-ошибки с HTTP-статусами
├── model/                           # JPA-сущности Product и Movement
├── repository/                      # Spring Data JPA и запросы к БД
└── service/                         # бизнес-правила и транзакции
src/main/resources/application.properties
src/test/java/com/dionysos/inventory/service/ProductServiceTest.java
```

Базовый пакет — `com.dionysos.inventory`. Spring Boot автоматически обнаруживает вложенные пакеты компонентов, сущностей и репозиториев.

## 10. Частые проблемы

- **`mvn: command not found` / Maven не найден:** установите Maven 3.9+ и проверьте `mvn -version`.
- **Неподходящая Java:** проверьте `java -version`; требуется JDK 21.
- **Connection refused:** PostgreSQL не запущен, слушает другой порт или `DB_URL` неверен.
- **`password authentication failed`:** проверьте `DB_USERNAME`/`DB_PASSWORD`, пароль роли PostgreSQL и переменные в терминале, из которого запускается Java.
- **`database "inventory" does not exist`:** создайте базу на шаге 3; Hibernate не создаёт её сам.
- **`relation does not exist`:** убедитесь, что приложение успешно подключилось к правильной базе и завершило старт без ошибки Hibernate.
- **Порт 8080 занят:** задайте свободный порт через `PORT` и обращайтесь к нему в `curl`.
- **Повторный запуск тестового сценария:** он генерирует новый `SKU`; старые данные не мешают повтору.
- **Maven не может скачать зависимости:** проверьте соединение с Maven Central и повторите `mvn clean test`.

## 11. AI.md и прозрачность разработки

Файл [`AI.md`](AI.md) описывает, на каких этапах использовался ИИ, какие решения проверялись самостоятельно и какой пример результата ИИ потребовал исправления. Он входит в репозиторий как отдельный документ о процессе разработки.
