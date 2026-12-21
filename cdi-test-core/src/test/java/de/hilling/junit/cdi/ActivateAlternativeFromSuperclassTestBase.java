package de.hilling.junit.cdi;

import jakarta.inject.Inject;

import de.hilling.junit.cdi.service.BackendServiceTestImplementation;

/**
 * Declares the test implementation in a superclass of the test class.
 */
abstract class ActivateAlternativeFromSuperclassTestBase {
    @Inject
    protected BackendServiceTestImplementation testBackendService;
}
