package edu.is421.library.dao;

import java.time.LocalDate;
import java.util.List;

import javax.persistence.TypedQuery;

import edu.is421.library.model.Loan;

/** CRUD and read queries for {@link Loan}. */
public class LoanDao {

    public Loan create(Loan loan) {
        return Jpa.inTransaction(em -> {
            em.persist(loan);
            return loan;
        });
    }

    public Loan findById(long id) {
        return Jpa.read(em -> em.find(Loan.class, id));
    }

    public List<Loan> findAll() {
        return Jpa.read(em -> em.createNamedQuery("Loan.findAll", Loan.class).getResultList());
    }

    public List<Loan> findActive() {
        return Jpa.read(em -> em.createNamedQuery("Loan.findActive", Loan.class).getResultList());
    }

    /** Named query with a named parameter holding a date. */
    public List<Loan> findOverdue(LocalDate today) {
        return Jpa.read(em -> {
            TypedQuery<Loan> query = em.createNamedQuery("Loan.findOverdue", Loan.class);
            query.setParameter("today", today);
            return query.getResultList();
        });
    }

    public List<Loan> findByMember(String email) {
        return Jpa.read(em -> {
            TypedQuery<Loan> query = em.createNamedQuery("Loan.findByMember", Loan.class);
            query.setParameter("email", email);
            return query.getResultList();
        });
    }

    /** Named query that returns a single aggregate value. */
    public long countByBook(String isbn) {
        return Jpa.read(em -> {
            TypedQuery<Long> query = em.createNamedQuery("Loan.countByBook", Long.class);
            query.setParameter("isbn", isbn);
            return query.getSingleResult();
        });
    }

    public boolean delete(long id) {
        return Jpa.inTransaction(em -> {
            Loan loan = em.find(Loan.class, id);
            if (loan == null) {
                return false;
            }
            em.remove(loan);
            return true;
        });
    }
}
