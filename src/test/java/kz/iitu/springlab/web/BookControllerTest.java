package kz.iitu.springlab.web;

import kz.iitu.springlab.catalog.BookDto;
import kz.iitu.springlab.catalog.BookNotFoundException;
import kz.iitu.springlab.catalog.BookService;
import kz.iitu.springlab.catalog.CatalogueService;
import kz.iitu.springlab.catalog.Genre;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Lab 12, task 2: the web slice. Only BookRestController and the @RestControllerAdvice are created;
 * the services are Mockito mocks. Security: the slice has Spring Security's default chain, so the
 * requests run as a mock user (@WithMockUser) and POST carries a CSRF token — security is NOT switched off.
 */
@WebMvcTest(BookRestController.class)
@WithMockUser(roles = "ADMIN")
class BookControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean BookService service;
    @MockitoBean CatalogueService catalogue;

    @Test
    void existingBookIs200WithItsTitle() throws Exception {
        given(service.byId(1L)).willReturn(new BookDto(1L, "Dune", "Frank Herbert", Genre.FANTASY, 1965, true));

        mockMvc.perform(get("/api/books/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Dune"))
                .andExpect(jsonPath("$.genre").value("FANTASY"));
    }

    @Test
    void missingBookBecomes404WithAProblemDetail() throws Exception {
        given(service.byId(7L)).willThrow(new BookNotFoundException(7L));

        mockMvc.perform(get("/api/books/7"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Book 7 was not found"))
                .andExpect(jsonPath("$.title").value("Book not found"))
                .andExpect(jsonPath("$.bookId").value(7));
    }

    @Test
    void invalidBodyIs400AndNeverReachesTheService() throws Exception {
        mockMvc.perform(post("/api/books").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"author\":\"\",\"year\":99}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        verifyNoInteractions(service);
    }

    @Test
    void emptySearchIs200WithAnEmptyArray() throws Exception {
        given(catalogue.search(any(), any(), org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyInt()))
                .willReturn(java.util.List.of());

        mockMvc.perform(get("/api/books/search").param("q", "zzz"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }
}
