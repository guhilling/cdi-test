package de.hilling.junit.cdi.internal.scope.annotationreplacement;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.annotation.Annotation;
import java.lang.reflect.Proxy;
import java.util.Map;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.ConversationScoped;
import jakarta.enterprise.context.RequestScoped;
import jakarta.enterprise.context.SessionScoped;
import jakarta.inject.Named;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import de.hilling.junit.cdi.scope.CaseScopedBean;
import de.hilling.junit.cdi.service.OverriddenService;
import de.hilling.junit.cdi.service.OverriddenServiceImpl;

class AnnotationReplacementHolderTest {

    private AnnotationReplacementHolder holder;

    @Test
    void ignoreNoReplacementFound() {
        createHolder("no such resource");
        assertEquals(0, holder.getReplacementMap().size());
    }

    @Test
    void simpleReplacementWithComment() {
        createHolder("test-annotations.properties");
        Map<Class<? extends Annotation>, Annotation> replacementMap = holder.getReplacementMap();
        assertEquals(1, replacementMap.size());
        Map.Entry<Class<? extends Annotation>, Annotation> annotationEntry = replacementMap.entrySet().iterator()
                                                                                           .next();
        assertEquals(SessionScoped.class, annotationEntry.getKey());
        assertTrue(annotationEntry.getValue() instanceof ApplicationScoped);
    }

    @Test
    void blankLinesAndCommentsAreSkipped() {
        createHolder("test-annotations-blank-line.properties");
        Map<Class<? extends Annotation>, Annotation> replacementMap = holder.getReplacementMap();
        assertEquals(2, replacementMap.size(), "entries: " + replacementMap);
        assertTrue(replacementMap.get(SessionScoped.class) instanceof ApplicationScoped);
        assertTrue(replacementMap.get(ConversationScoped.class) instanceof RequestScoped);
    }

    @Test
    void equalsSignSeparatesLikeColon() {
        createHolder("test-annotations-equals.properties");
        assertTrue(holder.getReplacementMap().get(SessionScoped.class) instanceof ApplicationScoped);
    }

    @Test
    void spacesAroundTheSeparatorAreIgnored() {
        createHolder("test-annotations-spaces.properties");
        Map<Class<? extends Annotation>, Annotation> replacementMap = holder.getReplacementMap();
        assertTrue(replacementMap.get(SessionScoped.class) instanceof ApplicationScoped, "entries: " + replacementMap);
        assertTrue(replacementMap.get(ConversationScoped.class) instanceof RequestScoped, "entries: " + replacementMap);
    }

    @Test
    void replacementReturnsDefaultValues() {
        createHolder("test-annotations-default-value.properties");
        Named named = (Named) holder.getReplacementMap().get(SessionScoped.class);
        assertEquals("", named.value());
    }

    @Test
    void noSuchClass() {
        assertThrows(RuntimeException.class, () -> createHolder("test-nosuchclass.properties"));
    }

    @Test
    void classNotAnAnnotation() {
        assertThrows(RuntimeException.class, () -> createHolder("test-noannotation.properties"));
    }

    @Test
    void invocationHandlerMethods() {
        Object proxyInstance = Proxy.newProxyInstance(getClass().getClassLoader(),
                                          new Class[]{OverriddenService.class},
                                          new AnnotationReplacementHolder.AnnotationInvocationHandler(OverriddenService.class));
        assertTrue(proxyInstance instanceof OverriddenService);
        OverriddenService serviceProxy = (OverriddenService) proxyInstance;
        assertNotEquals(serviceProxy, new OverriddenServiceImpl());
        assertEquals(0, serviceProxy.hashCode());
        assertEquals("de.hilling.junit.cdi.service.OverriddenService", serviceProxy.toString());
        assertNull(serviceProxy.serviceMethod());
        assertEquals(serviceProxy, serviceProxy);
    }

    private void createHolder(String resourceName) {
        holder = new AnnotationReplacementHolder(resourceName);
    }
}