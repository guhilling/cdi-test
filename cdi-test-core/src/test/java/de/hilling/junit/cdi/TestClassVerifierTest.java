package de.hilling.junit.cdi;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.enterprise.inject.spi.BeanManager;
import jakarta.inject.Inject;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.service.SampleService;

/**
 * Unsupported set-ups of a test class are reported with a message that names the problem (issue #218).
 */
@ExtendWith(CdiTestJunitExtension.class)
class TestClassVerifierTest {

    @Inject
    private BeanManager beanManager;

    private TestClassVerifier verifier;

    @BeforeEach
    void createVerifier() {
        verifier = new TestClassVerifier(beanManager);
    }

    @Test
    void fieldInjectionIsSupported() {
        assertDoesNotThrow(() -> verifier.verify(TestClassVerifierTest.class));
        assertDoesNotThrow(() -> verifier.verify(FieldInjection.class));
    }

    @Test
    void initializerMethodIsReported() {
        String message = messageFor(InitializerMethod.class);

        assertTrue(message.contains("@Inject method InitializerMethod.setService()"), message);
        assertTrue(message.contains("only field injection"), message);
    }

    @Test
    void inheritedInitializerMethodIsReported() {
        String message = messageFor(InheritedInitializerMethod.class);

        assertTrue(message.contains(InheritedInitializerMethod.class.getName()), message);
        assertTrue(message.contains("@Inject method InitializerMethod.setService()"), message);
    }

    @Test
    void constructorInjectionIsReported() {
        String message = messageFor(ConstructorInjection.class);

        assertTrue(message.contains("@Inject constructor"), message);
    }

    @Test
    void innerClassIsReportedAsNoBean() {
        String message = messageFor(Inner.class);

        assertTrue(message.contains("is not a CDI bean"), message);
        assertTrue(message.contains("@Nested"), message);
    }

    @Test
    void classOutsideABeanArchiveIsReportedAsNoBean() {
        String message = messageFor(String.class);

        assertTrue(message.contains("is not a CDI bean"), message);
        assertTrue(message.contains("beans.xml"), message);
    }

    private String messageFor(Class<?> testClass) {
        return assertThrows(CdiTestException.class, () -> verifier.verify(testClass)).getMessage();
    }

    static class FieldInjection {
        @Inject
        SampleService service;
    }

    static class InitializerMethod {
        SampleService service;

        @Inject
        void setService(SampleService service) {
            this.service = service;
        }
    }

    static class InheritedInitializerMethod extends InitializerMethod {
    }

    static class ConstructorInjection {
        final SampleService service;

        @Inject
        ConstructorInjection(SampleService service) {
            this.service = service;
        }
    }

    class Inner {
    }
}
