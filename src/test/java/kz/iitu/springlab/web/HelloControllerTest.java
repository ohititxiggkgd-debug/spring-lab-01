package kz.iitu.springlab.web;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HelloController.class)
@WithMockUser   // lab 10: Spring Security is on the classpath, so the slice is secured too
class HelloControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void helloUsesTheNameParameter() throws Exception {
        mockMvc.perform(get("/api/hello").param("name", "IITU"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Hello, IITU!"));
    }

    @Test
    void helloFallsBackToWorld() throws Exception {
        mockMvc.perform(get("/api/hello"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Hello, world!"));
    }

    @Test
    void infoReturnsJavaVersionAndCores() throws Exception {
        mockMvc.perform(get("/api/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.javaVersion").exists())
                .andExpect(jsonPath("$.cpuCores").isNumber());
    }

    // Individual assignment, variant 8 — three data sets
    @ParameterizedTest
    @CsvSource({
            "hello world,       HELLO WORLD,       hello world,       Hello World",
            "sPrInG bOoT,       SPRING BOOT,       spring boot,       Spring Boot",
            "iitu,              IITU,              iitu,              Iitu"
    })
    void caseEndpointConvertsText(String text, String upper, String lower, String title) throws Exception {
        mockMvc.perform(get("/api/case").param("text", text))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.upper").value(upper))
                .andExpect(jsonPath("$.lower").value(lower))
                .andExpect(jsonPath("$.title").value(title));
    }

    @Test
    void caseWithoutTextIsBadRequest() throws Exception {
        mockMvc.perform(get("/api/case"))
                .andExpect(status().isBadRequest());
    }
}
