package kz.iitu.springlab.catalog;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/** Lab 12, variant 8: unit tests of CatalogueService — no Spring context, the repository is a mock. */
@ExtendWith(MockitoExtension.class)
class CatalogueServiceTest {

    @Mock BookRepository repository;
    @InjectMocks CatalogueService service;

    @Test
    void searchReturnsTheMatchingAvailableBooksAsDtos() {
        given(repository.findByTitleContainingIgnoreCaseAndAvailableTrue(eq("dune"), any(Pageable.class)))
                .willReturn(page(new Book("Dune", "Frank Herbert", Genre.FANTASY, 1965)));

        List<BookDto> found = service.search("dune", null, 0, 10);

        assertThat(found).extracting(BookDto::title).containsExactly("Dune");
        assertThat(found.getFirst().genre()).isEqualTo(Genre.FANTASY);
    }

    @Test
    void detailsOfAMissingBookThrowsBookNotFound() {
        given(repository.findById(7L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.details(7L))
                .isInstanceOf(BookNotFoundException.class)
                .hasMessage("Book 7 was not found");
    }

    @Test
    void searchTrimsTheQueryAndClampsThePageBeforeAskingTheRepository() {
        given(repository.findByTitleContainingIgnoreCaseAndGenreAndAvailableTrue(anyString(), eq(Genre.TECH),
                any(Pageable.class))).willReturn(Page.empty());

        service.search("  spring  ", Genre.TECH, -3, 500);

        var fragment = ArgumentCaptor.forClass(String.class);
        var pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findByTitleContainingIgnoreCaseAndGenreAndAvailableTrue(
                fragment.capture(), eq(Genre.TECH), pageable.capture());
        assertThat(fragment.getValue()).isEqualTo("spring");
        assertThat(pageable.getValue().getPageNumber()).isZero();
        assertThat(pageable.getValue().getPageSize()).isEqualTo(CatalogueService.MAX_PAGE_SIZE);
        verify(repository, never()).findByTitleContainingIgnoreCaseAndAvailableTrue(anyString(), any());
    }

    /** The branch of variant 8: a search with no results is an empty list, not an error and not null. */
    @Test
    void searchWithNoResultsReturnsAnEmptyList() {
        given(repository.findByTitleContainingIgnoreCaseAndAvailableTrue(eq("no such title"), any(Pageable.class)))
                .willReturn(Page.empty());

        List<BookDto> found = service.search("no such title", null, 0, 10);

        assertThat(found).isNotNull().isEmpty();   // variant 8: the empty-collection assertion
    }

    /**
     * Added after reading the JaCoCo report: the line {@code query == null ? "" : query.trim()} was yellow —
     * only the non-null side had ever run. A null query must mean «every available book».
     */
    @Test
    void nullQueryIsTreatedAsAnEmptyFragment() {
        given(repository.findByTitleContainingIgnoreCaseAndAvailableTrue(eq(""), any(Pageable.class)))
                .willReturn(page(new Book("Sapiens", "Yuval Harari", Genre.HISTORY, 2011)));

        assertThat(service.search(null, null, 0, 10)).extracting(BookDto::title).containsExactly("Sapiens");
    }

    private static Page<Book> page(Book... books) {
        return new PageImpl<>(List.of(books));
    }
}
