package de.hilling.junit.cdi.internal.scope.annotationreplacement;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.annotation.Annotation;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import de.hilling.junit.cdi.CdiTestException;

/**
 * Load annotation replacements and provide them to the replacer.
 * <p>
 * The replacements are read from every file {@code cdi-test-annotations.properties} on the class path. The files are
 * read with {@link Properties#load(Reader)} as UTF-8, so the usual properties syntax applies: each entry has the name
 * of an annotation as key and the name of its replacement as value, separated by {@code :} or {@code =}; spaces
 * around the separator, blank lines and comments ({@code #} or {@code !}) are allowed. For example:
 * </p>
 * <pre>
 * # inject @EJB fields like @Inject fields
 * jakarta.ejb.EJB = jakarta.inject.Inject
 * </pre>
 * <p>
 * Wherever the annotation is found on a class, a field, a method or a constructor of a bean, the replacement is added.
 * The original annotation stays: it is not removed. The members of a replacement annotation have their default values.
 * If several files name the same annotation, one of them wins.
 * </p>
 */
public class AnnotationReplacementHolder {

    private static final String DEFAULT_ANNOTATION_FILE_NAME = "cdi-test-annotations.properties";

    private static final AnnotationReplacementHolder                  INSTANCE;
    private final        Map<Class<? extends Annotation>, Annotation> replacementMap = new HashMap<>();

    /**
     * The replacement map contains replacement annotations (the values) for existing annotations on the {@link jakarta.enterprise.inject.spi.Annotated}
     * bean.
     *
     * @return replacement map.
     */
    Map<Class<? extends Annotation>, Annotation> getReplacementMap() {
        return replacementMap;
    }

    /**
     * The annotations that are replaced by the given one, for example those turned into {@code @Inject}.
     *
     * @param replacement type of the replacement annotation.
     * @return the annotations replaced by it, possibly empty.
     */
    public Set<Class<? extends Annotation>> annotationsReplacedBy(Class<? extends Annotation> replacement) {
        Set<Class<? extends Annotation>> result = new HashSet<>();
        for (Map.Entry<Class<? extends Annotation>, Annotation> entry : replacementMap.entrySet()) {
            if (entry.getValue().annotationType().equals(replacement)) {
                result.add(entry.getKey());
            }
        }
        return result;
    }

    AnnotationReplacementHolder(String annotationResourceName) {
        try {
            Enumeration<URL> resources = getClass().getClassLoader().getResources(annotationResourceName);
            while (resources.hasMoreElements()) {
                addConfigurationFrom(resources.nextElement());
            }
        } catch (IOException e) {
            throw new CdiTestException("error loading annotation replacements", e);
        }
    }

    @SuppressWarnings("unchecked")
    private void addConfigurationFrom(URL url) throws IOException {
        Properties properties = new Properties();
        try (Reader in = new InputStreamReader(url.openStream(), StandardCharsets.UTF_8)) {
            properties.load(in);
        }
        for (String annotationName : properties.stringPropertyNames()) {
            String replacementName = properties.getProperty(annotationName).trim();
            try {
                Class<? extends Annotation> oldAnnotation = (Class<? extends Annotation>) Class.forName(annotationName);
                final Class<? extends Annotation> replacmentAnnotation = (Class<? extends Annotation>) Class.forName(replacementName);
                final Object replacementProxy = Proxy.newProxyInstance(getClass().getClassLoader(),
                                                                       new Class[]{replacmentAnnotation},
                                                                       new AnnotationInvocationHandler(replacmentAnnotation));
                if (replacementProxy instanceof Annotation) {
                    replacementMap.put(oldAnnotation, (Annotation) replacementProxy);
                } else {
                    throw new CdiTestException("class " + replacmentAnnotation + " is not an annotation");
                }
            } catch (ClassNotFoundException e) {
                throw new CdiTestException("unable to load specified class in " + url, e);
            }
        }
    }

    static class AnnotationInvocationHandler implements InvocationHandler {
        private final Class<?> replacmentAnnotation;

        AnnotationInvocationHandler(Class<?> replacmentAnnotation) {
            this.replacmentAnnotation = replacmentAnnotation;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            switch (method.getName()) {
            case "annotationType":
                return replacmentAnnotation;
            case "hashCode":
                return 0;
            case "equals":
                Object other = args[0];
                if (this == other) {
                    return true;
                } else if (!replacmentAnnotation.isInstance(other)) {
                    return false;
                } else if (Proxy.isProxyClass(other.getClass())) {
                    InvocationHandler invocationHandler = Proxy.getInvocationHandler(other);
                    if (invocationHandler instanceof AnnotationReplacementHolder.AnnotationInvocationHandler) {
                        return invocationHandler.equals(this);
                    }
                }
                return false;
            case "toString":
                return replacmentAnnotation.getCanonicalName();
            default:
                // a member of the annotation: there is no value but the default value
                return method.getDefaultValue();
            }
        }
    }

    static {
        INSTANCE = new AnnotationReplacementHolder(DEFAULT_ANNOTATION_FILE_NAME);
    }

    public static AnnotationReplacementHolder getInstance() {
        return INSTANCE;
    }
}
