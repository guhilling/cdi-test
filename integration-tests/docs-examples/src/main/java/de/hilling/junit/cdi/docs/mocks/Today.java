package de.hilling.junit.cdi.docs.mocks;

import java.time.LocalDate;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class Today {

    public LocalDate date() {
        return LocalDate.now();
    }
}
