package kz.iitu.springlab.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class HelloController {

    @Value("${app.owner:unknown}, ${app.group:}")
    private String owner;

    @GetMapping("/hello")
    public Greeting hello(@RequestParam(defaultValue = "world") String name) {
        return new Greeting("Hello, " + name + "!", owner, LocalDateTime.now());
    }

    @GetMapping("/info")
    public Info info() {
        return new Info(owner,
                System.getProperty("java.version"),
                Runtime.getRuntime().availableProcessors());
    }

    /**
     * Individual assignment, variant 8: GET /api/case?text=
     * Returns the string in upper case, lower case and in Title Case.
     * The parameter is required: a missing {@code text} gives 400 Bad Request.
     */
    @GetMapping("/case")
    public CaseResult changeCase(@RequestParam String text) {
        return new CaseResult(text,
                text.toUpperCase(Locale.ROOT),
                text.toLowerCase(Locale.ROOT),
                toTitleCase(text));
    }

    static String toTitleCase(String text) {
        // split on spaces but keep them, so that "hello   world" keeps its spacing
        return Arrays.stream(text.split("(?<=\\s)|(?=\\s)"))
                .map(HelloController::capitalize)
                .collect(Collectors.joining());
    }

    private static String capitalize(String word) {
        if (word.isBlank()) {
            return word;
        }
        return word.substring(0, 1).toUpperCase(Locale.ROOT)
                + word.substring(1).toLowerCase(Locale.ROOT);
    }

    public record Greeting(String message, String owner, LocalDateTime timestamp) { }

    public record Info(String owner, String javaVersion, int cpuCores) { }

    public record CaseResult(String original, String upper, String lower, String title) { }
}
