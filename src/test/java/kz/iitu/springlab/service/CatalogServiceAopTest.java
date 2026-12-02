package kz.iitu.springlab.service;

import kz.iitu.springlab.aspect.RateLimitAspect;
import kz.iitu.springlab.ratelimit.RateLimitExceededException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
class CatalogServiceAopTest {

    @Autowired CatalogService service;
    @Autowired RateLimitAspect rateLimit;

    @BeforeEach
    void resetLimits() {
        rateLimit.reset();
    }

    @Test
    void theServiceIsACglibProxy() {
        assertThat(AopUtils.isCglibProxy(service)).isTrue();
        assertThat(service.getClass().getName()).contains("$$SpringCGLIB$$");
    }

    @Test
    void aspectsRunInTheDeclaredOrder(CapturedOutput output) {
        service.findAll(3);
        String log = output.getOut();
        int audit = log.indexOf("[AUDIT] start CATALOG_LIST");
        int before = log.indexOf("[LOG] -> CatalogService.findAll");
        int time = log.indexOf("[TIME] SLOW: CatalogService.findAll");
        int returned = log.indexOf("[LOG] <- findAll returned");
        int success = log.indexOf("[AUDIT] CATALOG_LIST success");
        assertThat(audit).isNotNegative();
        assertThat(audit).isLessThan(before);
        assertThat(before).isLessThan(time);
        assertThat(time).isLessThan(returned);
        assertThat(returned).isLessThan(success);
    }

    @Test
    void failingCallFiresAfterThrowingAndRethrows(CapturedOutput output) {
        assertThatThrownBy(() -> service.remove(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(output.getOut()).contains("[LOG] x- remove threw IllegalArgumentException")
                .contains("[AUDIT] CATALOG_REMOVE failure");
    }

    @Test
    void selfInvocationBypassesTheProxyAndSelfReferenceFixesIt(CapturedOutput output) {
        int initial = count(output.getOut(), "[AUDIT] start CATALOG_REMOVE");

        service.removeTwice(5);           // two self-invocations: not intercepted
        assertThat(count(output.getOut(), "[AUDIT] start CATALOG_REMOVE")).isEqualTo(initial);

        service.removeTwiceFixed(5);      // two calls through the proxy reference: both audited
        assertThat(count(output.getOut(), "[AUDIT] start CATALOG_REMOVE")).isEqualTo(initial + 2);
    }

    // Individual assignment, variant 7: five calls per minute are allowed, the sixth is refused
    @Test
    void sixthCallWithinAMinuteIsRefused() {
        for (int i = 1; i <= 5; i++) {
            assertThat(service.findById(i)).isEqualTo("Item no. " + i);
        }
        assertThatThrownBy(() -> service.findById(6))
                .isInstanceOf(RateLimitExceededException.class)
                .hasMessageContaining("at most 5 calls per minute");
    }

    private static int count(String text, String fragment) {
        int n = 0;
        for (int i = text.indexOf(fragment); i >= 0; i = text.indexOf(fragment, i + 1)) {
            n++;
        }
        return n;
    }
}
