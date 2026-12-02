package kz.iitu.springlab.review;

import kz.iitu.springlab.catalog.Book;
import kz.iitu.springlab.catalog.BookNotFoundException;
import kz.iitu.springlab.catalog.BookRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReviewService {

    private final ReviewRepository reviews;
    private final BookRepository books;

    public ReviewService(ReviewRepository reviews, BookRepository books) {
        this.reviews = reviews;
        this.books = books;
    }

    public List<ReviewDto> forBook(long bookId) {
        if (!books.existsById(bookId)) {
            throw new BookNotFoundException(bookId);
        }
        return reviews.findByBookIdOrderByCreatedAtDesc(bookId).stream().map(ReviewDto::from).toList();
    }

    @Transactional
    public ReviewDto add(long bookId, String reader, ReviewRequest request) {
        Book book = books.findById(bookId).orElseThrow(() -> new BookNotFoundException(bookId));
        Review saved = reviews.save(new Review(book, reader, request.rating(), request.text()));
        return ReviewDto.from(saved);
    }

    /** Deletes a review and returns the identifier of its book (null when there was no such review). */
    @Transactional
    public Long delete(long reviewId) {
        return reviews.findById(reviewId)
                .map(review -> {
                    Long bookId = review.getBook().getId();
                    reviews.delete(review);
                    return bookId;
                })
                .orElse(null);
    }
}
