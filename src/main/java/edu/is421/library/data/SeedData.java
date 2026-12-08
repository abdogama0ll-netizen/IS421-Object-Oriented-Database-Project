package edu.is421.library.data;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.persistence.NoResultException;

import edu.is421.library.dao.BookDao;
import edu.is421.library.dao.Jpa;
import edu.is421.library.model.Book;
import edu.is421.library.model.Category;
import edu.is421.library.model.Loan;
import edu.is421.library.model.Member;
import edu.is421.library.service.LibraryService;

/**
 * Sample data so the application is not empty on first run.
 *
 * <p>It writes through the same service the GUI uses, except for the two
 * historical loans, which need fixed past dates and are therefore created
 * directly in one transaction.</p>
 */
public final class SeedData {

    private SeedData() {
    }

    /** Fills an empty database. Does nothing when books already exist. */
    public static void seedIfEmpty(LibraryService service) {
        if (new BookDao().count() > 0) {
            return;
        }
        seed(service);
    }

    public static void seed(LibraryService service) {
        Map<String, Category> categories = new LinkedHashMap<>();
        categories.put("Computer Science", service.addCategory("Computer Science", "Programming, software engineering and algorithms"));
        categories.put("Literature", service.addCategory("Literature", "Novels and poetry"));
        categories.put("History", service.addCategory("History", "History and social sciences"));
        categories.put("Science", service.addCategory("Science", "Physics, biology and mathematics"));

        // isbn, title, author, year, price, copies, category
        addBook(service, categories, "978-0134685991", "Effective Java", "Joshua Bloch", 2018, 450.0, 3, "Computer Science");
        addBook(service, categories, "978-0132350884", "Clean Code", "Robert C. Martin", 2008, 380.0, 2, "Computer Science");
        addBook(service, categories, "978-0131103627", "The C Programming Language", "Brian Kernighan", 1988, 300.0, 4, "Computer Science");
        addBook(service, categories, "978-0201633610", "Design Patterns", "Erich Gamma", 1994, 520.0, 1, "Computer Science");
        addBook(service, categories, "978-0262033848", "Introduction to Algorithms", "Thomas Cormen", 2009, 600.0, 2, "Computer Science");
        addBook(service, categories, "978-0062316097", "Sapiens", "Yuval Noah Harari", 2011, 275.0, 5, "History");
        addBook(service, categories, "978-0141439518", "Pride and Prejudice", "Jane Austen", 1813, 150.0, 2, "Literature");
        addBook(service, categories, "978-0451524935", "1984", "George Orwell", 1949, 120.0, 3, "Literature");
        addBook(service, categories, "978-0743273565", "The Great Gatsby", "F. Scott Fitzgerald", 1925, 135.0, 1, "Literature");
        addBook(service, categories, "978-0553380163", "A Brief History of Time", "Stephen Hawking", 1988, 260.0, 2, "Science");

        service.addMember("Sara Ahmed", "sara.ahmed@example.com", "0100 111 2233", true);
        service.addMember("Omar Khaled", "omar.khaled@example.com", "0100 222 3344", true);
        service.addMember("Nour Hassan", "nour.hassan@example.com", "0100 333 4455", true);
        service.addMember("Youssef Ibrahim", "youssef.ibrahim@example.com", "0100 444 5566", false);

        LocalDate today = LocalDate.now();

        Jpa.inTransaction(em -> {
            // One copy of Clean Code is out and already overdue.
            Book cleanCode = findBook(em, "978-0132350884");
            Member sara = findMember(em, "sara.ahmed@example.com");
            cleanCode.setAvailableCopies(cleanCode.getAvailableCopies() - 1);
            em.persist(new Loan(cleanCode, sara, today.minusDays(20), today.minusDays(6)));

            // 1984 was returned five days late, so it carries a 25 EGP fine.
            Book orwell = findBook(em, "978-0451524935");
            Member omar = findMember(em, "omar.khaled@example.com");
            Loan late = new Loan(orwell, omar, today.minusDays(30), today.minusDays(16));
            late.setReturnDate(today.minusDays(11));
            late.setFine(LibraryService.fineFor(late.getDueDate(), late.getReturnDate()));
            em.persist(late);

            // Sapiens is out and still on time.
            Book sapiens = findBook(em, "978-0062316097");
            Member nour = findMember(em, "nour.hassan@example.com");
            sapiens.setAvailableCopies(sapiens.getAvailableCopies() - 1);
            em.persist(new Loan(sapiens, nour, today.minusDays(3), today.plusDays(11)));

            return null;
        });
    }

    private static void addBook(LibraryService service, Map<String, Category> categories, String isbn, String title,
                                String author, int year, double price, int copies, String categoryName) {
        Category category = categories.get(categoryName);
        service.addBook(isbn, title, author, year, price, copies, category.getId());
    }

    private static Book findBook(javax.persistence.EntityManager em, String isbn) {
        return em.createQuery("SELECT b FROM Book b WHERE b.isbn = :isbn", Book.class)
                .setParameter("isbn", isbn)
                .getSingleResult();
    }

    private static Member findMember(javax.persistence.EntityManager em, String email) {
        try {
            return em.createQuery("SELECT m FROM Member m WHERE m.email = :email", Member.class)
                    .setParameter("email", email)
                    .getSingleResult();
        } catch (NoResultException ex) {
            throw new IllegalStateException("Seed member missing: " + email, ex);
        }
    }
}
