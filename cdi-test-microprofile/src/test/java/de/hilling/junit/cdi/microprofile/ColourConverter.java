package de.hilling.junit.cdi.microprofile;

import org.eclipse.microprofile.config.spi.Converter;

/**
 * Converter for {@link Colour}, registered in {@code META-INF/services}.
 */
public class ColourConverter implements Converter<Colour> {
    @Override
    public Colour convert(String value) {
        return new Colour(value);
    }
}
