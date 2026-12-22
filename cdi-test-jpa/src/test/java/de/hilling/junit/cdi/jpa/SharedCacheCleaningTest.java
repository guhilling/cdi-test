package de.hilling.junit.cdi.jpa;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.eclipse.persistence.jpa.JpaEntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * The shared cache of a unit does not return entities that the {@link DatabaseCleaner} deleted.
 * <p>
 * The {@link jakarta.persistence.EntityManagerFactory} of a unit lives for the whole run, and EclipseLink keeps a
 * shared object cache in it by default. The cleaner deletes rows through JDBC, so the cache does not see it. Both
 * tests use the same id, as tests with assigned ids often do. Each test has its own {@link EntityManager}, so its
 * first-level cache is empty.
 * </p>
 */
@ExtendWith(CdiTestJunitExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Shared cache after database cleaning")
class SharedCacheCleaningTest {
    private static final String URL = "jdbc:h2:mem:test-eclipselink";
    private static final long   ID  = 1;

    @PersistenceContext(unitName = "cdi-test-eclipselink")
    private EntityManager entityManager;

    @Test
    @Order(1)
    @DisplayName("store an article with an assigned id for the next test")
    void storeArticle() throws Exception {
        assertInstanceOf(JpaEntityManager.class, entityManager.getDelegate(), "provider must be EclipseLink");
        entityManager.getTransaction().begin();
        entityManager.persist(new ArticleEntity(ID, "first"));
        entityManager.getTransaction().commit();
        assertEquals(1, TableRows.count(URL, "ArticleEntity"));
    }

    @Test
    @Order(2)
    @DisplayName("the article deleted by the cleaner is not found")
    void deletedArticleIsNotFound() throws Exception {
        assertEquals(0, TableRows.count(URL, "ArticleEntity"), "the cleaner must have deleted the row");
        assertNull(entityManager.find(ArticleEntity.class, ID),
                   "the cleaner deleted the article; the shared cache must not return it");
    }

    @Test
    @Order(3)
    @DisplayName("an article with the same id can be stored again")
    void storeSameIdAgain() throws Exception {
        entityManager.getTransaction().begin();
        entityManager.persist(new ArticleEntity(ID, "again"));
        entityManager.getTransaction().commit();
        entityManager.clear();
        assertEquals("again", entityManager.find(ArticleEntity.class, ID).getName());
    }
}
