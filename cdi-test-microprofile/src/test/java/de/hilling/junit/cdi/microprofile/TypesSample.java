package de.hilling.junit.cdi.microprofile;

import java.util.Map;
import java.util.OptionalInt;
import java.util.function.Supplier;

import jakarta.inject.Inject;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import io.smallrye.config.ConfigValue;

/**
 * Injection points of types that SmallRye Config produces itself.
 */
public class TypesSample {

    @Inject
    @ConfigProperty(name = "types.short")
    Short shortValue;

    @Inject
    @ConfigProperty(name = "types.byte")
    Byte byteValue;

    @Inject
    @ConfigProperty(name = "types.character")
    Character characterValue;

    @Inject
    @ConfigProperty(name = "types.colour")
    Colour colour;

    @Inject
    @ConfigProperty(name = "types.colour")
    String[] array;

    @Inject
    @ConfigProperty(name = "types.supplier")
    Supplier<String> supplier;

    @Inject
    @ConfigProperty(name = "types.map")
    Map<String, String> map;

    @Inject
    @ConfigProperty(name = "types.optional.int")
    OptionalInt optionalInt;

    @Inject
    @ConfigProperty(name = "types.short")
    ConfigValue configValue;
}
