package kg.course.library.web;

import kg.course.library.domain.ReaderCategory;
import kg.course.library.domain.NotFoundException;
import kg.course.library.entity.Reader;
import kg.course.library.service.LibraryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import java.util.Optional;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(ReaderController.class)
@Import(TestClockConfig.class)
class ReaderControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean LibraryService service;
    private final Reader reader = new Reader("R-00001", "Тест", ReaderCategory.STUDENT);

    @Test void listsReaders() throws Exception {
        when(service.findAllReaders()).thenReturn(List.of(reader));
        mvc.perform(get("/api/readers")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].cardNumber").value("R-00001"));
    }
    @Test void unknownReaderIs404() throws Exception {
        when(service.getReader("R-00001")).thenThrow(new NotFoundException("Нет читателя"));
        mvc.perform(get("/api/readers/R-00001")).andExpect(status().isNotFound());
    }
    @Test void registerReaderCreatesLocation() throws Exception {
        when(service.findReader("R-00001")).thenReturn(Optional.empty());
        when(service.registerReader(any(Reader.class))).thenReturn(reader);
        mvc.perform(post("/api/readers").contentType(MediaType.APPLICATION_JSON)
                .content("{\"cardNumber\":\"R-00001\",\"fullName\":\"Тест\",\"category\":\"STUDENT\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location","/api/readers/R-00001"));
    }
}
