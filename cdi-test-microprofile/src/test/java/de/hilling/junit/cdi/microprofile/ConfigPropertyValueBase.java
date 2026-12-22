package de.hilling.junit.cdi.microprofile;

/**
 * Sets values for the tests of its subclasses.
 */
@ConfigPropertyValue(name = "inherited.base", value = "base")
@ConfigPropertyValue(name = "inherited.overridden", value = "base")
abstract class ConfigPropertyValueBase {
}
