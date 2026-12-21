package kg.course.library.web;

import kg.course.library.domain.Isbn;
import kg.course.library.domain.NotFoundException;
import kg.course.library.entity.Author;
import kg.course.library.entity.Book;
import kg.course.library.service.LibraryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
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
@WebMvcTest(BookController.class)
class BookControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean LibraryService service;
    @MockitoBean kg.course.library.service.ViewCounter viewCounter;
    @MockitoBean kg.course.library.service.OpenLibraryClient openLibraryClient;

    private Book sample() {
        return new Book(new Isbn("9785446109149"), "Java", List.of(new Author("Блох")), 2019, 2);
    }

    @Test void pagesAndSortsBooks() throws Exception {
        when(service.pageBooks(isNull(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(sample())));
        mvc.perform(get("/api/books").param("page", "0").param("size", "2").param("sort", "title,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Java"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.totalElements").value(1));
    }
    @Test void invalidSortReturnsProblem400() throws Exception {
        mvc.perform(get("/api/books").param("sort", "isbn,asc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
    }
    @Test void sizeTooLargeReturns400() throws Exception {
        mvc.perform(get("/api/books").param("size", "101"))
                .andExpect(status().isBadRequest());
    }
    @Test void invalidRequestHasErrors() throws Exception {
        mvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content("""
                {"isbn":"9785446109149","title":"","authors":[],"year":2000,"copies":0}
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isArray());
    }
    @Test void unknownBookReturns404() throws Exception {
        when(service.getBook(any(Isbn.class))).thenThrow(new NotFoundException("Книга не найдена"));
        mvc.perform(get("/api/books/9785446109149"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
    }
    @Test void bookGetIncrementsViewCounter() throws Exception {
        when(service.getBook(any(Isbn.class))).thenReturn(sample());
        when(service.availableCopies(any(Isbn.class))).thenReturn(1);
        mvc.perform(get("/api/books/9785446109149"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Java"));
        verify(viewCounter).increment("9785446109149");
    }

    @Test void bookDetailsFetchesOpenLibraryOnlyAfterLocalBookExists() throws Exception {
        when(service.getBook(any(Isbn.class))).thenReturn(sample());
        when(openLibraryClient.findByIsbn(any(Isbn.class)))
                .thenReturn(Optional.of(new kg.course.library.service.BookDetails("Publisher", 100, "2020", null)));
        mvc.perform(get("/api/books/9785446109149/details"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.publisher").value("Publisher"));
    }

    @Test void createBookReturnsLocation() throws Exception {
        when(service.findBook(any(Isbn.class))).thenReturn(Optional.empty());
        when(service.addBook(any(Isbn.class), anyString(), anyList(), anyInt(), anyInt())).thenReturn(sample());
        mvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content("""
                {"isbn":"9785446109149","title":"Java","authors":["Блох"],"year":2019,"copies":2}
                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/books/9785446109149"))
                .andExpect(jsonPath("$.version").value(0));
    }
    @Test void updateBookCallsService() throws Exception {
        when(service.updateBook(any(Isbn.class), anyString(), anyInt(), anyInt(), anyLong()))
                .thenReturn(sample());
        mvc.perform(put("/api/books/9785446109149").contentType(MediaType.APPLICATION_JSON).content("""
                {"title":"Updated","year":2024,"copies":2,"version":0}
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(0));
    }
}
