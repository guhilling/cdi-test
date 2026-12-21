package de.hilling.junit.cdi.docs.tutorial;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

// tag::class[]
@ApplicationScoped
public class MemberRepository {

    @PersistenceContext(unitName = "members")
    private EntityManager entityManager;

    public void add(Member member) {
        entityManager.persist(member);
    }

    public long count() {
        return entityManager.createQuery("select count(m) from Member m", Long.class)
                            .getSingleResult();
    }
}
// end::class[]
