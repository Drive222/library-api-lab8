
package kg.course.library.web.page;

import kg.course.library.domain.Isbn;
import kg.course.library.domain.BookVersionConflictException;
import kg.course.library.domain.ReaderCategory;
import kg.course.library.entity.Book;
import kg.course.library.entity.Loan;
import kg.course.library.entity.User;
import kg.course.library.repository.UserRepository;
import kg.course.library.service.LibraryService;
import kg.course.library.service.OverdueReportScheduler;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

@Controller
public class CatalogPageController {

    private final LibraryService library;
    private final UserRepository users;
    private final OverdueReportScheduler overdueReports;

    public CatalogPageController(
            LibraryService library,
            UserRepository users,
            OverdueReportScheduler overdueReports) {
        this.library = library;
        this.users = users;
        this.overdueReports = overdueReports;
    }

    private void common(Model model, Authentication auth) {
        model.addAttribute("username", auth == null ? "" : auth.getName());
        String role = auth == null ? "" : auth.getAuthorities().toString();
        model.addAttribute("isReader", role.contains("ROLE_READER"));
        model.addAttribute("isStaff",
                role.contains("ROLE_LIBRARIAN") || role.contains("ROLE_ADMIN"));
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping({"/", "/books"})
    public String books(
            @RequestParam(defaultValue = "") String title,
            @RequestParam(defaultValue = "") String author,
            @RequestParam(defaultValue = "0") int page,
            Model model,
            Authentication auth,
            @RequestHeader(value = "HX-Request", required = false) String htmx) {

        common(model, auth);

        Page<Book> result = library.searchBooks(
                title, author, null, null, null,
                PageRequest.of(Math.max(0, page), 10));

        model.addAttribute("books", result);
        model.addAttribute("title", title);
        model.addAttribute("author", author);

        return "true".equalsIgnoreCase(htmx)
                ? "books/table :: table"
                : "books/list";
    }

    @GetMapping("/books/{isbn}")
    public String book(
            @PathVariable String isbn,
            Model model,
            Authentication auth) {

        common(model, auth);
        Book book = library.getBook(new Isbn(isbn));

        model.addAttribute("book", book);
        model.addAttribute("available",
                library.availableCopies(book.getIsbn()));

        return "books/detail";
    }

    @GetMapping("/books/new")
    public String newBook(Model model, Authentication auth) {
        common(model, auth);
        model.addAttribute("bookForm", new BookForm());
        model.addAttribute("editing", false);
        return "books/form";
    }

    @PostMapping("/books")
    public String create(
            @Valid @ModelAttribute BookForm bookForm,
            BindingResult errors,
            Model model,
            Authentication auth,
            RedirectAttributes redirect) {

        common(model, auth);

        if (errors.hasErrors()) {
            model.addAttribute("editing", false);
            return "books/form";
        }

        try {
            library.addBook(
                    new Isbn(bookForm.getIsbn()),
                    bookForm.getTitle(),
                    Arrays.stream(bookForm.getAuthors().split(","))
                            .map(String::trim)
                            .filter(v -> !v.isBlank())
                            .toList(),
                    bookForm.getYear(),
                    bookForm.getCopies());

            redirect.addFlashAttribute(
                    "success", "Книга успешно добавлена");

            return "redirect:/books/" + bookForm.getIsbn();

        } catch (RuntimeException ex) {
            errors.reject("book.error", ex.getMessage());
            model.addAttribute("editing", false);
            return "books/form";
        }
    }

    @GetMapping("/books/{isbn}/edit")
    public String edit(
            @PathVariable String isbn,
            Model model,
            Authentication auth) {

        common(model, auth);

        Book b = library.getBook(new Isbn(isbn));

        BookForm f = new BookForm();
        f.setIsbn(isbn);
        f.setTitle(b.getTitle());
        f.setAuthors(b.getAuthors().stream()
                .map(a -> a.getName())
                .reduce((a, c) -> a + ", " + c)
                .orElse(""));
        f.setYear(b.getYear());
        f.setCopies(b.getCopies());

        model.addAttribute("bookForm", f);
        model.addAttribute("editing", true);
        model.addAttribute("version", b.getVersion());

        return "books/form";
    }

    @PostMapping("/books/{isbn}/edit")
    public String update(
            @PathVariable String isbn,
            @Valid @ModelAttribute BookForm bookForm,
            BindingResult errors,
            @RequestParam long version,
            Model model,
            Authentication auth,
            RedirectAttributes redirect) {

        common(model, auth);

        if (errors.hasErrors()) {
            model.addAttribute("editing", true);
            model.addAttribute("version", version);
            return "books/form";
        }

        try {
            library.updateBook(
                    new Isbn(isbn),
                    bookForm.getTitle(),
                    bookForm.getYear(),
                    bookForm.getCopies(),
                    version);

            redirect.addFlashAttribute(
                    "success", "Изменения сохранены");

            return "redirect:/books/" + isbn;

        } catch (BookVersionConflictException ex) {
            errors.reject("book.versionConflict",
                    "Книгу уже изменили. Обновите страницу, чтобы загрузить актуальные данные, и повторите редактирование.");
            model.addAttribute("editing", true);
            model.addAttribute("version", version);
            return "books/form";
        } catch (OptimisticLockingFailureException ex) {
            errors.reject("book.versionConflict",
                    "Книгу уже изменили. Обновите страницу, чтобы загрузить актуальные данные, и повторите редактирование.");
            model.addAttribute("editing", true);
            model.addAttribute("version", version);
            return "books/form";
        } catch (RuntimeException ex) {
            errors.reject("book.error", ex.getMessage());
            model.addAttribute("editing", true);
            model.addAttribute("version", version);
            return "books/form";
        }
    }

    @DeleteMapping("/books/{isbn}")
    @ResponseBody
    public String delete(@PathVariable String isbn) {
        library.removeBook(new Isbn(isbn));
        return "";
    }

    @GetMapping("/reports")
    public String reports(Model model, Authentication auth) {
        common(model, auth);
        return "reports";
    }

    @PostMapping("/reports/generate")
    public String generateReport(RedirectAttributes redirect) {
        try {
            Path file = overdueReports.write(LocalDate.now());

            redirect.addFlashAttribute(
                    "success", "Отчёт успешно создан");

            redirect.addFlashAttribute(
                    "reportFile", file.getFileName().toString());

        } catch (IOException e) {
            redirect.addFlashAttribute(
                    "error", "Ошибка создания отчёта: " + e.getMessage());
        }

        return "redirect:/reports";
    }

    @GetMapping("/reports/download/{filename}")
    public ResponseEntity<byte[]> downloadReport(
            @PathVariable String filename) throws IOException {

        if (!filename.matches(
                "overdue-\\d{4}-\\d{2}-\\d{2}\\.csv")) {
            return ResponseEntity.notFound().build();
        }

        Path directory = overdueReports.dir();
        Path file = directory.resolve(filename).normalize();

        if (!file.startsWith(directory)
                || !Files.isRegularFile(file)) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(Files.readAllBytes(file));
    }

    @GetMapping("/loans")
    public String loans(
            Model model,
            Authentication auth,
            @RequestHeader(value = "HX-Request", required = false) String htmx) {

        common(model, auth);

        model.addAttribute("loans",
                library.findAllLoans().stream()
                        .filter(Loan::isActive)
                        .toList());

        model.addAttribute("today", LocalDate.now());

        return "true".equalsIgnoreCase(htmx)
                ? "loans/table :: loanTable"
                : "loans/list";
    }

    @PostMapping("/loans/issue")
    public String issue(
            @RequestParam String cardNumber,
            @RequestParam String isbn,
            Model model,
            Authentication auth) {

        common(model, auth);

        try {
            library.issueBook(
                    cardNumber,
                    new Isbn(isbn),
                    LocalDate.now());

        } catch (RuntimeException ex) {
            model.addAttribute("operationError", ex.getMessage());
        }

        model.addAttribute("loans",
                library.findAllLoans().stream()
                        .filter(Loan::isActive)
                        .toList());

        model.addAttribute("today", LocalDate.now());

        return "loans/board :: loanBoard";
    }

    @PostMapping("/loans/{id}/return")
    public String returnLoan(
            @PathVariable long id,
            Model model,
            Authentication auth) {

        common(model, auth);

        try {
            library.returnBook(id, LocalDate.now());

        } catch (RuntimeException ex) {
            model.addAttribute("operationError", ex.getMessage());
        }

        model.addAttribute("loans",
                library.findAllLoans().stream()
                        .filter(Loan::isActive)
                        .toList());

        model.addAttribute("today", LocalDate.now());

        return "loans/board :: loanBoard";
    }

    @GetMapping("/me/loans")
    public String myLoans(Model model, Authentication auth) {
        common(model, auth);

        User user = users.findByUsername(auth.getName())
                .orElseThrow();

        List<Loan> loans = library.findAllLoans().stream()
                .filter(l -> l.getReader().getCardNumber()
                        .equals(user.getReader().getCardNumber()))
                .toList();

        model.addAttribute("loans", loans);
        model.addAttribute("today", LocalDate.now());

        return "me/loans";
    }
}
