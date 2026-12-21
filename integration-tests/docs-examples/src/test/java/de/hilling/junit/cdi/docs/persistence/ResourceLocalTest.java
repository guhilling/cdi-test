package de.hilling.junit.cdi.docs.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import de.hilling.junit.cdi.docs.tutorial.Member;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Statement of docs/persistence.md: a resource-local unit gets no transaction from cdi-test.
 */
@ExtendWith(CdiTestJunitExtension.class)
class ResourceLocalTest {

    @PersistenceContext(unitName = "members-local")
    private EntityManager entityManager;

    @Test
    void beginAndCommitYourself() {
        entityManager.getTransaction().begin();
        entityManager.persist(new Member("Ada"));
        entityManager.getTransaction().commit();

        assertEquals(1L, entityManager.createQuery("select count(m) from Member m").getSingleResult());
    }
}
