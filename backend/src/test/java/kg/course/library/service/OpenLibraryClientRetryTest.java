package kg.course.library.service;

import kg.course.library.domain.Isbn;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.resilience.annotation.EnableResilientMethods;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

@SpringJUnitConfig(OpenLibraryClientRetryTest.TestConfig.class)
class OpenLibraryClientRetryTest {
    @Configuration
    @EnableResilientMethods
    @EnableCaching
    static class TestConfig {
        @Bean RestClient.Builder restClientBuilder() {
            return RestClient.builder().baseUrl("https://openlibrary.test");
        }
        @Bean MockRestServiceServer mockServer(RestClient.Builder builder) {
            return MockRestServiceServer.bindTo(builder).build();
        }
        @Bean RestClient openLibraryRestClient(RestClient.Builder builder, MockRestServiceServer server) {
            return builder.build();
        }
        @Bean OpenLibraryClient openLibraryClient(RestClient openLibraryRestClient) {
            return new OpenLibraryClient(openLibraryRestClient);
        }
        @Bean CacheManager cacheManager() { return new ConcurrentMapCacheManager("openLibraryBooks"); }
    }

    @Autowired OpenLibraryClient client;
    @Autowired MockRestServiceServer server;
    @Autowired CacheManager cacheManager;

    @BeforeEach void reset() {
        server.reset();
        cacheManager.getCache("openLibraryBooks").clear();
    }

    @Test void successfulResponseExtractsOnlyBookDetails() {
        server.expect(requestTo("https://openlibrary.test/isbn/9785446109149.json"))
                .andRespond(withSuccess("""
                        {"publishers":["Publisher"],"number_of_pages":321,"publish_date":"2020",
                         "covers":[123],"title":"ignored","subjects":["ignored"]}
                        """, MediaType.APPLICATION_JSON));
        var result = client.findByIsbn(new Isbn("9785446109149")).orElseThrow();
        assertEquals("Publisher", result.publisher());
        assertEquals(321, result.pages());
        assertEquals("2020", result.publishDate());
        assertEquals("https://covers.openlibrary.org/b/id/123-L.jpg", result.coverUrl());
        server.verify();
    }

    @Test void successfulResultIsCached() {
        server.expect(requestTo("https://openlibrary.test/isbn/9785446109149.json"))
                .andRespond(withSuccess("{\"publishers\":[\"Publisher\"]}", MediaType.APPLICATION_JSON));
        var isbn = new Isbn("9785446109149");
        assertEquals("Publisher", client.findByIsbn(isbn).orElseThrow().publisher());
        assertEquals("Publisher", client.findByIsbn(isbn).orElseThrow().publisher());
        server.verify();
    }

    @Test void external404IsNotRetried() {
        server.expect(requestTo("https://openlibrary.test/isbn/9785446109149.json"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));
        assertTrue(client.findByIsbn(new Isbn("9785446109149")).isEmpty());
        server.verify();
    }

    @Test void stopsAfterThreeTotal503Attempts() {
        String url = "https://openlibrary.test/isbn/9785446109149.json";
        server.expect(requestTo(url)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        server.expect(requestTo(url)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        server.expect(requestTo(url)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        assertThrows(org.springframework.web.client.RestClientResponseException.class,
                () -> client.findByIsbn(new Isbn("9785446109149")));
        server.verify();
    }

    @Test void retriesAfterTwo503ResponsesAndThenSucceeds() {
        String url = "https://openlibrary.test/isbn/9785446109149.json";
        server.expect(requestTo(url)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        server.expect(requestTo(url)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        server.expect(requestTo(url)).andRespond(withSuccess("{\"publishers\":[\"P\"]}", MediaType.APPLICATION_JSON));
        assertEquals("P", client.findByIsbn(new Isbn("9785446109149")).orElseThrow().publisher());
        server.verify();
    }
}
