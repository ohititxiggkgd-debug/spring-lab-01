package kz.iitu.springlab.catalog;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** The reader-facing catalogue: search among the available books and the details of one book. */
@Service
@Transactional(readOnly = true)
public class CatalogueService {

    private static final Logger log = LoggerFactory.getLogger(CatalogueService.class);
    static final int MAX_PAGE_SIZE = 50;

    private final BookRepository repository;

    public CatalogueService(BookRepository repository) {
        this.repository = repository;
    }

    /**
     * Searches the available books by a fragment of the title, optionally within one genre.
     * A blank query means «everything»; an empty result is a normal answer, not an error.
     */
    public List<BookDto> search(String query, Genre genre, int page, int size) {
        String fragment = query == null ? "" : query.trim();
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by("title"));
        Page<Book> found = genre == null
                ? repository.findByTitleContainingIgnoreCaseAndAvailableTrue(fragment, pageable)
                : repository.findByTitleContainingIgnoreCaseAndGenreAndAvailableTrue(fragment, genre, pageable);
        if (found.isEmpty()) {
            log.info("Catalogue search '{}' (genre {}) found nothing", fragment, genre);
            return List.of();
        }
        return found.map(BookDto::from).getContent();
    }

    public BookDto details(long id) {
        return repository.findById(id)
                .filter(Book::isAvailable)
                .map(BookDto::from)
                .orElseThrow(() -> new BookNotFoundException(id));
    }
}
