package edu.is421.library.model;

import java.io.Serializable;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.Id;
import javax.persistence.ManyToOne;
import javax.persistence.NamedQueries;
import javax.persistence.NamedQuery;

/**
 * A title held by the library.
 *
 * <p>Entity type 2 of 4. A book keeps a reference to its {@link Category}
 * object and keeps the copy counters that {@link Loan} updates when a copy is
 * borrowed or returned.</p>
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
                query = "SELECT b FROM Book b WHERE b.category.name = :categoryName ORDER BY b.title"),
        @NamedQuery(name = "Book.findByIsbn",
                query = "SELECT b FROM Book b WHERE b.isbn = :isbn")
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

    /** How many copies the library owns. */
    private int totalCopies;

    /** How many of those copies are on the shelf right now. */
    private int availableCopies;

    /**
     * Many books belong to one category. The reference is stored as an object
     * reference inside the database, not as a foreign-key integer.
     */
    @ManyToOne
    private Category category;

    public Book() {
    }

    public Book(String isbn, String title, String author, int publishedYear,
                double price, int totalCopies) {
        this.isbn = isbn;
        this.title = title;
        this.author = author;
        this.publishedYear = publishedYear;
        this.price = price;
        this.totalCopies = totalCopies;
        this.availableCopies = totalCopies;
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

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    @Override
    public String toString() {
        return title;
    }
}
