package edu.is421.library.dao;

import java.util.List;

import javax.persistence.NoResultException;
import javax.persistence.TypedQuery;

import edu.is421.library.model.Category;

/** CRUD for {@link Category}. */
public class CategoryDao {

    public Category create(Category category) {
        return Jpa.inTransaction(em -> {
            em.persist(category);
            return category;
        });
    }

    public Category findById(long id) {
        return Jpa.read(em -> em.find(Category.class, id));
    }

    public List<Category> findAll() {
        return Jpa.read(em -> em.createNamedQuery("Category.findAll", Category.class).getResultList());
    }

    public Category findByName(String name) {
        return Jpa.read(em -> {
            TypedQuery<Category> query = em.createNamedQuery("Category.findByName", Category.class);
            query.setParameter("name", name);
            try {
                return query.getSingleResult();
            } catch (NoResultException ex) {
                return null;
            }
        });
    }

    public Category update(Category category) {
        return Jpa.inTransaction(em -> em.merge(category));
    }

    public boolean delete(long id) {
        return Jpa.inTransaction(em -> {
            Category category = em.find(Category.class, id);
            if (category == null) {
                return false;
            }
            em.remove(category);
            return true;
        });
    }

    public long count() {
        return Jpa.read(em -> em.createQuery("SELECT COUNT(c) FROM Category c", Long.class).getSingleResult());
    }
}
