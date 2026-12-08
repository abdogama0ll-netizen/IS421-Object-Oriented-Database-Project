package edu.is421.library.model;

import java.io.Serializable;
import java.time.LocalDate;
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
 * A person who is allowed to borrow books.
 *
 * <p>Entity type 3 of 4.</p>
 */
@Entity
@NamedQueries({
        @NamedQuery(name = "Member.findAll",
                query = "SELECT m FROM Member m ORDER BY m.fullName"),
        @NamedQuery(name = "Member.findActive",
                query = "SELECT m FROM Member m WHERE m.active = true ORDER BY m.fullName"),
        @NamedQuery(name = "Member.findByEmail",
                query = "SELECT m FROM Member m WHERE m.email = :email")
})
public class Member implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue
    private long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String fullName;

    private String phone;

    /** java.time.LocalDate is stored natively by ObjectDB. */
    private LocalDate joinDate = LocalDate.now();

    /** Inactive members cannot borrow books. */
    private boolean active = true;

    /**
     * Inverse side of the relation: every loan this member has taken, returned
     * ones included.
     *
     * <p>The owning side is {@link Loan#getMember()}. No cascade, so deleting a
     * member never deletes their loan history.</p>
     */
    @OneToMany(mappedBy = "member", fetch = FetchType.LAZY)
    private List<Loan> loans = new ArrayList<>();

    public Member() {
    }

    public Member(String fullName, String email, String phone) {
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.joinDate = LocalDate.now();
    }

    public long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public LocalDate getJoinDate() {
        return joinDate;
    }

    public void setJoinDate(LocalDate joinDate) {
        this.joinDate = joinDate;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    /** The loans of this member. Loaded on demand; read it inside a transaction. */
    public List<Loan> getLoans() {
        return loans;
    }

    @Override
    public String toString() {
        return fullName;
    }
}
