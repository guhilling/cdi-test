package de.hilling.junit.cdi.docs.tutorial;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

// tag::class[]
@ExtendWith(CdiTestJunitExtension.class)
class MemberRepositoryTest {

    @Inject
    private MemberRepository repository;

    @Test
    void addAda() {
        repository.add(new Member("Ada"));

        assertEquals(1, repository.count());
    }

    @Test
    void addGrace() {
        repository.add(new Member("Grace"));

        assertEquals(1, repository.count());
    }
}
// end::class[]
