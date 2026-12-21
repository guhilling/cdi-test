package de.hilling.junit.cdi.jpa;

import jakarta.inject.Inject;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * A session-scoped bean that calls a {@code @Stateless} EJB, which is replaced by a mock.
 */
@ExtendWith(CdiTestJunitExtension.class)
@ExtendWith(MockitoExtension.class)
class RegistrationBeanTest {

    @Inject
    private RegistrationBean registrationBean;

    @Mock
    private RegistrationService service;

    @BeforeEach
    void setUp() {
        registrationBean.setAge(10);
        registrationBean.setName("Gunnar");
    }

    @Test
    void checkValues() {
        assertEquals("Gunnar", registrationBean.getName());
        assertEquals(10, registrationBean.getAge());
    }

    @Test
    void register() {
        registrationBean.register();
        Mockito.verify(service).register("Gunnar");
    }
}
