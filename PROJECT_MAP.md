# Карта проекта

## Корень

| Путь | Назначение |
| --- | --- |
| `backend/` | Spring Boot API и серверная логика |
| `frontend/` | Отдельное React/Vite приложение |
| `README.md` | Основные команды запуска |

## Backend: Java-пакеты

Путь исходников: `backend/src/main/java/kg/course/library/`.

### Запуск и настройки

| Класс | Что делает |
| --- | --- |
| `LibraryApiApplication` | Точка входа Spring Boot |
| `config/LibraryConfig` | Создаёт общий `Clock` для логики дат |
| `config/Lab7Config` | Настраивает Open Library HTTP-клиент, кэш, фоновые задачи и планировщик |
| `config/OpenApiSecurityConfig` | Настраивает OpenAPI/Swagger и описание авторизации |
| `config/WebSocketConfig` | Включает STOMP/WebSocket для событий выдачи книг |

### Предметная область — `domain/`

| Класс | Что делает |
| --- | --- |
| `Isbn` | Проверяет и нормализует ISBN |
| `Item`, `Describable` | Базовая модель библиотечного издания и контракт описания |
| `PaperBook`, `Magazine` | Модели бумажной книги и журнала |
| `ReaderCard`, `ReaderCategory` | Правила читательского билета, лимиты и сроки выдачи по категории |
| `BookStat` | Пара «название книги — число выдач» для отчётов |
| `LibraryException` | Базовая бизнес-ошибка библиотеки |
| `BookUnavailableException` | Нет доступного экземпляра |
| `BookVersionConflictException` | Книга была изменена параллельно |
| `LimitExceededException` | Превышен читательский лимит |
| `NotFoundException` | Запрошенная библиотечная запись не найдена |
| `OverdueException` | Операция запрещена из-за просрочки |
| `LibraryUtils` | Общие утилиты для учебных задач и нормализации данных |

### Хранение данных — `entity/` и `repository/`

| Папка / класс | Что делает |
| --- | --- |
| `entity/Author` | Автор книги в базе |
| `entity/Book` | Книга, авторы, экземпляры и версия записи |
| `entity/Loan` | Выдача книги читателю и её жизненный цикл |
| `entity/Reader` | Читатель и его билет |
| `entity/Role` | Роли `READER`, `LIBRARIAN`, `ADMIN` |
| `entity/User` | Учётная запись и связь с читателем |
| `repository/AuthorRepository` | Запросы к авторам |
| `repository/BookRepository` | Запросы и поиск книг |
| `repository/BookSpecifications` | Условия фильтрации каталога |
| `repository/LoanRepository` | Запросы по выдачам |
| `repository/LoanSpecifications` | Условия фильтрации выдач |
| `repository/ReaderRepository` | Запросы к читателям |
| `repository/ReportRepository` | SQL-агрегации для отчётов |
| `repository/UserRepository` | Поиск учётных записей |

### Правила и интеграции — `service/`

| Класс | Что делает |
| --- | --- |
| `LibraryService` | Основные операции каталога, читателей и выдач |
| `BookCsvImporter` | Импорт книг из CSV |
| `BookDetails` | Данные книги, полученные из внешнего каталога |
| `OpenLibraryClient` | Получает сведения о книге из Open Library |
| `OpenLibraryRetryPredicate` | Решает, повторять ли неудачный HTTP-запрос |
| `CoverStorageService` | Сохраняет загруженные обложки |
| `CoverThumbnailService` | Создаёт миниатюры обложек |
| `OverdueReportScheduler` | Создаёт и хранит CSV-отчёты о просрочках |
| `ViewCounter` | Считает просмотры книг в памяти |

### Входящие запросы — `web/`

Контроллеры принимают HTTP-запросы, проверяют входные данные и вызывают сервисы. DTO (`*Request`, `*Response`) описывают JSON-контракт API.

| Класс | Что делает |
| --- | --- |
| `AuthController` | Регистрация, JWT-вход и создание библиотекаря |
| `BookController` | Каталог, поиск, карточка и изменение книг |
| `BookImportController` | Импорт каталога из CSV |
| `BookDetailsBatchController` | Пакетный запрос сведений из Open Library |
| `CoverController` | Загрузка и выдача обложек |
| `LoanController` | Список выдач, выдача и возврат книг |
| `ReaderController` | Управление читателями |
| `MeController` | Данные текущего пользователя и его выдачи |
| `ReportController` | Статистика и отчёты API |
| `ReportFilesController` | Список и скачивание файлов отчётов |
| `ApiExceptionHandler` | Преобразует ошибки API в HTTP Problem Details |
| `BookDetailsBatchRequest`, `BookDetailsBatchResult` | Запрос и результат пакетного поиска книги |
| `BatchIssueRequest`, `IssueRequest` | Данные для одной или нескольких выдач |
| `CreateBookRequest`, `UpdateBookRequest`, `BookResponse` | Создание, изменение и ответ API для книги |
| `CreateReaderRequest`, `ReaderResponse` | Создание читателя и ответ API |
| `LoginRequest`, `RegisterRequest`, `LibrarianRequest` | Данные аутентификации и регистрации |
| `LoanResponse`, `PageResponse` | Ответ API для выдачи и пагинированных списков |

### Вход и безопасность — `security/`

| Класс | Что делает |
| --- | --- |
| `SecurityConfig` | Настраивает отдельные правила безопасности API и веб-страниц |
| `AuthService` | Проверяет учётные данные и выполняет регистрацию |
| `JwtTokenService` | Создаёт и проверяет JWT |
| `UserAccountService` | Загружает пользователя для Spring Security |
| `AdminInitializer` | Создаёт или обновляет начальную учётную запись администратора |
| `LoanSecurity` | Проверяет доступ пользователя к операциям с выдачами |
| `SecurityProblemHandlers` | Формирует ответы на ошибки входа и доступа |
| `InvalidCredentialsException` | Ошибка неверных учётных данных |

### События — `events/`

| Класс | Что делает |
| --- | --- |
| `LoanChangedEvent` | Данные события выдачи или возврата |
| `LoanEventListener` | После фиксации транзакции публикует событие в WebSocket-тему |

### Старый серверный интерфейс — `web/page/`

`CatalogPageController` обслуживает HTML-страницы Thymeleaf (`/login`, `/books`, `/loans`, `/reports`). `BookForm` — модель и правила валидации HTML-формы книги. Эти классы работают внутри Spring Boot и не являются React-компонентами.

## Frontend: React

Путь: `frontend/src/`.

| Файл | Что делает |
| --- | --- |
| `main.jsx` | Создаёт React root и подключает стили |
| `App.jsx` | Экран входа, каталог, выдачи и карточка книги; компонент `Cover` сначала показывает пользовательскую обложку из backend, затем пробует Open Library по ISBN и по ID обложки из карточки книги |
| `styles.css` | Стили приложения и адаптивная раскладка |
| `vite.config.js` | Dev-сервер на порту 5173 и прокси API на порт 8080 |

`frontend/package.json` содержит команды `dev`, `build`, `preview`; `package-lock.json` фиксирует версии npm-зависимостей.

Публичные обложки берутся с [Open Library Covers API](https://openlibrary.org/dev/docs/api/covers). Параметр `default=false` позволяет переключиться на следующий источник, если для ISBN обложки нет.

## Ресурсы и проверки

- `backend/src/main/resources/db/migration/` — миграции Flyway.
- `backend/src/main/resources/frontend/templates/` — шаблоны старого Thymeleaf интерфейса.
- `backend/src/main/resources/frontend/static/` — его CSS и JavaScript.
- `backend/src/test/java/` — тесты доменных правил, сервисов, API, безопасности и репозиториев.
