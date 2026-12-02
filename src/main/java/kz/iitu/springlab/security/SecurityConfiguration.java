package kz.iitu.springlab.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.rememberme.JdbcTokenRepositoryImpl;
import org.springframework.security.web.authentication.rememberme.PersistentTokenRepository;

import javax.sql.DataSource;
import java.time.Duration;

@Configuration
@EnableWebSecurity
public class SecurityConfiguration {

    /** Variant 7: remember-me tokens live for two weeks. */
    static final Duration REMEMBER_ME_LIFETIME = Duration.ofDays(14);

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http,
                                    PersistentTokenRepository tokenRepository,
                                    UserDetailsService userDetailsService,
                                    @Value("${app.security.permit-slow:false}") boolean permitSlow) throws Exception {
        if (permitSlow) {
            // lab 13: the load-test endpoint is opened ONLY by the perf profile; false everywhere else
            http.authorizeHttpRequests(auth -> auth.requestMatchers("/api/slow").permitAll());
        }
        http
            .authorizeHttpRequests(auth -> auth
                // anonymous
                .requestMatchers("/", "/index.html", "/login", "/css/**", "/error").permitAll()
                .requestMatchers("/actuator/health").permitAll()
                // pages: read for USER and ADMIN, create/edit/delete for ADMIN only
                .requestMatchers(HttpMethod.GET, "/books/**").hasAnyRole("USER", "ADMIN")
                .requestMatchers("/books/**").hasRole("ADMIN")
                .requestMatchers("/admin/**").hasRole("ADMIN")
                // the JSON API follows the same three levels
                .requestMatchers(HttpMethod.GET, "/api/books/**").hasAnyRole("USER", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/books/*/reviews").hasAnyRole("USER", "ADMIN")
                .requestMatchers("/api/**", "/actuator/**").hasRole("ADMIN")
                // anything nobody thought about is CLOSED, not open
                .anyRequest().denyAll())
            .formLogin(form -> form.permitAll())
            .httpBasic(Customizer.withDefaults())       // for curl / HTTP clients of /api
            .rememberMe(remember -> remember             // individual assignment, variant 7
                .tokenRepository(tokenRepository)
                .userDetailsService(userDetailsService)
                .tokenValiditySeconds((int) REMEMBER_ME_LIFETIME.toSeconds()))
            .logout(logout -> logout.logoutSuccessUrl("/?logout"));
        // CSRF protection is on by default and stays on.
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Variant 7: remember-me tokens are stored in the persistent_logins table (migration V6). */
    @Bean
    PersistentTokenRepository persistentTokenRepository(DataSource dataSource) {
        JdbcTokenRepositoryImpl repository = new JdbcTokenRepositoryImpl();
        repository.setDataSource(dataSource);
        return repository;
    }
}
