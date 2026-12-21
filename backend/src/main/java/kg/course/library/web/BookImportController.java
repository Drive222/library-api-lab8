package kg.course.library.web;

import kg.course.library.service.BookCsvImporter;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

@RestController
@RequestMapping("/api/books/import")
public class BookImportController {
    private final BookCsvImporter importer;
    public BookImportController(BookCsvImporter importer) { this.importer = importer; }

    public record ImportResponse(int added, List<String> errors) {}

    @PostMapping(consumes = "multipart/form-data")
    public ImportResponse importCsv(@RequestPart("file") MultipartFile file) throws Exception {
        var result = importer.importCsv(file.getBytes());
        return new ImportResponse(result.added(), result.errors());
    }
}
