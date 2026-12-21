package de.hilling.junit.cdi.docs.mocks;

import java.time.LocalDate;

import de.hilling.junit.cdi.annotations.GlobalTestImplementation;

// tag::class[]
@GlobalTestImplementation
public class FixedToday extends Today {

    @Override
    public LocalDate date() {
        return LocalDate.of(2026, 1, 1);
    }
}
// end::class[]
