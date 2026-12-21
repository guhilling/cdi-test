package de.hilling.junit.cdi.docs.scopes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import jakarta.inject.Inject;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;

// tag::class[]
@ExtendWith(CdiTestJunitExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ScopesTest {

    @Inject
    private Counter counter;          // @ApplicationScoped

    @Inject
    private TestCounter testCounter;  // @TestScoped

    @Inject
    private RunCounter runCounter;    // @TestSuiteScoped

    @Test
    @Order(1)
    void first() {
        assertEquals(1, counter.increment());
        assertEquals(1, testCounter.increment());
        assertEquals(1, runCounter.increment());
    }

    @Test
    @Order(2)
    void second() {
        assertEquals(1, counter.increment());
        assertEquals(1, testCounter.increment());
        assertEquals(2, runCounter.increment());
    }
}
// end::class[]
