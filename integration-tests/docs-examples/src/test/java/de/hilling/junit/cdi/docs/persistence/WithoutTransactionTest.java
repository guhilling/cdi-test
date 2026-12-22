package de.hilling.junit.cdi.docs.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import de.hilling.junit.cdi.docs.tutorial.Member;
import de.hilling.junit.cdi.docs.tutorial.MemberRepository;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Status;
import jakarta.transaction.Transactional;
import jakarta.transaction.UserTransaction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(CdiTestJunitExtension.class)
@Transactional(Transactional.TxType.NEVER)
class WithoutTransactionTest {

    @Inject
    private UserTransaction userTransaction;

    @Inject
    private EntityManager entityManager;

    @Inject
    private MemberRepository repository;

    // tag::method[]
    @Test
    void commitYourself() throws Exception {
        assertEquals(Status.STATUS_NO_TRANSACTION, userTransaction.getStatus());

        userTransaction.begin();
        entityManager.persist(new Member("Ada"));
        userTransaction.commit();

        assertEquals(1, repository.count());
    }
    // end::method[]

    // tag::rollback[]
    @Test
    void rollbackRemovesFlushedRows() throws Exception {
        userTransaction.begin();
        entityManager.persist(new Member("Ada"));
        entityManager.flush();
        userTransaction.rollback();

        assertEquals(0, repository.count());
    }
    // end::rollback[]
}
