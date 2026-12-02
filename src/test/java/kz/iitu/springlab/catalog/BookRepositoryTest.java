package kz.iitu.springlab.catalog;

import kz.iitu.springlab.support.PostgresContainerConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Lab 12, task 3: the data slice against a real PostgreSQL in a container (no H2).
 * Flyway runs the migrations V1..V6 first; every test rolls back at the end.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresContainerConfiguration.class)
class BookRepositoryTest {

    @Autowired BookRepository repository;
    @Autowired TestEntityManager em;

    @Test
    void findsOnlyAvailableBooksOfThatAuthor() {
        em.persist(new Book("Children of Dune", "Test Herbert", Genre.FANTASY, 1976));
        Book archived = new Book("Dune Messiah", "Test Herbert", Genre.FANTASY, 1969);
        archived.archive();
        em.persist(archived);
        em.persist(new Book("Foundation", "Test Asimov", Genre.FANTASY, 1951));
        em.flush();
        em.clear();   // force the query to hit the database, not the persistence context

        var found = repository.findByAuthorIgnoreCaseAndAvailableTrue("test herbert");

        assertThat(found).extracting(Book::getTitle).containsExactly("Children of Dune");
    }

    @Test
    void catalogueSearchExcludesArchivedBooksAndOtherTitles() {
        em.persist(new Book("Zzyzx Patterns", "A", Genre.TECH, 2001));
        Book archived = new Book("Zzyzx Archived", "B", Genre.TECH, 2002);
        archived.archive();
        em.persist(archived);
        em.persist(new Book("Unrelated", "C", Genre.TECH, 2003));
        em.flush();
        em.clear();

        var page = repository.findByTitleContainingIgnoreCaseAndAvailableTrue("zzyzx",
                PageRequest.of(0, 10, Sort.by("title")));

        assertThat(page.getContent()).extracting(Book::getTitle).containsExactly("Zzyzx Patterns");
        assertThat(page.getTotalElements()).isEqualTo(1);
    }

    @Test
    void searchForAMissingTitleGivesAnEmptyPage() {   // variant 8: a search with no results
        var page = repository.findByTitleContainingIgnoreCaseAndGenreAndAvailableTrue("no such title",
                Genre.HISTORY, PageRequest.of(0, 10));

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();
    }
}
