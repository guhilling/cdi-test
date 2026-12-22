package de.hilling.junit.cdi.docs.configuration;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import de.hilling.junit.cdi.microprofile.ConfigPropertyValue;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Its {@link ConfigPropertyValue} holds for the tests of its subclasses.
 */
// tag::class[]
@ExtendWith(CdiTestJunitExtension.class)
@ConfigPropertyValue(name = "mail.sender", value = "base@example.com")
abstract class ConfigBaseTest {
}
// end::class[]
