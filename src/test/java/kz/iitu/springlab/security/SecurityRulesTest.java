package kz.iitu.springlab.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** The access matrix of task 3.4, the database login of task 2 and the CSRF experiment of task 4. */
@SpringBootTest
@AutoConfigureMockMvc
class SecurityRulesTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder encoder;

    // ---------- task 2: users from the database, BCrypt ----------

    @Test
    void databaseUsersLogInWithTheirPasswords() throws Exception {
        mvc.perform(formLogin().user("admin").password("admin123")).andExpect(authenticated().withUsername("admin"));
        mvc.perform(formLogin().user("user").password("user123")).andExpect(authenticated().withUsername("user"));
        mvc.perform(formLogin().user("user").password("wrong")).andExpect(unauthenticated());
    }

    @Test
    void onlyBcryptHashesAreStored() {
        var hashes = jdbc.queryForList("select password_hash from app_user", String.class);
        assertThat(hashes).isNotEmpty().allSatisfy(h -> {
            assertThat(h).startsWith("$2a$10$").hasSize(60);
            assertThat(h).isNotIn("user123", "admin123");
        });
        // the same password hashed twice gives two different hashes (random salt), both verify
        String first = encoder.encode("user123");
        String second = encoder.encode("user123");
        assertThat(first).isNotEqualTo(second);
        assertThat(encoder.matches("user123", first)).isTrue();
        assertThat(encoder.matches("user123", second)).isTrue();
    }

    // ---------- task 3: the access matrix ----------

    @Test
    void anonymous() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        // a browser (Accept: text/html) is sent to the login page rather than given 403
        mvc.perform(get("/books").accept(MediaType.TEXT_HTML)).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/admin").accept(MediaType.TEXT_HTML)).andExpect(status().is3xxRedirection());
        mvc.perform(get("/nowhere").accept(MediaType.TEXT_HTML)).andExpect(status().is3xxRedirection());
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void user() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/books")).andExpect(status().isOk());
        mvc.perform(post("/books").with(csrf()).param("title", "Nope").param("year", "2020"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/admin")).andExpect(status().isForbidden());   // logged in, lacks the role
        mvc.perform(get("/nowhere")).andExpect(status().isForbidden()); // denyAll()
    }

    @Test
    @WithMockUser(username = "admin", roles = {"USER", "ADMIN"})
    void admin() throws Exception {
        mvc.perform(get("/books")).andExpect(status().isOk());
        mvc.perform(post("/books").with(csrf()).param("title", "Admin book").param("genre", "TECH")
                        .param("year", "2024"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/admin")).andExpect(status().isOk())
                .andExpect(content().string(containsString("admin")));
        mvc.perform(get("/nowhere")).andExpect(status().isForbidden());
    }

    // ---------- task 4: CSRF ----------

    @Test
    @WithMockUser(username = "admin", roles = {"USER", "ADMIN"})
    void postWithoutTheCsrfTokenIsForbidden() throws Exception {
        mvc.perform(post("/books").param("title", "Forged").param("genre", "NOVEL").param("year", "2020"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/books").with(csrf()).param("title", "Genuine").param("genre", "NOVEL").param("year", "2020"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void formsCarryTheHiddenCsrfField() throws Exception {
        mvc.perform(get("/books"))
                .andExpect(content().string(containsString("name=\"_csrf\"")));
    }

    // ---------- individual assignment, variant 7: remember-me ----------

    @Test
    void rememberMeIssuesAPersistentCookieAndStoresTheToken() throws Exception {
        Integer before = jdbc.queryForObject("select count(*) from persistent_logins where username = 'user'", Integer.class);
        mvc.perform(post("/login").with(csrf())
                        .param("username", "user").param("password", "user123").param("remember-me", "on"))
                .andExpect(authenticated())
                .andExpect(cookie().exists("remember-me"))
                .andExpect(cookie().maxAge("remember-me", (int) SecurityConfiguration.REMEMBER_ME_LIFETIME.toSeconds()));
        Integer after = jdbc.queryForObject("select count(*) from persistent_logins where username = 'user'", Integer.class);
        assertThat(after).isEqualTo(before + 1);
    }
}
