package edu.is421.library.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.Id;
import javax.persistence.NamedQueries;
import javax.persistence.NamedQuery;
import javax.persistence.OneToMany;

/**
 * A title held by the library.
 *
 * <p>Entity type 1 of 3. A book keeps its category as plain text, keeps the copy
 * counters that {@link Loan} updates when a copy goes out or comes back, and
 * holds the inverse side of the {@code Book 1 - * Loan} relation.</p>
 */
@Entity
@NamedQueries({
        @NamedQuery(name = "Book.findAll",
                query = "SELECT b FROM Book b ORDER BY b.title"),
        @NamedQuery(name = "Book.findAvailable",
                query = "SELECT b FROM Book b WHERE b.availableCopies > 0 ORDER BY b.title"),
        @NamedQuery(name = "Book.findByTitle",
                query = "SELECT b FROM Book b WHERE LOWER(b.title) LIKE LOWER(:title) ORDER BY b.title"),
        @NamedQuery(name = "Book.findByCategory",
                query = "SELECT b FROM Book b WHERE LOWER(b.category) = LOWER(:categoryName) ORDER BY b.title"),
        @NamedQuery(name = "Book.findByIsbn",
                query = "SELECT b FROM Book b WHERE b.isbn = :isbn"),
        @NamedQuery(name = "Book.findCategories",
                query = "SELECT DISTINCT b.category FROM Book b ORDER BY b.category")
})
public class Book implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue
    private long id;

    @Column(nullable = false, unique = true)
    private String isbn;

    @Column(nullable = false)
    private String title;

    private String author;

    private int publishedYear;

    /** Price in EGP. */
    private double price;

    /** Subject area, e.g. "Computer Science". Plain text, not a separate entity. */
    @Column(nullable = false)
    private String category;

    /** How many copies the library owns. */
    private int totalCopies;

    /** How many of those copies are on the shelf right now. */
    private int availableCopies;

    /**
     * Inverse side of {@code Book 1 - * Loan}: every loan this book has been part
     * of, returned ones included.
     *
     * <p>The owning side is {@link Loan#getBook()}, so a loan is created through
     * the {@link Loan} constructor and never by adding to this list. There is no
     * cascade, so deleting a book never deletes its loan history.</p>
     */
    @OneToMany(mappedBy = "book", fetch = FetchType.LAZY)
    private List<Loan> loans = new ArrayList<>();

    public Book() {
    }

    public Book(String isbn, String title, String author, int publishedYear,
                double price, int totalCopies, String category) {
        this.isbn = isbn;
        this.title = title;
        this.author = author;
        this.publishedYear = publishedYear;
        this.price = price;
        this.totalCopies = totalCopies;
        this.availableCopies = totalCopies;
        this.category = category;
    }

    public long getId() {
        return id;
    }

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        this.isbn = isbn;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public int getPublishedYear() {
        return publishedYear;
    }

    public void setPublishedYear(int publishedYear) {
        this.publishedYear = publishedYear;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public int getTotalCopies() {
        return totalCopies;
    }

    public void setTotalCopies(int totalCopies) {
        this.totalCopies = totalCopies;
    }

    public int getAvailableCopies() {
        return availableCopies;
    }

    public void setAvailableCopies(int availableCopies) {
        this.availableCopies = availableCopies;
    }

    /** The loans of this book. Loaded on demand; read it inside a transaction. */
    public List<Loan> getLoans() {
        return loans;
    }

    @Override
    public String toString() {
        return title;
    }
}
