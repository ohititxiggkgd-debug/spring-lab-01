package kz.iitu.springlab.catalog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookRepository extends JpaRepository<Book, Long> {

    List<Book> findByAuthorContainingIgnoreCaseOrderById(String author);

    List<Book> findByAuthorIgnoreCaseAndAvailableTrue(String author);

    List<Book> findAllByOrderById();

    /** Catalogue search by a title fragment. */
    Page<Book> findByTitleContainingIgnoreCaseAndAvailableTrue(String fragment, Pageable pageable);

    /** Catalogue search by a title fragment within one genre. */
    Page<Book> findByTitleContainingIgnoreCaseAndGenreAndAvailableTrue(String fragment, Genre genre, Pageable pageable);
}
