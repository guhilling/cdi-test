package de.hilling.junit.cdi.docs.tutorial;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Statement of doc/tutorial.md and doc/mocks.md: with {@code MockitoExtension} registered first, a {@code @Mock}
 * field replaces the bean from the test method on, not yet in the {@code @BeforeEach} methods.
 */
@ExtendWith(MockitoExtension.class)
@ExtendWith(CdiTestJunitExtension.class)
class MockitoExtensionFirstTest {

    @Mock
    private MailSender mailSender;

    @Inject
    private Registration registration;

    @BeforeEach
    void realBeanInBeforeEach() {
        assertThrows(IllegalStateException.class, () -> registration.register("Grace", "grace@example.com"));
    }

    @Test
    void mockInTheTest() {
        registration.register("Ada", "ada@example.com");

        verify(mailSender).send("ada@example.com", "Welcome, Ada!");
    }
}
