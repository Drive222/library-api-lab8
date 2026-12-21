# Задание 7. Демонстрация SQL-инъекции и защита

Проводить только локально на своей учебной базе с тестовыми данными. Не публиковать уязвимый эндпоинт. В готовом приложении оставлен **только безопасный** метод `ReportRepository.searchBooksByTitle`, временного эндпоинта нет — это конечное состояние по методичке.

Для доказательства работы в Swagger можно временно создать в `web` файл `DebugBookController.java`:

```java
package kg.course.library.web;

import kg.course.library.repository.ReportRepository;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/debug/books")
public class DebugBookController {
    private final ReportRepository reports;
    public DebugBookController(ReportRepository reports) { this.reports = reports; }

    @GetMapping
    public List<ReportRepository.BookSearchRow> search(@RequestParam("title") String title) {
        return reports.searchBooksByTitle(title);
    }
}
```

1. В `ReportRepository` временно замени только метод `searchBooksByTitle` на следующий уязвимый вариант:

```java
public List<BookSearchRow> searchBooksByTitle(String title) {
    return jdbc.sql("SELECT isbn, title, year, copies FROM books WHERE title = '" + title + "'")
            .query(BookSearchRow.class).list();
}
```

2. Перезапусти приложение. Swagger → `GET /api/debug/books` → Try it out. В параметр `title` вставь по очереди (без добавочных кавычек):

```text
' OR '1'='1
```

Ожидаются все записи books, поскольку условие всегда истинно (на чистой учебной базе это весь каталог). Второй запрос:

```text
' UNION SELECT card_number, full_name, 0, 0 FROM readers --
```

Ожидаются данные читателей: `isbn` содержит номер билета, `title` — ФИО. Четыре столбца UNION совместимы по типам; `--` комментирует завершающую кавычку. Сделай скриншоты.

3. Верни безопасный метод:

```java
public List<BookSearchRow> searchBooksByTitle(String title) {
    if (title == null) throw new IllegalArgumentException("Название должно быть задано");
    return jdbc.sql("""
            SELECT isbn, title, year, copies FROM books
            WHERE catalog_active = TRUE AND title = :title
            ORDER BY isbn
            """).param("title", title).query(BookSearchRow.class).list();
}
```

4. Перезапусти. Оба вредоносных параметра теперь должны вернуть `[]`. Обычное название `Война и мир` должно вернуть книгу. Сделай скриншоты.
5. Удали `DebugBookController.java` и перезапусти. Временного маршрута больше нет. Именно такое состояние уже содержится в готовом архиве.

Параметр передаётся отдельно от SQL-кода: СУБД воспринимает кавычки, `OR`, `UNION` как обычный текст. В интеграционном тесте `injectionDemonstrationOnlyInTestDatabase` также есть оба запроса до/после защиты, без публичного уязвимого эндпоинта.
