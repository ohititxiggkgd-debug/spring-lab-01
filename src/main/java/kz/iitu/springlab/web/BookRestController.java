package kz.iitu.springlab.web;

import jakarta.validation.Valid;
import kz.iitu.springlab.catalog.BookDto;
import kz.iitu.springlab.catalog.BookRequest;
import kz.iitu.springlab.catalog.BookService;
import kz.iitu.springlab.catalog.CatalogueService;
import kz.iitu.springlab.catalog.Genre;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/books")
public class BookRestController {

    private final BookService service;
    private final CatalogueService catalogue;

    public BookRestController(BookService service, CatalogueService catalogue) {
        this.service = service;
        this.catalogue = catalogue;
    }

    @GetMapping
    public List<BookDto> list(@RequestParam(required = false) String author,
                              @RequestParam(defaultValue = "10") int limit) {
        return service.findAll(author).stream().limit(limit).toList();
    }

    /** Catalogue search among the available books (an empty result is 200 with []). */
    @GetMapping("/search")
    public List<BookDto> search(@RequestParam(defaultValue = "") String q,
                                @RequestParam(required = false) Genre genre,
                                @RequestParam(defaultValue = "0") int page,
                                @RequestParam(defaultValue = "10") int size) {
        return catalogue.search(q, genre, page, size);
    }

    /** 404 comes from BookNotFoundException → ApiExceptionHandler (a problem detail). */
    @GetMapping("/{id}")
    public BookDto find(@PathVariable long id) {
        return service.byId(id);
    }

    @PostMapping
    public ResponseEntity<BookDto> create(@Valid @RequestBody BookRequest book) {
        BookDto saved = service.create(book);
        return ResponseEntity
                .created(URI.create("/api/books/" + saved.id()))
                .body(saved);
    }

    /** Lab 5, variant 7: an array of records in the body → 201 with the created list. */
    @PostMapping("/bulk")
    public ResponseEntity<List<BookDto>> createBulk(@RequestBody List<@Valid BookRequest> books) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createAll(books));
    }

    @PutMapping("/{id}")
    public BookDto replace(@PathVariable long id, @Valid @RequestBody BookRequest book) {
        return service.replace(id, book);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
