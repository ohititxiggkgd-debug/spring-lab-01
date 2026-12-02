package kz.iitu.springlab.catalog;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class BookService {

    private final BookRepository repository;

    public BookService(BookRepository repository) {
        this.repository = repository;
    }

    /** Every book when {@code author} is null or blank, otherwise those whose author contains it. */
    public List<BookDto> findAll(String author) {
        List<Book> books = (author == null || author.isBlank())
                ? repository.findAllByOrderById()
                : repository.findByAuthorContainingIgnoreCaseOrderById(author.trim());
        return books.stream().map(BookDto::from).toList();
    }

    public BookDto byId(long id) {
        return repository.findById(id)
                .map(BookDto::from)
                .orElseThrow(() -> new BookNotFoundException(id));
    }

    @Transactional
    public BookDto create(BookRequest request) {
        Book saved = repository.save(new Book(request.title(), request.author(), request.genre(), request.year()));
        return BookDto.from(saved);
    }

    /** Lab 5, variant 7: creates every book of the list in one transaction. */
    @Transactional
    public List<BookDto> createAll(List<BookRequest> requests) {
        return requests.stream().map(this::create).toList();
    }

    @Transactional
    public BookDto replace(long id, BookRequest request) {
        Book book = repository.findById(id).orElseThrow(() -> new BookNotFoundException(id));
        book.replaceWith(request.title(), request.author(), request.genre(), request.year());
        return BookDto.from(book);
    }

    @Transactional
    public BookDto archive(long id) {
        Book book = repository.findById(id).orElseThrow(() -> new BookNotFoundException(id));
        book.archive();
        return BookDto.from(repository.save(book));
    }

    /** Lab 10: the rule travels with the method — another controller cannot bypass it. */
    @PreAuthorize("hasRole('ADMIN')")
    @CacheEvict(cacheNames = "reviews", key = "#id")   // lab 13: the reviews of the book go with it
    @Transactional
    public void delete(long id) {
        if (!repository.existsById(id)) {
            throw new BookNotFoundException(id);
        }
        repository.deleteById(id);
    }
}
