package kz.iitu.springlab.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Since labs 6-9 the books live in PostgreSQL, so this is a full-context test against the database. */
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")   // lab 10: the API is closed; these tests act as an administrator
class BookControllersTest {

    @Autowired
    MockMvc mvc;

    @Test
    void listFiltersByAuthorAndLimits() throws Exception {
        mvc.perform(get("/api/books").param("author", "Bloch").param("limit", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].author").value("Joshua Bloch"));
    }

    @Test
    void existingIs200AndMissingIs404() throws Exception {
        mvc.perform(get("/api/books/1")).andExpect(status().isOk());
        mvc.perform(get("/api/books/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Book 999999 was not found"));
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        mvc.perform(post("/api/books").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Pro Spring 6\",\"author\":\"Cosmina\",\"year\":2023}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/books/")))
                .andExpect(jsonPath("$.id").isNumber());
    }

    @Test
    void secondDeleteIs404() throws Exception {
        String location = mvc.perform(post("/api/books").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Temp\",\"author\":\"Nobody\",\"year\":2000}"))
                .andReturn().getResponse().getHeader("Location");
        mvc.perform(delete(location).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(delete(location).with(csrf())).andExpect(status().isNotFound());
    }

    @Test
    void putReplacesOr404() throws Exception {
        mvc.perform(put("/api/books/999999").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"X\",\"author\":\"Y\",\"year\":2001}"))
                .andExpect(status().isNotFound());
    }

    // Individual assignment, variant 7
    @Test
    void bulkCreatesEveryRecordAndReturns201() throws Exception {
        mvc.perform(post("/api/books/bulk").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                [{"title":"Refactoring","author":"Martin Fowler","year":2018},
                                 {"title":"Domain-Driven Design","author":"Eric Evans","year":2003}]
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").isNumber())
                .andExpect(jsonPath("$[1].title").value("Domain-Driven Design"));
    }

    // Task 4.3 — the five error responses
    @Test
    void errorStatuses() throws Exception {
        mvc.perform(get("/api/books/abc")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/nothing")).andExpect(status().isNotFound());
        mvc.perform(delete("/api/books").with(csrf())).andExpect(status().isMethodNotAllowed());
        mvc.perform(post("/api/books").with(csrf()).contentType(MediaType.TEXT_PLAIN).content("hello"))
                .andExpect(status().isUnsupportedMediaType());
        mvc.perform(get("/api/books").accept(MediaType.APPLICATION_XML))
                .andExpect(status().isNotAcceptable());
    }

    @Test
    void pageRendersTheModel() throws Exception {
        mvc.perform(get("/books").param("author", "Bloch"))
                .andExpect(status().isOk())
                .andExpect(view().name("books/list"))
                .andExpect(model().attributeExists("books"));
    }

    @Test
    void postRedirectGetWithFlash() throws Exception {
        mvc.perform(post("/books").with(csrf()).param("title", "Java Precisely")
                        .param("author", "Sestoft").param("year", "2016"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/books"))
                .andExpect(flash().attribute("message", "Book «Java Precisely» has been added"));
    }
}
