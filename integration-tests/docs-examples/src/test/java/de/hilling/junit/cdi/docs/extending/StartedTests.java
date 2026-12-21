package de.hilling.junit.cdi.docs.extending;

import java.util.ArrayList;
import java.util.List;

import de.hilling.junit.cdi.annotations.BypassTestInterceptor;
import de.hilling.junit.cdi.lifecycle.TestEvent;
import de.hilling.junit.cdi.scope.TestState;
import de.hilling.junit.cdi.scope.TestSuiteScoped;
import jakarta.enterprise.event.Observes;
import org.junit.jupiter.api.extension.ExtensionContext;

// tag::class[]
@TestSuiteScoped
@BypassTestInterceptor
public class StartedTests {

    private final List<String> names = new ArrayList<>();

    void started(@Observes @TestEvent(TestState.STARTED) ExtensionContext context) {
        names.add(context.getDisplayName());
    }

    public List<String> getNames() {
        return names;
    }
}
// end::class[]
