package de.hilling.junit.cdi.setup;

import jakarta.inject.Inject;

import de.hilling.junit.cdi.service.OverriddenService;

/**
 * Uses beans that cannot be replaced by a mock.
 */
public class Consumer {

    @Inject
    private FinalBean finalBean;

    @Inject
    private NoPublicConstructorBean noPublicConstructorBean;

    @Inject
    private BeanHolder.NestedBean nestedBean;

    @Inject
    @ProducedMock
    private OverriddenService producedMock;

    public String finalBean() {
        return finalBean.name();
    }

    public String noPublicConstructorBean() {
        return noPublicConstructorBean.name();
    }

    public String nestedBean() {
        return nestedBean.name();
    }

    public String producedMock() {
        return producedMock.serviceMethod();
    }
}
