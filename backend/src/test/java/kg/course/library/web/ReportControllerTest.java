package kg.course.library.web;

import kg.course.library.domain.BookStat;
import kg.course.library.domain.ReaderCategory;
import kg.course.library.repository.ReportRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import java.util.Map;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(ReportController.class)
class ReportControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean ReportRepository reports;
    @MockitoBean kg.course.library.service.ViewCounter viewCounter;

    @Test void returnsTopBooks() throws Exception {
        when(reports.topBooks(1)).thenReturn(List.of(new BookStat("9785446109149", 2L)));
        mvc.perform(get("/api/reports/top").param("n", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].loans").value(2));
    }
    @Test void rejectsInvalidReportLimit() throws Exception {
        mvc.perform(get("/api/reports/top").param("n", "0"))
                .andExpect(status().isBadRequest());
    }
    @Test void categoriesAndAuthors() throws Exception {
        when(reports.loansByCategory()).thenReturn(Map.of(ReaderCategory.STUDENT, 1L));
        when(reports.allAuthors()).thenReturn(List.of("Блох"));
        mvc.perform(get("/api/reports/by-category"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.STUDENT").value(1));
        mvc.perform(get("/api/reports/authors"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0]").value("Блох"));
    }
}
