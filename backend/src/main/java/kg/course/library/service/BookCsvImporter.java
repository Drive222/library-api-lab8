package kg.course.library.service;

import kg.course.library.domain.Isbn;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Component
public class BookCsvImporter {
    public record ImportResult(int added, List<String> errors) {}
    private final LibraryService library;
    public BookCsvImporter(LibraryService library) { this.library = library; }

    public ImportResult importCsv(byte[] content) {
        List<String> errors = new ArrayList<>();
        int added = 0;
        String csv = new String(content, StandardCharsets.UTF_8).replace("\r", "");
        List<String> lines = csv.lines().toList();
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank()) continue;
            try {
                String[] fields = line.split(";", -1);
                if (fields.length != 5) throw new IllegalArgumentException("Ожидается 5 полей isbn;title;authors;year;copies");
                Isbn isbn = new Isbn(fields[0].trim());
                List<String> authors = Arrays.stream(fields[2].split(",")).map(String::trim).filter(a -> !a.isBlank()).toList();
                int year = Integer.parseInt(fields[3].trim());
                int copies = Integer.parseInt(fields[4].trim());
                library.addBook(isbn, fields[1].trim(), authors, year, copies);
                added++;
            } catch (Exception ex) {
                errors.add("Строка " + (i + 1) + ": " + (ex.getMessage() == null ? "Ошибка данных" : ex.getMessage()));
            }
        }
        return new ImportResult(added, List.copyOf(errors));
    }
}
