package edu.is421.library.model;

import java.io.Serializable;
import java.time.LocalDate;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.Id;
import javax.persistence.ManyToOne;
import javax.persistence.NamedQueries;
import javax.persistence.NamedQuery;

/**
 * One borrowing event: a member took a copy of a book and (maybe) brought it back.
 *
 * <p>Entity type 4 of 4. This is the join entity between {@link Member} and
 * {@link Book}, and it is where the object references show their value: a loan
 * navigates straight to the book and the member it belongs to.</p>
 */
@Entity
@NamedQueries({
        @NamedQuery(name = "Loan.findAll",
                query = "SELECT l FROM Loan l ORDER BY l.borrowDate DESC, l.id DESC"),
        @NamedQuery(name = "Loan.findOverdue",
                query = "SELECT l FROM Loan l WHERE l.returnDate IS NULL AND l.dueDate < :today ORDER BY l.dueDate"),
        @NamedQuery(name = "Loan.findActive",
                query = "SELECT l FROM Loan l WHERE l.returnDate IS NULL ORDER BY l.dueDate"),
        @NamedQuery(name = "Loan.findByMember",
                query = "SELECT l FROM Loan l WHERE l.member.email = :email ORDER BY l.borrowDate DESC"),
        @NamedQuery(name = "Loan.countByBook",
                query = "SELECT COUNT(l) FROM Loan l WHERE l.book.isbn = :isbn")
})
public class Loan implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Late fee charged per day, in EGP. */
    public static final double FINE_PER_DAY = 5.0;

    @Id
    @GeneratedValue
    private long id;

    @ManyToOne(optional = false)
    private Book book;

    @ManyToOne(optional = false)
    private Member member;

    private LocalDate borrowDate;

    private LocalDate dueDate;

    /** Null while the copy is still out. */
    private LocalDate returnDate;

    /** Late fee charged when the book came back; 0 when returned on time. */
    private double fine;

    public Loan() {
    }

    public Loan(Book book, Member member, LocalDate borrowDate, LocalDate dueDate) {
        this.book = book;
        this.member = member;
        this.borrowDate = borrowDate;
        this.dueDate = dueDate;
    }

    /** True when the copy is still out and the due date has passed. */
    public boolean isOverdue(LocalDate today) {
        return returnDate == null && dueDate != null && dueDate.isBefore(today);
    }

    public long getId() {
        return id;
    }

    public Book getBook() {
        return book;
    }

    public void setBook(Book book) {
        this.book = book;
    }

    public Member getMember() {
        return member;
    }

    public void setMember(Member member) {
        this.member = member;
    }

    public LocalDate getBorrowDate() {
        return borrowDate;
    }

    public void setBorrowDate(LocalDate borrowDate) {
        this.borrowDate = borrowDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    public void setReturnDate(LocalDate returnDate) {
        this.returnDate = returnDate;
    }

    public double getFine() {
        return fine;
    }

    public void setFine(double fine) {
        this.fine = fine;
    }

    @Override
    public String toString() {
        return "Loan #" + id + " - " + (book == null ? "?" : book.getTitle())
                + " -> " + (member == null ? "?" : member.getFullName());
    }
}
