package kz.iitu.springlab;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Lab 12, task 4: the whole application — every bean, the real security chain, Flyway — against an empty
 * PostgreSQL started by Testcontainers. Authentication is real: HTTP Basic with the admin user from
 * migration V5, verified against its BCrypt hash. (Lab 11's JWT is not part of this project.)
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class BookApiIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired MockMvc mvc;

    @Test
    void createsThenReadsBackABook() throws Exception {
        mvc.perform(post("/api/books").with(httpBasic("admin", "admin123")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Integration Dune\",\"author\":\"Frank Herbert\",\"genre\":\"FANTASY\",\"year\":1965}"))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/books").param("author", "Herbert").with(httpBasic("user", "user123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", hasItem("Integration Dune")));
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        mvc.perform(get("/api/books").with(httpBasic("admin", "wrong")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void ordinaryUserCannotCreate() throws Exception {
        mvc.perform(post("/api/books").with(httpBasic("user", "user123")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Nope\",\"author\":\"Nobody\",\"year\":2000}"))
                .andExpect(status().isForbidden());
    }
}
