package kg.course.library.web;

import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"spring.datasource.password=unused-in-testcontainers",
        "security.admin.username=test-admin-e2e", "security.admin.password=TestAdmin1234",
        "security.jwt.secret=TEST_ONLY_NOT_FOR_PRODUCTION_abcdefghijklmnopqrstuvwxyz123456"})
@WithMockUser(roles = "ADMIN")
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class LibraryEndToEndTest {
    @Container @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine")
            .withDatabaseName("library_e2e").withUsername("test").withPassword("test");
    @Autowired MockMvc mvc;

    @Test void twoUpdatesWithOldVersionProduce409() throws Exception {
        String isbn = "9785446109149";
        String bookJson = mvc.perform(get("/api/books/" + isbn))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long version = ((Number) com.jayway.jsonpath.JsonPath.read(bookJson, "$.version")).longValue();
        String update = "{\"title\":\"Java Updated\",\"year\":2019,\"copies\":2,\"version\":"
                + version + "}";
        mvc.perform(put("/api/books/" + isbn).contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value((int) (version + 1)));
        mvc.perform(put("/api/books/" + isbn).contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
    }

    @Test void fullLibraryScenario() throws Exception {
        mvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content("""
                {"isbn":"9780000000002","title":"Книга для сквозного теста",
                 "authors":["Автор E2E"],"year":2022,"copies":3}
                """))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/readers").contentType(MediaType.APPLICATION_JSON).content("""
                {"cardNumber":"R-09999","fullName":"Тестовый гость","category":"GUEST"}
                """))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/loans").contentType(MediaType.APPLICATION_JSON).content("""
                {"cardNumber":"R-09999","isbn":"9780000000002"}
                """))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/loans").contentType(MediaType.APPLICATION_JSON).content("""
                {"cardNumber":"R-09999","isbn":"9780000000002"}
                """))
                .andExpect(status().isConflict());
        String result = mvc.perform(get("/api/loans").param("cardNumber", "R-09999"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) com.jayway.jsonpath.JsonPath.read(result, "$.content[0].id")).longValue();
        mvc.perform(post("/api/loans/" + id + "/return"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.returnedOn").exists());
        mvc.perform(get("/api/reports/top")).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.title == 'Книга для сквозного теста')]").isNotEmpty());
    }
}
