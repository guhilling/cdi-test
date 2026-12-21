package de.hilling.junit.cdi.setup;

import de.hilling.junit.cdi.annotations.ActivatableTestImplementation;
import de.hilling.junit.cdi.service.BackendService;

/**
 * A second test implementation of {@link BackendService}.
 */
@ActivatableTestImplementation
public class SecondBackendServiceTestImplementation extends BackendService {
}
