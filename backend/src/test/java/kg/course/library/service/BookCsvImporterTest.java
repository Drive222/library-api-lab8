package kg.course.library.service;

import kg.course.library.domain.Isbn;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BookCsvImporterTest {
    @Test void importsRowsAndReportsMalformedLines() {
        LibraryService library = mock(LibraryService.class);
        BookCsvImporter importer = new BookCsvImporter(library);
        String csv = "isbn;title;authors;year;copies\n"
                + "9785446109149;Java;Блох;2019;2\n"
                + "not-an-isbn;Bad;Nobody;2020;1\n";
        var result = importer.importCsv(csv.getBytes(StandardCharsets.UTF_8));
        assertEquals(1, result.added());
        assertEquals(1, result.errors().size());
        verify(library).addBook(new Isbn("9785446109149"), "Java", List.of("Блох"), 2019, 2);
    }
}
