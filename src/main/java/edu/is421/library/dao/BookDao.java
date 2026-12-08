package edu.is421.library.dao;

import java.util.List;

import javax.persistence.EntityManager;
import javax.persistence.TypedQuery;

import edu.is421.library.model.Book;

/**
 * CRUD for {@link Book}.
 *
 * <p>Every method that writes uses {@link Jpa#inTransaction}, which is where the
 * begin / commit / rollback pattern lives. Every method that only reads uses
 * {@link Jpa#read} so the EntityManager is always closed.</p>
 */
public class BookDao {

    /** CREATE: makes a new persistent book. */
    public Book create(Book book) {
        return Jpa.inTransaction(em -> {
            em.persist(book);
            return book;
        });
    }

    /** READ: one book by primary key, or null. */
    public Book findById(long id) {
        return Jpa.read(em -> em.find(Book.class, id));
    }

    /** READ: every book, sorted by title (named query). */
    public List<Book> findAll() {
        return Jpa.read(em -> em.createNamedQuery("Book.findAll", Book.class).getResultList());
    }

    /** READ: books whose title contains {@code text}, case-insensitive (typed query, named parameter). */
    public List<Book> searchByTitle(String text) {
        return Jpa.read(em -> {
            TypedQuery<Book> query = em.createQuery(
                    "SELECT b FROM Book b WHERE LOWER(b.title) LIKE :title ORDER BY b.title", Book.class);
            query.setParameter("title", "%" + text.toLowerCase() + "%");
            return query.getResultList();
        });
    }

    /** READ: only books with at least one copy on the shelf (named query). */
    public List<Book> findAvailable() {
        return Jpa.read(em -> em.createNamedQuery("Book.findAvailable", Book.class).getResultList());
    }

    /** UPDATE: stores the current state of a book that was loaded earlier. */
    public Book update(Book book) {
        return Jpa.inTransaction(em -> em.merge(book));
    }

    /** DELETE: removes a book by primary key. Returns false when it was not there. */
    public boolean delete(long id) {
        return Jpa.inTransaction(em -> {
            Book book = em.find(Book.class, id);
            if (book == null) {
                return false;
            }
            em.remove(book);
            return true;
        });
    }

    /** READ: total number of books (aggregate COUNT). */
    public long count() {
        return Jpa.read(em -> em.createQuery("SELECT COUNT(b) FROM Book b", Long.class).getSingleResult());
    }
}
