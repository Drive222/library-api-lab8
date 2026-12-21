package kg.course.library.web;

import kg.course.library.domain.Isbn;
import kg.course.library.entity.Author;
import kg.course.library.entity.Book;
import kg.course.library.entity.Loan;
import kg.course.library.entity.Reader;
import kg.course.library.domain.ReaderCategory;
import kg.course.library.service.LibraryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.util.ReflectionTestUtils;
import java.time.LocalDate;
import java.util.List;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(LoanController.class)
@Import(TestClockConfig.class)
class LoanControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean LibraryService service;

    private Loan sampleLoan() {
        Book book = new Book(new Isbn("9785446109149"), "Java", List.of(new Author("Блох")), 2019, 2);
        Reader reader = new Reader("R-00001", "Студент", ReaderCategory.STUDENT);
        Loan loan = new Loan(book, reader, LocalDate.of(2026,3,10), LocalDate.of(2026,3,24));
        // В @WebMvcTest нет сохранения в базу, поэтому задаём ID тестового объекта вручную.
        ReflectionTestUtils.setField(loan, "id", 1L);
        return loan;
    }
    @Test void loansArePagedAndFiltered() throws Exception {
        when(service.pageLoans(eq("R-00001"), eq("ACTIVE"), any(), any(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(sampleLoan())));
        mvc.perform(get("/api/loans").param("cardNumber","R-00001").param("status","ACTIVE")
                .param("from","2026-03-01").param("to","2026-03-20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].isbn").value("9785446109149"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }
    @Test void invalidPageSizeReturns400() throws Exception {
        mvc.perform(get("/api/loans").param("size","101"))
                .andExpect(status().isBadRequest());
    }
    @Test void issueReturns201AndLocation() throws Exception {
        when(service.issueBook(anyString(), any(Isbn.class), any(LocalDate.class))).thenReturn(sampleLoan());
        mvc.perform(post("/api/loans").contentType(MediaType.APPLICATION_JSON)
                .content("{\"cardNumber\":\"R-00001\",\"isbn\":\"9785446109149\"}"))
                .andExpect(status().isCreated()).andExpect(header().exists("Location"));
    }
    @Test void invalidIssueHasErrors() throws Exception {
        mvc.perform(post("/api/loans").contentType(MediaType.APPLICATION_JSON)
                .content("{\"cardNumber\":\"\",\"isbn\":\"\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors").isArray());
    }
}
