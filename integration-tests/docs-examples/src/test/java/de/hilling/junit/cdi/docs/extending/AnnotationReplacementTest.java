package de.hilling.junit.cdi.docs.extending;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(CdiTestJunitExtension.class)
class AnnotationReplacementTest {

    @Inject
    private EjbClient ejbClient;

    @Test
    void ejbFieldIsInjected() {
        assertNotNull(ejbClient.getRegistration());
    }
}
