package kz.iitu.springlab.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Configuration
public class FormatConfig {

    /** DateTimeFormatter belongs to the JDK, so it cannot be annotated — it is declared with a @Bean method. */
    @Bean
    public DateTimeFormatter reportDateFormatter(
            @Value("${app.date-pattern:dd.MM.yyyy HH:mm:ss}") String pattern) {
        return DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH);
    }
}
