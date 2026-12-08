package edu.is421.library;

import java.util.List;

import edu.is421.library.data.SeedData;
import edu.is421.library.dao.Jpa;
import edu.is421.library.model.Book;
import edu.is421.library.model.Loan;
import edu.is421.library.model.Member;
import edu.is421.library.report.Reports;
import edu.is421.library.service.LibraryService;

/**
 * Console walkthrough used as a smoke test: it exercises every CRUD operation,
 * a rolled-back transaction, a borrow, a late return and every query, and
 * checks the numbers it expects along the way.
 *
 * <p>Run it with {@code ./run.sh demo}. It uses its own database file
 * (build/demo.odb) so it never touches the one the GUI uses.</p>
 */
public final class Demo {

    private static int checks;

    private Demo() {
    }

    public static void main(String[] args) {
        LibraryService service = new LibraryService();
        Reports reports = new Reports();

        System.out.println("=== IS421 ObjectDB library demo ===");
        SeedData.seedIfEmpty(service);
        System.out.println("Seeded database: " + reports.countBooks() + " books, "
                + reports.countMembers() + " members, " + reports.countActiveLoans() + " active loans");

        check(reports.countBooks() == 10, "10 books seeded");
        check(reports.totalCopies() == 25, "25 copies owned in total");

        section("CREATE");
        Book created = service.addBook("978-0134757599", "Refactoring", "Martin Fowler", 2018, 490.0, 2,
                "Computer Science");
        System.out.println("  added: " + created.getTitle() + " (id " + created.getId() + ")");
        check(reports.countBooks() == 11, "11 books after insert");

        section("READ");
        List<Book> found = service.searchBooks("refactor");
        check(found.size() == 1, "search finds the new book");
        System.out.println("  search 'refactor' -> " + found.get(0).getTitle());

        section("UPDATE");
        service.updateBook(created.getId(), created.getIsbn(), created.getTitle(), created.getAuthor(),
                created.getPublishedYear(), 455.0, 3, "Software Engineering");
        Book reloaded = service.searchBooks("refactor").get(0);
        check(reloaded.getPrice() == 455.0, "price updated to 455");
        check(reloaded.getAvailableCopies() == 3, "copies raised to 3, all available");
        check("Software Engineering".equals(reloaded.getCategory()), "category changed to Software Engineering");
        System.out.println("  updated: price " + reloaded.getPrice() + ", copies " + reloaded.getTotalCopies());

        section("DELETE");
        service.deleteBook(created.getId());
        check(reports.countBooks() == 10, "10 books after delete");
        System.out.println("  deleted the test book, back to 10");

        section("ROLLBACK: an inactive member cannot borrow");
        long loansBefore = reports.countActiveLoans();
        try {
            service.borrowBook("youssef.ibrahim@example.com", "978-0134685991", 14);
            check(false, "borrow should have been rejected");
        } catch (IllegalStateException expected) {
            System.out.println("  rejected as expected: " + expected.getMessage());
        }
        check(reports.countActiveLoans() == loansBefore, "no loan was written by the failed transaction");

        section("BORROW");
        Loan loan = service.borrowBook("nour.hassan@example.com", "978-0134685991", 14);
        System.out.println("  " + loan.getMember().getFullName() + " took '" + loan.getBook().getTitle()
                + "', due " + loan.getDueDate());
        check(loan.getBook().getAvailableCopies() == 2, "available copies dropped 3 -> 2");

        section("RETURN (with a late fee)");
        Loan overdue = reports.overdueLoans().get(0);
        System.out.println("  returning overdue loan #" + overdue.getId() + " of '" + overdue.getBook().getTitle() + "'");
        Loan returned = service.returnLoan(overdue.getId());
        System.out.println("  fine charged: " + returned.getFine() + " EGP, returned " + returned.getReturnDate());
        check(returned.getFine() > 0, "a late return charges a fine");
        check(reports.overdueLoans().isEmpty(), "nothing is overdue any more");

        section("INVERSE SIDES: @OneToMany collections");
        Jpa.read(em -> {
            Book effectiveJava = em.createQuery("SELECT b FROM Book b WHERE b.isbn = :isbn", Book.class)
                    .setParameter("isbn", "978-0134685991")
                    .getSingleResult();
            Member nour = em.createQuery("SELECT m FROM Member m WHERE m.email = :email", Member.class)
                    .setParameter("email", "nour.hassan@example.com")
                    .getSingleResult();
            System.out.println("  '" + effectiveJava.getTitle() + "' history: "
                    + effectiveJava.getLoans().size() + " loan(s)");
            System.out.println("  category of '" + effectiveJava.getTitle() + "': " + effectiveJava.getCategory());
            System.out.println("  " + nour.getFullName() + " history: " + nour.getLoans().size() + " loan(s)");
            check(!effectiveJava.getLoans().isEmpty(), "Book.loans (inverse side) lists the loans of the book");
            check("Computer Science".equals(effectiveJava.getCategory()), "the category is stored on the book");
            check(!nour.getLoans().isEmpty(), "Member.loans (inverse side) lists the loans of the member");
            return null;
        });

        section("QUERIES");
        System.out.println("-- untyped Query: books under 200 EGP");
        for (Book book : reports.booksCheaperThan(200.0)) {
            System.out.println("   " + book.getTitle() + " - " + book.getPrice() + " EGP");
        }
        System.out.println("-- TypedQuery: titles containing 'code'");
        for (Book book : reports.searchByTitle("code")) {
            System.out.println("   " + book.getTitle() + " by " + book.getAuthor());
        }
        System.out.println("-- ordinal parameter ?1: authors starting with 'j'");
        for (Book book : reports.booksByAuthorStartingWith("j")) {
            System.out.println("   " + book.getAuthor() + " - " + book.getTitle());
        }
        System.out.println("-- named query: available books");
        for (Book book : reports.availableBooks()) {
            System.out.println("   " + book.getTitle() + " (" + book.getAvailableCopies() + " on the shelf)");
        }
        System.out.println();
        for (String key : reports.catalog().keySet()) {
            System.out.println("-- report: " + reports.catalog().get(key));
            System.out.println(reports.run(key));
        }

        Jpa.close();
        System.out.println("=== " + checks + " checks passed ===");
    }

    private static void section(String title) {
        System.out.println();
        System.out.println("[" + title + "]");
    }

    private static void check(boolean condition, String description) {
        checks++;
        if (!condition) {
            throw new AssertionError("FAILED: " + description);
        }
    }
}
