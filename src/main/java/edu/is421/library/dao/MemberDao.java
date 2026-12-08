package edu.is421.library.dao;

import java.util.List;

import javax.persistence.NoResultException;
import javax.persistence.TypedQuery;

import edu.is421.library.model.Member;

/** CRUD for {@link Member}. */
public class MemberDao {

    public Member create(Member member) {
        return Jpa.inTransaction(em -> {
            em.persist(member);
            return member;
        });
    }

    public Member findById(long id) {
        return Jpa.read(em -> em.find(Member.class, id));
    }

    public List<Member> findAll() {
        return Jpa.read(em -> em.createNamedQuery("Member.findAll", Member.class).getResultList());
    }

    public List<Member> findActive() {
        return Jpa.read(em -> em.createNamedQuery("Member.findActive", Member.class).getResultList());
    }

    /** Named query with a named parameter; returns null instead of throwing when nobody matches. */
    public Member findByEmail(String email) {
        return Jpa.read(em -> {
            TypedQuery<Member> query = em.createNamedQuery("Member.findByEmail", Member.class);
            query.setParameter("email", email);
            try {
                return query.getSingleResult();
            } catch (NoResultException ex) {
                return null;
            }
        });
    }

    public Member update(Member member) {
        return Jpa.inTransaction(em -> em.merge(member));
    }

    public boolean delete(long id) {
        return Jpa.inTransaction(em -> {
            Member member = em.find(Member.class, id);
            if (member == null) {
                return false;
            }
            em.remove(member);
            return true;
        });
    }

    public long count() {
        return Jpa.read(em -> em.createQuery("SELECT COUNT(m) FROM Member m", Long.class).getSingleResult());
    }
}
