package de.hilling.junit.cdi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.inject.Inject;

import java.util.function.Supplier;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import de.hilling.junit.cdi.beans.Person;
import de.hilling.junit.cdi.service.BackendService;
import de.hilling.junit.cdi.service.SampleService;

/**
 * Several mocks of the same type in one test (issue #392).
 */
@ExtendWith(CdiTestJunitExtension.class)
@ExtendWith(MockitoExtension.class)
class SeveralMocksOfOneTypeTest {

    @Inject
    private SampleService sampleService;

    @Test
    @SuppressWarnings("unchecked")
    void mocksOfATypeThatIsNoBean() {
        Supplier<String> first = mock(Supplier.class);
        Supplier<String> second = mock(Supplier.class);
        when(first.get()).thenReturn("first");
        when(second.get()).thenReturn("second");

        assertEquals("first", first.get());
        assertEquals("second", second.get());
    }

    @Test
    void oneMockOfABeanReplacesIt() {
        BackendService backendService = mock(BackendService.class);
        Person person = new Person();

        sampleService.storePerson(person);

        verify(backendService).storePerson(person);
    }

    @Test
    void twoMocksOfABeanAreReportedWhenTheBeanIsCalled() {
        mock(BackendService.class);
        mock(BackendService.class);
        Person person = new Person();

        CdiTestException exception = assertThrows(CdiTestException.class, () -> sampleService.storePerson(person));

        assertTrue(exception.getMessage().contains("2 mocks"), exception.getMessage());
        assertTrue(exception.getMessage().contains(BackendService.class.getName()), exception.getMessage());
    }
}
