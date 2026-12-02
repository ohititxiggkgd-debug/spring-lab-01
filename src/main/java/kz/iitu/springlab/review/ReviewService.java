package kz.iitu.springlab.review;

import kz.iitu.springlab.catalog.Book;
import kz.iitu.springlab.catalog.BookNotFoundException;
import kz.iitu.springlab.catalog.BookRepository;
import org.springframework.cache.annotation.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Lab 13, variant 8: {@link #forBook} is cached in Redis under «reviews::<bookId>».
 * The cached value is a list of {@link ReviewDto} (Serializable records), never the JPA entity.
 * Every write path evicts the entry of the affected book.
 */
@Service
@Transactional(readOnly = true)
@CacheConfig(cacheNames = "reviews")
public class ReviewService {

    private final ReviewRepository reviews;
    private final BookRepository books;

    public ReviewService(ReviewRepository reviews, BookRepository books) {
        this.reviews = reviews;
        this.books = books;
    }

    @Cacheable(key = "#bookId")
    public List<ReviewDto> forBook(long bookId) {
        if (!books.existsById(bookId)) {
            throw new BookNotFoundException(bookId);
        }
        return reviews.findByBookIdOrderByCreatedAtDesc(bookId).stream().map(ReviewDto::from).toList();
    }

    @CacheEvict(key = "#bookId")
    @Transactional
    public ReviewDto add(long bookId, String reader, ReviewRequest request) {
        Book book = books.findById(bookId).orElseThrow(() -> new BookNotFoundException(bookId));
        Review saved = reviews.save(new Review(book, reader, request.rating(), request.text()));
        return ReviewDto.from(saved);
    }

    /** Deletes a review and returns the identifier of its book (null when there was no such review). */
    @CacheEvict(key = "#result", condition = "#result != null")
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
