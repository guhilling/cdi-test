package de.hilling.junit.cdi.setup;

import de.hilling.junit.cdi.annotations.ActivatableTestImplementation;
import de.hilling.junit.cdi.service.OverriddenService;

/**
 * Names an interface to replace. Calls are redirected by bean class, so this replaces nothing.
 */
@ActivatableTestImplementation(OverriddenService.class)
public class InterfaceTestImplementation implements OverriddenService {

    @Override
    public String serviceMethod() {
        return "InterfaceTestImplementation";
    }
}
