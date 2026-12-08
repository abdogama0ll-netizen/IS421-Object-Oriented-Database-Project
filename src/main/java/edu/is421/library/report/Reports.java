package edu.is421.library.report;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.persistence.Query;
import javax.persistence.TypedQuery;

import edu.is421.library.dao.Jpa;
import edu.is421.library.model.Book;
import edu.is421.library.model.Loan;

/**
 * Every JPQL feature the course asks for, in one place.
 *
 * <ul>
 *   <li>untyped {@link Query} with a cast of the raw result,</li>
 *   <li>{@link TypedQuery} with a named parameter,</li>
 *   <li>an ordinal ({@code ?1}) parameter,</li>
 *   <li>named queries declared on the entities with {@code @NamedQuery},</li>
 *   <li>aggregate queries: COUNT, SUM, AVG, MIN, MAX, plus GROUP BY.</li>
 * </ul>
 *
 * <p>{@link #run(String)} turns a report key into printable text, which is what
 * the Reports tab of the GUI shows.</p>
 */
public class Reports {

    // ------------------------------------------------------------------
    // Untyped query: no result type given, so the raw list is cast by hand
    // ------------------------------------------------------------------

    public List<Book> booksCheaperThan(double maxPrice) {
        return Jpa.read(em -> {
            Query query = em.createQuery(
                    "SELECT b FROM Book b WHERE b.price <= :maxPrice ORDER BY b.price");
            query.setParameter("maxPrice", maxPrice);
            List<?> rows = query.getResultList();   // raw objects
            List<Book> books = new ArrayList<>();
            for (Object row : rows) {
                books.add((Book) row);              // explicit cast, as the deck shows
            }
            return books;
        });
    }

    // ------------------------------------------------------------------
    // TypedQuery: the result type is declared, no casting needed
    // ------------------------------------------------------------------

    public List<Book> searchByTitle(String text) {
        return Jpa.read(em -> {
            TypedQuery<Book> query = em.createQuery(
                    "SELECT b FROM Book b WHERE LOWER(b.title) LIKE :title ORDER BY b.title", Book.class);
            query.setParameter("title", "%" + text.toLowerCase() + "%");
            return query.getResultList();
        });
    }

    // ------------------------------------------------------------------
    // Ordinal parameter (?1) instead of a named one
    // ------------------------------------------------------------------

    public List<Book> booksByAuthorStartingWith(String prefix) {
        return Jpa.read(em -> {
            TypedQuery<Book> query = em.createQuery(
                    "SELECT b FROM Book b WHERE LOWER(b.author) LIKE ?1 ORDER BY b.author", Book.class);
            query.setParameter(1, prefix.toLowerCase() + "%");
            return query.getResultList();
        });
    }

    // ------------------------------------------------------------------
    // Named queries declared on the entities
    // ------------------------------------------------------------------

    public List<Book> availableBooks() {
        return Jpa.read(em -> em.createNamedQuery("Book.findAvailable", Book.class).getResultList());
    }

    public List<Loan> overdueLoans() {
        return Jpa.read(em -> {
            TypedQuery<Loan> query = em.createNamedQuery("Loan.findOverdue", Loan.class);
            query.setParameter("today", java.time.LocalDate.now());
            return query.getResultList();
        });
    }

    // ------------------------------------------------------------------
    // Aggregates: COUNT / SUM / AVG / MIN / MAX
    // ------------------------------------------------------------------

    public long countBooks() {
        return Jpa.read(em -> em.createQuery("SELECT COUNT(b) FROM Book b", Long.class).getSingleResult());
    }

    public long countMembers() {
        return Jpa.read(em -> em.createQuery("SELECT COUNT(m) FROM Member m", Long.class).getSingleResult());
    }

    public long countActiveLoans() {
        return Jpa.read(em -> em.createQuery(
                "SELECT COUNT(l) FROM Loan l WHERE l.returnDate IS NULL", Long.class).getSingleResult());
    }

    /** SUM of the copy counters: how many physical books the library owns. */
    public long totalCopies() {
        return Jpa.read(em -> number(em.createQuery("SELECT SUM(b.totalCopies) FROM Book b").getSingleResult()).longValue());
    }

    /** AVG of the book prices. */
    public double averagePrice() {
        return Jpa.read(em -> number(em.createQuery("SELECT AVG(b.price) FROM Book b").getSingleResult()).doubleValue());
    }

    /** MIN and MAX in one row, returned as {oldestYear, newestYear}. */
    public int[] publishedYearRange() {
        return Jpa.read(em -> {
            Object[] row = (Object[]) em.createQuery(
                    "SELECT MIN(b.publishedYear), MAX(b.publishedYear) FROM Book b").getSingleResult();
            return new int[] {number(row[0]).intValue(), number(row[1]).intValue()};
        });
    }

    /** SUM of every fine charged so far. */
    public double totalFines() {
        return Jpa.read(em -> number(em.createQuery(
                "SELECT SUM(l.fine) FROM Loan l WHERE l.returnDate IS NOT NULL").getSingleResult()).doubleValue());
    }

    // ------------------------------------------------------------------
    // GROUP BY reports: several values per row, so each row is an Object[]
    // ------------------------------------------------------------------

    public List<Object[]> booksPerCategory() {
        return Jpa.read(em -> em.createQuery(
                "SELECT b.category.name, COUNT(b), AVG(b.price) FROM Book b "
                        + "GROUP BY b.category.name ORDER BY COUNT(b) DESC", Object[].class).getResultList());
    }

    public List<Object[]> loansPerMember() {
        return Jpa.read(em -> em.createQuery(
                "SELECT l.member.fullName, COUNT(l) FROM Loan l "
                        + "GROUP BY l.member.fullName ORDER BY COUNT(l) DESC", Object[].class).getResultList());
    }

    public List<Object[]> mostBorrowedBooks(int limit) {
        return Jpa.read(em -> em.createQuery(
                        "SELECT l.book.title, COUNT(l) FROM Loan l "
                                + "GROUP BY l.book.title ORDER BY COUNT(l) DESC", Object[].class)
                .setMaxResults(limit)
                .getResultList());
    }

    // ------------------------------------------------------------------
    // GUI helper: key -> readable report text
    // ------------------------------------------------------------------

    /** Report keys in display order. */
    public Map<String, String> catalog() {
        Map<String, String> catalog = new LinkedHashMap<>();
        catalog.put("summary", "Summary: counts, sums, averages, min and max");
        catalog.put("booksPerCategory", "Books per category (GROUP BY)");
        catalog.put("loansPerMember", "Loans per member (GROUP BY)");
        catalog.put("mostBorrowed", "Most borrowed books");
        catalog.put("fines", "Fines and overdue loans");
        catalog.put("cheap", "Books under 200 EGP (untyped Query)");
        catalog.put("available", "Available books (named query)");
        return catalog;
    }

    public String run(String key) {
        StringBuilder out = new StringBuilder();
        switch (key) {
            case "summary": {
                int[] years = publishedYearRange();
                out.append("Books in catalogue : ").append(countBooks()).append('\n');
                out.append("Members            : ").append(countMembers()).append('\n');
                out.append("Copies owned (SUM) : ").append(totalCopies()).append('\n');
                out.append("Average price (AVG): ").append(String.format("%.2f", averagePrice())).append(" EGP\n");
                out.append("Oldest year  (MIN) : ").append(years[0]).append('\n');
                out.append("Newest year  (MAX) : ").append(years[1]).append('\n');
                out.append("Copies out now     : ").append(countActiveLoans()).append('\n');
                break;
            }
            case "booksPerCategory": {
                out.append(pad("Category", 24)).append(pad("Books", 8)).append("Average price\n");
                out.append("-".repeat(50)).append('\n');
                for (Object[] row : booksPerCategory()) {
                    out.append(pad(String.valueOf(row[0]), 24))
                            .append(pad(String.valueOf(row[1]), 8))
                            .append(String.format("%.2f EGP", ((Number) row[2]).doubleValue())).append('\n');
                }
                break;
            }
            case "loansPerMember": {
                out.append(pad("Member", 24)).append("Loans\n");
                out.append("-".repeat(40)).append('\n');
                for (Object[] row : loansPerMember()) {
                    out.append(pad(String.valueOf(row[0]), 24)).append(row[1]).append('\n');
                }
                break;
            }
            case "mostBorrowed": {
                out.append(pad("Book", 34)).append("Times borrowed\n");
                out.append("-".repeat(52)).append('\n');
                for (Object[] row : mostBorrowedBooks(10)) {
                    out.append(pad(String.valueOf(row[0]), 34)).append(row[1]).append('\n');
                }
                break;
            }
            case "fines": {
                out.append("Total fines charged: ").append(String.format("%.2f", totalFines())).append(" EGP\n\n");
                List<Loan> overdue = overdueLoans();
                out.append("Overdue right now: ").append(overdue.size()).append('\n');
                for (Loan loan : overdue) {
                    out.append("  ").append(loan.getBook().getTitle())
                            .append(" - ").append(loan.getMember().getFullName())
                            .append(" (due ").append(loan.getDueDate()).append(")\n");
                }
                break;
            }
            case "cheap": {
                for (Book book : booksCheaperThan(200.0)) {
                    out.append(pad(book.getTitle(), 34))
                            .append(String.format("%.2f EGP", book.getPrice())).append('\n');
                }
                break;
            }
            case "available": {
                for (Book book : availableBooks()) {
                    out.append(pad(book.getTitle(), 34))
                            .append(book.getAvailableCopies()).append(" of ")
                            .append(book.getTotalCopies()).append(" on the shelf\n");
                }
                break;
            }
            default:
                out.append("Unknown report: ").append(key);
        }
        return out.toString();
    }

    private static String pad(String text, int width) {
        String value = text == null ? "" : text;
        if (value.length() >= width) {
            return value.substring(0, width - 1) + " ";
        }
        return value + " ".repeat(width - value.length());
    }

    private static Number number(Object value) {
        return value instanceof Number ? (Number) value : 0;
    }
}
