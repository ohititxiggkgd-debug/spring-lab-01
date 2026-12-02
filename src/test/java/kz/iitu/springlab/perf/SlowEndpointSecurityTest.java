package kz.iitu.springlab.perf;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Lab 13: /api/slow is public only in the perf profile; in the default configuration it stays closed. */
class SlowEndpointSecurityTest {

    @Nested
    @SpringBootTest
    @AutoConfigureMockMvc
    class DefaultConfiguration {
        @Autowired MockMvc mvc;

        @Test
        void slowEndpointIsNotPublic() throws Exception {
            mvc.perform(get("/api/slow")).andExpect(status().is4xxClientError());
        }
    }

    @Nested
    @SpringBootTest(properties = {"app.security.permit-slow=true", "app.slow.delay=10ms"})
    @AutoConfigureMockMvc
    class PerfConfiguration {
        @Autowired MockMvc mvc;

        @Test
        void slowEndpointAnswersAnonymously() throws Exception {
            mvc.perform(get("/api/slow"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.ok").value(true));
        }
    }
}
