package kz.iitu.springlab.web;

import jakarta.validation.Valid;
import kz.iitu.springlab.review.ReviewDto;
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

    public ReviewController(ReviewService reviews) {
        this.reviews = reviews;
    }

    @GetMapping("/books/{bookId}/reviews")
    public List<ReviewDto> forBook(@PathVariable long bookId) {
        return reviews.forBook(bookId);
    }

    @PostMapping("/books/{bookId}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewDto add(@PathVariable long bookId, @Valid @RequestBody ReviewRequest request, Principal principal) {
        String reader = principal != null ? principal.getName() : "anonymous";
        return reviews.add(bookId, reader, request);
    }

    @DeleteMapping("/reviews/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        return reviews.delete(id) != null
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}
