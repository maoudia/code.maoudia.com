package com.maoudia.tutorial;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.client.RestTestClient;

class ErrorResourceTest {

    @SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
    @AutoConfigureRestTestClient
    abstract static class Server {

        @Autowired
        RestTestClient client;

        RestTestClient.BodyContentSpec get(String uri) {
            return client.get().uri(uri)
                    .accept(MediaType.APPLICATION_JSON)
                    .exchange()
                    .expectStatus().is5xxServerError()
                    .expectBody();
        }
    }

    @Nested
    class Default extends Server {
        @Test
        void hidesTheDetails() {
            get("/throw?message=true&trace=true")
                    .jsonPath("$.status").isEqualTo(500)
                    .jsonPath("$.path").isEqualTo("/throw")
                    .jsonPath("$.message").doesNotExist()
                    .jsonPath("$.exception").doesNotExist()
                    .jsonPath("$.trace").doesNotExist();
        }
    }

    @Nested
    @ActiveProfiles("dev")
    class Development extends Server {
        @Test
        void showsEverything() {
            get("/throw")
                    .jsonPath("$.message").isEqualTo("This endpoint always throws an error.")
                    .jsonPath("$.exception").isEqualTo("java.lang.RuntimeException")
                    .jsonPath("$.trace").exists();
        }
    }

    @Nested
    @ActiveProfiles("staging")
    class Staging extends Server {
        @Test
        void hidesTheDetailsUntilAsked() {
            get("/throw")
                    .jsonPath("$.exception").isEqualTo("java.lang.RuntimeException")
                    .jsonPath("$.message").doesNotExist()
                    .jsonPath("$.trace").doesNotExist();
        }

        @Test
        void showsTheDetailsOnParameter() {
            get("/throw?message=true&trace=true")
                    .jsonPath("$.message").isEqualTo("This endpoint always throws an error.")
                    .jsonPath("$.trace").exists();
        }
    }

    @Nested
    @ActiveProfiles("prod")
    class Production extends Server {
        @Test
        void hidesThePathToo() {
            get("/throw?message=true&trace=true")
                    .jsonPath("$.status").isEqualTo(500)
                    .jsonPath("$.path").doesNotExist()
                    .jsonPath("$.message").doesNotExist()
                    .jsonPath("$.exception").doesNotExist()
                    .jsonPath("$.trace").doesNotExist();
        }
    }
}
