package de.hilling.junit.cdi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import jakarta.enterprise.inject.Vetoed;
import jakarta.inject.Inject;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.beans.Person;
import de.hilling.junit.cdi.service.BackendService;
import de.hilling.junit.cdi.service.OverriddenService;
import de.hilling.junit.cdi.service.SampleService;

/**
 * A mock that Mockito did not create, here a hand-written fake, replaces a bean (issue #463).
 */
@ExtendWith(CdiTestJunitExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class HandWrittenFakeTest {

    private static final String REAL_RESULT = "OverridingServiceImpl";

    @Inject
    private InvocationTargetManager invocationTargetManager;

    @Inject
    private SampleService sampleService;

    @Inject
    private BackendService backendService;

    private final BackendServiceFake fake = new BackendServiceFake();

    @Test
    @Order(1)
    void fakeReplacesBean() {
        invocationTargetManager.addMock(BackendService.class, fake);
        Person person = new Person();

        sampleService.storePerson(person);

        assertEquals(1, fake.stored.size());
        assertSame(person, fake.stored.get(0));
        assertEquals("fake", backendService.storePerson(person));
    }

    @Test
    @Order(2)
    void fakeIsForgottenAfterTheTest() {
        assertEquals(REAL_RESULT, backendService.storePerson(new Person()));
    }

    @Test
    void removedFakeNoLongerReplacesBean() {
        invocationTargetManager.addMock(BackendService.class, fake);
        assertTrue(invocationTargetManager.removeMock(BackendService.class, fake));

        assertEquals(REAL_RESULT, backendService.storePerson(new Person()));
        assertTrue(fake.stored.isEmpty());
    }

    @Test
    void fakeOfAnInterfaceReplacesTheBeanBehindIt() {
        OverriddenService interfaceFake = () -> "interface fake";
        invocationTargetManager.addMock(OverriddenService.class, interfaceFake);

        assertEquals("interface fake", backendService.storePerson(new Person()));

        assertTrue(invocationTargetManager.removeMock(OverriddenService.class, interfaceFake));
        assertEquals(REAL_RESULT, backendService.storePerson(new Person()));
    }

    @Test
    void removingAnUnknownFakeReturnsFalse() {
        assertFalse(invocationTargetManager.removeMock(BackendService.class, fake));
    }

    @Test
    void fakeAndMockitoMockOfOneBeanAreReportedWhenTheBeanIsCalled() {
        invocationTargetManager.addMock(BackendService.class, fake);
        mock(BackendService.class);

        CdiTestException exception = assertThrows(CdiTestException.class,
                                                  () -> sampleService.storePerson(new Person()));

        assertTrue(exception.getMessage().contains("2 mocks"), exception.getMessage());
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void objectOfAnotherClassIsRejected() {
        Class raw = BackendService.class;

        assertThrows(IllegalArgumentException.class, () -> invocationTargetManager.addMock(raw, "no backend"));
    }


    @Vetoed
    static class BackendServiceFake extends BackendService {
        private final List<Person> stored = new ArrayList<>();

        @Override
        public String storePerson(Person person) {
            stored.add(person);
            return "fake";
        }
    }
}
