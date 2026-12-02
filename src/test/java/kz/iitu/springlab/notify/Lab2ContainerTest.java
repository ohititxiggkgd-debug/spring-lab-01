package kz.iitu.springlab.notify;

import kz.iitu.springlab.scope.TicketOffice;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class Lab2ContainerTest {

    @Autowired NotificationService notifications;
    @Autowired @Qualifier("html") Notifier html;
    @Autowired TicketOffice office;

    @Test
    void primaryIsEmailAndListIsOrderedByOrderAnnotation() {
        assertThat(notifications.viaPrimary("x")).isEqualTo("email: x");
        assertThat(notifications.viaConsole("x")).isEqualTo("console: x");
        assertThat(notifications.viaAll("x"))
                .containsExactly("console: x", "email: x", "<p>x</p>", "noop");
        assertThat(notifications.names()).containsExactlyInAnyOrder("console", "email", "html", "noop");
    }

    // Individual assignment, variant 8: three input strings
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Hello IITU            | <p>Hello IITU</p>",
            "<script>alert(1)</script> | <p>&lt;script&gt;alert(1)&lt;/script&gt;</p>",
            "a < b && b > c        | <p>a &lt; b &amp;&amp; b &gt; c</p>"
    })
    void htmlNotifierEscapesAndWraps(String input, String expected) {
        assertThat(html.send(input)).isEqualTo(expected);
    }

    @Test
    @SuppressWarnings("unchecked")
    void prototypeViaProviderIsNewEveryTime() {
        var first = office.demo();
        var second = office.demo();
        var direct1 = (List<String>) first.get("injectedDirectly");
        var direct2 = (List<String>) second.get("injectedDirectly");
        var fresh = (List<String>) first.get("viaProvider");
        assertThat(direct1).isEqualTo(direct2);           // the same instance all the time
        assertThat(direct1.get(0)).isEqualTo(direct1.get(1));
        assertThat(fresh.get(0)).isNotEqualTo(fresh.get(1)); // a new prototype each call
        assertThat(first.get("office")).isEqualTo(second.get("office"));
    }
}
