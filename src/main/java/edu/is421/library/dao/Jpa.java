package edu.is421.library.dao;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.persistence.EntityTransaction;
import javax.persistence.Persistence;

/**
 * Bootstrap and transaction plumbing for the ObjectDB persistence unit.
 *
 * <p>Two things live here:</p>
 * <ol>
 *   <li>One {@link EntityManagerFactory} for the whole application. Creating a
 *       factory is expensive, so it is created once and reused.</li>
 *   <li>{@link #inTransaction(Function)}, the single place where the
 *       begin / commit / rollback pattern required by the course is written.
 *       Every write in the DAO layer goes through it, so a runtime error in the
 *       middle of a unit of work always leaves the database unchanged.</li>
 * </ol>
 *
 * <p>System properties:</p>
 * <ul>
 *   <li>{@code -Dlibrary.db=/path/to/library.odb} uses another database file.</li>
 *   <li>{@code -Dlibrary.db.reset=true} deletes that file first, so the
 *       application starts from an empty database (used by the demo).</li>
 * </ul>
 */
public final class Jpa {

    private static final String PERSISTENCE_UNIT = "library-pu";
    private static final String JDBC_URL_PROPERTY = "javax.persistence.jdbc.url";

    private static EntityManagerFactory entityManagerFactory;

    private Jpa() {
    }

    /** Creates the factory on first use (thread-safe). */
    public static synchronized void init() {
        if (entityManagerFactory != null && entityManagerFactory.isOpen()) {
            return;
        }

        String dbPath = System.getProperty("library.db");
        Map<String, Object> overrides = new HashMap<>();
        if (dbPath != null && !dbPath.trim().isEmpty()) {
            File dbFile = new File(dbPath).getAbsoluteFile();
            File parent = dbFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            if (Boolean.getBoolean("library.db.reset") && dbFile.exists()) {
                dbFile.delete();
            }
            // ObjectDB accepts a plain file path as the JDBC "URL".
            overrides.put(JDBC_URL_PROPERTY, dbFile.getPath());
        }

        entityManagerFactory = Persistence.createEntityManagerFactory(PERSISTENCE_UNIT, overrides);
    }

    /** A fresh EntityManager. The caller must close it. */
    public static EntityManager em() {
        init();
        return entityManagerFactory.createEntityManager();
    }

    /**
     * Runs {@code work} inside one transaction and returns its result.
     *
     * <p>This is the canonical JPA write pattern:</p>
     * <ol>
     *   <li>get an EntityManager,</li>
     *   <li>{@code begin()},</li>
     *   <li>do the persist / find / remove work,</li>
     *   <li>{@code commit()},</li>
     *   <li>on any runtime exception, {@code rollback()} so nothing is half
     *       written, then rethrow so the caller sees the real cause.</li>
     * </ol>
     */
    public static <T> T inTransaction(Function<EntityManager, T> work) {
        EntityManager em = em();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            T result = work.apply(em);
            tx.commit();
            return result;
        } catch (RuntimeException ex) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw ex;
        } finally {
            em.close();
        }
    }

    /** Read-only helper: runs {@code work} with an open EntityManager and closes it. */
    public static <T> T read(Function<EntityManager, T> work) {
        EntityManager em = em();
        try {
            return work.apply(em);
        } finally {
            em.close();
        }
    }

    /** Closes the factory (called when the application exits). */
    public static synchronized void close() {
        if (entityManagerFactory != null && entityManagerFactory.isOpen()) {
            entityManagerFactory.close();
        }
        entityManagerFactory = null;
    }
}
