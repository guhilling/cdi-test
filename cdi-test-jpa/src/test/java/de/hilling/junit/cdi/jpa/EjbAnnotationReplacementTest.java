package de.hilling.junit.cdi.jpa;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.RequestScoped;
import jakarta.enterprise.inject.spi.BeanManager;
import jakarta.inject.Inject;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * cdi-test-jpa maps the EJB component annotations to CDI scopes ({@code cdi-test-annotations.properties}).
 */
@ExtendWith(CdiTestJunitExtension.class)
@DisplayName("EJB annotations become CDI scopes")
class EjbAnnotationReplacementTest {

    @Inject
    private BeanManager beanManager;

    @Test
    @DisplayName("@Stateless is request scoped")
    void stateless() {
        assertEquals(RequestScoped.class, scopeOf(StatelessBean.class));
    }

    @Test
    @DisplayName("@Stateful is application scoped")
    void stateful() {
        assertEquals(ApplicationScoped.class, scopeOf(StatefulBean.class));
    }

    @Test
    @DisplayName("@Singleton is application scoped")
    void singleton() {
        assertEquals(ApplicationScoped.class, scopeOf(SingletonBean.class));
    }

    private Class<?> scopeOf(Class<?> beanClass) {
        return beanManager.resolve(beanManager.getBeans(beanClass)).getScope();
    }
}
