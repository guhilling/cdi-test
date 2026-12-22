package de.hilling.junit.cdi.testinstance;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import de.hilling.junit.cdi.beans.Person;
import de.hilling.junit.cdi.service.BackendServiceTestImplementation;
import de.hilling.junit.cdi.service.SampleService;

/**
 * A test implementation injected into an enclosing test class is also active in its {@link Nested} test classes. If a
 * nested class injects another test implementation of the same bean, the one of the nested class is used.
 */
@ExtendWith(CdiTestJunitExtension.class)
class NestedTestImplementationTest {

    @Inject
    private BackendServiceTestImplementation outerImplementation;

    @Inject
    private SampleService sampleService;

    @Test
    void testImplementationIsActiveInItsOwnClass() {
        sampleService.storePerson(new Person());
        assertEquals(1, outerImplementation.getInvocations());
    }

    @Nested
    class Inner {

        @Test
        void testImplementationOfTheEnclosingClassIsActive() {
            sampleService.storePerson(new Person());
            assertEquals(1, outerImplementation.getInvocations());
        }

        @Nested
        class InnerOfInner {

            @Test
            void testImplementationOfAnyEnclosingClassIsActive() {
                sampleService.storePerson(new Person());
                assertEquals(1, outerImplementation.getInvocations());
            }
        }
    }

    @Nested
    class InnerWithItsOwnTestImplementation {

        @Inject
        private InnerBackendServiceTestImplementation innerImplementation;

        @Test
        void testImplementationOfTheInnermostClassWins() {
            sampleService.storePerson(new Person());
            assertEquals(1, innerImplementation.getInvocations(), "calls of the inner test implementation");
            assertEquals(0, outerImplementation.getInvocations(), "calls of the outer test implementation");
        }
    }
}
