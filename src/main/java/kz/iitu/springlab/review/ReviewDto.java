package kz.iitu.springlab.review;

import java.io.Serializable;
import java.time.Instant;

public record ReviewDto(Long id, Long bookId, String reader, int rating, String text, Instant createdAt)
        implements Serializable {

    static ReviewDto from(Review r) {
        return new ReviewDto(r.getId(), r.getBook().getId(), r.getReader(), r.getRating(), r.getText(),
                r.getCreatedAt());
    }
}
