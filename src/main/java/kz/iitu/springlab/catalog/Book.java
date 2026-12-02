package kz.iitu.springlab.catalog;

import jakarta.persistence.*;

@Entity
@Table(name = "book")
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 120)
    private String author;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Genre genre = Genre.OTHER;

    @Column(name = "published_year", nullable = false)
    private int publishedYear;

    @Column(nullable = false)
    private boolean available = true;

    protected Book() {
        // for JPA
    }

    public Book(String title, String author, Genre genre, int publishedYear) {
        this.title = title;
        this.author = author;
        this.genre = genre != null ? genre : Genre.OTHER;
        this.publishedYear = publishedYear;
    }

    public void replaceWith(String title, String author, Genre genre, int publishedYear) {
        this.title = title;
        this.author = author;
        this.genre = genre != null ? genre : Genre.OTHER;
        this.publishedYear = publishedYear;
    }

    public void archive() {
        this.available = false;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public Genre getGenre() { return genre; }
    public int getPublishedYear() { return publishedYear; }
    public boolean isAvailable() { return available; }
}
