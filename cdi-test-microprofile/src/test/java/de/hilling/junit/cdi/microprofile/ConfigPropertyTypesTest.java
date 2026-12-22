package de.hilling.junit.cdi.microprofile;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import java.util.OptionalInt;

import jakarta.inject.Inject;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * {@link ConfigPropertyValue} reaches injection points of every type, also those that SmallRye Config produces itself
 * and types with their own converter.
 */
@ExtendWith(CdiTestJunitExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ConfigPropertyTypesTest {

    @Inject
    private TypesSample sample;

    @Test
    @Order(1)
    @ConfigPropertyValue(name = "types.short", value = "11")
    @ConfigPropertyValue(name = "types.byte", value = "12")
    @ConfigPropertyValue(name = "types.character", value = "z")
    @ConfigPropertyValue(name = "types.colour", value = "red,blue")
    @ConfigPropertyValue(name = "types.supplier", value = "from test")
    @ConfigPropertyValue(name = "types.map.b", value = "2")
    @ConfigPropertyValue(name = "types.optional.int", value = "13")
    void valuesOfTheTest() {
        assertEquals((short) 11, sample.shortValue);
        assertEquals((byte) 12, sample.byteValue);
        assertEquals('z', sample.characterValue);
        assertEquals(new Colour("red,blue"), sample.colour);
        assertArrayEquals(new String[] {"red", "blue"}, sample.array);
        assertEquals("from test", sample.supplier.get());
        assertEquals(Map.of("a", "1", "b", "2"), sample.map);
        assertEquals(OptionalInt.of(13), sample.optionalInt);
        assertEquals("11", sample.configValue.getValue());
    }

    @Test
    @Order(2)
    void valuesOfTheFileInTheNextTest() {
        assertEquals((short) 1, sample.shortValue);
        assertEquals((byte) 2, sample.byteValue);
        assertEquals('a', sample.characterValue);
        assertEquals(new Colour("green"), sample.colour);
        assertArrayEquals(new String[] {"green"}, sample.array);
        assertEquals("from file", sample.supplier.get());
        assertEquals(Map.of("a", "1"), sample.map);
        assertEquals(OptionalInt.empty(), sample.optionalInt);
        assertEquals("1", sample.configValue.getValue());
    }
}
