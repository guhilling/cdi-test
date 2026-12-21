package de.hilling.junit.cdi.setup;

import de.hilling.junit.cdi.annotations.ActivatableTestImplementation;
import de.hilling.junit.cdi.service.OverriddenService;

/**
 * Has no superclass besides {@link Object} and names no class to replace, so it replaces nothing.
 */
@ActivatableTestImplementation
public class InterfaceOnlyTestImplementation implements OverriddenService {

    @Override
    public String serviceMethod() {
        return "InterfaceOnlyTestImplementation";
    }
}
