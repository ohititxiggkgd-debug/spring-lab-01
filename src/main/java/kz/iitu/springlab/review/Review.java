package kz.iitu.springlab.review;

import jakarta.persistence.*;
import kz.iitu.springlab.catalog.Book;

import java.time.Instant;

@Entity
@Table(name = "review")
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id")
    private Book book;

    @Column(nullable = false, length = 60)
    private String reader;

    @Column(nullable = false)
    private short rating;

    @Column(length = 2000)
    private String text;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected Review() {
        // for JPA
    }

    public Review(Book book, String reader, int rating, String text) {
        this.book = book;
        this.reader = reader;
        this.rating = (short) rating;
        this.text = text;
    }

    public Long getId() { return id; }
    public Book getBook() { return book; }
    public String getReader() { return reader; }
    public int getRating() { return rating; }
    public String getText() { return text; }
    public Instant getCreatedAt() { return createdAt; }
}
