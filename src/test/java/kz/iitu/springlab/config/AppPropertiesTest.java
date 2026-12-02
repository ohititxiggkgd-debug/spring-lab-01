package kz.iitu.springlab.config;

import kz.iitu.springlab.SpringLabApplication;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.context.properties.bind.validation.BindValidationException;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AppPropertiesTest {

    @Nested
    @SpringBootTest
    class NoProfile {
        @Autowired AppProperties props;
        @Autowired EnvironmentBanner banner;

        @Test
        void sharedValuesAreBound() {
            assertThat(props.mail().retryCount()).isEqualTo(3);
            assertThat(props.export().formats()).containsExactly("csv", "xlsx", "pdf");
            assertThat(props.export().maxRows()).isEqualTo(50000);
            assertThat(banner.describe()).isEqualTo("no profile is active");
        }
    }

    @Nested
    @SpringBootTest
    @ActiveProfiles("dev")
    class DevProfile {
        @Autowired AppProperties props;
        @Autowired EnvironmentBanner banner;

        @Test
        void devOverridesSharedValues() {
            assertThat(props.mail().retryCount()).isEqualTo(1);
            assertThat(props.mail().enabled()).isFalse();
            assertThat(props.export().formats()).containsExactly("csv");
            assertThat(props.export().maxRows()).isEqualTo(100);
            assertThat(banner.describe()).startsWith("DEVELOPMENT");
        }
    }

    @Test
    void invalidRetryCountStopsTheStartUp() {
        assertThatThrownBy(() -> start("--app.mail.retry-count=99"))
                .hasRootCauseInstanceOf(BindValidationException.class)
                .hasStackTraceContaining("AppProperties");
    }

    @Test
    void emptyExportFormatsStopTheStartUp() {   // variant 8: @NotEmpty
        assertThatThrownBy(() -> start("--app.export.formats=", "--app.export.max-rows=0"))
                .hasRootCauseInstanceOf(BindValidationException.class);
    }

    private static void start(String... args) {
        new SpringApplicationBuilder(SpringLabApplication.class)
                .web(WebApplicationType.NONE)
                .run(args)
                .close();
    }
}
