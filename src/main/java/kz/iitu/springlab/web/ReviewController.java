package kz.iitu.springlab.web;

import jakarta.validation.Valid;
import kz.iitu.springlab.review.ReviewDto;
import kz.iitu.springlab.review.ReviewNotificationService;
import kz.iitu.springlab.review.ReviewRequest;
import kz.iitu.springlab.review.ReviewService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api")
public class ReviewController {

    private final ReviewService reviews;
    private final ReviewNotificationService notifications;

    public ReviewController(ReviewService reviews, ReviewNotificationService notifications) {
        this.reviews = reviews;
        this.notifications = notifications;
    }

    @GetMapping("/books/{bookId}/reviews")
    public List<ReviewDto> forBook(@PathVariable long bookId) {
        return reviews.forBook(bookId);
    }

    @PostMapping("/books/{bookId}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewDto add(@PathVariable long bookId, @Valid @RequestBody ReviewRequest request, Principal principal,
                         @RequestParam(defaultValue = "false") boolean selfInvocation) {
        String reader = principal != null ? principal.getName() : "anonymous";
        ReviewDto saved = reviews.add(bookId, reader, request);
        if (selfInvocation) {
            notifications.newReviewViaSelfInvocation(saved.id());   // lab 13: broken on purpose — waits 2 s
        } else {
            notifications.newReview(saved.id());                    // @Async: returns immediately
        }
        return saved;
    }

    @DeleteMapping("/reviews/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        return reviews.delete(id) != null
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}
