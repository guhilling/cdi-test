package de.hilling.junit.cdi.docs.tutorial;

// tag::class[]
import static org.junit.jupiter.api.Assertions.assertEquals;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(CdiTestJunitExtension.class)
class RegistrationTest {

    @Inject
    private Registration registration;

    @Test
    void welcomeText() {
        assertEquals("Welcome, Ada!", registration.welcomeText("Ada"));
    }
}
// end::class[]
