package de.hilling.junit.cdi.microprofile;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.inject.Inject;

import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * A value of {@link ConfigPropertyValue} holds for one test only. The order of the tests matters here.
 */
@ExtendWith(CdiTestJunitExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ValuesPerTestTest {

    @Inject
    private ApplicationScopedReader applicationScoped;

    @Inject
    private SingletonReader singleton;

    @Test
    @Order(1)
    @ConfigPropertyValue(name = "reset.value", value = "first test")
    void first() {
        assertEquals("first test", ConfigProvider.getConfig().getValue("reset.value", String.class));
        assertEquals("first test", applicationScoped.atCall());
        assertEquals("first test", applicationScoped.atInjection());
        assertEquals("first test", singleton.atCall());
        assertEquals("first test", singleton.atInjection());
    }

    @Test
    @Order(2)
    void valueIsGoneInTheNextTest() {
        assertEquals("from file", ConfigProvider.getConfig().getValue("reset.value", String.class));
        assertEquals("from file", applicationScoped.atCall());
        // cdi-test destroys application scoped beans after each test, so this one was created in this test
        assertEquals("from file", applicationScoped.atInjection());
        assertEquals("from file", singleton.atCall());
    }

    @Test
    @Order(3)
    @ConfigPropertyValue(name = "reset.value", value = "third test")
    void otherValueInALaterTest() {
        assertEquals("third test", applicationScoped.atCall());
        assertEquals("third test", applicationScoped.atInjection());
        assertEquals("third test", singleton.atCall());
    }

    @Test
    @Order(4)
    @ConfigPropertyValue(name = "reset.value", value = "fourth test")
    void beanThatLivesLongerThanATestKeepsTheValueReadAtInjection() {
        // a @Singleton bean is created once for the whole test run: here in the first test
        assertEquals("first test", singleton.atInjection());
        assertEquals("fourth test", singleton.atCall());
    }
}
