package edu.is421.library.service;

import java.time.LocalDate;
import java.util.List;

import javax.persistence.EntityManager;
import javax.persistence.NoResultException;

import edu.is421.library.dao.BookDao;
import edu.is421.library.dao.CategoryDao;
import edu.is421.library.dao.Jpa;
import edu.is421.library.dao.LoanDao;
import edu.is421.library.dao.MemberDao;
import edu.is421.library.model.Book;
import edu.is421.library.model.Category;
import edu.is421.library.model.Loan;
import edu.is421.library.model.Member;

/**
 * The application's business layer: the rules that sit above plain CRUD.
 *
 * <p>The DAOs know how to store and fetch single objects. This class knows what
 * the library is allowed to do: an inactive member cannot borrow, a book with no
 * copies left cannot be borrowed, a book that is still out cannot be deleted, a
 * late return costs a fine. Each of those operations is one transaction, so a
 * rule that fails leaves nothing half written.</p>
 */
public class LibraryService {

    /** Default loan length in days. */
    public static final int DEFAULT_LOAN_DAYS = 14;

    private final BookDao bookDao = new BookDao();
    private final MemberDao memberDao = new MemberDao();
    private final CategoryDao categoryDao = new CategoryDao();
    private final LoanDao loanDao = new LoanDao();

    // ------------------------------------------------------------------
    // Categories
    // ------------------------------------------------------------------

    public List<Category> listCategories() {
        return categoryDao.findAll();
    }

    public Category addCategory(String name, String description) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Category name is required.");
        }
        String cleanName = name.trim();
        if (categoryDao.findByName(cleanName) != null) {
            throw new IllegalArgumentException("Category '" + cleanName + "' already exists.");
        }
        return categoryDao.create(new Category(cleanName, description == null ? "" : description.trim()));
    }

    // ------------------------------------------------------------------
    // Books
    // ------------------------------------------------------------------

    public List<Book> listBooks() {
        return bookDao.findAll();
    }

    public List<Book> searchBooks(String text) {
        if (text == null || text.trim().isEmpty()) {
            return bookDao.findAll();
        }
        return bookDao.searchByTitle(text.trim());
    }

    public List<Book> availableBooks() {
        return bookDao.findAvailable();
    }

    /**
     * Adds a book. The unique-ISBN check and the insert share one transaction,
     * so a duplicate ISBN cannot leave a half-created record behind.
     */
    public Book addBook(String isbn, String title, String author, int publishedYear,
                        double price, int totalCopies, long categoryId) {
        validateBook(isbn, title, publishedYear, price, totalCopies);
        String cleanIsbn = isbn.trim();
        return Jpa.inTransaction(em -> {
            Book existing = findByIsbn(em, cleanIsbn);
            if (existing != null) {
                throw new IllegalArgumentException("A book with ISBN " + cleanIsbn + " already exists.");
            }
            Category category = em.find(Category.class, categoryId);
            if (category == null) {
                throw new IllegalArgumentException("Pick a category for the book.");
            }
            Book book = new Book(cleanIsbn, title.trim(), author == null ? "" : author.trim(),
                    publishedYear, price, totalCopies);
            book.setCategory(category);
            em.persist(book);
            return book;
        });
    }

    /**
     * Updates a book. When the total number of copies changes, the available
     * count moves by the same difference, so copies that are out stay out.
     */
    public Book updateBook(long id, String isbn, String title, String author, int publishedYear,
                           double price, int totalCopies, long categoryId) {
        validateBook(isbn, title, publishedYear, price, totalCopies);
        String cleanIsbn = isbn.trim();
        return Jpa.inTransaction(em -> {
            Book book = em.find(Book.class, id);
            if (book == null) {
                throw new IllegalArgumentException("Book #" + id + " no longer exists.");
            }
            Book sameIsbn = findByIsbn(em, cleanIsbn);
            if (sameIsbn != null && sameIsbn.getId() != book.getId()) {
                throw new IllegalArgumentException("Another book already uses ISBN " + cleanIsbn + ".");
            }
            Category category = em.find(Category.class, categoryId);
            if (category == null) {
                throw new IllegalArgumentException("Pick a category for the book.");
            }
            int copiesOut = book.getTotalCopies() - book.getAvailableCopies();
            if (totalCopies < copiesOut) {
                throw new IllegalArgumentException("Only " + copiesOut + " copies are out on loan, "
                        + "so the total cannot be less than that.");
            }
            book.setIsbn(cleanIsbn);
            book.setTitle(title.trim());
            book.setAuthor(author == null ? "" : author.trim());
            book.setPublishedYear(publishedYear);
            book.setPrice(price);
            book.setTotalCopies(totalCopies);
            book.setAvailableCopies(totalCopies - copiesOut);
            book.setCategory(category);
            return book;
        });
    }

    /** Deletes a book, unless copies of it are still out on loan. */
    public void deleteBook(long id) {
        Jpa.inTransaction(em -> {
            Book book = em.find(Book.class, id);
            if (book == null) {
                throw new IllegalArgumentException("Book #" + id + " no longer exists.");
            }
            Long activeLoans = em.createQuery(
                            "SELECT COUNT(l) FROM Loan l WHERE l.book.id = :bookId AND l.returnDate IS NULL", Long.class)
                    .setParameter("bookId", id)
                    .getSingleResult();
            if (activeLoans > 0) {
                throw new IllegalStateException("'" + book.getTitle() + "' still has "
                        + activeLoans + " copy/copies on loan. Take them back first.");
            }
            em.remove(book);
            return null;
        });
    }

    private static void validateBook(String isbn, String title, int publishedYear, double price, int totalCopies) {
        if (isbn == null || isbn.trim().isEmpty()) {
            throw new IllegalArgumentException("ISBN is required.");
        }
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Title is required.");
        }
        if (publishedYear < 0 || publishedYear > LocalDate.now().getYear() + 1) {
            throw new IllegalArgumentException("Published year looks wrong.");
        }
        if (price < 0) {
            throw new IllegalArgumentException("Price cannot be negative.");
        }
        if (totalCopies < 0) {
            throw new IllegalArgumentException("Copies cannot be negative.");
        }
    }

    private static Book findByIsbn(EntityManager em, String isbn) {
        try {
            return em.createQuery("SELECT b FROM Book b WHERE b.isbn = :isbn", Book.class)
                    .setParameter("isbn", isbn)
                    .getSingleResult();
        } catch (NoResultException ex) {
            return null;
        }
    }

    // ------------------------------------------------------------------
    // Members
    // ------------------------------------------------------------------

    public List<Member> listMembers() {
        return memberDao.findAll();
    }

    public List<Member> activeMembers() {
        return memberDao.findActive();
    }

    public Member addMember(String fullName, String email, String phone, boolean active) {
        validateMember(fullName, email);
        String cleanEmail = email.trim().toLowerCase();
        if (memberDao.findByEmail(cleanEmail) != null) {
            throw new IllegalArgumentException("A member with email " + cleanEmail + " already exists.");
        }
        Member member = new Member(fullName.trim(), cleanEmail, phone == null ? "" : phone.trim());
        member.setActive(active);
        return memberDao.create(member);
    }

    public Member updateMember(long id, String fullName, String email, String phone, boolean active) {
        validateMember(fullName, email);
        String cleanEmail = email.trim().toLowerCase();
        return Jpa.inTransaction(em -> {
            Member member = em.find(Member.class, id);
            if (member == null) {
                throw new IllegalArgumentException("Member #" + id + " no longer exists.");
            }
            Member other = null;
            try {
                other = em.createQuery("SELECT m FROM Member m WHERE m.email = :email", Member.class)
                        .setParameter("email", cleanEmail)
                        .getSingleResult();
            } catch (NoResultException ignored) {
                // nobody else uses that email
            }
            if (other != null && other.getId() != member.getId()) {
                throw new IllegalArgumentException("Another member already uses " + cleanEmail + ".");
            }
            member.setFullName(fullName.trim());
            member.setEmail(cleanEmail);
            member.setPhone(phone == null ? "" : phone.trim());
            member.setActive(active);
            return member;
        });
    }

    /** Deletes a member, unless they still have books out. */
    public void deleteMember(long id) {
        Jpa.inTransaction(em -> {
            Member member = em.find(Member.class, id);
            if (member == null) {
                throw new IllegalArgumentException("Member #" + id + " no longer exists.");
            }
            Long activeLoans = em.createQuery(
                            "SELECT COUNT(l) FROM Loan l WHERE l.member.id = :memberId AND l.returnDate IS NULL", Long.class)
                    .setParameter("memberId", id)
                    .getSingleResult();
            if (activeLoans > 0) {
                throw new IllegalStateException(member.getFullName() + " still has "
                        + activeLoans + " book(s) out. Take them back first.");
            }
            em.remove(member);
            return null;
        });
    }

    private static void validateMember(String fullName, String email) {
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException("Member name is required.");
        }
        if (email == null || !email.trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
    }

    // ------------------------------------------------------------------
    // Loans
    // ------------------------------------------------------------------

    public List<Loan> listLoans() {
        return loanDao.findAll();
    }

    public List<Loan> overdueLoans() {
        return loanDao.findOverdue(LocalDate.now());
    }

    /**
     * Borrows one copy of a book for a member.
     *
     * <p>One transaction covers the rule checks, the loan insert and the copy
     * counter. If any rule fails, the exception rolls the whole thing back, so
     * the database never ends up with a loan but no counter change.</p>
     */
    public Loan borrowBook(String memberEmail, String isbn, int days) {
        if (days <= 0) {
            throw new IllegalArgumentException("Loan length must be at least one day.");
        }
        return Jpa.inTransaction(em -> {
            Member member;
            try {
                member = em.createNamedQuery("Member.findByEmail", Member.class)
                        .setParameter("email", memberEmail)
                        .getSingleResult();
            } catch (NoResultException ex) {
                throw new IllegalArgumentException("No member with email " + memberEmail + ".");
            }
            if (!member.isActive()) {
                throw new IllegalStateException(member.getFullName() + " is not an active member.");
            }
            Book book = findByIsbn(em, isbn);
            if (book == null) {
                throw new IllegalArgumentException("No book with ISBN " + isbn + ".");
            }
            if (book.getAvailableCopies() <= 0) {
                throw new IllegalStateException("No copies of '" + book.getTitle() + "' are on the shelf.");
            }
            // Managed entity: the change is written on commit.
            book.setAvailableCopies(book.getAvailableCopies() - 1);
            LocalDate today = LocalDate.now();
            Loan loan = new Loan(book, member, today, today.plusDays(days));
            em.persist(loan);
            return loan;
        });
    }

    /**
     * Takes a copy back: sets the return date, charges the late fee and puts the
     * copy back on the shelf, all in one transaction.
     */
    public Loan returnLoan(long loanId) {
        return Jpa.inTransaction(em -> {
            Loan loan = em.find(Loan.class, loanId);
            if (loan == null) {
                throw new IllegalArgumentException("Loan #" + loanId + " no longer exists.");
            }
            if (loan.getReturnDate() != null) {
                throw new IllegalStateException("Loan #" + loanId + " was already returned on "
                        + loan.getReturnDate() + ".");
            }
            LocalDate today = LocalDate.now();
            loan.setReturnDate(today);
            loan.setFine(fineFor(loan.getDueDate(), today));
            Book book = loan.getBook();
            book.setAvailableCopies(Math.min(book.getTotalCopies(), book.getAvailableCopies() + 1));
            return loan;
        });
    }

    /** 5 EGP for every day past the due date. */
    public static double fineFor(LocalDate dueDate, LocalDate returnedOn) {
        if (dueDate == null || returnedOn == null || !returnedOn.isAfter(dueDate)) {
            return 0.0;
        }
        long lateDays = java.time.temporal.ChronoUnit.DAYS.between(dueDate, returnedOn);
        return lateDays * Loan.FINE_PER_DAY;
    }
}
