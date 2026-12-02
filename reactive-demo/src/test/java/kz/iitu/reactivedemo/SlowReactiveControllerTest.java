package kz.iitu.reactivedemo;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.time.Duration;

import static org.hamcrest.Matchers.startsWith;

class SlowReactiveControllerTest {

    private final WebTestClient client = WebTestClient
            .bindToController(new SlowReactiveController(Duration.ofMillis(50)))
            .build();

    @Test
    void slowAnswersAfterTheDelayOnATimerThread() {
        client.get().uri("/slow").exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.ok").isEqualTo(true)
                .jsonPath("$.thread").value(startsWith("parallel-"));
    }

    @Test
    void fixedRunsOnBoundedElastic() {
        client.get().uri("/fixed").exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.thread")
                .value(startsWith("boundedElastic-"));
    }

    @Test
    void blockingStillAnswers() {
        client.get().uri("/blocking").exchange().expectStatus().isOk();
    }
}
