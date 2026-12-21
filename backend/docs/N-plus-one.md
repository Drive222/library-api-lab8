# Дополнительное задание. N+1

В финальном `LoanRepository` используются `@EntityGraph(attributePaths = {"book", "reader"})` для `findAll()` и методов поиска выдач. Сами связи `Loan.book` и `Loan.reader` остаются LAZY.

1. Создай минимум 3 выдачи разных книг для разных читателей через Swagger. Для чистой базы подходят: студент R-00001 — 9785446109149; преподаватель R-00002 — 9785170906302 и 9785446111012.
2. Для демонстрации исходной проблемы временно убери `@EntityGraph` у `findAll()` в `LoanRepository`. Перезапусти. В логах очисти вывод, вызови `GET /api/loans`. Считай SELECT только этого запроса. Hibernate сначала читает выдачи, затем может выполнять отдельные SELECT для книг и читателей при доступе к ленивым связям.
3. В текущем DTO считываются только ISBN и номер билета. Hibernate иногда получает идентификатор прямо из прокси, не загружая строку. Чтобы явно показать N+1, временно в `LoanResponse.from` перед `return new LoanResponse(...)` добавь:

```java
loan.getBook().getTitle();
loan.getReader().getFullName();
```

Повтори GET и зафиксируй число SQL-запросов. Оно зависит от количества разных книг/читателей: объекты с одинаковым ID уже находятся в persistence context, поэтому не обязательно ровно N+1.
4. Верни `@EntityGraph(attributePaths = {"book", "reader"})`. Перезапусти. Повтори запрос с тем же набором данных. Ожидается один SELECT с JOIN, который загружает выдачи, книги и читателей. Сделай скриншоты до/после. Удали две временные строки из `LoanResponse` — JSON и исходное поведение API не меняются.
5. В готовом архиве оптимизация уже включена. Тест `jdbcReportsAndSingleQueryForLoans` проверяет через статистику Hibernate, что GET /api/loans выполняет один SQL-запрос.

Настройки логирования в application.properties:

```properties
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
```
