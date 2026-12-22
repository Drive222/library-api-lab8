# Library API и React-клиент

Проект разделён на два самостоятельных приложения:

- `backend/` — Java 21, Spring Boot, REST API, PostgreSQL и серверная логика.
- `frontend/` — React + Vite, браузерный интерфейс, который обращается к API backend.
- `PROJECT_MAP.md` — карта папок и классов с кратким описанием ответственности.
- корневой `pom.xml` — Maven-корень проекта; модуль приложения находится в `backend/`.

## Запуск

Запустите PostgreSQL и укажите пароль пользователя базы в `DB_PASSWORD`. При первом запуске Spring Boot создаёт администратора из `ADMIN_USERNAME` и `ADMIN_PASSWORD`.

Backend из корня проекта в PowerShell:

```powershell
$env:DB_PASSWORD = "ваш-пароль-postgres"
$env:ADMIN_USERNAME = "admin"
$env:ADMIN_PASSWORD = "replace-with-your-own-password"
$env:JWT_SECRET = "your-local-secret-key-at-least-32-bytes-long"
.\mvnw.cmd -pl backend spring-boot:run
```

React-клиент во втором окне терминала из корня проекта:

```powershell
cd frontend
npm ci
npm run dev
```

Откройте `http://localhost:5173`. Vite перенаправляет запросы `/api/**` на backend `http://localhost:8080`. API отдельно доступен на `http://localhost:8080`, документация OpenAPI — на `/swagger-ui.html`.

Для запуска PostgreSQL через Docker из корня проекта задайте `DB_PASSWORD`, затем выполните `docker compose -f backend/compose.yaml up -d`.

## Быстрый ориентир

React-компоненты и стили находятся только в `frontend/src`. REST-контроллеры backend находятся в `backend/src/main/java/kg/course/library/web`. Пакет `web/page` обслуживает старые серверные HTML-страницы Thymeleaf; это часть backend, а не React-клиент.

Подробное описание назначения классов находится в [PROJECT_MAP.md](PROJECT_MAP.md).
