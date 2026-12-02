package kz.iitu.springlab.notify;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Individual assignment, variant 8 — bean name "html":
 * wraps the message in paragraph tags and escapes angle brackets.
 */
@Component("html")
@Order(3)
public class HtmlNotifier implements Notifier {

    private static final Logger log = LoggerFactory.getLogger(HtmlNotifier.class);

    @PostConstruct
    void init() {
        log.info("HtmlNotifier initialised: messages will be sent as escaped HTML paragraphs");
    }

    @Override
    public String send(String message) {
        String escaped = message
                .replace("&", "&amp;")   // first, so that the entities below are not double-escaped
                .replace("<", "&lt;")
                .replace(">", "&gt;");
        String html = "<p>" + escaped + "</p>";
        log.info("HTML >> {}", html);
        return html;
    }

    @Override
    public String channel() {
        return "html";
    }
}
