package kz.iitu.springlab.catalog;

import java.io.Serializable;

/** What the API returns. The JPA entity never leaves the service layer. */
public record BookDto(Long id, String title, String author, Genre genre, int year, boolean available)
        implements Serializable {

    public static BookDto from(Book book) {
        return new BookDto(book.getId(), book.getTitle(), book.getAuthor(), book.getGenre(),
                book.getPublishedYear(), book.isAvailable());
    }
}
