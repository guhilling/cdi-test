package de.hilling.junit.cdi.testinstance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.verify;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import de.hilling.junit.cdi.beans.Person;
import de.hilling.junit.cdi.service.BackendService;
import de.hilling.junit.cdi.service.SampleService;

/**
 * {@link Nested} test classes are injected like top level classes, although an inner class is no bean.
 */
@ExtendWith(CdiTestJunitExtension.class)
@ExtendWith(MockitoExtension.class)
class NestedTestClassTest {

    @Inject
    private SampleService outerService;

    @Test
    void outerClassIsInjected() {
        assertNotNull(outerService);
    }

    @Nested
    class Inner {

        @Inject
        private DependentHelper dependentHelper;

        @Inject
        private SampleService innerService;

        @Test
        void innerClassIsInjected() {
            assertEquals("hello", dependentHelper.hello());
        }

        @Test
        void enclosingInstanceIsInjected() {
            assertNotNull(outerService);
        }

        @Test
        void mockReplacesBeanInNestedTest(@Mock BackendService backendService) {
            Person person = new Person();

            innerService.storePerson(person);

            verify(backendService).storePerson(person);
        }
    }
}
