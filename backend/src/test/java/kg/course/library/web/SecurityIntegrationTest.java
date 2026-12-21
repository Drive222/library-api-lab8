package kg.course.library.web;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.jayway.jsonpath.JsonPath;
import kg.course.library.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.password=unused-in-testcontainers",
        "security.admin.username=admin-security-test", "security.admin.password=SecretTest1234",
        "security.jwt.secret=TEST_ONLY_NOT_FOR_PRODUCTION_abcdefghijklmnopqrstuvwxyz123456"
})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class SecurityIntegrationTest {
    @Container @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine")
            .withDatabaseName("library_security").withUsername("test").withPassword("test");
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired JdbcClient jdbc;
    @Autowired JwtEncoder jwtEncoder;

    private org.springframework.test.web.servlet.request.RequestPostProcessor mockRole(String role) {
        return jwt().jwt(j -> j.subject("test-user")
                        .claim("roles", List.of(role))
                        .claim("cardNumber", "R-00001"))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @ParameterizedTest(name="{0} {1} -> {2}")
    @CsvSource({
            "ANON, /api/books, 200", "READER, /api/books, 200", "LIBRARIAN, /api/books, 200",
            "ANON, /api/readers, 401", "READER, /api/readers, 403", "LIBRARIAN, /api/readers, 200", "ADMIN, /api/readers, 200",
            "ANON, /api/reports/authors, 401", "READER, /api/reports/authors, 403", "LIBRARIAN, /api/reports/authors, 200",
            "READER, /api/admin/librarians, 403", "LIBRARIAN, /api/admin/librarians, 403",
            "ANON, /api/me, 401", "ADMIN, /api/me, 403", "READER, /api/me, 200",
            "ANON, /api/loans, 401", "READER, /api/loans, 403", "ADMIN, /api/loans, 200",
            "READER, /api/me/loans, 200", "ADMIN, /api/me/loans, 403"
    })
    void roleMatrixGet(String role, String path, int status) throws Exception {
        if (role.equals("ANON")) mvc.perform(get(path)).andExpect(status().is(status));
        else mvc.perform(get(path).with(mockRole(role))).andExpect(status().is(status));
    }

    @ParameterizedTest
    @CsvSource({"ANON,401", "READER,403", "LIBRARIAN,400", "ADMIN,400"})
    void bookWritesRequireLibrarianOrAdmin(String role, int expectedStatus) throws Exception {
        var req = post("/api/books").contentType(MediaType.APPLICATION_JSON).content("{}");
        if (!role.equals("ANON")) req.with(mockRole(role));
        mvc.perform(req).andExpect(status().is(expectedStatus));
    }

    @ParameterizedTest(name="{0} {1} {2} -> {3}")
    @CsvSource({
            "ANON, PUT, /api/books/9789999999999, 401",
            "READER, PUT, /api/books/9789999999999, 403",
            "LIBRARIAN, PUT, /api/books/9789999999999, 400",
            "ADMIN, PUT, /api/books/9789999999999, 400",
            "ANON, DELETE, /api/books/9789999999999, 401",
            "READER, DELETE, /api/books/9789999999999, 403",
            "LIBRARIAN, DELETE, /api/books/9789999999999, 404",
            "ADMIN, DELETE, /api/books/9789999999999, 404",
            "ANON, POST, /api/admin/librarians, 401",
            "READER, POST, /api/admin/librarians, 403",
            "LIBRARIAN, POST, /api/admin/librarians, 403",
            "ADMIN, POST, /api/admin/librarians, 400"
    })
    void roleMatrixWrites(String role, String method, String path, int expectedStatus) throws Exception {
        org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder req =
                method.equals("DELETE") ? delete(path) : method.equals("PUT") ? put(path) : post(path);
        req.contentType(MediaType.APPLICATION_JSON).content("{}");
        if (!role.equals("ANON")) req.with(mockRole(role));
        mvc.perform(req).andExpect(status().is(expectedStatus));
    }

    @Test void anonymousCanReachRegistrationAndLoginButGets400ForBadBodies() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test void registerLoginAndPasswordsAreHashed() throws Exception {
        String username = "student-lab6-register";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"username":"student-lab6-register", "password":"GoodPass123", "fullName":"Тест читатель", "category":"STUDENT"}
                """))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("READER"));
        var user = users.findByUsername(username).orElseThrow();
        assertNotEquals("GoodPass123", user.getPasswordHash());
        assertTrue(user.getPasswordHash().startsWith("$2"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"student-lab6-register\",\"password\":\"GoodPass123\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").doesNotExist())
                .andExpect(jsonPath("$.expiresIn").value(900));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"username":"student-lab6-register", "password":"GoodPass123", "fullName":"Тест читатель", "category":"STUDENT"}
                """)).andExpect(status().isConflict());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"username":"invalid-pass", "password":"12345678", "fullName":"Тест", "category":"STUDENT"}
                """)).andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"student-lab6-register\",\"password\":\"wrongPass111\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Неверное имя пользователя или пароль"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"unknown-user\",\"password\":\"wrongPass111\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Неверное имя пользователя или пароль"));
    }

    private String adminToken() throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"username":"admin-security-test", "password":"SecretTest1234"}
                """)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }
    @Test void realAdminTokenAndNewLibrarian() throws Exception {
        String admin = adminToken();
        mvc.perform(get("/api/readers").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk());
        mvc.perform(post("/api/admin/librarians").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content("""
                {"username":"new-librarian-security", "password":"Librarian123"}
                """)).andExpect(status().isCreated());
        String librarianToken = JsonPath.read(mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"new-librarian-security\",\"password\":\"Librarian123\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.accessToken");
        mvc.perform(get("/api/readers").header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isOk());
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isForbidden());
    }

    @Test void expiredAndInvalidSignatureReturn401ProblemDetail() throws Exception {
        Instant now = Instant.now();
        var expired = JwtClaimsSet.builder().subject("admin-security-test")
                .issuedAt(now.minusSeconds(1200)).expiresAt(now.minusSeconds(60))
                .claim("roles", List.of("ADMIN")).build();
        String signedExpired = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), expired)).getTokenValue();
        mvc.perform(get("/api/readers").header("Authorization", "Bearer " + signedExpired))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
        byte[] wrongSecret = "WRONG_TEST_SIGNING_KEY_ABCDEFGHIJKLMNOPQRSTUVWXYZ12345".getBytes(StandardCharsets.UTF_8);
        JwtEncoder foreignEncoder = new NimbusJwtEncoder(new ImmutableSecret<>(new SecretKeySpec(wrongSecret, "HmacSHA256")));
        var claims = JwtClaimsSet.builder().subject("admin-security-test")
                .issuedAt(now).expiresAt(now.plusSeconds(900)).claim("roles", List.of("ADMIN")).build();
        String forged = foreignEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        mvc.perform(get("/api/readers").header("Authorization", "Bearer " + forged))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
    }

    @Test void readerCanOnlyAccessOwnLoan() throws Exception {
        String registered = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"username":"reader-security-own", "password":"ReaderPass123", "fullName":"Читатель №1", "category":"STUDENT"}
                """)).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String ownCard = JsonPath.read(registered, "$.cardNumber");
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"username":"reader-security-other", "password":"ReaderPass123", "fullName":"Читатель №2", "category":"STUDENT"}
                """)).andExpect(status().isCreated());
        String admin = adminToken();
        String created = mvc.perform(post("/api/loans").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"cardNumber\":\"" + ownCard + "\",\"isbn\":\"9785446109149\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int id = ((Number)JsonPath.read(created,"$.id")).intValue();
        String ownerToken = loginToken("reader-security-own", "ReaderPass123");
        String otherToken = loginToken("reader-security-other", "ReaderPass123");
        mvc.perform(get("/api/loans/" + id).header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk());
        mvc.perform(get("/api/loans/" + id).header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/me/loans").header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(id));
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.cardNumber").value(ownCard));
        mvc.perform(get("/api/loans/" + id).header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk());
    }
    private String loginToken(String username, String password) throws Exception {
        return JsonPath.read(mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.accessToken");
    }
    @Test
    void concurrentIssueForLastCopyCreatesAtMostOneLoan() throws Exception {
        String isbn = "9785170906302"; // seeded book with exactly one copy
        jdbc.sql("DELETE FROM loans WHERE book_isbn = :isbn")
                .param("isbn", isbn).update();
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> first = pool.submit(() -> concurrentIssue(ready, start, isbn));
            Future<Integer> second = pool.submit(() -> concurrentIssue(ready, start, isbn));
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            int status1 = first.get(15, TimeUnit.SECONDS);
            int status2 = second.get(15, TimeUnit.SECONDS);
            assertEquals(1, (status1 == 201 ? 1 : 0) + (status2 == 201 ? 1 : 0));
            long activeLoans = jdbc.sql("SELECT count(*) FROM loans WHERE book_isbn = :isbn AND returned_on IS NULL")
                    .param("isbn", isbn).query(Long.class).single();
            assertEquals(1L, activeLoans);
        } finally {
            pool.shutdownNow();
        }
    }

    private int concurrentIssue(CountDownLatch ready, CountDownLatch start, String isbn) throws Exception {
        ready.countDown();
        start.await();
        return mvc.perform(post("/api/loans").with(mockRole("LIBRARIAN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cardNumber\":\"R-00002\",\"isbn\":\"" + isbn + "\"}"))
                .andReturn().getResponse().getStatus();
    }


}
