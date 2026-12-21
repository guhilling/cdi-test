package de.hilling.junit.cdi.docs.configuration;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import de.hilling.junit.cdi.microprofile.ConfigPropertyValue;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Its {@link ConfigPropertyValue} is not read for the tests of subclasses.
 */
@ExtendWith(CdiTestJunitExtension.class)
@ConfigPropertyValue(name = "mail.sender", value = "base@example.com")
abstract class ConfigBaseTest {
}
