package de.hilling.junit.cdi.docs.limits;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.stream.Stream;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import de.hilling.junit.cdi.docs.scopes.TestCounter;
import jakarta.inject.Inject;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Statements of docs/limits.md.
 */
@ExtendWith(CdiTestJunitExtension.class)
class LimitsTest {

    @Inject
    private Greeting greeting;

    @Inject
    private TestCounter testCounter;

    @Test
    void mockOfAProducedBeanHasNoEffect() {
        Greeting mock = mock(Greeting.class);
        when(mock.text()).thenReturn("mock");

        assertEquals("hello", greeting.text());
    }

    @TestFactory
    Stream<DynamicTest> dynamicTestsShareOneTest() {
        return Stream.of(DynamicTest.dynamicTest("first", () -> assertEquals(1, testCounter.increment())),
                         DynamicTest.dynamicTest("second", () -> assertEquals(2, testCounter.increment())));
    }
}
